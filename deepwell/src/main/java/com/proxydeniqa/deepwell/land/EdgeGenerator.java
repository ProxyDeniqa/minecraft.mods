package com.proxydeniqa.deepwell.land;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Собирает слой 1 по чанкам: форму берёт из Edge, места из Sites, строит через Works. */
public class EdgeGenerator extends ChunkGenerator {
    public static final MapCodec<EdgeGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, i.stable(EdgeGenerator::new)));

    public EdgeGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** Ванильных построек здесь нет. */
    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, biomeSource, Stream.empty());
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("deepwell_fill", () -> {
            for (LevelChunkSection section : chunk.getSections()) {
                section.acquire();
            }
            try {
                fill(chunk);
            } finally {
                for (LevelChunkSection section : chunk.getSections()) {
                    section.release();
                }
            }
            return chunk;
        }), Util.backgroundExecutor());
    }

    static final class Pen {
        final ChunkAccess chunk;
        final Heightmap floor, surface;

        Pen(ChunkAccess chunk) {
            this.chunk = chunk;
            floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
            surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        }

        void set(int x, int y, int z, BlockState state) {
            if (y >= 0 && y < Edge.HEIGHT) {
                chunk.getSection(chunk.getSectionIndex(y)).setBlockState(x, y & 15, z, state, false);
                floor.update(x, y, z, state);
                surface.update(x, y, z, state);
            }
        }
    }

    void fill(ChunkAccess chunk) {
        Pen pen = new Pen(chunk);
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        BlockState felt = EdgeBlocks.FELT.get().defaultBlockState(), clay = EdgeBlocks.CLAY.get().defaultBlockState(), sand = EdgeBlocks.SAND.get().defaultBlockState(), vault = EdgeBlocks.VAULT.get().defaultBlockState(),
                water = Blocks.WATER.defaultBlockState(), falling = water.setValue(LiquidBlock.LEVEL, 8), mica = EdgeBlocks.MICA_ORE.get().defaultBlockState(), cable = EdgeBlocks.CABLE_ORE.get().defaultBlockState(), smooth = EdgeBlocks.SMOOTH.get().defaultBlockState();
        double[][] ground = new double[18][18];
        for (int x = 0; x < 18; x++) {
            for (int z = 0; z < 18; z++) {
                ground[x][z] = Edge.ground(bx + x - 0.5, bz + z - 0.5);
            }
        }
        boolean post = Math.hypot(bx + 8 - Edge.POST_X, bz + 8 - Edge.POST_Z) < 90, rift = Edge.gap(bx + 8, bz + 8) < 70;
        double[] spike = null;
        for (int cx = Mth.floor((bx + 8.0) / Edge.SPIKE) - 1; cx <= Mth.floor((bx + 8.0) / Edge.SPIKE) + 1; cx++) {
            for (int cz = Mth.floor((bz + 8.0) / Edge.SPIKE) - 1; cz <= Mth.floor((bz + 8.0) / Edge.SPIKE) + 1; cz++) {
                double[] one = Edge.spike(cx, cz);
                if (one != null && Math.hypot(one[0] - bx - 8, one[1] - bz - 8) < one[3] * 1.8 + 14) {
                    spike = one;
                }
            }
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = bx + x, wz = bz + z;
                double g = ground[x + 1][z + 1];
                int top = (int) Math.floor(g);
                double steep = Math.max(Math.abs(ground[x + 2][z + 1] - ground[x][z + 1]), Math.abs(ground[x + 1][z + 2] - ground[x + 1][z]));
                double rough = Edge.noise(wx / 9.0, wz / 9.0, 121);
                boolean rock = steep > 3.4 + rough, beach = top <= Edge.SEA + 1 + (rough > 0.1 ? 1 : 0);
                double bare = Edge.noise(wx / 47.0, wz / 47.0, 122) + 0.3 * rough;
                for (int y = 0; y <= top; y++) {
                    int d = top - y;
                    BlockState state;
                    if (y == 0) {
                        state = Blocks.BEDROCK.defaultBlockState();
                    } else if (rock || d > (beach ? 4 : 3 + (rough > 0.2 ? 1 : 0))) {
                        state = Works.strata(wx, y, wz);
                        int qx = Math.floorDiv(wx, 7), qy = Math.floorDiv(y, 7), qz = Math.floorDiv(wz, 7);
                        double luck = Edge.roll(qx * 31 + qy, qz, 123);
                        if (luck < 0.13) { // гнёзда слюды и обрывки троса
                            int a = Math.floorMod(wx, 7) - 3, b = Math.floorMod(y, 7) - 3, c = Math.floorMod(wz, 7) - 3;
                            if (luck < 0.09 ? a * a + b * b + c * c < 3 : Math.abs(b) == 0 && Math.abs(a - c) < 1) {
                                state = luck < 0.09 ? mica : cable;
                            }
                        }
                    } else if (beach) {
                        state = sand;
                    } else {
                        state = d == 0 && bare < 0.62 ? felt : clay;
                    }
                    pen.set(x, y, z, state);
                }
                if (Edge.gapDown(wx, wz) > 12 || top < 20) {
                    for (int y = top + 1; y <= (top < 20 ? 14 : Edge.SEA); y++) { // на дне спуска вода: падение не убивает
                        pen.set(x, y, z, water);
                    }
                }
                if (post) {
                    double dx = wx + 0.5 - Edge.POST_X, dz = wz + 0.5 - Edge.POST_Z, far = Math.hypot(dx, dz), angle = Math.atan2(dz, dx), n = Edge.noise(wx / 5.0, wz / 5.0, 131);
                    for (int y = Edge.SEA - 4; far < 70 && y < Edge.VAULT + 24; y++) {
                        int kind = Edge.post(y, angle, far, n + 0.5 * Math.sin(y * 0.4 + angle * 5));
                        if (kind > 0) {
                            boolean lamp = kind == 3 && Edge.roll(wx, wz * 3 + y, 132) > 0.955;
                            pen.set(x, y, z, kind == 2 && (y < Edge.SEA + 40 || Edge.noise(wx / 6.0 + y, wz / 6.0, 134) > 0.05) ? felt : kind == 3 && y < Edge.SEA + 40 ? smooth : y < Edge.SEA + 26 ? Works.strata(wx, y, wz) : vault);
                            if (lamp) {
                                pen.set(x, y + 1, z, EdgeBlocks.BUDS.get().defaultBlockState());
                            }
                        }
                    }
                }
                if (rift) {
                    int[] shell = Edge.shell(wx, wz);
                    if (shell != null) {
                        double way = Math.hypot(wx + 0.5 - Edge.POST_X, wz + 0.5 - Edge.POST_Z);
                        for (int y = shell[0]; y <= shell[1]; y++) { // тропу Опоры камень свода не заваливает
                            if (way > Edge.girth(y) + 12 && chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x, y & 15, z).isAir()) {
                                pen.set(x, y, z, vault);
                            }
                        }
                    }
                    int fx = wx - Edge.FALL_X, fz = wz - Edge.FALL_Z;
                    if (Math.abs(fx) <= 4 && (fx == -4 || fx == -1 || fx == 2 || fx == 4 ? fz == 0 : fx == 0 || fx == 1 ? fz == 1 || fz == 0 : fx == 3 && fz == -1)) {
                        for (int y = Edge.SEA + 1; y <= Edge.VAULT + 5; y++) {
                            pen.set(x, y, z, y == Edge.VAULT + 5 ? water : falling);
                        }
                    }
                }
                if (spike != null) {
                    double far = Math.hypot(wx + 0.5 - spike[0], wz + 0.5 - spike[1]) + 2.2 * Edge.noise(wx / 5.0, wz / 5.0, 133);
                    for (int y = (int) (Edge.VAULT - spike[2]); y <= Edge.VAULT + 1; y++) {
                        double t = (Edge.VAULT - y) / spike[2]; // 0 у свода, 1 на кончике
                        double r = spike[3] * (Math.pow(1 - t, 0.8) + 0.7 * Math.exp(-t * 14)) * (1 + 0.13 * Math.sin(y * 0.31) + 0.08 * Math.sin(y * 0.83));
                        if (far < r) {
                            pen.set(x, y, z, vault);
                        }
                    }
                }
            }
        }
        if (neckAt(bx, bz)) {
            neck(bx, bz, (x, y, z, state) -> {
                if (chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x & 15, y & 15, z & 15).isAir()) {
                    pen.set(x & 15, y, z & 15, state);
                }
            });
        }
    }

    /** Куда горло ставит блоки. Занятое место не трогает. */
    public interface Put {
        void set(int x, int y, int z, BlockState state);
    }

    /** Есть ли в этом чанке стены горла. */
    public static boolean neckAt(int bx, int bz) {
        return Edge.gap(bx + 8, bz + 8) < 100;
    }

    /** Горло над расщелиной: стены и верх Опоры. Одинаково для новых чанков и для достройки старых. */
    public static void neck(int bx, int bz, Put put) {
        BlockState felt = EdgeBlocks.FELT.get().defaultBlockState(), vault = EdgeBlocks.VAULT.get().defaultBlockState();
        for (int wx = bx; wx < bx + 16; wx++) {
            for (int wz = bz; wz < bz + 16; wz++) {
                double gap = Edge.gap(wx + 0.5, wz + 0.5), shore = Pit.shore(wx + Pit.MID_X, wz + Pit.MID_Z);
                double dx = wx + 0.5 - Edge.POST_X, dz = wz + 0.5 - Edge.POST_Z, far = Math.hypot(dx, dz), angle = Math.atan2(dz, dx), n = Edge.noise(wx / 5.0, wz / 5.0, 131);
                double fine = Edge.noise(wx / 4.0, wz / 4.0, 142);
                for (int y = Edge.VAULT - 1; y < Edge.HEIGHT; y++) {
                    int kind = far < 70 && y >= Edge.VAULT + 24 ? Edge.post(y, angle, far, n + 0.5 * Math.sin(y * 0.4 + angle * 5)) : 0;
                    if (kind > 0) {
                        put.set(wx, y, wz, kind == 2 && Edge.noise(wx / 6.0 + y, wz / 6.0, 134) > 0.05 ? felt : vault);
                        continue;
                    }
                    double wall = Edge.neck(gap, shore, y), room = far - Edge.girth(y) - 12; // вокруг Опоры и её тропы простор
                    if (wall < -8 || wall > 20 && room > 9) {
                        continue;
                    }
                    wall += 2.4 * Edge.noise(wx / 10.0 + y * 0.06, wz / 10.0 - y * 0.07, 141) + fine + 1.7 * Edge.noise(y / 6.0, (wx + wz) / 50.0, 143);
                    wall = Math.min(wall, room);
                    if (wall >= 0 && wall < 9) {
                        put.set(wx, y, wz, vault);
                    }
                }
            }
        }
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        List<Sites.Site> sites = Sites.near(bx, bz, bx + 15, bz + 15, Sites.REACH);
        Works own = new Works(level, bx, bz, bx + 15, bz + 15), wide = new Works(level, bx - 16, bz - 16, bx + 31, bz + 31);
        for (Sites.Site site : sites) {
            own.site(site);
        }
        trees(wide, sites, bx, bz, 14, 401);
        shrubs(wide, sites, bx, bz);
        PostWorks.chunk(level, 1, bx, bz);
        plants(own, bx, bz);
    }

    private static boolean clear(List<Sites.Site> sites, int x, int z) {
        if (Posts.near(1, x, z, 17) || Math.hypot(x - Edge.POST_X, z - Edge.POST_Z) < 62 || Math.hypot(x - Edge.VIEW_X - 9, z - Edge.VIEW_Z + 14) < 30 || Edge.gapDown(x, z) < 9 || Math.abs(x - Edge.FALL_X) < 9 && Math.abs(z - Edge.FALL_Z) < 9) {
            return false;
        }
        for (Sites.Site site : sites) {
            if (Math.hypot(x - site.x(), z - site.z()) < site.kind().clear) {
                return false;
            }
        }
        return true;
    }

    private static boolean flat(int x, int z, int y) {
        return y > Edge.SEA + 1 && Math.abs(Edge.top(x + 2, z) - y) < 3 && Math.abs(Edge.top(x - 2, z) - y) < 3 && Math.abs(Edge.top(x, z + 2) - y) < 3 && Math.abs(Edge.top(x, z - 2) - y) < 3;
    }

    /** Парусные деревья: не ближе 7 блоков друг к другу, чтобы прошёл робот. */
    private static void trees(Works works, List<Sites.Site> sites, int bx, int bz, int cell, int seed) {
        for (int cx = Math.floorDiv(bx, cell); cx <= Math.floorDiv(bx + 15, cell); cx++) {
            for (int cz = Math.floorDiv(bz, cell); cz <= Math.floorDiv(bz + 15, cell); cz++) {
                int x = cx * cell + (int) (Edge.roll(cx, cz, seed) * 7), z = cz * cell + (int) (Edge.roll(cx, cz, seed + 1) * 7);
                if (x < bx || x > bx + 15 || z < bz || z > bz + 15) {
                    continue;
                }
                double woods = Edge.woods(x, z) + 0.25 * Edge.lit(x, z);
                if (Edge.roll(cx, cz, seed + 2) > 0.05 + 0.95 * Edge.step(0.02, 0.4, woods)) {
                    continue;
                }
                int y = Edge.top(x, z);
                if (flat(x, z, y) && clear(sites, x, z)) {
                    double size = Edge.roll(cx, cz, seed + 3);
                    works.sail(x, y + 1, z, 12 + (int) (17 * size * size + 5 * Math.max(0, woods)), Edge.hash(cx, cz, seed + 4));
                }
            }
        }
    }

    /** Узловник: опушки и густые рощи, куда робот не пролезет. */
    private static void shrubs(Works works, List<Sites.Site> sites, int bx, int bz) {
        int cell = 8;
        for (int cx = Math.floorDiv(bx, cell); cx <= Math.floorDiv(bx + 15, cell); cx++) {
            for (int cz = Math.floorDiv(bz, cell); cz <= Math.floorDiv(bz + 15, cell); cz++) {
                int x = cx * cell + (int) (Edge.roll(cx, cz, 411) * 6), z = cz * cell + (int) (Edge.roll(cx, cz, 412) * 6);
                double thick = Edge.noise(x / 70.0, z / 70.0, 413);
                if (Edge.roll(cx, cz, 414) > 0.025 + 0.55 * Edge.step(0.3, 0.55, thick)) {
                    continue;
                }
                int y = Edge.top(x, z);
                if (flat(x, z, y) && clear(sites, x, z) && works.get(x, y + 1, z).isAir()) {
                    works.knot(x, y + 1, z, Edge.hash(cx, cz, 415));
                }
            }
        }
    }

    private static void plants(Works works, int bx, int bz) {
        BlockState plume = EdgeBlocks.PLUME.get().defaultBlockState(), buds = EdgeBlocks.BUDS.get().defaultBlockState();
        for (int x = bx; x < bx + 16; x++) {
            for (int z = bz; z < bz + 16; z++) {
                double luck = Edge.roll(x, z, 421), field = Edge.noise(x / 31.0, z / 31.0, 422), lit = Edge.lit(x, z);
                double grass = 0.02 + 0.2 * Edge.step(0.05, 0.6, field) + 0.06 * lit, glow = 0.0015 + 0.05 * Edge.step(0.45, 0.75, Edge.noise(x / 22.0, z / 22.0, 423)) + 0.012 * lit;
                if (luck > grass + glow) {
                    continue;
                }
                int y = Edge.top(x, z);
                if (y > Edge.SEA && works.get(x, y, z).is(EdgeBlocks.FELT.get()) && works.get(x, y + 1, z).isAir()) {
                    works.set(x, y + 1, z, luck < glow ? buds : plume);
                }
            }
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int top = Edge.top(x, z) + 1;
        return type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG ? top : Math.max(top, Edge.SEA + 1);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[Math.max(Edge.top(x, z), Edge.SEA) + 1];
        Arrays.fill(column, Blocks.WATER.defaultBlockState());
        Arrays.fill(column, 0, Edge.top(x, z) + 1, EdgeBlocks.WINDSTONE.get().defaultBlockState());
        return new NoiseColumn(0, column);
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {}

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {}

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return Edge.SEA + 20;
    }

    @Override
    public int getGenDepth() {
        return Edge.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return Edge.SEA;
    }

    @Override
    public int getMinY() {
        return 0;
    }
}

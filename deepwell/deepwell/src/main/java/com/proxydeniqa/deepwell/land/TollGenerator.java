package com.proxydeniqa.deepwell.land;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** Собирает слой 2 по чанкам: форма из Toll, места из TollSites, строит TollWorks. Сид мира не участвует: карта одна и та же. */
public final class TollGenerator extends EdgeGenerator {
    public static final MapCodec<TollGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, i.stable(TollGenerator::new)));

    public TollGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    void fill(ChunkAccess chunk) {
        Pen pen = new Pen(chunk);
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        BlockState moss = TollBlocks.MOSS.get().defaultBlockState(), silt = TollBlocks.SILT.get().defaultBlockState(), crumb = TollBlocks.CRUMB.get().defaultBlockState(), vault = TollBlocks.VAULT.get().defaultBlockState(), smooth = TollBlocks.SMOOTH.get().defaultBlockState(),
                water = Blocks.WATER.defaultBlockState(), falling = water.setValue(LiquidBlock.LEVEL, 8), copper = TollBlocks.COPPER_ORE.get().defaultBlockState(), porcelain = TollBlocks.PORCELAIN_ORE.get().defaultBlockState();
        double[][] ground = new double[18][18];
        for (int x = 0; x < 18; x++) {
            for (int z = 0; z < 18; z++) {
                ground[x][z] = Toll.ground(bx + x - 0.5, bz + z - 0.5);
            }
        }
        double mx = bx + 8 - Toll.MID_X, mz = bz + 8 - Toll.MID_Z;
        boolean post = Math.hypot(mx - Toll.POST_X, mz - Toll.POST_Z) < 75, rift = Toll.gap(bx + 8, bz + 8) < 70;
        double[] bell = null;
        for (double[] one : Toll.BELLS) {
            if (Math.hypot(one[0] - mx, one[1] - mz) < one[3] + 14) {
                bell = one;
            }
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = bx + x, wz = bz + z;
                int top = (int) Math.floor(ground[x + 1][z + 1]);
                double steep = Math.max(Math.abs(ground[x + 2][z + 1] - ground[x][z + 1]), Math.abs(ground[x + 1][z + 2] - ground[x + 1][z]));
                double rough = Edge.noise(wx / 9.0, wz / 9.0, 721);
                boolean rock = steep > 3.2 + rough, beach = top <= Edge.SEA + 1 + (rough > 0.05 ? 1 : 0);
                double bare = Edge.noise(wx / 47.0, wz / 47.0, 722) + 0.3 * rough;
                for (int y = 0; y <= top; y++) {
                    int d = top - y;
                    BlockState state;
                    if (y == 0) {
                        state = Blocks.BEDROCK.defaultBlockState();
                    } else if (rock || d > (beach ? 3 : 3 + (rough > 0.2 ? 1 : 0))) {
                        state = TollWorks.strata(wx, y, wz);
                        int qx = Math.floorDiv(wx, 7), qy = Math.floorDiv(y, 7), qz = Math.floorDiv(wz, 7);
                        double luck = Edge.roll(qx * 31 + qy, qz, 723);
                        if (luck < 0.14) { // гнёзда звонкой меди и линзы фарфора
                            int a = Math.floorMod(wx, 7) - 3, b = Math.floorMod(y, 7) - 3, c = Math.floorMod(wz, 7) - 3;
                            if (luck < 0.085 ? a * a + b * b + c * c < 3 : a * a + 3 * b * b + c * c < 5) {
                                state = luck < 0.085 ? copper : porcelain;
                            }
                        }
                    } else if (beach) {
                        state = crumb;
                    } else {
                        state = d == 0 && bare < 0.66 ? moss : silt;
                    }
                    pen.set(x, y, z, state);
                }
                for (int y = top + 1; y <= Edge.SEA; y++) {
                    pen.set(x, y, z, water);
                }
                if (post) {
                    double dx = wx + 0.5 - Toll.MID_X - Toll.POST_X, dz = wz + 0.5 - Toll.MID_Z - Toll.POST_Z, n = Edge.noise(wx / 5.0, wz / 5.0, 731);
                    for (int y = Edge.SEA - 4; Math.hypot(dx, dz) < 62 && y < Edge.VAULT + 24; y++) {
                        int kind = Toll.post(y, dx, dz, n);
                        if (kind > 0) {
                            // выше 40 блоков - камень, который пропускает свет: иначе внизу лежала бы вечная тень
                            boolean low = y < Edge.SEA + 40;
                            pen.set(x, y, z, kind == 2 && (low || Edge.noise(wx / 6.0 + y, wz / 6.0, 732) > 0.05) ? moss : (kind == 3 || kind == 4) && low ? smooth : y < Edge.SEA + 26 ? TollWorks.strata(wx, y, wz) : vault);
                            if (kind == 3 && Edge.roll(wx, wz * 3 + y, 733) > 0.94) {
                                pen.set(x, y + 1, z, TollBlocks.SHROOM.get().defaultBlockState());
                            }
                        }
                    }
                }
                if (rift) {
                    int[] shell = Toll.shell(wx, wz);
                    if (shell != null) {
                        double way = Math.hypot(wx + 0.5 - Toll.MID_X - Toll.POST_X, wz + 0.5 - Toll.MID_Z - Toll.POST_Z);
                        for (int y = shell[0]; y <= shell[1]; y++) { // тропу Органа камень свода не заваливает
                            if (way > Toll.girth(y) + 9 && chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x, y & 15, z).isAir()) {
                                pen.set(x, y, z, vault);
                            }
                        }
                    }
                    int fx = wx - Toll.MID_X - Toll.FALL_X, fz = wz - Toll.MID_Z - Toll.FALL_Z;
                    if (Math.abs(fx) <= 2 && (fz == 0 || fz == 1 && fx > -2 && fx < 2)) {
                        for (int y = Edge.SEA + 1; y <= Edge.VAULT + 5; y++) {
                            pen.set(x, y, z, y == Edge.VAULT + 5 ? water : falling);
                        }
                    }
                }
                if (bell != null) {
                    double far = Math.hypot(wx + 0.5 - Toll.MID_X - bell[0], wz + 0.5 - Toll.MID_Z - bell[1]), length = Edge.VAULT - bell[2];
                    if (far < bell[3] + 2) {
                        for (int y = (int) bell[2]; y <= Edge.VAULT + 1; y++) {
                            double t = (Edge.VAULT - y) / length, r = bell[3] * Toll.bell(t) + (t > 0.95 || Math.abs(t - 0.62) < 0.02 || Math.abs(t - 0.36) < 0.02 ? 1 : 0) + 0.8 * rough;
                            if (far < r && (far > r - 3.2 || t < 0.4)) {
                                pen.set(x, y, z, vault);
                            }
                        }
                        double tongue = bell[3] * 0.2; // язык колокола
                        for (int y = (int) bell[2] - 5; y < Edge.VAULT - length * 0.4; y++) {
                            double ball = Math.hypot(far, y - bell[2] - 3);
                            if (far < 1.3 || ball < tongue) {
                                pen.set(x, y, z, vault);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        List<TollSites.Site> sites = TollSites.near(bx, bz, bx + 15, bz + 15, TollSites.REACH);
        TollWorks own = new TollWorks(level, bx, bz, bx + 15, bz + 15), wide = new TollWorks(level, bx - 16, bz - 16, bx + 31, bz + 31);
        for (TollSites.Site site : sites) {
            own.site(site);
        }
        trees(wide, sites, bx, bz);
        tubes(wide, sites, bx, bz);
        PostWorks.chunk(level, 2, bx, bz);
        plants(own, bx, bz);
    }

    private static boolean clear(List<TollSites.Site> sites, int x, int z) {
        double lx = x - Toll.MID_X, lz = z - Toll.MID_Z, vx = Toll.VIEW_X - lx, vz = Toll.VIEW_Z - lz;
        double wx = Toll.POST_X - Toll.VIEW_X, wz = Toll.POST_Z - Toll.VIEW_Z, way = Math.hypot(wx, wz), along = -(vx * wx + vz * wz) / way, side = Math.abs(vx * wz - vz * wx) / way;
        if (Posts.near(2, x, z, 20) || Math.hypot(lx - Toll.POST_X, lz - Toll.POST_Z) < 64 || along > -12 && along < 60 && side < 12 + along * 0.35 || Math.hypot(lx - Toll.FALL_X, lz - Toll.FALL_Z) < 9) {
            return false;
        }
        for (TollSites.Site site : sites) {
            if (Math.hypot(x - site.x(), z - site.z()) < site.kind().clear) {
                return false;
            }
        }
        return true;
    }

    private static boolean flat(int x, int z, int y) {
        return y > Edge.SEA + 1 && Math.abs(Toll.top(x + 2, z) - y) < 3 && Math.abs(Toll.top(x - 2, z) - y) < 3 && Math.abs(Toll.top(x, z + 2) - y) < 3 && Math.abs(Toll.top(x, z - 2) - y) < 3;
    }

    /** Колокольные деревья стоят просторно: клетка 18, между стволами не меньше 8 блоков, робот проходит под чашами. */
    private static void trees(TollWorks works, List<TollSites.Site> sites, int bx, int bz) {
        int cell = Toll.CELL;
        for (int cx = Math.floorDiv(bx, cell); cx <= Math.floorDiv(bx + 15, cell); cx++) {
            for (int cz = Math.floorDiv(bz, cell); cz <= Math.floorDiv(bz + 15, cell); cz++) {
                int[] tree = Toll.tree(cx, cz);
                if (tree == null || tree[0] < bx || tree[0] > bx + 15 || tree[1] < bz || tree[1] > bz + 15) {
                    continue;
                }
                int y = Toll.top(tree[0], tree[1]);
                if (flat(tree[0], tree[1], y) && clear(sites, tree[0], tree[1])) {
                    works.bell(tree[0], y + 1, tree[1], tree[2], Edge.hash(cx, cz, 745));
                }
            }
        }
    }

    /** Трубчатник: у воды и густыми рощами, куда робот не пролезет. */
    private static void tubes(TollWorks works, List<TollSites.Site> sites, int bx, int bz) {
        int cell = 9;
        for (int cx = Math.floorDiv(bx, cell); cx <= Math.floorDiv(bx + 15, cell); cx++) {
            for (int cz = Math.floorDiv(bz, cell); cz <= Math.floorDiv(bz + 15, cell); cz++) {
                int x = cx * cell + (int) (Edge.roll(cx, cz, 751) * 7), z = cz * cell + (int) (Edge.roll(cx, cz, 752) * 7);
                if (x < bx || x > bx + 15 || z < bz || z > bz + 15) {
                    continue;
                }
                int y = Toll.top(x, z);
                double thick = Edge.noise(x / 70.0, z / 70.0, 753);
                if (Edge.roll(cx, cz, 754) > 0.02 + 0.5 * Edge.step(0.32, 0.55, thick) + (y < Edge.SEA + 5 ? 0.1 : 0)) {
                    continue;
                }
                if (flat(x, z, y) && clear(sites, x, z) && works.get(x, y + 1, z).isAir()) {
                    works.tube(x, y + 1, z, Edge.hash(cx, cz, 755));
                }
            }
        }
    }

    private static void plants(TollWorks works, int bx, int bz) {
        BlockState grass = TollBlocks.GRASS.get().defaultBlockState(), shroom = TollBlocks.SHROOM.get().defaultBlockState(), sporer = TollBlocks.SPORER.get().defaultBlockState();
        for (int x = bx; x < bx + 16; x++) {
            for (int z = bz; z < bz + 16; z++) {
                double luck = Edge.roll(x, z, 761), lit = Toll.lit(x, z);
                double shine = 0.0025 + 0.05 * Edge.step(0.42, 0.75, Edge.noise(x / 21.0, z / 21.0, 762)), spores = 0.0025 + 0.045 * Edge.step(0.42, 0.75, Edge.noise(x / 26.0, z / 26.0, 763)) + 0.01 * lit;
                double field = 0.012 + 0.2 * Edge.step(0.05, 0.6, Edge.noise(x / 33.0, z / 33.0, 764)) + 0.05 * lit;
                if (luck > shine + spores + field) {
                    continue;
                }
                int y = Toll.top(x, z);
                if (y > Edge.SEA && works.get(x, y, z).is(TollBlocks.MOSS.get()) && works.get(x, y + 1, z).isAir()) {
                    works.set(x, y + 1, z, luck < shine ? shroom : luck < shine + spores ? sporer : grass);
                }
            }
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int top = Toll.top(x, z) + 1;
        return type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG ? top : Math.max(top, Edge.SEA + 1);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[Math.max(Toll.top(x, z), Edge.SEA) + 1];
        Arrays.fill(column, Blocks.WATER.defaultBlockState());
        Arrays.fill(column, 0, Toll.top(x, z) + 1, TollBlocks.HUMSTONE.get().defaultBlockState());
        return new NoiseColumn(0, column);
    }
}

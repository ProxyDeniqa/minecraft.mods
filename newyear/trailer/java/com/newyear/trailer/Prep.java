package com.newyear.trailer;

import com.mojang.logging.LogUtils;
import com.newyear.ModBlocks;
import com.newyear.Winter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;

/** Находит деревню, ровняет рядом площадку и ставит на ней домик с ёлкой. Координаты кладёт в trailer.txt. */
@EventBusSubscriber(modid = "newyear")
public final class Prep {
    private static int tick;
    private static ServerLevel level;

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) throws Exception {
        if (!Boolean.getBoolean("newyear.trailerprep") || ++tick != 20) return;
        var server = event.getServer();
        level = server.overworld();
        try {
            build();
            LogUtils.getLogger().info("TRAILERPREP DONE");
        } catch (Throwable t) {
            LogUtils.getLogger().error("TRAILERPREP failed", t);
        }
        server.halt(false);
    }

    private static int top(int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private static void build() throws Exception {
        var rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        BlockPos v = level.findNearestMapStructure(StructureTags.ON_TAIGA_VILLAGE_MAPS, BlockPos.ZERO, 100, false);
        if (v == null) v = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false);
        int vx = v.getX(), vz = v.getZ();
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) level.getChunk((vx >> 4) + x, (vz >> 4) + z);
        // самое ровное место рядом, но не поверх домов
        double best = 1e9;
        int sx = vx + 60, sz = vz, g = 70;
        for (int dx = -88; dx <= 88; dx += 8) for (int dz = -88; dz <= 88; dz += 8) {
            double d = Math.hypot(dx, dz);
            if (d < 45 || d > 90) continue;
            int lo = 999, hi = -999, sum = 0, n = 0, bad = 0;
            for (int x = -24; x <= 24; x += 4) for (int z = -16; z <= 16; z += 4) {
                int h = top(vx + dx + x, vz + dz + z);
                BlockPos p = new BlockPos(vx + dx + x, h - 1, vz + dz + z);
                if (!level.getFluidState(p).isEmpty()) bad++;
                if (level.structureManager().getStructureWithPieceAt(p, StructureTags.VILLAGE).isValid()) bad += 3;
                lo = Math.min(lo, h); hi = Math.max(hi, h); sum += h; n++;
            }
            double score = hi - lo + bad * 3 + d * 0.05D;
            if (score < best) { best = score; sx = vx + dx; sz = vz + dz; g = sum / n; }
        }
        for (int x = -32; x <= 32; x++) for (int z = -22; z <= 22; z++) {
            boolean floor = Math.abs(x) <= 25 && Math.abs(z) <= 15;
            for (int y = 30; y >= 0; y--) if (floor || y > 3 || level.getBlockState(new BlockPos(sx + x, g + y, sz + z)).is(net.minecraft.tags.BlockTags.LOGS)) set(sx + x, g + y, sz + z, Blocks.AIR.defaultBlockState());
            if (floor) for (int y = 1; y <= 6; y++) set(sx + x, g - y, sz + z, (y == 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState());
        }
        cabin(sx, g, sz);
        Winter.get(level.getServer()).setOn(level.getServer(), false);
        Files.writeString(Path.of("trailer.txt"), vx + " " + top(vx, vz) + " " + vz + " " + sx + " " + g + " " + sz);
        LogUtils.getLogger().info("TRAILERPREP village {} site {} {} {} score {}", v, sx, g, sz, best);
    }

    private static void cabin(int ox, int g, int oz) {
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState(), wall = Blocks.SPRUCE_PLANKS.defaultBlockState(), roof = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int x = -5; x <= 5; x++) for (int z = -12; z <= -6; z++) for (int y = 0; y < 4; y++) {
            boolean ex = Math.abs(x) == 5, ez = z == -12 || z == -6;
            if (ex && ez) set(ox + x, g + y, oz + z, log);
            else if (ex || ez) set(ox + x, g + y, oz + z, wall);
        }
        for (int x : new int[]{-3, -2, 2, 3}) for (int y = 1; y <= 2; y++) set(ox + x, g + y, oz - 6, Blocks.YELLOW_STAINED_GLASS.defaultBlockState());
        for (int x : new int[]{-3, 0, 3}) set(ox + x, g + 2, oz - 8, Blocks.GLOWSTONE.defaultBlockState());
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(ox, g, oz - 6, door);
        set(ox, g + 1, oz - 6, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int i = 0; i <= 4; i++) for (int x = -6; x <= 6; x++) {
            set(ox + x, g + 4 + i, oz - 5 - i, roof);
            set(ox + x, g + 4 + i, oz - 13 + i, roof);
            if (Math.abs(x) == 5) for (int z = -12 + i; z <= -6 - i; z++) set(ox + x, g + 4 + i, oz + z, wall);
        }
        BlockState garland = ModBlocks.GARLAND.get().defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.NORTH), true);
        for (int x = -5; x <= 5; x++) set(ox + x, g + 3, oz - 5, garland);
        for (int x : new int[]{-1, 1}) set(ox + x, g + 1, oz - 5, ModBlocks.WREATH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int s : new int[]{-7, 7}) for (int y = 0; y < 3; y++) set(ox + s, g + y, oz - 3, ModBlocks.CANDY.get().defaultBlockState());
        for (int s : new int[]{-7, 7}) set(ox + s, g + 3, oz - 3, Blocks.LANTERN.defaultBlockState());
        BlockPos tree = new BlockPos(ox + 4, g, oz - 2);
        Block t = ModBlocks.TREE.get();
        level.setBlock(tree, t.defaultBlockState(), 2);
        t.setPlacedBy(level, tree, t.defaultBlockState(), null, ItemStack.EMPTY);
        set(ox + 2, g, oz - 1, ModBlocks.GIFT_RED.get().defaultBlockState());
        set(ox + 5, g, oz, ModBlocks.GIFT_BLUE.get().defaultBlockState());
        set(ox + 3, g, oz, ModBlocks.GIFT_GREEN.get().defaultBlockState());
        set(ox + 6, g, oz - 2, ModBlocks.GIFT_RED.get().defaultBlockState());
    }

    private Prep() {}
}

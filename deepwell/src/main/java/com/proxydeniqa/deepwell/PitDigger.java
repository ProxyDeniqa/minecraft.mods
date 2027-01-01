package com.proxydeniqa.deepwell;

import com.mojang.logging.LogUtils;
import com.proxydeniqa.deepwell.land.EdgeBlocks;
import com.proxydeniqa.deepwell.land.Pit;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/** Один раз делает из озера вход в бездну: /deepwell pit dig. Чанк за чанком, чтобы сервер не замер. Продолжает сам, если сервер выключили посередине. */
final class PitDigger {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Сколько миллисекунд за тик можно копать. */
    private static final int SPEED = 35;
    private static final int CX0 = (Pit.X0 >> 4) - 1, CZ0 = (Pit.Z0 >> 4) - 1, CW = Pit.W / 16 + 2, CL = Pit.L / 16 + 3;
    /** Дорога у юго-западного берега: сюда ставим могилы и сундуки со дна. */
    private static final int SAVE_X = -192, SAVE_Z = 150;
    private static int players;

    /** next: -1 не начато, меньше CW * CL - копаем, дальше готово. */
    static final class State extends SavedData {
        int next = -1, saved;

        boolean open() {
            return next >= CW * CL;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Next", next);
            tag.putInt("Saved", saved);
            return tag;
        }

        static State load(CompoundTag tag, HolderLookup.Provider registries) {
            State state = new State();
            state.next = tag.getInt("Next");
            state.saved = tag.getInt("Saved");
            return state;
        }
    }

    static State state(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(State::new, State::load), "deepwell_pit");
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new DeepNetwork.Hole(state(player.server).open()));
            }
        });
    }

    /** Без слова dig только рассказывает, что будет. */
    static int command(CommandSourceStack source, boolean dig) {
        State state = state(source.getServer());
        if (state.next >= 0) {
            source.sendSuccess(() -> Component.translatable(state.open() ? "message.deepwell.pit_open" : "message.deepwell.pit_goes", 100 * state.next / (CW * CL)), false);
            return 1;
        }
        // Тот ли это мир: в пяти местах должна стоять вода озера.
        ServerLevel level = source.getServer().overworld();
        int water = 0;
        for (int[] at : new int[][] {{-98, 63}, {-160, 60}, {-40, 60}, {-98, 10}, {-98, 130}}) {
            level.getChunk(at[0] >> 4, at[1] >> 4);
            water += level.getFluidState(new BlockPos(at[0], Pit.RIM, at[1])).isEmpty() ? 0 : 1;
        }
        if (water < 4) {
            source.sendFailure(Component.translatable("message.deepwell.pit_wrong"));
            return 0;
        }
        if (!dig) {
            source.sendSuccess(() -> Component.translatable("message.deepwell.pit_ask"), false);
            return 1;
        }
        state.next = 0;
        state.setDirty();
        say(source.getServer(), Component.translatable("message.deepwell.pit_start"));
        return 1;
    }

    private static void say(MinecraftServer server, Component text) {
        server.getPlayerList().broadcastSystemMessage(text, false);
    }

    private static void tick(MinecraftServer server) {
        State state = state(server);
        if (state.next < 0 || state.open()) {
            return;
        }
        long end = System.nanoTime() + SPEED * 1_000_000L;
        if (state.next == 0) {
            cool(server.overworld());
        }
        do {
            int was = 10 * state.next / (CW * CL);
            chunk(server.overworld(), state, CX0 + state.next / CL, CZ0 + state.next % CL);
            state.next++;
            state.setDirty();
            int now = 10 * state.next / (CW * CL);
            if (now != was && now < 10) {
                say(server, Component.translatable("message.deepwell.pit_goes", now * 10));
            }
        } while (!state.open() && System.nanoTime() < end);
        if (state.open()) {
            // На пляже ступени слишком круты для пешего: прокладываем пологие. {x, верхний блок, z}
            for (int[] one : new int[][] {{19, 73, 48}, {19, 72, 49}, {20, 72, 49}, {20, 73, 50}, {21, 74, 50}}) {
                for (int y = one[1] + 1; y <= one[1] + 4; y++) {
                    server.overworld().setBlock(new BlockPos(one[0], y, one[2]), Blocks.AIR.defaultBlockState(), 2);
                }
                server.overworld().setBlock(new BlockPos(one[0], one[1], one[2]), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
            say(server, Component.translatable("message.deepwell.pit_done", state.saved));
            PacketDistributor.sendToAllPlayers(new DeepNetwork.Hole(true));
            LOGGER.info("[deepwell] pit is open, {} graves and chests moved to {} {}", state.saved, SAVE_X, SAVE_Z);
        }
    }

    private static void chunk(ServerLevel level, State state, int cx, int cz) {
        boolean touches = false;
        for (int i = 0; i < 256 && !touches; i++) {
            touches = Pit.shore(cx * 16 + (i & 15), cz * 16 + (i >> 4)) > -5;
        }
        if (!touches) {
            return;
        }
        LevelChunk chunk = level.getChunk(cx, cz);
        for (BlockPos pos : List.copyOf(chunk.getBlockEntities().keySet())) {
            if (pos.getY() <= Pit.TOP && pos.getY() >= Pit.DARK - 2 && Pit.open(pos.getX(), pos.getY(), pos.getZ())) {
                rescue(level, state, pos);
            }
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockPos> wake = new ArrayList<>();
        BlockState air = Blocks.AIR.defaultBlockState(), dark = EdgeBlocks.DARK.get().defaultBlockState();
        for (int x = cx * 16; x < cx * 16 + 16; x++) {
            for (int z = cz * 16; z < cz * 16 + 16; z++) {
                double shore = Pit.shore(x, z);
                if (shore <= -5) {
                    continue;
                }
                // Берег выше прежней воды: внутри дыры снимаем низкие отмели, высокие скалы и постройки не трогаем.
                boolean low = shore > 0 && level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) <= Pit.TOP + 40;
                for (int y = Pit.TOP; y >= Pit.DARK - 2; y--) {
                    pos.set(x, y, z);
                    BlockState old = chunk.getBlockState(pos);
                    BlockState now = old;
                    if (shore > 0 && y == Pit.DARK) {
                        now = dark;
                    } else if (y > Pit.DARK && Pit.open(x, y, z)) {
                        now = y <= Pit.RIM || low ? air : old;
                    } else if (y <= Pit.RIM + 1) {
                        now = seal(old, x, y, z, shore > 3.6);
                    }
                    if (now != old) {
                        chunk.setBlockState(pos, now, false);
                    }
                    if (y > Pit.RIM && now == old && !old.getFluidState().isEmpty() && shore > -3) {
                        wake.add(pos.immutable()); // ручьи и лава с берега потекут вниз
                    }
                }
            }
        }
        chunk.setUnsaved(true);
        for (BlockPos one : wake) {
            level.scheduleTick(one, level.getFluidState(one).getType(), 40);
        }
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
            player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
        }
    }

    /** Лава с берега полилась бы прямо на тропу. Такие потоки застывают в магму, остальные текут в бездну. */
    private static void cool(ServerLevel level) {
        java.util.ArrayDeque<BlockPos> flow = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (int x = Pit.X0; x < Pit.X0 + Pit.W; x++) {
            for (int z = Pit.Z0; z < Pit.Z0 + Pit.L; z++) {
                double shore = Pit.shore(x, z);
                for (int y = Pit.RIM + 1; shore > -9 && Pit.trail(x, z) && y < 116; y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (level.getBlockState(at).is(Blocks.LAVA) && seen.add(at)) {
                        flow.add(at);
                    }
                }
            }
        }
        while (!flow.isEmpty() && seen.size() < 6000) {
            BlockPos at = flow.poll();
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (next.getY() > Pit.RIM && !seen.contains(next) && level.getBlockState(next).is(Blocks.LAVA)) {
                    seen.add(next.immutable());
                    flow.add(next.immutable());
                }
            }
        }
        for (BlockPos at : seen) {
            level.setBlock(at, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Стена: вода и лава становятся камнем, чтобы ничего не затекло обратно. Выступы, где раньше была вода или пещера, тоже каменные. */
    private static BlockState seal(BlockState old, int x, int y, int z, boolean ledge) {
        boolean wet = !old.getFluidState().isEmpty();
        if (wet && old.hasProperty(BlockStateProperties.WATERLOGGED) && !ledge) {
            return old.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        if (!wet && !(ledge && (old.isAir() || old.canBeReplaced()))) {
            return old;
        }
        double n = com.proxydeniqa.deepwell.land.Edge.noise(x / 6.0 + y * 0.2, z / 6.0, 921);
        if (y < 4 + 3 * n) {
            return (n > 0.45 ? Blocks.TUFF : y < -30 && n < -0.35 ? EdgeBlocks.WINDSTONE.get() : Blocks.DEEPSLATE).defaultBlockState();
        }
        return (n > 0.4 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    /** Могилы, сундуки и всё, где могут лежать вещи, переезжает на берег вместе с содержимым. */
    private static void rescue(ServerLevel level, State state, BlockPos from) {
        BlockEntity old = level.getBlockEntity(from);
        BlockState block = level.getBlockState(from);
        String name = BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString();
        if (old == null || name.startsWith("minecraft:sculk") || name.equals("minecraft:spawner")) {
            return;
        }
        BlockPos to = free(level, state);
        if (to == null) {
            LOGGER.error("[deepwell] no room on the shore for {} from {}", name, from);
            return;
        }
        CompoundTag inside = old.saveWithFullMetadata(level.registryAccess());
        inside.putInt("x", to.getX());
        inside.putInt("y", to.getY());
        inside.putInt("z", to.getZ());
        if (block.hasProperty(BlockStateProperties.WATERLOGGED)) {
            block = block.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        if (block.hasProperty(BlockStateProperties.CHEST_TYPE)) {
            block = block.setValue(BlockStateProperties.CHEST_TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE);
        }
        level.setBlock(to, block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockEntity fresh = level.getBlockEntity(to);
        if (fresh == null) {
            level.setBlock(to, Blocks.AIR.defaultBlockState(), 2);
            LOGGER.error("[deepwell] could not move {} from {}", name, from);
            return;
        }
        fresh.loadWithComponents(inside, level.registryAccess());
        fresh.setChanged();
        level.sendBlockUpdated(to, block, block, 2);
        // На старом месте убираем без выпадения: вещи уже наверху.
        level.getChunkAt(from).removeBlockEntity(from);
        level.getChunkAt(from).setBlockState(from, Blocks.AIR.defaultBlockState(), true);
        state.saved++;
        LOGGER.info("[deepwell] moved {} from {} to {}", name, from.toShortString(), to.toShortString());
    }

    @Nullable
    private static BlockPos free(ServerLevel level, State state) {
        for (int i = 0; i < 160; i++) {
            int x = SAVE_X + i % 8 * 2, z = SAVE_Z + i / 8 * 2;
            level.getChunk(x >> 4, z >> 4);
            int y = 130; // над берегом на высоте 227 висит дорога: ищем землю под ней
            while (y > Pit.RIM && !level.getBlockState(new BlockPos(x, y - 1, z)).blocksMotion()) {
                y--;
            }
            BlockPos at = new BlockPos(x, y, z);
            if (Pit.shore(x, z) < -4 && level.getBlockState(at).canBeReplaced() && level.getBlockState(at.above()).canBeReplaced() && level.getFluidState(at).is(Fluids.EMPTY)
                    && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && level.getBlockEntity(at.below()) == null) {
                return at;
            }
        }
        return null;
    }

    private PitDigger() {}
}

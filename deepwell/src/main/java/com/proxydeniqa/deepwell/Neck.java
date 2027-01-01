package com.proxydeniqa.deepwell;

import com.proxydeniqa.deepwell.land.EdgeGenerator;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Достраивает горло над расщелиной в чанках слоя 1, которые открыли до версии 0.6. Каждый чанк один раз, только в пустоту: чужие постройки и всё сломанное потом не трогает. */
final class Neck {
    private static final LongArrayFIFOQueue QUEUE = new LongArrayFIFOQueue();

    static final class Done extends SavedData {
        final LongOpenHashSet chunks = new LongOpenHashSet();

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLongArray("Chunks", chunks.toLongArray());
            return tag;
        }

        static Done load(CompoundTag tag, HolderLookup.Provider registries) {
            Done done = new Done();
            for (long one : tag.getLongArray("Chunks")) {
                done.chunks.add(one);
            }
            return done;
        }
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> { // менять чанк прямо в этом событии нельзя: только запоминаем
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == DeepwellMod.LAYER_1) {
                ChunkPos pos = event.getChunk().getPos();
                if (EdgeGenerator.neckAt(pos.getMinBlockX(), pos.getMinBlockZ())) {
                    synchronized (QUEUE) {
                        QUEUE.enqueue(pos.toLong());
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            synchronized (QUEUE) {
                QUEUE.clear();
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            ServerLevel level = event.getServer().getLevel(DeepwellMod.LAYER_1);
            long end = System.nanoTime() + 12_000_000L;
            while (level != null && System.nanoTime() < end) {
                long next;
                synchronized (QUEUE) {
                    if (QUEUE.isEmpty()) {
                        return;
                    }
                    next = QUEUE.dequeueLong();
                }
                build(level, next);
            }
        });
    }

    private static void build(ServerLevel level, long at) {
        Done done = level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Done::new, Done::load), "deepwell_neck");
        ChunkPos pos = new ChunkPos(at);
        LevelChunk chunk = done.chunks.contains(at) ? null : level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) { // уже готов или успел выгрузиться: загрузится - встанет в очередь снова
            return;
        }
        int[] count = {0};
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
        EdgeGenerator.neck(pos.getMinBlockX(), pos.getMinBlockZ(), (x, y, z, state) -> {
            if (chunk.getBlockState(spot.set(x, y, z)).isAir()) {
                chunk.setBlockState(spot, state, false);
                count[0]++;
            }
        });
        done.chunks.add(at);
        done.setDirty();
        if (count[0] > 0) {
            chunk.setUnsaved(true);
            for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(pos, false)) {
                player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
            }
        }
    }

    private Neck() {}
}

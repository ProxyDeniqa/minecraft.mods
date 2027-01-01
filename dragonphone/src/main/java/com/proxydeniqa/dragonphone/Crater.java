package com.proxydeniqa.dragonphone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Кратер от метеора. Проламывается кольцами от середины к краю за несколько тиков, поэтому видно, как идёт удар. */
final class Crater {
    private static final int TICKS = 7;
    /** Куда летят обломки: восемь сторон, каждая отдельным сообщением. */
    private static final int SECTORS = 8;

    private record Piece(BlockPos pos, float order, float glow) {}

    private final Vec3 at;
    private final List<Piece> pieces = new ArrayList<>();
    private int next;
    private int age;

    Crater(ServerLevel level, Vec3 at, double radius) {
        this.at = at;
        double deep = radius * 0.62;
        int r = (int) Math.ceil(radius * 2);
        int cx = (int) Math.floor(at.x);
        int cy = (int) Math.floor(at.y);
        int cz = (int) Math.floor(at.z);
        // Трещины расходятся лучами дальше самого кратера.
        double[] cracks = new double[7];
        for (int i = 0; i < cracks.length; i++) {
            cracks[i] = Math.PI * 2 * (i + 0.7 * level.random.nextDouble()) / cracks.length;
        }
        for (BlockPos pos : BlockPos.betweenClosed(cx - r, cy - (int) Math.ceil(deep) - 2, cz - r, cx + r, cy + 5, cz + r)) {
            double x = pos.getX() + 0.5 - at.x;
            double y = pos.getY() + 0.5 - at.y;
            double z = pos.getZ() + 0.5 - at.z;
            double flat = Math.sqrt(x * x + z * z);
            double tall = y / (y < 0 ? deep : 5.5);
            double part = Math.sqrt(flat * flat / (radius * radius) + tall * tall);
            double edge = 0.80 + 0.28 * Melt.noise(pos.getX(), pos.getY(), pos.getZ());
            double off = 9;
            if (part >= edge && flat < radius * 1.9 && y < 0.6 && y > -2.4) {
                double angle = Math.atan2(z, x) + 0.22 * Math.sin(flat * 0.9);
                for (double crack : cracks) {
                    off = Math.min(off, Math.abs(Math.IEEEremainder(angle - crack, Math.PI * 2)) * flat);
                }
            }
            boolean gone = part < edge || off < 0.62 && y > -1.3;
            float glow = gone ? 0 : (float) Math.max(0.95 - (part - edge) * 3.2, off < 1.6 ? 0.9 - 0.35 * off - 0.25 * flat / radius : 0);
            if (gone || glow > 0.05F) {
                pieces.add(new Piece(pos.immutable(), (float) (Math.max(part, flat / radius) * 0.55), glow));
            }
        }
        pieces.sort(Comparator.comparingDouble(Piece::order));
    }

    /** Возвращает true, когда всё проломлено. */
    boolean tick(Nox dragon, BeamBurner burner, @Nullable ServerPlayer rider) {
        ServerLevel level = (ServerLevel) dragon.level();
        age++;
        if (!BeamBurner.allowed(level, rider, DragonTuning.SLAM_BREAKS)) {
            return true;
        }
        List<Long> hot = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        List<List<Long>> broken = new ArrayList<>();
        List<List<Integer>> states = new ArrayList<>();
        for (int i = 0; i < SECTORS; i++) {
            broken.add(new ArrayList<>());
            states.add(new ArrayList<>());
        }
        float front = age / (float) TICKS;
        while (next < pieces.size() && pieces.get(next).order() <= front) {
            Piece piece = pieces.get(next++);
            BlockPos pos = piece.pos();
            BlockState state = level.getBlockState(pos);
            float hardness = BeamBurner.hardness(level, pos, state);
            if (hardness < 0) {
                continue;
            }
            if (piece.glow() > 0) {
                hot.add(pos.asLong());
                values.add(Math.round(piece.glow() * 255));
            } else if (hardness < 30 && burner.destroy(level, rider, pos, state) && dragon.getRandom().nextInt(3) == 0) {
                int sector = (int) Math.floor((Math.atan2(pos.getZ() + 0.5 - at.z, pos.getX() + 0.5 - at.x) / (Math.PI * 2) + 1) * SECTORS) % SECTORS;
                broken.get(sector).add(pos.asLong());
                states.get(sector).add(Block.getId(state));
            }
        }
        for (int i = 0; i < SECTORS; i++) {
            double a = Math.PI * 2 * (i + 0.5) / SECTORS;
            BeamBurner.send(dragon, broken.get(i), states.get(i), new Vec3(-Math.cos(a) * 0.9, -0.9, -Math.sin(a) * 0.9), 0.85F);
        }
        if (!hot.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(dragon, new DragonNetwork.Heated(hot, values));
        }
        return next >= pieces.size();
    }
}

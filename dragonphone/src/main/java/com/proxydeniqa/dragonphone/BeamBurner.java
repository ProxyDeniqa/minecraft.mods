package com.proxydeniqa.dragonphone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Прожигание блоков лучом. Живёт на сервере, у каждого дракона своё. */
final class BeamBurner {
    private final Map<BlockPos, Float> heat = new HashMap<>();
    /** Последняя точка, где луч упирался в блок. */
    @Nullable
    private Vec3 last;
    private int lastAge;
    private int sinceSound;

    /** Жечь можно только верхом, если это разрешают настройки, права игрока и правило mobGriefing. */
    static boolean allowed(ServerLevel level, @Nullable ServerPlayer rider, boolean wanted) {
        return rider != null && wanted && rider.mayBuild() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** Прочность блока или -1, если его не трогаем: бедрок, вода, сундуки и всё, где лежат вещи. */
    static float hardness(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
            return -1;
        }
        float hard = state.getDestroySpeed(level, pos);
        // Дерево горит раньше, чем плавится камень.
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) ? Math.min(hard, 0.9F) : hard;
    }

    void burn(Nox dragon, @Nullable ServerPlayer rider, Vec3 from, Vec3 hit, boolean solid, float power, float giant, int age) {
        ServerLevel level = (ServerLevel) dragon.level();
        if (solid) {
            last = hit;
            lastAge = 0;
        } else {
            lastAge++;
        }
        if (!solid || !allowed(level, rider, DragonTuning.BEAM_BREAKS)) {
            return;
        }
        Vec3 dir = hit.subtract(from).normalize();
        double wide = Melt.reach(power, giant) * (Melt.edge(power) - 0.25 * giant);
        int r = (int) Math.ceil(Math.max(wide, Melt.BACK));
        BlockPos center = BlockPos.containing(hit);
        boolean huge = giant > 0;
        int most = Melt.BREAKS_PER_TICK + (int) (170 * giant);
        int gone = 0;
        List<Long> hot = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        List<Long> broken = new ArrayList<>();
        List<Integer> states = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            double distance = Melt.distance(pos.getX() + 0.5 - hit.x, pos.getY() + 0.5 - hit.y, pos.getZ() + 0.5 - hit.z, dir.x, dir.y, dir.z, Melt.BACK);
            if (distance >= wide) {
                continue;
            }
            // Гига-луч шире самого дракона: землю под ним не трогаем.
            if (huge && dragon.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            float hardness = hardness(level, pos, state);
            if (hardness < 0) {
                continue;
            }
            float before = heat.getOrDefault(pos, 0F);
            float gain = Melt.heat(power, giant, distance, hardness, pos.getX(), pos.getY(), pos.getZ());
            float after = gain > 0 ? before + gain
                    : Math.max(before, Math.min(before + 0.05F, Melt.rim(power, distance) * (0.5F + 0.6F * Melt.noise(pos.getX(), pos.getY(), pos.getZ()))));
            if (!Melt.breaks(power, hardness)) {
                // Пока не по зубам: светится всё ярче и ждёт следующей ступени.
                after = Math.max(Math.min(before, 1), Math.min(after, Melt.glowLimit(power, hardness)));
            } else if (after >= 1 && gone < most && destroy(level, rider, pos, state)) {
                gone++;
                if (!huge || gone % 4 == 0) { // обломков хватит и от каждого четвёртого
                    broken.add(pos.asLong());
                    states.add(Block.getId(state));
                }
                continue;
            }
            after = Math.min(1, after);
            if (after > 0.02F) {
                // +остывание: его вычтет cool() в этом же тике.
                heat.put(pos.immutable(), after + Melt.COOL);
                if (huge ? age % 5 == 0 && open(level, pos) : age % 3 == 0) {
                    hot.add(pos.asLong());
                    values.add(Math.round(Math.min(1, huge ? after * 1.5F : after) * 255));
                }
            }
        }
        if (!hot.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(dragon, new DragonNetwork.Heated(hot, values));
        }
        send(dragon, broken, states, dir, 0.22F + 0.4F * power);
        if (!broken.isEmpty() && --sinceSound <= 0) {
            sinceSound = 3;
            dragon.sound(hit, NoxSounds.SHATTER.get(), 0.5F + 0.5F * power, 0.8F + dragon.getRandom().nextFloat() * 0.4F);
        }
    }

    /** Видна ли хоть одна грань. Скрытые блоки гига-луча клиенту не шлём: их тысячи. */
    private static boolean open(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.above()).isAir() || level.getBlockState(pos.below()).isAir() || level.getBlockState(pos.north()).isAir()
                || level.getBlockState(pos.south()).isAir() || level.getBlockState(pos.east()).isAir() || level.getBlockState(pos.west()).isAir();
    }

    /** Перегрузка: туннель взрывается целиком. Возвращает точку вспышки или null, если луч бил в пустоту. */
    @Nullable
    Vec3 burst(Nox dragon, @Nullable ServerPlayer rider, Vec3 from) {
        if (last == null || lastAge > 30) {
            return null;
        }
        ServerLevel level = (ServerLevel) dragon.level();
        Vec3 way = last.subtract(from);
        double length = way.length();
        Vec3 dir = way.normalize();
        // Рядом с самим драконом не взрываем, чтобы не уронить его в яму.
        double back = Math.max(0, Math.min(Melt.BURST_BACK, length - 12));
        Vec3 flash = surface(level, last, dir, back);
        if (allowed(level, rider, DragonTuning.BEAM_BREAKS)) {
            List<Long> hot = new ArrayList<>();
            List<Integer> values = new ArrayList<>();
            List<Long> broken = new ArrayList<>();
            List<Integer> states = new ArrayList<>();
            Vec3 a = last;
            Vec3 b = last.subtract(dir.scale(back));
            double wide = Melt.BURST_RADIUS + 2;
            for (BlockPos pos : BlockPos.betweenClosed(
                    BlockPos.containing(Math.min(a.x, b.x) - wide, Math.min(a.y, b.y) - wide, Math.min(a.z, b.z) - wide),
                    BlockPos.containing(Math.max(a.x, b.x) + wide, Math.max(a.y, b.y) + wide, Math.max(a.z, b.z) + wide))) {
                double distance = Melt.distance(pos.getX() + 0.5 - a.x, pos.getY() + 0.5 - a.y, pos.getZ() + 0.5 - a.z, dir.x, dir.y, dir.z, back);
                double edge = Melt.BURST_RADIUS * (0.62 + 0.38 * Melt.noise(pos.getX(), pos.getY(), pos.getZ()));
                if (distance >= edge + 2) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                float hardness = hardness(level, pos, state);
                if (hardness < 0) {
                    continue;
                }
                // Самое крепкое взрыв только раскаляет.
                if (distance < edge && hardness < 51 && destroy(level, rider, pos, state)) {
                    if (dragon.getRandom().nextInt(4) == 0 && broken.size() < 260) {
                        broken.add(pos.asLong());
                        states.add(Block.getId(state));
                    }
                } else {
                    float glow = (float) Math.min(1, 1 - (distance - edge) / 2.3);
                    heat.put(pos.immutable(), glow);
                    hot.add(pos.asLong());
                    values.add(Math.round(glow * 255));
                }
            }
            if (!hot.isEmpty()) {
                PacketDistributor.sendToPlayersTrackingEntity(dragon, new DragonNetwork.Heated(hot, values));
            }
            send(dragon, broken, states, dir, 1.15F);
        }
        last = null;
        return flash;
    }

    /** Где луч вошёл в породу: идём от дальней точки назад, пока вокруг есть камень. */
    private static Vec3 surface(ServerLevel level, Vec3 end, Vec3 dir, double back) {
        Vec3 found = end;
        for (double s = 0; s <= back; s += 1) {
            BlockPos pos = BlockPos.containing(end.subtract(dir.scale(s)));
            for (int up = 1; up <= 5; up++) {
                if (!level.getBlockState(pos.above(up)).isAir() && !level.getBlockState(pos.below(up)).isAir()) {
                    found = end.subtract(dir.scale(s));
                    break;
                }
            }
        }
        return found.subtract(dir.scale(1.5));
    }

    boolean destroy(ServerLevel level, ServerPlayer rider, BlockPos pos, BlockState state) {
        if (!level.mayInteract(rider, pos)) {
            return false;
        }
        // Защита территорий из других модов может запретить.
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos.immutable(), state, rider)).isCanceled()) {
            return false;
        }
        heat.remove(pos);
        return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    static void send(Nox dragon, List<Long> broken, List<Integer> states, Vec3 dir, float force) {
        if (!broken.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(dragon, new DragonNetwork.Broken(broken, states,
                    new Vector3f((float) -dir.x, (float) (0.15 - dir.y), (float) -dir.z), force));
        }
    }

    void cool() {
        Iterator<Map.Entry<BlockPos, Float>> all = heat.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<BlockPos, Float> one = all.next();
            float left = one.getValue() - Melt.COOL;
            if (left <= 0) {
                all.remove();
            } else {
                one.setValue(left);
            }
        }
    }
}

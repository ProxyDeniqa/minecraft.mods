package com.proxydeniqa.mechforge;

import com.proxydeniqa.mechforge.client.fx.Melt;
import java.util.ArrayList;
import java.util.HashMap;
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

/** Прожигание блоков лучом: раскаляет, потом раскалывает. Живёт на сервере, у каждого робота своё. */
final class Burner {
    private final Map<BlockPos, Float> heat = new HashMap<>();
    private int sinceSound;

    /** Прочность блока или -1, если его не трогаем: бедрок, вода, сундуки и ангары. */
    private static float hardness(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getBlock() instanceof HangarBlock) {
            return -1;
        }
        float hard = state.getDestroySpeed(level, pos);
        // Дерево горит раньше, чем плавится камень.
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) ? Math.min(hard, 0.9F) : hard;
    }

    void burn(Mech mech, @Nullable ServerPlayer pilot, Vec3 from, Vec3 hit, float power, boolean melts, int age) {
        ServerLevel level = (ServerLevel) mech.level();
        if (!MechTuning.BEAM_BREAKS || (pilot == null ? !(mech instanceof Titan) || !MechTuning.TITAN_BREAKS : !pilot.mayBuild()) || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        Vec3 dir = hit.subtract(from).normalize();
        double wide = Melt.reach(power) * Melt.edge(power);
        int r = (int) Math.ceil(Math.max(wide, Melt.BACK));
        BlockPos center = BlockPos.containing(hit);
        int gone = 0;
        List<Long> hot = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        List<Long> broken = new ArrayList<>();
        List<Integer> states = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            double distance = Melt.distance(pos.getX() + 0.5 - hit.x, pos.getY() + 0.5 - hit.y, pos.getZ() + 0.5 - hit.z, dir.x, dir.y, dir.z, Melt.BACK);
            if (distance >= wide || underfoot(mech, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            float hardness = hardness(level, pos, state);
            if (hardness < 0) {
                continue;
            }
            float before = heat.getOrDefault(pos, 0F);
            float gain = Melt.heat(power, distance, hardness, pos.getX(), pos.getY(), pos.getZ());
            float after = gain > 0 ? before + gain
                    : Math.max(before, Math.min(before + 0.05F, Melt.rim(power, distance) * (0.5F + 0.6F * Melt.noise(pos.getX(), pos.getY(), pos.getZ()))));
            if (!Melt.breaks(power, hardness) && !(melts && hardness <= 51)) {
                // Пока не по зубам: светится всё ярче и ждёт следующей ступени.
                after = Math.max(Math.min(before, 1), Math.min(after, Melt.glowLimit(power, hardness)));
            } else if (after >= 1 && gone < Melt.BREAKS_PER_TICK && destroy(level, pilot, pos, state)) {
                gone++;
                broken.add(pos.asLong());
                states.add(Block.getId(state));
                continue;
            }
            after = Math.min(1, after);
            if (after > 0.02F) {
                // +остывание: его вычтет cool() в этом же тике.
                heat.put(pos.immutable(), after + Melt.COOL);
                if (age % 3 == 0) {
                    hot.add(pos.asLong());
                    values.add(Math.round(after * 255));
                }
            }
        }
        if (!hot.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(mech, new MechNetwork.Heated(hot, values));
        }
        if (!broken.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(mech, new MechNetwork.Broken(broken, states,
                    new Vector3f((float) -dir.x, (float) (0.15 - dir.y), (float) -dir.z), 0.22F + 0.4F * power));
            if (--sinceSound <= 0) {
                sinceSound = 3;
                mech.sound(hit, MechSounds.SHATTER, 0.5F + 0.5F * power, 0.8F + mech.getRandom().nextFloat() * 0.4F);
            }
        }
    }

    /** Землю под собственными ногами не выжигаем. */
    private static boolean underfoot(Mech mech, BlockPos pos) {
        double x = pos.getX() + 0.5 - mech.getX();
        double z = pos.getZ() + 0.5 - mech.getZ();
        return pos.getY() < mech.getY() && x * x + z * z < 20;
    }

    private boolean destroy(ServerLevel level, @Nullable ServerPlayer pilot, BlockPos pos, BlockState state) {
        // Права игрока и защита территорий из других модов могут запретить.
        if (pilot != null && (!level.mayInteract(pilot, pos) || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos.immutable(), state, pilot)).isCanceled())) {
            return false;
        }
        heat.remove(pos);
        return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    void cool() {
        if (!heat.isEmpty()) {
            heat.replaceAll((pos, now) -> now - Melt.COOL);
            heat.values().removeIf(now -> now <= 0);
        }
    }
}

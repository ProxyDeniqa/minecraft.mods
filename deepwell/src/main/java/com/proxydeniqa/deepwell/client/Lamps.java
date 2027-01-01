package com.proxydeniqa.deepwell.client;

import com.proxydeniqa.deepwell.Beast;
import com.proxydeniqa.deepwell.land.TollBlocks;
import com.proxydeniqa.mechforge.Mech;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Живой свет: фонарь в руке, ядро робота, глаза зверей, грибы и лампы вокруг. Грибы дышат вразнобой и гаснут от шума и хищника. */
final class Lamps {
    /** reach - докуда светит в блоках, power - насколько ярко. */
    record Lamp(Vec3 at, float reach, float[] color, float power) {}

    static final int MOST = 12;
    private static final int LOOK = 18;
    private static final float[] WARM = {1, 0.62F, 0.26F};
    private static final float[] AMBER = {0.62F, 0.34F, 0.1F};
    private static final float[] SOUL = {0.3F, 0.85F, 1};
    private static final float[] MOSS = {0.45F, 1, 0.62F};
    private static final float[] CORAL = {0.78F, 0.43F, 0.33F};
    private static final float[] VIOLET = {0.72F, 0.42F, 1};

    private static final Map<BlockPos, float[]> BLOCKS = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    /** 0 = грибы светят, 1 = испугались и погасли. */
    private static float hush;
    private static float hushTo;

    static void clear() {
        BLOCKS.clear();
        hush = hushTo = 0;
    }

    /** Рядом грохнуло. */
    static void scare(float much) {
        hushTo = Math.max(hushTo, much);
    }

    static void tick(ClientLevel level, Vec3 eye) {
        hush += (hushTo - hush) * (hushTo > hush ? 0.25F : 0.02F); // гаснут быстро, разгораются долго
        hushTo = Math.max(0, hushTo - 0.02F);
        for (Entity one : level.entitiesForRendering()) {
            if (one instanceof Beast beast && beast.nature.hunter() && beast.isAlive() && beast.distanceToSqr(eye) < 16 * 16) {
                scare(0.85F);
            }
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 700; i++) {
            pos.set(eye.x + RANDOM.nextInt(LOOK * 2 + 1) - LOOK, eye.y + RANDOM.nextInt(LOOK * 2 + 1) - LOOK, eye.z + RANDOM.nextInt(LOOK * 2 + 1) - LOOK);
            float[] color = color(level.getBlockState(pos));
            if (color != null) {
                BLOCKS.put(pos.immutable(), color);
            }
        }
        for (Iterator<BlockPos> i = BLOCKS.keySet().iterator(); i.hasNext();) {
            BlockPos one = i.next();
            if (one.distToCenterSqr(eye) > 32 * 32 || color(level.getBlockState(one)) == null) {
                i.remove();
            }
        }
    }

    private static float[] color(BlockState state) {
        if (state.getLightEmission() < 5 || state.is(Blocks.LIGHT)) {
            return null;
        }
        return tone(state);
    }

    private static boolean alive(float[] color) {
        return color == MOSS || color == VIOLET || color == AMBER || color == CORAL;
    }

    private static float[] tone(BlockState state) {
        if (state.is(Blocks.SOUL_LANTERN) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.SEA_LANTERN) || state.is(Blocks.CONDUIT)) {
            return SOUL;
        }
        if (state.is(com.proxydeniqa.deepwell.land.EdgeBlocks.BUDS.get()) || state.is(com.proxydeniqa.deepwell.land.ChargePost.BLOCK.get())) {
            return AMBER;
        }
        if (state.getBlock() == TollBlocks.HEART.get() || state.is(TollBlocks.SHROOM.get()) || state.is(TollBlocks.SPORER.get())) {
            return CORAL;
        }
        if (state.is(Blocks.GLOW_LICHEN) || state.is(Blocks.VERDANT_FROGLIGHT) || state.is(Blocks.SEA_PICKLE)) {
            return MOSS;
        }
        if (state.is(Blocks.PEARLESCENT_FROGLIGHT) || state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.CRYING_OBSIDIAN)) {
            return VIOLET;
        }
        return WARM;
    }

    /** Самые близкие лампы этого кадра. */
    static List<Lamp> all(ClientLevel level, Vec3 eye, float t) {
        List<Lamp> out = new ArrayList<>();
        float time = level.getGameTime() % 24000 + t;
        Minecraft minecraft = Minecraft.getInstance();
        for (Entity one : level.entitiesForRendering()) {
            if (one.distanceToSqr(eye) > 56 * 56) {
                continue;
            }
            if (one instanceof Beast beast) {
                float glow = beast.motion instanceof Gait gait ? gait.pose(t)[Gait.GLOW] : 0.4F;
                Vec3 at = beast.getPosition(t).add(0, beast.getBbHeight() * 0.75, 0).add(Vec3.directionFromRotation(0, beast.yBodyRot).scale(beast.nature.hunter() ? 1 : 0));
                out.add(new Lamp(at, 3.4F, beast.nature.hunter() ? SOUL : WARM, 0.3F * glow));
            } else if (one instanceof Mech mech && !mech.isBroken()) {
                int neon = mech.build().neon();
                out.add(new Lamp(mech.getPosition(t).add(0, mech.getBbHeight() * 0.62, 0).add(Vec3.directionFromRotation(0, mech.getYRot()).scale(1.4)), 13, rgb(neon), 0.75F));
            } else if (one instanceof LivingEntity living) {
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = living.getItemInHand(hand);
                    BlockState state = Block.byItem(stack.getItem()).defaultBlockState();
                    int shine = stack.is(Items.GLOW_BERRIES) ? 8 : state.getLightEmission();
                    if (shine < 5) {
                        continue;
                    }
                    boolean own = living == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
                    float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
                    Vec3 ahead = Vec3.directionFromRotation(own ? living.getViewXRot(t) : 0, own ? living.getViewYRot(t) : Mth.lerp(t, living.yBodyRotO, living.yBodyRot));
                    Vec3 right = ahead.cross(new Vec3(0, 1, 0)).normalize();
                    Vec3 at = living.getEyePosition(t).add(ahead.scale(own ? 0.75 : 0.45)).add(right.scale(0.45 * side)).add(0, own ? -0.4 : -0.75, 0);
                    // Пламя живое: чуть дрожит.
                    float flicker = 0.92F + 0.05F * Mth.sin(time * 0.31F) + 0.03F * Mth.sin(time * 0.83F + 1);
                    out.add(new Lamp(at, shine * 1.15F, tone(state), 0.85F * flicker));
                }
            }
        }
        BLOCKS.forEach((pos, color) -> {
            float power = 0.4F;
            float reach = 8;
            if (alive(color)) {
                float own = Mth.frac(Mth.sin(pos.getX() * 12.9898F + pos.getY() * 4.1F + pos.getZ() * 78.233F) * 43758.547F);
                power = (0.38F + 0.16F * Mth.sin(time * (0.03F + own * 0.03F) + own * 40)) * (1 - 0.88F * hush);
                reach = 6;
            }
            out.add(new Lamp(Vec3.atCenterOf(pos), reach, color, power));
        });
        out.sort(Comparator.comparingDouble(one -> one.at.distanceToSqr(eye) / (0.3 + one.power * one.reach)));
        return out.size() > MOST ? out.subList(0, MOST) : out;
    }

    static float[] rgb(int color) {
        return new float[] {(color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F};
    }

    private Lamps() {}
}

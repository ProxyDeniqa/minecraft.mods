package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.client.fx.Chips;
import com.proxydeniqa.mechforge.client.fx.FxHost;
import com.proxydeniqa.mechforge.client.fx.FxMesh;
import com.proxydeniqa.mechforge.client.fx.FxScene;
import com.proxydeniqa.mechforge.client.fx.Melt;
import com.proxydeniqa.mechforge.client.fx.MeltGeometry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Картинка оружия головы: луч из дула модели, раскалённые блоки, обломки, купол тока и его жертвы. */
public final class HeadFx implements FxHost.Source {
    /** Если блок перестали греть, он начинает остывать через столько тиков. */
    private static final int HOLD = 5;

    private static final class Hot {
        private final BlockPos pos;
        private float now;
        private float goal;
        private int idle;

        private Hot(BlockPos pos) {
            this.pos = pos;
        }
    }

    private static final Map<BlockPos, Hot> HOT = new HashMap<>();
    private static final FxMesh MOLTEN = new FxMesh();
    private static final FxMesh SHIFTED = new FxMesh();
    /** Начало координат сетки: рядом с раскалёнными блоками, чтобы хватало точности. */
    private static final double[] ANCHOR = new double[3];

    /** Кого держит током: чей купол и сколько тиков об этом помнить. */
    private record Held(int mech, int left) {}

    private static final Map<Integer, Held> SHOCKED = new HashMap<>();

    static double[] point(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    static float[] tint(Build build) {
        return tint(build.neon());
    }

    /** Цвет оружия головы: у дракона луч всегда жёлтый, как огонь в пасти, у остальных неон. */
    static float[] ray(Build build) {
        return build.headPart() == Build.Head.DRAGON ? tint(0xFFD21F) : tint(build);
    }

    static float[] tint(int c) {
        return new float[] {(c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F};
    }

    // ---------- Сообщения сервера ----------

    public static void heated(List<Long> positions, List<Integer> values) {
        for (int i = 0; i < positions.size() && i < values.size(); i++) {
            Hot hot = HOT.computeIfAbsent(BlockPos.of(positions.get(i)), Hot::new);
            hot.goal = values.get(i) / 255F;
            hot.idle = 0;
        }
    }

    public static void broken(List<Long> positions, List<Integer> states, Vec3 push, float force) {
        int each = positions.size() > 60 ? 1 : positions.size() > 14 ? 2 : 3;
        for (int i = 0; i < positions.size() && i < states.size(); i++) {
            BlockPos pos = BlockPos.of(positions.get(i));
            HOT.remove(pos);
            FxHost.SCENE.chips.shatter(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, states.get(i), push.x, push.y, push.z, each, force);
        }
    }

    public static void shocked(int mech, List<Integer> victims) {
        for (int id : victims) {
            SHOCKED.put(id, new Held(mech, 7));
        }
    }

    // ---------- Каждый тик ----------

    @Override
    public void clear() {
        HOT.clear();
        MOLTEN.clear();
        SHOCKED.clear();
        SkillFx.clear();
        LimbFx.clear();
    }

    @Override
    public void tick(ClientLevel level) {
        SkillFx.tick(level);
        LimbFx.tick(level);
        HOT.values().removeIf(hot -> {
            if (++hot.idle > HOLD) {
                hot.goal -= Melt.COOL;
            }
            hot.now += (hot.goal - hot.now) * 0.6F;
            return hot.goal <= 0 && hot.now < 0.02F || hot.idle % 10 == 5 && level.getBlockState(hot.pos).isAir();
        });
        melt(level);
        SHOCKED.values().removeIf(held -> held.left <= 1);
        SHOCKED.replaceAll((id, held) -> new Held(held.mech, held.left - 1));
    }

    private static void melt(ClientLevel level) {
        MOLTEN.clear();
        if (HOT.isEmpty()) {
            return;
        }
        BlockPos first = HOT.keySet().iterator().next();
        ANCHOR[0] = first.getX();
        ANCHOR[1] = first.getY();
        ANCHOR[2] = first.getZ();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        Map<BlockPos, Boolean> known = new HashMap<>();
        MeltGeometry.World world = new MeltGeometry.World() {
            @Override
            public float heat(int x, int y, int z) {
                Hot hot = HOT.get(at.set(x, y, z));
                return hot == null ? 0 : hot.now;
            }

            @Override
            public boolean solid(int x, int y, int z) {
                at.set(x, y, z);
                Boolean saved = known.get(at);
                if (saved == null) {
                    saved = level.getBlockState(at).isSolidRender(level, at);
                    known.put(at.immutable(), saved);
                }
                return saved;
            }
        };
        for (Hot hot : HOT.values()) {
            if (world.solid(hot.pos.getX(), hot.pos.getY(), hot.pos.getZ())) {
                MeltGeometry.block(hot.pos.getX(), hot.pos.getY(), hot.pos.getZ(), ANCHOR, world, MOLTEN);
            }
        }
    }

    // ---------- Кадр ----------

    /** Где сейчас дуло на модели. */
    static Vec3 muzzle(Mech mech, float t) {
        return mech.place(MechGeometry.ends(mech.build(), mech.pose(t))[MechGeometry.MUZZLE], t);
    }

    @Override
    public List<FxScene.Beam> beams(ClientLevel level, float t) {
        List<FxScene.Beam> all = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof Mech mech)) {
                continue;
            }
            boolean raven = mech.build().headPart() == Build.Head.RAVEN; // перед криком в клюве копится заряд
            float charge = raven ? mech.shockCharge(t) : mech.charging(t);
            float fade = raven ? 0 : mech.beamFade(t);
            if (charge <= 0 && fade <= 0) {
                continue;
            }
            Vec3 from = muzzle(mech, t);
            BlockHitResult hit = mech.beamHit(from, t);
            Direction side = hit.getDirection();
            FxScene.Beam beam = new FxScene.Beam();
            beam.from = point(from);
            beam.to = point(hit.getLocation());
            beam.normal = new float[] {side.getStepX(), side.getStepY(), side.getStepZ()};
            beam.hit = hit.getType() != HitResult.Type.MISS;
            // У циклопа и ворона заряд показывает сама голова: вспышка не должна её закрывать.
            beam.charge = mech.build().headPart() == Build.Head.DRAGON ? charge : charge * 0.35F;
            beam.power = mech.beamPower(t);
            beam.fade = charge > 0 ? 0 : fade;
            beam.tint = ray(mech.build());
            all.add(beam);
        }
        SkillFx.beams(level, t, all);
        return all;
    }

    /** Купола и все, кого они держат, в этот миг. */
    @Override
    public void lasting(ClientLevel level, FxScene scene, float t) {
        scene.fields.clear();
        scene.victims.clear();
        SkillFx.lasting(level, scene, t);
        for (Entity entity : level.entitiesForRendering()) {
            Held held = SHOCKED.get(entity.getId());
            if (held != null && entity instanceof LivingEntity living && scene.victims.size() < 40) {
                FxScene.Victim victim = new FxScene.Victim();
                victim.feet = point(living.getPosition(t));
                victim.wide = living.getBbWidth();
                victim.high = living.getBbHeight();
                if (level.getEntity(held.mech) instanceof Mech owner) {
                    victim.tint = tint(owner.build());
                }
                scene.victims.add(victim);
            }
            if (!(entity instanceof Mech mech)) {
                continue;
            }
            float charge = mech.build().headPart() == Build.Head.KNIGHT ? mech.shockCharge(t) : 0;
            float power = mech.field(t);
            if (charge > 0 || power > 0) {
                scene.fields.add(field(mech, charge, power, t));
            }
        }
    }

    private static FxScene.Field field(Mech mech, float charge, float power, float t) {
        MechPose pose = mech.pose(t);
        float[][] ends = MechGeometry.ends(mech.build(), pose);
        float[][] tips = MechGeometry.tips(mech.build(), pose);
        // Разряды срываются с шлема, рук, крыльев и хвоста: с того, что есть.
        List<double[]> body = new ArrayList<>();
        for (float[] end : new float[][] {ends[MechGeometry.MUZZLE], tips[0], tips[1], ends[MechGeometry.WING_RIGHT], ends[MechGeometry.WING_LEFT], ends[MechGeometry.TAIL], ends[MechGeometry.CORE]}) {
            if (end != null) {
                body.add(point(mech.place(end, t)));
            }
        }
        FxScene.Field field = new FxScene.Field();
        field.core = point(mech.place(ends[MechGeometry.CORE], t));
        field.radius = mech.fieldRadius(t);
        field.charge = charge;
        field.power = power;
        field.body = body.toArray(new double[0][]);
        field.tint = tint(mech.build());
        return field;
    }

    /** Сетка раскалённых граней строится раз в тик, здесь только сдвигается к камере. */
    @Override
    public FxMesh molten(Vec3 camera) {
        SHIFTED.clear();
        float dx = (float) (ANCHOR[0] - camera.x);
        float dy = (float) (ANCHOR[1] - camera.y);
        float dz = (float) (ANCHOR[2] - camera.z);
        float[] d = MOLTEN.data;
        for (int i = 0; i < MOLTEN.size; i += FxMesh.STRIDE) {
            SHIFTED.vertex(d[i] + dx, d[i + 1] + dy, d[i + 2] + dz, d[i + 3], d[i + 4], d[i + 5], d[i + 6], d[i + 7], d[i + 8]);
        }
        return SHIFTED;
    }

    /** Обломки - настоящие уменьшенные блоки со своими текстурами. */
    @Override
    public void chunks(ClientLevel level, FxScene scene, PoseStack stack, Vec3 camera, float t) {
        SkillFx.render(level, scene, stack, camera, t);
        if (scene.chips.chunks.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Chips.Chip chip : scene.chips.chunks) {
            double x = chip.x(t);
            double y = chip.y(t);
            double z = chip.z(t);
            float size = chip.size(t);
            stack.pushPose();
            stack.translate(x - camera.x, y - camera.y, z - camera.z);
            stack.mulPose(com.mojang.math.Axis.YP.rotation(chip.turn + chip.spin * t));
            stack.mulPose(com.mojang.math.Axis.XP.rotation((chip.turn + chip.spin * t) * 0.8F));
            stack.scale(size, size, size);
            stack.translate(-0.5F, -0.5F, -0.5F);
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(x, y, z));
            minecraft.getBlockRenderer().renderSingleBlock(Block.stateById(chip.what), stack, buffers, light, OverlayTexture.NO_OVERLAY);
            stack.popPose();
        }
        buffers.endBatch();
    }
}

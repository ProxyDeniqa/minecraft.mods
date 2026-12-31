package dev.proxydeniqa.gnomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.proxydeniqa.gnomon.boss.BossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class BossRenderer extends EntityRenderer<BossEntity> {
    private static final float BLEND = 5;

    BossRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BossEntity boss, float entityYaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Mesh mesh = GnomonClient.mesh(boss.kind.id);
        if (mesh == null) return;
        shadowRadius = boss.kind.width * 0.55F;
        float yaw = Mth.rotLerp(partial, boss.yRotO, boss.getYRot());
        float now = boss.tickCount + partial;
        float[] pose = pose(mesh, boss, boss.clientAnim, boss.animStart, now);
        float since = now - boss.animStart;
        if (since < BLEND && boss.animStart > 0) {
            float[] before = pose(mesh, boss, boss.previousAnim, boss.previousStart, now);
            Mesh.blend(before, pose, Mth.clamp(since / BLEND, 0, 1));
        }
        if (boss.clientAnim.isEmpty() && mesh.head >= 0) lookAtCamera(mesh, boss, pose, yaw);
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        float s = mesh.scale / 16;
        stack.scale(s, s, s);
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(boss.hurtTime > 0 && boss.deathTime == 0));
        mesh.draw(stack, buffers.getBuffer(RenderType.entityTranslucent(mesh.texture)), pose, light, overlay, -1);
        if (mesh.glow != null) mesh.draw(stack, buffers.getBuffer(RenderType.eyes(mesh.glow)), pose, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        stack.popPose();
        super.render(boss, entityYaw, partial, stack, buffers, light);
    }

    private static float[] pose(Mesh mesh, BossEntity boss, String anim, int start, float now) {
        if (!anim.isEmpty()) return mesh.sample(anim, now - start);
        float walking = Mth.clamp(boss.walkAnimation.speed() * 3.2F, 0, 1);
        float[] idle = mesh.sample("idle", now);
        if (walking < 0.05F) return idle;
        float[] walk = mesh.sample("walk", now);
        Mesh.blend(idle, walk, walking);
        return walk;
    }

    private static void lookAtCamera(Mesh mesh, BossEntity boss, float[] pose, float yaw) {
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera == null || camera.distanceToSqr(boss) > 40 * 40) return;
        Vec3 to = camera.getEyePosition().subtract(boss.position().add(0, boss.kind.height * 0.88, 0));
        float wanted = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        int o = mesh.head * Mesh.CHANNELS;
        pose[o + 1] -= Mth.clamp(Mth.wrapDegrees(wanted - yaw), -45, 45);
        pose[o] += Mth.clamp((float) (Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG), -30, 30);
    }

    @Override
    public ResourceLocation getTextureLocation(BossEntity boss) {
        return dev.proxydeniqa.gnomon.Gnomon.id("textures/mesh/" + boss.kind.id + ".png");
    }
}

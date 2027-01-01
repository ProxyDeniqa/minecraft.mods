package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.proxydeniqa.mechforge.LooseLimb;
import com.proxydeniqa.mechforge.client.fx.Bodies;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Рисует оторванную деталь там, куда её положила физика: см. LimbFx. */
public class LooseRenderer extends EntityRenderer<LooseLimb> {
    public LooseRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LooseLimb limb) {
        return MechRenderer.TEXTURE;
    }

    @Override
    public void render(LooseLimb limb, float entityYaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        LimbFx.Loose loose = LimbFx.of(limb);
        if (loose == null) {
            return;
        }
        Vec3 origin = limb.getPosition(partialTick);
        for (int n = 0; n < loose.bodies.all.size(); n++) {
            Bodies.Body body = loose.bodies.all.get(n);
            double[] at = body.world(0, 0, 0, partialTick);
            double[] turn = body.turned(partialTick);
            double x = at[0] + loose.anchor.getX();
            double y = at[1] + loose.anchor.getY();
            double z = at[2] + loose.anchor.getZ();
            stack.pushPose();
            stack.translate(x - origin.x, y - origin.y, z - origin.z);
            stack.mulPose(new Quaternionf((float) turn[0], (float) turn[1], (float) turn[2], (float) turn[3]));
            int light = LevelRenderer.getLightColor(limb.level(), BlockPos.containing(x, y + 0.3, z));
            Rig.Sink sink = MechRenderer.sink(buffers.getBuffer(RenderType.entityCutoutNoCull(MechRenderer.TEXTURE)), stack.last(), MechGeometry.palette(loose.build, null), light, false, 0);
            List<LimbFx.Face> look = loose.looks.get(n);
            for (int i = 0; i < look.size(); i++) {
                LimbFx.Face face = look.get(i);
                sink.quad(body.faces.get(i), face.uv(), face.nx(), face.ny(), face.nz(), face.shade(), face.glow(), face.paint());
            }
            stack.popPose();
        }
    }
}

package com.proxydeniqa.heaventails.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.mojang.math.Axis;
import com.proxydeniqa.heaventails.race.Race;
import com.proxydeniqa.heaventails.race.Races;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** Облик ангела и дьявола на игроке, растёт вместе с рангом. */
public class RaceLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = HeavenTailsMod.id("textures/entity/race.png");

    public RaceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ClientRaces.Look look = ClientRaces.look(player);
        float grow = look.grow(partialTick);
        if (look.race() == Race.HUMAN || grow <= 0.01F || player.isInvisible()) {
            return;
        }
        boolean devil = look.race() == Race.DEVIL;
        int rank = Races.rank(player);
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        on(model.head, stack, () -> {
            WingBuilder.Sink sink = sink(buffer, stack.last(), packedLight);
            if (devil) {
                RaceGeometry.horns(grow, rank, sink);
            } else {
                RaceGeometry.halo(grow, age, rank, sink);
            }
        });
        on(model.rightArm, stack, () -> RaceGeometry.arm(devil, -1, grow, age, rank, sink(buffer, stack.last(), packedLight)));
        on(model.leftArm, stack, () -> RaceGeometry.arm(devil, 1, grow, age, rank, sink(buffer, stack.last(), packedLight)));
        if (devil) {
            on(model.body, stack, () -> RaceGeometry.tail(grow, age, Math.min(1, limbSwingAmount), sink(buffer, stack.last(), packedLight)));
        } else if (rank >= 3) {
            on(model.rightLeg, stack, () -> RaceGeometry.leg(grow, age, -1, sink(buffer, stack.last(), packedLight)));
            on(model.leftLeg, stack, () -> RaceGeometry.leg(grow, age, 1, sink(buffer, stack.last(), packedLight)));
        }
    }

    private static void on(ModelPart bone, PoseStack stack, Runnable draw) {
        stack.pushPose();
        bone.translateAndRotate(stack);
        draw.run();
        stack.popPose();
    }

    /** Когти и кольца света видно и на руке от первого лица. */
    static void renderFirstPersonArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        ClientRaces.Look look = ClientRaces.look(player);
        float grow = look.grow(1);
        if (look.race() == Race.HUMAN || grow <= 0.01F || player.isInvisible()) {
            return;
        }
        int side = event.getArm() == HumanoidArm.RIGHT ? -1 : 1;
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        // То же положение, в котором игра рисует обычную руку от первого лица.
        stack.translate(side * 5 / 16.0F, (player.getSkin().model() == PlayerSkin.Model.SLIM ? 2.5F : 2.0F) / 16.0F, 0.0F);
        stack.mulPose(Axis.ZP.rotation(-side * 0.1F));
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        RaceGeometry.arm(look.race() == Race.DEVIL, side, grow, player.tickCount, Races.rank(player),
                sink(buffer, stack.last(), event.getPackedLight()));
        stack.popPose();
    }

    private static WingBuilder.Sink sink(VertexConsumer buffer, PoseStack.Pose pose, int packedLight) {
        int block = LightTexture.block(packedLight);
        int sky = LightTexture.sky(packedLight);
        return (xyz, uv, nx, ny, nz, shade, glow) -> {
            int light = LightTexture.pack(Math.round(Mth.lerp(glow, block, 15)), sky);
            int c = Math.min(255, Math.round(shade * 255));
            for (int i = 0; i < 4; i++) {
                buffer.addVertex(pose, xyz[i * 3] / 16F, xyz[i * 3 + 1] / 16F, xyz[i * 3 + 2] / 16F)
                        .setColor(c, c, c, 255)
                        .setUv(uv[i * 2], uv[i * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(pose, nx, ny, nz);
            }
        };
    }
}

package com.newyear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.newyear.NewYear;
import com.newyear.Outfit;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Рисует надетый наряд поверх игрока. */
public class OutfitLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = NewYear.id("textures/entity/outfit.png");
    private final ModelPart root;

    public OutfitLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        this.root = models.bakeLayer(ClientSetup.OUTFIT);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walk, float amount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible()) return;
        Outfit.Inv inv = Outfit.of(player);
        PlayerModel<AbstractClientPlayer> m = this.getParentModel();
        for (int slot = 0; slot < Outfit.SIZE; slot++) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            switch (slot) {
                case Outfit.HEAD -> this.part(name, m.head, pose, buffers, light);
                case Outfit.HANDS -> {
                    this.part("mitten_right", m.rightArm, pose, buffers, light);
                    this.part("mitten_left", m.leftArm, pose, buffers, light);
                }
                case Outfit.FEET -> {
                    this.part("skate_right", m.rightLeg, pose, buffers, light);
                    this.part("skate_left", m.leftLeg, pose, buffers, light);
                }
                default -> this.part(name, m.body, pose, buffers, light);
            }
        }
    }

    private void part(String name, ModelPart follow, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!this.root.hasChild(name)) return;
        ModelPart part = this.root.getChild(name);
        part.copyFrom(follow);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
    }
}

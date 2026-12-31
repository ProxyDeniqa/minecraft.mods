package com.newyear.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Создан tools/art.py, руками не править. */
public final class Geometry {
    private Geometry() {}

    public static LayerDefinition outfit() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot(), g;
        g = root.addOrReplaceChild("santa_hat", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 0).addBox(-5.000F, -9.000F, -5.000F, 10, 3, 10, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(146, 0).addBox(-4.000F, -12.000F, -4.000F, 8, 3, 8, new CubeDeformation(0.300F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(36, 13).addBox(-3.000F, -3.000F, -3.000F, 6, 3, 6, new CubeDeformation(0.200F)), PartPose.offsetAndRotation(0.500F, -11.500F, 0.000F, 0.000F, 0.000F, 0.220F));
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(32, 23).addBox(-2.000F, -3.000F, -2.000F, 4, 3, 4, new CubeDeformation(0.100F)), PartPose.offsetAndRotation(1.500F, -14.000F, 0.000F, 0.000F, 0.000F, 0.620F));
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(80, 23).addBox(-1.000F, -4.000F, -1.000F, 2, 4, 2, new CubeDeformation(0.100F)), PartPose.offsetAndRotation(3.400F, -15.300F, 0.000F, 0.000F, 0.000F, 1.700F));
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(88, 23).addBox(-1.500F, -1.500F, -1.500F, 3, 3, 3, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(7.600F, -14.400F, 0.000F, 0.000F, 0.000F, 0.000F));
        g = root.addOrReplaceChild("elf_hat", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(40, 0).addBox(-5.000F, -9.000F, -5.000F, 10, 3, 10, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(178, 0).addBox(-4.000F, -12.000F, -4.000F, 8, 3, 8, new CubeDeformation(0.300F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(60, 13).addBox(-3.000F, -3.000F, -3.000F, 6, 3, 6, new CubeDeformation(0.200F)), PartPose.offsetAndRotation(0.500F, -11.500F, 0.000F, 0.000F, 0.000F, 0.220F));
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(48, 23).addBox(-2.000F, -3.000F, -2.000F, 4, 3, 4, new CubeDeformation(0.100F)), PartPose.offsetAndRotation(1.500F, -14.000F, 0.000F, 0.000F, 0.000F, 0.620F));
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(100, 23).addBox(-1.000F, -4.000F, -1.000F, 2, 4, 2, new CubeDeformation(0.100F)), PartPose.offsetAndRotation(3.400F, -15.300F, 0.000F, 0.000F, 0.000F, 1.700F));
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(108, 23).addBox(-1.500F, -1.500F, -1.500F, 3, 3, 3, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(7.600F, -14.400F, 0.000F, 0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b6", CubeListBuilder.create().texOffs(86, 31).addBox(3.800F, -6.000F, -1.000F, 3, 2, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, -0.400F, -0.350F));
        g.addOrReplaceChild("b7", CubeListBuilder.create().texOffs(94, 31).addBox(-6.800F, -6.000F, -1.000F, 3, 2, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.400F, 0.350F));
        g = root.addOrReplaceChild("snow_maiden_hat", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 31).addBox(-5.000F, -11.000F, -5.200F, 10, 3, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(22, 31).addBox(-3.000F, -14.000F, -5.200F, 6, 3, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(106, 0).addBox(-5.000F, -8.400F, -5.000F, 10, 2, 10, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(210, 0).addBox(-4.000F, -10.000F, -4.000F, 8, 2, 8, new CubeDeformation(0.300F)), PartPose.ZERO);
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(160, 23).addBox(3.000F, -6.000F, -5.400F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(164, 23).addBox(-4.000F, -6.000F, -5.400F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g = root.addOrReplaceChild("deer_antlers", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(36, 31).addBox(-4.000F, -8.000F, -1.000F, 8, 2, 2, new CubeDeformation(0.500F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(56, 31).addBox(-1.000F, -4.000F, -6.000F, 2, 2, 2, new CubeDeformation(0.100F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(242, 0).addBox(-0.500F, -9.000F, -0.500F, 1, 9, 1, new CubeDeformation(0.150F)), PartPose.offsetAndRotation(3.000F, -8.000F, 0.000F, 0.000F, 0.000F, 0.450F));
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(120, 23).addBox(-0.500F, -5.000F, -0.500F, 1, 5, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(5.000F, -12.000F, 0.000F, 0.000F, 0.000F, 1.150F));
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(168, 23).addBox(-0.500F, -4.000F, -0.500F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(6.000F, -14.000F, 0.000F, 0.000F, 0.000F, -0.350F));
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(64, 31).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(4.300F, -10.500F, 0.000F, -0.700F, 0.000F, 0.400F));
        g.addOrReplaceChild("b6", CubeListBuilder.create().texOffs(246, 0).addBox(-0.500F, -9.000F, -0.500F, 1, 9, 1, new CubeDeformation(0.150F)), PartPose.offsetAndRotation(-3.000F, -8.000F, 0.000F, 0.000F, 0.000F, -0.450F));
        g.addOrReplaceChild("b7", CubeListBuilder.create().texOffs(124, 23).addBox(-0.500F, -5.000F, -0.500F, 1, 5, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(-5.000F, -12.000F, 0.000F, 0.000F, 0.000F, -1.150F));
        g.addOrReplaceChild("b8", CubeListBuilder.create().texOffs(172, 23).addBox(-0.500F, -4.000F, -0.500F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(-6.000F, -14.000F, 0.000F, 0.000F, 0.000F, 0.350F));
        g.addOrReplaceChild("b9", CubeListBuilder.create().texOffs(68, 31).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(-4.300F, -10.500F, 0.000F, -0.700F, 0.000F, -0.400F));
        g = root.addOrReplaceChild("red_scarf", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(84, 13).addBox(-5.000F, -1.500F, -3.000F, 10, 3, 6, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(0, 13).addBox(1.000F, 1.000F, -3.600F, 3, 9, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, -0.080F));
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(64, 23).addBox(-1.800F, 1.000F, -3.300F, 3, 6, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.100F));
        g = root.addOrReplaceChild("blue_scarf", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(116, 13).addBox(-5.000F, -1.500F, -3.000F, 10, 3, 6, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(8, 13).addBox(1.000F, 1.000F, -3.600F, 3, 9, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, -0.080F));
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(72, 23).addBox(-1.800F, 1.000F, -3.300F, 3, 6, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.100F));
        g = root.addOrReplaceChild("tinsel", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(216, 13).addBox(-5.000F, -1.000F, -3.000F, 10, 2, 6, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(16, 13).addBox(1.500F, 1.000F, -3.400F, 2, 9, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(22, 13).addBox(-3.500F, 1.000F, -3.400F, 2, 9, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g = root.addOrReplaceChild("gift_sack", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(80, 0).addBox(-4.000F, 2.000F, 2.300F, 8, 8, 5, new CubeDeformation(0.200F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(176, 23).addBox(-3.000F, 10.000F, 3.000F, 6, 1, 4, new CubeDeformation(0.100F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(196, 23).addBox(-2.000F, 0.000F, 3.500F, 4, 2, 3, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(72, 31).addBox(-2.000F, 1.000F, 3.500F, 4, 1, 3, new CubeDeformation(0.250F)), PartPose.ZERO);
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(28, 13).addBox(-3.500F, -0.200F, -2.300F, 1, 9, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, -0.100F));
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(32, 13).addBox(2.500F, -0.200F, -2.300F, 1, 9, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(0.000F, 0.000F, 0.000F, 0.000F, 0.000F, 0.100F));
        g = root.addOrReplaceChild("mitten_right", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 23).addBox(-3.000F, 6.000F, -2.000F, 4, 4, 4, new CubeDeformation(0.450F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(128, 23).addBox(-3.000F, 4.600F, -2.000F, 4, 2, 4, new CubeDeformation(0.600F)), PartPose.ZERO);
        g = root.addOrReplaceChild("mitten_left", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(16, 23).addBox(-1.000F, 6.000F, -2.000F, 4, 4, 4, new CubeDeformation(0.450F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(144, 23).addBox(-1.000F, 4.600F, -2.000F, 4, 2, 4, new CubeDeformation(0.600F)), PartPose.ZERO);
        g = root.addOrReplaceChild("skate_right", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(148, 13).addBox(-2.000F, 7.000F, -2.000F, 4, 5, 4, new CubeDeformation(0.350F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(210, 23).addBox(-2.000F, 6.000F, -2.000F, 4, 1, 4, new CubeDeformation(0.500F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(164, 13).addBox(-0.500F, 11.000F, -4.000F, 1, 1, 8, new CubeDeformation(0.100F)), PartPose.ZERO);
        g = root.addOrReplaceChild("skate_left", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(182, 13).addBox(-2.000F, 7.000F, -2.000F, 4, 5, 4, new CubeDeformation(0.350F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(226, 23).addBox(-2.000F, 6.000F, -2.000F, 4, 1, 4, new CubeDeformation(0.500F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(198, 13).addBox(-0.500F, 11.000F, -4.000F, 1, 1, 8, new CubeDeformation(0.100F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 256, 128);
    }

    public static LayerDefinition moroz() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot(), g;
        g = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 0).addBox(-4.000F, -8.000F, -4.000F, 8, 8, 8, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(64, 29).addBox(-4.000F, -2.000F, -5.000F, 8, 5, 2, new CubeDeformation(0.050F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(0, 37).addBox(-3.000F, 3.000F, -5.000F, 6, 4, 2, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(80, 37).addBox(-2.000F, 7.000F, -4.700F, 4, 2, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(102, 37).addBox(-3.000F, -3.000F, -5.600F, 6, 1, 1, new CubeDeformation(0.100F)), PartPose.ZERO);
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(72, 37).addBox(-1.000F, -4.000F, -5.400F, 2, 2, 2, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b6", CubeListBuilder.create().texOffs(0, 16).addBox(-5.000F, -9.000F, -5.000F, 10, 3, 10, new CubeDeformation(0.100F)), PartPose.ZERO);
        g.addOrReplaceChild("b7", CubeListBuilder.create().texOffs(72, 16).addBox(-4.000F, -12.000F, -4.000F, 8, 3, 8, new CubeDeformation(0.400F)), PartPose.ZERO);
        g.addOrReplaceChild("b8", CubeListBuilder.create().texOffs(104, 16).addBox(-3.000F, -14.000F, -3.000F, 6, 2, 6, new CubeDeformation(0.300F)), PartPose.ZERO);
        g.addOrReplaceChild("b9", CubeListBuilder.create().texOffs(90, 37).addBox(-1.000F, -10.800F, -5.200F, 2, 2, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g = root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(32, 0).addBox(-4.000F, 0.000F, -2.000F, 8, 12, 4, new CubeDeformation(0.600F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(0, 29).addBox(-5.000F, -1.000F, -3.000F, 10, 2, 6, new CubeDeformation(0.200F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(16, 37).addBox(-4.000F, 9.000F, -2.000F, 8, 2, 4, new CubeDeformation(0.900F)), PartPose.ZERO);
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(96, 37).addBox(-1.000F, 9.000F, -3.300F, 2, 2, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(88, 0).addBox(-5.000F, 11.500F, -3.000F, 10, 9, 6, new CubeDeformation(0.100F)), PartPose.ZERO);
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(32, 29).addBox(-5.000F, 20.000F, -3.000F, 10, 2, 6, new CubeDeformation(0.400F)), PartPose.ZERO);
        g = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.000F, 2.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(40, 16).addBox(-3.000F, -2.000F, -2.000F, 4, 9, 4, new CubeDeformation(0.400F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(40, 37).addBox(-3.000F, 6.000F, -2.000F, 4, 2, 4, new CubeDeformation(0.700F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(84, 29).addBox(-3.000F, 8.000F, -2.000F, 4, 3, 4, new CubeDeformation(0.200F)), PartPose.ZERO);
        g = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.000F, 2.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(56, 16).addBox(-1.000F, -2.000F, -2.000F, 4, 9, 4, new CubeDeformation(0.400F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(56, 37).addBox(-1.000F, 6.000F, -2.000F, 4, 2, 4, new CubeDeformation(0.700F)), PartPose.ZERO);
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(100, 29).addBox(-1.000F, 8.000F, -2.000F, 4, 3, 4, new CubeDeformation(0.200F)), PartPose.ZERO);
        g = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.900F, 12.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(56, 0).addBox(-2.000F, 0.000F, -2.000F, 4, 12, 4, new CubeDeformation(0.100F)), PartPose.ZERO);
        g = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.900F, 12.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(72, 0).addBox(-2.000F, 0.000F, -2.000F, 4, 12, 4, new CubeDeformation(0.100F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    public static LayerDefinition sled() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot(), g;
        g = root.addOrReplaceChild("sled", CubeListBuilder.create(), PartPose.offset(0.000F, 0.000F, 0.000F));
        g.addOrReplaceChild("b0", CubeListBuilder.create().texOffs(0, 0).addBox(-6.500F, 23.000F, -10.000F, 1, 1, 22, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b1", CubeListBuilder.create().texOffs(124, 45).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(-6.000F, 23.600F, -9.600F, 0.600F, 0.000F, 0.000F));
        g.addOrReplaceChild("b2", CubeListBuilder.create().texOffs(0, 61).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(-6.000F, 21.400F, -11.200F, -0.500F, 0.000F, 0.000F));
        g.addOrReplaceChild("b3", CubeListBuilder.create().texOffs(108, 45).addBox(-6.500F, 19.000F, -6.000F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b4", CubeListBuilder.create().texOffs(112, 45).addBox(-6.500F, 19.000F, 7.000F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b5", CubeListBuilder.create().texOffs(46, 0).addBox(5.500F, 23.000F, -10.000F, 1, 1, 22, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b6", CubeListBuilder.create().texOffs(4, 61).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(6.000F, 23.600F, -9.600F, 0.600F, 0.000F, 0.000F));
        g.addOrReplaceChild("b7", CubeListBuilder.create().texOffs(8, 61).addBox(-0.500F, -3.000F, -0.500F, 1, 3, 1, new CubeDeformation(0.000F)), PartPose.offsetAndRotation(6.000F, 21.400F, -11.200F, -0.500F, 0.000F, 0.000F));
        g.addOrReplaceChild("b8", CubeListBuilder.create().texOffs(116, 45).addBox(5.500F, 19.000F, -6.000F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b9", CubeListBuilder.create().texOffs(120, 45).addBox(5.500F, 19.000F, 7.000F, 1, 4, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b10", CubeListBuilder.create().texOffs(0, 23).addBox(-7.000F, 18.000F, -10.000F, 14, 1, 21, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b11", CubeListBuilder.create().texOffs(70, 23).addBox(-6.000F, 17.000F, -6.000F, 12, 1, 15, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b12", CubeListBuilder.create().texOffs(52, 45).addBox(-7.000F, 10.000F, 10.000F, 14, 8, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b13", CubeListBuilder.create().texOffs(82, 45).addBox(-6.000F, 11.000F, 9.400F, 12, 6, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b14", CubeListBuilder.create().texOffs(0, 45).addBox(-7.000F, 14.000F, -2.000F, 1, 4, 12, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b15", CubeListBuilder.create().texOffs(26, 45).addBox(6.000F, 14.000F, -2.000F, 1, 4, 12, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b16", CubeListBuilder.create().texOffs(24, 61).addBox(-5.000F, 17.000F, -11.400F, 10, 1, 1, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b17", CubeListBuilder.create().texOffs(12, 61).addBox(-7.600F, 15.000F, 2.000F, 1, 2, 2, new CubeDeformation(0.000F)), PartPose.ZERO);
        g.addOrReplaceChild("b18", CubeListBuilder.create().texOffs(18, 61).addBox(6.600F, 15.000F, 2.000F, 1, 2, 2, new CubeDeformation(0.000F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}

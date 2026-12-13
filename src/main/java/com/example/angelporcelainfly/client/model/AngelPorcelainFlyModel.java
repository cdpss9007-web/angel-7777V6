package com.example.angelporcelainfly.client.model;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public class AngelPorcelainFlyModel extends EntityModel<AngelPorcelainFlyEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "angel_porcelain_fly"),
            "main"
    );

    private static final float TEX_WIDTH = 256.0F;
    private static final float TEX_HEIGHT = 256.0F;
    private static final Map<String, float[]> FACE_UV_MAP = createFaceUvMap();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart halo;
    private final ModelPart armLeft;
    private final ModelPart armRight;
    private final ModelPart lyre;
    private final ModelPart horn;
    private final ModelPart scrollBook;
    private final ModelPart lightOrb;
    private final ModelPart sword;
    private final ModelPart shield;
    private final ModelPart wingLeft;
    private final ModelPart wingRight;

    private float currentFlightTilt = 0.0F;

    public AngelPorcelainFlyModel(ModelPart bakedRoot) {
        applyPerFaceUVs(bakedRoot);
        this.root = bakedRoot.getChild("root");
        this.body = this.root.getChild("body");
        this.head = this.root.getChild("head");
        this.halo = this.head.getChild("halo");
        this.armLeft = this.root.getChild("arm_left");
        this.armRight = this.root.getChild("arm_right");
        this.lyre = this.root.getChild("lyre");
        this.horn = this.root.getChild("horn");
        this.scrollBook = this.root.getChild("scroll_book");
        this.lightOrb = this.root.getChild("light_orb");
        this.sword = this.root.getChild("sword");
        this.shield = this.root.getChild("shield");
        this.wingLeft = this.root.getChild("wing_left");
        this.wingRight = this.root.getChild("wing_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partRoot = mesh.getRoot();

        // Group: root (BB origin: [0, 0, 0])
        PartDefinition part_root = partRoot.addOrReplaceChild("root",
                CubeListBuilder.create()
                , PartPose.offset(0.0F, 24.0F, 0.0F));

        // Group: body (BB origin: [0, 10, 0])
        PartDefinition part_body = part_root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        // torso_upper
                        .texOffs(4, 4).addBox(-2.5F, -4.4F, -1.7F, 5.0F, 4.2F, 3.4F)
                        // collar_gold
                        .texOffs(4, 68).addBox(-2.7F, -4.4F, -1.9F, 5.4F, 0.6F, 3.8F)
                        // waist_belt
                        .texOffs(4, 68).addBox(-2.6F, -0.5F, -1.8F, 5.2F, 0.7F, 3.6F)
                        // skirt_core
                        .texOffs(132, 4).addBox(0.1F, 0.0F, -1.5F, 2.2F, 9.7F, 3.0F)
                        // skirt_core
                        .texOffs(132, 4).addBox(-2.3F, 0.0F, -1.5F, 2.2F, 9.7F, 3.0F)
                , PartPose.offset(0.0F, -10.0F, 0.0F));

        // Group: pleat_rad_16 (BB origin: [0, 10, 0])
        PartDefinition part_pleat_rad_16 = part_body.addOrReplaceChild("pleat_rad_16",
                CubeListBuilder.create()
                , PartPose.offset(0.0F, 0.0F, 0.0F));

        part_pleat_rad_16.addOrReplaceChild("skirt_panel_1",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.15F, 13.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_2",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-1.0141F, 0.0F, 1.9863F, 13.5F * Mth.DEG_TO_RAD, -22.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_3",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-1.8738F, 0.0F, 1.5203F, 13.5F * Mth.DEG_TO_RAD, -45.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_4",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-2.4483F, 0.0F, 0.8228F, 13.5F * Mth.DEG_TO_RAD, -67.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_5",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-2.65F, 0.0F, 0.0F, 13.5F * Mth.DEG_TO_RAD, -90.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_6",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-2.4483F, 0.0F, -0.8228F, 13.5F * Mth.DEG_TO_RAD, -112.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_7",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-1.8738F, 0.0F, -1.5203F, 13.5F * Mth.DEG_TO_RAD, -135.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_8",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(-1.0141F, 0.0F, -1.9863F, 13.5F * Mth.DEG_TO_RAD, -157.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_9",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.15F, 13.5F * Mth.DEG_TO_RAD, -180.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_10",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(1.0141F, 0.0F, -1.9863F, 13.5F * Mth.DEG_TO_RAD, -202.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_11",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(1.8738F, 0.0F, -1.5203F, 13.5F * Mth.DEG_TO_RAD, -225.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_12",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(2.4483F, 0.0F, -0.8228F, 13.5F * Mth.DEG_TO_RAD, -247.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_13",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(2.65F, 0.0F, 0.0F, 13.5F * Mth.DEG_TO_RAD, -270.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_14",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(2.4483F, 0.0F, 0.8228F, 13.5F * Mth.DEG_TO_RAD, -292.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_15",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(1.8738F, 0.0F, 1.5203F, 13.5F * Mth.DEG_TO_RAD, -315.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_pleat_rad_16.addOrReplaceChild("skirt_panel_16",
                CubeListBuilder.create()
                        .texOffs(132, 4).addBox(-0.85F, 0.0F, -0.35F, 1.7F, 10.0F, 0.7F),
                PartPose.offsetAndRotation(1.0141F, 0.0F, 1.9863F, 13.5F * Mth.DEG_TO_RAD, -337.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));

        // Group: head (BB origin: [0, 14.8, 0])
        PartDefinition part_head = part_root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        // neck
                        .texOffs(68, 4).addBox(-1.15F, -0.8F, -1.15F, 2.3F, 1.7F, 2.3F)
                        // head_cranium_core
                        .texOffs(68, 4).addBox(-2.95F, -6.4F, -3.05F, 5.9F, 3.9F, 5.85F)
                , PartPose.offset(0.0F, -14.8F, 0.0F));

        part_head.addOrReplaceChild("temple_side_l",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-0.45F, -2.15F, 0.0F, 0.95F, 3.85F, 5.2F),
                PartPose.offsetAndRotation(-2.85F, -4.2F, -2.75F, 0.0F * Mth.DEG_TO_RAD, 9.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("temple_side_r",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-0.5F, -2.15F, 0.0F, 0.95F, 3.85F, 5.2F),
                PartPose.offsetAndRotation(2.85F, -4.2F, -2.75F, 0.0F * Mth.DEG_TO_RAD, -9.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("face_lower_plane",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-2.35F, -0.03F, 0.0F, 4.7F, 2.48F, 5.25F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -3.05F, 8.5F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("cheek_malar_l",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-0.25F, -0.15F, -0.1F, 1.15F, 1.85F, 4.9F),
                PartPose.offsetAndRotation(-2.85F, -2.55F, -2.75F, 6.5F * Mth.DEG_TO_RAD, 13.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("cheek_malar_r",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-0.9F, -0.15F, -0.1F, 1.15F, 1.85F, 4.9F),
                PartPose.offsetAndRotation(2.85F, -2.55F, -2.75F, 6.5F * Mth.DEG_TO_RAD, -13.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("jaw_mandible_l",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-0.2F, -0.25F, -0.13F, 1.45F, 1.35F, 4.4F),
                PartPose.offsetAndRotation(-2.45F, -1.15F, -2.55F, 8.5F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD, 25.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("jaw_mandible_r",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-1.25F, -0.25F, -0.13F, 1.45F, 1.35F, 4.4F),
                PartPose.offsetAndRotation(2.45F, -1.15F, -2.55F, 8.5F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD, -25.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("chin_tip",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-1.25F, -0.05F, 0.02F, 2.5F, 0.72F, 3.2F),
                PartPose.offsetAndRotation(0.0F, -0.55F, -2.68F, 14.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_head.addOrReplaceChild("head_occiput",
                CubeListBuilder.create()
                        .texOffs(68, 4).addBox(-2.75F, -0.6F, -1.1F, 5.5F, 2.4F, 1.5F),
                PartPose.offsetAndRotation(0.0F, -2.6F, 2.5F, -12.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));

        // Group: hair (BB origin: [0, 18, 0])
        PartDefinition part_hair = part_head.addOrReplaceChild("hair",
                CubeListBuilder.create()
                        // hair_crown_1
                        .texOffs(196, 4).addBox(-3.45F, -3.75F, -3.2F, 6.9F, 0.75F, 6.4F)
                        // hair_crown_2
                        .texOffs(196, 4).addBox(-2.85F, -4.2F, -2.65F, 5.7F, 0.55F, 5.3F)
                        // hair_crown_3
                        .texOffs(196, 4).addBox(-2.05F, -4.5F, -1.85F, 4.1F, 0.4F, 3.7F)
                , PartPose.offset(0.0F, -3.2F, 0.0F));

        part_hair.addOrReplaceChild("hair_back_upper",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-3.55F, -1.9F, -0.65F, 7.1F, 3.8F, 1.3F),
                PartPose.offsetAndRotation(0.0F, -1.4F, 3.2F, -3.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("hair_back_mid",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-3.75F, -1.7F, -0.7F, 7.5F, 3.4F, 1.4F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 3.4F, -6.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("hair_back_curl",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-3.35F, -1.1F, -0.65F, 6.7F, 2.2F, 1.3F),
                PartPose.offsetAndRotation(0.0F, 4.6F, 3.55F, -9.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("bang_arch_left_1",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-1.075F, -0.7F, -0.375F, 2.15F, 1.4F, 0.75F),
                PartPose.offsetAndRotation(-1.125F, -2.5F, -3.025F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -12.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("bang_arch_left_2",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.775F, -0.95F, -0.425F, 1.55F, 1.9F, 0.85F),
                PartPose.offsetAndRotation(-2.625F, -1.65F, -2.825F, 0.0F * Mth.DEG_TO_RAD, 10.0F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("bang_arch_right_1",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-1.075F, -0.7F, -0.375F, 2.15F, 1.4F, 0.75F),
                PartPose.offsetAndRotation(1.125F, -2.5F, -3.025F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 12.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("bang_arch_right_2",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.775F, -0.95F, -0.425F, 1.55F, 1.9F, 0.85F),
                PartPose.offsetAndRotation(2.625F, -1.65F, -2.825F, 0.0F * Mth.DEG_TO_RAD, -10.0F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("wave_left_tier1",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.525F, -1.6F, -2.45F, 1.05F, 3.2F, 4.9F),
                PartPose.offsetAndRotation(-3.575F, -0.7F, 0.5F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -5.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("wave_left_tier2",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.575F, -1.3F, -2.3F, 1.15F, 2.6F, 4.6F),
                PartPose.offsetAndRotation(-3.775F, 2.0F, 0.75F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -8.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("wave_right_tier1",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.525F, -1.6F, -2.45F, 1.05F, 3.2F, 4.9F),
                PartPose.offsetAndRotation(3.575F, -0.7F, 0.5F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 5.0F * Mth.DEG_TO_RAD));
        part_hair.addOrReplaceChild("wave_right_tier2",
                CubeListBuilder.create()
                        .texOffs(196, 4).addBox(-0.575F, -1.3F, -2.3F, 1.15F, 2.6F, 4.6F),
                PartPose.offsetAndRotation(3.775F, 2.0F, 0.75F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 8.0F * Mth.DEG_TO_RAD));

        // Group: halo (BB origin: [0, 23.85, 0])
        PartDefinition part_halo = part_head.addOrReplaceChild("halo",
                CubeListBuilder.create()
                        // halo_seg_1
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, 2.15F, 1.4F, 0.5F, 0.6F)
                , PartPose.offset(0.0F, -9.05F, 0.0F));

        part_halo.addOrReplaceChild("halo_seg_2",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-1.225F, 0.0F, 2.1218F, 0.0F * Mth.DEG_TO_RAD, -30.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_3",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-2.1218F, 0.0F, 1.225F, 0.0F * Mth.DEG_TO_RAD, -60.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_4",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-2.45F, 0.0F, 0.0F, 0.0F * Mth.DEG_TO_RAD, -90.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_5",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-2.1218F, 0.0F, -1.225F, 0.0F * Mth.DEG_TO_RAD, -120.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_6",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(-1.225F, 0.0F, -2.1218F, 0.0F * Mth.DEG_TO_RAD, -150.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_7",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.45F, 0.0F * Mth.DEG_TO_RAD, -180.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_8",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(1.225F, 0.0F, -2.1218F, 0.0F * Mth.DEG_TO_RAD, -210.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_9",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(2.1218F, 0.0F, -1.225F, 0.0F * Mth.DEG_TO_RAD, -240.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_10",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(2.45F, 0.0F, 0.0F, 0.0F * Mth.DEG_TO_RAD, -270.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_11",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(2.1218F, 0.0F, 1.225F, 0.0F * Mth.DEG_TO_RAD, -300.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));
        part_halo.addOrReplaceChild("halo_seg_12",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.7F, -0.25F, -0.3F, 1.4F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(1.225F, 0.0F, 2.1218F, 0.0F * Mth.DEG_TO_RAD, -330.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD));

        // Group: arm_left (BB origin: [3.1, 13.9, 0])
        PartDefinition part_arm_left = part_root.addOrReplaceChild("arm_left",
                CubeListBuilder.create()
                , PartPose.offset(-3.1F, -13.9F, 0.0F));

        part_arm_left.addOrReplaceChild("arm_left_upper",
                CubeListBuilder.create()
                        .texOffs(4, 4).addBox(-0.95F, -0.2F, -0.95F, 1.85F, 2.8F, 1.9F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 16.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -7.0F * Mth.DEG_TO_RAD));
        part_arm_left.addOrReplaceChild("arm_left_forearm",
                CubeListBuilder.create()
                        .texOffs(4, 4).addBox(-0.9F, -0.9F, -2.5F, 1.8F, 1.7F, 2.6F),
                PartPose.offsetAndRotation(-0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, -28.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD));
        part_arm_left.addOrReplaceChild("arm_left_cuff",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.97F, -0.97F, -3.0F, 1.94F, 1.84F, 0.55F),
                PartPose.offsetAndRotation(-0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, -28.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD));
        part_arm_left.addOrReplaceChild("hand_left",
                CubeListBuilder.create()
                        .texOffs(132, 68).addBox(-0.65F, -0.72F, -3.8F, 1.35F, 1.35F, 0.9F),
                PartPose.offsetAndRotation(-0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, -28.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD));

        // Group: arm_right (BB origin: [-3.1, 13.9, 0])
        PartDefinition part_arm_right = part_root.addOrReplaceChild("arm_right",
                CubeListBuilder.create()
                , PartPose.offset(3.1F, -13.9F, 0.0F));

        part_arm_right.addOrReplaceChild("arm_right_upper",
                CubeListBuilder.create()
                        .texOffs(4, 4).addBox(-0.9F, -0.2F, -0.95F, 1.85F, 2.8F, 1.9F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 16.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 7.0F * Mth.DEG_TO_RAD));
        part_arm_right.addOrReplaceChild("arm_right_forearm",
                CubeListBuilder.create()
                        .texOffs(4, 4).addBox(-0.9F, -0.9F, -2.5F, 1.8F, 1.7F, 2.6F),
                PartPose.offsetAndRotation(0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, 28.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD));
        part_arm_right.addOrReplaceChild("arm_right_cuff",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.97F, -0.97F, -3.0F, 1.94F, 1.84F, 0.55F),
                PartPose.offsetAndRotation(0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, 28.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD));
        part_arm_right.addOrReplaceChild("hand_right",
                CubeListBuilder.create()
                        .texOffs(132, 68).addBox(-0.7F, -0.72F, -3.8F, 1.35F, 1.35F, 0.9F),
                PartPose.offsetAndRotation(0.25F, 2.45F, -0.65F, -8.0F * Mth.DEG_TO_RAD, 28.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD));

        // Group: lyre (BB origin: [0, 10.4, -3.9])
        PartDefinition part_lyre = part_root.addOrReplaceChild("lyre",
                CubeListBuilder.create()
                        // lyre_base
                        .texOffs(4, 68).addBox(-1.7F, 1.45F, -0.25F, 3.4F, 0.65F, 0.65F)
                        // lyre_top_bar
                        .texOffs(4, 68).addBox(-2.0F, -2.25F, -0.2F, 4.0F, 0.25F, 0.55F)
                        // lyre_string_1
                        .texOffs(4, 68).addBox(0.82F, -2.0F, 0.0F, 0.16F, 3.45F, 0.16F)
                        // lyre_string_2
                        .texOffs(4, 68).addBox(0.37F, -2.0F, 0.0F, 0.16F, 3.45F, 0.16F)
                        // lyre_string_3
                        .texOffs(4, 68).addBox(-0.08F, -2.0F, 0.0F, 0.16F, 3.45F, 0.16F)
                        // lyre_string_4
                        .texOffs(4, 68).addBox(-0.53F, -2.0F, 0.0F, 0.16F, 3.45F, 0.16F)
                        // lyre_string_5
                        .texOffs(4, 68).addBox(-0.98F, -2.0F, 0.0F, 0.16F, 3.45F, 0.16F)
                , PartPose.offset(0.0F, -10.4F, -3.9F));

        part_lyre.addOrReplaceChild("lyre_arm_l_low",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.275F, -0.95F, -0.275F, 0.55F, 1.9F, 0.55F),
                PartPose.offsetAndRotation(-1.525F, 0.55F, 0.075F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -9.0F * Mth.DEG_TO_RAD));
        part_lyre.addOrReplaceChild("lyre_arm_l_up",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.275F, -0.95F, -0.275F, 0.55F, 1.9F, 0.55F),
                PartPose.offsetAndRotation(-1.725F, -1.15F, 0.075F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 7.0F * Mth.DEG_TO_RAD));
        part_lyre.addOrReplaceChild("lyre_arm_r_low",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.275F, -0.95F, -0.275F, 0.55F, 1.9F, 0.55F),
                PartPose.offsetAndRotation(1.525F, 0.55F, 0.075F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, 9.0F * Mth.DEG_TO_RAD));
        part_lyre.addOrReplaceChild("lyre_arm_r_up",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-0.275F, -0.95F, -0.275F, 0.55F, 1.9F, 0.55F),
                PartPose.offsetAndRotation(1.725F, -1.15F, 0.075F, 0.0F * Mth.DEG_TO_RAD, 0.0F * Mth.DEG_TO_RAD, -7.0F * Mth.DEG_TO_RAD));


        // Group: horn (Golden Herald Horn with 3D hollow bell opening / 號角天使 - 含中空號角洞口)
        PartDefinition part_horn = part_root.addOrReplaceChild("horn",
                CubeListBuilder.create()
                        // horn_mouthpiece
                        .texOffs(4, 68).addBox(-0.28F, -0.28F, -0.35F, 0.56F, 0.56F, 0.95F)
                        // horn_tube_main
                        .texOffs(4, 68).addBox(-0.36F, -0.36F, -2.55F, 0.72F, 0.72F, 2.25F)
                        // horn_ring_ornament
                        .texOffs(4, 68).addBox(-0.50F, -0.50F, -1.55F, 1.00F, 1.00F, 0.36F)
                        // horn_bell_mid
                        .texOffs(4, 68).addBox(-0.62F, -0.62F, -3.50F, 1.24F, 1.24F, 1.00F)
                        // horn_bell_flare (stops at -4.15F so the front mouth opens into a hollow cavity)
                        .texOffs(4, 68).addBox(-0.96F, -0.96F, -4.15F, 1.92F, 1.92F, 0.70F)
                        // horn_bell_cavity (recessed dark interior bore inside the bell mouth)
                        .texOffs(196, 132).addBox(-0.72F, -0.72F, -4.22F, 1.44F, 1.44F, 0.14F)
                        // horn_rim_top (hollow rim top wall)
                        .texOffs(4, 68).addBox(-1.14F, -1.14F, -4.64F, 2.28F, 0.42F, 0.52F)
                        // horn_rim_bottom (hollow rim bottom wall)
                        .texOffs(4, 68).addBox(-1.14F, 0.72F, -4.64F, 2.28F, 0.42F, 0.52F)
                        // horn_rim_left (hollow rim left wall)
                        .texOffs(4, 68).addBox(-1.14F, -0.72F, -4.64F, 0.42F, 1.44F, 0.52F)
                        // horn_rim_right (hollow rim right wall)
                        .texOffs(4, 68).addBox(0.72F, -0.72F, -4.64F, 0.42F, 1.44F, 0.52F)
                , PartPose.offsetAndRotation(0.0F, -11.4F, -3.55F, -18.0F * Mth.DEG_TO_RAD, 0.0F, 0.0F));

        // Group: scroll_book (Sacred Scroll & Illuminated Tome / 捲軸書本天使)
        PartDefinition part_scroll_book = part_root.addOrReplaceChild("scroll_book",
                CubeListBuilder.create()
                        // book_spine_gold
                        .texOffs(4, 68).addBox(-0.32F, -0.35F, -1.45F, 0.64F, 0.42F, 2.90F)
                        // scroll_roll_front
                        .texOffs(4, 4).addBox(-1.85F, -0.52F, -1.72F, 3.70F, 0.66F, 0.66F)
                        // scroll_cap_left
                        .texOffs(4, 68).addBox(-2.12F, -0.58F, -1.78F, 0.30F, 0.78F, 0.78F)
                        // scroll_cap_right
                        .texOffs(4, 68).addBox(1.82F, -0.58F, -1.78F, 0.30F, 0.78F, 0.78F)
                        // scroll_ribbon_gold
                        .texOffs(4, 68).addBox(-0.22F, -0.56F, -1.76F, 0.44F, 0.74F, 0.74F)
                , PartPose.offsetAndRotation(0.0F, -10.55F, -3.75F, 26.0F * Mth.DEG_TO_RAD, 0.0F, 0.0F));

        part_scroll_book.addOrReplaceChild("book_cover_left",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(-2.15F, -0.14F, -1.38F, 2.15F, 0.24F, 2.76F)
                        .texOffs(4, 4).addBox(-1.98F, -0.34F, -1.24F, 1.92F, 0.22F, 2.48F),
                PartPose.offsetAndRotation(-0.15F, -0.15F, 0.0F, 0.0F, 0.0F, 20.0F * Mth.DEG_TO_RAD));

        part_scroll_book.addOrReplaceChild("book_cover_right",
                CubeListBuilder.create()
                        .texOffs(4, 68).addBox(0.0F, -0.14F, -1.38F, 2.15F, 0.24F, 2.76F)
                        .texOffs(4, 4).addBox(0.06F, -0.34F, -1.24F, 1.92F, 0.22F, 2.48F),
                PartPose.offsetAndRotation(0.15F, -0.15F, 0.0F, 0.0F, 0.0F, -20.0F * Mth.DEG_TO_RAD));

        // Group: light_orb (Celestial Light Orb / 光球天使)
        PartDefinition part_light_orb = part_root.addOrReplaceChild("light_orb",
                CubeListBuilder.create()
                        // orb_core_sphere
                        .texOffs(4, 4).addBox(-1.05F, -1.05F, -1.05F, 2.10F, 2.10F, 2.10F)
                        // orb_equator_ring_gold
                        .texOffs(4, 68).addBox(-1.32F, -0.18F, -1.32F, 2.64F, 0.36F, 2.64F)
                        // orb_meridian_ring_gold
                        .texOffs(4, 68).addBox(-0.18F, -1.32F, -1.32F, 0.36F, 2.64F, 2.64F)
                , PartPose.offset(0.0F, -10.85F, -4.05F));

        // Group: sword (Celestial Porcelain & Gold Sword / 拿劍的天使)
        PartDefinition part_sword = part_root.addOrReplaceChild("sword",
                CubeListBuilder.create()
                        // sword_pommel_gold
                        .texOffs(4, 68).addBox(-0.46F, 1.55F, -0.46F, 0.92F, 0.72F, 0.92F)
                        // sword_grip_gold
                        .texOffs(4, 68).addBox(-0.30F, -0.35F, -0.30F, 0.60F, 1.95F, 0.60F)
                        // sword_guard_center_gold
                        .texOffs(4, 68).addBox(-1.75F, -0.82F, -0.42F, 3.50F, 0.52F, 0.84F)
                        // sword_guard_wing_l_gold
                        .texOffs(4, 68).addBox(-2.25F, -1.02F, -0.34F, 0.60F, 0.55F, 0.68F)
                        // sword_guard_wing_r_gold
                        .texOffs(4, 68).addBox(1.65F, -1.02F, -0.34F, 0.60F, 0.55F, 0.68F)
                        // sword_blade_lower_porcelain
                        .texOffs(4, 4).addBox(-0.68F, -4.40F, -0.18F, 1.36F, 3.60F, 0.36F)
                        // sword_blade_upper_porcelain
                        .texOffs(4, 4).addBox(-0.52F, -7.40F, -0.15F, 1.04F, 3.05F, 0.30F)
                        // sword_blade_tip_porcelain
                        .texOffs(4, 4).addBox(-0.30F, -8.65F, -0.11F, 0.60F, 1.30F, 0.22F)
                        // sword_gold_fuller (central golden ridge along the blade)
                        .texOffs(4, 68).addBox(-0.16F, -6.95F, -0.22F, 0.32F, 6.15F, 0.44F)
                , PartPose.offsetAndRotation(0.0F, -10.55F, -4.05F, 14.0F * Mth.DEG_TO_RAD, 0.0F, 0.0F));

        // Group: shield (Round White-Porcelain Shield with Central Golden Cross / 圓盾中間有黃金十字的天使)
        PartDefinition part_shield = part_root.addOrReplaceChild("shield",
                CubeListBuilder.create()
                        // shield_disc_core (octagonal stepped round porcelain disc)
                        .texOffs(4, 4).addBox(-2.20F, -2.20F, -0.24F, 4.40F, 4.40F, 0.48F)
                        // shield_disc_horiz_round
                        .texOffs(4, 4).addBox(-2.85F, -1.45F, -0.22F, 5.70F, 2.90F, 0.44F)
                        // shield_disc_vert_round
                        .texOffs(4, 4).addBox(-1.45F, -2.85F, -0.22F, 2.90F, 5.70F, 0.44F)
                        // shield_rim_top_gold
                        .texOffs(4, 68).addBox(-1.55F, -3.12F, -0.30F, 3.10F, 0.32F, 0.60F)
                        // shield_rim_bottom_gold
                        .texOffs(4, 68).addBox(-1.55F, 2.80F, -0.30F, 3.10F, 0.32F, 0.60F)
                        // shield_rim_left_gold
                        .texOffs(4, 68).addBox(-3.12F, -1.55F, -0.30F, 0.32F, 3.10F, 0.60F)
                        // shield_rim_right_gold
                        .texOffs(4, 68).addBox(2.80F, -1.55F, -0.30F, 0.32F, 3.10F, 0.60F)
                        // shield_rim_tl_gold
                        .texOffs(4, 68).addBox(-2.45F, -2.45F, -0.29F, 0.95F, 0.35F, 0.58F)
                        // shield_rim_tr_gold
                        .texOffs(4, 68).addBox(1.50F, -2.45F, -0.29F, 0.95F, 0.35F, 0.58F)
                        // shield_rim_bl_gold
                        .texOffs(4, 68).addBox(-2.45F, 2.10F, -0.29F, 0.95F, 0.35F, 0.58F)
                        // shield_rim_br_gold
                        .texOffs(4, 68).addBox(1.50F, 2.10F, -0.29F, 0.95F, 0.35F, 0.58F)
                        // shield_golden_cross_vertical (central golden cross upright bar on front face -Z)
                        .texOffs(4, 68).addBox(-0.42F, -2.15F, -0.40F, 0.84F, 4.30F, 0.22F)
                        // shield_golden_cross_horizontal (central golden cross crossbar on front face -Z)
                        .texOffs(4, 68).addBox(-1.85F, -0.58F, -0.40F, 3.70F, 0.84F, 0.22F)
                        // shield_golden_cross_boss (raised golden emblem at the cross intersection)
                        .texOffs(4, 68).addBox(-0.56F, -0.72F, -0.46F, 1.12F, 1.12F, 0.16F)
                , PartPose.offsetAndRotation(0.0F, -10.55F, -4.18F, -6.0F * Mth.DEG_TO_RAD, 0.0F, 0.0F));

        // Group: wing_left (BB origin: [1.8, 14.2, 2.1])
        PartDefinition part_wing_left = part_root.addOrReplaceChild("wing_left",
                CubeListBuilder.create()
                , PartPose.offset(-1.8F, -14.2F, 2.1F));

        part_wing_left.addOrReplaceChild("wing_left_scapula_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.675F, -0.384F, -0.375F, 1.35F, 3.2F, 0.75F),
                PartPose.offsetAndRotation(-0.475F, -1.616F, 0.225F, -6.0F * Mth.DEG_TO_RAD, 10.0F * Mth.DEG_TO_RAD, 16.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_scapula_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.725F, -0.408F, -0.35F, 1.45F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(-1.425F, -2.392F, 0.3F, -5.0F * Mth.DEG_TO_RAD, 13.0F * Mth.DEG_TO_RAD, 26.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_scapula_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.7F, -0.372F, -0.31F, 1.4F, 3.1F, 0.62F),
                PartPose.offsetAndRotation(-2.4F, -2.328F, 0.41F, -4.0F * Mth.DEG_TO_RAD, 16.0F * Mth.DEG_TO_RAD, 34.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_1",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.444F, -0.744F, -0.18F, 0.888F, 6.2F, 0.36F),
                PartPose.offsetAndRotation(-2.444F, -2.656F, 0.23F, -4.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD, 16.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_2",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.452F, -0.847F, -0.18F, 0.904F, 7.0583F, 0.36F),
                PartPose.offsetAndRotation(-3.513F, -2.8308F, 0.345F, -4.3F * Mth.DEG_TO_RAD, 14.8F * Mth.DEG_TO_RAD, 9.2F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_3",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.46F, -0.9377F, -0.18F, 0.92F, 7.8139F, 0.36F),
                PartPose.offsetAndRotation(-4.508F, -2.788F, 0.46F, -4.6F * Mth.DEG_TO_RAD, 15.6F * Mth.DEG_TO_RAD, 2.4F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_4",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.468F, -1.0065F, -0.18F, 0.936F, 8.3874F, 0.36F),
                PartPose.offsetAndRotation(-5.3599F, -2.5274F, 0.575F, -4.9F * Mth.DEG_TO_RAD, 16.4F * Mth.DEG_TO_RAD, -4.4F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_5",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.476F, -1.0459F, -0.18F, 0.952F, 8.7164F, 0.36F),
                PartPose.offsetAndRotation(-6.0091F, -2.0117F, 0.69F, -5.2F * Mth.DEG_TO_RAD, 17.2F * Mth.DEG_TO_RAD, -11.2F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_6",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.476F, -1.0513F, -0.18F, 0.952F, 8.7606F, 0.36F),
                PartPose.offsetAndRotation(-6.4013F, -1.2142F, 0.805F, -5.5F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_7",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.468F, -1.0206F, -0.18F, 0.936F, 8.5054F, 0.36F),
                PartPose.offsetAndRotation(-6.5066F, -0.1277F, 0.92F, -5.8F * Mth.DEG_TO_RAD, 18.8F * Mth.DEG_TO_RAD, -24.8F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_8",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.46F, -0.9556F, -0.18F, 0.92F, 7.9634F, 0.36F),
                PartPose.offsetAndRotation(-6.3216F, 1.2332F, 1.035F, -6.1F * Mth.DEG_TO_RAD, 19.6F * Mth.DEG_TO_RAD, -31.6F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_9",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.452F, -0.8606F, -0.18F, 0.904F, 7.1725F, 0.36F),
                PartPose.offsetAndRotation(-5.8541F, 2.8322F, 1.15F, -6.4F * Mth.DEG_TO_RAD, 20.4F * Mth.DEG_TO_RAD, -38.4F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_10",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.444F, -0.7431F, -0.18F, 0.888F, 6.1928F, 0.36F),
                PartPose.offsetAndRotation(-5.1303F, 4.6146F, 1.265F, -6.7F * Mth.DEG_TO_RAD, 21.2F * Mth.DEG_TO_RAD, -45.2F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_primary_11",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.436F, -0.612F, -0.18F, 0.872F, 5.1F, 0.36F),
                PartPose.offsetAndRotation(-4.1936F, 6.512F, 1.38F, -7.0F * Mth.DEG_TO_RAD, 22.0F * Mth.DEG_TO_RAD, -52.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.552F, -0.18F, 0.95F, 4.6F, 0.36F),
                PartPose.offsetAndRotation(-1.275F, -1.648F, 0.56F, -5.0F * Mth.DEG_TO_RAD, 15.0F * Mth.DEG_TO_RAD, 10.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.6353F, -0.18F, 0.95F, 5.2942F, 0.36F),
                PartPose.offsetAndRotation(-2.578F, -1.535F, 0.6814F, -5.3571F * Mth.DEG_TO_RAD, 16.0F * Mth.DEG_TO_RAD, 2.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7021F, -0.18F, 0.95F, 5.8509F, 0.36F),
                PartPose.offsetAndRotation(-3.6937F, -1.1755F, 0.8029F, -5.7143F * Mth.DEG_TO_RAD, 17.0F * Mth.DEG_TO_RAD, -6.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_4",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7392F, -0.18F, 0.95F, 6.1599F, 0.36F),
                PartPose.offsetAndRotation(-4.4617F, -0.543F, 0.9243F, -6.0714F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_5",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7392F, -0.18F, 0.95F, 6.1599F, 0.36F),
                PartPose.offsetAndRotation(-4.7715F, 0.3989F, 1.0457F, -6.4286F * Mth.DEG_TO_RAD, 19.0F * Mth.DEG_TO_RAD, -22.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_6",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7021F, -0.18F, 0.95F, 5.8509F, 0.36F),
                PartPose.offsetAndRotation(-4.5786F, 1.6417F, 1.1671F, -6.7857F * Mth.DEG_TO_RAD, 20.0F * Mth.DEG_TO_RAD, -30.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_7",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.6353F, -0.18F, 0.95F, 5.2942F, 0.36F),
                PartPose.offsetAndRotation(-3.9108F, 3.1263F, 1.2886F, -7.1429F * Mth.DEG_TO_RAD, 21.0F * Mth.DEG_TO_RAD, -38.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_secondary_8",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.552F, -0.18F, 0.95F, 4.6F, 0.36F),
                PartPose.offsetAndRotation(-2.864F, 4.752F, 1.41F, -7.5F * Mth.DEG_TO_RAD, 22.0F * Mth.DEG_TO_RAD, -46.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.36F, -0.17F, 0.92F, 3.0F, 0.34F),
                PartPose.offsetAndRotation(-0.76F, -1.04F, 0.82F, -6.0F * Mth.DEG_TO_RAD, 16.0F * Mth.DEG_TO_RAD, 8.0F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4235F, -0.17F, 0.92F, 3.529F, 0.34F),
                PartPose.offsetAndRotation(-1.48F, -0.7455F, 0.91F, -6.4F * Mth.DEG_TO_RAD, 17.0F * Mth.DEG_TO_RAD, -0.8F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4628F, -0.17F, 0.92F, 3.856F, 0.34F),
                PartPose.offsetAndRotation(-2.2F, -0.2732F, 1.0F, -6.8F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD, -9.6F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_4",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4628F, -0.17F, 0.92F, 3.856F, 0.34F),
                PartPose.offsetAndRotation(-2.92F, 0.4868F, 1.09F, -7.2F * Mth.DEG_TO_RAD, 19.0F * Mth.DEG_TO_RAD, -18.4F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_5",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4235F, -0.17F, 0.92F, 3.529F, 0.34F),
                PartPose.offsetAndRotation(-3.64F, 1.5345F, 1.18F, -7.6F * Mth.DEG_TO_RAD, 20.0F * Mth.DEG_TO_RAD, -27.2F * Mth.DEG_TO_RAD));
        part_wing_left.addOrReplaceChild("wing_left_covert_6",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.36F, -0.17F, 0.92F, 3.0F, 0.34F),
                PartPose.offsetAndRotation(-4.36F, 2.76F, 1.27F, -8.0F * Mth.DEG_TO_RAD, 21.0F * Mth.DEG_TO_RAD, -36.0F * Mth.DEG_TO_RAD));

        // Group: wing_right (BB origin: [-1.8, 14.2, 2.1])
        PartDefinition part_wing_right = part_root.addOrReplaceChild("wing_right",
                CubeListBuilder.create()
                , PartPose.offset(1.8F, -14.2F, 2.1F));

        part_wing_right.addOrReplaceChild("wing_right_scapula_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.675F, -0.384F, -0.375F, 1.35F, 3.2F, 0.75F),
                PartPose.offsetAndRotation(0.475F, -1.616F, 0.225F, -6.0F * Mth.DEG_TO_RAD, -10.0F * Mth.DEG_TO_RAD, -16.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_scapula_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.725F, -0.408F, -0.35F, 1.45F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(1.425F, -2.392F, 0.3F, -5.0F * Mth.DEG_TO_RAD, -13.0F * Mth.DEG_TO_RAD, -26.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_scapula_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.7F, -0.372F, -0.31F, 1.4F, 3.1F, 0.62F),
                PartPose.offsetAndRotation(2.4F, -2.328F, 0.41F, -4.0F * Mth.DEG_TO_RAD, -16.0F * Mth.DEG_TO_RAD, -34.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_1",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.444F, -0.744F, -0.18F, 0.888F, 6.2F, 0.36F),
                PartPose.offsetAndRotation(2.444F, -2.656F, 0.23F, -4.0F * Mth.DEG_TO_RAD, -14.0F * Mth.DEG_TO_RAD, -16.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_2",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.452F, -0.847F, -0.18F, 0.904F, 7.0583F, 0.36F),
                PartPose.offsetAndRotation(3.513F, -2.8308F, 0.345F, -4.3F * Mth.DEG_TO_RAD, -14.8F * Mth.DEG_TO_RAD, -9.2F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_3",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.46F, -0.9377F, -0.18F, 0.92F, 7.8139F, 0.36F),
                PartPose.offsetAndRotation(4.508F, -2.788F, 0.46F, -4.6F * Mth.DEG_TO_RAD, -15.6F * Mth.DEG_TO_RAD, -2.4F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_4",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.468F, -1.0065F, -0.18F, 0.936F, 8.3874F, 0.36F),
                PartPose.offsetAndRotation(5.3599F, -2.5274F, 0.575F, -4.9F * Mth.DEG_TO_RAD, -16.4F * Mth.DEG_TO_RAD, 4.4F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_5",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.476F, -1.0459F, -0.18F, 0.952F, 8.7164F, 0.36F),
                PartPose.offsetAndRotation(6.0091F, -2.0117F, 0.69F, -5.2F * Mth.DEG_TO_RAD, -17.2F * Mth.DEG_TO_RAD, 11.2F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_6",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.476F, -1.0513F, -0.18F, 0.952F, 8.7606F, 0.36F),
                PartPose.offsetAndRotation(6.4013F, -1.2142F, 0.805F, -5.5F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD, 18.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_7",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.468F, -1.0206F, -0.18F, 0.936F, 8.5054F, 0.36F),
                PartPose.offsetAndRotation(6.5066F, -0.1277F, 0.92F, -5.8F * Mth.DEG_TO_RAD, -18.8F * Mth.DEG_TO_RAD, 24.8F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_8",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.46F, -0.9556F, -0.18F, 0.92F, 7.9634F, 0.36F),
                PartPose.offsetAndRotation(6.3216F, 1.2332F, 1.035F, -6.1F * Mth.DEG_TO_RAD, -19.6F * Mth.DEG_TO_RAD, 31.6F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_9",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.452F, -0.8606F, -0.18F, 0.904F, 7.1725F, 0.36F),
                PartPose.offsetAndRotation(5.8541F, 2.8322F, 1.15F, -6.4F * Mth.DEG_TO_RAD, -20.4F * Mth.DEG_TO_RAD, 38.4F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_10",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.444F, -0.7431F, -0.18F, 0.888F, 6.1928F, 0.36F),
                PartPose.offsetAndRotation(5.1303F, 4.6146F, 1.265F, -6.7F * Mth.DEG_TO_RAD, -21.2F * Mth.DEG_TO_RAD, 45.2F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_primary_11",
                CubeListBuilder.create()
                        .texOffs(68, 68).addBox(-0.436F, -0.612F, -0.18F, 0.872F, 5.1F, 0.36F),
                PartPose.offsetAndRotation(4.1936F, 6.512F, 1.38F, -7.0F * Mth.DEG_TO_RAD, -22.0F * Mth.DEG_TO_RAD, 52.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.552F, -0.18F, 0.95F, 4.6F, 0.36F),
                PartPose.offsetAndRotation(1.275F, -1.648F, 0.56F, -5.0F * Mth.DEG_TO_RAD, -15.0F * Mth.DEG_TO_RAD, -10.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.6353F, -0.18F, 0.95F, 5.2942F, 0.36F),
                PartPose.offsetAndRotation(2.578F, -1.535F, 0.6814F, -5.3571F * Mth.DEG_TO_RAD, -16.0F * Mth.DEG_TO_RAD, -2.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7021F, -0.18F, 0.95F, 5.8509F, 0.36F),
                PartPose.offsetAndRotation(3.6937F, -1.1755F, 0.8029F, -5.7143F * Mth.DEG_TO_RAD, -17.0F * Mth.DEG_TO_RAD, 6.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_4",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7392F, -0.18F, 0.95F, 6.1599F, 0.36F),
                PartPose.offsetAndRotation(4.4617F, -0.543F, 0.9243F, -6.0714F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD, 14.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_5",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7392F, -0.18F, 0.95F, 6.1599F, 0.36F),
                PartPose.offsetAndRotation(4.7715F, 0.3989F, 1.0457F, -6.4286F * Mth.DEG_TO_RAD, -19.0F * Mth.DEG_TO_RAD, 22.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_6",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.7021F, -0.18F, 0.95F, 5.8509F, 0.36F),
                PartPose.offsetAndRotation(4.5786F, 1.6417F, 1.1671F, -6.7857F * Mth.DEG_TO_RAD, -20.0F * Mth.DEG_TO_RAD, 30.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_7",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.6353F, -0.18F, 0.95F, 5.2942F, 0.36F),
                PartPose.offsetAndRotation(3.9108F, 3.1263F, 1.2886F, -7.1429F * Mth.DEG_TO_RAD, -21.0F * Mth.DEG_TO_RAD, 38.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_secondary_8",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.475F, -0.552F, -0.18F, 0.95F, 4.6F, 0.36F),
                PartPose.offsetAndRotation(2.864F, 4.752F, 1.41F, -7.5F * Mth.DEG_TO_RAD, -22.0F * Mth.DEG_TO_RAD, 46.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_1",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.36F, -0.17F, 0.92F, 3.0F, 0.34F),
                PartPose.offsetAndRotation(0.76F, -1.04F, 0.82F, -6.0F * Mth.DEG_TO_RAD, -16.0F * Mth.DEG_TO_RAD, -8.0F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_2",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4235F, -0.17F, 0.92F, 3.529F, 0.34F),
                PartPose.offsetAndRotation(1.48F, -0.7455F, 0.91F, -6.4F * Mth.DEG_TO_RAD, -17.0F * Mth.DEG_TO_RAD, 0.8F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_3",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4628F, -0.17F, 0.92F, 3.856F, 0.34F),
                PartPose.offsetAndRotation(2.2F, -0.2732F, 1.0F, -6.8F * Mth.DEG_TO_RAD, -18.0F * Mth.DEG_TO_RAD, 9.6F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_4",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4628F, -0.17F, 0.92F, 3.856F, 0.34F),
                PartPose.offsetAndRotation(2.92F, 0.4868F, 1.09F, -7.2F * Mth.DEG_TO_RAD, -19.0F * Mth.DEG_TO_RAD, 18.4F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_5",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.4235F, -0.17F, 0.92F, 3.529F, 0.34F),
                PartPose.offsetAndRotation(3.64F, 1.5345F, 1.18F, -7.6F * Mth.DEG_TO_RAD, -20.0F * Mth.DEG_TO_RAD, 27.2F * Mth.DEG_TO_RAD));
        part_wing_right.addOrReplaceChild("wing_right_covert_6",
                CubeListBuilder.create()
                        .texOffs(196, 68).addBox(-0.46F, -0.36F, -0.17F, 0.92F, 3.0F, 0.34F),
                PartPose.offsetAndRotation(4.36F, 2.76F, 1.27F, -8.0F * Mth.DEG_TO_RAD, -21.0F * Mth.DEG_TO_RAD, 36.0F * Mth.DEG_TO_RAD));

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void applyPerFaceUVs(ModelPart bakedRoot) {
        try {
            Field polygonsField = null;
            for (Field f : ModelPart.Cube.class.getDeclaredFields()) {
                if (f.getType().isArray() && f.getType().getComponentType().getSimpleName().equals("Polygon")) {
                    f.setAccessible(true);
                    polygonsField = f;
                    break;
                }
            }
            if (polygonsField == null) {
                return;
            }
            Class<?> polygonClass = polygonsField.getType().getComponentType();
            Field verticesField = null;
            for (Field f : polygonClass.getDeclaredFields()) {
                if (f.getType().isArray() && f.getType().getComponentType().getSimpleName().equals("Vertex")) {
                    f.setAccessible(true);
                    verticesField = f;
                    break;
                }
            }
            if (verticesField == null) {
                return;
            }
            Class<?> vertexClass = verticesField.getType().getComponentType();
            Method remapMethod = null;
            for (Method m : vertexClass.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 2 && params[0] == float.class && params[1] == float.class
                        && m.getReturnType() == vertexClass) {
                    m.setAccessible(true);
                    remapMethod = m;
                    break;
                }
            }
            if (remapMethod == null) {
                return;
            }

            final Field finalPolygonsField = polygonsField;
            final Field finalVerticesField = verticesField;
            final Method finalRemapMethod = remapMethod;

            PoseStack dummyStack = new PoseStack();
            bakedRoot.visit(dummyStack, (pose, path, cubeIndex, cube) -> {
                String cleanPath = path.startsWith("/") ? path.substring(1) : path;
                float[] uv = FACE_UV_MAP.get(cleanPath + "#" + cubeIndex);
                if (uv == null) {
                    return;
                }
                float nu1 = uv[0] / TEX_WIDTH;
                float nv1 = uv[1] / TEX_HEIGHT;
                float nu2 = uv[2] / TEX_WIDTH;
                float nv2 = uv[3] / TEX_HEIGHT;
                try {
                    Object[] polygons = (Object[]) finalPolygonsField.get(cube);
                    if (polygons == null) {
                        return;
                    }
                    for (Object poly : polygons) {
                        if (poly == null) {
                            continue;
                        }
                        Object[] vertices = (Object[]) finalVerticesField.get(poly);
                        if (vertices != null && vertices.length == 4) {
                            vertices[0] = finalRemapMethod.invoke(vertices[0], nu2, nv1);
                            vertices[1] = finalRemapMethod.invoke(vertices[1], nu1, nv1);
                            vertices[2] = finalRemapMethod.invoke(vertices[2], nu1, nv2);
                            vertices[3] = finalRemapMethod.invoke(vertices[3], nu2, nv2);
                        }
                    }
                } catch (Exception ignored) {
                }
            });
        } catch (Exception ignored) {
        }
    }

    private static Map<String, float[]> createFaceUvMap() {
        Map<String, float[]> map = new HashMap<>(160);
        map.put("root/body#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/body#1", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/body#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/body#3", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body#4", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_1#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_2#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_3#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_4#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_5#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_6#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_7#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_8#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_9#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_10#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_11#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_12#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_13#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_14#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_15#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/body/pleat_rad_16/skirt_panel_16#0", new float[]{132.0F, 4.0F, 188.0F, 60.0F});
        map.put("root/head#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head#1", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/temple_side_l#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/temple_side_r#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/face_lower_plane#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/cheek_malar_l#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/cheek_malar_r#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/jaw_mandible_l#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/jaw_mandible_r#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/chin_tip#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/head_occiput#0", new float[]{68.0F, 4.0F, 124.0F, 60.0F});
        map.put("root/head/hair#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair#1", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair#2", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/hair_back_upper#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/hair_back_mid#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/hair_back_curl#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/bang_arch_left_1#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/bang_arch_left_2#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/bang_arch_right_1#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/bang_arch_right_2#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/wave_left_tier1#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/wave_left_tier2#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/wave_right_tier1#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/hair/wave_right_tier2#0", new float[]{196.0F, 4.0F, 252.0F, 60.0F});
        map.put("root/head/halo#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_2#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_3#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_4#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_5#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_6#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_7#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_8#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_9#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_10#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_11#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/head/halo/halo_seg_12#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/arm_left/arm_left_upper#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/arm_left/arm_left_forearm#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/arm_left/arm_left_cuff#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/arm_left/hand_left#0", new float[]{132.0F, 68.0F, 188.0F, 124.0F});
        map.put("root/arm_right/arm_right_upper#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/arm_right/arm_right_forearm#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/arm_right/arm_right_cuff#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/arm_right/hand_right#0", new float[]{132.0F, 68.0F, 188.0F, 124.0F});
        map.put("root/lyre#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#1", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#3", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#4", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#5", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre#6", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre/lyre_arm_l_low#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre/lyre_arm_l_up#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre/lyre_arm_r_low#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/lyre/lyre_arm_r_up#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/wing_left/wing_left_scapula_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_scapula_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_scapula_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_1#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_2#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_3#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_4#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_5#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_6#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_7#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_8#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_9#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_10#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_primary_11#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_4#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_5#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_6#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_7#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_secondary_8#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_4#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_5#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_left/wing_left_covert_6#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_scapula_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_scapula_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_scapula_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_1#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_2#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_3#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_4#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_5#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_6#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_7#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_8#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_9#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_10#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_primary_11#0", new float[]{68.0F, 68.0F, 124.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_4#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_5#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_6#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_7#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_secondary_8#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_1#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_2#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_3#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_4#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_5#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/wing_right/wing_right_covert_6#0", new float[]{196.0F, 68.0F, 252.0F, 124.0F});
        map.put("root/horn#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#1", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#3", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#4", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#5", new float[]{196.0F, 132.0F, 252.0F, 188.0F});
        map.put("root/horn#6", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#7", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#8", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/horn#9", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book#1", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/scroll_book#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book#3", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book#4", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book/book_cover_left#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book/book_cover_left#1", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/scroll_book/book_cover_right#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/scroll_book/book_cover_right#1", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/light_orb#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/light_orb#1", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/light_orb#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#0", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#1", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#2", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#3", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#4", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/sword#5", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/sword#6", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/sword#7", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/sword#8", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#0", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/shield#1", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/shield#2", new float[]{4.0F, 4.0F, 60.0F, 60.0F});
        map.put("root/shield#3", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#4", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#5", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#6", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#7", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#8", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#9", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#10", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#11", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#12", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        map.put("root/shield#13", new float[]{4.0F, 68.0F, 60.0F, 124.0F});
        return map;
    }

    private void applyRelicVisibilityAndPose(AngelVariant variant, float ageInTicks, float raiseHandsProgress) {
        this.lyre.visible = (variant == AngelVariant.LYRE);
        this.horn.visible = (variant == AngelVariant.HORN);
        this.scrollBook.visible = (variant == AngelVariant.SCROLL_BOOK);
        this.lightOrb.visible = (variant == AngelVariant.LIGHT_ORB);
        this.sword.visible = (variant == AngelVariant.SWORD);
        this.shield.visible = (variant == AngelVariant.SHIELD);

        if (variant == AngelVariant.HORN) {
            this.armLeft.xRot -= 0.28F;
            this.armRight.xRot -= 0.28F;
            this.horn.y += Mth.sin(ageInTicks * 0.14F) * 0.12F;
        } else if (variant == AngelVariant.SCROLL_BOOK) {
            this.armLeft.xRot -= 0.10F;
            this.armRight.xRot -= 0.10F;
        } else if (variant == AngelVariant.LIGHT_ORB) {
            this.armLeft.xRot -= 0.14F;
            this.armRight.xRot -= 0.14F;
            this.lightOrb.y += Mth.sin(ageInTicks * 0.18F) * 0.22F;
            this.lightOrb.yRot = ageInTicks * 0.05F;
            this.lightOrb.zRot = Mth.sin(ageInTicks * 0.10F) * 0.12F;
        } else if (variant == AngelVariant.SWORD) {
            // 拿劍天使：雙手握持劍柄
            this.armLeft.yRot -= 0.18F;
            this.armRight.yRot += 0.18F;
            this.armLeft.xRot -= 0.08F;
            this.armRight.xRot -= 0.08F;
        } else if (variant == AngelVariant.SHIELD) {
            // 圓盾天使：雙手穩定托舉中央鑲有黃金十字的白瓷圓盾
            this.armLeft.xRot -= 0.06F;
            this.armRight.xRot -= 0.06F;
        } else if (variant == AngelVariant.EMPTY_HAND) {
            // 空手天使：平時雙手溫婉收攏；7位天使齊聚時大幅張開雙臂舉向蒼穹
            this.armLeft.yRot -= 0.22F * (1.0F - raiseHandsProgress);
            this.armRight.yRot += 0.22F * (1.0F - raiseHandsProgress);
            if (raiseHandsProgress > 0.001F) {
                this.armLeft.xRot = Mth.lerp(raiseHandsProgress, this.armLeft.xRot, -2.36F);
                this.armRight.xRot = Mth.lerp(raiseHandsProgress, this.armRight.xRot, -2.36F);
                this.armLeft.yRot = Mth.lerp(raiseHandsProgress, this.armLeft.yRot, 0.44F);
                this.armRight.yRot = Mth.lerp(raiseHandsProgress, this.armRight.yRot, -0.44F);
                this.armLeft.zRot = Mth.lerp(raiseHandsProgress, this.armLeft.zRot, 0.72F);
                this.armRight.zRot = Mth.lerp(raiseHandsProgress, this.armRight.zRot, -0.72F);
                this.head.xRot = Mth.lerp(raiseHandsProgress, this.head.xRot, -0.32F);
            }
        }
    }

    public void setupStatuePose() {
        setupStatuePose(AngelVariant.LYRE);
    }

    public void setupStatuePose(AngelVariant variant) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.wingLeft.yRot = 0.22F;
        this.wingRight.yRot = -0.22F;
        applyRelicVisibilityAndPose(variant, 0.0F, 0.0F);
    }

    private float currentRaiseHands = 0.0F;

    @Override
    public void prepareMobModel(AngelPorcelainFlyEntity entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.currentFlightTilt = entity.getFlightTilt(partialTick);
        this.currentRaiseHands = entity.getRaiseHandsProgress(partialTick);
    }

    @Override
    public void setupAnim(AngelPorcelainFlyEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        AngelVariant variant = entity.getAngelVariant();
        if (entity.isStatueMode()) {
            this.setupStatuePose(variant);
            return;
        }
        this.root.getAllParts().forEach(ModelPart::resetPose);

        float hoverBob = Mth.sin(ageInTicks * 0.14F) * 0.45F;
        this.root.y += hoverBob;
        this.root.xRot = this.currentFlightTilt;

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = (headPitch * Mth.DEG_TO_RAD) - (this.currentFlightTilt * 0.65F);

        this.halo.y += Mth.sin(ageInTicks * 0.18F) * 0.25F;
        this.halo.yRot = ageInTicks * 0.04F;

        float speedFactor = Mth.clamp(this.currentFlightTilt / 0.30F, 0.0F, 1.0F);
        float flapSpeed = Mth.lerp(speedFactor, 0.24F, 0.46F);
        float flapAmp = Mth.lerp(speedFactor, 0.26F, 0.48F);
        float wingSwing = Mth.sin(ageInTicks * flapSpeed) * flapAmp;

        this.wingLeft.yRot = 0.22F + wingSwing;
        this.wingRight.yRot = -0.22F - wingSwing;
        this.wingLeft.zRot = Mth.cos(ageInTicks * flapSpeed) * 0.08F;
        this.wingRight.zRot = -Mth.cos(ageInTicks * flapSpeed) * 0.08F;

        float armSway = Mth.sin(ageInTicks * 0.14F) * 0.04F;
        this.armLeft.xRot += armSway;
        this.armRight.xRot += armSway;
        this.lyre.xRot += armSway;
        this.horn.xRot += armSway;
        this.scrollBook.xRot += armSway;
        this.lightOrb.xRot += armSway;
        this.sword.xRot += armSway;
        this.shield.xRot += armSway;

        applyRelicVisibilityAndPose(variant, ageInTicks, this.currentRaiseHands);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer,
                               int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

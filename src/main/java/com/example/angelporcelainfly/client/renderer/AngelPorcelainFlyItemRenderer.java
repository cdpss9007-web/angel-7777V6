package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.client.model.AngelPorcelainFlyModel;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.item.AngelPorcelainFlyStatueItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class AngelPorcelainFlyItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_porcelain_fly.png");

    private AngelPorcelainFlyModel model;

    public AngelPorcelainFlyItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (this.model == null) {
            this.model = new AngelPorcelainFlyModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(AngelPorcelainFlyModel.LAYER_LOCATION)
            );
        }

        AngelVariant variant = AngelVariant.LYRE;
        if (stack.getItem() instanceof AngelPorcelainFlyStatueItem statueItem) {
            variant = statueItem.getVariant();
        }
        this.model.setupStatuePose(variant);

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.model.renderToBuffer(poseStack, vertexConsumer, packedLight, packedOverlay, 0xFFFFFFFF);

        poseStack.popPose();
    }
}

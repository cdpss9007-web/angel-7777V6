package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.client.model.AngelPorcelainFlyModel;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class AngelPorcelainFlyRenderer extends MobRenderer<AngelPorcelainFlyEntity, AngelPorcelainFlyModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_porcelain_fly.png");

    public static final ResourceLocation HALO_RAY_TEX =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_halo_ray.png");

    private static final int BACK_RAY_COUNT = 64;
    private static final int HAND_RAY_COUNT = 44;

    public AngelPorcelainFlyRenderer(EntityRendererProvider.Context context) {
        super(context, new AngelPorcelainFlyModel(context.bakeLayer(AngelPorcelainFlyModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(AngelPorcelainFlyEntity entity) {
        return TEXTURE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(AngelPorcelainFlyEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(entity);
        if (translucent) {
            return RenderType.itemEntityTranslucentCull(texture);
        } else if (bodyVisible) {
            return RenderType.entityCutoutNoCull(texture);
        } else {
            return glowing ? RenderType.outline(texture) : null;
        }
    }

    @Override
    public void render(AngelPorcelainFlyEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        if (!entity.isInvisible() && !entity.isStatueMode()) {
            renderBackPlatinumGoldHalo(entity, partialTicks, poseStack, buffer);

            if (entity.getAngelVariant() == AngelVariant.LIGHT_ORB) {
                renderHeldLightOrbGlow(entity, partialTicks, poseStack, buffer);
            }

            if (entity.getAngelVariant() == AngelVariant.EMPTY_HAND) {
                float raiseProgress = entity.getRaiseHandsProgress(partialTicks);
                if (raiseProgress > 0.02F) {
                    renderEmptyHandDual44Rays(entity, partialTicks, raiseProgress, poseStack, buffer);
                }
            }
        }
    }

    /**
     * 在天使背後渲染 64 道細緻白金光輪。
     */
    private void renderBackPlatinumGoldHalo(AngelPorcelainFlyEntity entity, float partialTicks,
                                            PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));

        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        poseStack.translate(0.0F, 0.96F - hoverOffset, 0.42F);
        poseStack.mulPose(Axis.XP.rotation(-tilt));

        float choirBoost = entity.isInSevenChoir() ? 1.25F : (entity.isInSacredChoir() ? 1.12F : 1.0F);
        float pulse = (0.90F + Mth.sin(time * 0.14F) * 0.10F) * choirBoost;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));

        render64RayDisc(poseStack, vc, time, pulse);

        poseStack.popPose();
    }

    /**
     * 共用 64 道自發光白金光輪繪製核心（同時用於天使背後與持有神諭卷軸的玩家背後）。
     */
    public static void render64RayDisc(PoseStack poseStack, VertexConsumer vc, float time, float pulse) {
        float stepDeg = 360.0F / BACK_RAY_COUNT;

        for (int i = 0; i < BACK_RAY_COUNT; i++) {
            poseStack.pushPose();
            float rayAngle = i * stepDeg + time * 0.85F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(rayAngle));

            float baseLen;
            float tipWidth;
            int coreAlpha;
            if (i % 4 == 0) {
                baseLen = 0.96F;
                tipWidth = 0.044F;
                coreAlpha = 120;
            } else if (i % 2 == 0) {
                baseLen = 0.76F;
                tipWidth = 0.034F;
                coreAlpha = 95;
            } else {
                baseLen = 0.58F;
                tipWidth = 0.026F;
                coreAlpha = 72;
            }

            float length = baseLen * pulse;
            float baseWidth = tipWidth * 0.35F;
            float zOffset = (i % 2 == 0) ? 0.0F : 0.002F;

            Matrix4f mat = poseStack.last().pose();
            addGlowVertex(vc, mat, -baseWidth, 0.04F, zOffset, 0.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  baseWidth, 0.04F, zOffset, 1.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  tipWidth,  length, zOffset + 0.02F, 1.0F, 1.0F, 246, 208, 112, 0);
            addGlowVertex(vc, mat, -tipWidth,  length, zOffset + 0.02F, 0.0F, 1.0F, 246, 208, 112, 0);

            poseStack.popPose();
        }
    }

    /**
     * 空手天使在 7 位天使齊聚且雙手舉向天時，左手與右手各綻放 44 道神聖白金光芒。
     */
    private void renderEmptyHandDual44Rays(AngelPorcelainFlyEntity entity, float partialTicks,
                                           float raiseProgress, PoseStack poseStack, MultiBufferSource buffer) {
        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;
        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        float pulse = (0.88F + Mth.sin(time * 0.24F) * 0.12F) * raiseProgress;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));
        float stepDeg = 360.0F / HAND_RAY_COUNT;

        // 左手 (-0.34F) 與 右手 (+0.34F) 各 44 道光芒
        for (int handSide : new int[]{-1, 1}) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            poseStack.mulPose(Axis.XP.rotation(-tilt));
            poseStack.translate(handSide * 0.54F, 1.44F - hoverOffset, -0.02F);

            for (int i = 0; i < HAND_RAY_COUNT; i++) {
                poseStack.pushPose();
                float rotDir = (handSide < 0) ? 1.0F : -1.0F;
                poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg + time * 1.65F * rotDir));

                float baseLen = (i % 2 == 0) ? 0.44F : 0.31F;
                float length = baseLen * pulse;
                float tipWidth = (i % 2 == 0) ? 0.028F : 0.020F;
                float baseWidth = tipWidth * 0.32F;
                int alpha = Math.min(255, Math.round(((i % 2 == 0) ? 145 : 108) * raiseProgress));
                float zOff = (i % 2 == 0) ? 0.0F : 0.0015F;

                Matrix4f mat = poseStack.last().pose();
                addGlowVertex(vc, mat, -baseWidth, 0.015F, zOff, 0.0F, 0.0F, 255, 253, 240, alpha);
                addGlowVertex(vc, mat,  baseWidth, 0.015F, zOff, 1.0F, 0.0F, 255, 253, 240, alpha);
                addGlowVertex(vc, mat,  tipWidth,  length, zOff + 0.01F, 1.0F, 1.0F, 248, 214, 120, 0);
                addGlowVertex(vc, mat, -tipWidth,  length, zOff + 0.01F, 0.0F, 1.0F, 248, 214, 120, 0);

                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    /**
     * 光球天使專屬：在掌心前方的聖潔光球周圍渲染柔和自發光白金光暈。
     */
    private void renderHeldLightOrbGlow(AngelPorcelainFlyEntity entity, float partialTicks,
                                        PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        poseStack.translate(0.0F, 0.70F - hoverOffset, -0.26F);
        poseStack.mulPose(Axis.XP.rotation(-tilt));

        float pulse = 0.88F + Mth.sin(time * 0.22F) * 0.12F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));

        int orbRays = 24;
        float stepDeg = 360.0F / orbRays;
        for (int i = 0; i < orbRays; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg - time * 1.4F));
            float len = ((i % 2 == 0) ? 0.28F : 0.20F) * pulse;
            float w = 0.024F;
            Matrix4f mat = poseStack.last().pose();
            addGlowVertex(vc, mat, -w * 0.4F, 0.01F, 0.0F, 0.0F, 0.0F, 255, 253, 242, 130);
            addGlowVertex(vc, mat,  w * 0.4F, 0.01F, 0.0F, 1.0F, 0.0F, 255, 253, 242, 130);
            addGlowVertex(vc, mat,  w,        len,   0.0F, 1.0F, 1.0F, 250, 218, 128, 0);
            addGlowVertex(vc, mat, -w,        len,   0.0F, 0.0F, 1.0F, 250, 218, 128, 0);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void addGlowVertex(VertexConsumer vc, Matrix4f mat,
                                      float x, float y, float z,
                                      float u, float v,
                                      int r, int g, int b, int a) {
        vc.addVertex(mat, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 0.0F, 1.0F);
    }
}

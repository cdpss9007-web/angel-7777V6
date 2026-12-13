package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.event.HeavenRealmManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * 天國維度專屬 3D 神聖光學與動態雲海渲染器：
 * 1. 「雲朵般的地板隨著風而動」：在雲海地板表層與周邊渲染隨天風波浪起伏、水平輕拂的多層半透明柔光雲浪。
 * 2. 「白色至高者神位」至高聖輝：在神位上方渲染 108 道旋轉純白金輝光輪、雙側聖光羽翼與蒼穹垂落的白光聖柱。
 * 3. 「歸返人間光門」：在聖殿後方渲染白金光簾拱門。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class HeavenRealmRenderer {

    private static final int SUPREME_HALO_RAYS = 108;

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !HeavenRealmManager.isInHeaven(mc.level)) {
            return;
        }

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));

        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(true);

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        Matrix4f worldMat = poseStack.last().pose();

        // 1. 渲染隨風律動的天國雲海地板波浪（雲朵般的地板隨著風而動）
        renderWindSwayingCloudFloor(vc, worldMat, time);

        // 2. 渲染「白色至高者神位」上方 108 道至高聖輝光輪、六翼光幕與垂落白光柱
        renderWhiteSupremeThroneGlory(poseStack, vc, worldMat, time);

        // 3. 渲染後方「歸返人間光門」柔和白光幕
        renderReturnArchwayPortal(vc, worldMat, time);

        poseStack.popPose();
        bufferSource.endBatch(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));
    }

    /**
     * 渲染隨風起伏漂流的柔光雲朵地板波紋，使整個天國雲海如同活生生的柔雲隨風輕漾。
     */
    private static void renderWindSwayingCloudFloor(VertexConsumer vc, Matrix4f mat, float time) {
        int gridHalf = 11;
        float cellSize = 4.0F; // 覆蓋 -44 .. +44 格天國雲海

        for (int gx = -gridHalf; gx < gridHalf; gx++) {
            for (int gz = -gridHalf; gz < gridHalf; gz++) {
                float x0 = gx * cellSize;
                float z0 = gz * cellSize;
                float x1 = x0 + cellSize;
                float z1 = z0 + cellSize;

                float dist = Mth.sqrt((x0 + 2.0F) * (x0 + 2.0F) + (z0 + 2.0F) * (z0 + 2.0F));
                if (dist > 44.0F) {
                    continue;
                }

                // 聖殿中央白玉道路與神位區保持輕薄柔霧，外圍雲海則呈現更豐盈的風動雲浪
                boolean isInnerSanctuary = Math.abs(x0 + 2.0F) < 7.0F && z0 > -16.0F && z0 < 17.0F;
                float amplitude = isInnerSanctuary ? 0.06F : 0.24F;
                int baseAlpha = isInnerSanctuary ? 38 : Math.max(24, Math.round(92.0F * (1.0F - dist / 46.0F)));

                Vec3 p00 = computeWindCloudVertex(x0, z0, time, amplitude);
                Vec3 p10 = computeWindCloudVertex(x1, z0, time, amplitude);
                Vec3 p11 = computeWindCloudVertex(x1, z1, time, amplitude);
                Vec3 p01 = computeWindCloudVertex(x0, z1, time, amplitude);

                // 上層純白柔雲波面
                addDoubleSidedQuad(vc, mat, p00, p10, p11, p01, 255, 255, 252, baseAlpha);

                // 下層淡金暖光雲底（錯開相位營造立體浮動雲層感）
                if (!isInnerSanctuary && ((gx + gz) & 1) == 0) {
                    Vec3 b00 = p00.add(0.25D, -0.35D, 0.15D);
                    Vec3 b10 = p10.add(0.25D, -0.35D, 0.15D);
                    Vec3 b11 = p11.add(0.25D, -0.35D, 0.15D);
                    Vec3 b01 = p01.add(0.25D, -0.35D, 0.15D);
                    addDoubleSidedQuad(vc, mat, b00, b10, b11, b01, 252, 232, 168, Math.round(baseAlpha * 0.65F));
                }
            }
        }
    }

    private static Vec3 computeWindCloudVertex(float x, float z, float time, float amplitude) {
        // 雙向交織的天國和風波函數（帶水平風向位移與垂直起伏）
        float primaryWave = (x * 0.20F + z * 0.15F) - time * 0.055F;
        float crossWave = (x * 0.11F - z * 0.23F) - time * 0.038F;
        float swayY = 101.04F + Mth.sin(primaryWave) * amplitude + Mth.cos(crossWave) * (amplitude * 0.55F);
        float driftX = x + Mth.cos(primaryWave) * (amplitude * 1.35F);
        float driftZ = z + Mth.sin(crossWave) * (amplitude * 0.90F);
        return new Vec3(driftX, swayY, driftZ);
    }

    /**
     * 渲染「白色至高者神位」上方的 108 道純白金輝光輪、雙側聖光羽翼與蒼穹白光柱。
     */
    private static void renderWhiteSupremeThroneGlory(PoseStack poseStack, VertexConsumer vc, Matrix4f worldMat, float time) {
        Vec3 throneCenter = new Vec3(0.5D, 108.6D, -13.6D);
        float pulse = 0.95F + Mth.sin(time * 0.08F) * 0.05F;

        // 1. 蒼穹垂落至「白色至高者神位」的純白聖光柱 (Y = 104 .. 138)
        Vec3 beamStart = new Vec3(0.5D, 104.0D, -13.2D);
        Vec3 beamEnd = new Vec3(0.5D, 138.0D, -13.2D);
        renderCrossBeam(vc, worldMat, beamStart, beamEnd,
                new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D),
                0.55F, 1.85F * pulse, 210, 85);

        // 2. 神位兩側舒展的三對（六翼）純白金邊光羽
        for (int side : new int[]{-1, 1}) {
            for (int tier = 0; tier < 3; tier++) {
                float wingAngle = (0.28F + tier * 0.24F) + Mth.sin(time * 0.06F + tier) * 0.04F;
                float wingLen = (6.8F - tier * 1.1F) * pulse;
                Vec3 wingRoot = throneCenter.add(side * 1.1D, (1 - tier) * 1.15D, 0.2D);
                Vec3 wingTip = wingRoot.add(
                        side * Math.cos(wingAngle) * wingLen,
                        Math.sin(wingAngle) * wingLen * 0.85D,
                        0.6D + tier * 0.25D
                );
                renderCrossBeam(vc, worldMat, wingRoot, wingTip,
                        new Vec3(0.0D, 1.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D),
                        0.16F, 0.52F, 220, 115);
            }
        }

        // 3. 神位正上方 108 道旋轉純白至高光輪
        poseStack.pushPose();
        poseStack.translate(throneCenter.x, throneCenter.y, throneCenter.z);

        float stepDeg = 360.0F / SUPREME_HALO_RAYS;
        for (int i = 0; i < SUPREME_HALO_RAYS; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg + time * 0.42F));

            float baseLen = (i % 6 == 0) ? 6.4F : ((i % 2 == 0) ? 4.8F : 3.5F);
            float rayLen = baseLen * pulse;
            float tipW = (i % 6 == 0) ? 0.18F : 0.11F;
            float baseW = tipW * 0.32F;
            int alpha = (i % 6 == 0) ? 195 : 135;

            Matrix4f m = poseStack.last().pose();
            addVertex(vc, m, new Vec3(-baseW, 0.25D, 0.0D), 0.0F, 0.0F, 255, 255, 255, alpha);
            addVertex(vc, m, new Vec3( baseW, 0.25D, 0.0D), 1.0F, 0.0F, 255, 255, 255, alpha);
            addVertex(vc, m, new Vec3( tipW,  rayLen, 0.0D), 1.0F, 1.0F, 250, 224, 136, 0);
            addVertex(vc, m, new Vec3(-tipW,  rayLen, 0.0D), 0.0F, 1.0F, 250, 224, 136, 0);

            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /**
     * 渲染聖殿後方「歸返人間光門」白光帷幕，提示玩家步入即可返回主世界。
     */
    private static void renderReturnArchwayPortal(VertexConsumer vc, Matrix4f mat, float time) {
        Vec3 base = new Vec3(0.5D, 101.0D, 19.5D);
        int strips = 7;
        for (int i = 0; i < strips; i++) {
            float u = (i / (float) (strips - 1)) * 2.0F - 1.0F;
            float x = (float) base.x + u * 1.35F;
            float wave = Mth.sin(time * 0.12F + i * 0.7F) * 0.08F;
            Vec3 bottom = new Vec3(x, base.y, base.z + wave);
            Vec3 top = new Vec3(x, base.y + 4.8D, base.z + wave);
            int alpha = Math.round(115 + 45 * (1.0F - Math.abs(u)));
            renderQuadRibbon(vc, mat, bottom, top, new Vec3(0.24D, 0.0D, 0.0D), 255, 255, 248, alpha);
        }
    }

    private static void renderCrossBeam(VertexConsumer vc, Matrix4f mat,
                                        Vec3 start, Vec3 end, Vec3 axisA, Vec3 axisB,
                                        float coreRadius, float outerRadius,
                                        int coreAlpha, int outerAlpha) {
        renderQuadRibbon(vc, mat, start, end, axisA.scale(coreRadius), 255, 255, 255, coreAlpha);
        renderQuadRibbon(vc, mat, start, end, axisB.scale(coreRadius), 255, 255, 255, coreAlpha);
        renderQuadRibbon(vc, mat, start, end, axisA.scale(outerRadius), 252, 224, 132, outerAlpha);
        renderQuadRibbon(vc, mat, start, end, axisB.scale(outerRadius), 252, 224, 132, outerAlpha);
    }

    private static void renderQuadRibbon(VertexConsumer vc, Matrix4f mat,
                                         Vec3 start, Vec3 end, Vec3 offset,
                                         int r, int g, int b, int a) {
        Vec3 s1 = start.subtract(offset);
        Vec3 s2 = start.add(offset);
        Vec3 e2 = end.add(offset);
        Vec3 e1 = end.subtract(offset);

        addDoubleSidedQuad(vc, mat, s1, s2, e2, e1, r, g, b, a);
    }

    private static void addDoubleSidedQuad(VertexConsumer vc, Matrix4f mat,
                                           Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                                           int r, int g, int b, int a) {
        addVertex(vc, mat, p0, 0.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, p1, 1.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, p2, 1.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, p3, 0.0F, 1.0F, r, g, b, a);

        addVertex(vc, mat, p3, 0.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, p2, 1.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, p1, 1.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, p0, 0.0F, 0.0F, r, g, b, a);
    }

    private static void addVertex(VertexConsumer vc, Matrix4f mat, Vec3 pos,
                                  float u, float v, int r, int g, int b, int a) {
        vc.addVertex(mat, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}

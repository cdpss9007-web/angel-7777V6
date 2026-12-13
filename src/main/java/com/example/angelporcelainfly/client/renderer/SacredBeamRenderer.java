package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.network.PhotonOrbClientTracker;
import com.example.angelporcelainfly.network.PhotonOrbSyncPayload;
import com.example.angelporcelainfly.network.SacredBeamTracker;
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

import java.util.List;

/**
 * 渲染神聖束縛器的雙重神聖光學特效：
 * 1. 右鍵直線白金神聖光束，以及七天使齊聚時光束末端的「3×3 光子暈開」擴散光環。
 * 2. 左鍵集氣光子能量球（含 7 天使環繞中心上方匯聚光流與旋轉水晶光環）與釋放後帶「軌跡光子特效」的導引光子球。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class SacredBeamRenderer {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        List<SacredBeamTracker.BeamInstance> beams = SacredBeamTracker.getActiveBeams();
        List<PhotonOrbSyncPayload.ChargingOrbEntry> chargingOrbs = PhotonOrbClientTracker.getChargingOrbs();
        List<PhotonOrbSyncPayload.FlyingOrbEntry> flyingOrbs = PhotonOrbClientTracker.getFlyingOrbs();

        if (beams.isEmpty() && chargingOrbs.isEmpty() && flyingOrbs.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));

        long now = System.currentTimeMillis();
        float animTime = (mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(true));

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f mat = poseStack.last().pose();

        // 1. 渲染右鍵神聖光束與末端 3×3 光子暈開
        for (SacredBeamTracker.BeamInstance beam : beams) {
            float progress = Mth.clamp((now - beam.createdAtMs) / (float) beam.durationMs, 0.0F, 1.0F);
            float fade = 1.0F - progress;
            float radius = (0.28F * fade) + 0.05F;
            int coreAlpha = Math.min(255, Math.round(235 * fade));
            int outerAlpha = Math.min(255, Math.round(140 * fade));

            Vec3 dir = beam.end.subtract(beam.start);
            double len = dir.length();
            if (len >= 0.05D) {
                Vec3 forward = dir.scale(1.0D / len);
                Vec3 upRef = Math.abs(forward.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
                Vec3 right = forward.cross(upRef).normalize();
                Vec3 up = right.cross(forward).normalize();

                renderBeamRibbon(vc, mat, beam.start, beam.end, right.scale(radius * 0.48D), 255, 253, 242, coreAlpha);
                renderBeamRibbon(vc, mat, beam.start, beam.end, up.scale(radius * 0.48D), 255, 253, 242, coreAlpha);
                renderBeamRibbon(vc, mat, beam.start, beam.end, right.scale(radius * 1.25D), 248, 212, 108, outerAlpha);
                renderBeamRibbon(vc, mat, beam.start, beam.end, up.scale(radius * 1.25D), 248, 212, 108, outerAlpha);
            }

            if (beam.photonBloom) {
                renderEndpointPhotonBloom(poseStack, vc, beam.end, progress, fade);
            }
        }

        // 2. 渲染左鍵集氣中的光子能量球（隨 1~3 秒 / 1~6 秒體積膨脹，7 天使模式帶天使匯聚光流）
        for (PhotonOrbSyncPayload.ChargingOrbEntry charging : chargingOrbs) {
            Vec3 center = new Vec3(charging.x(), charging.y(), charging.z());
            float pulse = 1.0F + Mth.sin(animTime * 0.42F) * 0.06F;
            float r = charging.radius() * pulse;

            // 7 位天使環繞中心上方集氣時，繪製 7 道從天使連向中央上方光子球的神聖匯聚光束
            if (charging.sevenAngelMode() && !charging.angelAnchors().isEmpty()) {
                for (Vec3 anchor : charging.angelAnchors()) {
                    Vec3 streamDir = center.subtract(anchor);
                    if (streamDir.lengthSqr() > 0.01D) {
                        Vec3 fwd = streamDir.normalize();
                        Vec3 ref = Math.abs(fwd.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
                        Vec3 side = fwd.cross(ref).normalize();
                        Vec3 up = side.cross(fwd).normalize();
                        double streamW = 0.045D + charging.chargeProgress() * 0.045D;
                        renderBeamRibbon(vc, mat, anchor, center, side.scale(streamW), 255, 248, 215, 175);
                        renderBeamRibbon(vc, mat, anchor, center, up.scale(streamW), 248, 212, 108, 145);
                    }
                }
            }

            renderPhotonSphereCore(poseStack, vc, center, r, animTime, charging.sevenAngelMode(), false);
        }

        // 3. 渲染飛行中的光子能量球與連續「軌跡光子特效」
        for (PhotonOrbSyncPayload.FlyingOrbEntry orb : flyingOrbs) {
            Vec3 center = new Vec3(orb.x(), orb.y(), orb.z());

            // 繪製連續漸縮的 3D 光子軌跡光帶
            renderPhotonRibbonTrail(vc, mat, orb.trailPoints(), orb.radius(), orb.sevenAngelMode());

            // 繪製飛行中的光子能量球本體（末端導引鎖定敵對生物時顯現水晶追蹤光環）
            renderPhotonSphereCore(poseStack, vc, center, orb.radius(), animTime, orb.sevenAngelMode(), orb.terminalHoming());
        }

        poseStack.popPose();
        bufferSource.endBatch(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));
    }

    /**
     * 繪製多層自發光水晶光子能量球（白金高能核心 + 金輝外暈 + 雙軸旋轉水晶能量環）。
     */
    private static void renderPhotonSphereCore(PoseStack poseStack, VertexConsumer vc,
                                               Vec3 center, float radius, float animTime,
                                               boolean sevenAngelMode, boolean terminalHoming) {
        poseStack.pushPose();
        poseStack.translate(center.x, center.y, center.z);
        Matrix4f localMat = poseStack.last().pose();

        // 外層金輝能量殼
        if (sevenAngelMode) {
            renderGlowingSphere(vc, localMat, radius * 1.42F, 255, 216, 108, 95, 8, 14);
        } else {
            renderGlowingSphere(vc, localMat, radius * 1.38F, 215, 240, 255, 95, 8, 14);
        }

        // 中層聖光球體
        renderGlowingSphere(vc, localMat, radius * 1.00F, 255, 248, 224, 185, 8, 14);

        // 內層高密白金核心
        renderGlowingSphere(vc, localMat, radius * 0.62F, 255, 255, 255, 245, 6, 12);

        // 雙組交叉旋轉的水晶星芒環
        int ringRays = sevenAngelMode ? 24 : 16;
        float stepDeg = 360.0F / ringRays;
        for (int ring = 0; ring < 2; ring++) {
            poseStack.pushPose();
            if (ring == 0) {
                poseStack.mulPose(Axis.XP.rotationDegrees(32.0F + animTime * 3.5F));
                poseStack.mulPose(Axis.YP.rotationDegrees(animTime * 4.2F));
            } else {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-48.0F - animTime * 3.8F));
                poseStack.mulPose(Axis.XP.rotationDegrees(-25.0F));
            }

            float innerR = radius * 0.85F;
            float outerR = radius * (terminalHoming ? 1.85F : 1.55F);
            int rayAlpha = terminalHoming ? 210 : 155;

            for (int i = 0; i < ringRays; i++) {
                poseStack.pushPose();
                poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg));
                float wBase = radius * 0.07F;
                float wTip = radius * 0.14F;
                Matrix4f m = poseStack.last().pose();
                addVertex(vc, m, new Vec3(-wBase, innerR, 0.0D), 0.0F, 0.0F, 255, 254, 246, rayAlpha);
                addVertex(vc, m, new Vec3( wBase, innerR, 0.0D), 1.0F, 0.0F, 255, 254, 246, rayAlpha);
                addVertex(vc, m, new Vec3( wTip,  outerR, 0.0D), 1.0F, 1.0F, 248, 214, 118, 0);
                addVertex(vc, m, new Vec3(-wTip,  outerR, 0.0D), 0.0F, 1.0F, 248, 214, 118, 0);
                poseStack.popPose();
            }
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    /**
     * 繪製飛行光子能量球身後的連續漸縮「軌跡光子特效」十字立體光帶。
     */
    private static void renderPhotonRibbonTrail(VertexConsumer vc, Matrix4f mat,
                                                List<Vec3> trailPoints, float headRadius, boolean sevenAngelMode) {
        int count = trailPoints.size();
        if (count < 2) {
            return;
        }

        for (int i = 0; i < count - 1; i++) {
            Vec3 p0 = trailPoints.get(i);
            Vec3 p1 = trailPoints.get(i + 1);
            Vec3 seg = p1.subtract(p0);
            if (seg.lengthSqr() < 1.0E-5D) {
                continue;
            }

            float t0 = i / (float) (count - 1);
            float t1 = (i + 1) / (float) (count - 1);

            float halfW0 = headRadius * 0.72F * t0;
            float halfW1 = headRadius * 0.72F * t1;
            int alpha0 = Math.round(215 * t0 * t0);
            int alpha1 = Math.round(215 * t1 * t1);

            Vec3 fwd = seg.normalize();
            Vec3 upRef = Math.abs(fwd.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 right = fwd.cross(upRef).normalize();
            Vec3 up = right.cross(fwd).normalize();

            int rOuter = sevenAngelMode ? 250 : 210;
            int gOuter = sevenAngelMode ? 214 : 238;
            int bOuter = sevenAngelMode ? 112 : 255;

            // 外層光子軌跡光帶（十字交叉）
            renderTaperedQuad(vc, mat, p0, p1, right.scale(halfW0), right.scale(halfW1), rOuter, gOuter, bOuter, alpha0, alpha1);
            renderTaperedQuad(vc, mat, p0, p1, up.scale(halfW0), up.scale(halfW1), rOuter, gOuter, bOuter, alpha0, alpha1);

            // 內層純白高能軌跡核心
            renderTaperedQuad(vc, mat, p0, p1, right.scale(halfW0 * 0.45F), right.scale(halfW1 * 0.45F), 255, 254, 248, alpha0, alpha1);
            renderTaperedQuad(vc, mat, p0, p1, up.scale(halfW0 * 0.45F), up.scale(halfW1 * 0.45F), 255, 254, 248, alpha0, alpha1);
        }
    }

    private static void renderTaperedQuad(VertexConsumer vc, Matrix4f mat,
                                          Vec3 p0, Vec3 p1, Vec3 off0, Vec3 off1,
                                          int r, int g, int b, int a0, int a1) {
        Vec3 s1 = p0.subtract(off0);
        Vec3 s2 = p0.add(off0);
        Vec3 e2 = p1.add(off1);
        Vec3 e1 = p1.subtract(off1);

        addVertex(vc, mat, s1, 0.0F, 0.0F, r, g, b, a0);
        addVertex(vc, mat, s2, 1.0F, 0.0F, r, g, b, a0);
        addVertex(vc, mat, e2, 1.0F, 1.0F, r, g, b, a1);
        addVertex(vc, mat, e1, 0.0F, 1.0F, r, g, b, a1);

        // 雙面渲染確保任意視角可見
        addVertex(vc, mat, e1, 0.0F, 1.0F, r, g, b, a1);
        addVertex(vc, mat, e2, 1.0F, 1.0F, r, g, b, a1);
        addVertex(vc, mat, s2, 1.0F, 0.0F, r, g, b, a0);
        addVertex(vc, mat, s1, 0.0F, 0.0F, r, g, b, a0);
    }

    private static void renderGlowingSphere(VertexConsumer vc, Matrix4f mat, float radius,
                                            int r, int g, int b, int a, int stacks, int slices) {
        for (int i = 0; i < stacks; i++) {
            double phi0 = Math.PI * i / stacks;
            double phi1 = Math.PI * (i + 1) / stacks;
            float y0 = (float) Math.cos(phi0) * radius;
            float y1 = (float) Math.cos(phi1) * radius;
            float r0 = (float) Math.sin(phi0) * radius;
            float r1 = (float) Math.sin(phi1) * radius;
            float v0 = i / (float) stacks;
            float v1 = (i + 1) / (float) stacks;

            for (int j = 0; j < slices; j++) {
                double theta0 = (Math.PI * 2.0D * j) / slices;
                double theta1 = (Math.PI * 2.0D * (j + 1)) / slices;
                float u0 = j / (float) slices;
                float u1 = (j + 1) / (float) slices;

                float cos0 = (float) Math.cos(theta0);
                float sin0 = (float) Math.sin(theta0);
                float cos1 = (float) Math.cos(theta1);
                float sin1 = (float) Math.sin(theta1);

                Vec3 p00 = new Vec3(r0 * cos0, y0, r0 * sin0);
                Vec3 p10 = new Vec3(r1 * cos0, y1, r1 * sin0);
                Vec3 p11 = new Vec3(r1 * cos1, y1, r1 * sin1);
                Vec3 p01 = new Vec3(r0 * cos1, y0, r0 * sin1);

                addVertex(vc, mat, p00, u0, v0, r, g, b, a);
                addVertex(vc, mat, p10, u0, v1, r, g, b, a);
                addVertex(vc, mat, p11, u1, v1, r, g, b, a);
                addVertex(vc, mat, p01, u1, v0, r, g, b, a);
            }
        }
    }

    private static void renderEndpointPhotonBloom(PoseStack poseStack, VertexConsumer vc,
                                                  Vec3 center, float progress, float fade) {
        float easeOut = 1.0F - (1.0F - progress) * (1.0F - progress);
        float bloomRadius = 0.28F + easeOut * 1.57F;
        int innerAlpha = Math.min(255, Math.round(215 * fade));
        int midAlpha = Math.min(255, Math.round(145 * fade));

        float[][] planeAngles = new float[][]{
                {90.0F, 0.0F},
                {35.0F, 30.0F},
                {-35.0F, -30.0F}
        };

        int rayCount = 36;
        float stepDeg = 360.0F / rayCount;

        for (int p = 0; p < planeAngles.length; p++) {
            poseStack.pushPose();
            poseStack.translate(center.x, center.y + 0.06D, center.z);
            poseStack.mulPose(Axis.XP.rotationDegrees(planeAngles[p][0]));
            poseStack.mulPose(Axis.YP.rotationDegrees(planeAngles[p][1] + progress * 48.0F));

            float planeScale = (p == 0) ? 1.0F : 0.82F;
            float maxLen = bloomRadius * planeScale;

            for (int i = 0; i < rayCount; i++) {
                poseStack.pushPose();
                poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg + progress * 25.0F));

                float len = ((i % 2 == 0) ? maxLen : maxLen * 0.78F);
                float baseW = 0.045F * fade + 0.012F;
                float tipW = 0.145F * easeOut + 0.035F;
                int aCore = (p == 0) ? innerAlpha : midAlpha;

                Matrix4f m = poseStack.last().pose();
                addVertex(vc, m, new Vec3(-baseW, 0.03F, 0.0F), 0.0F, 0.0F, 255, 254, 245, aCore);
                addVertex(vc, m, new Vec3( baseW, 0.03F, 0.0F), 1.0F, 0.0F, 255, 254, 245, aCore);
                addVertex(vc, m, new Vec3( tipW,  len,   0.0F), 1.0F, 1.0F, 248, 214, 118, 0);
                addVertex(vc, m, new Vec3(-tipW,  len,   0.0F), 0.0F, 1.0F, 248, 214, 118, 0);

                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    private static void renderBeamRibbon(VertexConsumer vc, Matrix4f mat,
                                         Vec3 start, Vec3 end, Vec3 offset,
                                         int r, int g, int b, int a) {
        Vec3 s1 = start.subtract(offset);
        Vec3 s2 = start.add(offset);
        Vec3 e2 = end.add(offset);
        Vec3 e1 = end.subtract(offset);

        addVertex(vc, mat, s1, 0.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, s2, 1.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, e2, 1.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, e1, 0.0F, 1.0F, r, g, b, a);

        addVertex(vc, mat, e1, 0.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, e2, 1.0F, 1.0F, r, g, b, a);
        addVertex(vc, mat, s2, 1.0F, 0.0F, r, g, b, a);
        addVertex(vc, mat, s1, 0.0F, 0.0F, r, g, b, a);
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

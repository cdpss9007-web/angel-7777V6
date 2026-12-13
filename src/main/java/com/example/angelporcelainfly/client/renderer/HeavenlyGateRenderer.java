package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.network.HeavenlyGateClientTracker;
import com.example.angelporcelainfly.network.HeavenlyGateSyncPayload;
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
 * 渲染高約 16 格的「天門（Heavenly Gate）」與「天國天梯雲朵」雙側聖光光欄：
 * - 雙側 16 格高白金光柱與黃金環箍
 * - 頂部雙層天門聖楣與飛翼冠飾
 * - 門頂 72 道自發光白金旋轉神聖日輪
 * - 門內 16 格高波動聖光帷幕與昇華光流
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class HeavenlyGateRenderer {

    private static final int CROWN_RAYS = 72;

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        List<HeavenlyGateSyncPayload.GateEntry> gates = HeavenlyGateClientTracker.getActiveGates();
        if (gates.isEmpty()) {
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

        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(true);

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        for (HeavenlyGateSyncPayload.GateEntry gate : gates) {
            renderSingleHeavenlyGate(poseStack, vc, gate, time);
        }

        poseStack.popPose();
        bufferSource.endBatch(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));
    }

    private static void renderSingleHeavenlyGate(PoseStack poseStack, VertexConsumer vc,
                                                 HeavenlyGateSyncPayload.GateEntry gate, float time) {
        Vec3 forward = new Vec3(gate.dirStepX(), 0.0D, gate.dirStepZ());
        if (forward.lengthSqr() < 0.5D) {
            forward = new Vec3(0.0D, 0.0D, -1.0D);
        }
        // 右側水平向量
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);

        Vec3 baseCenter = new Vec3(gate.gateBaseX(), gate.gateBaseY(), gate.gateBaseZ());
        float height = gate.gateHeight(); // 16.0 格
        float pillarHalfSpan = 3.10F;     // 雙柱中心距 6.2 格（總寬約 7.2 格）

        // 結束前 5 秒柔和漸隱，其餘時間保持滿盈聖輝
        float fade = gate.remainingRatio() < 0.017F ? (gate.remainingRatio() / 0.017F) : 1.0F;
        float pulse = 0.94F + Mth.sin(time * 0.09F) * 0.06F;

        Matrix4f worldMat = poseStack.last().pose();

        // 1. 沿「天國天梯雲朵」兩側渲染昇華白金光欄（從鎖孔前一路連通至 16 格高天門底座）
        Vec3 stairStart = new Vec3(
                gate.keyholeX() + forward.x * 2.0D,
                gate.keyholeY() + 0.85D,
                gate.keyholeZ() + forward.z * 2.0D
        );
        Vec3 stairEnd = baseCenter.subtract(forward.scale(2.0D)).add(0.0D, 1.15D, 0.0D);
        for (int side : new int[]{-1, 1}) {
            Vec3 railStart = stairStart.add(right.scale(side * 1.85D));
            Vec3 railEnd = stairEnd.add(right.scale(side * 1.85D));
            renderCrossBeam(vc, worldMat, railStart, railEnd, right, forward, 0.09F, 0.22F, fade);
        }

        // 2. 渲染左右兩座 16 格高白金聖光主柱
        for (int side : new int[]{-1, 1}) {
            Vec3 colBottom = baseCenter.add(right.scale(side * pillarHalfSpan));
            Vec3 colTop = colBottom.add(0.0D, height, 0.0D);
            renderCrossBeam(vc, worldMat, colBottom, colTop, right, forward, 0.26F, 0.56F * pulse, fade);

            // 每隔 4 格在柱身渲染黃金光環箍與柱頂飛翼光冠
            for (int ringY : new int[]{0, 4, 8, 12, 16}) {
                Vec3 ringPos = colBottom.add(0.0D, ringY, 0.0D);
                float ringW = (ringY == 0 || ringY == 16) ? 0.88F : 0.68F;
                Vec3 rLeft = ringPos.subtract(right.scale(ringW));
                Vec3 rRight = ringPos.add(right.scale(ringW));
                renderCrossBeam(vc, worldMat, rLeft, rRight, forward, new Vec3(0.0D, 1.0D, 0.0D), 0.14F, 0.30F, fade);
            }
        }

        // 3. 渲染 16 格天門頂部雙層橫楣（13.8 格高主橫楣 + 15.8 格高飛翼天冠橫楣）
        Vec3 lowerLintelL = baseCenter.add(right.scale(-pillarHalfSpan - 0.85D)).add(0.0D, height - 2.2D, 0.0D);
        Vec3 lowerLintelR = baseCenter.add(right.scale( pillarHalfSpan + 0.85D)).add(0.0D, height - 2.2D, 0.0D);
        renderCrossBeam(vc, worldMat, lowerLintelL, lowerLintelR, forward, new Vec3(0.0D, 1.0D, 0.0D), 0.24F, 0.50F * pulse, fade);

        Vec3 upperLintelL = baseCenter.add(right.scale(-pillarHalfSpan - 1.45D)).add(0.0D, height - 0.2D, 0.0D);
        Vec3 upperLintelR = baseCenter.add(right.scale( pillarHalfSpan + 1.45D)).add(0.0D, height - 0.2D, 0.0D);
        renderCrossBeam(vc, worldMat, upperLintelL, upperLintelR, forward, new Vec3(0.0D, 1.0D, 0.0D), 0.30F, 0.62F * pulse, fade);

        // 4. 渲染天門內側「耀眼白光傳送門」：流動白光帷幕 + 中央閃耀純白傳送光柱 + 56 道耀眼白光漩渦
        int curtainStrips = 15;
        float openingHalfW = 2.65F;
        float curtainTop = height - 2.2F;
        for (int i = 0; i < curtainStrips; i++) {
            float u = (i / (float) (curtainStrips - 1)) * 2.0F - 1.0F; // -1.0 .. +1.0
            float lateral = u * openingHalfW;
            float wave = Mth.sin(time * 0.14F + i * 0.65F) * 0.16F;
            Vec3 stripBottom = baseCenter.add(right.scale(lateral)).add(forward.scale(wave));
            Vec3 stripTop = stripBottom.add(0.0D, curtainTop, 0.0D);

            float centerFocus = 1.0F - Math.abs(u);
            int stripAlpha = Math.min(255, Math.round((135.0F + 115.0F * centerFocus * centerFocus) * fade));
            renderQuadRibbon(vc, worldMat, stripBottom, stripTop, right.scale(0.32D), 255, 255, 255, stripAlpha);
            renderQuadRibbon(vc, worldMat, stripBottom, stripTop, forward.scale(0.24D), 255, 248, 224, Math.round(stripAlpha * 0.85F));
        }

        // 4b. 中央一道閃耀耀眼的純白傳送門核心光柱
        float whiteBeamPulse = 0.90F + Mth.sin(time * 0.18F) * 0.12F;
        Vec3 portalBeamBottom = baseCenter.add(0.0D, 0.15D, 0.0D);
        Vec3 portalBeamTop = baseCenter.add(0.0D, curtainTop, 0.0D);
        int pureWhiteCoreAlpha = Math.min(255, Math.round(255 * fade));
        int pureWhiteGlowAlpha = Math.min(255, Math.round(190 * fade));
        renderQuadRibbon(vc, worldMat, portalBeamBottom, portalBeamTop, right.scale(0.65F * whiteBeamPulse), 255, 255, 255, pureWhiteCoreAlpha);
        renderQuadRibbon(vc, worldMat, portalBeamBottom, portalBeamTop, forward.scale(0.65F * whiteBeamPulse), 255, 255, 255, pureWhiteCoreAlpha);
        renderQuadRibbon(vc, worldMat, portalBeamBottom, portalBeamTop, right.scale(1.65F * whiteBeamPulse), 255, 254, 248, pureWhiteGlowAlpha);
        renderQuadRibbon(vc, worldMat, portalBeamBottom, portalBeamTop, forward.scale(1.35F * whiteBeamPulse), 255, 254, 248, pureWhiteGlowAlpha);

        // 4c. 傳送門中央 56 道耀眼純白放射星芒漩渦
        poseStack.pushPose();
        Vec3 portalCenter = baseCenter.add(0.0D, 6.2D, 0.0D);
        poseStack.translate(portalCenter.x, portalCenter.y, portalCenter.z);
        float portalYawDeg = (float) (Mth.atan2(-forward.x, -forward.z) * (180.0D / Math.PI));
        poseStack.mulPose(Axis.YP.rotationDegrees(portalYawDeg));
        int portalRays = 56;
        float portalStepDeg = 360.0F / portalRays;
        for (int i = 0; i < portalRays; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * portalStepDeg - time * 1.15F));
            float rLen = ((i % 4 == 0) ? 2.85F : 1.95F) * whiteBeamPulse;
            float rTipW = (i % 4 == 0) ? 0.14F : 0.09F;
            float rBaseW = rTipW * 0.35F;
            int rAlpha = Math.min(255, Math.round(((i % 4 == 0) ? 245 : 185) * fade));
            Matrix4f pm = poseStack.last().pose();
            addVertex(vc, pm, new Vec3(-rBaseW, 0.08D, 0.0D), 0.0F, 0.0F, 255, 255, 255, rAlpha);
            addVertex(vc, pm, new Vec3( rBaseW, 0.08D, 0.0D), 1.0F, 0.0F, 255, 255, 255, rAlpha);
            addVertex(vc, pm, new Vec3( rTipW,  rLen,  0.0D), 1.0F, 1.0F, 255, 255, 255, 0);
            addVertex(vc, pm, new Vec3(-rTipW,  rLen,  0.0D), 0.0F, 1.0F, 255, 255, 255, 0);
            poseStack.popPose();
        }
        poseStack.popPose();

        // 5. 渲染 16 格天門正上方 72 道旋轉白金聖光日輪
        poseStack.pushPose();
        Vec3 crownCenter = baseCenter.add(0.0D, height - 0.8D, 0.0D);
        poseStack.translate(crownCenter.x, crownCenter.y, crownCenter.z);

        // 依天門朝向旋轉日輪平面使其正面朝向攀登者
        float yawDeg = (float) (Mth.atan2(-forward.x, -forward.z) * (180.0D / Math.PI));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));

        float stepDeg = 360.0F / CROWN_RAYS;
        for (int i = 0; i < CROWN_RAYS; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg + time * 0.55F));

            float baseLen = (i % 4 == 0) ? 4.35F : ((i % 2 == 0) ? 3.35F : 2.45F);
            float rayLen = baseLen * pulse;
            float tipW = (i % 4 == 0) ? 0.15F : 0.10F;
            float baseW = tipW * 0.35F;
            int alpha = Math.min(255, Math.round(((i % 4 == 0) ? 165 : 115) * fade));

            Matrix4f m = poseStack.last().pose();
            addVertex(vc, m, new Vec3(-baseW, 0.18D, 0.0D), 0.0F, 0.0F, 255, 253, 242, alpha);
            addVertex(vc, m, new Vec3( baseW, 0.18D, 0.0D), 1.0F, 0.0F, 255, 253, 242, alpha);
            addVertex(vc, m, new Vec3( tipW,  rayLen, 0.0D), 1.0F, 1.0F, 248, 212, 114, 0);
            addVertex(vc, m, new Vec3(-tipW,  rayLen, 0.0D), 0.0F, 1.0F, 248, 212, 114, 0);

            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void renderCrossBeam(VertexConsumer vc, Matrix4f mat,
                                        Vec3 start, Vec3 end, Vec3 axisA, Vec3 axisB,
                                        float coreRadius, float outerRadius, float fade) {
        int coreAlpha = Math.min(255, Math.round(235 * fade));
        int outerAlpha = Math.min(255, Math.round(135 * fade));

        renderQuadRibbon(vc, mat, start, end, axisA.scale(coreRadius), 255, 254, 246, coreAlpha);
        renderQuadRibbon(vc, mat, start, end, axisB.scale(coreRadius), 255, 254, 246, coreAlpha);
        renderQuadRibbon(vc, mat, start, end, axisA.scale(outerRadius), 248, 212, 112, outerAlpha);
        renderQuadRibbon(vc, mat, start, end, axisB.scale(outerRadius), 248, 212, 112, outerAlpha);
    }

    private static void renderQuadRibbon(VertexConsumer vc, Matrix4f mat,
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

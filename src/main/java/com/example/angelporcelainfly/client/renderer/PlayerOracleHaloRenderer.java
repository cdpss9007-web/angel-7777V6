package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.item.OracleScrollItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Vector3f;

/**
 * 當玩家持有「神諭卷軸」時：
 * 1. 在玩家背後渲染與白瓷天使相同的 64 道自發光白金背景光輪。
 * 2. 在玩家周身持續生成白金漂浮光塵與星芒粒子效果。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class PlayerOracleHaloRenderer {

    private static final DustColorTransitionOptions ORACLE_AURA_MOTE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.94F),
                    new Vector3f(0.95F, 0.78F, 0.36F),
                    0.75F
            );

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }

        for (Player player : mc.level.players()) {
            if (player.isInvisible() || player.isSpectator()) {
                continue;
            }
            boolean hasOracle = OracleScrollItem.isHoldingOracleScroll(player)
                    || player.hasEffect(AngelPorcelainFlyMod.ORACLE_EFFECT);
            if (!hasOracle) {
                continue;
            }

            // 1. 周身環繞漂浮的白金光塵粒子
            for (int i = 0; i < 2; i++) {
                double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
                double radius = 0.55D + player.getRandom().nextDouble() * 1.15D;
                double px = player.getX() + Math.cos(angle) * radius;
                double py = player.getY() + 0.15D + player.getRandom().nextDouble() * 1.95D;
                double pz = player.getZ() + Math.sin(angle) * radius;

                double vx = -Math.sin(angle) * 0.012D;
                double vy = 0.015D + player.getRandom().nextDouble() * 0.015D;
                double vz = Math.cos(angle) * 0.012D;

                mc.level.addParticle(ORACLE_AURA_MOTE, px, py, pz, vx, vy, vz);
            }

            // 2. 聖潔星芒粒子（END_ROD）
            if (player.tickCount % 2 == 0) {
                double angle = (player.tickCount * 0.28D) + player.getRandom().nextDouble() * 0.8D;
                double radius = 0.75D + player.getRandom().nextDouble() * 0.95D;
                double px = player.getX() + Math.cos(angle) * radius;
                double py = player.getY() + 0.30D + player.getRandom().nextDouble() * 1.75D;
                double pz = player.getZ() + Math.sin(angle) * radius;
                mc.level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0D, 0.022D, 0.0D);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (player.isInvisible() || !OracleScrollItem.isHoldingOracleScroll(player)) {
            return;
        }

        float partialTicks = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();

        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
        float time = player.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));

        if (player.isCrouching()) {
            poseStack.translate(0.0F, 0.98F, 0.30F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-25.0F));
        } else {
            float hoverOffset = Mth.sin(time * 0.14F) * 0.022F;
            poseStack.translate(0.0F, 1.18F - hoverOffset, 0.28F);
        }

        float pulse = 0.94F + Mth.sin(time * 0.14F) * 0.10F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(AngelPorcelainFlyRenderer.HALO_RAY_TEX));

        AngelPorcelainFlyRenderer.render64RayDisc(poseStack, vc, time, pulse);

        poseStack.popPose();
    }
}

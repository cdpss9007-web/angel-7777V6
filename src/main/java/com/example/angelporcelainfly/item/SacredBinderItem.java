package com.example.angelporcelainfly.item;

import com.example.angelporcelainfly.event.SacredLightChoirManager;
import com.example.angelporcelainfly.network.SacredBeamPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 神聖束縛器（Sacred Binder）：
 * - 右鍵攻擊模式：「神聖光束」直線範圍攻擊，射程隨綁定天使數量提升：11 / 22 / 33 / 44 / 55 / 66 / 77 格；
 *   7 位天使湊齊後末端額外綻放「光子暈開 3×3 範圍攻擊」，造成 777 點神聖傷害（僅對敵對生物有效）。
 * - 左鍵攻擊模式：「集氣光子能量球」（由 PhotonOrbManager 與 SacredBinderClientHandler 驅動）：
 *   集氣 1~3 秒體積與威力倍增（相對右鍵光子束 2x/4x/8x），具備準心導引與敵對生物末端導引；
 *   持有神諭卷軸 + 7 位天使時，於 7 位天使中間上方產生並集氣 1~6 秒（最高 24x），釋放自動分散 12 道軌跡光子能量球朝準心攻擊。
 */
public class SacredBinderItem extends Item {

    public static final double RANGE_PER_ANGEL = 11.0D;
    public static final double BEAM_RADIUS = 1.85D;
    public static final double PHOTON_BLOOM_HALF_EXTENT = 1.65D; // 3x3 範圍（總寬 3.3 格）
    public static final float SACRED_BEAM_DAMAGE = 777.0F;

    private static final DustColorTransitionOptions BEAM_CORE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.94F),
                    new Vector3f(0.96F, 0.80F, 0.32F),
                    1.25F
            );

    public SacredBinderItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        // 持握神聖束縛器期間完全禁止破壞方塊（包含創造模式左鍵點擊）
        return false;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        // 持握神聖束縛器期間取消近戰揮擊實體判定，改由左鍵集氣光子能量球接管
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.sacred_binder.desc1").withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.sacred_binder.desc2").withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.sacred_binder.desc3").withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.sacred_binder.desc4").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            tryFireSacredBeam(serverLevel, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public boolean tryFireSacredBeam(ServerLevel serverLevel, Player player) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return false;
        }

        int contracts = SacredLightChoirManager.countContractedDistinctVariants(serverLevel, player);
        if (!player.getAbilities().instabuild && contracts <= 0) {
            player.displayClientMessage(
                    Component.translatable("message.angelporcelainfly.sacred_binder_locked", contracts)
                            .withStyle(ChatFormatting.YELLOW),
                    true
            );
            return false;
        }

        int effectiveContracts = (player.getAbilities().instabuild && contracts <= 0)
                ? 7
                : Math.min(7, contracts);
        double beamRange = effectiveContracts * RANGE_PER_ANGEL; // 11, 22, 33, 44, 55, 66, 77 格
        boolean hasPhotonBloom = effectiveContracts >= 7;

        player.getCooldowns().addCooldown(this, 8);

        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();
        Vec3 rightVec = lookVec.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (rightVec.lengthSqr() < 1.0E-4D) {
            rightVec = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            rightVec = rightVec.normalize();
        }
        Vec3 beamStart = eyePos.add(rightVec.scale(0.28D)).add(0.0D, -0.18D, 0.0D).add(lookVec.scale(0.45D));
        Vec3 maxEnd = eyePos.add(lookVec.scale(beamRange));

        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eyePos,
                maxEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 beamEnd = blockHit.getLocation();
        double actualLen = eyePos.distanceTo(beamEnd);

        // 廣播直線神聖光束（及 7 天使齊聚時的末端光子暈開特效）渲染封包給附近玩家
        PacketDistributor.sendToPlayersNear(
                serverLevel,
                null,
                beamStart.x, beamStart.y, beamStart.z,
                128.0D,
                new SacredBeamPayload(
                        beamStart.x, beamStart.y, beamStart.z,
                        beamEnd.x, beamEnd.y, beamEnd.z,
                        hasPhotonBloom
                )
        );

        // 沿光束路徑生成白金光束與螺旋束縛粒子
        int steps = Math.max(8, (int) (actualLen * 2.5D));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 pt = beamStart.lerp(beamEnd, t);
            serverLevel.sendParticles(BEAM_CORE_PARTICLE, pt.x, pt.y, pt.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
            if (i % 3 == 0) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.08D, 0.08D, 0.08D, 0.01D);
            }
        }

        Set<UUID> struckHostiles = new HashSet<>();

        // 1. 直線光束貫穿搜尋：777 傷害值「只對敵對生物有效」
        AABB searchBox = new AABB(eyePos, beamEnd).inflate(BEAM_RADIUS + 1.5D);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                target -> target.isAlive() && target != player && isHostileTarget(target)
        );

        for (LivingEntity hostile : candidates) {
            Vec3 targetCenter = hostile.position().add(0.0D, hostile.getBbHeight() * 0.5D, 0.0D);
            double distToRay = distancePointToSegment(targetCenter, eyePos, beamEnd);
            double hitThreshold = BEAM_RADIUS + (hostile.getBbWidth() * 0.5D);

            if (distToRay <= hitThreshold) {
                applySacredStrike(serverLevel, player, hostile);
                struckHostiles.add(hostile.getUUID());
            }
        }

        // 2. 七天使齊聚時，光束攻擊末端額外綻放「類似光子暈開的 3×3 範圍攻擊」
        if (hasPhotonBloom) {
            spawnPhotonBloomParticles(serverLevel, beamEnd);
            AABB bloomBox = new AABB(
                    beamEnd.x - PHOTON_BLOOM_HALF_EXTENT,
                    beamEnd.y - PHOTON_BLOOM_HALF_EXTENT,
                    beamEnd.z - PHOTON_BLOOM_HALF_EXTENT,
                    beamEnd.x + PHOTON_BLOOM_HALF_EXTENT,
                    beamEnd.y + PHOTON_BLOOM_HALF_EXTENT,
                    beamEnd.z + PHOTON_BLOOM_HALF_EXTENT
            );
            List<LivingEntity> bloomTargets = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    bloomBox,
                    target -> target.isAlive()
                            && target != player
                            && isHostileTarget(target)
                            && !struckHostiles.contains(target.getUUID())
            );
            for (LivingEntity hostile : bloomTargets) {
                applySacredStrike(serverLevel, player, hostile);
                struckHostiles.add(hostile.getUUID());
            }
        }

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85F, 1.65F);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.45F);
        if (!struckHostiles.isEmpty()) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.35F);
        }

        return true;
    }

    public static void applySacredStrike(ServerLevel serverLevel, @Nullable Player player, LivingEntity hostile) {
        applySacredStrikeWithDamage(serverLevel, player, hostile, SACRED_BEAM_DAMAGE);
    }

    public static void applySacredStrikeWithDamage(ServerLevel serverLevel, @Nullable Player player, LivingEntity hostile, float damageAmount) {
        if (player != null) {
            boolean damaged = hostile.hurt(serverLevel.damageSources().indirectMagic(player, player), damageAmount);
            if (!damaged) {
                hostile.hurt(serverLevel.damageSources().playerAttack(player), damageAmount);
            }
        } else {
            hostile.hurt(serverLevel.damageSources().magic(), damageAmount);
        }
        hostile.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 10, false, true, true));
        hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false, false));
        spawnBindingRingParticles(serverLevel, hostile);
    }

    private static void spawnPhotonBloomParticles(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 26, 0.35D, 0.35D, 0.35D, 0.08D);
        // 3×3 範圍（半徑 0.6 / 1.1 / 1.6 格）三層擴散光子暈環
        double[] radii = new double[]{0.65D, 1.15D, 1.60D};
        for (int ring = 0; ring < radii.length; ring++) {
            double r = radii[ring];
            int count = 16 + ring * 8;
            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0D * i) / count;
                double px = center.x + Math.cos(angle) * r;
                double pz = center.z + Math.sin(angle) * r;
                level.sendParticles(BEAM_CORE_PARTICLE, px, center.y + 0.08D, pz, 1, 0.05D, 0.12D, 0.05D, 0.01D);
                if (i % 2 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, px, center.y + 0.15D, pz, 1, 0.04D, 0.08D, 0.04D, 0.02D);
                }
            }
        }
    }

    public static boolean isHostileTarget(LivingEntity target) {
        // 嚴格判定：只對敵對生物（Enemy）有效，絕不傷害玩家、白瓷天使、村民或任何友善生物
        return target instanceof Enemy;
    }

    private static double distancePointToSegment(Vec3 point, Vec3 segStart, Vec3 segEnd) {
        Vec3 seg = segEnd.subtract(segStart);
        double lenSqr = seg.lengthSqr();
        if (lenSqr < 1.0E-6D) {
            return point.distanceTo(segStart);
        }
        double proj = point.subtract(segStart).dot(seg) / lenSqr;
        double clamped = Math.max(0.0D, Math.min(1.0D, proj));
        Vec3 closest = segStart.add(seg.scale(clamped));
        return point.distanceTo(closest);
    }

    private static void spawnBindingRingParticles(ServerLevel level, LivingEntity target) {
        double cx = target.getX();
        double cy = target.getY() + target.getBbHeight() * 0.5D;
        double cz = target.getZ();
        double r = Math.max(0.65D, target.getBbWidth() * 0.75D);
        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0D * i) / 16.0D;
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    cx + Math.cos(angle) * r,
                    cy,
                    cz + Math.sin(angle) * r,
                    1, 0.0D, 0.02D, 0.0D, 0.0D
            );
        }
    }
}

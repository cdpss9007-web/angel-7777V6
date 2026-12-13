package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.item.OracleScrollItem;
import com.example.angelporcelainfly.item.SacredBinderItem;
import com.example.angelporcelainfly.network.PhotonChargeActionPayload;
import com.example.angelporcelainfly.network.PhotonOrbSyncPayload;
import com.example.angelporcelainfly.network.SacredBeamPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 神聖束縛器左鍵「集氣光子能量球」伺服器端核心系統：
 * 1. 普通模式（1~3 秒集氣）：
 *    - 隨集氣時間（1~3 秒）體積與威力倍增（相對於右鍵 777 光子束的 2x / 4x / 8x 倍增）。
 *    - 發射後具備即時「準心導引」與偵測敵對生物時的「末端導引」追蹤能力。
 * 2. 神諭卷軸 + 7 位天使齊聚昇華模式（1~6 秒集氣）：
 *    - 光子能量球於 7 位天使環繞中心上方產生並凝聚（1~6 秒體積與威力倍增至最高 24x）。
 *    - 釋放時自動分散為 12 道擁有軌跡光子特效的光子能量球，每一顆球自動朝準心方向攻擊並末端導引敵對生物。
 * 3. 集氣與釋放全程播放清脆水晶般的能量聚集共鳴聲（與右鍵信標光束音效截然不同）。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class PhotonOrbManager {

    private static final int NORMAL_MAX_CHARGE_TICKS = 60;  // 3.0 秒
    private static final int ORACLE_MAX_CHARGE_TICKS = 120; // 6.0 秒
    private static final int ORACLE_VOLLEY_COUNT = 12;
    private static final int MAX_TRAIL_POINTS = 18;
    private static final int MAX_ORB_LIFETIME_TICKS = 130;

    private static final DustColorTransitionOptions CRYSTAL_ORB_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.95F),
                    new Vector3f(0.96F, 0.82F, 0.36F),
                    1.15F
            );

    private static final DustColorTransitionOptions CRYSTAL_TRAIL_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(0.95F, 0.98F, 1.00F),
                    new Vector3f(0.98F, 0.80F, 0.30F),
                    0.95F
            );

    private static final class ChargeSession {
        final UUID playerUuid;
        final ResourceKey<Level> dimension;
        final long startTick;
        boolean sevenAngelMode;
        Vec3 currentPos;
        float currentRadius;
        float currentProgress;
        List<Vec3> angelAnchors = List.of();

        ChargeSession(UUID playerUuid, ResourceKey<Level> dimension, long startTick, boolean sevenAngelMode, Vec3 initialPos) {
            this.playerUuid = playerUuid;
            this.dimension = dimension;
            this.startTick = startTick;
            this.sevenAngelMode = sevenAngelMode;
            this.currentPos = initialPos;
            this.currentRadius = sevenAngelMode ? 0.38F : 0.26F;
            this.currentProgress = 0.0F;
        }
    }

    private static final class FlyingPhotonOrb {
        final int orbId;
        final UUID ownerUuid;
        final ResourceKey<Level> dimension;
        Vec3 pos;
        Vec3 velocity;
        final Vec3 radialDispersionDir;
        final double dispersionSpeed;
        final float visualRadius;
        final double blastRadius;
        final float damage;
        final boolean sevenAngelMode;
        final int volleyIndex;
        final int volleyTotal;
        int ageTicks = 0;
        boolean terminalHoming = false;
        final Deque<Vec3> trail = new ArrayDeque<>(MAX_TRAIL_POINTS);

        FlyingPhotonOrb(int orbId, UUID ownerUuid, ResourceKey<Level> dimension,
                        Vec3 spawnPos, Vec3 initialVel, Vec3 radialDispersionDir, double dispersionSpeed,
                        float visualRadius, double blastRadius, float damage,
                        boolean sevenAngelMode, int volleyIndex, int volleyTotal) {
            this.orbId = orbId;
            this.ownerUuid = ownerUuid;
            this.dimension = dimension;
            this.pos = spawnPos;
            this.velocity = initialVel;
            this.radialDispersionDir = radialDispersionDir;
            this.dispersionSpeed = dispersionSpeed;
            this.visualRadius = visualRadius;
            this.blastRadius = blastRadius;
            this.damage = damage;
            this.sevenAngelMode = sevenAngelMode;
            this.volleyIndex = volleyIndex;
            this.volleyTotal = volleyTotal;
            this.trail.addLast(spawnPos);
        }
    }

    private static final Map<UUID, ChargeSession> ACTIVE_CHARGES = new HashMap<>();
    private static final List<FlyingPhotonOrb> ACTIVE_ORBS = new ArrayList<>();
    private static final AtomicInteger NEXT_ORB_ID = new AtomicInteger(1);
    private static boolean hadActiveVisualsLastTick = false;

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof Player player
                && player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() != null
                && event.getEntity().getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE_CHARGES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_CHARGES.clear();
        ACTIVE_ORBS.clear();
        hadActiveVisualsLastTick = false;
    }

    public static void handleChargeAction(ServerPlayer player, byte action) {
        if (action == PhotonChargeActionPayload.ACTION_START) {
            startCharge(player);
        } else if (action == PhotonChargeActionPayload.ACTION_RELEASE) {
            releaseCharge(player);
        } else {
            ACTIVE_CHARGES.remove(player.getUUID());
        }
    }

    private static void startCharge(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            return;
        }

        ServerLevel serverLevel = player.serverLevel();
        int contracts = SacredLightChoirManager.countContractedDistinctVariants(serverLevel, player);
        if (!player.getAbilities().instabuild && contracts <= 0) {
            player.displayClientMessage(
                    Component.translatable("message.angelporcelainfly.sacred_binder_locked", contracts)
                            .withStyle(ChatFormatting.YELLOW),
                    true
            );
            return;
        }

        List<AngelPorcelainFlyEntity> guardingAngels = findContractedAngels(serverLevel, player);
        boolean sevenMode = isOracleSevenAngelAscension(player, guardingAngels.size());
        Vec3 initialPos = computeChargeOrigin(player, guardingAngels, sevenMode, sevenMode ? 0.38F : 0.26F);

        ChargeSession session = new ChargeSession(
                player.getUUID(),
                serverLevel.dimension(),
                serverLevel.getGameTime(),
                sevenMode,
                initialPos
        );
        session.angelAnchors = extractAngelAnchors(guardingAngels);
        ACTIVE_CHARGES.put(player.getUUID(), session);

        // 水晶般清脆的能量初聚共鳴聲
        BlockPos soundPos = BlockPos.containing(initialPos);
        serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.85F, 0.85F);
        serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.00F, 1.05F);
    }

    private static void releaseCharge(ServerPlayer player) {
        ChargeSession session = ACTIVE_CHARGES.remove(player.getUUID());
        if (session == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            return;
        }

        ServerLevel serverLevel = player.serverLevel();
        List<AngelPorcelainFlyEntity> guardingAngels = findContractedAngels(serverLevel, player);
        boolean sevenMode = isOracleSevenAngelAscension(player, guardingAngels.size());
        int maxTicks = sevenMode ? ORACLE_MAX_CHARGE_TICKS : NORMAL_MAX_CHARGE_TICKS;

        long elapsedTicks = Math.max(1L, Math.min(maxTicks, serverLevel.getGameTime() - session.startTick));
        double seconds = elapsedTicks / 20.0D;

        double powerMultiplier = computePowerMultiplier(seconds, sevenMode);
        float finalDamage = (float) (SacredBinderItem.SACRED_BEAM_DAMAGE * powerMultiplier);

        Vec3 aimTarget = computeCrosshairTarget(serverLevel, player, null);
        Vec3 lookDir = player.getLookAngle().normalize();

        player.getCooldowns().addCooldown(AngelPorcelainFlyMod.SACRED_BINDER.get(), 10);

        if (sevenMode) {
            // 神諭卷軸 + 7 位天使：於 7 位天使中間上方產生，並自動分散為 12 道擁有軌跡光子特效的能量球朝準心攻擊
            Vec3 centerUpperOrigin = computeChargeOrigin(player, guardingAngels, true, 0.65F);
            float orbRadius = (float) (0.30D + Math.min(6.0D, seconds) * 0.16D);
            double blastRadius = 2.4D + Math.min(6.0D, seconds) * 0.55D;

            Vec3 forward = aimTarget.subtract(centerUpperOrigin);
            if (forward.lengthSqr() < 1.0E-4D) {
                forward = lookDir;
            } else {
                forward = forward.normalize();
            }

            Vec3 upRef = Math.abs(forward.y) > 0.94D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 right = forward.cross(upRef).normalize();
            Vec3 up = right.cross(forward).normalize();

            for (int i = 0; i < ORACLE_VOLLEY_COUNT; i++) {
                double angle = (Math.PI * 2.0D * i) / ORACLE_VOLLEY_COUNT;
                Vec3 radialDir = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).normalize();
                Vec3 spawnPos = centerUpperOrigin.add(radialDir.scale(0.45D));
                Vec3 initialVel = forward.scale(1.15D).add(radialDir.scale(0.62D));

                ACTIVE_ORBS.add(new FlyingPhotonOrb(
                        NEXT_ORB_ID.getAndIncrement(),
                        player.getUUID(),
                        serverLevel.dimension(),
                        spawnPos,
                        initialVel,
                        radialDir,
                        0.58D,
                        orbRadius,
                        blastRadius,
                        finalDamage,
                        true,
                        i,
                        ORACLE_VOLLEY_COUNT
                ));
            }

            // 釋放瞬間在 7 天使上方綻放水晶光環與粒子
            serverLevel.sendParticles(ParticleTypes.END_ROD, centerUpperOrigin.x, centerUpperOrigin.y, centerUpperOrigin.z,
                    48, 0.85D, 0.65D, 0.85D, 0.14D);
            serverLevel.sendParticles(CRYSTAL_ORB_PARTICLE, centerUpperOrigin.x, centerUpperOrigin.y, centerUpperOrigin.z,
                    40, 0.95D, 0.75D, 0.95D, 0.06D);

            BlockPos soundPos = BlockPos.containing(centerUpperOrigin);
            serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.15F, 1.35F);
            serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.15F, 1.65F);
            serverLevel.playSound(null, soundPos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.10F, 1.75F);
        } else {
            // 普通模式（1~3 秒集氣）：單顆高濃縮光子能量球，體積與威力隨集氣倍增
            float orbRadius = (float) (0.28D + Math.min(3.0D, seconds) * 0.38D);
            double blastRadius = 2.2D + Math.min(3.0D, seconds) * 1.15D;
            Vec3 spawnPos = computeChargeOrigin(player, guardingAngels, false, orbRadius);

            Vec3 forward = aimTarget.subtract(spawnPos);
            if (forward.lengthSqr() < 1.0E-4D) {
                forward = lookDir;
            } else {
                forward = forward.normalize();
            }

            ACTIVE_ORBS.add(new FlyingPhotonOrb(
                    NEXT_ORB_ID.getAndIncrement(),
                    player.getUUID(),
                    serverLevel.dimension(),
                    spawnPos,
                    forward.scale(1.38D),
                    Vec3.ZERO,
                    0.0D,
                    orbRadius,
                    blastRadius,
                    finalDamage,
                    false,
                    0,
                    1
            ));

            serverLevel.sendParticles(ParticleTypes.END_ROD, spawnPos.x, spawnPos.y, spawnPos.z,
                    24, 0.35D, 0.35D, 0.35D, 0.09D);
            BlockPos soundPos = BlockPos.containing(spawnPos);
            serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.05F, 1.25F);
            serverLevel.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.05F, 1.55F);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        tickChargeSessions(server);
        tickFlyingOrbs(server);
        syncVisualsToClients(server);
    }

    private static void tickChargeSessions(MinecraftServer server) {
        if (ACTIVE_CHARGES.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<UUID, ChargeSession>> it = ACTIVE_CHARGES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ChargeSession> entry = it.next();
            ChargeSession session = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(session.playerUuid);

            if (player == null || !player.isAlive() || player.isSpectator()
                    || !player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
                it.remove();
                continue;
            }

            ServerLevel level = player.serverLevel();
            if (!level.dimension().equals(session.dimension)) {
                it.remove();
                continue;
            }

            List<AngelPorcelainFlyEntity> guardingAngels = findContractedAngels(level, player);
            boolean sevenMode = isOracleSevenAngelAscension(player, guardingAngels.size());
            session.sevenAngelMode = sevenMode;

            int maxTicks = sevenMode ? ORACLE_MAX_CHARGE_TICKS : NORMAL_MAX_CHARGE_TICKS;
            int elapsed = (int) Math.min(maxTicks, level.getGameTime() - session.startTick);
            float progress = elapsed / (float) maxTicks;
            double seconds = elapsed / 20.0D;

            float radius;
            if (sevenMode) {
                radius = (float) (0.38D + Math.min(6.0D, seconds) * 0.34D); // 0.38 -> 2.42 格
            } else {
                radius = (float) (0.26D + Math.min(3.0D, seconds) * 0.40D); // 0.26 -> 1.46 格
            }

            Vec3 orbPos = computeChargeOrigin(player, guardingAngels, sevenMode, radius);
            session.currentPos = orbPos;
            session.currentRadius = radius;
            session.currentProgress = progress;
            session.angelAnchors = extractAngelAnchors(guardingAngels);

            // 生成水晶光子集氣粒子（向球心收束）
            int moteCount = sevenMode ? 8 : 4;
            double gatherSpread = radius + 0.75D;
            for (int i = 0; i < moteCount; i++) {
                double theta = level.random.nextDouble() * Math.PI * 2.0D;
                double phi = (level.random.nextDouble() - 0.5D) * Math.PI;
                double dx = Math.cos(theta) * Math.cos(phi) * gatherSpread;
                double dy = Math.sin(phi) * gatherSpread;
                double dz = Math.sin(theta) * Math.cos(phi) * gatherSpread;

                level.sendParticles(
                        (i % 2 == 0) ? CRYSTAL_ORB_PARTICLE : ParticleTypes.END_ROD,
                        orbPos.x + dx, orbPos.y + dy, orbPos.z + dz,
                        1, 0.0D, 0.0D, 0.0D, 0.0D
                );
            }

            // 若為神諭 + 7 天使模式，從 7 位天使向中央上方光子球發送匯聚光塵
            if (sevenMode && elapsed % 2 == 0) {
                for (Vec3 anchor : session.angelAnchors) {
                    double t = 0.25D + level.random.nextDouble() * 0.65D;
                    Vec3 streamPt = anchor.lerp(orbPos, t);
                    level.sendParticles(ParticleTypes.END_ROD, streamPt.x, streamPt.y, streamPt.z,
                            1, 0.03D, 0.03D, 0.03D, 0.005D);
                }
            }

            // 水晶般的能量聚集共鳴聲（音高隨集氣進度清脆攀升）
            if (elapsed % 4 == 0) {
                float pitch = 0.85F + progress * 1.15F;
                BlockPos soundPos = BlockPos.containing(orbPos);
                level.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.72F, pitch);
                level.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.90F, pitch * 1.10F);
                if (elapsed % 8 == 0) {
                    level.playSound(null, soundPos, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.PLAYERS, 0.80F, pitch * 1.20F);
                }
            }

            // 每滿 1 秒發出清脆水晶共鳴鐘響，提示威力倍增階段
            if (elapsed > 0 && elapsed % 20 == 0) {
                int secInt = elapsed / 20;
                float bellPitch = 1.15F + secInt * 0.13F;
                BlockPos soundPos = BlockPos.containing(orbPos);
                level.playSound(null, soundPos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.95F, bellPitch);
            }

            // 動作欄即時顯示集氣秒數與威力倍增
            if (elapsed % 2 == 0) {
                double mult = computePowerMultiplier(seconds, sevenMode);
                String secStr = String.format("%.1f", seconds);
                String multStr = String.format("%.1f", mult);
                if (sevenMode) {
                    player.displayClientMessage(
                            Component.translatable("message.angelporcelainfly.photon_charging_oracle", secStr, multStr)
                                    .withStyle(ChatFormatting.GOLD),
                            true
                    );
                } else {
                    player.displayClientMessage(
                            Component.translatable("message.angelporcelainfly.photon_charging", secStr, multStr)
                                    .withStyle(ChatFormatting.AQUA),
                            true
                    );
                }
            }
        }
    }

    private static void tickFlyingOrbs(MinecraftServer server) {
        if (ACTIVE_ORBS.isEmpty()) {
            return;
        }

        Iterator<FlyingPhotonOrb> it = ACTIVE_ORBS.iterator();
        while (it.hasNext()) {
            FlyingPhotonOrb orb = it.next();
            ServerLevel level = server.getLevel(orb.dimension);
            if (level == null) {
                it.remove();
                continue;
            }

            orb.ageTicks++;
            if (orb.ageTicks > MAX_ORB_LIFETIME_TICKS) {
                detonateOrb(level, server.getPlayerList().getPlayer(orb.ownerUuid), orb, orb.pos);
                it.remove();
                continue;
            }

            ServerPlayer owner = server.getPlayerList().getPlayer(orb.ownerUuid);

            // 1. 計算玩家目前準心目標座標
            Vec3 crosshairTarget = (owner != null && owner.isAlive() && owner.serverLevel() == level)
                    ? computeCrosshairTarget(level, owner, orb.pos)
                    : orb.pos.add(orb.velocity.normalize().scale(24.0D));

            // 2. 偵測是否有敵對生物：啟動「末端導引功能」
            LivingEntity terminalTarget = findTerminalHostileTarget(level, orb, crosshairTarget);
            orb.terminalHoming = (terminalTarget != null);

            Vec3 steerGoal = (terminalTarget != null)
                    ? terminalTarget.position().add(0.0D, terminalTarget.getBbHeight() * 0.5D, 0.0D)
                    : crosshairTarget;

            Vec3 toGoal = steerGoal.subtract(orb.pos);
            double distToGoal = toGoal.length();
            Vec3 desiredDir = distToGoal > 1.0E-4D ? toGoal.scale(1.0D / distToGoal) : orb.velocity.normalize();

            // 12 道光子球釋放初期（前 7 ticks）保有放射擴散張力，形成 12 道華麗光弧後再匯聚導引至準心與敵怪
            if (orb.sevenAngelMode && orb.ageTicks <= 7) {
                double spreadFactor = (8 - orb.ageTicks) / 8.0D;
                desiredDir = desiredDir.add(orb.radialDispersionDir.scale(orb.dispersionSpeed * spreadFactor)).normalize();
            }

            double targetSpeed = orb.terminalHoming ? 1.65D : 1.45D;
            double turnAgility = orb.terminalHoming ? 0.36D : 0.24D;

            Vec3 currentDir = orb.velocity.lengthSqr() > 1.0E-6D ? orb.velocity.normalize() : desiredDir;
            Vec3 newDir = currentDir.lerp(desiredDir, turnAgility).normalize();
            orb.velocity = newDir.scale(targetSpeed);

            Vec3 prevPos = orb.pos;
            Vec3 nextPos = prevPos.add(orb.velocity);

            // 3. 檢查路徑上是否命中敵對生物
            LivingEntity directHitHostile = findSegmentHostileHit(level, prevPos, nextPos, orb.visualRadius + 0.45D);
            if (directHitHostile != null) {
                Vec3 impactPos = directHitHostile.position().add(0.0D, directHitHostile.getBbHeight() * 0.5D, 0.0D);
                orb.pos = impactPos;
                recordTrailPoint(orb, impactPos);
                detonateOrb(level, owner, orb, impactPos);
                it.remove();
                continue;
            }

            // 4. 檢查是否撞擊方塊（前 2 ticks 避免在天使光環或施法者身側貼臉誤觸）
            if (orb.ageTicks > 2) {
                BlockHitResult blockHit = level.clip(new ClipContext(
                        prevPos,
                        nextPos,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        owner
                ));
                if (blockHit.getType() != HitResult.Type.MISS) {
                    Vec3 hitPos = blockHit.getLocation();
                    orb.pos = hitPos;
                    recordTrailPoint(orb, hitPos);
                    detonateOrb(level, owner, orb, hitPos);
                    it.remove();
                    continue;
                }
            }

            // 5. 若無敵對生物且已抵達準心座標終點，於準心點引爆
            if (!orb.terminalHoming && orb.ageTicks > 6 && nextPos.distanceTo(crosshairTarget) <= 1.25D) {
                orb.pos = crosshairTarget;
                recordTrailPoint(orb, crosshairTarget);
                detonateOrb(level, owner, orb, crosshairTarget);
                it.remove();
                continue;
            }

            orb.pos = nextPos;
            recordTrailPoint(orb, nextPos);

            // 沿途生成軌跡光子粒子特效
            level.sendParticles(CRYSTAL_TRAIL_PARTICLE, nextPos.x, nextPos.y, nextPos.z,
                    2, 0.06D, 0.06D, 0.06D, 0.01D);
            if (orb.ageTicks % 2 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, nextPos.x, nextPos.y, nextPos.z,
                        1, 0.05D, 0.05D, 0.05D, 0.015D);
            }
        }
    }

    private static void detonateOrb(ServerLevel level, Player owner, FlyingPhotonOrb orb, Vec3 center) {
        AABB blastBox = new AABB(
                center.x - orb.blastRadius,
                center.y - orb.blastRadius,
                center.z - orb.blastRadius,
                center.x + orb.blastRadius,
                center.y + orb.blastRadius,
                center.z + orb.blastRadius
        );

        List<LivingEntity> hostiles = level.getEntitiesOfClass(
                LivingEntity.class,
                blastBox,
                target -> target.isAlive()
                        && target != owner
                        && SacredBinderItem.isHostileTarget(target)
                        && target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).distanceTo(center) <= orb.blastRadius + target.getBbWidth() * 0.5D
        );

        for (LivingEntity hostile : hostiles) {
            SacredBinderItem.applySacredStrikeWithDamage(level, owner, hostile, orb.damage);
        }

        // 光子球引爆光暈視覺封包與水晶爆裂粒子
        PacketDistributor.sendToPlayersNear(
                level,
                null,
                center.x, center.y, center.z,
                128.0D,
                new SacredBeamPayload(
                        center.x, center.y, center.z,
                        center.x, center.y + 0.05D, center.z,
                        true
                )
        );

        int burstCount = Math.min(44, Math.round(18 + orb.visualRadius * 14.0F));
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z,
                burstCount, orb.blastRadius * 0.35D, orb.blastRadius * 0.35D, orb.blastRadius * 0.35D, 0.12D);
        level.sendParticles(CRYSTAL_ORB_PARTICLE, center.x, center.y, center.z,
                burstCount, orb.blastRadius * 0.40D, orb.blastRadius * 0.40D, orb.blastRadius * 0.40D, 0.05D);

        BlockPos soundPos = BlockPos.containing(center);
        level.playSound(null, soundPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.05F, 1.50F);
        level.playSound(null, soundPos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.90F, 1.40F);
    }

    private static void syncVisualsToClients(MinecraftServer server) {
        boolean hasActiveNow = !ACTIVE_CHARGES.isEmpty() || !ACTIVE_ORBS.isEmpty();
        if (!hasActiveNow && !hadActiveVisualsLastTick) {
            return;
        }
        hadActiveVisualsLastTick = hasActiveNow;

        for (ServerLevel level : server.getAllLevels()) {
            if (level.players().isEmpty()) {
                continue;
            }

            List<PhotonOrbSyncPayload.ChargingOrbEntry> chargingEntries = new ArrayList<>();
            for (ChargeSession session : ACTIVE_CHARGES.values()) {
                if (session.dimension.equals(level.dimension())) {
                    chargingEntries.add(new PhotonOrbSyncPayload.ChargingOrbEntry(
                            session.playerUuid,
                            session.currentPos.x,
                            session.currentPos.y,
                            session.currentPos.z,
                            session.currentRadius,
                            session.currentProgress,
                            session.sevenAngelMode,
                            session.angelAnchors
                    ));
                }
            }

            List<PhotonOrbSyncPayload.FlyingOrbEntry> flyingEntries = new ArrayList<>();
            for (FlyingPhotonOrb orb : ACTIVE_ORBS) {
                if (orb.dimension.equals(level.dimension())) {
                    flyingEntries.add(new PhotonOrbSyncPayload.FlyingOrbEntry(
                            orb.orbId,
                            orb.pos.x,
                            orb.pos.y,
                            orb.pos.z,
                            orb.visualRadius,
                            orb.sevenAngelMode,
                            orb.terminalHoming,
                            new ArrayList<>(orb.trail)
                    ));
                }
            }

            PhotonOrbSyncPayload payload = new PhotonOrbSyncPayload(chargingEntries, flyingEntries);
            for (ServerPlayer player : level.players()) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private static void recordTrailPoint(FlyingPhotonOrb orb, Vec3 pt) {
        if (orb.trail.size() >= MAX_TRAIL_POINTS) {
            orb.trail.removeFirst();
        }
        orb.trail.addLast(pt);
    }

    /**
     * 計算玩家準心所指的世界座標（優先鎖定準心射線上的敵對生物，否則取方塊碰撞點或 96 格遠處）。
     */
    private static Vec3 computeCrosshairTarget(ServerLevel level, ServerPlayer player, Vec3 orbPos) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();
        double maxDist = 96.0D;
        Vec3 rayEnd = eyePos.add(lookVec.scale(maxDist));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eyePos,
                rayEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 blockPoint = blockHit.getLocation();
        double maxEntityDist = eyePos.distanceTo(blockPoint);

        AABB rayBox = new AABB(eyePos, blockPoint).inflate(2.5D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                rayBox,
                e -> e.isAlive() && e != player && SacredBinderItem.isHostileTarget(e)
        );

        LivingEntity aimedHostile = null;
        double bestAlong = maxEntityDist;
        for (LivingEntity candidate : candidates) {
            Vec3 center = candidate.position().add(0.0D, candidate.getBbHeight() * 0.5D, 0.0D);
            Vec3 toTarget = center.subtract(eyePos);
            double along = toTarget.dot(lookVec);
            if (along < 1.0D || along > bestAlong) {
                continue;
            }
            Vec3 closest = eyePos.add(lookVec.scale(along));
            double perpDist = center.distanceTo(closest);
            if (perpDist <= Math.max(1.35D, candidate.getBbWidth() * 0.85D)) {
                bestAlong = along;
                aimedHostile = candidate;
            }
        }

        if (aimedHostile != null) {
            return aimedHostile.position().add(0.0D, aimedHostile.getBbHeight() * 0.5D, 0.0D);
        }
        return blockPoint;
    }

    /**
     * 末端導引搜尋：當能量球附近或準心落點附近有敵對生物時，自動鎖定進行末端精準追蹤。
     */
    private static LivingEntity findTerminalHostileTarget(ServerLevel level, FlyingPhotonOrb orb, Vec3 crosshairTarget) {
        AABB orbSearch = new AABB(orb.pos, orb.pos).inflate(16.0D);
        AABB aimSearch = new AABB(crosshairTarget, crosshairTarget).inflate(11.0D);
        AABB combined = orbSearch.minmax(aimSearch);

        List<LivingEntity> hostiles = level.getEntitiesOfClass(
                LivingEntity.class,
                combined,
                target -> target.isAlive()
                        && SacredBinderItem.isHostileTarget(target)
                        && (target.distanceToSqr(orb.pos) <= 256.0D || target.distanceToSqr(crosshairTarget) <= 121.0D)
        );

        if (hostiles.isEmpty()) {
            return null;
        }

        hostiles.sort(Comparator.comparingDouble(h -> h.distanceToSqr(crosshairTarget)));
        if (orb.volleyTotal > 1 && hostiles.size() > 1) {
            return hostiles.get(orb.volleyIndex % hostiles.size());
        }
        return hostiles.get(0);
    }

    private static LivingEntity findSegmentHostileHit(ServerLevel level, Vec3 segStart, Vec3 segEnd, double hitRadius) {
        AABB box = new AABB(segStart, segEnd).inflate(hitRadius + 1.2D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                target -> target.isAlive() && SacredBinderItem.isHostileTarget(target)
        );

        LivingEntity closestEntity = null;
        double closestDist = Double.MAX_VALUE;
        for (LivingEntity target : candidates) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            double dist = distancePointToSegment(center, segStart, segEnd);
            if (dist <= hitRadius + target.getBbWidth() * 0.5D) {
                double dStart = center.distanceToSqr(segStart);
                if (dStart < closestDist) {
                    closestDist = dStart;
                    closestEntity = target;
                }
            }
        }
        return closestEntity;
    }

    private static double distancePointToSegment(Vec3 point, Vec3 segStart, Vec3 segEnd) {
        Vec3 seg = segEnd.subtract(segStart);
        double lenSqr = seg.lengthSqr();
        if (lenSqr < 1.0E-6D) {
            return point.distanceTo(segStart);
        }
        double clamped = Mth.clamp(point.subtract(segStart).dot(seg) / lenSqr, 0.0D, 1.0D);
        return point.distanceTo(segStart.add(seg.scale(clamped)));
    }

    /**
     * 計算威力倍增係數（相對於右鍵光子束 777 傷害的倍增）：
     * - 1 秒：2.0x（1,554）
     * - 2 秒：4.0x（3,108）
     * - 3 秒：8.0x（6,216）
     * - 4 秒（神諭+7天使）：12.0x（9,324）
     * - 5 秒（神諭+7天使）：16.0x（12,432）
     * - 6 秒（神諭+7天使）：24.0x（18,648 × 12 球）
     */
    public static double computePowerMultiplier(double seconds, boolean sevenAngelMode) {
        if (seconds <= 1.0D) {
            return 1.5D + 0.5D * Math.max(0.0D, seconds);
        }
        if (!sevenAngelMode || seconds <= 3.0D) {
            double clamped = Math.min(3.0D, seconds);
            return 2.0D * Math.pow(2.0D, clamped - 1.0D);
        }
        double extra = Math.min(6.0D, seconds) - 3.0D; // 0.0 -> 3.0
        if (extra <= 1.0D) {
            return 8.0D + 4.0D * extra; // 3s=8x -> 4s=12x
        } else if (extra <= 2.0D) {
            return 12.0D + 4.0D * (extra - 1.0D); // 4s=12x -> 5s=16x
        } else {
            return 16.0D + 8.0D * (extra - 2.0D); // 5s=16x -> 6s=24x
        }
    }

    private static boolean hasOracleAccess(Player player) {
        if (OracleScrollItem.isHoldingOracleScroll(player) || player.hasEffect(AngelPorcelainFlyMod.ORACLE_EFFECT)) {
            return true;
        }
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getItem(i).is(AngelPorcelainFlyMod.ORACLE_SCROLL.get())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOracleSevenAngelAscension(Player player, int distinctAngelCount) {
        if (!hasOracleAccess(player)) {
            return false;
        }
        return distinctAngelCount >= 7 || (player.getAbilities().instabuild && distinctAngelCount == 0);
    }

    private static List<AngelPorcelainFlyEntity> findContractedAngels(ServerLevel level, Player player) {
        Map<AngelVariant, AngelPorcelainFlyEntity> byVariant = new EnumMap<>(AngelVariant.class);
        for (var entity : level.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel
                    && angel.isAlive()
                    && player.getUUID().equals(angel.getContractOwnerUuid())) {
                byVariant.putIfAbsent(angel.getAngelVariant(), angel);
            }
        }
        return new ArrayList<>(byVariant.values());
    }

    private static List<Vec3> extractAngelAnchors(List<AngelPorcelainFlyEntity> angels) {
        List<Vec3> anchors = new ArrayList<>(angels.size());
        for (AngelPorcelainFlyEntity angel : angels) {
            anchors.add(angel.position().add(0.0D, 1.15D, 0.0D));
        }
        return anchors;
    }

    /**
     * 計算光子能量球集氣產生座標：
     * - 神諭卷軸 + 7 位天使時：於 7 位天使環繞中心上方（中心高度 + 1.35 格）產生。
     * - 一般情況：於玩家手持神聖束縛器前方凝聚。
     */
    private static Vec3 computeChargeOrigin(Player player, List<AngelPorcelainFlyEntity> angels,
                                            boolean sevenAngelMode, float orbRadius) {
        if (sevenAngelMode) {
            if (!angels.isEmpty()) {
                double sx = 0.0D;
                double sy = 0.0D;
                double sz = 0.0D;
                for (AngelPorcelainFlyEntity angel : angels) {
                    sx += angel.getX();
                    sy += angel.getY() + angel.getBbHeight() * 0.5D;
                    sz += angel.getZ();
                }
                int n = angels.size();
                return new Vec3(sx / n, (sy / n) + 1.35D, sz / n);
            }
            return new Vec3(player.getX(), player.getY() + player.getBbHeight() + 2.70D, player.getZ());
        }

        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();
        Vec3 rightVec = lookVec.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (rightVec.lengthSqr() < 1.0E-4D) {
            rightVec = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            rightVec = rightVec.normalize();
        }
        return eyePos
                .add(rightVec.scale(0.30D))
                .add(0.0D, -0.10D, 0.0D)
                .add(lookVec.scale(0.85D + orbRadius * 0.65D));
    }
}

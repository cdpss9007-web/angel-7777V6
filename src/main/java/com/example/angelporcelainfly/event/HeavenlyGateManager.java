package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.block.HeavenlyKeyholeBlock;
import com.example.angelporcelainfly.block.HeavenlyStairCloudBlock;
import com.example.angelporcelainfly.network.HeavenlyGateSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 天國天梯雲朵與天門管理系統：
 * - 以「天國之鑰」開啟「天國鎖孔」後，觸發持續 5 分鐘（6,000 ticks）的「天國天梯雲朵」與 16 格高「天門」。
 * - 天國天梯雲朵由 32 級半階發光雲階（每階 0.5 格高，平順步行即可登頂）攀升至 16 格高雲端聖台；
 *   聖台之上矗立高約 16 格、寬 7 格的白金天門，散發 15 級聖光與星塵粒子瀑布。
 * - 登梯與穿過天門的友善生靈獲得「聖潔之光 VII」、「神諭」與「緩降」庇護；5 分鐘結束後自動化光消散並還原方塊。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class HeavenlyGateManager {

    public static final long GATE_DURATION_TICKS = 6000L; // 5 分鐘 = 300 秒 = 6000 ticks
    public static final float GATE_HEIGHT_BLOCKS = 16.0F;
    public static final int STAIR_CLIMB_BLOCKS = 16;

    private static final DustColorTransitionOptions DIVINE_GATE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.94F),
                    new Vector3f(0.96F, 0.80F, 0.34F),
                    1.15F
            );

    private static final class ActiveGateInstance {
        final ResourceKey<Level> dimension;
        final BlockPos keyholePos;
        final Direction direction;
        final Vec3 gateBaseCenter;
        long expiresAtTick;
        final Set<BlockPos> placedCloudBlocks = new LinkedHashSet<>();
        final Set<BlockPos> placedLightBlocks = new LinkedHashSet<>();
        int announcedMinute = 5;

        ActiveGateInstance(ResourceKey<Level> dimension, BlockPos keyholePos, Direction direction,
                           Vec3 gateBaseCenter, long expiresAtTick) {
            this.dimension = dimension;
            this.keyholePos = keyholePos.immutable();
            this.direction = direction;
            this.gateBaseCenter = gateBaseCenter;
            this.expiresAtTick = expiresAtTick;
        }
    }

    private static final Map<GlobalPos, ActiveGateInstance> ACTIVE_GATES = new HashMap<>();
    private static boolean hadGatesLastTick = false;

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (ActiveGateInstance gate : new ArrayList<>(ACTIVE_GATES.values())) {
            ServerLevel level = server.getLevel(gate.dimension);
            if (level != null) {
                cleanupGateBlocks(level, gate, false);
            }
        }
        ACTIVE_GATES.clear();
        hadGatesLastTick = false;
    }

    public static boolean isGateActive(ServerLevel level, BlockPos keyholePos) {
        return ACTIVE_GATES.containsKey(GlobalPos.of(level.dimension(), keyholePos));
    }

    public static int getRemainingSeconds(ServerLevel level, BlockPos keyholePos) {
        ActiveGateInstance gate = ACTIVE_GATES.get(GlobalPos.of(level.dimension(), keyholePos));
        if (gate == null) {
            return 0;
        }
        long ticks = Math.max(0L, gate.expiresAtTick - level.getGameTime());
        return (int) Math.ceil(ticks / 20.0D);
    }

    public static void activateOrRefreshGate(ServerLevel level, BlockPos keyholePos, Direction direction, Player player) {
        GlobalPos gPos = GlobalPos.of(level.dimension(), keyholePos);
        long now = level.getGameTime();
        ActiveGateInstance existing = ACTIVE_GATES.get(gPos);

        if (existing != null) {
            existing.expiresAtTick = now + GATE_DURATION_TICKS;
            existing.announcedMinute = 5;
            level.playSound(null, keyholePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.15F, 1.45F);
            level.playSound(null, keyholePos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.90F, 1.50F);
            player.displayClientMessage(
                    Component.translatable("message.angelporcelainfly.heavenly_gate_refreshed")
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
            return;
        }

        Direction fwd = direction.getAxis().isHorizontal() ? direction : Direction.NORTH;
        Direction right = fwd.getClockWise();

        // 計算天門底座中心（位於 32 級半階雲梯頂端、高出鎖孔 16 格處）
        BlockPos gateAnchor = keyholePos.relative(fwd, 36).above(STAIR_CLIMB_BLOCKS);
        Vec3 gateBaseCenter = new Vec3(
                gateAnchor.getX() + 0.5D - fwd.getStepX() * 0.45D,
                gateAnchor.getY(),
                gateAnchor.getZ() + 0.5D - fwd.getStepZ() * 0.45D
        );

        ActiveGateInstance gate = new ActiveGateInstance(
                level.dimension(),
                keyholePos,
                fwd,
                gateBaseCenter,
                now + GATE_DURATION_TICKS
        );

        buildCloudStairwayAndGateLights(level, gate, keyholePos, fwd, right);
        ACTIVE_GATES.put(gPos, gate);

        // 將天國鎖孔切換為開啟發光狀態
        BlockState keyholeState = level.getBlockState(keyholePos);
        if (keyholeState.is(AngelPorcelainFlyMod.HEAVENLY_KEYHOLE.get())) {
            level.setBlock(keyholePos, keyholeState.setValue(HeavenlyKeyholeBlock.UNLOCKED, true), 3);
        }

        // 播放莊嚴神聖開門和弦與水晶共鳴音效
        level.playSound(null, keyholePos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.15F, 1.35F);
        level.playSound(null, keyholePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.20F, 1.50F);
        level.playSound(null, keyholePos, SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.BLOCKS, 1.10F, 1.4983F);
        level.playSound(null, BlockPos.containing(gateBaseCenter), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.25F, 1.55F);

        player.displayClientMessage(
                Component.translatable("message.angelporcelainfly.heavenly_gate_opened")
                        .withStyle(ChatFormatting.GOLD),
                true
        );
    }

    public static void closeGate(ServerLevel level, BlockPos keyholePos, boolean playEffects) {
        GlobalPos gPos = GlobalPos.of(level.dimension(), keyholePos);
        ActiveGateInstance gate = ACTIVE_GATES.remove(gPos);
        if (gate != null) {
            cleanupGateBlocks(level, gate, playEffects);
        }
        BlockState keyholeState = level.getBlockState(keyholePos);
        if (keyholeState.is(AngelPorcelainFlyMod.HEAVENLY_KEYHOLE.get()) && keyholeState.getValue(HeavenlyKeyholeBlock.UNLOCKED)) {
            level.setBlock(keyholePos, keyholeState.setValue(HeavenlyKeyholeBlock.UNLOCKED, false), 3);
        }
    }

    private static void buildCloudStairwayAndGateLights(ServerLevel level, ActiveGateInstance gate,
                                                        BlockPos keyholePos, Direction fwd, Direction right) {
        BlockState bottomCloud = AngelPorcelainFlyMod.HEAVENLY_STAIR_CLOUD.get().defaultBlockState()
                .setValue(HeavenlyStairCloudBlock.HALF, Half.BOTTOM);
        BlockState topCloud = AngelPorcelainFlyMod.HEAVENLY_STAIR_CLOUD.get().defaultBlockState()
                .setValue(HeavenlyStairCloudBlock.HALF, Half.TOP);
        BlockState light15 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);

        // 1. 建造 32 級平順半階「天國天梯雲朵」（每步前進 1 格、抬升 0.5 格，共攀升 16 格高，寬度 3 格）
        for (int step = 0; step < 32; step++) {
            int climbY = step / 2;
            Half half = (step % 2 == 0) ? Half.BOTTOM : Half.TOP;
            BlockState stepState = (half == Half.BOTTOM) ? bottomCloud : topCloud;
            BlockPos rowCenter = keyholePos.relative(fwd, 2 + step).above(climbY);

            for (int w = -1; w <= 1; w++) {
                BlockPos cell = rowCenter.relative(right, w);
                placeCloudIfAir(level, gate, cell, stepState);
            }

            // 每隔 4 階在雲梯兩側點綴漂浮側翼雲朵與 15 級照明光源
            if (step % 4 == 0) {
                for (int side : new int[]{-2, 2}) {
                    BlockPos wingCloud = rowCenter.relative(right, side);
                    placeCloudIfAir(level, gate, wingCloud, bottomCloud);
                }
                placeLightIfAir(level, gate, rowCenter.above(2), light15);
            }
        }

        // 2. 雲梯頂端（高 16 格處）建造寬敞的雲端聖台（深 4 格 × 寬 5 格，表面齊平 ky + 16）
        for (int d = 0; d < 4; d++) {
            BlockPos platCenter = keyholePos.relative(fwd, 34 + d).above(STAIR_CLIMB_BLOCKS - 1);
            for (int w = -2; w <= 2; w++) {
                placeCloudIfAir(level, gate, platCenter.relative(right, w), topCloud);
            }
        }

        // 3. 在 16 格高天門門框周邊布置 15 級聖光光源，照亮整座 16 格高天門與下方雲海
        BlockPos gateBasePos = BlockPos.containing(gate.gateBaseCenter);
        for (int h = 1; h <= 16; h += 3) {
            for (int w = -3; w <= 3; w += 3) {
                placeLightIfAir(level, gate, gateBasePos.relative(right, w).above(h), light15);
            }
        }
    }

    private static void placeCloudIfAir(ServerLevel level, ActiveGateInstance gate, BlockPos pos, BlockState cloudState) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir() || existing.is(Blocks.LIGHT)) {
            level.setBlock(pos, cloudState, 3);
            gate.placedCloudBlocks.add(pos.immutable());
        }
    }

    private static void placeLightIfAir(ServerLevel level, ActiveGateInstance gate, BlockPos pos, BlockState lightState) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return;
        }
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, lightState, 2);
            gate.placedLightBlocks.add(pos.immutable());
        }
    }

    private static void cleanupGateBlocks(ServerLevel level, ActiveGateInstance gate, boolean playEffects) {
        for (BlockPos pos : gate.placedCloudBlocks) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(AngelPorcelainFlyMod.HEAVENLY_STAIR_CLOUD.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        gate.placedCloudBlocks.clear();

        for (BlockPos pos : gate.placedLightBlocks) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.LIGHT)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        gate.placedLightBlocks.clear();

        if (playEffects) {
            Vec3 c = gate.gateBaseCenter;
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 8.0D, c.z, 60, 2.5D, 7.0D, 2.5D, 0.08D);
            level.sendParticles(DIVINE_GATE_PARTICLE, c.x, c.y + 8.0D, c.z, 50, 2.5D, 7.0D, 2.5D, 0.04D);
            level.playSound(null, gate.keyholePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.85F);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();

        if (!ACTIVE_GATES.isEmpty()) {
            Iterator<Map.Entry<GlobalPos, ActiveGateInstance>> it = ACTIVE_GATES.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<GlobalPos, ActiveGateInstance> entry = it.next();
                ActiveGateInstance gate = entry.getValue();
                ServerLevel level = server.getLevel(gate.dimension);
                if (level == null) {
                    it.remove();
                    continue;
                }

                long now = level.getGameTime();
                long remainingTicks = gate.expiresAtTick - now;

                if (remainingTicks <= 0L) {
                    it.remove();
                    cleanupGateBlocks(level, gate, true);
                    BlockState khState = level.getBlockState(gate.keyholePos);
                    if (khState.is(AngelPorcelainFlyMod.HEAVENLY_KEYHOLE.get())) {
                        level.setBlock(gate.keyholePos, khState.setValue(HeavenlyKeyholeBlock.UNLOCKED, false), 3);
                    }
                    notifyNearbyPlayers(level, gate,
                            Component.translatable("message.angelporcelainfly.heavenly_gate_expired")
                                    .withStyle(ChatFormatting.GRAY));
                    continue;
                }

                // 剩餘 1 分鐘與 10 秒貼心提醒
                if (remainingTicks == 1200L) {
                    notifyNearbyPlayers(level, gate,
                            Component.translatable("message.angelporcelainfly.heavenly_gate_warning_1m")
                                    .withStyle(ChatFormatting.YELLOW));
                } else if (remainingTicks == 200L) {
                    notifyNearbyPlayers(level, gate,
                            Component.translatable("message.angelporcelainfly.heavenly_gate_warning_10s")
                                    .withStyle(ChatFormatting.GOLD));
                }

                tickGateParticlesAndBlessings(level, gate, now);
                checkPortalTeleportation(level, gate);
            }
        }

        syncGatesToClients(server);
    }

    /**
     * 偵測步入 16 格高天門「耀眼白光傳送門」的玩家，將其傳送至天國「白色至高者神位前」。
     */
    private static void checkPortalTeleportation(ServerLevel level, ActiveGateInstance gate) {
        Vec3 base = gate.gateBaseCenter;
        Vec3 fwd = new Vec3(gate.direction.getStepX(), 0.0D, gate.direction.getStepZ());
        Vec3 right = new Vec3(-fwd.z, 0.0D, fwd.x);

        // 安全返回座標設於天門前方 2.5 格的雲端聖台上，避免返回主世界時立即再次誤觸傳送
        Vec3 safeReturnPos = base.subtract(fwd.scale(2.5D)).add(0.0D, 0.2D, 0.0D);

        for (ServerPlayer player : new ArrayList<>(level.players())) {
            if (player.isSpectator() || HeavenRealmManager.isOnPortalCooldown(player)) {
                continue;
            }
            Vec3 rel = player.position().add(0.0D, 0.9D, 0.0D).subtract(base);
            double alongWidth = Math.abs(rel.dot(right));
            double alongDepth = Math.abs(rel.dot(fwd));
            double heightAboveBase = player.getY() - base.y;

            if (alongWidth <= 2.75D && alongDepth <= 1.40D && heightAboveBase >= -0.6D && heightAboveBase <= 14.5D) {
                HeavenRealmManager.teleportToHeavenBeforeThrone(player, level, safeReturnPos);
            }
        }
    }

    private static void tickGateParticlesAndBlessings(ServerLevel level, ActiveGateInstance gate, long now) {
        Vec3 base = gate.gateBaseCenter;
        Direction right = gate.direction.getClockWise();

        // 1. 16 格高天門持續散發光芒粒子瀑布與金白星塵（每 2 ticks）
        if (now % 2L == 0L) {
            for (int i = 0; i < 6; i++) {
                double lateral = (level.random.nextDouble() - 0.5D) * 6.4D;
                double height = level.random.nextDouble() * GATE_HEIGHT_BLOCKS;
                double depthJitter = (level.random.nextDouble() - 0.5D) * 1.1D;
                double px = base.x + right.getStepX() * lateral + gate.direction.getStepX() * depthJitter;
                double py = base.y + height;
                double pz = base.z + right.getStepZ() * lateral + gate.direction.getStepZ() * depthJitter;

                level.sendParticles(
                        (i % 2 == 0) ? ParticleTypes.END_ROD : DIVINE_GATE_PARTICLE,
                        px, py, pz,
                        1, 0.04D, 0.06D, 0.04D, 0.012D
                );
            }

            // 沿著 16 格高天國天梯雲朵飄散雲霧與星塵
            int sampleStep = level.random.nextInt(32);
            BlockPos stepPos = gate.keyholePos.relative(gate.direction, 2 + sampleStep).above(sampleStep / 2);
            double lateral = (level.random.nextDouble() - 0.5D) * 3.4D;
            double sx = stepPos.getX() + 0.5D + right.getStepX() * lateral;
            double sy = stepPos.getY() + 0.35D;
            double sz = stepPos.getZ() + 0.5D + right.getStepZ() * lateral;
            level.sendParticles(ParticleTypes.CLOUD, sx, sy, sz, 1, 0.25D, 0.08D, 0.25D, 0.004D);
            level.sendParticles(ParticleTypes.END_ROD, sx, sy + 0.45D, sz, 1, 0.20D, 0.15D, 0.20D, 0.010D);
        }

        // 2. 每秒賦予攀登天梯或穿過 16 格天門的友善生靈「聖潔之光 VII + 神諭 + 緩降」庇護與聖音共鳴
        if (now % 20L == 0L) {
            Vec3 keyholeVec = Vec3.atCenterOf(gate.keyholePos);
            AABB sanctuaryBounds = new AABB(keyholeVec, base.add(0.0D, GATE_HEIGHT_BLOCKS, 0.0D)).inflate(5.5D);
            List<LivingEntity> visitors = level.getEntitiesOfClass(
                    LivingEntity.class,
                    sanctuaryBounds,
                    e -> e.isAlive() && (e instanceof Player || (e instanceof Mob m && !(m instanceof Enemy)))
            );

            for (LivingEntity visitor : visitors) {
                visitor.addEffect(new MobEffectInstance(
                        AngelPorcelainFlyMod.SACRED_LIGHT_EFFECT,
                        80,
                        6, // 聖潔之光 VII
                        true,
                        true,
                        true
                ));
                visitor.addEffect(new MobEffectInstance(
                        AngelPorcelainFlyMod.ORACLE_EFFECT,
                        80,
                        0,
                        true,
                        true,
                        true
                ));
                visitor.addEffect(new MobEffectInstance(
                        MobEffects.SLOW_FALLING,
                        100,
                        0,
                        true,
                        false,
                        true
                ));
            }

            if (now % 100L == 0L) {
                level.playSound(null, BlockPos.containing(base.x, base.y + 8.0D, base.z),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.70F, 1.48F);
            }
        }
    }

    private static void notifyNearbyPlayers(ServerLevel level, ActiveGateInstance gate, Component msg) {
        Vec3 keyholeVec = Vec3.atCenterOf(gate.keyholePos);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(keyholeVec) <= 4096.0D || player.distanceToSqr(gate.gateBaseCenter) <= 4096.0D) {
                player.displayClientMessage(msg, true);
            }
        }
    }

    private static void syncGatesToClients(MinecraftServer server) {
        boolean hasNow = !ACTIVE_GATES.isEmpty();
        if (!hasNow && !hadGatesLastTick) {
            return;
        }
        hadGatesLastTick = hasNow;

        for (ServerLevel level : server.getAllLevels()) {
            if (level.players().isEmpty()) {
                continue;
            }
            long now = level.getGameTime();
            List<HeavenlyGateSyncPayload.GateEntry> entries = new ArrayList<>();
            for (ActiveGateInstance gate : ACTIVE_GATES.values()) {
                if (gate.dimension.equals(level.dimension())) {
                    float ratio = Mth.clamp((gate.expiresAtTick - now) / (float) GATE_DURATION_TICKS, 0.0F, 1.0F);
                    entries.add(new HeavenlyGateSyncPayload.GateEntry(
                            gate.keyholePos.getX() + 0.5D,
                            gate.keyholePos.getY() + 0.5D,
                            gate.keyholePos.getZ() + 0.5D,
                            gate.gateBaseCenter.x,
                            gate.gateBaseCenter.y,
                            gate.gateBaseCenter.z,
                            gate.direction.getStepX(),
                            gate.direction.getStepZ(),
                            GATE_HEIGHT_BLOCKS,
                            ratio
                    ));
                }
            }
            HeavenlyGateSyncPayload payload = new HeavenlyGateSyncPayload(entries);
            for (ServerPlayer player : level.players()) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }
}

package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.world.HeavenSanctuaryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 天國維度（angelporcelainfly:heaven）法則管理系統：
 * 1. 沒有黑暗，只有柔和的光與白天（恆定正午聖光、清除一切黑暗與負面狀態）。
 * 2. 在天國的使者玩家自然獲得「無敵」與「飛天」狀態；離開天國後自動平順還原飛行權限。
 * 3. 持續在天國雲朵地板與白色至高者神位周圍吹拂柔和天風粒子，並支援透過後方「歸返人間光門」隨時返回主世界。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class HeavenRealmManager {

    public static final ResourceKey<Level> HEAVEN_DIMENSION =
            ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "heaven"));

    private static final DustColorTransitionOptions THRONE_RADIANCE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 1.00F, 0.98F),
                    new Vector3f(0.97F, 0.84F, 0.42F),
                    1.20F
            );

    private record ReturnLocation(ResourceKey<Level> dimension, double x, double y, double z, float yaw, float pitch) {}

    private static final Map<UUID, ReturnLocation> RETURN_LOCATIONS = new HashMap<>();
    private static final Map<UUID, Long> PORTAL_COOLDOWN_UNTIL = new HashMap<>();
    private static final Set<UUID> HEAVEN_FLIGHT_GRANTED = new HashSet<>();

    public static boolean isInHeaven(Level level) {
        return level.dimension().equals(HEAVEN_DIMENSION);
    }

    public static boolean isOnPortalCooldown(ServerPlayer player) {
        Long until = PORTAL_COOLDOWN_UNTIL.get(player.getUUID());
        return until != null && player.serverLevel().getGameTime() < until;
    }

    public static void setPortalCooldown(ServerPlayer player, long ticks) {
        PORTAL_COOLDOWN_UNTIL.put(player.getUUID(), player.serverLevel().getGameTime() + ticks);
    }

    /**
     * 穿過主世界「天之門」耀眼白光傳送門，傳送至天國「白色至高者神位前」。
     */
    public static void teleportToHeavenBeforeThrone(ServerPlayer player, ServerLevel originLevel, Vec3 safeReturnPos) {
        MinecraftServer server = originLevel.getServer();
        if (server == null) {
            return;
        }
        ServerLevel heavenLevel = server.getLevel(HEAVEN_DIMENSION);
        if (heavenLevel == null) {
            return;
        }

        // 記錄主世界安全返回座標（位於天門雲階平台前側，避免返回時重複觸發傳送）
        RETURN_LOCATIONS.put(player.getUUID(), new ReturnLocation(
                originLevel.dimension(),
                safeReturnPos.x,
                safeReturnPos.y,
                safeReturnPos.z,
                player.getYRot(),
                player.getXRot()
        ));

        // 確保天國雲海地板與「白色至高者神位」聖殿已建構完成
        HeavenSanctuaryBuilder.ensureSanctuaryBuilt(heavenLevel);

        // 收集正在守護該玩家的契約天使，隨同使者一併傳送至白色至高者神位前
        List<AngelPorcelainFlyEntity> guardingAngels = new ArrayList<>();
        for (var entity : originLevel.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel
                    && angel.isAlive()
                    && angel.getActiveGuardingOwner(originLevel) == player) {
                guardingAngels.add(angel);
            }
        }

        // 播放耀眼白光傳送特效與聖樂和弦
        originLevel.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0D, player.getZ(), 2, 0.1D, 0.1D, 0.1D, 0.0D);
        originLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 55, 0.8D, 1.2D, 0.8D, 0.08D);
        originLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.55F);
        originLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25F, 1.65F);

        // 傳送玩家至天國「白色至高者神位前」
        player.fallDistance = 0.0F;
        player.teleportTo(
                heavenLevel,
                HeavenSanctuaryBuilder.ARRIVAL_X,
                HeavenSanctuaryBuilder.ARRIVAL_Y,
                HeavenSanctuaryBuilder.ARRIVAL_Z,
                Collections.emptySet(),
                HeavenSanctuaryBuilder.ARRIVAL_YAW,
                -6.0F
        );
        setPortalCooldown(player, 70L);

        // 賦予使者玩家無敵與飛天狀態
        applyHeavenEnvoyState(player, true);

        // 隨行契約天使一併抵達天國環繞守護
        for (int i = 0; i < guardingAngels.size(); i++) {
            AngelPorcelainFlyEntity angel = guardingAngels.get(i);
            double angle = (i * Math.PI * 2.0D) / Math.max(1, guardingAngels.size());
            angel.fallDistance = 0.0F;
            angel.teleportTo(
                    heavenLevel,
                    HeavenSanctuaryBuilder.ARRIVAL_X + Math.cos(angle) * 2.2D,
                    HeavenSanctuaryBuilder.ARRIVAL_Y + 2.2D,
                    HeavenSanctuaryBuilder.ARRIVAL_Z + Math.sin(angle) * 2.2D,
                    Collections.emptySet(),
                    HeavenSanctuaryBuilder.ARRIVAL_YAW,
                    0.0F
            );
        }

        // 抵達天國時的白光綻放與和諧天樂
        heavenLevel.sendParticles(ParticleTypes.FLASH,
                HeavenSanctuaryBuilder.ARRIVAL_X, HeavenSanctuaryBuilder.ARRIVAL_Y + 1.0D, HeavenSanctuaryBuilder.ARRIVAL_Z,
                2, 0.1D, 0.1D, 0.1D, 0.0D);
        heavenLevel.sendParticles(ParticleTypes.END_ROD,
                HeavenSanctuaryBuilder.ARRIVAL_X, HeavenSanctuaryBuilder.ARRIVAL_Y + 1.2D, HeavenSanctuaryBuilder.ARRIVAL_Z,
                65, 1.2D, 1.4D, 1.2D, 0.06D);
        heavenLevel.playSound(null, BlockPos.containing(HeavenSanctuaryBuilder.ARRIVAL_X, HeavenSanctuaryBuilder.ARRIVAL_Y, HeavenSanctuaryBuilder.ARRIVAL_Z),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15F, 1.45F);
        heavenLevel.playSound(null, BlockPos.containing(HeavenSanctuaryBuilder.ARRIVAL_X, HeavenSanctuaryBuilder.ARRIVAL_Y, HeavenSanctuaryBuilder.ARRIVAL_Z),
                SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 1.15F, 1.4983F);

        player.displayClientMessage(
                Component.translatable("message.angelporcelainfly.heaven_arrived")
                        .withStyle(ChatFormatting.GOLD),
                true
        );
    }

    /**
     * 從天國後方「歸返人間光門」返回主世界。
     */
    public static void returnFromHeavenToOverworld(ServerPlayer player, ServerLevel heavenLevel) {
        MinecraftServer server = heavenLevel.getServer();
        if (server == null) {
            return;
        }

        ReturnLocation ret = RETURN_LOCATIONS.get(player.getUUID());
        ServerLevel targetLevel = (ret != null) ? server.getLevel(ret.dimension) : server.overworld();
        if (targetLevel == null) {
            targetLevel = server.overworld();
        }

        double tx;
        double ty;
        double tz;
        float yaw;
        float pitch;
        if (ret != null) {
            tx = ret.x;
            ty = ret.y;
            tz = ret.z;
            yaw = ret.yaw;
            pitch = ret.pitch;
        } else {
            BlockPos spawn = targetLevel.getSharedSpawnPos();
            tx = spawn.getX() + 0.5D;
            ty = spawn.getY() + 1.0D;
            tz = spawn.getZ() + 0.5D;
            yaw = player.getYRot();
            pitch = player.getXRot();
        }

        List<AngelPorcelainFlyEntity> guardingAngels = new ArrayList<>();
        for (var entity : heavenLevel.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel
                    && angel.isAlive()
                    && angel.getActiveGuardingOwner(heavenLevel) == player) {
                guardingAngels.add(angel);
            }
        }

        heavenLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 45, 0.8D, 1.1D, 0.8D, 0.06D);
        heavenLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.25F);

        player.fallDistance = 0.0F;
        player.teleportTo(targetLevel, tx, ty, tz, Collections.emptySet(), yaw, pitch);
        setPortalCooldown(player, 70L);

        // 離開天國後還原普通飛行能力並給予短暫緩降保護
        revokeHeavenEnvoyFlight(player, true);

        for (int i = 0; i < guardingAngels.size(); i++) {
            AngelPorcelainFlyEntity angel = guardingAngels.get(i);
            double angle = (i * Math.PI * 2.0D) / Math.max(1, guardingAngels.size());
            angel.fallDistance = 0.0F;
            angel.teleportTo(
                    targetLevel,
                    tx + Math.cos(angle) * 2.2D,
                    ty + 2.2D,
                    tz + Math.sin(angle) * 2.2D,
                    Collections.emptySet(),
                    yaw,
                    0.0F
            );
        }

        targetLevel.sendParticles(ParticleTypes.END_ROD, tx, ty + 1.0D, tz, 45, 0.8D, 1.1D, 0.8D, 0.06D);
        targetLevel.playSound(null, BlockPos.containing(tx, ty, tz), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.35F);

        player.displayClientMessage(
                Component.translatable("message.angelporcelainfly.heaven_returned")
                        .withStyle(ChatFormatting.YELLOW),
                true
        );
    }

    /**
     * 賦予天國使者玩家「無敵」與「飛天」狀態，並淨化一切黑暗與負面效果。
     */
    public static void applyHeavenEnvoyState(ServerPlayer player, boolean startFlyingImmediately) {
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            if (startFlyingImmediately) {
                player.getAbilities().flying = true;
            }
            player.onUpdateAbilities();
        } else if (startFlyingImmediately && !player.getAbilities().flying) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        HEAVEN_FLIGHT_GRANTED.add(player.getUUID());

        // 清除任何負面/黑暗狀態並維持滿盈生命與飽食
        player.clearFire();
        player.fallDistance = 0.0F;
        player.setAirSupply(player.getMaxAirSupply());
        if (player.getHealth() < player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        if (player.getFoodData().getFoodLevel() < 20) {
            player.getFoodData().setFoodLevel(20);
        }

        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            if (inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(inst);
            }
        }
        for (MobEffectInstance bad : toRemove) {
            player.removeEffect(bad.getEffect());
        }

        // 賦予天國使者聖光、神諭與無敵庇護標記
        player.addEffect(new MobEffectInstance(
                AngelPorcelainFlyMod.SACRED_LIGHT_EFFECT,
                60,
                6, // 聖潔之光 VII
                true,
                false,
                true
        ));
        player.addEffect(new MobEffectInstance(
                AngelPorcelainFlyMod.ORACLE_EFFECT,
                60,
                0,
                true,
                false,
                true
        ));
        player.addEffect(new MobEffectInstance(
                MobEffects.DAMAGE_RESISTANCE,
                60,
                4, // Resistance V（100% 無敵減傷）
                true,
                false,
                true
        ));
    }

    public static void revokeHeavenEnvoyFlight(ServerPlayer player, boolean grantSlowFallingCushion) {
        if (HEAVEN_FLIGHT_GRANTED.remove(player.getUUID())) {
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                if (grantSlowFallingCushion) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, true));
                }
            }
        }
    }

    /**
     * 天國使者無敵守護：取消天國維度內玩家受到的一切傷害。
     */
    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isInHeaven(player.level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.getTo().equals(HEAVEN_DIMENSION)) {
                applyHeavenEnvoyState(player, true);
            } else if (event.getFrom().equals(HEAVEN_DIMENSION)) {
                revokeHeavenEnvoyFlight(player, true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (isInHeaven(player.level())) {
                HeavenSanctuaryBuilder.ensureSanctuaryBuilt(player.serverLevel());
                applyHeavenEnvoyState(player, false);
            } else {
                revokeHeavenEnvoyFlight(player, false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (isInHeaven(player.level())) {
                HeavenSanctuaryBuilder.ensureSanctuaryBuilt(player.serverLevel());
                applyHeavenEnvoyState(player, true);
            } else {
                revokeHeavenEnvoyFlight(player, false);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel heavenLevel = server.getLevel(HEAVEN_DIMENSION);
        if (heavenLevel == null) {
            return;
        }

        long now = heavenLevel.getGameTime();
        List<ServerPlayer> heavenPlayers = new ArrayList<>(heavenLevel.players());

        // 1. 確保所有非天國維度玩家不會殘留天國飛行狀態
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isInHeaven(player.level()) && HEAVEN_FLIGHT_GRANTED.contains(player.getUUID())) {
                revokeHeavenEnvoyFlight(player, false);
            }
        }

        if (heavenPlayers.isEmpty()) {
            return;
        }

        HeavenSanctuaryBuilder.ensureSanctuaryBuilt(heavenLevel);

        // 2. 維持天國使者無敵 + 飛天狀態，並檢查是否踏入後方「歸返人間光門」
        for (ServerPlayer player : heavenPlayers) {
            applyHeavenEnvoyState(player, false);

            // 若飛離雲海過低 (Y < 45)，自動以白光托舉回白色至高者神位前的雲海聖殿
            if (player.getY() < 45.0D) {
                player.fallDistance = 0.0F;
                player.teleportTo(
                        heavenLevel,
                        HeavenSanctuaryBuilder.ARRIVAL_X,
                        HeavenSanctuaryBuilder.ARRIVAL_Y + 2.0D,
                        HeavenSanctuaryBuilder.ARRIVAL_Z,
                        Collections.emptySet(),
                        HeavenSanctuaryBuilder.ARRIVAL_YAW,
                        0.0F
                );
                heavenLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 35, 0.8D, 0.8D, 0.8D, 0.04D);
                continue;
            }

            // 檢查是否步入後方「歸返人間光門」 (Z ≈ 19.5, |X| <= 1.8, Y 100.5..106.0)
            if (!isOnPortalCooldown(player)) {
                double dx = Math.abs(player.getX() - HeavenSanctuaryBuilder.RETURN_PORTAL_X);
                double dz = Math.abs(player.getZ() - HeavenSanctuaryBuilder.RETURN_PORTAL_Z);
                if (dx <= 1.75D && dz <= 1.15D && player.getY() >= 100.2D && player.getY() <= 106.0D) {
                    returnFromHeavenToOverworld(player, heavenLevel);
                }
            }
        }

        // 3. 在「白色至高者神位」周圍與雲朵地板上持續生成柔和聖光與隨風飄動的雲塵粒子
        if (now % 2L == 0L) {
            // 白色至高者神位至高聖輝光塵
            for (int i = 0; i < 6; i++) {
                double rx = (heavenLevel.random.nextDouble() - 0.5D) * 9.0D;
                double ry = 104.5D + heavenLevel.random.nextDouble() * 11.5D;
                double rz = -14.5D + (heavenLevel.random.nextDouble() - 0.5D) * 4.5D;
                heavenLevel.sendParticles(
                        (i % 2 == 0) ? ParticleTypes.END_ROD : THRONE_RADIANCE_PARTICLE,
                        rx, ry, rz,
                        1, 0.05D, 0.04D, 0.05D, 0.01D
                );
            }

            // 雲朵地板上隨天風輕拂的流動雲霧
            for (int i = 0; i < 5; i++) {
                double wx = (heavenLevel.random.nextDouble() - 0.5D) * 42.0D;
                double wz = (heavenLevel.random.nextDouble() - 0.5D) * 42.0D;
                heavenLevel.sendParticles(ParticleTypes.CLOUD, wx, 101.08D, wz, 1, 0.35D, 0.05D, 0.35D, 0.025D);
            }

            // 後方歸返人間光門星輝
            for (int i = 0; i < 3; i++) {
                double gx = HeavenSanctuaryBuilder.RETURN_PORTAL_X + (heavenLevel.random.nextDouble() - 0.5D) * 3.0D;
                double gy = 101.2D + heavenLevel.random.nextDouble() * 4.5D;
                double gz = HeavenSanctuaryBuilder.RETURN_PORTAL_Z + (heavenLevel.random.nextDouble() - 0.5D) * 0.6D;
                heavenLevel.sendParticles(ParticleTypes.END_ROD, gx, gy, gz, 1, 0.02D, 0.03D, 0.02D, 0.008D);
            }
        }
    }
}

package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.item.OracleScrollItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 聖潔之光、神聖領域威懾與神諭契約協調器：
 * 1. 當 4 位以上天使聚集在 77 格內：範圍內玩家與友善生物獲得「聖潔之光」正面狀態。
 * 2. 當 7 位不同器具的天使（豎琴、號角、捲軸書本、光球、聖劍、圓盾、空手）聚集在 77 格內：
 *    - 每位天使最大血量與當前血量提升至 7777，且每秒回血 777。
 *    - 空手天使雙手不定時大幅張開舉向天空，並於雙手各綻放 44 道白金光芒，自動為周圍友善生物回血、對敵對生物扣血並播放神聖音效。
 *    - 範圍 77 格內所有玩家獲得「聖潔之光 IV」（amplifier = 3）。
 *    - 任何敵對生物進入 77 格內會產生恐懼而離開 77 格範圍（只有 BOSS 級不懼怕）。
 *    - 敵對生物在 77 格內自動防禦減半、攻擊傷害減半。
 * 3. 持有「神諭卷軸」的玩家：
 *    - 背後顯現 64 道白金背景光，周身散發神聖粒子並獲得 15 光源度，同時獲得「聖潔之光 VII」+「神諭」BUFF。
 *    - 簽訂 7 天使契約且持有神諭的玩家，將無條件擁有「神聖束縛器」。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class SacredLightChoirManager {

    public static final double CHOIR_RADIUS = 77.0D;
    private static final double CHOIR_RADIUS_SQR = CHOIR_RADIUS * CHOIR_RADIUS;

    private static final ResourceLocation SACRED_AWE_ARMOR_ID =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_awe_armor_halved");
    private static final ResourceLocation SACRED_AWE_TOUGHNESS_ID =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_awe_toughness_halved");
    private static final ResourceLocation SACRED_AWE_ATTACK_ID =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_awe_attack_halved");

    private static final String TAG_SACRED_AWE_UNTIL = "angelporcelainfly_sacred_awe_until";

    private record PlayerLightRecord(ResourceKey<Level> dimension, BlockPos pos, boolean waterlogged) {}

    private static final Map<UUID, PlayerLightRecord> ACTIVE_PLAYER_LIGHTS = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            removePlayerSacredLight(player.getServer(), player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (UUID uuid : new ArrayList<>(ACTIVE_PLAYER_LIGHTS.keySet())) {
            removePlayerSacredLight(server, uuid);
        }
        ACTIVE_PLAYER_LIGHTS.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();

        // 每 tick 即時更新持有神諭卷軸玩家的 15 級神聖光源
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) {
                removePlayerSacredLight(server, player.getUUID());
                continue;
            }
            boolean hasOracleAura = OracleScrollItem.isHoldingOracleScroll(player)
                    || player.hasEffect(AngelPorcelainFlyMod.ORACLE_EFFECT);
            if (hasOracleAura) {
                updatePlayerSacredLight(server, player);
            } else {
                removePlayerSacredLight(server, player.getUUID());
            }
        }

        // 清理已離線玩家的殘留光源紀錄
        Iterator<UUID> trackedIt = ACTIVE_PLAYER_LIGHTS.keySet().iterator();
        while (trackedIt.hasNext()) {
            UUID uuid = trackedIt.next();
            if (server.getPlayerList().getPlayer(uuid) == null) {
                PlayerLightRecord rec = ACTIVE_PLAYER_LIGHTS.get(uuid);
                clearLightBlockAt(server, rec);
                trackedIt.remove();
            }
        }

        if (server.getTickCount() % 20 != 0) {
            return;
        }

        for (ServerLevel level : server.getAllLevels()) {
            processLevelChoirs(level);
        }

        // 檢查所有在線玩家的神諭狀態與七天使契約，無條件發放神聖束縛器
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) {
                continue;
            }
            boolean holdingOracle = OracleScrollItem.isHoldingOracleScroll(player);
            if (holdingOracle) {
                player.addEffect(new MobEffectInstance(
                        AngelPorcelainFlyMod.SACRED_LIGHT_EFFECT,
                        60,
                        6, // Level VII (聖潔之光 7)
                        true,
                        true,
                        true
                ));
                player.addEffect(new MobEffectInstance(
                        AngelPorcelainFlyMod.ORACLE_EFFECT,
                        60,
                        0, // 神諭 BUFF
                        true,
                        true,
                        true
                ));
            }

            if (holdingOracle || player.hasEffect(AngelPorcelainFlyMod.ORACLE_EFFECT)) {
                ensureSacredBinderIfSevenContracted(player.serverLevel(), player);
            }
        }
    }

    private static void updatePlayerSacredLight(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos basePos = player.blockPosition();
        BlockPos[] candidates = new BlockPos[]{
                basePos.above(),
                basePos,
                basePos.above(2)
        };

        BlockPos chosenPos = null;
        boolean chosenWater = false;
        for (BlockPos candidate : candidates) {
            if (!level.isInWorldBounds(candidate) || !level.isLoaded(candidate)) {
                continue;
            }
            BlockState state = level.getBlockState(candidate);
            if (state.is(Blocks.LIGHT)) {
                chosenPos = candidate.immutable();
                chosenWater = state.hasProperty(BlockStateProperties.WATERLOGGED)
                        && state.getValue(BlockStateProperties.WATERLOGGED);
                break;
            }
            if (state.isAir()) {
                chosenPos = candidate.immutable();
                chosenWater = false;
                break;
            }
            if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                chosenPos = candidate.immutable();
                chosenWater = true;
                break;
            }
        }

        PlayerLightRecord prev = ACTIVE_PLAYER_LIGHTS.get(player.getUUID());
        if (chosenPos == null) {
            if (prev != null) {
                clearLightBlockAt(server, prev);
                ACTIVE_PLAYER_LIGHTS.remove(player.getUUID());
            }
            return;
        }

        if (prev != null && (!prev.dimension.equals(level.dimension()) || !prev.pos.equals(chosenPos))) {
            clearLightBlockAt(server, prev);
        }

        BlockState current = level.getBlockState(chosenPos);
        if (!current.is(Blocks.LIGHT) || current.getValue(LightBlock.LEVEL) != 15) {
            BlockState lightState = Blocks.LIGHT.defaultBlockState()
                    .setValue(LightBlock.LEVEL, 15)
                    .setValue(BlockStateProperties.WATERLOGGED, chosenWater);
            level.setBlock(chosenPos, lightState, 2);
        }
        ACTIVE_PLAYER_LIGHTS.put(player.getUUID(), new PlayerLightRecord(level.dimension(), chosenPos, chosenWater));
    }

    private static void removePlayerSacredLight(MinecraftServer server, UUID playerUuid) {
        PlayerLightRecord prev = ACTIVE_PLAYER_LIGHTS.remove(playerUuid);
        if (prev != null) {
            clearLightBlockAt(server, prev);
        }
    }

    private static void clearLightBlockAt(MinecraftServer server, PlayerLightRecord rec) {
        if (rec == null) {
            return;
        }
        ServerLevel targetLevel = server.getLevel(rec.dimension);
        if (targetLevel != null && targetLevel.isLoaded(rec.pos)) {
            BlockState state = targetLevel.getBlockState(rec.pos);
            if (state.is(Blocks.LIGHT)) {
                targetLevel.setBlock(
                        rec.pos,
                        rec.waterlogged ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(),
                        2
                );
            }
        }
    }

    /**
     * 確保「簽訂 7 天使契約 + 持有神諭」的玩家無條件擁有神聖束縛器。
     */
    public static void ensureSacredBinderIfSevenContracted(ServerLevel level, Player player) {
        if (countContractedDistinctVariants(level, player) < 7) {
            return;
        }
        if (playerHasSacredBinder(player)) {
            return;
        }
        ItemStack binder = new ItemStack(AngelPorcelainFlyMod.SACRED_BINDER.get());
        if (!player.getInventory().add(binder)) {
            player.drop(binder, false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.5F);
        player.displayClientMessage(
                Component.translatable("message.angelporcelainfly.sacred_binder_granted")
                        .withStyle(ChatFormatting.GOLD),
                true
        );
    }

    public static int countContractedDistinctVariants(ServerLevel level, Player player) {
        Set<AngelVariant> variants = EnumSet.noneOf(AngelVariant.class);
        for (var entity : level.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel
                    && angel.isAlive()
                    && player.getUUID().equals(angel.getContractOwnerUuid())) {
                variants.add(angel.getAngelVariant());
            }
        }
        return variants.size();
    }

    private static boolean playerHasSacredBinder(Player player) {
        var binderItem = AngelPorcelainFlyMod.SACRED_BINDER.get();
        if (player.getMainHandItem().is(binderItem) || player.getOffhandItem().is(binderItem)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(binderItem)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 確保處於 77 格神聖領域內的敵對生物，其遠程投射物、爆炸與特殊攻擊傷害同樣減半（近戰已透過屬性減半，不重複疊加）。
     */
    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        if (!isHostileCreature(attacker)) {
            return;
        }

        long until = attacker.getPersistentData().getLong(TAG_SACRED_AWE_UNTIL);
        if (until < level.getGameTime()) {
            return;
        }

        AttributeInstance attackAttr = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
        boolean alreadyHalvedByMeleeAttr = (event.getSource().getDirectEntity() == attacker)
                && attackAttr != null
                && attackAttr.hasModifier(SACRED_AWE_ATTACK_ID);

        if (!alreadyHalvedByMeleeAttr) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }

    private static void processLevelChoirs(ServerLevel level) {
        List<AngelPorcelainFlyEntity> angels = new ArrayList<>();
        List<LivingEntity> allHostiles = new ArrayList<>();

        for (var entity : level.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel && angel.isAlive()) {
                angels.add(angel);
            } else if (entity instanceof LivingEntity living && living.isAlive() && isHostileCreature(living)) {
                allHostiles.add(living);
            }
        }

        if (angels.size() < 4) {
            for (AngelPorcelainFlyEntity angel : angels) {
                angel.setInSacredChoir(false);
                angel.setInSevenChoir(false);
            }
            for (LivingEntity hostile : allHostiles) {
                clearSacredAweDebuff(hostile);
            }
            return;
        }

        Map<LivingEntity, Integer> blessedTargets = new HashMap<>();
        List<AngelPorcelainFlyEntity> sevenChoirAngels = new ArrayList<>();

        for (int i = 0; i < angels.size(); i++) {
            AngelPorcelainFlyEntity centerAngel = angels.get(i);
            List<AngelPorcelainFlyEntity> nearbyAngels = new ArrayList<>();
            Set<AngelVariant> distinctVariants = EnumSet.noneOf(AngelVariant.class);

            for (int j = 0; j < angels.size(); j++) {
                AngelPorcelainFlyEntity other = angels.get(j);
                if (centerAngel.distanceToSqr(other) <= CHOIR_RADIUS_SQR) {
                    nearbyAngels.add(other);
                    distinctVariants.add(other.getAngelVariant());
                }
            }

            boolean choirActive = nearbyAngels.size() >= 4;
            boolean sevenChoirActive = distinctVariants.size() >= 7;

            centerAngel.setInSacredChoir(choirActive);
            centerAngel.setInSevenChoir(sevenChoirActive);

            if (sevenChoirActive) {
                sevenChoirAngels.add(centerAngel);
            }

            if (choirActive) {
                AABB searchBox = centerAngel.getBoundingBox().inflate(CHOIR_RADIUS);
                List<LivingEntity> candidates = level.getEntitiesOfClass(
                        LivingEntity.class,
                        searchBox,
                        target -> target.isAlive()
                                && !(target instanceof AngelPorcelainFlyEntity)
                                && isPlayerOrFriendly(target)
                                && centerAngel.distanceToSqr(target) <= CHOIR_RADIUS_SQR
                );

                for (LivingEntity target : candidates) {
                    int amplifier;
                    if (sevenChoirActive) {
                        if (target instanceof Player player) {
                            amplifier = OracleScrollItem.isHoldingOracleScroll(player) ? 6 : 3;
                        } else {
                            amplifier = 1;
                        }
                    } else {
                        if (target instanceof Player player && OracleScrollItem.isHoldingOracleScroll(player)) {
                            amplifier = 6;
                        } else {
                            amplifier = (distinctVariants.size() >= 4) ? 1 : 0;
                        }
                    }
                    blessedTargets.merge(target, amplifier, Math::max);
                }
            }
        }

        for (Map.Entry<LivingEntity, Integer> entry : blessedTargets.entrySet()) {
            LivingEntity target = entry.getKey();
            int amplifier = entry.getValue();
            target.addEffect(new MobEffectInstance(
                    AngelPorcelainFlyMod.SACRED_LIGHT_EFFECT,
                    100,
                    amplifier,
                    true,
                    true,
                    true
            ));
        }

        // 當存在 7777 血量共鳴天使時，處理 77 格內所有敵對生物的「恐懼逃離（BOSS 除外）」與「防禦/攻擊減半」
        long gameTime = level.getGameTime();
        for (LivingEntity hostile : allHostiles) {
            AngelPorcelainFlyEntity nearestSanctuaryAngel = null;
            double nearestDistSqr = CHOIR_RADIUS_SQR;

            for (AngelPorcelainFlyEntity angel : sevenChoirAngels) {
                double dSqr = angel.distanceToSqr(hostile);
                if (dSqr <= nearestDistSqr) {
                    nearestDistSqr = dSqr;
                    nearestSanctuaryAngel = angel;
                }
            }

            if (nearestSanctuaryAngel != null) {
                // 1. 77 格內自動防禦減半、攻擊傷害減半（所有敵對生物）
                applySacredAweDebuff(hostile, gameTime);

                // 2. 任何敵對生物在 77 格內會產生恐懼而離開 77 範圍（只有 BOSS 級的不懼怕）
                if (!isBossEntity(hostile) && hostile instanceof Mob hostileMob) {
                    applySacredFearFlee(level, hostileMob, nearestSanctuaryAngel.position());
                }
            } else {
                clearSacredAweDebuff(hostile);
            }
        }
    }

    private static void applySacredAweDebuff(LivingEntity hostile, long gameTime) {
        hostile.getPersistentData().putLong(TAG_SACRED_AWE_UNTIL, gameTime + 35L);

        AttributeInstance armorAttr = hostile.getAttribute(Attributes.ARMOR);
        if (armorAttr != null && !armorAttr.hasModifier(SACRED_AWE_ARMOR_ID)) {
            armorAttr.addTransientModifier(new AttributeModifier(
                    SACRED_AWE_ARMOR_ID,
                    -0.5D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }

        AttributeInstance toughnessAttr = hostile.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughnessAttr != null && !toughnessAttr.hasModifier(SACRED_AWE_TOUGHNESS_ID)) {
            toughnessAttr.addTransientModifier(new AttributeModifier(
                    SACRED_AWE_TOUGHNESS_ID,
                    -0.5D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }

        AttributeInstance attackAttr = hostile.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null && !attackAttr.hasModifier(SACRED_AWE_ATTACK_ID)) {
            attackAttr.addTransientModifier(new AttributeModifier(
                    SACRED_AWE_ATTACK_ID,
                    -0.5D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void clearSacredAweDebuff(LivingEntity hostile) {
        if (hostile.getPersistentData().contains(TAG_SACRED_AWE_UNTIL)) {
            hostile.getPersistentData().remove(TAG_SACRED_AWE_UNTIL);
        }

        AttributeInstance armorAttr = hostile.getAttribute(Attributes.ARMOR);
        if (armorAttr != null && armorAttr.hasModifier(SACRED_AWE_ARMOR_ID)) {
            armorAttr.removeModifier(SACRED_AWE_ARMOR_ID);
        }

        AttributeInstance toughnessAttr = hostile.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughnessAttr != null && toughnessAttr.hasModifier(SACRED_AWE_TOUGHNESS_ID)) {
            toughnessAttr.removeModifier(SACRED_AWE_TOUGHNESS_ID);
        }

        AttributeInstance attackAttr = hostile.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null && attackAttr.hasModifier(SACRED_AWE_ATTACK_ID)) {
            attackAttr.removeModifier(SACRED_AWE_ATTACK_ID);
        }
    }

    private static void applySacredFearFlee(ServerLevel level, Mob mob, Vec3 angelPos) {
        // 恐懼狀態下解除所有攻擊目標與仇恨
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setLastHurtByPlayer(null);

        Vec3 mobPos = mob.position();
        Vec3 away = new Vec3(mobPos.x - angelPos.x, 0.0D, mobPos.z - angelPos.z);
        if (away.lengthSqr() < 1.0E-4D) {
            double angle = mob.getRandom().nextDouble() * Math.PI * 2.0D;
            away = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        } else {
            away = away.normalize();
        }

        // 尋找遠離天使的逃離路徑，使其退出 77 格範圍
        Vec3 fleeTarget = null;
        if (mob instanceof net.minecraft.world.entity.PathfinderMob pathfinder) {
            fleeTarget = DefaultRandomPos.getPosAway(pathfinder, 16, 7, angelPos);
        }

        if (fleeTarget == null) {
            double stepX = mobPos.x + away.x * 16.0D;
            double stepZ = mobPos.z + away.z * 16.0D;
            BlockPos surface = level.getHeightmapPos(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(stepX, mobPos.y, stepZ)
            );
            fleeTarget = new Vec3(stepX, surface.getY(), stepZ);
        }

        mob.getNavigation().moveTo(fleeTarget.x, fleeTarget.y, fleeTarget.z, 1.55D);

        // 若敵怪速度過慢或無地面尋路（例如飛行怪），輔以向外神聖威懾推力
        Vec3 vel = mob.getDeltaMovement();
        double outwardSpeed = vel.x * away.x + vel.z * away.z;
        if (outwardSpeed < 0.16D) {
            mob.setDeltaMovement(vel.add(away.x * 0.14D, 0.0D, away.z * 0.14D));
        }

        if (mob.getRandom().nextInt(3) == 0) {
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    mob.getX(),
                    mob.getY() + mob.getBbHeight() + 0.25D,
                    mob.getZ(),
                    1, 0.2D, 0.1D, 0.2D, 0.01D
            );
        }
    }

    public static boolean isHostileCreature(LivingEntity entity) {
        return entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
    }

    public static boolean isBossEntity(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES)
                || entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Warden
                || entity instanceof ElderGuardian;
    }

    private static boolean isPlayerOrFriendly(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !player.isSpectator();
        }
        if (entity instanceof Mob mob) {
            return !(mob instanceof Enemy);
        }
        return false;
    }
}

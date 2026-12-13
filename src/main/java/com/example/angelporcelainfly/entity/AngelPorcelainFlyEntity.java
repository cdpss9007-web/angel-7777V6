package com.example.angelporcelainfly.entity;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.block.entity.SacredLightCloudBlockEntity;
import com.example.angelporcelainfly.event.SacredLightChoirManager;
import com.example.angelporcelainfly.item.OracleScrollItem;
import com.example.angelporcelainfly.item.SacredLightCloudItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AngelPorcelainFlyEntity extends PathfinderMob implements FlyingAnimal {

    public static final double CLOUD_MAX_DISTANCE = 16.0D;
    public static final double CLOUD_WANDER_RADIUS = 13.0D;
    public static final int SPARE_CLOUD_SEARCH_RADIUS = 48;

    private static final ResourceLocation SEVEN_CHOIR_HEALTH_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "seven_angel_choir_health");

    private static final EntityDataAccessor<Boolean> STATUE_MODE =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> ANGEL_VARIANT =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Optional<BlockPos>> BOUND_CLOUD_POS =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private static final EntityDataAccessor<Boolean> IN_SACRED_CHOIR =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> IN_SEVEN_CHOIR =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> HANDS_RAISED =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Optional<UUID>> CONTRACT_OWNER_UUID =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final DustColorTransitionOptions BACK_HALO_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.92F),
                    new Vector3f(0.95F, 0.80F, 0.38F),
                    0.95F
            );

    private static final DustColorTransitionOptions FLOATING_MOTE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.94F),
                    new Vector3f(0.92F, 0.74F, 0.34F),
                    0.68F
            );

    private float flightTilt = 0.0F;
    private float prevFlightTilt = 0.0F;
    private float wingFlapPhase = 0.0F;
    private float prevWingFlapPhase = 0.0F;
    private float raiseHandsProgress = 0.0F;
    private float prevRaiseHandsProgress = 0.0F;

    private static final float[][] LYRE_ARPEGGIO_PITCHES = new float[][]{
            {1.0000F, 1.2599F, 1.4983F, 2.0000F}, // C5 - E5 - G5 - C6 聖潔大和弦
            {1.1225F, 1.4142F, 1.6818F, 2.0000F}, // D5 - F#5 - A5 - C6 晨曦琶音
            {1.4983F, 1.3348F, 1.1892F, 1.0000F}  // G5 - F5 - D#5 - C5 柔婉落音
    };
    private static final int[] CELESTIAL_HORN_VARIANTS = new int[]{0, 1, 4, 7};

    private int cloudSearchCooldown = 0;
    private int handToggleTimer = 60;
    private int instrumentSoundCooldown = 140;
    private int lyreArpeggioRemaining = 0;
    private int lyreArpeggioDelay = 0;
    private int lyrePhraseIndex = 0;

    public AngelPorcelainFlyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.instrumentSoundCooldown = 100 + this.random.nextInt(180);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.FLYING_SPEED, 0.45D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATUE_MODE, false);
        builder.define(ANGEL_VARIANT, AngelVariant.LYRE.getId());
        builder.define(BOUND_CLOUD_POS, Optional.empty());
        builder.define(IN_SACRED_CHOIR, false);
        builder.define(IN_SEVEN_CHOIR, false);
        builder.define(HANDS_RAISED, false);
        builder.define(CONTRACT_OWNER_UUID, Optional.empty());
    }

    public boolean isStatueMode() {
        return this.entityData.get(STATUE_MODE);
    }

    public void setStatueMode(boolean statueMode) {
        this.entityData.set(STATUE_MODE, statueMode);
        this.setNoAi(statueMode);
        if (statueMode) {
            this.setDeltaMovement(Vec3.ZERO);
            this.flightTilt = 0.0F;
            this.prevFlightTilt = 0.0F;
        } else {
            this.setNoGravity(true);
        }
    }

    public AngelVariant getAngelVariant() {
        return AngelVariant.byId(this.entityData.get(ANGEL_VARIANT));
    }

    public void setAngelVariant(AngelVariant variant) {
        this.entityData.set(ANGEL_VARIANT, variant.getId());
    }

    public boolean isInSacredChoir() {
        return this.entityData.get(IN_SACRED_CHOIR);
    }

    public void setInSacredChoir(boolean inChoir) {
        this.entityData.set(IN_SACRED_CHOIR, inChoir);
    }

    public boolean isInSevenChoir() {
        return this.entityData.get(IN_SEVEN_CHOIR);
    }

    public void setInSevenChoir(boolean inSevenChoir) {
        boolean prev = this.entityData.get(IN_SEVEN_CHOIR);
        this.entityData.set(IN_SEVEN_CHOIR, inSevenChoir);
        if (!this.level().isClientSide && prev != inSevenChoir) {
            this.updateSevenChoirHealthBoost(inSevenChoir);
        }
        if (!inSevenChoir && !this.level().isClientSide) {
            this.setHandsRaised(false);
        }
    }

    private void updateSevenChoirHealthBoost(boolean active) {
        AttributeInstance maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr == null) {
            return;
        }
        if (active) {
            if (!maxHealthAttr.hasModifier(SEVEN_CHOIR_HEALTH_MODIFIER_ID)) {
                // 基礎 24 + 7753 = 7777 血量
                maxHealthAttr.addTransientModifier(new AttributeModifier(
                        SEVEN_CHOIR_HEALTH_MODIFIER_ID,
                        7753.0D,
                        AttributeModifier.Operation.ADD_VALUE
                ));
            }
            this.setHealth(this.getMaxHealth()); // 7777.0F
        } else {
            if (maxHealthAttr.hasModifier(SEVEN_CHOIR_HEALTH_MODIFIER_ID)) {
                maxHealthAttr.removeModifier(SEVEN_CHOIR_HEALTH_MODIFIER_ID);
            }
            if (this.getHealth() > this.getMaxHealth()) {
                this.setHealth(this.getMaxHealth());
            }
        }
    }

    public boolean isHandsRaised() {
        return this.entityData.get(HANDS_RAISED);
    }

    public void setHandsRaised(boolean raised) {
        this.entityData.set(HANDS_RAISED, raised);
    }

    public float getRaiseHandsProgress(float partialTick) {
        return Mth.lerp(partialTick, this.prevRaiseHandsProgress, this.raiseHandsProgress);
    }

    public boolean hasContractOwner() {
        return this.entityData.get(CONTRACT_OWNER_UUID).isPresent();
    }

    @Nullable
    public UUID getContractOwnerUuid() {
        return this.entityData.get(CONTRACT_OWNER_UUID).orElse(null);
    }

    public void setContractOwnerUuid(@Nullable UUID uuid) {
        this.entityData.set(CONTRACT_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public void signContractWith(Player player) {
        this.setContractOwnerUuid(player.getUUID());
        if (this.isStatueMode()) {
            this.setStatueMode(false);
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            SacredLightCloudBlockEntity.spawnBindLinkParticles(
                    serverLevel,
                    this.position().add(0.0D, 0.9D, 0.0D),
                    player.position().add(0.0D, 1.1D, 0.0D)
            );
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    18, 0.45D, 0.55D, 0.45D, 0.03D
            );
        }
    }

    public void clearContract() {
        this.setContractOwnerUuid(null);
        if (this.level() instanceof ServerLevel serverLevel && this.hasBoundCloud()) {
            this.dissolveAndReturnToBoundCloud(serverLevel);
        }
    }

    /**
     * 原地化為白金光芒消散，並瞬移回歸至所綁定的聖潔之光白雲朵上方，避免遠離雲朵或解除綁定時卡在半空。
     */
    public void dissolveAndReturnToBoundCloud(ServerLevel serverLevel) {
        BlockPos cloudPos = this.getBoundCloudPos();
        if (cloudPos == null) {
            return;
        }
        Vec3 oldPos = this.position();
        Vec3 cloudCenter = Vec3.atCenterOf(cloudPos);
        double targetY = cloudCenter.y + 1.2D;

        serverLevel.sendParticles(ParticleTypes.END_ROD, oldPos.x, oldPos.y + 0.9D, oldPos.z, 24, 0.35D, 0.55D, 0.35D, 0.04D);
        serverLevel.sendParticles(BACK_HALO_PARTICLE, oldPos.x, oldPos.y + 0.9D, oldPos.z, 20, 0.40D, 0.50D, 0.40D, 0.02D);
        serverLevel.playSound(null, BlockPos.containing(oldPos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.95F, 1.45F);

        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.teleportTo(cloudCenter.x, targetY, cloudCenter.z);

        serverLevel.sendParticles(ParticleTypes.END_ROD, cloudCenter.x, targetY, cloudCenter.z, 24, 0.35D, 0.45D, 0.35D, 0.03D);
        serverLevel.sendParticles(BACK_HALO_PARTICLE, cloudCenter.x, targetY, cloudCenter.z, 20, 0.40D, 0.40D, 0.40D, 0.02D);
        serverLevel.playSound(null, cloudPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.95F, 1.25F);
    }

    @Nullable
    public ServerPlayer getActiveGuardingOwner(ServerLevel serverLevel) {
        UUID ownerUuid = this.getContractOwnerUuid();
        if (ownerUuid == null || serverLevel.getServer() == null) {
            return null;
        }
        ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
        if (owner == null || !owner.isAlive() || owner.isSpectator()) {
            return null;
        }
        if (owner.level() != serverLevel) {
            return null;
        }
        // 必須仍持有神諭卷軸，脫下神諭卷軸即暫時脫離跟隨並化光回歸綁定的雲朵
        if (!OracleScrollItem.isHoldingOracleScroll(owner)) {
            return null;
        }
        return owner;
    }

    public boolean hasBoundCloud() {
        return this.entityData.get(BOUND_CLOUD_POS).isPresent();
    }

    @Nullable
    public BlockPos getBoundCloudPos() {
        return this.entityData.get(BOUND_CLOUD_POS).orElse(null);
    }

    public void bindToCloud(BlockPos pos) {
        this.entityData.set(BOUND_CLOUD_POS, Optional.of(pos.immutable()));
    }

    public void clearBoundCloud() {
        this.entityData.set(BOUND_CLOUD_POS, Optional.empty());
    }

    public void onBoundCloudRemoved(@Nullable BlockPos removedPos) {
        this.clearBoundCloud();
        if (!this.level().isClientSide) {
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 0.75F);
            this.searchAndBindSpareCloud(removedPos);
        }
    }

    public boolean searchAndBindSpareCloud() {
        return searchAndBindSpareCloud(null);
    }

    public boolean searchAndBindSpareCloud(@Nullable BlockPos excludedPos) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (this.hasBoundCloud()) {
            return true;
        }

        BlockPos origin = this.blockPosition();
        BlockPos bestPos = null;
        double bestDistSqr = Double.MAX_VALUE;
        Vec3 myPos = this.position();

        int r = SPARE_CLOUD_SEARCH_RADIUS;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -24; dy <= 24; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (excludedPos != null && cursor.equals(excludedPos)) {
                        continue;
                    }
                    if (!serverLevel.isLoaded(cursor)) {
                        continue;
                    }
                    if (!serverLevel.getBlockState(cursor).is(AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD.get())) {
                        continue;
                    }
                    if (serverLevel.getBlockEntity(cursor) instanceof SacredLightCloudBlockEntity cloudBE) {
                        if (!cloudBE.hasBoundAngel()) {
                            double distSqr = myPos.distanceToSqr(Vec3.atCenterOf(cursor));
                            if (distSqr < bestDistSqr) {
                                bestDistSqr = distSqr;
                                bestPos = cursor.immutable();
                            }
                        }
                    }
                }
            }
        }

        if (bestPos != null && serverLevel.getBlockEntity(bestPos) instanceof SacredLightCloudBlockEntity targetCloud) {
            targetCloud.setBoundAngelUuid(this.getUUID());
            this.bindToCloud(bestPos);
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, 1.25F);
            SacredLightCloudBlockEntity.spawnBindLinkParticles(
                    serverLevel,
                    Vec3.atCenterOf(bestPos),
                    this.position().add(0.0D, 0.9D, 0.0D)
            );
            return true;
        }

        return false;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GuardianOrbitOwnerGoal(this));
        this.goalSelector.addGoal(2, new CloudTetheredFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new FreeAngelFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F) {
            @Override
            public boolean canUse() {
                return !AngelPorcelainFlyEntity.this.hasContractOwner() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !AngelPorcelainFlyEntity.this.hasContractOwner() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !AngelPorcelainFlyEntity.this.hasContractOwner() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !AngelPorcelainFlyEntity.this.hasContractOwner() && super.canContinueToUse();
            }
        });
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return super.mobInteract(player, hand);
        }

        ItemStack held = player.getItemInHand(hand);

        // 持有神諭卷軸點擊天使：簽下或解除神諭契約
        if (held.getItem() instanceof OracleScrollItem) {
            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
                if (player.isShiftKeyDown()) {
                    if (player.getUUID().equals(this.getContractOwnerUuid())) {
                        this.clearContract();
                        this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 0.8F);
                        player.displayClientMessage(
                                Component.translatable("message.angelporcelainfly.oracle_released",
                                        Component.translatable(this.getAngelVariant().getTranslationKey()))
                                        .withStyle(ChatFormatting.GRAY),
                                true
                        );
                    }
                } else {
                    this.handleOracleContractSign(serverLevel, player);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (held.getItem() instanceof SacredLightCloudItem) {
            if (!this.level().isClientSide && !this.hasBoundCloud()) {
                if (this.searchAndBindSpareCloud()) {
                    return InteractionResult.SUCCESS;
                }
            }
        }

        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                boolean next = !this.isStatueMode();
                this.setStatueMode(next);
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, next ? 0.85F : 1.2F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private void handleOracleContractSign(ServerLevel serverLevel, Player player) {
        AngelVariant myVariant = this.getAngelVariant();
        int distinctCount = 0;

        for (var entity : serverLevel.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity other
                    && other.isAlive()
                    && player.getUUID().equals(other.getContractOwnerUuid())) {
                if (other == this) {
                    continue;
                }
                if (other.getAngelVariant() == myVariant) {
                    // 同一器具類型替換為新簽約的這一位天使，舊天使化光回歸其雲朵
                    other.clearContract();
                } else {
                    distinctCount++;
                }
            }
        }

        this.signContractWith(player);
        int totalNow = Math.min(7, distinctCount + 1);
        this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.35F);
        player.displayClientMessage(
                Component.translatable("message.angelporcelainfly.oracle_signed",
                        Component.translatable(myVariant.getTranslationKey()),
                        totalNow)
                        .withStyle(ChatFormatting.GOLD),
                true
        );
        if (totalNow >= 7) {
            SacredLightChoirManager.ensureSacredBinderIfSevenContracted(serverLevel, player);
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.prevFlightTilt = this.flightTilt;
        this.prevWingFlapPhase = this.wingFlapPhase;
        this.prevRaiseHandsProgress = this.raiseHandsProgress;

        float targetRaise = (this.getAngelVariant() == AngelVariant.EMPTY_HAND && this.isHandsRaised()) ? 1.0F : 0.0F;
        this.raiseHandsProgress = Mth.lerp(0.12F, this.raiseHandsProgress, targetRaise);

        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            // 當天使血量提升至 7777（七天使共鳴）時，每秒自動回血 777
            if (this.isAlive() && this.isInSevenChoir() && this.tickCount % 20 == 0) {
                if (this.getHealth() < this.getMaxHealth()) {
                    this.heal(777.0F);
                    serverLevel.sendParticles(
                            ParticleTypes.END_ROD,
                            this.getX(), this.getY() + 1.0D, this.getZ(),
                            6, 0.35D, 0.45D, 0.35D, 0.015D
                    );
                }
            }
            this.tickEmptyHandSkywardSchedule(serverLevel);
            this.tickInstrumentSounds(serverLevel);
            this.tickGuardianAndCloudTether(serverLevel);
        }

        if (this.isStatueMode()) {
            this.flightTilt = 0.0F;
            return;
        }

        Vec3 delta = this.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float targetTilt = (float) Mth.clamp(horizontalSpeed * 2.2D, 0.0D, 0.32D);
        if (this.isFlying()) {
            targetTilt = Math.max(targetTilt, 0.10F);
        }
        this.flightTilt = Mth.lerp(0.15F, this.flightTilt, targetTilt);

        float speedFactor = Mth.clamp(this.flightTilt / 0.30F, 0.0F, 1.0F);
        float flapSpeed = Mth.lerp(speedFactor, 0.24F, 0.46F);
        this.wingFlapPhase += flapSpeed;

        if (this.level().isClientSide) {
            this.spawnFloatingPlatinumParticles(horizontalSpeed);
        }
    }

    private void tickInstrumentSounds(ServerLevel serverLevel) {
        if (!this.isAlive() || this.isStatueMode()) {
            this.lyreArpeggioRemaining = 0;
            return;
        }

        AngelVariant variant = this.getAngelVariant();
        if (variant == AngelVariant.LYRE) {
            // 若正在撥奏豎琴琶音，依序彈出清澈的四音階聖琴和弦
            if (this.lyreArpeggioRemaining > 0) {
                if (--this.lyreArpeggioDelay <= 0) {
                    int noteIdx = 4 - this.lyreArpeggioRemaining;
                    float[] phrase = LYRE_ARPEGGIO_PITCHES[this.lyrePhraseIndex % LYRE_ARPEGGIO_PITCHES.length];
                    float pitch = phrase[Mth.clamp(noteIdx, 0, phrase.length - 1)];

                    serverLevel.playSound(
                            null,
                            this.blockPosition(),
                            SoundEvents.NOTE_BLOCK_HARP.value(),
                            SoundSource.NEUTRAL,
                            0.62F,
                            pitch
                    );
                    serverLevel.sendParticles(
                            ParticleTypes.END_ROD,
                            this.getX(),
                            this.getY() + 0.95D,
                            this.getZ(),
                            2, 0.22D, 0.22D, 0.22D, 0.015D
                    );

                    this.lyreArpeggioRemaining--;
                    this.lyreArpeggioDelay = 4;
                }
                return;
            }

            if (--this.instrumentSoundCooldown <= 0) {
                this.lyrePhraseIndex = this.random.nextInt(LYRE_ARPEGGIO_PITCHES.length);
                this.lyreArpeggioRemaining = 4;
                this.lyreArpeggioDelay = 0;
                this.instrumentSoundCooldown = 220 + this.random.nextInt(260); // 約每 11~24 秒撥奏一次豎琴
            }
        } else if (variant == AngelVariant.HORN) {
            if (--this.instrumentSoundCooldown <= 0) {
                int hornChoice = CELESTIAL_HORN_VARIANTS[this.random.nextInt(CELESTIAL_HORN_VARIANTS.length)];
                float pitch = 1.08F + this.random.nextFloat() * 0.10F;
                serverLevel.playSound(
                        null,
                        this.blockPosition(),
                        SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(hornChoice).value(),
                        SoundSource.NEUTRAL,
                        0.52F,
                        pitch
                );
                serverLevel.playSound(
                        null,
                        this.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.NEUTRAL,
                        0.38F,
                        1.42F
                );
                serverLevel.sendParticles(
                        ParticleTypes.END_ROD,
                        this.getX(),
                        this.getY() + 1.15D,
                        this.getZ(),
                        10, 0.35D, 0.30D, 0.35D, 0.03D
                );
                this.instrumentSoundCooldown = 260 + this.random.nextInt(300); // 約每 13~28 秒吹響一次號角
            }
        }
    }

    private void tickEmptyHandSkywardSchedule(ServerLevel serverLevel) {
        if (this.getAngelVariant() != AngelVariant.EMPTY_HAND) {
            return;
        }
        if (!this.isInSevenChoir() || this.isStatueMode()) {
            if (this.isHandsRaised()) {
                this.setHandsRaised(false);
            }
            return;
        }

        if (--this.handToggleTimer <= 0) {
            boolean nextRaised = !this.isHandsRaised();
            this.setHandsRaised(nextRaised);
            // 不定時段舉起與放下（舉起約 5~9 秒，間隔約 4~8 秒）
            this.handToggleTimer = nextRaised
                    ? (100 + this.random.nextInt(80))
                    : (80 + this.random.nextInt(80));
            if (nextRaised) {
                // 張開雙手時播放莊嚴神聖和弦音效
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.95F, 1.55F);
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.15F, 1.45F);
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1.10F, 1.78F);
            }
        }

        // 張開雙手期間，每秒自動為周圍 20 格內友善生物回血、對敵對生物扣血並持續共鳴神聖聖音
        if (this.isHandsRaised() && this.tickCount % 20 == 0) {
            float chimePitch = (this.tickCount % 40 == 0) ? 1.42F : 1.68F;
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.85F, chimePitch);

            AABB blessingArea = this.getBoundingBox().inflate(20.0D);
            List<LivingEntity> nearbyEntities = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    blessingArea,
                    entity -> entity.isAlive() && entity != this && this.distanceToSqr(entity) <= 400.0D
            );

            for (LivingEntity target : nearbyEntities) {
                if (SacredLightChoirManager.isHostileCreature(target)) {
                    // 敵對生物自動扣血（6 點神聖淨化傷害）
                    target.hurt(this.damageSources().magic(), 6.0F);
                    SacredLightCloudBlockEntity.spawnBindLinkParticles(
                            serverLevel,
                            this.position().add(0.0D, 1.35D, 0.0D),
                            target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D)
                    );
                } else if (isFriendlyRecipient(target)) {
                    // 友善生物與玩家自動回血（4 點生命值）
                    if (target.getHealth() < target.getMaxHealth()) {
                        target.heal(4.0F);
                        serverLevel.sendParticles(
                                ParticleTypes.HEART,
                                target.getX(),
                                target.getY() + target.getBbHeight() + 0.25D,
                                target.getZ(),
                                2, 0.25D, 0.15D, 0.25D, 0.02D
                        );
                        serverLevel.sendParticles(
                                ParticleTypes.END_ROD,
                                target.getX(),
                                target.getY() + target.getBbHeight() * 0.6D,
                                target.getZ(),
                                4, 0.30D, 0.35D, 0.30D, 0.015D
                        );
                    }
                }
            }
        }
    }

    private static boolean isFriendlyRecipient(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !player.isSpectator();
        }
        if (entity instanceof Mob mob) {
            return !(mob instanceof Enemy);
        }
        return false;
    }

    private void tickGuardianAndCloudTether(ServerLevel serverLevel) {
        // 1. 優先檢查是否正在守護持有神諭卷軸的契約主人：以玩家為中心、頭上 1~2 格高度整齊圓環繞行
        ServerPlayer activeOwner = this.getActiveGuardingOwner(serverLevel);
        if (activeOwner != null) {
            if (this.isStatueMode()) {
                this.setStatueMode(false);
            }
            this.getNavigation().stop();

            Vec3 guardTarget = this.computeGuardianSlotPos(serverLevel, activeOwner);
            double distToTarget = this.position().distanceTo(guardTarget);

            if (distToTarget > 24.0D) {
                Vec3 oldPos = this.position();
                serverLevel.sendParticles(ParticleTypes.END_ROD, oldPos.x, oldPos.y + 0.9D, oldPos.z, 12, 0.3D, 0.4D, 0.3D, 0.02D);
                this.teleportTo(guardTarget.x, guardTarget.y, guardTarget.z);
                this.setDeltaMovement(Vec3.ZERO);
                serverLevel.sendParticles(ParticleTypes.END_ROD, guardTarget.x, guardTarget.y + 0.9D, guardTarget.z, 12, 0.3D, 0.4D, 0.3D, 0.02D);
            } else {
                Vec3 toTarget = guardTarget.subtract(this.position());
                double dist = toTarget.length();
                Vec3 desiredVel = dist > 0.005D
                        ? toTarget.scale(Math.min(0.55D, dist * 0.38D) / dist)
                        : Vec3.ZERO;
                Vec3 ownerVel = activeOwner.getDeltaMovement();
                desiredVel = desiredVel.add(ownerVel.x * 0.70D, ownerVel.y * 0.55D, ownerVel.z * 0.70D);
                this.setDeltaMovement(this.getDeltaMovement().lerp(desiredVel, 0.48D));
            }

            // 面向玩家中心，使背後 64 道白金光輪朝外形成神聖光冠、七件聖器面向主人
            double dx = activeOwner.getX() - this.getX();
            double dz = activeOwner.getZ() - this.getZ();
            float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            this.setYRot(targetYaw);
            this.yBodyRot = targetYaw;
            this.yHeadRot = targetYaw;

            // 守候主人時，每 40 ticks 淨化驅散靠近主人 9 格內的敵對怪物
            if (this.tickCount % 40 == 0) {
                AABB guardBox = activeOwner.getBoundingBox().inflate(9.0D);
                List<Monster> hostiles = serverLevel.getEntitiesOfClass(Monster.class, guardBox, Monster::isAlive);
                if (!hostiles.isEmpty()) {
                    Monster nearest = hostiles.get(0);
                    nearest.hurt(this.damageSources().magic(), 4.0F);
                    SacredLightCloudBlockEntity.spawnBindLinkParticles(
                            serverLevel,
                            this.position().add(0.0D, 0.9D, 0.0D),
                            nearest.position().add(0.0D, nearest.getBbHeight() * 0.5D, 0.0D)
                    );
                }
            }
            return;
        }

        // 2. 若未持有神諭卷軸（已脫下神諭卷軸、解除契約或無契約），執行白雲朵綁定與化光瞬移回歸機制
        BlockPos cloudPos = this.getBoundCloudPos();
        if (cloudPos != null) {
            if (serverLevel.isLoaded(cloudPos)) {
                boolean cloudExists = serverLevel.getBlockState(cloudPos).is(AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD.get());
                if (!cloudExists) {
                    this.onBoundCloudRemoved(cloudPos);
                    return;
                }
                if (serverLevel.getBlockEntity(cloudPos) instanceof SacredLightCloudBlockEntity cloudBE) {
                    if (!cloudBE.hasBoundAngel()) {
                        cloudBE.setBoundAngelUuid(this.getUUID());
                    } else if (!this.getUUID().equals(cloudBE.getBoundAngelUuid())) {
                        this.clearBoundCloud();
                        this.searchAndBindSpareCloud(cloudPos);
                        return;
                    }
                }
            }

            Vec3 cloudCenter = Vec3.atCenterOf(cloudPos);
            double dist = this.position().distanceTo(cloudCenter);

            if (dist > CLOUD_MAX_DISTANCE) {
                // 只要超出綁定雲朵 16 格領域外（例如剛脫下神諭卷軸或解除契約），立即化為白金光芒瞬移回雲朵上方
                this.dissolveAndReturnToBoundCloud(serverLevel);
            } else if (dist > 13.5D && !this.isStatueMode()) {
                this.getNavigation().moveTo(cloudCenter.x, cloudCenter.y + 1.2D, cloudCenter.z, 1.15D);
            }
        } else {
            if (++this.cloudSearchCooldown >= 25) {
                this.cloudSearchCooldown = 0;
                this.searchAndBindSpareCloud();
            }
        }
    }

    /**
     * 計算契約天使在玩家頭頂上方 1~2 格高度的整齊圓形環繞座標（嚴格按 7 種聖物順序等距排列）。
     */
    public Vec3 computeGuardianSlotPos(ServerLevel serverLevel, Player owner) {
        int slot = this.getAngelVariant().getId();
        double orbitAngle = (slot * (Math.PI * 2.0D / 7.0D)) + (serverLevel.getGameTime() * 0.032D);
        double radius = 2.35D;
        double bob = Math.sin(serverLevel.getGameTime() * 0.08D + slot * 0.9D) * 0.14D;
        double yPos = owner.getY() + owner.getBbHeight() + 1.35D + bob;
        return new Vec3(
                owner.getX() + Math.cos(orbitAngle) * radius,
                yPos,
                owner.getZ() + Math.sin(orbitAngle) * radius
        );
    }

    private void spawnFloatingPlatinumParticles(double horizontalSpeed) {
        float yawRad = this.yBodyRot * Mth.DEG_TO_RAD;
        double backX = Math.sin(yawRad);
        double backZ = -Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        // 1. 背後白金光核心粒子
        if (this.tickCount % 2 == 0 || horizontalSpeed > 0.05D) {
            double px = this.getX() + backX * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;
            double py = this.getY() + 0.92D + (this.random.nextDouble() - 0.5D) * 0.34D;
            double pz = this.getZ() + backZ * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;

            this.level().addParticle(
                    BACK_HALO_PARTICLE,
                    px, py, pz,
                    backX * 0.025D,
                    0.010D,
                    backZ * 0.025D
            );
        }

        // 2. 周身無重力漂浮光塵
        if (this.tickCount % 2 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.45D + this.random.nextDouble() * 0.80D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.35D + this.random.nextDouble() * 1.40D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            double driftX = -Math.sin(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;
            double driftY = 0.012D + this.random.nextDouble() * 0.012D;
            double driftZ = Math.cos(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;

            this.level().addParticle(FLOATING_MOTE_PARTICLE, px, py, pz, driftX, driftY, driftZ);
        }

        // 3. 光球天使掌心星芒 / 空手天使張開雙臂蒼穹星雨
        if (this.getAngelVariant() == AngelVariant.EMPTY_HAND && this.raiseHandsProgress > 0.5F && this.tickCount % 2 == 0) {
            for (int side : new int[]{-1, 1}) {
                double hx = this.getX() + rightX * (0.54D * side);
                double hy = this.getY() + 1.44D;
                double hz = this.getZ() + rightZ * (0.54D * side);
                this.level().addParticle(
                        ParticleTypes.END_ROD,
                        hx + (this.random.nextDouble() - 0.5D) * 0.28D,
                        hy + (this.random.nextDouble() - 0.5D) * 0.28D,
                        hz + (this.random.nextDouble() - 0.5D) * 0.28D,
                        0.0D, 0.036D, 0.0D
                );
            }
        } else if (this.getAngelVariant() == AngelVariant.LIGHT_ORB && this.tickCount % 4 == 0) {
            double frontX = -backX * 0.34D;
            double frontZ = -backZ * 0.34D;
            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    this.getX() + frontX + (this.random.nextDouble() - 0.5D) * 0.14D,
                    this.getY() + 0.72D + (this.random.nextDouble() - 0.5D) * 0.14D,
                    this.getZ() + frontZ + (this.random.nextDouble() - 0.5D) * 0.14D,
                    0.0D, 0.014D, 0.0D
            );
        } else if (this.tickCount % 8 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.50D + this.random.nextDouble() * 0.70D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.55D + this.random.nextDouble() * 1.15D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    px, py, pz,
                    (this.random.nextDouble() - 0.5D) * 0.006D,
                    0.015D,
                    (this.random.nextDouble() - 0.5D) * 0.006D
            );
        }

        // 4. 振翅翼尖微光
        float prevSin = Mth.sin(this.prevWingFlapPhase);
        float currSin = Mth.sin(this.wingFlapPhase);
        if (prevSin < 0.0F && currSin >= 0.0F) {
            for (int side : new int[]{-1, 1}) {
                double span = 0.68D * side;
                double wx = this.getX() + backX * 0.24D + rightX * span;
                double wy = this.getY() + 1.05D;
                double wz = this.getZ() + backZ * 0.24D + rightZ * span;

                this.level().addParticle(
                        FLOATING_MOTE_PARTICLE,
                        wx, wy, wz,
                        rightX * side * 0.016D,
                        -0.005D,
                        rightZ * side * 0.016D
                );
            }
        }
    }

    public float getFlightTilt(float partialTick) {
        if (this.isStatueMode()) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, this.prevFlightTilt, this.flightTilt);
    }

    @Override
    public boolean isFlying() {
        return !this.isStatueMode() && !this.onGround();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StatueMode", this.isStatueMode());
        tag.putInt("AngelVariant", this.getAngelVariant().getId());
        BlockPos cloudPos = this.getBoundCloudPos();
        if (cloudPos != null) {
            tag.putInt("BoundCloudX", cloudPos.getX());
            tag.putInt("BoundCloudY", cloudPos.getY());
            tag.putInt("BoundCloudZ", cloudPos.getZ());
        }
        UUID owner = this.getContractOwnerUuid();
        if (owner != null) {
            tag.putUUID("ContractOwnerUuid", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("StatueMode")) {
            this.setStatueMode(tag.getBoolean("StatueMode"));
        }
        if (tag.contains("AngelVariant")) {
            this.setAngelVariant(AngelVariant.byId(tag.getInt("AngelVariant")));
        }
        if (tag.contains("BoundCloudX") && tag.contains("BoundCloudY") && tag.contains("BoundCloudZ")) {
            this.bindToCloud(new BlockPos(
                    tag.getInt("BoundCloudX"),
                    tag.getInt("BoundCloudY"),
                    tag.getInt("BoundCloudZ")
            ));
        } else {
            this.clearBoundCloud();
        }
        if (tag.hasUUID("ContractOwnerUuid")) {
            this.setContractOwnerUuid(tag.getUUID("ContractOwnerUuid"));
        } else {
            this.clearContract();
        }
    }

    /**
     * 契約天使守候AI：佔用移動與視線通道，讓實體 tick 中的整齊圓形頭頂環繞控制不受普通尋路干擾。
     */
    private static class GuardianOrbitOwnerGoal extends Goal {
        private final AngelPorcelainFlyEntity angel;

        public GuardianOrbitOwnerGoal(AngelPorcelainFlyEntity angel) {
            this.angel = angel;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.angel.isStatueMode() || !(this.angel.level() instanceof ServerLevel serverLevel)) {
                return false;
            }
            return this.angel.getActiveGuardingOwner(serverLevel) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void start() {
            this.angel.getNavigation().stop();
        }
    }

    /**
     * 綁定聖潔之光白雲朵時的專屬飛行 AI：只在白雲朵半徑 13 格內優雅盤旋，絕不亂飛亂跑。
     */
    private static class CloudTetheredFlyingGoal extends Goal {
        private final AngelPorcelainFlyEntity angel;
        private final double speedModifier;

        public CloudTetheredFlyingGoal(AngelPorcelainFlyEntity angel, double speedModifier) {
            this.angel = angel;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !this.angel.isStatueMode()
                    && this.angel.hasBoundCloud()
                    && this.angel.getNavigation().isDone()
                    && this.angel.getRandom().nextInt(12) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !this.angel.isStatueMode()
                    && this.angel.hasBoundCloud()
                    && this.angel.getNavigation().isInProgress();
        }

        @Override
        public void start() {
            BlockPos cloudPos = this.angel.getBoundCloudPos();
            if (cloudPos == null) {
                return;
            }
            Vec3 center = Vec3.atCenterOf(cloudPos);
            double angle = this.angel.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = 1.5D + this.angel.getRandom().nextDouble() * (CLOUD_WANDER_RADIUS - 1.5D);
            double dy = (this.angel.getRandom().nextDouble() - 0.35D) * 5.0D;

            double tx = center.x + Math.cos(angle) * radius;
            double ty = Mth.clamp(center.y + 1.0D + dy, this.angel.level().getMinBuildHeight() + 2, this.angel.level().getMaxBuildHeight() - 4);
            double tz = center.z + Math.sin(angle) * radius;

            this.angel.getNavigation().moveTo(tx, ty, tz, this.speedModifier);
        }
    }

    /**
     * 未綁定白雲朵時的自由飛行 AI。
     */
    private static class FreeAngelFlyingGoal extends WaterAvoidingRandomFlyingGoal {
        private final AngelPorcelainFlyEntity angel;

        public FreeAngelFlyingGoal(AngelPorcelainFlyEntity angel, double speedModifier) {
            super(angel, speedModifier);
            this.angel = angel;
        }

        @Override
        public boolean canUse() {
            return !this.angel.isStatueMode() && !this.angel.hasBoundCloud() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.angel.isStatueMode() && !this.angel.hasBoundCloud() && super.canContinueToUse();
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            Vec3 view = this.angel.getViewVector(0.0F);
            Vec3 hover = HoverRandomPos.getPos(this.angel, 8, 5, view.x, view.z, (float) (Math.PI / 2.0D), 3, 1);
            return hover != null ? hover : AirAndWaterRandomPos.getPos(this.angel, 8, 4, -2, view.x, view.z, (float) (Math.PI / 2.0D));
        }
    }
}

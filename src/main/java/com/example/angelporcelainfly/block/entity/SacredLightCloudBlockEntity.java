package com.example.angelporcelainfly.block.entity;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class SacredLightCloudBlockEntity extends BlockEntity {

    public static final double AUTO_BIND_SEARCH_RADIUS = 32.0D;

    @Nullable
    private UUID boundAngelUuid;
    private int scanCooldown = 0;

    public SacredLightCloudBlockEntity(BlockPos pos, BlockState state) {
        super(AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD_BE.get(), pos, state);
    }

    public boolean hasBoundAngel() {
        return this.boundAngelUuid != null;
    }

    @Nullable
    public UUID getBoundAngelUuid() {
        return this.boundAngelUuid;
    }

    public void setBoundAngelUuid(@Nullable UUID uuid) {
        this.boundAngelUuid = uuid;
        this.setChanged();
    }

    public void clearBinding() {
        this.boundAngelUuid = null;
        this.setChanged();
    }

    @Nullable
    public AngelPorcelainFlyEntity getBoundAngel(ServerLevel serverLevel) {
        if (this.boundAngelUuid == null) {
            return null;
        }
        Entity entity = serverLevel.getEntity(this.boundAngelUuid);
        if (entity instanceof AngelPorcelainFlyEntity angel && angel.isAlive()) {
            return angel;
        }
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SacredLightCloudBlockEntity cloudBE) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (cloudBE.boundAngelUuid != null) {
            Entity entity = serverLevel.getEntity(cloudBE.boundAngelUuid);
            if (entity instanceof AngelPorcelainFlyEntity angel && angel.isAlive()) {
                BlockPos angelCloud = angel.getBoundCloudPos();
                if (angelCloud == null || !angelCloud.equals(pos)) {
                    // 若天使已改綁其他雲朵，釋放本雲朵成為多餘空閒雲朵
                    cloudBE.clearBinding();
                }
            } else if (entity == null) {
                // 若實體已死亡或不存在（等待幾個 tick 確認非區塊剛載入延遲）
                if (++cloudBE.scanCooldown >= 40) {
                    cloudBE.scanCooldown = 0;
                    cloudBE.clearBinding();
                }
            } else {
                cloudBE.clearBinding();
            }
        } else {
            if (++cloudBE.scanCooldown >= 20) {
                cloudBE.scanCooldown = 0;
                cloudBE.tryAutoBindNearestAngel();
            }
        }
    }

    public boolean tryAutoBindNearestAngel() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (this.boundAngelUuid != null) {
            AngelPorcelainFlyEntity existing = this.getBoundAngel(serverLevel);
            if (existing != null && this.worldPosition.equals(existing.getBoundCloudPos())) {
                return true;
            }
            this.clearBinding();
        }

        Vec3 center = Vec3.atCenterOf(this.worldPosition);
        AABB box = new AABB(this.worldPosition).inflate(AUTO_BIND_SEARCH_RADIUS);
        List<AngelPorcelainFlyEntity> unboundAngels = serverLevel.getEntitiesOfClass(
                AngelPorcelainFlyEntity.class,
                box,
                angel -> angel.isAlive() && !angel.hasBoundCloud()
        );

        unboundAngels.sort(Comparator.comparingDouble(a -> a.distanceToSqr(center)));
        if (!unboundAngels.isEmpty()) {
            AngelPorcelainFlyEntity chosen = unboundAngels.get(0);
            this.setBoundAngelUuid(chosen.getUUID());
            chosen.bindToCloud(this.worldPosition);
            spawnBindLinkParticles(serverLevel, center, chosen.position().add(0.0D, 0.9D, 0.0D));
            return true;
        }
        return false;
    }

    public void releaseAngelAndFindAnother() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID previousUuid = this.boundAngelUuid;
        AngelPorcelainFlyEntity previous = this.getBoundAngel(serverLevel);
        this.clearBinding();
        if (previous != null) {
            previous.clearBoundCloud();
        }

        Vec3 center = Vec3.atCenterOf(this.worldPosition);
        AABB box = new AABB(this.worldPosition).inflate(AUTO_BIND_SEARCH_RADIUS);
        List<AngelPorcelainFlyEntity> candidates = serverLevel.getEntitiesOfClass(
                AngelPorcelainFlyEntity.class,
                box,
                angel -> angel.isAlive() && !angel.hasBoundCloud() && !angel.getUUID().equals(previousUuid)
        );
        candidates.sort(Comparator.comparingDouble(a -> a.distanceToSqr(center)));
        if (!candidates.isEmpty()) {
            AngelPorcelainFlyEntity next = candidates.get(0);
            this.setBoundAngelUuid(next.getUUID());
            next.bindToCloud(this.worldPosition);
            spawnBindLinkParticles(serverLevel, center, next.position().add(0.0D, 0.9D, 0.0D));
        }
    }

    public static void spawnBindLinkParticles(ServerLevel serverLevel, Vec3 from, Vec3 to) {
        int steps = 16;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double x = from.x + (to.x - from.x) * t;
            double y = from.y + (to.y - from.y) * t;
            double z = from.z + (to.z - from.z) * t;
            serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.02D, 0.02D, 0.02D, 0.005D);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.boundAngelUuid != null) {
            tag.putUUID("BoundAngelUuid", this.boundAngelUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("BoundAngelUuid")) {
            this.boundAngelUuid = tag.getUUID("BoundAngelUuid");
        } else {
            this.boundAngelUuid = null;
        }
    }
}

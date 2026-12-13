package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 白瓷天使移動光源系統：
 * - 每位存活的白瓷天使皆散發會呼吸的 12~15 級動態聖光（12 -> 13 -> 14 -> 15 -> 14 -> 13 -> 12 柔和正弦呼吸循環）。
 * - 每位天使依自身 UUID 具備獨立相位偏移，多位天使同行時呈現相互柔和交替呼吸的韻律光暈。
 * - 透過引用計數管理 Light 方塊，天使移動、離場或伺服器關閉時自動乾淨還原方塊。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class AngelDynamicLightManager {

    private static final double BREATH_PERIOD_TICKS = 84.0D; // 4.2 秒完整呼吸週期

    private record AngelLightRecord(ResourceKey<Level> dimension, BlockPos pos, boolean waterlogged, int level) {}

    private static final Map<UUID, AngelLightRecord> ANGEL_LIGHTS = new HashMap<>();
    private static final Map<GlobalPos, Set<UUID>> POS_OWNERS = new HashMap<>();

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof AngelPorcelainFlyEntity angel && event.getLevel().getServer() != null) {
            removeAngelLight(event.getLevel().getServer(), angel.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (UUID uuid : new ArrayList<>(ANGEL_LIGHTS.keySet())) {
            removeAngelLight(server, uuid);
        }
        ANGEL_LIGHTS.clear();
        POS_OWNERS.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Set<UUID> seenAlive = new HashSet<>();

        for (ServerLevel level : server.getAllLevels()) {
            long gameTime = level.getGameTime();
            for (var entity : level.getAllEntities()) {
                if (entity instanceof AngelPorcelainFlyEntity angel && angel.isAlive() && !angel.isInvisible()) {
                    seenAlive.add(angel.getUUID());
                    updateAngelBreathingLight(server, level, angel, gameTime);
                }
            }
        }

        Iterator<UUID> it = ANGEL_LIGHTS.keySet().iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            if (!seenAlive.contains(uuid)) {
                AngelLightRecord rec = ANGEL_LIGHTS.get(uuid);
                it.remove();
                releasePositionOwner(server, rec, uuid);
            }
        }
    }

    private static void updateAngelBreathingLight(MinecraftServer server, ServerLevel level,
                                                  AngelPorcelainFlyEntity angel, long gameTime) {
        // 計算會呼吸的 12~15 光源等級（依 UUID 相位錯開，柔和循環）
        double phase = (angel.getUUID().getLeastSignificantBits() & 0xFFFFL) * (Math.PI * 2.0D / 65536.0D);
        double wave = 0.5D + 0.5D * Math.sin(gameTime * (Math.PI * 2.0D / BREATH_PERIOD_TICKS) + phase);
        int breathingLevel = 12 + Mth.clamp((int) Math.round(wave * 3.0D), 0, 3);

        BlockPos center = BlockPos.containing(angel.getX(), angel.getY() + 0.90D, angel.getZ());
        BlockPos[] candidates = new BlockPos[]{
                center,
                center.above(),
                center.below(),
                center.north(),
                center.south(),
                center.east(),
                center.west()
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

        UUID angelId = angel.getUUID();
        AngelLightRecord prev = ANGEL_LIGHTS.get(angelId);

        if (chosenPos == null) {
            if (prev != null) {
                ANGEL_LIGHTS.remove(angelId);
                releasePositionOwner(server, prev, angelId);
            }
            return;
        }

        if (prev != null && (!prev.dimension.equals(level.dimension()) || !prev.pos.equals(chosenPos))) {
            releasePositionOwner(server, prev, angelId);
        }

        GlobalPos gPos = GlobalPos.of(level.dimension(), chosenPos);
        Set<UUID> owners = POS_OWNERS.computeIfAbsent(gPos, k -> new HashSet<>());
        owners.add(angelId);

        // 若同一格有多位天使重疊，取最高呼吸亮度，避免互相閃爍干擾
        int effectiveLevel = breathingLevel;
        for (UUID otherId : owners) {
            AngelLightRecord otherRec = ANGEL_LIGHTS.get(otherId);
            if (otherRec != null && otherRec.dimension.equals(level.dimension()) && otherRec.pos.equals(chosenPos)) {
                effectiveLevel = Math.max(effectiveLevel, otherRec.level);
            }
        }

        BlockState current = level.getBlockState(chosenPos);
        if (!current.is(Blocks.LIGHT) || current.getValue(LightBlock.LEVEL) != effectiveLevel) {
            BlockState lightState = Blocks.LIGHT.defaultBlockState()
                    .setValue(LightBlock.LEVEL, effectiveLevel)
                    .setValue(BlockStateProperties.WATERLOGGED, chosenWater);
            level.setBlock(chosenPos, lightState, 2);
        }

        ANGEL_LIGHTS.put(angelId, new AngelLightRecord(level.dimension(), chosenPos, chosenWater, breathingLevel));
    }

    private static void removeAngelLight(MinecraftServer server, UUID angelId) {
        AngelLightRecord prev = ANGEL_LIGHTS.remove(angelId);
        if (prev != null) {
            releasePositionOwner(server, prev, angelId);
        }
    }

    private static void releasePositionOwner(MinecraftServer server, AngelLightRecord rec, UUID angelId) {
        if (rec == null) {
            return;
        }
        GlobalPos gPos = GlobalPos.of(rec.dimension, rec.pos);
        Set<UUID> owners = POS_OWNERS.get(gPos);
        if (owners != null) {
            owners.remove(angelId);
            if (!owners.isEmpty()) {
                return; // 仍有其他天使在此格照明，不清除該光源方塊
            }
            POS_OWNERS.remove(gPos);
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
}

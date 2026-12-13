package com.example.angelporcelainfly.block;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.block.entity.SacredLightCloudBlockEntity;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * 聖潔之光白雲朵方塊：
 * - 每朵白雲最多綁定 1 位白瓷天使，限制其活動半徑不超過 16 格。
 * - 白雲被破壞或消失時，自動解除該天使的綁定並通知其搜尋多餘的空閒白雲朵重新綁定。
 */
public class SacredLightCloudBlock extends BaseEntityBlock {

    public static final MapCodec<SacredLightCloudBlock> CODEC = simpleCodec(SacredLightCloudBlock::new);

    private static final VoxelShape SHAPE = Block.box(1.0D, 3.0D, 1.0D, 15.0D, 13.0D, 15.0D);

    private static final DustColorTransitionOptions CLOUD_MOTE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.95F),
                    new Vector3f(0.95F, 0.82F, 0.42F),
                    0.75F
            );

    public SacredLightCloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SacredLightCloudBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD_BE.get(), SacredLightCloudBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SacredLightCloudBlockEntity cloudBE) {
            cloudBE.tryAutoBindNearestAngel();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SacredLightCloudBlockEntity cloudBE) {
            if (cloudBE.hasBoundAngel()) {
                // 若玩家潛行右鍵已綁定的雲朵，可主動重新尋找附近未綁定的天使
                if (player.isShiftKeyDown()) {
                    cloudBE.releaseAngelAndFindAnother();
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 1.1F);
                }
            } else {
                if (cloudBE.tryAutoBindNearestAngel()) {
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 1.25F);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level instanceof ServerLevel serverLevel
                    && level.getBlockEntity(pos) instanceof SacredLightCloudBlockEntity cloudBE) {
                AngelPorcelainFlyEntity boundAngel = cloudBE.getBoundAngel(serverLevel);
                cloudBE.clearBinding();
                if (boundAngel != null) {
                    boundAngel.onBoundCloudRemoved(pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.15D + random.nextDouble() * 0.70D;
            double y = pos.getY() + 0.25D + random.nextDouble() * 0.55D;
            double z = pos.getZ() + 0.15D + random.nextDouble() * 0.70D;
            level.addParticle(CLOUD_MOTE, x, y, z, 0.0D, 0.008D, 0.0D);
        }
    }
}

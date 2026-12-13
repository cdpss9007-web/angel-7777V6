package com.example.angelporcelainfly.block;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.block.entity.HeavenlyKeyholeBlockEntity;
import com.example.angelporcelainfly.event.HeavenlyGateManager;
import com.example.angelporcelainfly.item.HeavenlyKeyItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * 天國鎖孔方塊：
 * - 手持「天國之鑰」右鍵點擊鎖孔，即刻在前方升起持續 5 分鐘的「天國天梯雲朵」與 16 格高「天門」。
 * - 再次以鑰匙右鍵可將持續時間重新延長至 5 分鐘；潛行空手右鍵可提前關閉天門並回收雲梯。
 */
public class HeavenlyKeyholeBlock extends BaseEntityBlock {

    public static final MapCodec<HeavenlyKeyholeBlock> CODEC = simpleCodec(HeavenlyKeyholeBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UNLOCKED = BooleanProperty.create("unlocked");

    private static final DustColorTransitionOptions KEYHOLE_MOTE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.94F),
                    new Vector3f(0.96F, 0.80F, 0.34F),
                    0.85F
            );

    public HeavenlyKeyholeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(UNLOCKED, false));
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNLOCKED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(UNLOCKED, false);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeavenlyKeyholeBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof HeavenlyKeyItem) {
            if (level instanceof ServerLevel serverLevel) {
                Direction ascendDir = state.getValue(FACING);
                HeavenlyGateManager.activateOrRefreshGate(serverLevel, pos, ascendDir, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            if (HeavenlyGateManager.isGateActive(serverLevel, pos)) {
                if (player.isShiftKeyDown()) {
                    HeavenlyGateManager.closeGate(serverLevel, pos, true);
                    player.displayClientMessage(
                            Component.translatable("message.angelporcelainfly.heavenly_gate_closed")
                                    .withStyle(ChatFormatting.GRAY),
                            true
                    );
                } else {
                    int remainingSeconds = HeavenlyGateManager.getRemainingSeconds(serverLevel, pos);
                    int mins = remainingSeconds / 60;
                    int secs = remainingSeconds % 60;
                    String timeStr = String.format("%d:%02d", mins, secs);
                    player.displayClientMessage(
                            Component.translatable("message.angelporcelainfly.heavenly_gate_remaining", timeStr)
                                    .withStyle(ChatFormatting.GOLD),
                            true
                    );
                }
            } else {
                level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.65F, 1.35F);
                player.displayClientMessage(
                        Component.translatable("message.angelporcelainfly.heavenly_keyhole_locked")
                                .withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            HeavenlyGateManager.closeGate(serverLevel, pos, false);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean unlocked = state.getValue(UNLOCKED);
        if (unlocked || random.nextInt(3) == 0) {
            double x = pos.getX() + 0.15D + random.nextDouble() * 0.70D;
            double y = pos.getY() + 0.25D + random.nextDouble() * 0.85D;
            double z = pos.getZ() + 0.15D + random.nextDouble() * 0.70D;
            level.addParticle(KEYHOLE_MOTE, x, y, z, 0.0D, unlocked ? 0.025D : 0.010D, 0.0D);
        }
        if (unlocked && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.END_ROD,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.6D,
                    pos.getY() + 1.05D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.6D,
                    0.0D, 0.04D, 0.0D);
        }
    }
}

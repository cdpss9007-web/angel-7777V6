package com.example.angelporcelainfly.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 天國天梯雲朵方塊：
 * - 具備半階（BOTTOM，高 0.5 格）與全階（TOP，高 1.0 格）兩種雲階高度，玩家可直接平順步行攀登至 16 格高天門。
 * - 散發 15 級溫暖聖潔光芒與漂浮白金雲塵粒子。
 */
public class HeavenlyStairCloudBlock extends Block {

    public static final MapCodec<HeavenlyStairCloudBlock> CODEC = simpleCodec(HeavenlyStairCloudBlock::new);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    private static final VoxelShape BOTTOM_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);
    private static final VoxelShape TOP_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private static final DustColorTransitionOptions STAIR_CLOUD_MOTE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.99F, 0.95F),
                    new Vector3f(0.96F, 0.82F, 0.40F),
                    0.85F
            );

    public HeavenlyStairCloudBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HALF, Half.BOTTOM));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == Half.TOP ? TOP_SHAPE : BOTTOM_SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double topY = pos.getY() + (state.getValue(HALF) == Half.TOP ? 1.02D : 0.52D);
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.10D + random.nextDouble() * 0.80D;
            double z = pos.getZ() + 0.10D + random.nextDouble() * 0.80D;
            level.addParticle(STAIR_CLOUD_MOTE, x, topY, z, 0.0D, 0.014D, 0.0D);
        }
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.15D + random.nextDouble() * 0.70D;
            double z = pos.getZ() + 0.15D + random.nextDouble() * 0.70D;
            level.addParticle(ParticleTypes.END_ROD, x, topY + 0.05D, z, 0.0D, 0.018D, 0.0D);
        }
    }
}

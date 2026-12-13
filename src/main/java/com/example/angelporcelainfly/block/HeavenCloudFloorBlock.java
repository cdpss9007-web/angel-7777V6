package com.example.angelporcelainfly.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * 天國雲朵地板方塊：
 * - 構成天國聖殿與白色至高者神位前的純白金暉雲海地板，散發 15 級柔和聖光，消除一切黑暗。
 * - 表面持續有隨風向水平流動的雲霧與白金星塵粒子，踩踏無摔落傷害。
 */
public class HeavenCloudFloorBlock extends Block {

    public static final MapCodec<HeavenCloudFloorBlock> CODEC = simpleCodec(HeavenCloudFloorBlock::new);

    private static final DustColorTransitionOptions WIND_CLOUD_MOTE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 1.00F, 0.98F),
                    new Vector3f(0.96F, 0.85F, 0.48F),
                    0.90F
            );

    public HeavenCloudFloorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + 1.04D;
            double z = pos.getZ() + random.nextDouble();
            // 隨天國和風向東北方輕柔飄動的雲霧與星塵
            level.addParticle(ParticleTypes.CLOUD, x, y, z, 0.032D, 0.006D, 0.016D);
        }
        if (random.nextInt(6) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + 1.08D;
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(WIND_CLOUD_MOTE, x, y, z, 0.028D, 0.012D, 0.014D);
        }
    }
}

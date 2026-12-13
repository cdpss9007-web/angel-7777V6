package com.example.angelporcelainfly.block.entity;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class HeavenlyKeyholeBlockEntity extends BlockEntity {

    public HeavenlyKeyholeBlockEntity(BlockPos pos, BlockState state) {
        super(AngelPorcelainFlyMod.HEAVENLY_KEYHOLE_BE.get(), pos, state);
    }
}

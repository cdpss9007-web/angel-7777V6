package com.example.angelporcelainfly.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 聖潔之光白雲朵物品：
 * 除了可對著方塊放置外，直接對著空中右鍵也能在視線前方 3.5 格凌空放置白雲朵。
 */
public class SacredLightCloudItem extends BlockItem {

    public SacredLightCloudItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hitResult.getType() == HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }

        Vec3 look = player.getLookAngle();
        Vec3 target = player.getEyePosition().add(look.scale(3.5D));
        BlockPos airPos = BlockPos.containing(target);

        if (level.isInWorldBounds(airPos) && level.getBlockState(airPos).canBeReplaced()) {
            if (!level.isClientSide) {
                level.setBlock(airPos, this.getBlock().defaultBlockState(), 3);
                this.getBlock().setPlacedBy(level, airPos, level.getBlockState(airPos), player, stack);
                level.playSound(null, airPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.9F, 1.35F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        return InteractionResultHolder.pass(stack);
    }
}

package com.example.angelporcelainfly.item;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class AngelPorcelainFlyStatueItem extends Item {

    private final AngelVariant variant;

    public AngelPorcelainFlyStatueItem(AngelVariant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    public AngelVariant getVariant() {
        return this.variant;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos clickedPos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos spawnPos = level.getBlockState(clickedPos).getCollisionShape(level, clickedPos).isEmpty()
                ? clickedPos
                : clickedPos.relative(face);

        AngelPorcelainFlyEntity angel = AngelPorcelainFlyMod.ANGEL_PORCELAIN_FLY.get().create(serverLevel);
        if (angel == null) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        float yaw = player != null ? Mth.wrapDegrees(player.getYRot() - 180.0F) : 0.0F;
        angel.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, yaw, 0.0F);
        angel.setYHeadRot(yaw);
        angel.setYBodyRot(yaw);
        angel.setAngelVariant(this.variant);

        if (player != null && player.isShiftKeyDown()) {
            angel.setStatueMode(true);
        }

        serverLevel.addFreshEntity(angel);
        // 放置後自動搜尋周圍是否有空閒的聖潔之光白雲朵並綁定
        angel.searchAndBindSpareCloud();
        level.playSound(null, spawnPos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.85F, 1.15F);

        ItemStack stack = context.getItemInHand();
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResult.CONSUME;
    }
}

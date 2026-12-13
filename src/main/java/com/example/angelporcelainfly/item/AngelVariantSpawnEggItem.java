package com.example.angelporcelainfly.item;

import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

import java.util.Objects;
import java.util.function.Supplier;

public class AngelVariantSpawnEggItem extends DeferredSpawnEggItem {

    private final AngelVariant variant;

    public AngelVariantSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type,
                                    AngelVariant variant,
                                    int backgroundColor,
                                    int highlightColor,
                                    Properties props) {
        super(type, backgroundColor, highlightColor, props);
        this.variant = variant;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState state = level.getBlockState(pos);
        BlockPos spawnPos = state.getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(face);

        EntityType<?> entityType = this.getType(stack);
        var spawned = entityType.spawn(
                serverLevel,
                stack,
                context.getPlayer(),
                spawnPos,
                MobSpawnType.SPAWN_EGG,
                true,
                !Objects.equals(pos, spawnPos) && face == Direction.UP
        );

        if (spawned instanceof AngelPorcelainFlyEntity angel) {
            angel.setAngelVariant(this.variant);
            angel.searchAndBindSpareCloud();
            stack.shrink(1);
            level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, pos);
        }

        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }

        BlockPos pos = hitResult.getBlockPos();
        if (!(level.getBlockState(pos).getBlock() instanceof LiquidBlock)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hitResult.getDirection(), stack)) {
            return InteractionResultHolder.fail(stack);
        }

        EntityType<?> entityType = this.getType(stack);
        var spawned = entityType.spawn(serverLevel, stack, player, pos, MobSpawnType.SPAWN_EGG, false, false);
        if (spawned == null) {
            return InteractionResultHolder.pass(stack);
        }

        if (spawned instanceof AngelPorcelainFlyEntity angel) {
            angel.setAngelVariant(this.variant);
            angel.searchAndBindSpareCloud();
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        level.gameEvent(player, GameEvent.ENTITY_PLACE, spawned.position());
        return InteractionResultHolder.consume(stack);
    }
}

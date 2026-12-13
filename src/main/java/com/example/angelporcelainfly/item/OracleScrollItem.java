package com.example.angelporcelainfly.item;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.event.SacredLightChoirManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 神諭卷軸（Oracle Scroll）：
 * - 持有於主手或副手時，背後顯現與天使相同的 64 道白金背景光，並獲得「聖潔之光 VII」與「神諭」BUFF。
 * - 對天使右鍵：與該器具天使簽下契約（最多可同時與 7 位不同器具的天使簽約），天使將隨時守護身旁。
 * - 對空中右鍵：自動邀請周圍 32 格內尚未簽約的各器具天使簽下契約，並顯示目前契約進度（N/7）。
 * - 脫下/切換離開神諭卷軸：天使暫時脫離跟隨並自動回歸各自綁定的聖潔之光白雲朵。
 */
public class OracleScrollItem extends Item {

    public OracleScrollItem(Properties properties) {
        super(properties);
    }

    public static boolean isHoldingOracleScroll(Player player) {
        if (player == null) {
            return false;
        }
        return player.getMainHandItem().is(AngelPorcelainFlyMod.ORACLE_SCROLL.get())
                || player.getOffhandItem().is(AngelPorcelainFlyMod.ORACLE_SCROLL.get());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.oracle_scroll.desc1").withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.oracle_scroll.desc2").withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.oracle_scroll.desc3").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }

        // 統計玩家目前已簽約的各器具天使
        Map<AngelVariant, AngelPorcelainFlyEntity> contractedMap = new EnumMap<>(AngelVariant.class);
        for (var entity : serverLevel.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel
                    && angel.isAlive()
                    && player.getUUID().equals(angel.getContractOwnerUuid())) {
                contractedMap.putIfAbsent(angel.getAngelVariant(), angel);
            }
        }

        // 搜尋周圍 32 格內尚未簽約的天使，為尚未擁有的器具類型自動補簽契約
        AABB box = player.getBoundingBox().inflate(32.0D);
        List<AngelPorcelainFlyEntity> nearby = serverLevel.getEntitiesOfClass(
                AngelPorcelainFlyEntity.class,
                box,
                angel -> angel.isAlive() && !angel.hasContractOwner()
        );
        nearby.sort(Comparator.comparingDouble(a -> a.distanceToSqr(player)));

        int newlySigned = 0;
        for (AngelPorcelainFlyEntity candidate : nearby) {
            AngelVariant v = candidate.getAngelVariant();
            if (!contractedMap.containsKey(v)) {
                candidate.signContractWith(player);
                contractedMap.put(v, candidate);
                newlySigned++;
            }
        }

        int total = contractedMap.size();
        if (newlySigned > 0) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.3F);
            player.displayClientMessage(
                    Component.translatable("message.angelporcelainfly.oracle_batch_signed", newlySigned, total)
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
            if (total >= 7) {
                SacredLightChoirManager.ensureSacredBinderIfSevenContracted(serverLevel, player);
            }
        } else {
            player.displayClientMessage(
                    Component.translatable("message.angelporcelainfly.oracle_status", total)
                            .withStyle(ChatFormatting.YELLOW),
                    true
            );
        }

        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}

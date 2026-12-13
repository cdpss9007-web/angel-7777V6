package com.example.angelporcelainfly.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 天國之鑰（Heavenly Key）：
 * 對「天國鎖孔」使用後，觸發持續 5 分鐘的「天國天梯雲朵」與 16 格高「天門」，散發聖潔光芒與粒子特效。
 */
public class HeavenlyKeyItem extends Item {

    public HeavenlyKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.heavenly_key.desc1").withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("item.angelporcelainfly.heavenly_key.desc2").withStyle(ChatFormatting.YELLOW));
    }
}

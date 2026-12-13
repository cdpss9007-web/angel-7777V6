package com.example.angelporcelainfly.effect;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 神諭（Oracle）：
 * 持有「神諭卷軸」時獲得的神聖祝福，賦予玩家與 7 位不同器具白瓷天使締結婚約、召喚天使貼身守護的權柄。
 */
public class OracleEffect extends MobEffect {

    public OracleEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFE680);
        this.addAttributeModifier(
                Attributes.ENTITY_INTERACTION_RANGE,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "oracle_reach"),
                2.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
        this.addAttributeModifier(
                Attributes.ARMOR_TOUGHNESS,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "oracle_toughness"),
                4.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
    }
}

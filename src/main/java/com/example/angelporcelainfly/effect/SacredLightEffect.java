package com.example.angelporcelainfly.effect;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 聖潔之光（Sacred Light）：
 * - 4 位天使聚集在 77 格內：玩家與友善生物獲得聖潔之光 I~II。
 * - 7 位不同器具天使齊聚 77 格內：所有玩家獲得聖潔之光 IV（amplifier = 3）。
 * - 持有神諭卷軸的玩家：獲得聖潔之光 VII（amplifier = 6）+ 神諭 BUFF。
 */
public class SacredLightEffect extends MobEffect {

    public SacredLightEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF7E39C);
        this.addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_speed"),
                0.10D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
        this.addAttributeModifier(
                Attributes.ARMOR,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_armor"),
                2.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
        this.addAttributeModifier(
                Attributes.ATTACK_DAMAGE,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_damage"),
                1.5D,
                AttributeModifier.Operation.ADD_VALUE
        );
        this.addAttributeModifier(
                Attributes.LUCK,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_luck"),
                0.5D,
                AttributeModifier.Operation.ADD_VALUE
        );
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 40 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            if (entity.getHealth() < entity.getMaxHealth()) {
                entity.heal(1.0F + (amplifier * 0.5F));
            }
            List<MobEffectInstance> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : entity.getActiveEffects()) {
                if (!inst.getEffect().value().isBeneficial()
                        && inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(inst);
                }
            }
            for (MobEffectInstance harmful : toRemove) {
                entity.removeEffect(harmful.getEffect());
            }
        }
        return true;
    }
}

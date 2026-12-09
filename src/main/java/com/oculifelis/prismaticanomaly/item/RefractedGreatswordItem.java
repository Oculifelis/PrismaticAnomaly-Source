package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

public class RefractedGreatswordItem extends SwordItem {
    public RefractedGreatswordItem(Properties properties) {
        super(Tiers.DIAMOND, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (ItemAttributeModifiers.Entry entry : super.getDefaultAttributeModifiers(stack).modifiers()) {
            builder.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        builder.add(ModAttributes.PRISMATIC_SPELL_POWER,
                new AttributeModifier(PrismaticAnomalyMod.id("refracted_greatsword_power"), 0.12D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.MAINHAND);
        return builder.build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel sl) {
            PrismaticSynergyHandler.applyRefraction(target, 120, 1);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 10, 0.35, 0.35, 0.35, 0.10);
            sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.refracted_greatsword").withStyle(ChatFormatting.AQUA));
    }
}

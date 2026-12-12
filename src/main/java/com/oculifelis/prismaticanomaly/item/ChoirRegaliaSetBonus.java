package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.datamap.PrismaticGearData;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Comparator;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class ChoirRegaliaSetBonus {
    private ChoirRegaliaSetBonus() {}

    public static boolean isWearingFullSet(LivingEntity wearer) {
        return Feature.ARMOR.on() && wearer.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CHOIR_REGALIA_CROWN.get())
                && wearer.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CHOIR_REGALIA_VESTMENTS.get())
                && wearer.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CHOIR_REGALIA_LEGGINGS.get())
                && wearer.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CHOIR_REGALIA_BOOTS.get());
    }

    @SubscribeEvent
    public static void onCast(SpellOnCastEvent event) {
        LivingEntity caster = event.getEntity();
        if (!(caster.level() instanceof ServerLevel level) || !isWearingFullSet(caster)) return;
        double range = PrismaticGearData.of(caster.getItemBySlot(EquipmentSlot.CHEST)).wardRange();
        if (range <= 0) return;
        level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                        entity -> entity instanceof Enemy && entity.isAlive() && !entity.isAlliedTo(caster)
                                && entity.distanceToSqr(caster) <= range * range)
                .stream().min(Comparator.comparingDouble(caster::distanceToSqr))
                .ifPresent(target -> PrismaticSynergyHandler.applyRefraction(target, 120, 1));
    }
}

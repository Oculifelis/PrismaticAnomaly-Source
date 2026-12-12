package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class AstralCelebrantSetBonus {
    public static boolean isWearingFullSet(LivingEntity entity) {
        return Feature.ARMOR.on() && entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASTRAL_CELEBRANT_COWL.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASTRAL_CELEBRANT_ROBES.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASTRAL_CELEBRANT_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASTRAL_CELEBRANT_SLIPPERS.get());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (!(wearer.level() instanceof ServerLevel sl)) return;
        if (!isWearingFullSet(wearer)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == wearer) return;

        // Fire 2 reactive Starshards from the floating shoulder eyes
        Vec3 dir = attacker.getEyePosition().subtract(wearer.getEyePosition()).normalize();
        for (int side : new int[]{-1, 1}) {
            StarshardProjectile shard = new StarshardProjectile(sl, wearer, 6.0F);
            Vec3 right = new Vec3(-dir.z, 0, dir.x).normalize().scale(side * 0.75);
            shard.setPos(wearer.getX() + right.x, wearer.getEyeY() + 0.25, wearer.getZ() + right.z);
            shard.shoot(dir.x, dir.y, dir.z, 1.55F, 2.0F);
            sl.addFreshEntity(shard);
        }
        sl.playSound(null, wearer.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private AstralCelebrantSetBonus() {}
}

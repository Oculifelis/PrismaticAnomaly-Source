package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSpellEffectEntity;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

import java.util.Comparator;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class CompassSpells {
    public static final String REEL_FALL = PrismaticAnomalyMod.MOD_ID + ":reel_fall_until";
    public static final int HUE_ROSE_TICKS = 124;
    public static final int HUE_SHATTER_TICKS = 75;
    /** Hardlight Skin level each Last Hue carrier gets (amplifier 1 is Skin II). */
    public static final int HUE_SKIN_AMPLIFIER = 1;

    private CompassSpells() {}

    /** Ticks a Last Hue ward holds: the configured time at level 1 and two seconds more for each level after. */
    public static int hueDuration(int spellLevel) {
        return PrismaticServerConfig.LAST_HUE_DURATION.get() + 40 * (Math.max(1, spellLevel) - 1);
    }

    /** Blocks the Reeling Hook reaches: 16 at level 1 and one more for each level after. */
    public static int reelRange(int spellLevel) {
        return 16 + Math.max(1, spellLevel) - 1;
    }

    public static void lastHue(ServerLevel level, LivingEntity caster, int spellLevel) {
        int duration = hueDuration(spellLevel);
        double radius = PrismaticServerConfig.LAST_HUE_RADIUS.get();
        PrismaticSpellEffectEntity.place(level, PrismaticSpellEffectEntity.Kind.ROSE, caster, null, caster.position(), HUE_ROSE_TICKS, 0);
        for (LivingEntity carrier : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(radius),
                entity -> entity.isAlive() && entity.distanceToSqr(caster) <= radius * radius && isWardAlly(caster, entity))) {
            if (!carrier.addEffect(new MobEffectInstance(ModEffects.LAST_HUE, duration, 0, false, false, true), caster)) continue;
            carrier.getPersistentData().remove(PrismaticSpellEffectEntity.HUE_CHIPS);
            carrier.addEffect(new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, duration, HUE_SKIN_AMPLIFIER, false, true, true), caster);
            PrismaticSpellEffectEntity.place(level, PrismaticSpellEffectEntity.Kind.WARD, caster, carrier, carrier.position(), duration, 0);
        }
    }

    public static boolean isWardAlly(LivingEntity caster, LivingEntity candidate) {
        if (caster == candidate) return true;
        if (candidate instanceof TamableAnimal pet) {
            return pet.isTame() && pet.getOwner() != null && isWardAlly(caster, pet.getOwner());
        }
        return candidate instanceof Player && !candidate.isSpectator()
                && (caster.isAlliedTo(candidate) || caster instanceof Player p && p.getTeam() == null && candidate.getTeam() == null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onWardDamage(LivingDamageEvent.Pre event) {
        LivingEntity carrier = event.getEntity();
        if (!(carrier.level() instanceof ServerLevel level) || !carrier.hasEffect(ModEffects.LAST_HUE)
                || event.getNewDamage() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        // Hardlight Skin (given with the ward) has already soaked what it could; this only saves from death
        float amount = event.getNewDamage();
        if (amount - carrier.getAbsorptionAmount() < carrier.getHealth()) {
            event.setNewDamage(amount);
            return;
        }

        event.setNewDamage(0);
        carrier.removeEffect(ModEffects.LAST_HUE);
        carrier.getPersistentData().remove(PrismaticSpellEffectEntity.HUE_CHIPS);
        carrier.setHealth(carrier.getMaxHealth() * PrismaticServerConfig.LAST_HUE_HEAL.get().floatValue());
        PrismaticSpellEffectEntity.place(level, PrismaticSpellEffectEntity.Kind.SHATTER, carrier, null, carrier.position(), HUE_SHATTER_TICKS, 0);
        level.playSound(null, carrier.blockPosition(), ModSounds.REFRACTION_SHATTER.get(), SoundSource.PLAYERS, 1.4F, 1.35F);
        level.playSound(null, carrier.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.1F, 0.75F);
        level.sendParticles(ModParticles.STAR_SPARK.get(), carrier.getX(), carrier.getEyeY(), carrier.getZ(), 68, 0.5, 0.6, 0.5, 0.25);
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, carrier.getBoundingBox().inflate(4),
                entity -> entity instanceof Enemy && entity.isAlive() && !entity.isAlliedTo(carrier) && entity.distanceToSqr(carrier) <= 16)) {
            enemy.knockback(0.8, carrier.getX() - enemy.getX(), carrier.getZ() - enemy.getZ());
            PrismaticSynergyHandler.applyRefraction(enemy, 100, 1);
        }
    }

    public static void reelingHook(ServerLevel level, LivingEntity caster, int spellLevel) {
        Vec3 start = caster.getEyePosition().add(0, -0.10, 0);
        Vec3 end = start.add(caster.getLookAngle().normalize().scale(reelRange(spellLevel)));
        HitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 stop = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster, start, stop,
                caster.getBoundingBox().expandTowards(stop.subtract(start)).inflate(1),
                other -> other instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
                        && !living.isAlliedTo(caster) && !CasterRules.spares(caster, living) && other.isPickable(), start.distanceToSqr(stop));
        LivingEntity target = hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
        PrismaticSpellEffectEntity.Kind kind = target != null ? PrismaticSpellEffectEntity.Kind.REEL_MOB
                : block.getType() == HitResult.Type.BLOCK ? PrismaticSpellEffectEntity.Kind.REEL_BLOCK : PrismaticSpellEffectEntity.Kind.REEL_MISS;
        PrismaticSpellEffectEntity.place(level, kind, caster, target, hit == null ? stop : hit.getLocation(), 29, 0);
    }

    @SubscribeEvent
    public static void onReelFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && entity.getPersistentData().contains(REEL_FALL)) {
            long until = entity.getPersistentData().getLong(REEL_FALL);
            entity.getPersistentData().remove(REEL_FALL);
            if (entity.level().getGameTime() <= until) event.setCanceled(true);
        }
    }

    public static void silkMoths(ServerLevel level, LivingEntity caster, float power) {
        var targets = level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(14),
                entity -> entity instanceof Enemy && entity.isAlive() && !entity.isAlliedTo(caster)
                        && entity.distanceToSqr(caster) <= 196 && caster.hasLineOfSight(entity));
        targets.sort(Comparator.comparingDouble((LivingEntity target) -> caster.distanceToSqr(target)).thenComparingInt(LivingEntity::getId));
        int count = Math.min(targets.size(), 5);
        if (count == 0) {
            PrismaticSpellEffectEntity.place(level, PrismaticSpellEffectEntity.Kind.MOTHS, caster, null, caster.position(), 36, 24);
            return;
        }
        for (int index = 0; index < count; index++) {
            LivingEntity target = targets.get(index);
            int arrival = PrismaticSpellEffectEntity.MOTH_LAST_LAUNCH
                    + PrismaticSpellEffectEntity.mothFlightTicks(Math.sqrt(caster.distanceToSqr(target)));
            PrismaticSpellEffectEntity swarm = PrismaticSpellEffectEntity.place(level, PrismaticSpellEffectEntity.Kind.MOTHS, caster, target,
                    caster.position(), arrival + 60, 24 / count + (index < 24 % count ? 1 : 0));
            swarm.setArrival(arrival);
            swarm.setPower(power);
        }
    }

    public static boolean canReel(LivingEntity entity) {
        return !(Feature.BOSSES.on() && (entity.getType() == ModEntities.THE_CHOIR_OF_THE_RIFT.get()
                || entity.getType() == ModEntities.THE_HYPERFOLD.get()
                || entity.getType() == ModEntities.THE_THOUSAND_FACETS.get()))
                && !entity.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES);
    }
}

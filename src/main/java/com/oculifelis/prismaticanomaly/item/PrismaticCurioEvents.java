package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.datamap.EchoLocketData;
import com.oculifelis.prismaticanomaly.datamap.HardlightBandData;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.echo.ChromaticEchoManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class PrismaticCurioEvents {
    private static final ThreadLocal<Boolean> PENDANT_RETALIATION = new ThreadLocal<>();
    private static final Map<UUID, Long> TESSERACT_COOLDOWN = new ConcurrentHashMap<>();

    /** Whether the hit being dealt right now is an Ocular Pendant's zap. */
    static boolean pendantAnswering() {
        return Boolean.TRUE.equals(PENDANT_RETALIATION.get());
    }

    public static boolean isWearingCurio(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity)
                .map(inv -> !inv.findCurios(item).isEmpty())
                .orElse(false);
    }

    /** True when the curio triggers run only on hits that land (the default), false to keep the old early trigger. */
    private static boolean landedHitsOnly() {
        return PrismaticServerConfig.CURIO_LANDED_HITS_ONLY.get();
    }

    /**
     * The early trigger, before shields and the hurt timer: used only when the server config turns the landed-hit
     * rule off.
     */
    @SubscribeEvent
    public static void onIncomingHit(LivingIncomingDamageEvent event) {
        if (landedHitsOnly()) return;
        onLivingHurt(event.getEntity(), event.getSource());
        onBandHit(event.getEntity(), event.getSource(), event.getAmount());
    }

    /**
     * The landed-hit trigger. LivingDamageEvent.Pre only fires for a hit that got past the hurt timer, and a hit a
     * shield stopped arrives here with no damage left, so both are skipped. Runs before the Hardlight Skin soaks the
     * hit, so a skin the Band raises still takes that hit.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLandedHit(LivingDamageEvent.Pre event) {
        if (!landedHitsOnly() || event.getNewDamage() <= 0.0F) return;
        onLivingHurt(event.getEntity(), event.getSource());
        onBandHit(event.getEntity(), event.getSource(), event.getNewDamage());
    }

    private static void onLivingHurt(LivingEntity victim, DamageSource source) {
        if (!Feature.ACCESSORIES.on()) return;
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) return;

        // 1. Ocular Pendant Passive: Counter-zap attacker with Refraction lightning + apply Refraction!
        if (!pendantAnswering() && isWearingCurio(victim, ModItems.OCULAR_PENDANT.get())) {
            sl.addFreshEntity(new RefractionArcEntity(sl,
                    victim.getX(), victim.getEyeY() - 0.2, victim.getZ(),
                    attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.6, attacker.getZ()));
            PENDANT_RETALIATION.set(true);
            try {
                attacker.hurt(ModDamageTypes.refraction(sl, victim), 5.0F);
            } finally {
                PENDANT_RETALIATION.remove();
            }
            PrismaticSynergyHandler.applyRefraction(attacker, 140, 1);
            sl.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.3F, 1.6F);
        }

        // 2. Tesseract Catalyst Passive: Every 20s, echo a free 4D prismatic volley onto the attacked enemy!
        if (isWearingCurio(attacker, ModItems.TESSERACT_CATALYST.get())) {
            long now = sl.getGameTime();
            long nextReady = TESSERACT_COOLDOWN.getOrDefault(attacker.getUUID(), 0L);
            // an entry more than one cooldown ahead is left over from another world with a later clock
            if (now >= nextReady || nextReady - now > 400L) {
                TESSERACT_COOLDOWN.put(attacker.getUUID(), now + 400L);
                Vec3 dir = victim.getBoundingBox().getCenter().subtract(attacker.getEyePosition()).normalize();
                for (int i = -1; i <= 1; i++) {
                    StarshardProjectile echo = new StarshardProjectile(sl, attacker, 8.0F);
                    echo.setPos(attacker.getX(), attacker.getEyeY() + 0.4, attacker.getZ());
                    echo.setStaggeredLaunch((i + 1) * 3, dir.yRot(i * 0.16F).scale(1.6));
                    sl.addFreshEntity(echo);
                }
                sl.addFreshEntity(new RefractionArcEntity(sl,
                        attacker.getX(), attacker.getEyeY(), attacker.getZ(),
                        victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ()));
                sl.playSound(null, attacker.blockPosition(), SoundEvents.SHULKER_BULLET_HIT, SoundSource.PLAYERS, 1.4F, 1.0F);
            }
        }
    }

    @SubscribeEvent
    public static void onLocketHit(LivingDamageEvent.Post event) {
        if (!Feature.ACCESSORIES.on()) return;
        if (!(event.getEntity() instanceof ServerPlayer wearer) || wearer instanceof FakePlayer
                || event.getNewDamage() <= 0 || !wearer.isAlive()) return;
        var source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == wearer
                || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL)) return;

        Item locket = ModItems.LOCKET_OF_ECHOES.get();
        if (wearer.getCooldowns().isOnCooldown(locket) || ChromaticEchoManager.isActive(wearer)
                || !isWearingCurio(wearer, locket)) return;
        EchoLocketData settings = BuiltInRegistries.ITEM.wrapAsHolder(locket).getData(PrismaticDataMaps.ECHO_LOCKET);
        if (settings == null) settings = EchoLocketData.DEFAULT;
        ChromaticEchoManager.start(wearer, settings.durationTicks(), settings.damageShare());
        wearer.getCooldowns().addCooldown(locket, settings.cooldownTicks());
        ServerLevel level = wearer.serverLevel();
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), wearer.getX(), wearer.getY() + 1.0, wearer.getZ(),
                16, 0.6, 0.5, 0.6, 0.035);
        level.playSound(null, wearer.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65F, 0.92F);
    }

    /** Hardlight Band: a hit taken while the ring is ready and no skin is up raises a short Hardlight Skin that soaks it. */
    private static void onBandHit(LivingEntity victim, DamageSource source, float amount) {
        if (!Feature.ACCESSORIES.on()) return;
        if (!(victim instanceof ServerPlayer wearer) || wearer instanceof FakePlayer || !wearer.isAlive()
                || amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || wearer.hasEffect(ModEffects.HARDLIGHT_SKIN)) return;
        Item band = ModItems.HARDLIGHT_BAND.get();
        if (wearer.getCooldowns().isOnCooldown(band) || !isWearingCurio(wearer, band)) return;
        HardlightBandData settings = BuiltInRegistries.ITEM.wrapAsHolder(band).getData(PrismaticDataMaps.HARDLIGHT_BAND);
        if (settings == null) settings = HardlightBandData.DEFAULT;
        wearer.addEffect(new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, settings.durationTicks(), settings.amplifier()));
        if (settings.cooldownTicks() > 0) wearer.getCooldowns().addCooldown(band, settings.cooldownTicks());
        wearer.serverLevel().playSound(null, wearer.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    private PrismaticCurioEvents() {}
}

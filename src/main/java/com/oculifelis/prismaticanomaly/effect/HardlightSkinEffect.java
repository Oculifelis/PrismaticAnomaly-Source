package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSpellEffectEntity;
import com.oculifelis.prismaticanomaly.network.HardlightSkinStatePayload;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hardlight Skin: a shell of spectrum light holding a damage pool of {@code poolPerLevel} per effect level. Every hit
 * that reaches health (after armor) is soaked from the pool first; magic and Prismatic hits are cut by
 * {@link #MAGIC_CUT} before they reach it. When the pool is spent the shell breaks but the effect stays, and the
 * pool grows back to full once the wearer has gone {@code regrowDelayTicks} without being hit.
 *
 * The pool and the time of the last hit live in the wearer's persistent data. Adding the effect always sets a fresh
 * pool, so a value left behind by an earlier skin is never read.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public class HardlightSkinEffect extends MobEffect {
    public static final String POOL_KEY = PrismaticAnomalyMod.MOD_ID + ":hardlight_pool";
    public static final String HIT_KEY = PrismaticAnomalyMod.MOD_ID + ":hardlight_last_hit";
    /** Share of a magic or Prismatic hit the skin turns away before the rest is soaked. */
    public static final float MAGIC_CUT = 0.4F;
    private static final TagKey<DamageType> PRISMATIC_ELEMENT = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("fundamentum", "element/prismatic"));
    /** Client side: ids of entities whose skin is broken and waiting to grow back. */
    public static final Set<Integer> BROKEN_CLIENT = ConcurrentHashMap.newKeySet();

    public HardlightSkinEffect() {
        // rose violet, so the brewed Hardlight potion reads apart from the cyan Lightweave and Refraction draughts
        super(MobEffectCategory.BENEFICIAL, 0xD46AE0);
    }

    /** The full pool of a skin of this amplifier (level I is amplifier 0). */
    public static float fullPool(int amplifier) {
        return (amplifier + 1) * PrismaticServerConfig.HARDLIGHT_POOL_PER_LEVEL.get().floatValue();
    }

    public static float getPool(LivingEntity entity) {
        MobEffectInstance skin = entity.getEffect(ModEffects.HARDLIGHT_SKIN);
        if (skin == null) return 0.0F;
        CompoundTag data = entity.getPersistentData();
        return data.contains(POOL_KEY) ? data.getFloat(POOL_KEY) : fullPool(skin.getAmplifier());
    }

    public static boolean isMagicOrPrismatic(DamageSource source) {
        return source instanceof SpellDamageSource
                || source.is(Tags.DamageTypes.IS_MAGIC)
                || source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                || source.is(PRISMATIC_ELEMENT)
                || source.is(ModDamageTypes.PRISMATIC_MAGIC)
                || source.is(ModDamageTypes.REFRACTION)
                || source.is(ModDamageTypes.PRISMATIC_BURN)
                || source.is(ModDamageTypes.VOID_BURN);
    }

    private static void sync(LivingEntity entity, boolean intact) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new HardlightSkinStatePayload(entity.getId(), intact));
    }

    /** True while the entity wears a skin whose pool is spent and waiting to grow back. */
    public static boolean isBroken(LivingEntity entity) {
        return entity.hasEffect(ModEffects.HARDLIGHT_SKIN) && getPool(entity) <= 0.05F;
    }

    /**
     * A player who starts seeing an entity that wears a skin learns whether it holds (the state is otherwise sent only
     * on change), so a skin that broke and grew back while the viewer was away is drawn again.
     */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof LivingEntity target
                && target.hasEffect(ModEffects.HARDLIGHT_SKIN)) {
            PacketDistributor.sendToPlayer(viewer, new HardlightSkinStatePayload(target.getId(), !isBroken(target)));
        }
    }

    /** A player who logs in with a broken skin sees it broken on their own body too. */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isBroken(player)) {
            PacketDistributor.sendToPlayer(player, new HardlightSkinStatePayload(player.getId(), false));
        }
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return true;
        CompoundTag data = entity.getPersistentData();
        float full = fullPool(amplifier);
        if (!data.contains(POOL_KEY)) {
            data.putFloat(POOL_KEY, full);
            return true;
        }
        float pool = data.getFloat(POOL_KEY);
        if (pool > full) {
            data.putFloat(POOL_KEY, full);
        } else if (pool < full && level.getGameTime() - data.getLong(HIT_KEY) >= PrismaticServerConfig.HARDLIGHT_REGROW_DELAY.get()) {
            data.putFloat(POOL_KEY, full);
            if (pool <= 0.05F) {
                // the shell reforms with a soft chime
                double x = entity.getX(), y = entity.getY() + entity.getBbHeight() * 0.55, z = entity.getZ();
                level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.3F);
                level.sendParticles(ModParticles.STAR_SPARK.get(), x, y, z, 12, entity.getBbWidth() * 0.45,
                        entity.getBbHeight() * 0.35, entity.getBbWidth() * 0.45, 0.03);
                sync(entity, true);
            }
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    /** Every new or refreshed skin starts with a full pool (or keeps a bigger one it already had). */
    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        MobEffectInstance added = event.getEffectInstance();
        if (added == null || added.getEffect().value() != ModEffects.HARDLIGHT_SKIN.get()) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        CompoundTag data = entity.getPersistentData();
        float pool = fullPool(added.getAmplifier());
        if (event.getOldEffectInstance() != null && data.contains(POOL_KEY)) pool = Math.max(pool, data.getFloat(POOL_KEY));
        data.putFloat(POOL_KEY, pool);
        sync(entity, true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !entity.hasEffect(ModEffects.HARDLIGHT_SKIN)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float amount = event.getNewDamage();
        if (amount <= 0.0F) return;
        CompoundTag data = entity.getPersistentData();
        data.putLong(HIT_KEY, level.getGameTime());
        float pool = getPool(entity);
        if (pool <= 0.05F) return; // broken: the hit only restarts the regrow wait
        if (isMagicOrPrismatic(source)) amount *= 1.0F - MAGIC_CUT;
        float soaked = Math.min(pool, amount);
        pool -= soaked;
        event.setNewDamage(amount - soaked);
        if (entity.hasEffect(ModEffects.LAST_HUE)) {
            // Last Hue's ward diamonds chip as the skin soaks hits
            data.putInt(PrismaticSpellEffectEntity.HUE_CHIPS, data.getInt(PrismaticSpellEffectEntity.HUE_CHIPS) + 1);
        }

        double x = entity.getX(), y = entity.getY() + entity.getBbHeight() * 0.55, z = entity.getZ();
        double w = entity.getBbWidth(), h = entity.getBbHeight();
        if (pool <= 0.05F) {
            data.putFloat(POOL_KEY, 0.0F);
            level.playSound(null, x, y, z, ModSounds.REFRACTION_SHATTER.get(), SoundSource.PLAYERS, 1.1F, 1.25F);
            level.playSound(null, x, y, z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.sendParticles(ModParticles.STAR_SPARK.get(), x, y, z, 40, w * 0.5, h * 0.4, w * 0.5, 0.18);
            level.sendParticles(ModParticles.NEON_RUNE.get(), x, y, z, 14, w * 0.4, h * 0.35, w * 0.4, 0.06);
            sync(entity, false);
        } else {
            data.putFloat(POOL_KEY, pool);
            level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.9F, 1.5F);
            level.sendParticles(ModParticles.STAR_SPARK.get(), x, y, z, 6, w * 0.4, h * 0.3, w * 0.4, 0.05);
        }
    }
}

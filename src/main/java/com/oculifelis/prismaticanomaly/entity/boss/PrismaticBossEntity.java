package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.datamap.BossStatsData;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public abstract class PrismaticBossEntity extends Monster {
    private static final BossEvent.BossBarColor[] DEATH_COLORS = {BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarColor.RED, BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.WHITE};

    private DamageSource finalSource;
    private CompoundTag savedSource;
    private UUID lootPlayer;
    private boolean releasingRewards;
    private boolean statsApplied;
    /** Loaded from a save made before the flag above was kept, so the health it has is real. */
    private boolean healthLoaded;

    protected PrismaticBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    protected abstract ServerBossEvent deathBar();
    public abstract BossDeathStyle deathStyle();
    public Vec3 deathCore() { return position().add(0, getBbHeight() * 0.56, 0); }
    public static int buildupStarts() { return PrismaticServerConfig.BOSS_SEIZURE_TICKS.get(); }
    public static int blastTick() { return buildupStarts() + PrismaticServerConfig.BOSS_BUILDUP_TICKS.get(); }
    public static int whitePointTick() { return blastTick() - PrismaticServerConfig.BOSS_POINT_HOLD_TICKS.get(); }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // the bosses are far taller than a room and fly through tight spaces: a ceiling must never smother them
        return isDeadOrDying() || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !isDeadOrDying() && super.isPushable();
    }

    @Override
    public void travel(Vec3 input) {
        if (!isDeadOrDying()) super.travel(input);
    }

    @Override
    public void checkDespawn() {
        if (!isDeadOrDying()) super.checkDespawn();
    }

    /** A summoned boss waits for its player however far they go; only one a pack lets spawn by itself leaves like any mob. */
    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return getSpawnType() == MobSpawnType.NATURAL && super.removeWhenFarAway(distanceSqr);
    }

    /** Sets the numbers of the boss stats data map once in a boss's life, so a reload never heals it. */
    protected void applyStatsOnce(BossStatsData stats) {
        if (statsApplied || level().isClientSide) return;
        statsApplied = true;
        setBase(Attributes.MAX_HEALTH, stats.maxHealth());
        setBase(Attributes.ARMOR, stats.armor());
        setBase(Attributes.ARMOR_TOUGHNESS, stats.armorToughness());
        setBase(Attributes.ATTACK_DAMAGE, stats.attackDamage());
        if (!healthLoaded) setHealth(getMaxHealth());
    }

    private void setBase(Holder<Attribute> attribute, double value) {
        if (getAttribute(attribute) != null) getAttribute(attribute).setBaseValue(value);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        // The normal death path still dispatches the death event and rules. Only its rewards are deferred.
        finalSource = source;
        if (lastHurtByPlayer != null && lastHurtByPlayerTime > 0) lootPlayer = lastHurtByPlayer.getUUID();
    }

    @Override
    protected boolean isAlwaysExperienceDropper() {
        return releasingRewards && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        hurtTime = 0;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        dead = true;

        BossDeathStyle style = deathStyle();
        int end = style.endTick();
        ServerBossEvent bar = deathBar();
        bar.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(Math.max(0, 1 - deathTime / (float) end));
        bar.setColor(DEATH_COLORS[(deathTime / 4) % DEATH_COLORS.length]);

        Vec3 core = deathCore();
        switch (style) {
            case CHOIR -> choirCues(level, core);
            case HYPERFOLD -> hyperfoldCues(level, core);
            case FACETS -> facetsCues(level, core);
        }

        if (deathTime >= end) {
            PrismaticBossDeathBurstEntity.spawn(level, this);
            switch (style) {
                case CHOIR -> {
                    cue(level, core, SoundEvents.BELL_RESONATE, 2.6F, 0.8F);
                    cue(level, core, SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.2F);
                }
                case HYPERFOLD -> {
                    cue(level, core, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.8F, 1.7F);
                    cue(level, core, SoundEvents.CHAIN_BREAK, 2.0F, 0.9F);
                }
                case FACETS -> {
                    cue(level, core, ModSounds.SUPERNOVA_DETONATE.get(), 3.7F, 0.72F);
                    cue(level, core, SoundEvents.GENERIC_EXPLODE.value(), 3.2F, 0.56F);
                    cue(level, core, SoundEvents.GLASS_BREAK, 2.8F, 1.32F);
                    cue(level, core, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.9F, 0.65F);
                }
            }
            releaseRewards(level);
            remove(RemovalReason.KILLED);
        }
    }

    private void choirCues(ServerLevel level, Vec3 core) {
        int sun = BossDeathStyle.choirBlackSunStart();
        int end = BossDeathStyle.CHOIR.endTick();
        if (deathTime == 1) {
            cue(level, core, ModSounds.CHOIR_PHASE.get(), 2.1F, 0.55F);
            cue(level, core, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.7F);
        }
        if (deathTime == sun) {
            cue(level, core, SoundEvents.BEACON_DEACTIVATE, 2.6F, 0.55F);
            cue(level, core, SoundEvents.CONDUIT_DEACTIVATE, 2.2F, 0.8F);
        }
        if (deathTime == end - 5) cue(level, core, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.8F, 0.75F);
    }

    private void hyperfoldCues(ServerLevel level, Vec3 core) {
        int edge = BossDeathStyle.hyperfoldEdgeOnStart();
        int line = BossDeathStyle.hyperfoldLineStart();
        if (deathTime == 1) cue(level, core, ModSounds.HYPERFOLD_SHIFT.get(), 2.1F, 0.55F);
        if (deathTime == edge) cue(level, core, SoundEvents.ENDERMAN_TELEPORT, 0.9F, 1.6F);
        if (deathTime == line) cue(level, core, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.5F);
    }

    /** The Thousand Facets keeps the shared seizure, vortex and blast cues. */
    private void facetsCues(ServerLevel level, Vec3 core) {
        int build = buildupStarts();
        if (deathTime == 1 || deathTime == build / 2) {
            cue(level, core, SoundEvents.GLASS_BREAK, 2.4F, deathTime == 1 ? 0.7F : 1.1F);
            cue(level, core, ModSounds.CHOIR_PHASE.get(), 2.1F, deathTime == 1 ? 0.7F : 1.55F);
            cue(level, core, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 1.45F);
        }
        if (deathTime == build) {
            cue(level, core, ModSounds.SUPERNOVA_CHARGE.get(), 2.4F, 0.74F);
            cue(level, core, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.58F);
        }
        if (deathTime == whitePointTick()) cue(level, core, SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F, 1.6F);
    }

    private void releaseRewards(ServerLevel level) {
        if (finalSource == null && savedSource == null) return;
        DamageSource source = finalSource != null ? finalSource : restoreSource(level);
        finalSource = null;
        savedSource = null;
        Player player = lootPlayer == null ? null : level.getPlayerByUUID(lootPlayer);
        if (player != null) {
            lastHurtByPlayer = player;
            lastHurtByPlayerTime = 1;
        }
        releasingRewards = true;
        try {
            super.dropAllDeathLoot(level, source);
        } finally {
            releasingRewards = false;
        }
    }

    protected static void cue(ServerLevel level, Vec3 origin, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StatsApplied", statsApplied);
        if (finalSource != null) tag.put("PrismaticDeathSource", saveSource(finalSource));
        else if (savedSource != null) tag.put("PrismaticDeathSource", savedSource);
        if (lootPlayer != null) tag.putUUID("PrismaticLootPlayer", lootPlayer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        statsApplied = tag.getBoolean("StatsApplied");
        healthLoaded = tag.contains("Health") && !tag.contains("StatsApplied");
        if (tag.contains("PrismaticDeathSource")) savedSource = tag.getCompound("PrismaticDeathSource");
        if (tag.hasUUID("PrismaticLootPlayer")) lootPlayer = tag.getUUID("PrismaticLootPlayer");
    }

    private static CompoundTag saveSource(DamageSource source) {
        CompoundTag tag = new CompoundTag();
        source.typeHolder().unwrapKey().ifPresent(key -> tag.putString("Type", key.location().toString()));
        if (source.getDirectEntity() != null) tag.putUUID("Direct", source.getDirectEntity().getUUID());
        if (source.getEntity() != null) tag.putUUID("Attacker", source.getEntity().getUUID());
        Vec3 position = source.sourcePositionRaw();
        if (position != null) {
            tag.putDouble("X", position.x);
            tag.putDouble("Y", position.y);
            tag.putDouble("Z", position.z);
        }
        return tag;
    }

    private DamageSource restoreSource(ServerLevel level) {
        ResourceLocation type = ResourceLocation.tryParse(savedSource.getString("Type"));
        var registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        var holder = type == null ? damageSources().genericKill().typeHolder()
                : registry.getHolder(type).<Holder<DamageType>>map(value -> value)
                        .orElse(damageSources().genericKill().typeHolder());
        Entity direct = savedSource.hasUUID("Direct") ? level.getEntity(savedSource.getUUID("Direct")) : null;
        Entity attacker = savedSource.hasUUID("Attacker") ? level.getEntity(savedSource.getUUID("Attacker")) : null;
        Vec3 pos = savedSource.contains("X") ? new Vec3(savedSource.getDouble("X"), savedSource.getDouble("Y"), savedSource.getDouble("Z")) : null;
        return new DamageSource(holder, direct, attacker, pos);
    }
}

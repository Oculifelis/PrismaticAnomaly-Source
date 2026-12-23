package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.AstralBladeProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.StarlightCanopyEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class StarlightDelugeSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(18)
            .build();

    public StarlightDelugeSpell() {
        super("starlight_deluge");
        this.manaCostPerLevel = 6;
        this.baseManaCost = 32;
        this.baseSpellPower = 12;
        this.spellPowerPerLevel = 3;
        this.castTime = 120;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.CONTINUOUS; }

    @Override
    public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.STARLIGHT_DELUGE_CHORD.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_CONTINUOUS_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.15F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", "16.0")
        );
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        // Keep the vault over the caster's aim every tick, not only on the half-second volleys.
        Vec3 aim = level.isClientSide ? null : SpellTargeting.groundTarget(level, entity, 36.0, 16.0);
        if (aim != null) StarlightCanopyEntity.getOrCreate(level, entity, aim.add(0, StarlightCanopyEntity.HEIGHT, 0), 16.5F);
        super.onServerCastTick(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData, boolean cancelled) {
        StarlightCanopyEntity.releaseFor(level, entity);
        super.onServerCastComplete(level, spellLevel, entity, playerMagicData, cancelled);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level.isClientSide) return;
        Vec3 targetCenter = SpellTargeting.groundTarget(level, entity, 36.0, 16.0);
        if (targetCenter == null) {
            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }

        float bladeDamage = getScaledDamage(spellLevel, entity, 1.15F);
        int bladesPerWave = 3 + Math.min(3, spellLevel / 2); // 3 to 6 blades per wave!

        // Find all hostile targets inside a 18-block killzone around the target point
        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(targetCenter, targetCenter).inflate(18.0),
                e -> e != entity && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e));

        // Open / sustain the colossal 12-Gate Reality Marble Vault overhead
        if (!level.isClientSide) {
            StarlightCanopyEntity.getOrCreate(level, entity, targetCenter.add(0, StarlightCanopyEntity.HEIGHT, 0), 16.5F);
        }

        // Launch a multi-blade Gate of Babylon / Unlimited Blade Works volley!
        for (int i = 0; i < bladesPerWave; i++) {
            double gateAngle = level.random.nextDouble() * Math.PI * 2.0;
            double gateRadius = 4.5 + level.random.nextDouble() * 10.5;
            double spawnX = targetCenter.x + Math.cos(gateAngle) * gateRadius;
            double spawnY = targetCenter.y + 8.5 + level.random.nextDouble() * 5.5;
            double spawnZ = targetCenter.z + Math.sin(gateAngle) * gateRadius;
            Vec3 spawnPos = new Vec3(spawnX, spawnY, spawnZ);

            Vec3 aimPoint;
            if (!enemies.isEmpty() && level.random.nextFloat() < 0.78F) {
                LivingEntity chosen = enemies.get(level.random.nextInt(enemies.size()));
                aimPoint = chosen.getBoundingBox().getCenter().add(
                        (level.random.nextDouble() - 0.5) * 1.2, 0.0, (level.random.nextDouble() - 0.5) * 1.2);
            } else {
                aimPoint = targetCenter.add(
                        (level.random.nextDouble() - 0.5) * 18.0, 0.0, (level.random.nextDouble() - 0.5) * 18.0);
            }

            Vec3 dir = aimPoint.subtract(spawnPos).normalize();
            int variant = level.random.nextInt(6);
            int delay = 6 + level.random.nextInt(8);
            boolean detonate = (i == 0 && entity.tickCount % 3 == 0);

            AstralBladeProjectile blade = new AstralBladeProjectile(level, entity, bladeDamage, dir, variant, 1.15F, delay, detonate);
            blade.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            level.addFreshEntity(blade);
        }

        // Noble Phantasm Colossal Greatsword Finisher every 18 ticks!
        if (entity.tickCount % 18 == 0) {
            Vec3 apex = targetCenter.add(0, 16.0, 0);
            Vec3 aim = enemies.isEmpty() ? targetCenter : enemies.get(0).position();
            Vec3 dir = aim.subtract(apex).normalize();
            AstralBladeProjectile colossal = new AstralBladeProjectile(level, entity, bladeDamage * 2.6F, dir, 1, 2.85F, 14, true);
            colossal.setPos(apex.x, apex.y, apex.z);
            level.addFreshEntity(colossal);
        }

        if (level instanceof ServerLevel sl) {
            sl.playSound(null, targetCenter.x, targetCenter.y + 10.0, targetCenter.z, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 0.6F + sl.random.nextFloat() * 0.2F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), targetCenter.x, targetCenter.y + 12.0, targetCenter.z, 26, 10.0, 3.0, 10.0, 0.10);
            sl.sendParticles(ModParticles.NEON_RUNE.get(), targetCenter.x, targetCenter.y + 2.0, targetCenter.z, 14, 9.0, 1.5, 9.0, 0.08);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}

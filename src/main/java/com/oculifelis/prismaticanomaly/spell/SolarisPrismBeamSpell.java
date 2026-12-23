package com.oculifelis.prismaticanomaly.spell;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import com.oculifelis.prismaticanomaly.entity.spell.SolarisPrismBeamEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticAfterburnEntity;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity;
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
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.List;
import java.util.Optional;

public class SolarisPrismBeamSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(2)
            .build();

    public SolarisPrismBeamSpell() {
        super("solaris_prism_beam");
        this.manaCostPerLevel = 2;
        this.baseManaCost = 12;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.INSTANT; }

    @Override
    public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.SOLARIS_PRISM_BEAM.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.5F), 1)),
                Component.translatable("ui.irons_spellbooks.distance", "48")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle().normalize();
        float dmg = getScaledDamage(spellLevel, entity, 1.5F);
        Vec3 start = eye;
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(48.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        Vec3 end = hit.getLocation();
        boolean blockAtEnd = hit.getType() == HitResult.Type.BLOCK;
        // A linked Gallery of Angles mirror in the path bends the beam out of its partner.
        GalleryMirrorEntity.Bend bend = level instanceof ServerLevel sl0 ? GalleryMirrorEntity.bend(sl0, entity, eye, end) : null;
        Vec3 bentEnd = null;
        if (bend != null) {
            end = bend.entry();
            double left = Math.max(4.0, 48.0 - eye.distanceTo(end));
            BlockHitResult out = level.clip(new ClipContext(bend.exitStart(), bend.exitStart().add(bend.exitDir().scale(left)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            bentEnd = out.getLocation();
            blockAtEnd = out.getType() == HitResult.Type.BLOCK;
            bend.exitMirror().showBeam(bentEnd.distanceTo(bend.exitStart()), 0xFFD86B);
        }
        Vec3 finalEnd = bentEnd != null ? bentEnd : end;
        if (!level.isClientSide) { SolarisPrismBeamEntity.getOrCreate(level, entity, (float) Math.max(bend != null ? 1.0 : 4.0, end.distanceTo(start))); }
        if (!level.isClientSide && blockAtEnd) {
            PrismaticAfterburnEntity.spawn(level, finalEnd.x, finalEnd.y, finalEnd.z, 4.0F, 130, 0xFFD86B, PrismaticAfterburnEntity.STYLE_STARLIGHT_CRATER);
        }
        if (level instanceof ServerLevel sl) {
            java.util.Set<LivingEntity> struck = new java.util.HashSet<>();
            burnAlong(sl, entity, eye, look, end.distanceTo(eye), 1.5, dmg, struck);
            if (bend != null) burnAlong(sl, entity, bend.exitStart(), bend.exitDir(), bentEnd.distanceTo(bend.exitStart()), 0.5, dmg, struck);
            sl.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.5F + sl.random.nextFloat() * 0.1F);
            sl.playSound(null, finalEnd.x, finalEnd.y, finalEnd.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.4F, 0.6F);
            if (blockAtEnd) {
                sl.playSound(null, finalEnd.x, finalEnd.y, finalEnd.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
                sl.sendParticles(ParticleTypes.LAVA, finalEnd.x, finalEnd.y, finalEnd.z, 4, 0.3, 0.2, 0.3, 0.0);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, finalEnd.x, finalEnd.y + 0.3, finalEnd.z, 6, 0.4, 0.3, 0.4, 0.02);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private void burnAlong(ServerLevel sl, LivingEntity entity, Vec3 from, Vec3 dir, double reach, double skip, float dmg, java.util.Set<LivingEntity> struck) {
        for (double d = skip; d <= reach; d += 0.75) {
            Vec3 p = from.add(dir.scale(d));
            if (((int) (d / 0.75)) % 3 == 0) {
                sl.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y, p.z, 1, 0.08, 0.08, 0.08, 0);
            }
            AABB hitBox = new AABB(p, p).inflate(1.1);
            for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, hitBox, e -> e != entity && e.isAlive() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e))) {
                if (struck.add(target)) {
                    DamageSources.applyDamage(target, dmg, getDamageSource(entity));
                    target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60));
                    sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
                }
            }
        }
    }
}

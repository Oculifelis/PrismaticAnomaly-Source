package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class StarshardVolleySpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(4)
            .build();

    public StarshardVolleySpell() {
        super("starshard_volley");
        this.manaCostPerLevel = 6;
        this.baseManaCost = 36;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.STARSHARD_SPARKLE.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.75F), 1)),
                Component.translatable("ui.irons_spellbooks.projectile_count", 4 + Math.min(3, spellLevel))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            int count = 4 + Math.min(3, spellLevel); // 5 to 7 staggered homing crystals!
            float dmg = getScaledDamage(spellLevel, entity, 0.75F);
            Vec3 look = entity.getLookAngle().normalize();
            Vec3 right = new Vec3(-look.z, 0, look.x);
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            right = right.normalize();

            for (int i = 0; i < count; i++) {
                float frac = (count > 1) ? ((float) i / (count - 1) - 0.5F) * 2.0F : 0.0F;
                double arcAng = frac * Math.PI * 0.48;
                Vec3 offset = right.scale(Math.sin(arcAng) * 1.45)
                        .add(0, Math.cos(arcAng) * 0.85 + 0.35, 0)
                        .subtract(look.scale(0.35));
                Vec3 spawnPos = entity.getEyePosition().add(offset);
                Vec3 launchDir = look.yRot((float) (-frac * 0.16)).normalize().scale(1.65);

                StarshardProjectile shard = new StarshardProjectile(level, entity, dmg);
                shard.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                shard.setStaggeredLaunch(i * 2, launchDir);
                level.addFreshEntity(shard);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}

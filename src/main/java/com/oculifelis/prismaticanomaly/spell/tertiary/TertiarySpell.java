package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.spell.AbstractPrismaticSpell;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.ArrayList;
import java.util.List;

/** The fourth-ring spells: legendary, three levels, numbers from {@link TertiaryTuning}. */
public abstract class TertiarySpell extends AbstractPrismaticSpell {
    private final String name;
    private final DefaultConfig config;

    protected TertiarySpell(String id, int cooldownSeconds, int baseMana, int manaPerLevel, int basePower, int powerPerLevel) {
        super(id);
        this.name = id;
        this.config = new DefaultConfig()
                .setMinRarity(SpellRarity.LEGENDARY)
                .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
                .setMaxLevel(3)
                .setCooldownSeconds(cooldownSeconds)
                .build();
        this.baseManaCost = baseMana;
        this.manaCostPerLevel = manaPerLevel;
        this.baseSpellPower = basePower;
        this.spellPowerPerLevel = powerPerLevel;
    }

    @Override public DefaultConfig getDefaultConfig() { return config; }

    public String name() { return name; }

    protected float tune(String field, double fallback) {
        return TertiaryTuning.f(name, field, fallback);
    }

    protected int tuneInt(String field, int fallback) {
        return TertiaryTuning.i(name, field, fallback);
    }

    /** Damage of one hit: spell power times the datapack multiplier for {@code field}. */
    public float damage(int spellLevel, LivingEntity caster, String field, double fallback) {
        return getScaledDamage(spellLevel, caster, tune(field, fallback));
    }

    protected List<MutableComponent> info(int spellLevel, LivingEntity caster, String damageField, double fallback, String range) {
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(Component.translatable("ui.irons_spellbooks.damage",
                Utils.stringTruncation(damage(spellLevel, caster, damageField, fallback), 1)));
        if (range != null) lines.add(Component.translatable("ui.irons_spellbooks.distance", range));
        return lines;
    }

    /** Where the caster is looking, stopped by blocks; {@code reach} along the look line when nothing is hit. */
    public static Vec3 aimPoint(LivingEntity caster, double reach) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(reach));
        BlockHitResult hit = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
    }

    /** The ground under the aim point: the aim point dropped onto the first solid surface below it (up to 24 blocks). */
    public static Vec3 aimGround(LivingEntity caster, double reach) {
        Vec3 aim = aimPoint(caster, reach);
        BlockHitResult down = caster.level().clip(new ClipContext(aim.add(0, 0.5, 0), aim.add(0, -24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, caster));
        return down.getType() == HitResult.Type.BLOCK ? down.getLocation() : aim;
    }
}

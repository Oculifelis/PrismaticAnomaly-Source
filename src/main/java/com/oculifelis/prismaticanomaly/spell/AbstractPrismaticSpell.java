package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public abstract class AbstractPrismaticSpell extends AbstractSpell {
    private final ResourceLocation spellId;

    protected AbstractPrismaticSpell(String id) {
        this.spellId = PrismaticAnomalyMod.id(id);
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public boolean requiresLearning() {
        return switch (PrismaticServerConfig.PRISMATIC_UNLOCK_MODE.get()) {
            case NONE -> false;
            case HIGH_TIER_ONLY -> {
                SpellRarity r = getDefaultConfig().minRarity;
                yield r == SpellRarity.EPIC || r == SpellRarity.LEGENDARY;
            }
            case ALL -> true;
        };
    }

    @Override
    public boolean allowLooting() {
        return PrismaticServerConfig.ALLOW_ADDON_SCROLL_LOOTING.get();
    }

    protected float getScaledDamage(int spellLevel, LivingEntity caster, float multiplier) {
        return (float) (getSpellPower(spellLevel, caster) * multiplier * PrismaticServerConfig.GLOBAL_DAMAGE_MULTIPLIER.get());
    }
}

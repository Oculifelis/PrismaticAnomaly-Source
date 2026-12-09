package com.oculifelis.prismaticanomaly.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.prismaticanomaly.registry.ModLootModifiers;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * Writes one named spell onto a scroll at a random level in [min_level, max_level]. Unlike Iron's randomize_spell this
 * also works for spells kept out of random loot, so a spell can be found in exactly the tables that name it.
 */
public class SetScrollSpellFunction extends LootItemConditionalFunction {
    public static final MapCodec<SetScrollSpellFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(
            ResourceLocation.CODEC.fieldOf("spell").forGetter(f -> f.spell),
            Codec.INT.optionalFieldOf("min_level", 1).forGetter(f -> f.minLevel),
            Codec.INT.optionalFieldOf("max_level", 1).forGetter(f -> f.maxLevel)
    )).apply(instance, SetScrollSpellFunction::new));

    private final ResourceLocation spell;
    private final int minLevel, maxLevel;

    protected SetScrollSpellFunction(List<LootItemCondition> conditions, ResourceLocation spell, int minLevel, int maxLevel) {
        super(conditions);
        this.spell = spell;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        AbstractSpell chosen = SpellRegistry.getSpell(spell);
        if (chosen == null || chosen == SpellRegistry.none() || !chosen.isEnabled()) return ItemStack.EMPTY;
        int top = Math.max(1, Math.min(maxLevel, chosen.getMaxLevel()));
        int low = Mth.clamp(minLevel, 1, top);
        int level = low + (top > low ? context.getRandom().nextInt(top - low + 1) : 0);
        ISpellContainer.createScrollContainer(chosen, level, stack);
        return stack;
    }

    @Override
    public LootItemFunctionType<? extends LootItemConditionalFunction> getType() {
        return ModLootModifiers.SET_SCROLL_SPELL.get();
    }
}

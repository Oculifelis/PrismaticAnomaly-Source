package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/** The Facet Gauntlets: mended with a Prismatic Rune and enchanted like the mod's whips. */
public final class FacetGauntletsItem extends PrismaticTooltipItem {
    public FacetGauntletsItem(String tooltipKey, Properties properties) {
        super(tooltipKey, properties);
    }

    @Override public int getEnchantmentValue() { return 14; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.PRISMATIC_RUNE.get());
    }
}

package com.oculifelis.prismaticanomaly.item;

import io.redspace.ironsspellbooks.item.curios.SimpleDescriptiveCurio;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.List;

public class PrismaticCurioItem extends SimpleDescriptiveCurio {
    private final String tooltipKey;

    public PrismaticCurioItem(String slotIdentifier, String tooltipKey, AttributeContainer... attributes) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), slotIdentifier);
        this.tooltipKey = tooltipKey;
        this.withAttributes(slotIdentifier, attributes);
    }

    /** Iron's puts these lines under the "When worn" header; its default reads item.<id>.desc, which this mod does not use. */
    @Override
    public List<Component> getDescriptionLines(ItemStack stack) {
        return List.of(Component.translatable(tooltipKey).withStyle(ChatFormatting.AQUA));
    }
}

package com.oculifelis.prismaticanomaly.item;

import com.fundamentum.thrown.ThrownWeaponItem;
import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardsThrownEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Facet Shards: a Fundamentum thrown weapon that splits into a fan of smaller shards on its first hit. */
public class FacetShardsItem extends ThrownWeaponItem {
    public FacetShardsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ThrownWeapons.throwFrom(level, player, hand, FacetShardsThrownEntity::new);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.facet_shards").withStyle(ChatFormatting.AQUA));
    }
}

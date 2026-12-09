package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

public class PrismaticManuscriptItem extends Item {
    public PrismaticManuscriptItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            com.oculifelis.prismaticanomaly.client.gui.PrismaticScreens.openUnlock(hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Spells this manuscript can teach, in registry order (the screen lays its nodes out in this order). */
    public static List<AbstractSpell> learnableSpells() {
        List<AbstractSpell> list = new ArrayList<>();
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> holder : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = holder.get();
            if (spell.isEnabled() && spell.requiresLearning()) list.add(spell);
        }
        return list;
    }

    /** Server side of the unlock screen: checks the held manuscript and the spell, then teaches it. */
    public static void learnFromScreen(ServerPlayer player, InteractionHand hand, String spellId) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof PrismaticManuscriptItem) || stack.isEmpty()) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        AbstractSpell chosen = null;
        for (AbstractSpell spell : learnableSpells()) {
            if (spell.getSpellId().equals(spellId)) chosen = spell;
        }
        if (chosen == null) return;
        SyncedSpellData synced = MagicData.getPlayerMagicData(player).getSyncedData();
        if (synced.isSpellLearned(chosen)) return;
        AbstractSpell need = com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryRing.missing(player, chosen);
        if (need != null) {
            player.displayClientMessage(Component.translatable("ui.prismatic_anomaly.unlock_requires",
                    Component.translatable(need.getComponentId())).withStyle(ChatFormatting.RED), true);
            return;
        }

        synced.learnSpell(chosen);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        sl.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9F, 1.25F);
        sl.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.6F, 0.9F);
        sl.sendParticles(ModParticles.NEON_RUNE.get(), player.getX(), player.getY() + 1.2, player.getZ(), 32, 0.7, 0.9, 0.7, 0.12);
        sl.sendParticles(ModParticles.STAR_SPARK.get(), player.getX(), player.getY() + 1.2, player.getZ(), 24, 0.6, 0.8, 0.6, 0.14);

        Component spellName = chosen.getDisplayName(player).copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
        player.displayClientMessage(
                Component.translatable("message.prismatic_anomaly.manuscript_learned", spellName).withStyle(ChatFormatting.LIGHT_PURPLE),
                false
        );

        AdvancementHolder adv = player.server.getAdvancements().get(PrismaticAnomalyMod.id("unravel_anomaly"));
        if (adv != null) {
            player.getAdvancements().award(adv, "learned_spell");
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.prismatic_manuscript").withStyle(ChatFormatting.AQUA));
    }
}

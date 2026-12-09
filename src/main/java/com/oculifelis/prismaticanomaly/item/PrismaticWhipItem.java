package com.oculifelis.prismaticanomaly.item;

import com.fundamentum.whip.WhipFx;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.datamap.PrismaticGearData;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class PrismaticWhipItem extends Item {
    public enum Whip { STARTHREAD, PRISM_CHAIN, CHOIR_LASH }

    private final Whip whip;

    public PrismaticWhipItem(Whip whip, Properties properties) {
        super(properties);
        this.whip = whip;
    }

    @Override public boolean isEnchantable(ItemStack stack) { return stack.getCount() == 1; }
    @Override public int getEnchantmentValue() { return 14; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(switch (whip) {
            case STARTHREAD -> ModItems.PRISMATIC_RUNE.get();
            case PRISM_CHAIN -> ModItems.PRISMATIC_ICHOR.get();
            case CHOIR_LASH -> ModItems.FOLDED_CORE.get();
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (whip != Whip.STARTHREAD || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            var world = server.serverLevel();
            Vec3 origin = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            for (var target : WhipFx.hostilesNear(server, origin, 5)) {
                Vec3 point = target.getBoundingBox().getCenter();
                if (point.subtract(origin).normalize().dot(look) < 0.72 || !player.hasLineOfSight(target)) continue;
                if (target.hurt(level.damageSources().playerAttack(player), 3.0F)) {
                    PrismaticSynergyHandler.applyRefraction(target, 100, 1);
                }
                WhipFx.beam(world, origin.add(0, -0.28, 0), point, 0xCCADDCFF, 0.055F, 5, false);
            }
            for (int i = 0; i < 26; ++i) {
                Vec3 point = origin.add(look.scale(1 + world.random.nextDouble() * 3))
                        .offsetRandom(world.random, 0.7F).add(0, -0.25, 0);
                world.sendParticles(ModParticles.STAR_SPARK.get(), point.x, point.y, point.z, 1, 0.04, 0.04, 0.04, 0.08);
            }
            world.playSound(null, player.blockPosition(), ModSounds.LASH_WHIP.get(), SoundSource.PLAYERS, 0.85F, 1.5F);
            player.getCooldowns().addCooldown(this, PrismaticGearData.of(stack).sparkCooldown());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip." + PrismaticAnomalyMod.MOD_ID + "." + whip.name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(ChatFormatting.AQUA));
    }
}

package com.oculifelis.prismaticanomaly.item;

import net.minecraft.world.Difficulty;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import com.oculifelis.prismaticanomaly.rift.PrismaticRift;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

public class RiftResonatorItem extends Item {
    public RiftResonatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (serverLevel.getDifficulty() == Difficulty.PEACEFUL) {
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("message.prismatic_anomaly.boss_refused.peaceful")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos().above(2);
        TheChoirOfTheRiftEntity boss = ModEntities.THE_CHOIR_OF_THE_RIFT.get().create(serverLevel);
        if (boss == null) {
            return InteractionResult.PASS;
        }
        boss.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        boss.beginSummoning();
        if (!serverLevel.addFreshEntity(boss)) {
            return InteractionResult.FAIL;
        }
        serverLevel.playSound(null, pos, ModSounds.CHOIR_PHASE.get(), SoundSource.HOSTILE, 2.0F, 0.85F);
        serverLevel.sendParticles(ModParticles.PRISMATIC_EYE.get(), pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 35, 1.2, 1.2, 1.2, 0.15);
        serverLevel.sendParticles(ModParticles.STAR_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 60, 1.5, 1.5, 1.5, 0.25);

        Player player = context.getPlayer();
        if (player != null && !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** Raised to the open night sky, it tears the Prismatic Rift open over the world. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        java.util.Optional<String> no = PrismaticRift.start(server, player.blockPosition());
        if (no.isPresent()) {
            player.displayClientMessage(Component.translatable("message.prismatic_anomaly.rift_refused." + no.get())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResultHolder.fail(stack);
        }
        server.playSound(null, player.blockPosition(), ModSounds.CHOIR_PHASE.get(), SoundSource.HOSTILE, 3.0F, 0.6F);
        server.sendParticles(ModParticles.STAR_SPARK.get(), player.getX(), player.getY() + 2.0, player.getZ(), 80, 1.5, 3.0, 1.5, 0.3);
        player.getCooldowns().addCooldown(this, 200);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.prismatic_anomaly.rift_resonator").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (Feature.RIFT_CREATURES.on()) {
            tooltipComponents.add(Component.translatable("tooltip.prismatic_anomaly.rift_resonator.night").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}

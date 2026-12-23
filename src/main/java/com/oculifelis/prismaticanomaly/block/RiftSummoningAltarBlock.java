package com.oculifelis.prismaticanomaly.block;

import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RiftSummoningAltarBlock extends Block {
    /** The stepped altar: a wide foot, the carved body and the lipped top slab (the corner shards are left out). */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(1.5, 3, 1.5, 14.5, 9, 14.5),
            Block.box(0.5, 9, 0.5, 15.5, 11, 15.5));

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
    public RiftSummoningAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean isIchor = stack.is(ModItems.PRISMATIC_ICHOR.get());
        boolean isFoldedCore = stack.is(ModItems.FOLDED_CORE.get());
        boolean isFracturedHeart = stack.is(ModItems.FRACTURED_HEART.get());
        if (!isIchor && !isFoldedCore && !isFracturedHeart) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel sl) {
            // On Peaceful the boss would vanish at once and take the offering with it.
            if (sl.getDifficulty() == Difficulty.PEACEFUL) {
                player.displayClientMessage(Component.translatable("message.prismatic_anomaly.boss_refused.peaceful").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return ItemInteractionResult.FAIL;
            }
            // The offering is spent only once the boss is really in the world (another mod may cancel the spawn).
            if (isIchor) {
                TheChoirOfTheRiftEntity boss = ModEntities.THE_CHOIR_OF_THE_RIFT.get().create(sl);
                if (boss != null) {
                    boss.setPos(pos.getX() + 0.5, pos.getY() + 3.0, pos.getZ() + 0.5);
                    boss.beginSummoning();
                    if (!sl.addFreshEntity(boss)) return ItemInteractionResult.FAIL;
                    spend(stack, player);
                    sl.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.7F);
                    sl.sendParticles(ModParticles.PRISMATIC_EYE.get(), pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5, 45, 1.5, 1.5, 1.5, 0.15);
                    player.displayClientMessage(Component.translatable("message.prismatic_anomaly.altar_awakened").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            } else if (isFracturedHeart) {
                TheThousandFacetsEntity facets = ModEntities.THE_THOUSAND_FACETS.get().create(sl);
                if (facets != null) {
                    facets.setPos(pos.getX() + 0.5, pos.getY() + 3.0, pos.getZ() + 0.5);
                    facets.beginSummoning();
                    if (!sl.addFreshEntity(facets)) return ItemInteractionResult.FAIL;
                    spend(stack, player);
                    sl.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.5F, 0.9F);
                    sl.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
                    sl.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.5F, 0.7F);
                    sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), pos.getX() + 0.5, pos.getY() + 3.0, pos.getZ() + 0.5, 80, 2.5, 2.5, 2.5, 0.2);
                    player.displayClientMessage(Component.translatable("message.prismatic_anomaly.facets_awakened").withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            } else {
                HyperfoldBossEntity hyperfold = ModEntities.THE_HYPERFOLD.get().create(sl);
                if (hyperfold != null) {
                    hyperfold.setPos(pos.getX() + 0.5, pos.getY() + 4.0, pos.getZ() + 0.5);
                    if (!sl.addFreshEntity(hyperfold)) return ItemInteractionResult.FAIL;
                    spend(stack, player);
                    sl.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 4.0F, 0.45F);
                    sl.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.5F, 0.6F);
                    sl.sendParticles(ModParticles.NEON_RUNE.get(), pos.getX() + 0.5, pos.getY() + 2.5, pos.getZ() + 0.5, 75, 2.2, 2.2, 2.2, 0.22);
                    player.displayClientMessage(Component.translatable("message.prismatic_anomaly.hyperfold_awakened").withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.prismatic_anomaly.rift_summoning_altar").withStyle(ChatFormatting.AQUA));
    }

    private static void spend(ItemStack stack, Player player) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }
}

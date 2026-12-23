package com.oculifelis.prismaticanomaly.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.BlockGetter;
import com.mojang.serialization.MapCodec;
import com.oculifelis.prismaticanomaly.block.entity.StarlightCondenserBlockEntity;
import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class StarlightCondenserBlock extends BaseEntityBlock {
    public static final MapCodec<StarlightCondenserBlock> CODEC = simpleCodec(StarlightCondenserBlock::new);

    public StarlightCondenserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StarlightCondenserBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.STARLIGHT_CONDENSER.get(), StarlightCondenserBlockEntity::tick);
    }

    /** Broken or replaced, it leaves the Ichor it had distilled. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof StarlightCondenserBlockEntity be) {
            int count = be.takeAllIchor();
            if (count > 0) popResource(level, pos, new ItemStack(ModItems.PRISMATIC_ICHOR.get(), count));
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StarlightCondenserBlockEntity be) {
            int count = be.takeAllIchor();
            if (count > 0) {
                player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.PRISMATIC_ICHOR.get(), count));
                level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.2F, 1.0F);
                player.displayClientMessage(Component.translatable("message.prismatic_anomaly.condenser_harvest", count).withStyle(ChatFormatting.AQUA), true);
            } else {
                player.displayClientMessage(Component.translatable("message.prismatic_anomaly.condenser_empty").withStyle(ChatFormatting.GRAY), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 2, 15), Block.box(3, 2, 3, 13, 3.5, 13),
            Block.box(4.5, 3.5, 4.5, 11.5, 9, 11.5), Block.box(1, 9, 1, 15, 10.5, 15));

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}

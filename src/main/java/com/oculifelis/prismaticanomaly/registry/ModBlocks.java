package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.block.ConnectedGlassBlock;
import com.oculifelis.prismaticanomaly.block.AuroraBrazierBlock;
import com.oculifelis.prismaticanomaly.block.RefractionPylonBlock;
import com.oculifelis.prismaticanomaly.block.RiftSummoningAltarBlock;
import com.oculifelis.prismaticanomaly.block.StarlightCondenserBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PrismaticAnomalyMod.MOD_ID);
    /** Entries of feature groups that are off land here. This register is never attached, so they never exist. */
    private static final DeferredRegister.Blocks OFF = DeferredRegister.createBlocks(PrismaticAnomalyMod.MOD_ID);

    private static DeferredRegister.Blocks reg(Feature feature) {
        return feature.on() ? BLOCKS : OFF;
    }


    public static final DeferredBlock<Block> RIFT_SUMMONING_ALTAR = reg(Feature.BOSSES).register("rift_summoning_altar",
            () -> new RiftSummoningAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(6.0F, 24.0F).requiresCorrectToolForDrops()
                    .lightLevel(s -> 13).sound(SoundType.AMETHYST).noOcclusion()));

    // --- Functional Blocks ---
    public static final DeferredBlock<Block> REFRACTION_PYLON = reg(Feature.MACHINES).register("refraction_pylon",
            () -> new RefractionPylonBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(4.5F, 16.0F).requiresCorrectToolForDrops()
                    .lightLevel(s -> 12).sound(SoundType.AMETHYST).noOcclusion()));

    public static final DeferredBlock<Block> STARLIGHT_CONDENSER = reg(Feature.MACHINES).register("starlight_condenser",
            () -> new StarlightCondenserBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(4.5F, 16.0F).requiresCorrectToolForDrops()
                    .lightLevel(s -> 10).sound(SoundType.AMETHYST).noOcclusion()));

    public static final DeferredBlock<Block> AURORA_BRAZIER = reg(Feature.MACHINES).register("aurora_brazier",
            () -> new AuroraBrazierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(3.5F, 12.0F).requiresCorrectToolForDrops()
                    .lightLevel(s -> 15).sound(SoundType.AMETHYST).noOcclusion()));

    // --- Harvestable Geode Cluster ---
    public static final DeferredBlock<Block> PRISMATIC_CLUSTER = BLOCKS.register("prismatic_cluster",
            () -> new AmethystClusterBlock(7.0F, 3.0F, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(1.5F).noOcclusion()
                    .lightLevel(s -> 11).sound(SoundType.AMETHYST_CLUSTER)));

    // --- Decorative & Full Architectural Blockset ---
    public static final DeferredBlock<Block> ASTRAL_OBSIDIAN = BLOCKS.register("astral_obsidian",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(12.0F, 120.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final DeferredBlock<Block> CHISELED_ASTRAL_OBSIDIAN = BLOCKS.register("chiseled_astral_obsidian",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(12.0F, 120.0F).requiresCorrectToolForDrops().lightLevel(s -> 7).sound(SoundType.STONE)));

    public static final DeferredBlock<Block> ASTRAL_OBSIDIAN_PILLAR = BLOCKS.register("astral_obsidian_pillar",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(12.0F, 120.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final DeferredBlock<Block> ASTRAL_OBSIDIAN_STAIRS = BLOCKS.register("astral_obsidian_stairs",
            () -> new StairBlock(ASTRAL_OBSIDIAN.get().defaultBlockState(), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(12.0F, 120.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final DeferredBlock<Block> ASTRAL_OBSIDIAN_SLAB = BLOCKS.register("astral_obsidian_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(12.0F, 120.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final DeferredBlock<Block> ASTRAL_OBSIDIAN_WALL = BLOCKS.register("astral_obsidian_wall",
            () -> new WallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(12.0F, 120.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final DeferredBlock<Block> PRISMATIC_CRYSTAL_BLOCK = BLOCKS.register("prismatic_crystal_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(3.5F, 10.0F).requiresCorrectToolForDrops().lightLevel(s -> 12).sound(SoundType.AMETHYST)));

    public static final DeferredBlock<Block> LUMINOUS_PRISM_LAMP = BLOCKS.register("luminous_prism_lamp",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(2.5F, 8.0F).lightLevel(s -> 15).sound(SoundType.GLASS)));

    public static final DeferredBlock<Block> REFRACTED_GLASS = BLOCKS.register("refracted_glass",
            () -> new ConnectedGlassBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(1.2F)
                    .noOcclusion()
                    .lightLevel(s -> 5)
                    .sound(SoundType.GLASS)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    private ModBlocks() {}
}

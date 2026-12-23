package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.item.ChoirRegaliaArmorItem;
import com.oculifelis.prismaticanomaly.item.PrismaticWhipItem;
import com.oculifelis.prismaticanomaly.item.RefractedSpearItem;
import com.oculifelis.prismaticanomaly.item.AstralCelebrantArmorItem;
import com.oculifelis.prismaticanomaly.item.PrismaticBossBagItem;
import com.oculifelis.prismaticanomaly.item.PrismaticCurioItem;
import com.oculifelis.prismaticanomaly.item.PrismaticManuscriptItem;
import com.oculifelis.prismaticanomaly.item.PrismaticUpgradeOrbItem;
import com.oculifelis.prismaticanomaly.item.PrismweaverArmorItem;
import com.oculifelis.prismaticanomaly.item.BottledStarlightItem;
import com.oculifelis.prismaticanomaly.item.ElixirOfRefractionItem;
import com.oculifelis.prismaticanomaly.item.FacetGauntletsItem;
import com.oculifelis.prismaticanomaly.item.FacetShardsItem;
import com.oculifelis.prismaticanomaly.item.PrismaticTooltipItem;
import com.oculifelis.prismaticanomaly.item.RefractedGreatswordItem;
import com.oculifelis.prismaticanomaly.item.SpectrumLongbowItem;
import com.oculifelis.prismaticanomaly.item.RiftResonatorItem;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellDataRegistryHolder;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.UniqueSpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.item.weapons.StaffItem;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PrismaticAnomalyMod.MOD_ID);
    /** Items of feature groups that are off land here. This register is never attached, so they never exist. */
    private static final DeferredRegister.Items OFF = DeferredRegister.createItems(PrismaticAnomalyMod.MOD_ID);

    private static DeferredRegister.Items items(Feature feature) {
        return feature.on() ? ITEMS : OFF;
    }

    /** An item the Rift Summoning Altar takes; it says so while there is an altar. */
    private static Item offering(String tooltip, Item.Properties properties) {
        return Feature.BOSSES.on() ? new PrismaticTooltipItem(tooltip, properties) : new Item(properties);
    }

    public static final DeferredItem<Item> PRISMATIC_ICHOR = ITEMS.register("prismatic_ichor",
            () -> offering("tooltip.prismatic_anomaly.prismatic_ichor", new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<Item> PRISMATIC_FRAGMENT = ITEMS.register("prismatic_fragment",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> PRISMATIC_BOSS_BAG = items(Feature.BOSSES).register("prismatic_boss_bag",
            () -> new PrismaticBossBagItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<Item> PRISMATIC_MANUSCRIPT = ITEMS.register("prismatic_manuscript",
            () -> new PrismaticManuscriptItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> PRISMATIC_RUNE = ITEMS.register("prismatic_rune",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> PRISMATIC_UPGRADE_ORB = ITEMS.register("prismatic_upgrade_orb",
            PrismaticUpgradeOrbItem::new);

    public static final DeferredItem<Item> PRISM_ROD = ITEMS.register("prism_rod",
            () -> new StaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).attributes(
                    ItemAttributeModifiers.builder()
                            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(ModAttributes.PRISMATIC_SPELL_POWER, new AttributeModifier(PrismaticAnomalyMod.id("prism_rod_power"), 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                            .add(AttributeRegistry.MAX_MANA, new AttributeModifier(PrismaticAnomalyMod.id("prism_rod_mana"), 75.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build())));

    public static final DeferredItem<Item> REFRACTED_GREATSWORD = items(Feature.WEAPONS).register("refracted_greatsword",
            () -> new RefractedGreatswordItem(new Item.Properties().rarity(Rarity.EPIC).attributes(
                    net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.DIAMOND, 4, -2.6F)
                            .withModifierAdded(ModAttributes.PRISMATIC_SPELL_POWER, new AttributeModifier(PrismaticAnomalyMod.id("refracted_greatsword_power"), 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND))));

    public static final DeferredItem<Item> STARTHREAD_WHIP = items(Feature.WEAPONS).register("starthread_whip",
            () -> new PrismaticWhipItem(PrismaticWhipItem.Whip.STARTHREAD, new Item.Properties().rarity(Rarity.RARE).durability(285)));
    public static final DeferredItem<ArmorItem> PRISMWEAVER_HOOD = items(Feature.ARMOR).register("prismweaver_hood",
            () -> new PrismweaverArmorItem(ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.RARE).durability(ArmorItem.Type.HELMET.getDurability(24))));
    public static final DeferredItem<ArmorItem> PRISMWEAVER_ROBES = items(Feature.ARMOR).register("prismweaver_robes",
            () -> new PrismweaverArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.RARE).durability(ArmorItem.Type.CHESTPLATE.getDurability(24))));
    public static final DeferredItem<ArmorItem> PRISMWEAVER_LEGGINGS = items(Feature.ARMOR).register("prismweaver_leggings",
            () -> new PrismweaverArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.RARE).durability(ArmorItem.Type.LEGGINGS.getDurability(24))));
    public static final DeferredItem<ArmorItem> PRISMWEAVER_BOOTS = items(Feature.ARMOR).register("prismweaver_boots",
            () -> new PrismweaverArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.RARE).durability(ArmorItem.Type.BOOTS.getDurability(24))));

    public static final DeferredItem<BlockItem> ASTRAL_OBSIDIAN = ITEMS.register("astral_obsidian",
            () -> new BlockItem(ModBlocks.ASTRAL_OBSIDIAN.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CHISELED_ASTRAL_OBSIDIAN = ITEMS.register("chiseled_astral_obsidian",
            () -> new BlockItem(ModBlocks.CHISELED_ASTRAL_OBSIDIAN.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> PRISMATIC_CRYSTAL_BLOCK = ITEMS.register("prismatic_crystal_block",
            () -> new BlockItem(ModBlocks.PRISMATIC_CRYSTAL_BLOCK.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> LUMINOUS_PRISM_LAMP = ITEMS.register("luminous_prism_lamp",
            () -> new BlockItem(ModBlocks.LUMINOUS_PRISM_LAMP.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> REFRACTED_GLASS = ITEMS.register("refracted_glass",
            () -> new BlockItem(ModBlocks.REFRACTED_GLASS.get(), new Item.Properties()));

    public static final DeferredItem<Item> PRISMWEAVER_ACOLYTE_SPAWN_EGG = items(Feature.RIFT_CREATURES).register("prismweaver_acolyte_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.PRISMWEAVER_ACOLYTE, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.ASTRAL_GOLD, new Item.Properties()));

    public static final DeferredItem<Item> FOLDED_CORE = ITEMS.register("folded_core",
            () -> offering("tooltip.prismatic_anomaly.folded_core", new Item.Properties().rarity(Rarity.EPIC)));

    /** The Hyperfold's drop; the core of the Fractured Heart. */
    public static final DeferredItem<Item> UNFOLDED_FACET = items(Feature.BOSSES).register("unfolded_facet",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));

    /** Summons the Thousand Facets at the Rift Summoning Altar. */
    public static final DeferredItem<Item> FRACTURED_HEART = items(Feature.BOSSES).register("fractured_heart",
            () -> new PrismaticTooltipItem("tooltip.prismatic_anomaly.fractured_heart", new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> HALO_OF_THE_CHOIR = items(Feature.ACCESSORIES).register("halo_of_the_choir",
            () -> new PrismaticCurioItem("head", "tooltip.prismatic_anomaly.halo_of_the_choir",
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MANA_REGEN, 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));

    public static final DeferredItem<Item> TESSERACT_CATALYST = items(Feature.ACCESSORIES).register("tesseract_catalyst",
            () -> new PrismaticCurioItem("charm", "tooltip.prismatic_anomaly.tesseract_catalyst",
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.18, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));

    // --- The Thousand Facets drops (Fundamentum gauntlets, thrown weapons and a necklace curio) ---
    /** Fundamentum gauntlets: combo and finisher from data/prismatic_anomaly/fundamentum/gauntlets/facet_gauntlets.json, the shard fist from FacetGear. */
    public static final DeferredItem<Item> FACET_GAUNTLETS = items(Feature.WEAPONS).register("facet_gauntlets",
            () -> new FacetGauntletsItem("tooltip.prismatic_anomaly.facet_gauntlets", new Item.Properties().rarity(Rarity.EPIC).durability(1800).fireResistant().attributes(
                    ItemAttributeModifiers.builder()
                            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 7.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -1.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build())));

    public static final DeferredItem<Item> FACET_SHARDS = items(Feature.WEAPONS).register("facet_shards",
            () -> new FacetShardsItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> HEART_OF_A_THOUSAND_FACETS = items(Feature.ACCESSORIES).register("heart_of_a_thousand_facets",
            () -> new PrismaticCurioItem("necklace", "tooltip.prismatic_anomaly.heart_of_a_thousand_facets",
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.18, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 100.0, AttributeModifier.Operation.ADD_VALUE)));

    /** Fundamentum wings: flight comes from data/prismatic_anomaly/fundamentum/wings/prism_wings.json, the look from PrismWingsLayer. */
    public static final DeferredItem<Item> PRISM_WINGS = items(Feature.ACCESSORIES).register("prism_wings",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<Item> ELIXIR_OF_REFRACTION = ITEMS.register("elixir_of_refraction",
            () -> new ElixirOfRefractionItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> BOTTLED_STARLIGHT = ITEMS.register("bottled_starlight",
            () -> new BottledStarlightItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> SPECTRUM_LONGBOW = items(Feature.WEAPONS).register("spectrum_longbow",
            () -> new SpectrumLongbowItem(new Item.Properties().durability(650).rarity(Rarity.EPIC)));

    public static final DeferredItem<BlockItem> REFRACTION_PYLON = items(Feature.MACHINES).register("refraction_pylon",
            () -> new BlockItem(ModBlocks.REFRACTION_PYLON.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<BlockItem> STARLIGHT_CONDENSER = items(Feature.MACHINES).register("starlight_condenser",
            () -> new BlockItem(ModBlocks.STARLIGHT_CONDENSER.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<BlockItem> AURORA_BRAZIER = items(Feature.MACHINES).register("aurora_brazier",
            () -> new BlockItem(ModBlocks.AURORA_BRAZIER.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> PRISMATIC_CLUSTER = ITEMS.register("prismatic_cluster",
            () -> new BlockItem(ModBlocks.PRISMATIC_CLUSTER.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> ASTRAL_OBSIDIAN_PILLAR = ITEMS.register("astral_obsidian_pillar",
            () -> new BlockItem(ModBlocks.ASTRAL_OBSIDIAN_PILLAR.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ASTRAL_OBSIDIAN_STAIRS = ITEMS.register("astral_obsidian_stairs",
            () -> new BlockItem(ModBlocks.ASTRAL_OBSIDIAN_STAIRS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ASTRAL_OBSIDIAN_SLAB = ITEMS.register("astral_obsidian_slab",
            () -> new BlockItem(ModBlocks.ASTRAL_OBSIDIAN_SLAB.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ASTRAL_OBSIDIAN_WALL = ITEMS.register("astral_obsidian_wall",
            () -> new BlockItem(ModBlocks.ASTRAL_OBSIDIAN_WALL.get(), new Item.Properties()));

    public static final DeferredItem<Item> REFRACTED_SENTINEL_SPAWN_EGG = items(Feature.RIFT_CREATURES).register("refracted_sentinel_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.REFRACTED_SENTINEL, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.NEON_VIOLET, new Item.Properties()));
    public static final DeferredItem<Item> LENS_CANTOR_SPAWN_EGG = items(Feature.RIFT_CREATURES).register("lens_cantor_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.LENS_CANTOR, 0x161B36, 0xE6A640, new Item.Properties()));
    public static final DeferredItem<Item> RIFT_TOUCHED_ACOLYTE_SPAWN_EGG = items(Feature.RIFT_CREATURES).register("rift_touched_acolyte_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.RIFT_TOUCHED_ACOLYTE, 0x2A1A48, 0xF063B4, new Item.Properties()));
    public static final DeferredItem<Item> LUMEN_WISP_SPAWN_EGG = items(Feature.RIFT_CREATURES).register("lumen_wisp_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.LUMEN_WISP, PrismaticPalette.ELECTRIC_CYAN, PrismaticPalette.ASTRAL_GOLD, new Item.Properties()));
    public static final DeferredItem<Item> PRISM_STAG_SPAWN_EGG = items(Feature.BEASTS).register("prism_stag_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.PRISM_STAG, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.ELECTRIC_CYAN, new Item.Properties()));
    public static final DeferredItem<Item> LANTERN_APE_SPAWN_EGG = items(Feature.BEASTS).register("lantern_ape_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.LANTERN_APE, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.ASTRAL_GOLD, new Item.Properties()));
    public static final DeferredItem<Item> LANTERN_CHEST_APE_SPAWN_EGG = items(Feature.BEASTS).register("lantern_chest_ape_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.LANTERN_CHEST_APE, 0xA39BAE, 0xE6A640, new Item.Properties()));
    public static final DeferredItem<Item> CREST_RAPTOR_SPAWN_EGG = items(Feature.BEASTS).register("crest_raptor_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.CREST_RAPTOR, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.FESTIVAL_MAGENTA, new Item.Properties()));

    public static final DeferredItem<BlockItem> RIFT_SUMMONING_ALTAR = items(Feature.BOSSES).register("rift_summoning_altar",
            () -> new BlockItem(ModBlocks.RIFT_SUMMONING_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> RIFT_RESONATOR = items(Feature.BOSSES).register("rift_resonator",
            () -> new RiftResonatorItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // --- Flagship 3D Prismatic Casting Scepter ---
    public static final DeferredItem<Item> SCEPTER_OF_THE_REFRACTED_SKY = ITEMS.register("scepter_of_the_refracted_sky",
            () -> new StaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).attributes(
                    ItemAttributeModifiers.builder()
                            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(ModAttributes.PRISMATIC_SPELL_POWER, new AttributeModifier(PrismaticAnomalyMod.id("scepter_prismatic_power"), 0.18, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                            .add(AttributeRegistry.COOLDOWN_REDUCTION, new AttributeModifier(PrismaticAnomalyMod.id("scepter_cdr"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND)
                            .add(AttributeRegistry.MAX_MANA, new AttributeModifier(PrismaticAnomalyMod.id("scepter_mana"), 150.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build())));

    // --- Curios Accessories (Rings & Necklace) ---
    public static final DeferredItem<Item> RING_OF_ENDLESS_REFRACTION = items(Feature.ACCESSORIES).register("ring_of_endless_refraction",
            () -> new PrismaticCurioItem("ring", "tooltip.prismatic_anomaly.ring_of_endless_refraction",
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));

    public static final DeferredItem<Item> OCULAR_PENDANT = items(Feature.ACCESSORIES).register("ocular_pendant",
            () -> new PrismaticCurioItem("necklace", "tooltip.prismatic_anomaly.ocular_pendant",
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 150.0, AttributeModifier.Operation.ADD_VALUE),
                    new AttributeContainer(ModAttributes.PRISMATIC_MAGIC_RESISTANCE, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));

    public static final DeferredItem<Item> LOCKET_OF_ECHOES = items(Feature.ACCESSORIES).register("locket_of_echoes",
            () -> new PrismaticCurioItem("necklace", "tooltip.prismatic_anomaly.locket_of_echoes"));

    public static final DeferredItem<Item> HYPERFOLD_BAND = items(Feature.ACCESSORIES).register("hyperfold_band",
            () -> new PrismaticCurioItem("ring", "tooltip.prismatic_anomaly.hyperfold_band",
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));

    public static final DeferredItem<Item> HARDLIGHT_BAND = items(Feature.ACCESSORIES).register("hardlight_band",
            () -> new PrismaticCurioItem("ring", "tooltip.prismatic_anomaly.hardlight_band"));

    // --- 3 Prismatic Spellbook Tiers ---
    public static final DeferredItem<Item> GRIMOIRE_OF_THE_NEON_RIFT = ITEMS.register("grimoire_of_the_neon_rift",
            () -> new SpellBook(8).withSpellbookAttributes(
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 100, AttributeModifier.Operation.ADD_VALUE)
            ));

    public static final DeferredItem<Item> CODEX_OF_THE_ASTRAL_CHOIR = ITEMS.register("codex_of_the_astral_choir",
            () -> new SpellBook(10).withSpellbookAttributes(
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 150, AttributeModifier.Operation.ADD_VALUE),
                    new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            ));

    public static final DeferredItem<Item> THE_PRISMATIC_GRIMOIRE = ITEMS.register("the_prismatic_grimoire",
            () -> new UniqueSpellBook(new SpellDataRegistryHolder[]{
                    new SpellDataRegistryHolder(ModSpells.SUPERNOVA_APOTHEOSIS, 1)
            }, 12).withSpellbookAttributes(
                    new AttributeContainer(ModAttributes.PRISMATIC_SPELL_POWER, 0.22, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 250, AttributeModifier.Operation.ADD_VALUE),
                    new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            ));

    // --- Astral Celebrant Regalia ---
    public static final DeferredItem<Item> PRISM_CHAIN_WHIP = items(Feature.WEAPONS).register("prism_chain_whip",
            () -> new PrismaticWhipItem(PrismaticWhipItem.Whip.PRISM_CHAIN, new Item.Properties().rarity(Rarity.EPIC).durability(850)));
    public static final DeferredItem<Item> REFRACTED_SPEAR = items(Feature.WEAPONS).register("refracted_spear",
            () -> new RefractedSpearItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final DeferredItem<ArmorItem> ASTRAL_CELEBRANT_COWL = items(Feature.ARMOR).register("astral_celebrant_cowl",
            () -> new AstralCelebrantArmorItem(ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.EPIC).durability(ArmorItem.Type.HELMET.getDurability(35))));
    public static final DeferredItem<ArmorItem> ASTRAL_CELEBRANT_ROBES = items(Feature.ARMOR).register("astral_celebrant_robes",
            () -> new AstralCelebrantArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.EPIC).durability(ArmorItem.Type.CHESTPLATE.getDurability(35))));
    public static final DeferredItem<ArmorItem> ASTRAL_CELEBRANT_LEGGINGS = items(Feature.ARMOR).register("astral_celebrant_leggings",
            () -> new AstralCelebrantArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.EPIC).durability(ArmorItem.Type.LEGGINGS.getDurability(35))));
    public static final DeferredItem<ArmorItem> ASTRAL_CELEBRANT_SLIPPERS = items(Feature.ARMOR).register("astral_celebrant_slippers",
            () -> new AstralCelebrantArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.EPIC).durability(ArmorItem.Type.BOOTS.getDurability(35))));

    // --- Boss Spawn Eggs ---
    public static final DeferredItem<Item> THE_HYPERFOLD_SPAWN_EGG = items(Feature.BOSSES).register("the_hyperfold_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.THE_HYPERFOLD, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.ELECTRIC_CYAN, new Item.Properties()));

    public static final DeferredItem<Item> CHOIR_LASH_WHIP = items(Feature.WEAPONS).register("choir_lash_whip",
            () -> new PrismaticWhipItem(PrismaticWhipItem.Whip.CHOIR_LASH, new Item.Properties().rarity(Rarity.EPIC).durability(1700).fireResistant()));
    public static final DeferredItem<ArmorItem> CHOIR_REGALIA_CROWN = items(Feature.ARMOR).register("choir_regalia_crown",
            () -> new ChoirRegaliaArmorItem(ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.EPIC)
                    .durability(ArmorItem.Type.HELMET.getDurability(42)).fireResistant()));
    public static final DeferredItem<ArmorItem> CHOIR_REGALIA_VESTMENTS = items(Feature.ARMOR).register("choir_regalia_vestments",
            () -> new ChoirRegaliaArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.EPIC)
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(42)).fireResistant()));
    public static final DeferredItem<ArmorItem> CHOIR_REGALIA_LEGGINGS = items(Feature.ARMOR).register("choir_regalia_leggings",
            () -> new ChoirRegaliaArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.EPIC)
                    .durability(ArmorItem.Type.LEGGINGS.getDurability(42)).fireResistant()));
    public static final DeferredItem<ArmorItem> CHOIR_REGALIA_BOOTS = items(Feature.ARMOR).register("choir_regalia_boots",
            () -> new ChoirRegaliaArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.EPIC)
                    .durability(ArmorItem.Type.BOOTS.getDurability(42)).fireResistant()));
    public static final DeferredItem<Item> CHOIR_OF_THE_RIFT_SPAWN_EGG = items(Feature.BOSSES).register("choir_of_the_rift_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.THE_CHOIR_OF_THE_RIFT, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.FESTIVAL_MAGENTA, new Item.Properties()));
    public static final DeferredItem<Item> THE_THOUSAND_FACETS_SPAWN_EGG = items(Feature.BOSSES).register("the_thousand_facets_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.THE_THOUSAND_FACETS, PrismaticPalette.ABYSSAL_VOID, PrismaticPalette.NEON_VIOLET, new Item.Properties()));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private ModItems() {}
}

package com.oculifelis.prismaticanomaly.test;

import com.oculifelis.prismaticanomaly.block.StarlightCondenserBlock;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.effect.OcularWardEffect;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticCrucibleEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardsThrownEntity;
import com.oculifelis.prismaticanomaly.entity.spell.GravityCarouselEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSpellEffectEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSuperclusterEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.SupernovaRiftEntity;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import com.oculifelis.prismaticanomaly.registry.ModBlocks;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.rift.PrismaticRift;
import com.oculifelis.prismaticanomaly.spell.echo.ChromaticEchoManager;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Things that must not be lost, copied, healed for nothing or answered forever. */
@GameTestHolder("prismatic_anomaly_test")
@PrefixGameTestTemplate(false)
public class LossAndLoopGameTests {

    private static ServerPlayer survivor(GameTestHelper helper, double x, double y, double z) {
        ServerPlayer player = PrismaticGameTests.testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        PrismaticGameTests.clearSpawnShield(player);
        PrismaticGameTests.placeFacingEast(helper, player, x, y, z);
        return player;
    }

    /** Every placeable block comes back when a pickaxe mines it, a double slab as two, and a Condenser spills its Ichor. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void minedBlocksDropThemselves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        int seen = 0;
        for (var holder : ModBlocks.BLOCKS.getEntries()) {
            Block block = holder.get();
            if (block == ModBlocks.PRISMATIC_CLUSTER.get()) continue;   // breaks into Ichor
            BlockState state = block.defaultBlockState();
            helper.assertTrue(!state.requiresCorrectToolForDrops() || pick.isCorrectToolForDrops(state), holder.getId() + " needs a tool a pickaxe is not");
            if (state.requiresCorrectToolForDrops()) {
                helper.assertTrue(pick.getDestroySpeed(state) > 1.0F, holder.getId() + " mines at bare-hand speed");
            }
            List<ItemStack> drops = Block.getDrops(state, level, at, null, null, pick);
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, holder.getId() + " dropped " + drops);
            seen++;
        }
        helper.assertTrue(seen == ModBlocks.BLOCKS.getEntries().size() - 1 && seen >= 9, "blocks checked: " + seen);
        List<ItemStack> two = Block.getDrops(ModBlocks.ASTRAL_OBSIDIAN_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), level, at, null, null, pick);
        helper.assertTrue(two.size() == 1 && two.get(0).getCount() == 2, "a double slab dropped " + two);

        if (Feature.MACHINES.on()) {
            level.setBlockAndUpdate(at, ModBlocks.STARLIGHT_CONDENSER.get().defaultBlockState());
            CompoundTag tag = new CompoundTag();
            tag.putInt("StoredIchor", 5);
            level.getBlockEntity(at).loadWithComponents(tag, level.registryAccess());
            helper.assertTrue(level.getBlockState(at).getBlock() instanceof StarlightCondenserBlock, "no condenser");
            level.destroyBlock(at, false);
            int ichor = 0;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2.0))) {
                if (e.getItem().is(ModItems.PRISMATIC_ICHOR.get())) ichor += e.getItem().getCount();
                e.discard();
            }
            helper.assertTrue(ichor == 5, "the condenser left " + ichor + " of its 5 Ichor");
        }
        helper.succeed();
    }

    private static List<EntityType<? extends PrismaticBossEntity>> bosses() {
        return List.of(ModEntities.THE_CHOIR_OF_THE_RIFT.get(), ModEntities.THE_HYPERFOLD.get(), ModEntities.THE_THOUSAND_FACETS.get());
    }

    /** A summoned boss never leaves because its player is far off. One a pack lets spawn by itself still may. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void summonedBossesWait(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.BOSSES)) return;
        ServerLevel level = helper.getLevel();
        for (var type : bosses()) {
            PrismaticBossEntity boss = type.create(level);
            helper.assertFalse(boss.removeWhenFarAway(200.0 * 200.0), type + " leaves when its player is 200 blocks off");
            boss.moveTo(helper.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.NATURAL, null);
            helper.assertTrue(boss.removeWhenFarAway(200.0 * 200.0), type + " spawned by itself never leaves");
        }
        helper.succeed();
    }

    /** A boss starts with the health of its data map entry, and a hurt one is still hurt after a save and a load. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void bossesKeepTheirHealthOnReload(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.BOSSES)) return;
        ServerLevel level = helper.getLevel();
        for (var type : bosses()) {
            var stats = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type)
                    .getData(com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps.BOSS_STATS);
            helper.assertTrue(stats != null, type + " has no boss_stats entry");
            PrismaticBossEntity boss = type.create(level);
            boss.setNoAi(true);
            boss.moveTo(helper.absoluteVec(new Vec3(4.5, 3.0, 4.5)));
            boss.setHealth(1.0F);
            boss.tick();
            helper.assertTrue(Math.abs(boss.getHealth() - stats.maxHealth()) < 0.01, type + " starts with " + boss.getHealth());
            boss.setHealth(100.0F);
            CompoundTag tag = new CompoundTag();
            boss.saveWithoutId(tag);
            helper.assertTrue(healthAfterLoad(level, type, tag) == 100.0F, type + " healed on a reload");
            tag.remove("StatsApplied");
            helper.assertTrue(healthAfterLoad(level, type, tag) == 100.0F, type + " from an older save healed on a reload");
        }
        helper.succeed();
    }

    private static float healthAfterLoad(ServerLevel level, EntityType<? extends PrismaticBossEntity> type, CompoundTag tag) {
        PrismaticBossEntity copy = type.create(level);
        copy.load(tag);
        copy.tick();
        return copy.getHealth();
    }

    /** On Peaceful the altar and both uses of the Resonator refuse and keep the item. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void peacefulKeepsTheOffering(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.BOSSES)) return;
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, 1.5, 2.0, 1.5);
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        level.setBlockAndUpdate(at, ModBlocks.RIFT_SUMMONING_ALTAR.get().defaultBlockState());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false);
        var box = new net.minecraft.world.phys.AABB(at).inflate(8.0);
        Difficulty before = level.getDifficulty();
        try {
            // set and put back within one tick, so no other test's mobs notice
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            for (var item : List.of(ModItems.PRISMATIC_ICHOR.get(), ModItems.FOLDED_CORE.get(), ModItems.FRACTURED_HEART.get())) {
                ItemStack stack = new ItemStack(item, 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                level.getBlockState(at).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(stack.getCount() == 2, "the altar took " + item + " on Peaceful");
            }
            ItemStack resonator = new ItemStack(ModItems.RIFT_RESONATOR.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, resonator);
            resonator.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(resonator.getCount() == 1, "the Resonator was spent on a block on Peaceful");
            helper.assertTrue(PrismaticRift.start(level, at).equals(java.util.Optional.of("peaceful")), "a Rift night may start on Peaceful");
            helper.assertTrue(level.getEntitiesOfClass(PrismaticBossEntity.class, box).isEmpty(), "a boss came on Peaceful");
        } finally {
            level.getServer().setDifficulty(before, true);
        }
        ItemStack ichor = new ItemStack(ModItems.PRISMATIC_ICHOR.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, ichor);
        level.getBlockState(at).useItemOn(ichor, level, player, InteractionHand.MAIN_HAND, hit);
        var came = level.getEntitiesOfClass(PrismaticBossEntity.class, box);
        helper.assertTrue(before == Difficulty.PEACEFUL || ichor.getCount() == 1 && came.size() == 1, "the altar no longer summons");
        came.forEach(Entity::discard);
        level.removeBlock(at, false);
        player.discard();
        helper.succeed();
    }

    /** The Choir's shards and pull pass a Rift creature by and still reach a husk. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void bossesSpareRiftCreatures(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.BOSSES)) return;
        if (PrismaticGameTests.skipWhenOff(helper, Feature.RIFT_CREATURES)) return;
        ServerLevel level = helper.getLevel();
        var choir = helper.spawnWithNoFreeWill(ModEntities.THE_CHOIR_OF_THE_RIFT.get(), new Vec3(1.5, 6.0, 1.5));
        for (var type : bosses()) helper.assertTrue(type.is(ModTags.Entities.RIFT_KIN), type + " is not rift kin");
        for (boolean kin : new boolean[]{true, false}) {
            LivingEntity target = kin ? helper.spawnWithNoFreeWill(ModEntities.PRISMWEAVER_ACOLYTE.get(), new Vec3(7.5, 2.0, 3.5))
                    : helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(7.5, 2.0, 3.5));
            float full = target.getHealth();
            StarshardProjectile shard = new StarshardProjectile(level, choir, 7.0F);
            shard.setPos(target.getX() - 3.0, target.getY() + 1.0, target.getZ());
            shard.setDeltaMovement(1.35, 0.0, 0.0);
            for (int i = 0; i < 6 && !shard.isRemoved(); i++) shard.tick();
            shard.discard();
            helper.assertTrue(target.getHealth() < full == !kin, "a Choir shard " + (kin ? "hit an acolyte" : "missed a husk"));
            target.setDeltaMovement(Vec3.ZERO);
            GravityCarouselEntity pull = new GravityCarouselEntity(level, choir, 1.0F, 6.0F);
            pull.setPos(target.position());
            for (int i = 0; i < 10; i++) pull.tick();
            helper.assertTrue(target.getDeltaMovement().length() > 0.05 == !kin, "a Choir carousel " + (kin ? "caught an acolyte" : "missed a husk"));
            target.discard();
        }
        choir.discard();
        helper.succeed();
    }

    /** Rift creatures spawn in the Overworld, but not where the game keeps monsters out. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void quietBiomesStayQuiet(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.RIFT_CREATURES)) return;
        helper.assertTrue(riftSpawns(helper, Biomes.PLAINS) == 2, "plains lost its Rift creatures");
        for (ResourceKey<Biome> quiet : List.of(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK)) {
            helper.assertTrue(riftSpawns(helper, quiet) == 0, quiet.location() + " spawns Rift creatures");
        }
        helper.succeed();
    }

    private static long riftSpawns(GameTestHelper helper, ResourceKey<Biome> biome) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getMobSettings()
                .getMobs(MobCategory.MONSTER).unwrap().stream()
                .filter(s -> s.type == ModEntities.PRISMWEAVER_ACOLYTE.get() || s.type == ModEntities.LUMEN_WISP.get()).count();
    }

    /** Two players in full Astral Celebrant armor: one hit gets one answer of two shards, and nobody answers the answer. */
    @GameTest(template = "empty", batch = "pvp", timeoutTicks = 100)
    public static void astralSetsDoNotAnswerEachOther(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.ARMOR)) return;
        ServerPlayer wearer = survivor(helper, 2.5, 2.0, 3.5), attacker = survivor(helper, 6.5, 2.0, 3.5);
        for (ServerPlayer p : List.of(wearer, attacker)) {
            for (int y = 1; y <= 1; y++) helper.setBlock(p == wearer ? 2 : 6, y, 3, Blocks.STONE);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ASTRAL_CELEBRANT_COWL.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ASTRAL_CELEBRANT_ROBES.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.ASTRAL_CELEBRANT_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.ASTRAL_CELEBRANT_SLIPPERS.get()));
        }
        helper.getLevel().getServer().setPvpAllowed(true);   // off on a test server; pvpOff puts it back
        Set<UUID> shards = new HashSet<>();
        Runnable count = () -> helper.getLevel().getEntitiesOfClass(StarshardProjectile.class, wearer.getBoundingBox().inflate(24.0),
                s -> s.getOwner() == wearer || s.getOwner() == attacker).forEach(s -> shards.add(s.getUUID()));
        helper.runAfterDelay(2, () -> {
            wearer.hurt(wearer.damageSources().playerAttack(attacker), 1.0F);
            // a second hit the hurt timer throws away gets no answer of its own
            wearer.hurt(wearer.damageSources().playerAttack(attacker), 1.0F);
            count.run();
            helper.assertTrue(shards.size() == 2, "one hit was answered with " + shards.size() + " shards");
        });
        helper.onEachTick(() -> {
            count.run();
            helper.assertTrue(shards.size() <= 2, "the two sets answer each other: " + shards.size() + " shards");
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(attacker.getHealth() < attacker.getMaxHealth() || attacker.hasEffect(ModEffects.PRISMATIC_REFRACTION), "the answer never reached the attacker");
            wearer.discard();
            attacker.discard();
            helper.succeed();
        });
    }

    @AfterBatch(batch = "pvp")
    public static void pvpOff(ServerLevel level) {
        level.getServer().setPvpAllowed(false);
    }

    /** Echoes throw Facet Shards too, and what they throw can never be picked up. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void echoedFacetShardsVanish(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.WEAPONS)) return;
        ServerPlayer player = survivor(helper, 2.5, 2.0, 4.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FACET_SHARDS.get(), 4));
        ChromaticEchoManager.start(player, 100, 0.5F);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        var copies = helper.getLevel().getEntitiesOfClass(FacetShardsThrownEntity.class, player.getBoundingBox().inflate(12.0),
                e -> e.getTags().contains(ChromaticEchoManager.COPY_TAG));
        helper.assertTrue(copies.size() == 2, "the echoes threw " + copies.size() + " shards");
        for (var copy : copies) helper.assertFalse(copy.pickup, "an echo's Facet Shard can be picked up");
        ItemStack bundle = new ItemStack(Items.BUNDLE);
        helper.assertTrue(bundle.is(ModTags.Items.ECHO_NEVER_COPIED), "echoes empty copies of a bundle");
        ChromaticEchoManager.end(player.getUUID());
        for (var copy : copies) helper.assertTrue(copy.isRemoved(), "an echo's Facet Shard outlived the echo");
        player.discard();
        helper.succeed();
    }

    /** All three armor sets and the longbow take the enchantments their kind takes, and a rune mends the longbow. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void gearTakesEnchantments(GameTestHelper helper) {
        if (Feature.ARMOR.on()) {
            for (var item : List.of(ModItems.PRISMWEAVER_HOOD, ModItems.PRISMWEAVER_ROBES, ModItems.PRISMWEAVER_LEGGINGS, ModItems.PRISMWEAVER_BOOTS,
                    ModItems.ASTRAL_CELEBRANT_COWL, ModItems.ASTRAL_CELEBRANT_ROBES, ModItems.ASTRAL_CELEBRANT_LEGGINGS, ModItems.ASTRAL_CELEBRANT_SLIPPERS,
                    ModItems.CHOIR_REGALIA_CROWN, ModItems.CHOIR_REGALIA_VESTMENTS, ModItems.CHOIR_REGALIA_LEGGINGS, ModItems.CHOIR_REGALIA_BOOTS)) {
                takes(helper, new ItemStack(item.get()), List.of(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.VANISHING_CURSE));
            }
            takes(helper, new ItemStack(ModItems.PRISMWEAVER_HOOD.get()), List.of(Enchantments.RESPIRATION));
            takes(helper, new ItemStack(ModItems.CHOIR_REGALIA_BOOTS.get()), List.of(Enchantments.FEATHER_FALLING));
        }
        if (Feature.WEAPONS.on()) {
            ItemStack bow = new ItemStack(ModItems.SPECTRUM_LONGBOW.get());
            takes(helper, bow, List.of(Enchantments.UNBREAKING, Enchantments.MENDING));
            helper.assertTrue(bow.getItem().isValidRepairItem(bow, new ItemStack(ModItems.PRISMATIC_RUNE.get())), "a rune does not mend the longbow");
            ItemStack fists = new ItemStack(ModItems.FACET_GAUNTLETS.get());
            takes(helper, fists, List.of(Enchantments.SHARPNESS, Enchantments.UNBREAKING, Enchantments.MENDING));
            helper.assertTrue(fists.isEnchantable() && fists.getEnchantmentValue() == 14, "an enchanting table offers the gauntlets nothing");
            helper.assertTrue(fists.getItem().isValidRepairItem(fists, new ItemStack(ModItems.PRISMATIC_RUNE.get())), "a rune does not mend the gauntlets");
            boolean power = new ItemStack(ModItems.REFRACTED_GREATSWORD.get()).getAttributeModifiers().modifiers().stream()
                    .anyMatch(e -> e.attribute().is(ModAttributes.PRISMATIC_SPELL_POWER) && Math.abs(e.modifier().amount() - 0.12) < 1.0E-6);
            helper.assertTrue(power, "the greatsword gives no Prismatic spell power");
        }
        helper.succeed();
    }

    private static void takes(GameTestHelper helper, ItemStack stack, List<ResourceKey<Enchantment>> wanted) {
        var all = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        for (var key : wanted) {
            helper.assertTrue(stack.supportsEnchantment(all.getHolderOrThrow(key)), stack + " refuses " + key.location());
        }
    }

    /** Ocular Ward stops an enemy's shot, but not one that has landed or one from the wearer's own pet. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void wardStopsOnlyThreats(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, 2.5, 2.0, 2.5);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(9.5, 2.0, 9.5));
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(9.5, 2.0, 2.5));
        wolf.setTame(true, false);
        wolf.setOwnerUUID(player.getUUID());
        for (int x = 1; x <= 4; x++) for (int z = 1; z <= 4; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        Arrow landed = new Arrow(level, husk, new ItemStack(Items.ARROW), null);
        landed.setPos(helper.absoluteVec(new Vec3(3.5, 3.0, 3.5)));
        landed.setDeltaMovement(0.0, -1.0, 0.0);
        level.addFreshEntity(landed);
        helper.runAfterDelay(12, () -> {
            Snowball fromPet = new Snowball(level, wolf), fromHusk = new Snowball(level, husk);
            helper.assertFalse(OcularWardEffect.threatens(landed, player), "the ward destroys an arrow stuck in the ground");
            helper.assertFalse(OcularWardEffect.threatens(fromPet, player), "the ward destroys the shot of the wearer's pet");
            helper.assertTrue(OcularWardEffect.threatens(fromHusk, player), "the ward lets a husk's shot through");
            Arrow flying = new Arrow(level, husk, new ItemStack(Items.ARROW), null);
            helper.assertTrue(OcularWardEffect.threatens(flying, player), "the ward lets a husk's arrow through");
            landed.discard();
            husk.discard();
            wolf.discard();
            player.discard();
            helper.succeed();
        });
    }

    /** Supernova, Carousel, Lash and Blink leave the caster's own wolf alone and still reach a husk beside it. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void areaSpellsSpareOwnPets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer caster = survivor(helper, 2.5, 2.0, 3.5);
        for (String spell : List.of("supernova", "carousel", "lash", "blink")) {
            PrismaticGameTests.placeFacingEast(helper, caster, 2.5, 2.0, 3.5);
            Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(4.5, 2.0, 3.5));
            wolf.setTame(true, false);
            wolf.setOwnerUUID(caster.getUUID());
            Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2.0, 3.5));
            MagicData magic = MagicData.getPlayerMagicData(caster);
            switch (spell) {
                case "supernova" -> {
                    var nova = new SupernovaRiftEntity(level, caster, 1.0F, 5.0F);
                    nova.setPos(caster.position().add(0.5, 0.0, 0.0));
                    for (int i = 0; i < 5; i++) nova.tick();
                }
                case "carousel" -> {
                    var spin = new GravityCarouselEntity(level, caster, 1.0F, 5.0F);
                    spin.setPos(caster.position().add(0.5, 0.0, 0.0));
                    for (int i = 0; i < 10; i++) spin.tick();
                }
                case "lash" -> ModSpells.LASH_OF_THE_CHOIR.get().onCast(level, 1, caster, CastSource.SCROLL, magic);
                default -> ModSpells.PRISMATIC_BLINK.get().onCast(level, 1, caster, CastSource.SCROLL, magic);
            }
            helper.assertTrue(touched(husk), spell + " did nothing to a husk");
            helper.assertFalse(touched(wolf), spell + " reached the caster's own wolf");
            wolf.discard();
            husk.discard();
        }
        caster.discard();
        helper.succeed();
    }

    private static boolean touched(LivingEntity e) {
        return e.getHealth() < e.getMaxHealth() || e.getDeltaMovement().horizontalDistance() > 0.01 || !e.getActiveEffects().isEmpty();
    }

    /** A ground spell loaded from a save goes on from its age instead of starting over. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void groundSpellsKeepTheirAge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Husk caster = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(2.5, 2.0, 2.5));
        for (Entity spell : List.of(new SupernovaRiftEntity(level, caster, 1.0F, 3.0F), new GravityCarouselEntity(level, caster, 1.0F, 3.0F),
                new ChromaticCrucibleEntity(level, caster, 1.0F, 5.5F, 0))) {
            spell.setPos(caster.position());
            for (int i = 0; i < 7; i++) spell.tick();
            CompoundTag tag = new CompoundTag();
            spell.saveWithoutId(tag);
            Entity copy = spell.getType().create(level);
            copy.load(tag);
            copy.tick();
            CompoundTag later = new CompoundTag();
            copy.saveWithoutId(later);
            helper.assertTrue(later.getInt("Age") == 8, spell.getType() + " came back at age " + later.getInt("Age"));
        }
        caster.discard();
        helper.succeed();
    }

    /** Iridescent Tendrils heal from a husk they hurt and not from an armor stand. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void tendrilsHealOnlyFromDamage(GameTestHelper helper) {
        Level level = helper.getLevel();
        ServerPlayer caster = survivor(helper, 1.5, 2.0, 3.5);
        for (boolean stand : new boolean[]{true, false}) {
            LivingEntity target = stand ? helper.spawn(EntityType.ARMOR_STAND, new Vec3(4.5, 2.0, 3.5))
                    : helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2.0, 3.5));
            helper.assertTrue(target instanceof ArmorStand == stand, "wrong target");
            caster.setHealth(5.0F);
            ModSpells.IRIDESCENT_TENDRILS.get().onCast(level, 1, caster, CastSource.SCROLL, MagicData.getPlayerMagicData(caster));
            helper.assertTrue(caster.getHealth() > 5.0F == !stand, "tendrils on " + (stand ? "an armor stand healed" : "a husk did not heal"));
            target.discard();
        }
        caster.discard();
        helper.succeed();
    }

    /** An acolyte's blink stops at a wall, even one pane thick, and never ends past a ledge. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void acolyteBlinksOnlyWhereItFits(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.RIFT_CREATURES)) return;
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 11; x++) for (int z = 2; z <= 4; z++) helper.setBlock(x, 5, z, Blocks.STONE);
        var acolyte = helper.spawnWithNoFreeWill(ModEntities.PRISMWEAVER_ACOLYTE.get(), new Vec3(1.5, 6.0, 3.5));
        for (int x = 0; x <= 11; x++) for (int z = 2; z <= 4; z++) helper.setBlock(x, 8, z, Blocks.STONE);   // two blocks of headroom
        Vec3 east = new Vec3(1.0, 0.0, 0.0);
        Vec3 open = acolyte.blinkSpot(east);
        helper.assertTrue(open != null && Math.abs(open.x - acolyte.getX() - 7.0) < 0.01, "an open blink went to " + open);
        for (int y = 6; y <= 7; y++) for (int z = 2; z <= 4; z++) helper.setBlock(6, y, z, Blocks.GLASS_PANE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, true).setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, true));
        Vec3 walled = acolyte.blinkSpot(east);
        helper.assertTrue(walled != null && walled.x < helper.absoluteVec(new Vec3(6.5, 0, 0)).x
                && level.noCollision(acolyte, acolyte.getBoundingBox().move(walled.subtract(acolyte.position()))), "a blink at a wall went to " + walled);
        for (int y = 6; y <= 7; y++) for (int z = 2; z <= 4; z++) helper.setBlock(6, y, z, Blocks.AIR);
        for (int x = 5; x <= 11; x++) for (int z = 2; z <= 4; z++) helper.setBlock(x, 5, z, Blocks.AIR);
        Vec3 ledge = acolyte.blinkSpot(east);
        helper.assertTrue(ledge != null && ledge.x < helper.absoluteVec(new Vec3(5.31, 0, 0)).x, "a blink at a ledge went to " + ledge);
        acolyte.discard();
        helper.succeed();
    }

    /** A volley brings a Supercluster once 160 ticks have passed since the last and a Prism once 120 have, on any tick. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void choirVolleysBringTheirExtras(GameTestHelper helper) {
        if (PrismaticGameTests.skipWhenOff(helper, Feature.BOSSES)) return;
        ServerLevel level = helper.getLevel();
        var choir = helper.spawnWithNoFreeWill(ModEntities.THE_CHOIR_OF_THE_RIFT.get(), new Vec3(3.5, 2.0, 5.5));
        var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(8.5, 2.0, 5.5));
        Object[][] volleys = {{119, ""}, {121, "prism"}, {159, ""}, {163, "cluster"}, {239, ""}, {247, "prism"}, {322, ""}, {323, "cluster"}};
        for (Object[] volley : volleys) {
            choir.tickCount = (int) volley[0];
            choir.volleyExtra(level, husk);
            StringBuilder came = new StringBuilder();
            for (Entity e : level.getEntitiesOfClass(Entity.class, choir.getBoundingBox().inflate(8.0))) {
                if (e instanceof PrismaticSuperclusterEntity) came.append("cluster");
                else if (e instanceof RefractionPrismEntity) came.append("prism");
                else continue;
                e.discard();
            }
            helper.assertTrue(came.toString().equals(volley[1]), "the volley at " + volley[0] + " brought '" + came + "', not '" + volley[1] + "'");
        }
        choir.discard();
        husk.discard();
        helper.succeed();
    }

    /** Last Hue holds two seconds longer and the Reeling Hook reaches a block farther with each level after the first. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void hueAndHookGrowWithLevel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer caster = survivor(helper, 5.5, 14.0, 5.5);   // above the lid, with open sky to hook at
        MagicData magic = MagicData.getPlayerMagicData(caster);
        int base = com.oculifelis.prismaticanomaly.config.PrismaticServerConfig.LAST_HUE_DURATION.get();
        for (int spellLevel : new int[]{1, 2, 5}) {
            caster.removeAllEffects();
            ModSpells.LAST_HUE.get().onCast(level, spellLevel, caster, CastSource.SCROLL, magic);
            var ward = caster.getEffect(com.oculifelis.prismaticanomaly.registry.ModEffects.LAST_HUE);
            helper.assertTrue(ward != null && ward.getDuration() == base + 40 * (spellLevel - 1), "Last Hue " + spellLevel + " gave " + ward);
            caster.setXRot(-90.0F);
            ModSpells.REELING_HOOK.get().onCast(level, spellLevel, caster, CastSource.SCROLL, magic);
            double reach = 0.0;
            for (var e : level.getEntitiesOfClass(PrismaticSpellEffectEntity.class, caster.getBoundingBox().inflate(1.0, 40.0, 1.0))) {
                reach = Math.max(reach, e.getY() - caster.getEyeY() + 0.10);
                e.discard();
            }
            helper.assertTrue(Math.abs(reach - 15.0 - spellLevel) < 0.05, "Reeling Hook " + spellLevel + " reached " + reach);
        }
        caster.discard();
        helper.succeed();
    }
}

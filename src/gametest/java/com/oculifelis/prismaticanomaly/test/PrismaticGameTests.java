package com.oculifelis.prismaticanomaly.test;

import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SanctumSigilEntity;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod("prismatic_anomaly_test")
@GameTestHolder("prismatic_anomaly_test")
@PrefixGameTestTemplate(false)
public class PrismaticGameTests {
    public PrismaticGameTests() { GameTestStopGuard.init(); }

    /** Passes a test at once when the feature group it covers is switched off in the config. */
    private static boolean skipWhenOff(GameTestHelper helper, com.oculifelis.prismaticanomaly.config.Feature feature) {
        if (feature.on()) return false;
        helper.succeed();
        return true;
    }

    /**
     * A plain survival ServerPlayer in the test level. The vanilla mock player joins through the player list, where
     * Iron's config sync tries to send to a connection with no channels and throws, so this one is added straight to the
     * level with a connection that drops every packet.
     */
    private static ServerPlayer testPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "test-mage");
        ServerPlayer player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(Packet<?> packet) { }
            @Override public void send(Packet<?> packet, PacketSendListener listener) { }
        };
        player.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MAX_MANA).setBaseValue(10000);
        level.addNewPlayer(player);
        helper.onEachTick(() -> { if (!player.isRemoved()) player.doTick(); });
        return player;
    }

    /**
     * Shattered Self casts from a scroll and a spellbook without being learned, stays a learnable spell, and a right
     * click while dispersed pulls the shards back together and ends the recast.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void shatteredSelfCastsWithoutManuscript(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
        AbstractSpell spell = ModSpells.SHATTERED_SELF.get();
        MagicData magic = MagicData.getPlayerMagicData(player);

        helper.assertFalse(spell.isLearned(player), "fresh player should not know Shattered Self");
        helper.assertTrue(spell.requiresLearning(), "Shattered Self should stay a learnable spell");
        helper.assertTrue(spell.canBeCastedBy(1, CastSource.SCROLL, magic, player).isSuccess(), "scroll cast refused");

        magic.setMana(0);
        helper.assertFalse(spell.canBeCastedBy(1, CastSource.SPELLBOOK, magic, player).isSuccess(), "spellbook cast with no mana allowed");
        magic.setMana(10000);
        helper.assertTrue(spell.canBeCastedBy(1, CastSource.SPELLBOOK, magic, player).isSuccess(), "spellbook cast refused");
        helper.assertTrue(spell.requiresLearning(), "learning check left switched off after the cast check");

        spell.onCast(player.level(), 1, player, CastSource.SCROLL, magic);
        helper.assertTrue(ShatteredSelfEntity.active(player) != null, "no shards after the scroll cast");
        helper.assertTrue(magic.getPlayerRecasts().hasRecastForSpell(spell), "no recast after the scroll cast");

        helper.runAfterDelay(ShatteredSelfEntity.CRACK_TICKS + 4, () -> {
            ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
            helper.assertTrue(form != null && form.phase() == ShatteredSelfEntity.FLIGHT, "player not dispersed");
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
            helper.assertTrue(form.phase() == ShatteredSelfEntity.REFORM, "right click did not reform");
            helper.assertFalse(magic.getPlayerRecasts().hasRecastForSpell(spell), "recast left after the right-click reform");
            form.finish();
            player.discard();
            helper.succeed();
        });
    }

    /**
     * The Arcstorm forked arc hits the nearest mob within range for the configured 2 damage, sent through Iron's
     * spell damage like every other spell hit (so armour and spell resistance still apply). Measures the loss on an
     * armoured husk and on one with no armour, logs both, and fails when the fork is missing or hits for more than 2.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void arcstormForkHitsNearestForTwo(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
        AbstractSpell spell = ModSpells.CHROMATIC_ARCSTORM.get();
        float[] loss = new float[2];
        for (int i = 0; i < 2; i++) {
            double z = 1.5 + i * 12.0;
            Husk dead = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(6.0, 2.0, z));
            Husk near = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(8.5, 2.0, z));
            near.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
            if (i == 1) near.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0.0);
            near.setHealth(100.0F);
            com.oculifelis.prismaticanomaly.spell.ArcstormKillBurst.play(helper.getLevel(), player, dead,
                    spell.getDamageSource(player), java.util.List.of(dead));
            loss[i] = 100.0F - near.getHealth();
        }
        com.mojang.logging.LogUtils.getLogger().info("ARCFORK measured loss: armoured husk {} , no armour {} (config {})",
                loss[0], loss[1], com.oculifelis.prismaticanomaly.spell.KillBurstTuning.forkDamage());
        helper.assertTrue(loss[1] > 1.99F && loss[1] < 2.01F, "unarmoured mob lost " + loss[1] + ", expected the flat 2");
        // A husk's 2 armour points take 4% off a 2 damage hit (measured 1.92).
        helper.assertTrue(loss[0] > 1.9F && loss[0] < 1.94F, "armoured husk lost " + loss[0] + ", expected 1.92");
        player.discard();
        helper.succeed();
    }

    /**
     * Sanctum Sigil gives the caster Resistance, stops a new harmful effect and lights a glyph for it, and casting
     * again ends it early with a bolt at the nearest enemy.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sanctumSigilBlocksAndFires(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.DEFENSE_SPELLS)) return;
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
        Husk zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(3.0, 2.0, 1.5));
        AbstractSpell spell = ModSpells.SANCTUM_SIGIL.get();
        MagicData magic = MagicData.getPlayerMagicData(player);

        spell.onCast(player.level(), 5, player, CastSource.SPELLBOOK, magic);
        SanctumSigilEntity sigil = SanctumSigilEntity.active(player);
        helper.assertTrue(sigil != null, "no sigil after the cast");
        helper.assertTrue(magic.getPlayerRecasts().hasRecastForSpell(spell), "no recast after the cast");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "caster has no Resistance inside the sigil");
            helper.assertFalse(player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)), "poison got through the sigil");
            helper.assertFalse(player.hasEffect(MobEffects.POISON), "caster is poisoned inside the sigil");
            helper.assertTrue(sigil.lit() == 1, "blocked poison lit " + sigil.lit() + " glyphs, expected 1");
            float before = zombie.getHealth();
            spell.onCast(player.level(), 5, player, CastSource.SPELLBOOK, magic);
            helper.assertTrue(SanctumSigilEntity.active(player) == null, "recast did not end the sigil");
            helper.assertTrue(zombie.getHealth() < before, "glyph bolt did not hit the husk");
            player.discard();
            helper.succeed();
        });
    }

    private static void placeFacingEast(GameTestHelper helper, ServerPlayer player, double x, double y, double z) {
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(x, y, z));
        player.moveTo(at.x, at.y, at.z, -90.0F, 0.0F);
        player.setYHeadRot(-90.0F);
    }

    private static void equipCurio(ServerPlayer player, String slot, net.minecraft.world.item.Item item) {
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .ifPresent(inv -> inv.setEquippedCurio(slot, 0, new net.minecraft.world.item.ItemStack(item)));
    }

    /** A fresh ServerPlayer ignores every hit for its first 60 ticks; tests need it hittable at once. */
    private static void clearSpawnShield(ServerPlayer player) {
        net.neoforged.fml.util.ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "spawnInvulnerableTime");
    }

    /**
     * The Hardlight Band and Ocular Pendant trigger only on hits that land: a shield-blocked hit and a hit the hurt
     * timer ignores raise no skin, start no cooldown and zap nobody. A hit that lands raises the skin, and the new
     * skin still soaks that hit.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void curiosSkipBlockedAndIgnoredHits(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.ACCESSORIES)) return;
        helper.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        clearSpawnShield(player);
        placeFacingEast(helper, player, 1.5, 2.0, 1.5);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(3.5, 2.0, 1.5));
        net.minecraft.world.item.Item band = com.oculifelis.prismaticanomaly.registry.ModItems.HARDLIGHT_BAND.get();
        equipCurio(player, "ring", band);
        equipCurio(player, "necklace", com.oculifelis.prismaticanomaly.registry.ModItems.OCULAR_PENDANT.get());
        player.setItemInHand(InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        var skin = com.oculifelis.prismaticanomaly.registry.ModEffects.HARDLIGHT_SKIN;

        helper.runAfterDelay(8, () -> {
            helper.assertTrue(com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents.isWearingCurio(player, band), "band not worn");
            helper.assertTrue(player.isBlocking(), "player is not blocking with the shield");
            float huskMax = husk.getMaxHealth();
            husk.setHealth(huskMax);

            // 1. shield-blocked hit
            player.invulnerableTime = 0;
            player.setYRot(-90.0F);
            player.setYHeadRot(-90.0F);
            player.hurt(player.damageSources().mobAttack(husk), 4.0F);
            helper.assertFalse(player.hasEffect(skin), "Hardlight Band raised a skin on a shield-blocked hit");
            helper.assertFalse(player.getCooldowns().isOnCooldown(band), "Hardlight Band cooldown started on a blocked hit");
            helper.assertTrue(husk.getHealth() >= huskMax, "Ocular Pendant zapped back on a blocked hit");
            player.stopUsingItem();
            player.setItemInHand(InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);

            // 2. hit ignored by the hurt timer: an earlier bigger hit sets the timer, with the band held off for it
            player.getCooldowns().addCooldown(band, 1000);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 6.0F);
            player.getCooldowns().removeCooldown(band);
            player.setHealth(player.getMaxHealth());
            helper.assertTrue(player.invulnerableTime > 10, "hurt timer not running after the first hit");
            boolean ignored = !player.hurt(player.damageSources().mobAttack(husk), 4.0F);
            helper.assertTrue(ignored, "hurt timer did not ignore the smaller hit");
            helper.assertFalse(player.hasEffect(skin), "Hardlight Band raised a skin on a hit the hurt timer ignored");
            helper.assertTrue(husk.getHealth() >= huskMax, "Ocular Pendant zapped back on a hit the hurt timer ignored");

            // 3. a hit that lands
            player.invulnerableTime = 0;
            float before = player.getHealth();
            helper.assertTrue(player.hurt(player.damageSources().mobAttack(husk), 4.0F), "landed hit refused");
            helper.assertTrue(player.hasEffect(skin), "Hardlight Band raised no skin on a landed hit");
            helper.assertTrue(player.getCooldowns().isOnCooldown(band), "Hardlight Band cooldown not started on a landed hit");
            helper.assertTrue(player.getHealth() >= before - 0.01F, "the new skin did not soak the hit that raised it (health "
                    + before + " to " + player.getHealth() + ")");
            helper.assertTrue(husk.getHealth() < huskMax, "Ocular Pendant did not zap back on a landed hit");
            player.discard();
            helper.succeed();
        });
    }

    /** The Tesseract Catalyst volley skips a hit the hurt timer ignores and fires on a hit that lands. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tesseractSkipsIgnoredHits(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.ACCESSORIES)) return;
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        placeFacingEast(helper, player, 1.5, 2.0, 1.5);
        equipCurio(player, "charm", com.oculifelis.prismaticanomaly.registry.ModItems.TESSERACT_CATALYST.get());
        helper.assertTrue(com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents.isWearingCurio(player,
                com.oculifelis.prismaticanomaly.registry.ModItems.TESSERACT_CATALYST.get()), "player has no charm slot for the Tesseract Catalyst");
        equipCurio(player, "head", com.oculifelis.prismaticanomaly.registry.ModItems.HALO_OF_THE_CHOIR.get());
        helper.assertTrue(com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents.isWearingCurio(player,
                com.oculifelis.prismaticanomaly.registry.ModItems.HALO_OF_THE_CHOIR.get()), "player has no head slot for the Halo of the Choir");
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(4.5, 2.0, 1.5));
        net.minecraft.world.phys.AABB around = player.getBoundingBox().inflate(10.0);
        Class<com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile> shard =
                com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile.class;

        net.neoforged.fml.util.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.world.entity.LivingEntity.class, husk, 10.0F, "lastHurt");
        husk.invulnerableTime = 20;
        helper.assertFalse(husk.hurt(player.damageSources().playerAttack(player), 4.0F), "hurt timer did not ignore the hit");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(shard, around).isEmpty(), "Tesseract volley fired on an ignored hit");

        husk.invulnerableTime = 0;
        helper.assertTrue(husk.hurt(player.damageSources().playerAttack(player), 4.0F), "landed hit refused");
        int shards = helper.getLevel().getEntitiesOfClass(shard, around).size();
        helper.assertTrue(shards == 3, "Tesseract volley fired " + shards + " shards on a landed hit, expected 3");
        helper.getLevel().getEntitiesOfClass(shard, around).forEach(net.minecraft.world.entity.Entity::discard);
        player.discard();
        helper.succeed();
    }

    /**
     * The Arcstorm cone and its kill fork spare a tamed pet (here a wolf owned by someone else, so the caster's own
     * ally check does not cover it) but still hit a villager.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void arcstormSparesTamedPets(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        placeFacingEast(helper, player, 1.5, 2.0, 1.5);
        player.setYHeadRot(-90.0F);
        AbstractSpell spell = ModSpells.CHROMATIC_ARCSTORM.get();
        UUID stranger = UUID.randomUUID();

        // cone: pet and villager side by side in front of the caster
        net.minecraft.world.entity.animal.Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new net.minecraft.world.phys.Vec3(6.5, 2.0, 1.0));
        wolf.setTame(true, false);
        wolf.setOwnerUUID(stranger);
        net.minecraft.world.entity.npc.Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new net.minecraft.world.phys.Vec3(6.5, 2.0, 2.2));
        helper.assertTrue(com.oculifelis.prismaticanomaly.spell.ArcstormTargets.isTamedPet(wolf), "wolf not seen as a tamed pet");
        helper.assertFalse(wolf.isAlliedTo(player), "wolf counts as the caster's ally, the test would prove nothing");
        float wolfHp = wolf.getHealth(), villagerHp = villager.getHealth();
        spell.onCast(player.level(), 1, player, CastSource.SPELLBOOK, MagicData.getPlayerMagicData(player));
        helper.assertTrue(wolf.getHealth() >= wolfHp, "Arcstorm cone hit a tamed pet");
        helper.assertTrue(villager.getHealth() < villagerHp, "Arcstorm cone missed the villager");
        wolf.discard();
        villager.discard();
        com.oculifelis.prismaticanomaly.entity.spell.ChromaticArcstormEntity.releaseFor(player.level(), player);

        // fork: the pet is nearer the kill than the villager, so the fork must pass it by
        Husk dead = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(1.5, 2.0, 12.5));
        net.minecraft.world.entity.animal.Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new net.minecraft.world.phys.Vec3(2.5, 2.0, 12.5));
        pet.setTame(true, false);
        pet.setOwnerUUID(stranger);
        net.minecraft.world.entity.npc.Villager near = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new net.minecraft.world.phys.Vec3(1.5, 2.0, 15.0));
        float petHp = pet.getHealth(), nearHp = near.getHealth();
        com.oculifelis.prismaticanomaly.spell.ArcstormKillBurst.play(helper.getLevel(), player, dead,
                spell.getDamageSource(player), java.util.List.of(dead));
        helper.assertTrue(pet.getHealth() >= petHp, "Arcstorm fork hit a tamed pet");
        helper.assertTrue(near.getHealth() < nearHp, "Arcstorm fork skipped the villager");
        player.discard();
        helper.succeed();
    }

    /**
     * Entity types that two groups share exist while either group is on: the Refraction Aegis a Refracted Sentinel
     * raises, and the shard fist the Facet Gauntlets throw. Builds one of each, which threw with only one group on.
     */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void sharedEntityTypesExist(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
        if (com.oculifelis.prismaticanomaly.config.Feature.RIFT_CREATURES.on() || com.oculifelis.prismaticanomaly.config.Feature.DEFENSE_SPELLS.on()) {
            helper.assertTrue(com.oculifelis.prismaticanomaly.registry.ModEntities.REFRACTION_AEGIS.isBound(), "Refraction Aegis type missing");
            new com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity(level, husk, 0.0F).discard();
        }
        if (com.oculifelis.prismaticanomaly.config.Feature.WEAPONS.on() || com.oculifelis.prismaticanomaly.config.Feature.BOSSES.on()) {
            helper.assertTrue(com.oculifelis.prismaticanomaly.registry.ModEntities.FACET_SHARD.isBound(), "facet shard type missing");
            new com.oculifelis.prismaticanomaly.entity.spell.FacetShardProjectile(level, husk, 2.0F, true, 10).discard();
        }
        husk.discard();
        helper.succeed();
    }

    /** Prismatic Blink down a two-block tunnel lands with the whole body in the air, and aimed at the floor lands on it. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void blinkLandsWithRoomForTheBody(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 9; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new net.minecraft.core.BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(new net.minecraft.core.BlockPos(x, 4, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(1.5, 2.0, 2.5));
        net.minecraft.world.phys.Vec3 eye = husk.getEyePosition();
        net.minecraft.world.phys.Vec3 ahead = com.oculifelis.prismaticanomaly.spell.PrismaticBlinkSpell.landing(level, husk, eye, eye.add(5.0, 0.0, 0.0));
        helper.assertTrue(level.noCollision(husk, husk.getDimensions(husk.getPose()).makeBoundingBox(ahead)), "tunnel blink lands inside a block at " + ahead);
        helper.assertTrue(Math.abs(ahead.y - husk.getY()) < 0.01, "tunnel blink changed height: " + ahead.y + " from " + husk.getY());
        net.minecraft.world.phys.Vec3 floor = helper.absoluteVec(new net.minecraft.world.phys.Vec3(5.5, 2.05, 2.5));
        net.minecraft.world.phys.Vec3 down = com.oculifelis.prismaticanomaly.spell.PrismaticBlinkSpell.landing(level, husk, eye, floor);
        helper.assertTrue(level.noCollision(husk, husk.getDimensions(husk.getPose()).makeBoundingBox(down)), "floor blink lands inside a block at " + down);
        helper.assertTrue(down.y >= husk.getY() - 0.01, "floor blink sank into the floor: " + down.y);
        husk.discard();
        helper.succeed();
    }

    /** Every Thousand Facets bag holds exactly one unique reward while weapons or accessories are on. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void facetsBagAlwaysHoldsOneUnique(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.BOSSES)) return;
        if (!com.oculifelis.prismaticanomaly.config.Feature.WEAPONS.on() && !com.oculifelis.prismaticanomaly.config.Feature.ACCESSORIES.on()) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        net.minecraft.world.level.storage.loot.LootTable table = level.getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        com.oculifelis.prismaticanomaly.PrismaticAnomalyMod.id("entities/the_thousand_facets")));
        java.util.Set<String> uniques = java.util.Set.of("facet_gauntlets", "facet_shards", "heart_of_a_thousand_facets");
        for (int roll = 0; roll < 60; roll++) {
            net.minecraft.world.level.storage.loot.LootParams params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
            long found = table.getRandomItems(params).stream()
                    .map(st -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()))
                    .filter(id -> id.getNamespace().equals("prismatic_anomaly") && uniques.contains(id.getPath()))
                    .count();
            helper.assertTrue(found == 1, "roll " + roll + " gave " + found + " unique rewards");
        }
        helper.succeed();
    }

    /** A rift creature left when the rift closes goes back to normal despawning and stops counting as a rift mob. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void riftCreaturesReleasedAfterRift(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
        husk.setPersistenceRequired();
        husk.addTag(com.oculifelis.prismaticanomaly.rift.PrismaticRift.TAG);
        com.oculifelis.prismaticanomaly.rift.PrismaticRift.release(husk);
        helper.assertFalse(husk.isPersistenceRequired(), "rift creature still kept forever");
        helper.assertFalse(husk.getTags().contains(com.oculifelis.prismaticanomaly.rift.PrismaticRift.TAG), "rift tag left on");
        husk.discard();
        helper.succeed();
    }

    /**
     * Acolytes come in three looks, rolled from the acolyte_variants data map: the pack's weights are loaded, every look
     * turns up, a save keeps the look, and an acolyte saved before the looks existed gets one that stays the same.
     */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void acolyteLooksFollowTheDataMap(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.RIFT_CREATURES)) return;
        var type = com.oculifelis.prismaticanomaly.registry.ModEntities.PRISMWEAVER_ACOLYTE.get();
        var data = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type)
                .getData(com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps.ACOLYTE_VARIANTS);
        helper.assertTrue(data != null && data.weights().size() == 3, "acolyte_variants data map not loaded: " + data);
        java.util.EnumMap<com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity.Variant, Integer> seen =
                new java.util.EnumMap<>(com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity.Variant.class);
        net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(7);
        for (int i = 0; i < 600; i++) {
            seen.merge(com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity.rollVariant(rnd), 1, Integer::sum);
        }
        helper.assertTrue(seen.size() == 3, "not every look rolled: " + seen);
        var a = helper.spawn(type, new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
        a.setNoAi(true);
        a.setVariant(com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity.Variant.HOLLOW);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        a.saveWithoutId(tag);
        helper.assertTrue("hollow".equals(tag.getString("Variant")), "look not saved: " + tag.getString("Variant"));
        var copy = type.create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.variant() == a.variant(), "look lost on load");
        tag.remove("Variant");
        var old1 = type.create(helper.getLevel());
        old1.load(tag);
        var old2 = type.create(helper.getLevel());
        old2.load(tag);
        helper.assertTrue(old1.variant() == old2.variant(), "old acolyte's look not stable");
        helper.assertTrue(a.getName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                && tc.getKey().endsWith(".prismweaver_acolyte.hollow"), "look name not shown: " + a.getName());
        a.discard();
        helper.succeed();
    }

    /** Drinking one of a stack with a full inventory drops the empty bottle instead of losing it. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void drinkDropsBottleWhenFull(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            inv.items.set(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
        }
        net.minecraft.world.item.ItemStack drink = new net.minecraft.world.item.ItemStack(com.oculifelis.prismaticanomaly.registry.ModItems.ELIXIR_OF_REFRACTION.get(), 2);
        inv.items.set(inv.selected, drink);
        net.minecraft.world.item.ItemStack left = drink.getItem().finishUsingItem(drink, helper.getLevel(), player);
        helper.assertTrue(left.getCount() == 1, "expected one drink left, got " + left.getCount());
        var bottles = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                player.getBoundingBox().inflate(4.0), e -> e.getItem().is(net.minecraft.world.item.Items.GLASS_BOTTLE));
        helper.assertTrue(bottles.size() == 1, "expected one dropped bottle, found " + bottles.size());
        bottles.forEach(net.minecraft.world.entity.Entity::discard);
        player.discard();
        helper.succeed();
    }

    /**
     * The Thousand Facets changes form small, storm, giant: each change runs its full length with the right size and
     * heart, and a save in the middle of a change brings the change back where it stopped.
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void facetsChangesFormAndSavesMidChange(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.BOSSES)) return;
        var type = com.oculifelis.prismaticanomaly.registry.ModEntities.THE_THOUSAND_FACETS.get();
        var boss = helper.spawn(type, new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
        boss.setNoAi(true);
        var forms = boss.fight().forms();
        helper.assertTrue(boss.getPhase() == 1, "boss should start small");
        helper.assertTrue(Math.abs(boss.getBbWidth() - com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity.SWARM_SIZE) < 0.01F,
                "small form width " + boss.getBbWidth());
        boss.forcePhase(2);
        helper.assertTrue(boss.getPhase() == 2 && boss.isReforming(), "storm change did not start");
        helper.assertTrue(boss.reformTicksLeft() == forms.callTicks(), "storm change length " + boss.reformTicksLeft());
        helper.assertTrue(boss.getBbHeight() > 8.0F, "storm form too small: " + boss.getBbHeight());
        // save in the middle of the change and load it into a fresh boss
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        boss.saveWithoutId(tag);
        helper.assertTrue(tag.getInt("Reform") == forms.callTicks() && tag.getInt("Phase") == 2, "save lost the change: " + tag);
        var copy = type.create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.getPhase() == 2 && copy.reformTicksLeft() == forms.callTicks(), "load lost the change");
        helper.assertTrue(Math.abs(copy.getBbHeight() - boss.getBbHeight()) < 0.01F, "loaded boss has the wrong size");
        boss.forcePhase(3);
        helper.assertTrue(boss.getPhase() == 3 && boss.reformTicksLeft() == forms.formTicks(), "giant change did not start");
        helper.assertTrue(boss.getBbHeight() >= 14.0F, "giant too small: " + boss.getBbHeight());
        helper.assertTrue(boss.getParts().length > 0 && boss.getParts()[0].getBbHeight() > 0, "giant has no hit parts");
        boss.forcePhase(2);
        helper.assertTrue(boss.getPhase() == 3, "form went backwards");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(boss.reformTicksLeft() < forms.formTicks(), "giant change does not run");
            boss.discard();
            helper.succeed();
        });
    }

    /**
     * The lantern-chest ape grabs a mob in reach and hauls it in, then opens the cage and blinds it. A husk stands in for
     * the player: a test player's own movement is driven by its client, so it would not show the pull.
     */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void lanternChestApeGrabsThenBlinds(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.BEASTS)) return;
        helper.assertTrue(com.oculifelis.prismaticanomaly.registry.ModItems.LANTERN_CHEST_APE_SPAWN_EGG.get() != null, "no spawn egg");
        var ape = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.LANTERN_CHEST_APE.get(),
                new net.minecraft.world.phys.Vec3(2.5, 2.0, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(2.5, 2.0, 4.6));
        ape.setTarget(husk);
        double start = husk.distanceTo(ape);
        double[] closest = {start};
        helper.onEachTick(() -> closest[0] = Math.min(closest[0], husk.distanceTo(ape)));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(closest[0] < start - 0.8, "target was not pulled in: " + start + " -> " + closest[0]);
            helper.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "the cage light did not blind the target");
            ape.discard();
            husk.discard();
            helper.succeed();
        });
    }

    /**
     * A warden beast's melee hit lands on the strike frame of its attack clip, not when the strike starts: the Crest
     * Raptor's bite starts, the target is untouched through the wind-up, and the damage lands on tick 6.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void raptorBiteLandsOnStrikeFrame(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.BEASTS)) return;
        var raptor = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.CREST_RAPTOR.get(),
                new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(1.5, 2.0, 2.4));
        int[] tick = {-1};
        int[] hitAt = {-1};
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(raptor.doHurtTarget(husk), "the bite did not start");
            helper.assertTrue(!raptor.doHurtTarget(husk), "a second bite started over the first");
            tick[0] = 0;
        });
        helper.onEachTick(() -> {
            if (tick[0] < 0) return;
            if (hitAt[0] < 0 && husk.getHealth() < husk.getMaxHealth()) hitAt[0] = tick[0];
            tick[0]++;
        });
        helper.runAfterDelay(30, () -> {
            int want = raptor.meleeHit();
            helper.assertTrue(hitAt[0] >= want && hitAt[0] <= want + 1,
                    "the bite should land on tick " + want + " of the strike, it landed on " + hitAt[0]);
            raptor.discard();
            husk.discard();
            helper.succeed();
        });
    }

    /** The Prism Stag throws the three prisms from over its back at a target out of charging range. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void prismStagThrowsThreePrisms(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.BEASTS)) return;
        var stag = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.PRISM_STAG.get(),
                new net.minecraft.world.phys.Vec3(0.6, 2.0, 0.6));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(11.4, 2.0, 11.4));
        stag.setTarget(husk);
        java.util.Set<java.util.UUID> thrown = new java.util.HashSet<>();
        helper.onEachTick(() -> helper.getLevel().getEntitiesOfClass(com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile.class,
                stag.getBoundingBox().inflate(24.0), m -> m.getOwner() == stag).forEach(m -> thrown.add(m.getUUID())));
        helper.runAfterDelay(160, () -> {
            helper.assertTrue(thrown.size() == 3, "expected the three prisms thrown, saw " + thrown.size());
            stag.discard();
            husk.discard();
            helper.succeed();
        });
    }

    /** The Lens Cantor locks on for two seconds, then the beam burns the target it can see. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void lensCantorBurnsAfterLock(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.RIFT_CREATURES)) return;
        helper.assertTrue(com.oculifelis.prismaticanomaly.registry.ModItems.LENS_CANTOR_SPAWN_EGG.get() != null, "no spawn egg");
        var cantor = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.get(),
                new net.minecraft.world.phys.Vec3(6.0, 2.0, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(6.0, 2.0, 10.5));
        cantor.setTarget(husk);
        float full = husk.getHealth();
        boolean[] lockedUnhurt = {false};
        helper.runAfterDelay(65, () -> lockedUnhurt[0] = cantor.isBeaming() && husk.getHealth() >= full);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(lockedUnhurt[0], "the beam should lock on without hurting first");
            helper.assertTrue(husk.getHealth() < full, "the beam did not burn after the lock");
            cantor.discard();
            husk.discard();
            helper.succeed();
        });
    }

    /** A wall between the Lens Cantor and its target: no lock, no burn. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void lensCantorNeedsLineOfSight(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.RIFT_CREATURES)) return;
        for (int x = 0; x < 12; x++) for (int y = 0; y < 6; y++) helper.setBlock(x, y, 6, net.minecraft.world.level.block.Blocks.STONE);
        var cantor = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.get(),
                new net.minecraft.world.phys.Vec3(6.0, 2.0, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(6.0, 2.0, 10.5));
        cantor.setTarget(husk);
        float full = husk.getHealth();
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(!cantor.isBeaming() && husk.getHealth() >= full, "the beam locked or burned through a wall");
            cantor.discard();
            husk.discard();
            helper.succeed();
        });
    }

    /** The Rift-Touched Acolyte's staff sweep hits what is in front; at half health it bursts and hits all round it. */
    @GameTest(template = "empty", timeoutTicks = 80)
    public static void riftTouchedSweepsThenBursts(GameTestHelper helper) {
        if (skipWhenOff(helper, com.oculifelis.prismaticanomaly.config.Feature.RIFT_CREATURES)) return;
        helper.assertTrue(com.oculifelis.prismaticanomaly.registry.ModItems.RIFT_TOUCHED_ACOLYTE_SPAWN_EGG.get() != null, "no spawn egg");
        var acolyte = helper.spawnWithNoFreeWill(com.oculifelis.prismaticanomaly.registry.ModEntities.RIFT_TOUCHED_ACOLYTE.get(),
                new net.minecraft.world.phys.Vec3(6.0, 2.0, 5.5));
        Husk front = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(6.0, 2.0, 7.2));
        Husk behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(6.0, 2.0, 3.0));
        acolyte.moveTo(acolyte.getX(), acolyte.getY(), acolyte.getZ(), 0.0F, 0.0F);
        acolyte.yBodyRot = 0;
        acolyte.yHeadRot = 0;
        acolyte.setTarget(front);
        float full = front.getHealth();
        acolyte.doHurtTarget(front);
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(front.getHealth() < full, "the staff sweep missed the target in front");
            helper.assertTrue(behind.getHealth() >= full, "the staff sweep hit behind it");
            acolyte.hurt(helper.getLevel().damageSources().generic(), acolyte.getMaxHealth() * 0.55F);
        });
        helper.runAfterDelay(44, () -> {
            helper.assertTrue(acolyte.hasBurst(), "no burst at half health");
            helper.assertTrue(behind.getHealth() < full, "the burst did not reach behind it");
            acolyte.discard();
            front.discard();
            behind.discard();
            helper.succeed();
        });
    }
}

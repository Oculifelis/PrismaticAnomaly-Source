package com.oculifelis.prismaticanomaly.item;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.fundamentum.gauntlet.Gauntlets;
import com.fundamentum.thrown.ThrownStats;
import com.fundamentum.thrown.ThrownWeapons;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.datamap.FacetsHeartData;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.datamap.PrismaticGearData;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardProjectile;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Thousand Facets' three drops: the Facet Gauntlets' shard-fist finisher, the Facet Shards' throw stats, and the
 * Heart of a Thousand Facets' orbit of shards that cuts enemies near the wearer. Numbers live in the
 * {@code prismatic_gear} and {@code facets_heart} item data maps.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class FacetGear {
    private FacetGear() {}

    /** Only called while the weapons group is on. */
    public static void register(IEventBus modBus) {
        // code defaults; data/prismatic_anomaly/fundamentum/thrown/facet_shards.json lays over them
        ThrownWeapons.register(ModItems.FACET_SHARDS.getId(), new ThrownStats(2.0, 0.02, 0, 6, 1, true, false, true, 200, null));
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(() ->
                Gauntlets.register(ModItems.FACET_GAUNTLETS.get(), new Gauntlets.GauntletDefinition(3, 20, 2.2,
                        new Gauntlets.Finisher(2.0, null, 0, 0, 0.8), false).withHook(FacetGear::shardFist))));
    }

    /** The finisher throws a shard fist forward along the look; it pierces and adds a Refraction stack to each hit. */
    static void shardFist(Player puncher, LivingEntity target, ItemStack gauntlet, Gauntlets.GauntletDefinition def) {
        if (!(puncher.level() instanceof ServerLevel level)) return;
        PrismaticGearData gear = PrismaticGearData.of(gauntlet);
        if (gear.fistDamage() <= 0) return;
        Vec3 look = puncher.getViewVector(1.0F);
        int life = Math.max(2, Math.round(gear.fistRange() / gear.fistSpeed()));
        FacetShardProjectile fist = new FacetShardProjectile(level, puncher, gear.fistDamage(), true, life);
        fist.setPos(puncher.getX() + look.x * 0.6, puncher.getEyeY() - 0.25 + look.y * 0.6, puncher.getZ() + look.z * 0.6);
        fist.shoot(look.x, look.y, look.z, gear.fistSpeed(), 0.0F);
        level.addFreshEntity(fist);
        level.playSound(null, puncher.getX(), puncher.getEyeY(), puncher.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 0.8F);
    }

    /** The orbit's settings for the worn necklace. */
    public static FacetsHeartData heartData() {
        FacetsHeartData data = BuiltInRegistries.ITEM.wrapAsHolder(ModItems.HEART_OF_A_THOUSAND_FACETS.get()).getData(PrismaticDataMaps.FACETS_HEART);
        return data == null ? FacetsHeartData.DEFAULT : data;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!Feature.ACCESSORIES.on()) return;
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.isSpectator() || !player.isAlive()) return;
        FacetsHeartData data = heartData();
        if (data.damage() <= 0 || (player.tickCount + player.getId()) % data.hitIntervalTicks() != 0) return;
        if (!PrismaticCurioEvents.isWearingCurio(player, ModItems.HEART_OF_A_THOUSAND_FACETS.get())) return;
        double reach = data.orbitRadius() + 0.6;
        boolean cut = false;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 1.5, reach),
                e -> e instanceof Enemy && e.isAlive() && e != player)) {
            double dx = e.getX() - player.getX(), dz = e.getZ() - player.getZ();
            if (dx * dx + dz * dz > reach * reach) continue;
            if (e.hurt(ModDamageTypes.refraction(level, player), data.damage())) {
                PrismaticSynergyHandler.applyRefraction(e, 130, 1);
                cut = true;
            }
        }
        if (cut) {
            level.playSound(null, player.getX(), player.getY() + 1, player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.6F, 1.6F);
        }
    }
}

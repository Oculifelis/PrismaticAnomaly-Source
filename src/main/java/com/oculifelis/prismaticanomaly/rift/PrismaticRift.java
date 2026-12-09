package com.oculifelis.prismaticanomaly.rift;

import com.fundamentum.moon.NightEvent;
import com.fundamentum.moon.NightEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticRiftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Prismatic Rift night event ({@code fundamentum/night_events/prismatic_rift.json}). While it runs, a rift hangs over
 * every player and waves of rift creatures come down around them. Everything about the waves is read from the event's
 * own {@code "rift"} block: the waves and their spawns, the gap between waves, the final-wave boss and its chance, and
 * the bonus drops a rift creature leaves when a player kills it.
 */
public final class PrismaticRift implements NightEvents.Listener {
    public static final String EVENT = "prismatic_anomaly:prismatic_rift";
    public static final String TAG = "prismatic_rift";

    private record State(int waves, long next) {}

    private static final Map<String, State> STATE = new ConcurrentHashMap<>();

    private PrismaticRift() {
    }

    public static void init() {
        NightEvents.addListener(new PrismaticRift());
    }

    private static String key(ServerLevel level) {
        return level.dimension().location().toString();
    }

    public static boolean isActive(ServerLevel level) {
        return NightEvents.isUp(level, EVENT);
    }

    /** Waves spawned so far on this level. */
    public static int wave(ServerLevel level) {
        State s = STATE.get(key(level));
        return s == null ? 0 : s.waves();
    }

    /** Starts the rift at {@code pos}; returns Fundamentum's refusal reason, or empty when it started. */
    public static java.util.Optional<String> start(ServerLevel level, BlockPos pos) {
        return NightEvents.start(level, EVENT, pos);
    }

    private static JsonObject rift(NightEvent event) {
        JsonObject j = event.json();
        return j != null && j.has("rift") ? j.getAsJsonObject("rift") : new JsonObject();
    }

    private static int intOr(JsonObject o, String k, int d) {
        return o.has(k) ? o.get(k).getAsInt() : d;
    }

    private static double doubleOr(JsonObject o, String k, double d) {
        return o.has(k) ? o.get(k).getAsDouble() : d;
    }

    @Override
    public void onStart(ServerLevel level, NightEvent event) {
        if (!event.id().equals(EVENT)) {
            return;
        }
        STATE.put(key(level), new State(0, level.getGameTime() + intOr(rift(event), "first_wave_delay", 200)));
        for (ServerPlayer p : level.players()) {
            ensureRift(level, p);
        }
    }

    private static void ensureRift(ServerLevel level, ServerPlayer p) {
        if (p.isSpectator()) {
            return;
        }
        AABB box = p.getBoundingBox().inflate(96.0, 128.0, 96.0);
        for (PrismaticRiftEntity e : level.getEntitiesOfClass(PrismaticRiftEntity.class, box)) {
            if (p.getUUID().equals(e.getAnchor())) {
                return;
            }
        }
        level.addFreshEntity(new PrismaticRiftEntity(level, p));
    }

    @Override
    public void whileUp(ServerLevel level, NightEvent event) {
        if (!event.id().equals(EVENT)) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            ensureRift(level, p);
        }
        JsonObject rift = rift(event);
        JsonArray waves = rift.has("waves") ? rift.getAsJsonArray("waves") : new JsonArray();
        State state = STATE.computeIfAbsent(key(level), k -> new State(0, level.getGameTime()));
        if (state.waves() >= waves.size() || level.getGameTime() < state.next()) {
            return;
        }
        JsonObject wave = waves.get(state.waves()).getAsJsonObject();
        boolean last = state.waves() == waves.size() - 1;
        int radius = intOr(rift, "spawn_radius", 20);
        boolean eligiblePlayer = false;
        boolean attemptedSpawn = false;
        boolean spawned = false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            eligiblePlayer = true;
            for (JsonElement el : wave.getAsJsonArray("spawns")) {
                JsonObject s = el.getAsJsonObject();
                EntityType<?> type = type(s.get("entity").getAsString());
                for (int i = 0, n = intOr(s, "count", 1); type != null && i < n; i++) {
                    attemptedSpawn = true;
                    spawned |= spawn(level, player, type, radius, intOr(s, "height", 0));
                }
            }
            if (last && rift.has("boss")) {
                JsonObject boss = rift.getAsJsonObject("boss");
                EntityType<?> type = type(boss.get("entity").getAsString());
                if (type != null && level.getRandom().nextDouble() < doubleOr(boss, "chance", 1.0)) {
                    attemptedSpawn = true;
                    spawned |= spawn(level, player, type, radius + 8, intOr(boss, "height", 6));
                }
            }
        }
        if (eligiblePlayer && (spawned || !attemptedSpawn)) {
            STATE.put(key(level), new State(state.waves() + 1, level.getGameTime() + intOr(rift, "wave_ticks", 600)));
        }
    }

    private static EntityType<?> type(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(rl).orElse(null);
    }

    private static boolean spawn(ServerLevel level, ServerPlayer player, EntityType<?> type, int radius, int height) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = radius + random.nextDouble() * 8;
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                continue;
            }
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + height, z);
            Entity entity = type.create(level);
            if (entity == null) {
                return false;
            }
            entity.moveTo(pos, random.nextFloat() * 360.0F, 0.0F);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                mob.setPersistenceRequired();
                mob.setTarget(player);
            }
            entity.addTag(TAG);
            return level.addFreshEntity(entity);
        }
        return false;
    }

    @Override
    public void onKill(ServerLevel level, ServerPlayer player, LivingEntity dead, NightEvent event) {
        if (!event.id().equals(EVENT) || !dead.getTags().contains(TAG)) {
            return;
        }
        JsonObject rift = rift(event);
        if (!rift.has("bonus_drops")) {
            return;
        }
        RandomSource random = level.getRandom();
        for (JsonElement el : rift.getAsJsonArray("bonus_drops")) {
            JsonObject d = el.getAsJsonObject();
            if (random.nextDouble() >= doubleOr(d, "chance", 1.0)) {
                continue;
            }
            ResourceLocation rl = ResourceLocation.tryParse(d.get("item").getAsString());
            Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            if (item == null) {
                continue;
            }
            int min = intOr(d, "min", 1), max = Math.max(min, intOr(d, "max", min));
            dead.spawnAtLocation(new ItemStack(item, min + random.nextInt(max - min + 1)));
        }
    }

    @Override
    public void onEnd(ServerLevel level, NightEvent event, String outcome) {
        if (event.id().equals(EVENT)) {
            STATE.remove(key(level));
        }
    }
}

package com.oculifelis.prismaticanomaly.rift;

import net.minecraft.world.Difficulty;
import com.fundamentum.moon.Moons;
import com.fundamentum.moon.NightEvent;
import com.fundamentum.moon.NightEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticRiftEntity;
import com.oculifelis.prismaticanomaly.mixin.MobAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Prismatic Rift night event ({@code fundamentum/night_events/prismatic_rift.json}). While it runs, a rift hangs over
 * every player and waves of rift creatures come down around them. Everything about the waves is read from the event's
 * own {@code "rift"} block: the waves and their spawns, the gap between waves, the final-wave boss and its chance, and
 * the bonus drops a rift creature leaves when a player kills it.
 */
public final class PrismaticRift implements NightEvents.Listener {
    public static final String EVENT = "prismatic_anomaly:prismatic_rift";
    public static final String TAG = "prismatic_rift";
    /** The data file behind the event, as named in the log. */
    public static final String FILE = "data/prismatic_anomaly/fundamentum/night_events/prismatic_rift.json";
    /** The most mobs one spawn entry may ask for per player and wave. */
    private static final int MAX_COUNT = 64;

    private record State(int waves, long next) {}

    /**
     * Wave progress, saved with the level so a restart mid-event carries on from the next wave. {@code run} names the
     * event run it belongs to (its end time, or the night for one that lasts until dawn), so a later run starts fresh.
     */
    static final class WaveData extends SavedData {
        static final String NAME = "prismatic_anomaly_rift";
        static final SavedData.Factory<WaveData> FACTORY = new SavedData.Factory<>(WaveData::new, WaveData::load, null);

        String run = "";
        State state;

        static WaveData load(CompoundTag tag, HolderLookup.Provider registries) {
            WaveData d = new WaveData();
            d.run = tag.getString("run");
            if (tag.contains("waves")) {
                d.state = new State(tag.getInt("waves"), tag.getLong("next"));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putString("run", this.run);
            if (this.state != null) {
                tag.putInt("waves", this.state.waves());
                tag.putLong("next", this.state.next());
            }
            return tag;
        }

        void set(String run, State state) {
            this.run = run;
            this.state = state;
            setDirty();
        }
    }

    private PrismaticRift() {
    }

    public static void init() {
        NightEvents.addListener(new PrismaticRift());
        NeoForge.EVENT_BUS.addListener(PrismaticRift::onJoin);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> report());
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() == null) report();   // a /reload, not one player joining
        });
    }

    private static WaveData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WaveData.FACTORY, WaveData.NAME);
    }

    /** Which run of the event is up: its end time when timed, else tonight's night number. */
    private static String run(ServerLevel level) {
        long left = NightEvents.ticksLeft(level);
        return left >= 0 ? "t" + (level.getServer().overworld().getGameTime() + left) : "n" + Moons.tonight(level);
    }

    public static boolean isActive(ServerLevel level) {
        return NightEvents.isUp(level, EVENT);
    }

    /** Waves spawned so far on this level. */
    public static int wave(ServerLevel level) {
        State s = data(level).state;
        return s == null ? 0 : s.waves();
    }

    /**
     * Starts the rift at {@code pos}; returns the reason it can't, or empty when it started. Peaceful is refused here, as
     * its creatures would vanish at once; the other reasons are Fundamentum's.
     */
    public static java.util.Optional<String> start(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return java.util.Optional.of("peaceful");
        return NightEvents.start(level, EVENT, pos);
    }

    /** After a world load or a /reload: one line naming the file and everything in it that is wrong. */
    private static void report() {
        List<String> wrong = problems(NightEvents.EVENTS.raw(ResourceLocation.parse(EVENT)));
        if (!wrong.isEmpty()) {
            PrismaticAnomalyMod.LOGGER.error("{} has mistakes: {}. The Prismatic Rift uses safe values for these; fix the file and run /reload",
                    FILE, String.join("; ", wrong));
        }
    }

    /**
     * What the event's own {@code "rift"} block gets wrong, empty when it is fine. A wrong number uses its default, and a
     * wrong list entry is left out, so a mistake never stops the night. An id nothing has registered is no mistake: its
     * mod or feature group may be off.
     */
    public static List<String> problems(JsonObject event) {
        List<String> out = new ArrayList<>();
        if (event == null) {
            return out;
        }
        if (!(event.get("rift") instanceof JsonObject rift)) {
            out.add("\"rift\" is missing or is not an object");
            return out;
        }
        numbers(rift, "rift", out, "first_wave_delay", "wave_ticks", "spawn_radius");
        if (!rift.has("waves")) {
            out.add("rift.waves is missing");
        }
        JsonArray waves = checkedList(rift, "rift", "waves", out);
        for (int w = 0; w < waves.size(); w++) {
            if (!(waves.get(w) instanceof JsonObject wave)) continue;
            String at = "rift.waves[" + w + "]";
            if (!wave.has("spawns")) {
                out.add(at + ".spawns is missing");
            }
            JsonArray spawns = checkedList(wave, at, "spawns", out);
            for (int k = 0; k < spawns.size(); k++) {
                if (!(spawns.get(k) instanceof JsonObject s)) continue;
                String spawn = at + ".spawns[" + k + "]";
                id(s, spawn, "entity", out);
                numbers(s, spawn, out, "count", "height");
            }
        }
        if (rift.has("boss")) {
            if (rift.get("boss") instanceof JsonObject boss) {
                id(boss, "rift.boss", "entity", out);
                numbers(boss, "rift.boss", out, "chance", "height");
            } else {
                out.add("rift.boss is not an object");
            }
        }
        JsonArray drops = checkedList(rift, "rift", "bonus_drops", out);
        for (int k = 0; k < drops.size(); k++) {
            if (!(drops.get(k) instanceof JsonObject d)) continue;
            String drop = "rift.bonus_drops[" + k + "]";
            id(d, drop, "item", out);
            numbers(d, drop, out, "chance", "min", "max");
        }
        return out;
    }

    private static void numbers(JsonObject o, String at, List<String> out, String... keys) {
        for (String k : keys) {
            if (o.has(k) && !(o.get(k) instanceof JsonPrimitive p && p.isNumber())) {
                out.add(at + "." + k + " is not a number");
            }
        }
    }

    private static void id(JsonObject o, String at, String k, List<String> out) {
        if (!o.has(k)) {
            out.add(at + "." + k + " is missing");
        } else if (idOf(o, k) == null) {
            out.add(at + "." + k + " is not an id");
        }
    }

    private static JsonArray checkedList(JsonObject o, String at, String k, List<String> out) {
        if (!o.has(k)) {
            return new JsonArray();
        }
        if (!(o.get(k) instanceof JsonArray a)) {
            out.add(at + "." + k + " is not a list");
            return new JsonArray();
        }
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).isJsonObject()) {
                out.add(at + "." + k + "[" + i + "] is not an object");
            }
        }
        return a;
    }

    private static JsonObject rift(NightEvent event) {
        JsonObject j = event.json();
        return j != null && j.get("rift") instanceof JsonObject r ? r : new JsonObject();
    }

    private static int intOr(JsonObject o, String k, int d) {
        return (int) doubleOr(o, k, d);
    }

    private static double doubleOr(JsonObject o, String k, double d) {
        return o.get(k) instanceof JsonPrimitive p && p.isNumber() ? p.getAsDouble() : d;
    }

    /** A list of the file, empty when it is missing or something else; entries that are no objects are left out. */
    private static JsonArray list(JsonObject o, String k) {
        JsonArray out = new JsonArray();
        if (o.get(k) instanceof JsonArray a) {
            for (JsonElement e : a) {
                if (e.isJsonObject()) out.add(e);
            }
        }
        return out;
    }

    /** The id in a field, or null when the field is missing or holds no id. */
    private static ResourceLocation idOf(JsonObject o, String k) {
        return o.get(k) instanceof JsonPrimitive p && p.isString() ? ResourceLocation.tryParse(p.getAsString()) : null;
    }

    /** The entity type an entry names, or null when it names none that exists. */
    private static EntityType<?> typeOf(JsonObject o) {
        ResourceLocation rl = idOf(o, "entity");
        return rl == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(rl).orElse(null);
    }

    @Override
    public void onStart(ServerLevel level, NightEvent event) {
        if (!event.id().equals(EVENT)) {
            return;
        }
        WaveData data = data(level);
        String run = run(level);
        // Fundamentum tells listeners again after a restart; the same run keeps its saved waves.
        if (data.state == null || !run.equals(data.run)) {
            data.set(run, new State(0, level.getGameTime() + intOr(rift(event), "first_wave_delay", 200)));
        }
        for (ServerPlayer p : level.players()) {
            ensureRift(level, p);
        }
    }

    private static void ensureRift(ServerLevel level, ServerPlayer p) {
        if (p.isSpectator()) {
            return;
        }
        // Every loaded rift of this player, wherever it is: keep one, close any extra.
        List<? extends PrismaticRiftEntity> mine = level.getEntities(EntityTypeTest.forClass(PrismaticRiftEntity.class),
                e -> !e.isClosing() && p.getUUID().equals(e.getAnchor()));
        if (mine.isEmpty()) {
            level.addFreshEntity(new PrismaticRiftEntity(level, p));
            return;
        }
        for (int i = 1; i < mine.size(); i++) {
            mine.get(i).close();
        }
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
        JsonArray waves = list(rift, "waves");
        WaveData data = data(level);
        String run = run(level);
        if (data.state == null || !run.equals(data.run)) {
            data.set(run, new State(0, level.getGameTime()));
        }
        State state = data.state;
        if (state.waves() >= waves.size() || level.getGameTime() < state.next()) {
            return;
        }
        JsonObject wave = waves.get(state.waves()).getAsJsonObject();
        boolean last = state.waves() == waves.size() - 1;
        int radius = Mth.clamp(intOr(rift, "spawn_radius", 20), 0, 128);
        boolean eligiblePlayer = false;
        boolean attemptedSpawn = false;
        boolean spawned = false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            eligiblePlayer = true;
            for (JsonElement el : list(wave, "spawns")) {
                JsonObject s = el.getAsJsonObject();
                EntityType<?> type = typeOf(s);
                for (int i = 0, n = Math.min(MAX_COUNT, intOr(s, "count", 1)); type != null && i < n; i++) {
                    attemptedSpawn = true;
                    spawned |= spawn(level, player, type, radius, intOr(s, "height", 0));
                }
            }
            if (last && rift.get("boss") instanceof JsonObject boss) {
                EntityType<?> type = typeOf(boss);
                if (type != null && level.getRandom().nextDouble() < doubleOr(boss, "chance", 1.0)) {
                    attemptedSpawn = true;
                    spawned |= spawn(level, player, type, radius + 8, intOr(boss, "height", 6));
                }
            }
        }
        if (eligiblePlayer && (spawned || !attemptedSpawn)) {
            data.set(run, new State(state.waves() + 1, level.getGameTime() + intOr(rift, "wave_ticks", 600)));
        }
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
        RandomSource random = level.getRandom();
        for (JsonElement el : list(rift, "bonus_drops")) {
            JsonObject d = el.getAsJsonObject();
            if (random.nextDouble() >= doubleOr(d, "chance", 1.0)) {
                continue;
            }
            ResourceLocation rl = idOf(d, "item");
            Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            if (item == null) {
                continue;
            }
            int min = Mth.clamp(intOr(d, "min", 1), 1, 64), max = Mth.clamp(intOr(d, "max", min), min, 64);
            dead.spawnAtLocation(new ItemStack(item, min + random.nextInt(max - min + 1)));
        }
    }

    @Override
    public void onEnd(ServerLevel level, NightEvent event, String outcome) {
        if (event.id().equals(EVENT)) {
            data(level).set("", null);
            // The rift is closed: its creatures become ordinary mobs that may despawn, so they do not pile up.
            for (Mob mob : level.getEntities(EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains(TAG))) {
                release(mob);
            }
        }
    }

    /** A rift creature saved during an event and loaded again after it ended is let go the same way. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Mob mob && mob.getTags().contains(TAG)
                && event.getLevel() instanceof ServerLevel level && !isActive(level)) {
            release(mob);
        }
    }

    public static void release(Mob mob) {
        mob.removeTag(TAG);
        if (mob instanceof PrismaticBossEntity || mob.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        ((MobAccessor) mob).prismatic_anomaly$setPersistenceRequired(false);
    }
}

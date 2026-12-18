package com.oculifelis.prismaticanomaly.rift;

import com.fundamentum.moon.Moons;
import com.fundamentum.moon.NightEvent;
import com.fundamentum.moon.NightEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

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
        JsonArray waves = rift.has("waves") ? rift.getAsJsonArray("waves") : new JsonArray();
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
            data.set(run, new State(state.waves() + 1, level.getGameTime() + intOr(rift, "wave_ticks", 600)));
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

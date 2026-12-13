package com.oculifelis.prismaticanomaly.test;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;

/**
 * Clean shutdown for the GameTest server.
 * <p>
 * The test players join the level straight away, so every test starts chunk generation around its spot. When the last
 * test ends the server stops at once, often while some of those chunks are still generating. In 1.21.1 that can
 * livelock {@code MinecraftServer.stopServer}: {@code ChunkMap.processUnloads(() -> true)} keeps re-queuing the unload
 * of a chunk whose generation reference count is not zero, and the generation step that would release it needs the
 * main thread, which never gets out of that loop ("Saving worlds" forever). So before the stop begins, this lets
 * pending generation finish on the main thread.
 * <p>
 * A watchdog also fails the run (exit 3, with hangdump.txt in the game directory) when the stop has not finished
 * within 90 seconds, so a hang shows up as a failed run instead of a job that never ends.
 */
final class GameTestStopGuard {
    private static final Logger LOG = LogUtils.getLogger();
    private static volatile boolean stopped;

    static void init() {
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> {
            settleChunkGeneration(e.getServer());
            startWatchdog(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> stopped = true);
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, ChunkHolder> updating(ServerLevel level) {
        return (Map<Long, ChunkHolder>) ObfuscationReflectionHelper.getPrivateValue(ChunkMap.class,
                level.getChunkSource().chunkMap, "updatingChunkMap");
    }

    private static int generating(MinecraftServer server) {
        int n = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (ChunkHolder holder : new ArrayList<>(updating(level).values())) {
                if (holder.getGenerationRefCount() != 0) n++;
            }
        }
        return n;
    }

    /** Runs main-thread chunk work until no chunk is mid-generation, for at most 30 seconds. */
    static void settleChunkGeneration(MinecraftServer server) {
        long start = System.nanoTime(), end = start + 30_000_000_000L;
        int first = generating(server), left = first;
        while (left > 0 && System.nanoTime() < end) {
            boolean worked = false;
            for (ServerLevel level : server.getAllLevels()) worked |= level.getChunkSource().pollTask();
            if (!worked) LockSupport.parkNanos(1_000_000L);
            left = generating(server);
        }
        LOG.info("GameTest stop: {} chunks were generating, {} left after {} ms", first, left,
                (System.nanoTime() - start) / 1_000_000L);
    }

    private static void startWatchdog(MinecraftServer server) {
        Thread t = new Thread(() -> {
            long end = System.currentTimeMillis() + 90_000L;
            while (!stopped && System.currentTimeMillis() < end) LockSupport.parkNanos(500_000_000L);
            if (stopped) return;
            dump(server);
            LOG.error("GameTest server did not finish stopping within 90 s; state in hangdump.txt");
            Runtime.getRuntime().halt(3);
        }, "gametest-stop-watchdog");
        t.setDaemon(true);
        t.start();
    }

    private static void dump(MinecraftServer server) {
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(Path.of("hangdump.txt")))) {
            for (ServerLevel level : server.getAllLevels()) {
                w.println("== " + level.dimension().location());
                try {
                    for (ChunkHolder h : new ArrayList<>(updating(level).values())) {
                        if (h.getGenerationRefCount() != 0) {
                            w.println(h.getPos() + " ref=" + h.getGenerationRefCount() + " level=" + h.getTicketLevel()
                                    + " latest=" + h.getLatestStatus() + " saveDone=" + h.getSaveSyncFuture().isDone());
                        }
                    }
                } catch (Throwable ex) {
                    ex.printStackTrace(w);
                }
            }
            for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                w.println("-- " + e.getKey().getName());
                for (StackTraceElement s : e.getValue()) w.println("    at " + s);
            }
        } catch (Throwable ex) {
            LOG.error("hang dump failed", ex);
        }
    }

    private GameTestStopGuard() {}
}

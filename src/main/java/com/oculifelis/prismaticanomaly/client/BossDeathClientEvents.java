package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.BossDeathRenderFx;
import com.oculifelis.prismaticanomaly.client.renderer.HyperfoldDeathFx;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.boss.BossDeathStyle;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossDeathBurstEntity;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class BossDeathClientEvents {
    private static final Set<Entity> STARTED_BURSTS = Collections.newSetFromMap(new WeakHashMap<>());

    private BossDeathClientEvents() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            STARTED_BURSTS.clear();
            return;
        }
        if (client.isPaused()) return;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof PrismaticBossEntity boss && boss.isDeadOrDying()) {
                float range = 1 - (float) boss.deathCore().distanceTo(client.player.position()) / 32;
                if (range > 0) {
                    switch (boss.deathStyle()) {
                        case CHOIR -> eclipse(boss, range);
                        case HYPERFOLD -> slip(boss, range);
                        case FACETS -> charge(boss, range);
                    }
                }
            } else if (entity instanceof PrismaticBossDeathBurstEntity burst) {
                if (burst.style() == BossDeathStyle.HYPERFOLD) ringLandings(burst);
                if (STARTED_BURSTS.add(burst) && burst.age() < 10) burstStart(burst, (float) burst.distanceTo(client.player));
            }
        }
    }

    private static void burstStart(PrismaticBossDeathBurstEntity burst, float distance) {
        switch (burst.style()) {
            case CHOIR -> {
                if (distance < 60) sparks(burst, BossDeathRenderFx.budget(PrismaticClientConfig.BOSS_DEATH_SPARKS.get()) / 2, true);
                if (distance < 32) {
                    float proximity = 1 - distance / 32;
                    PrismaticScreenFx.triggerFlash(0xFFF1C9, 0, 0.02F); // FOV kick only; the light comes from the burst itself
                    shake(0.12F + proximity * 0.14F, 12);
                }
            }
            case HYPERFOLD -> {
            }
            case FACETS -> {
                if (distance < 60) sparks(burst, BossDeathRenderFx.budget(PrismaticClientConfig.BOSS_DEATH_SPARKS.get()), false);
                if (distance < 32) {
                    float proximity = 1 - distance / 32;
                    PrismaticRiftSky.flash(0xF4E9FF, 0.94F);
                    PrismaticScreenFx.triggerFlash(0xFFFFFF, 0.70F + 0.13F * proximity, 0.037F);
                    shake(0.18F + proximity * 0.28F, 16);
                }
            }
        }
    }

    /** The Choir: the screen dims and throbs while the black sun is open; a violet flash and a shake as it opens. */
    private static void eclipse(PrismaticBossEntity boss, float proximity) {
        int sun = BossDeathStyle.choirBlackSunStart();
        int age = boss.deathTime;
        if (age < sun) return;
        float s = Mth.clamp((age - sun) / (float) (BossDeathStyle.CHOIR.endTick() - sun), 0, 1);
        float throb = 0.06F * (float) Math.max(0, Math.sin(age * 0.45F));
        PrismaticScreenFx.holdTint(0x0B0316, (0.05F + 0.30F * s + throb) * (0.5F + 0.5F * proximity));
        if (age == sun) {
            shake(0.10F + 0.12F * proximity, 14);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.NEON_VIOLET, 0.18F * proximity, 0);
        }
    }

    /** The Hyperfold: a faint white wash while it is a line. No flash, no shake. */
    private static void slip(PrismaticBossEntity boss, float proximity) {
        if (boss.deathTime >= BossDeathStyle.hyperfoldLineStart()) {
            PrismaticScreenFx.holdTint(0xFFFFFF, 0.12F * (0.6F + 0.4F * proximity));
        }
    }

    /** A quiet chime each time a ring piece lands, at most one a tick. */
    private static void ringLandings(PrismaticBossDeathBurstEntity burst) {
        int age = burst.age();
        int count = HyperfoldDeathFx.pieces();
        for (int piece = 0; piece < count; piece++) {
            float land = HyperfoldDeathFx.landTick(burst, piece);
            if (land > age - 1 && land <= age) {
                Vec3 at = burst.position().add(HyperfoldDeathFx.landPoint(burst, piece));
                burst.level().playLocalSound(at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE,
                        0.35F, 1.2F + 0.05F * (piece % 5), false);
                return;
            }
        }
    }

    private static void charge(PrismaticBossEntity boss, float proximity) {
        int start = PrismaticBossEntity.buildupStarts();
        int age = boss.deathTime;
        if (age < start) {
            if (age == 2 || age == start / 2) {
                PrismaticScreenFx.triggerFlash(0xD48DFF, 0.15F + 0.09F * proximity, 0);
            }
            return;
        }

        float charge = Mth.clamp((age - start) / (float) (PrismaticBossEntity.blastTick() - start), 0, 1);
        if ((age - start) % Math.max(4, 12 - (int) (charge * 7)) == 0) {
            int hue = PrismaticFxHelper.rainbowRgb(age * 0.028F);
            PrismaticRiftSky.flash(hue, 0.34F + 0.38F * charge);
            PrismaticScreenFx.triggerFlash(hue, (0.11F + 0.29F * charge) * (0.60F + 0.40F * proximity), 0.011F * charge);
        }
        if (age == start || age == PrismaticBossEntity.whitePointTick() - 7) shake(0.16F + proximity * 0.20F, 12);
    }

    private static void shake(float strength, int length) {
        if (PrismaticClientConfig.BOSS_DEATH_SHAKE.get()) PrismaticCameraShake.trigger(strength, length);
    }

    private static void sparks(PrismaticBossDeathBurstEntity burst, int total, boolean gold) {
        var random = burst.getRandom();
        var level = burst.level();
        Vec3 center = burst.position();
        for (int i = 0; i < total; ++i) {
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.72 + 0.35, random.nextGaussian()).normalize();
            Vec3 from = center.add(dir.scale(0.07 + random.nextFloat() * 0.6));
            Vec3 velocity = dir.scale(0.13 + random.nextDouble() * 0.68);
            level.addParticle(gold || i % 3 == 0 ? ModParticles.STAR_SPARK.get() : ModParticles.RAINBOW_SPARK.get(),
                    from.x, from.y, from.z, velocity.x, velocity.y, velocity.z);
        }
    }
}

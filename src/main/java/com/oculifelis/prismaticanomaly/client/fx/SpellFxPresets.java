package com.oculifelis.prismaticanomaly.client.fx;

import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.fx.SpellFx.*;

/**
 * Per-spell mote sets. Each effect has a wind-up, an impact and an afterglow, and every explosion
 * runs flash, shockwave, shards and debris, then a lingering glow.
 * Called only from client-side entity code.
 */
public final class SpellFxPresets {
    private static final int WHITE = 0xFFFFFF;

    private static RandomSource r() { return SpellFx.RNG; }
    private static double s(double spread) { return (r().nextDouble() * 2.0 - 1.0) * spread; }
    private static Vec3 dir() {
        double u = r().nextDouble() * 2 - 1, th = r().nextDouble() * Math.PI * 2, k = Math.sqrt(1 - u * u);
        return new Vec3(Math.cos(th) * k, u, Math.sin(th) * k);
    }

    // ---------------------------------------------------------------- Starshard Volley
    /** Held shard before launch: starlight spirals in and settles on it. */
    public static void starshardCharge(Vec3 p, int ticksLeft) {
        if (r().nextFloat() < 0.7F) {
            Vec3 o = dir().scale(0.9 + r().nextDouble() * 0.5);
            mote(p.add(o)).tex(STAR).size(0.06F, 0.16F).rainbow(0.03F, r().nextFloat()).attract(p, 0.012F).drag(0.86F)
                    .vel(o.cross(new Vec3(0, 1, 0)).normalize().scale(0.05)).fadeIn(4).hold(0.5F).life(10 + r().nextInt(4));
        }
        mote(p).tex(SOFT).size(0.22F, 0.26F).color(0x9FE8FF).alpha(0.35F).hold(0.0F).life(3);
    }

    /**
     * Soft cloud where an Iridescent Tendril comes out of thin air: a slow coloured haze, a glow at the
     * opening and a few wisps drawn into it, so the tendril reads as pushing out of space.
     */
    public static void tendrilRootCloud(Vec3 root, Vec3 outward, int rgb, int age) {
        if (age % 3 == 0) {
            mote(root.add(s(0.12), s(0.1), s(0.12))).tex(HAZE).smoke().vel(outward.scale(0.006).add(s(0.004), 0.003, s(0.004)))
                    .size(0.3F, 0.75F).color(SpellFx.lerpRgb(rgb, WHITE, 0.35F), rgb).alpha(0.22F)
                    .spin(r().nextFloat() * 6, 0.02F).fadeIn(5).hold(0.15F).life(26 + r().nextInt(12));
        }
        if (age % 2 == 0) {
            mote(root).tex(SOFT).size(0.42F, 0.3F).color(WHITE, rgb).alpha(0.3F).fadeIn(2).hold(0.2F).life(8);
        }
        if (r().nextFloat() < 0.4F) {
            Vec3 from = root.add(s(0.9), s(0.7), s(0.9));
            mote(from).tex(SOFT).attract(root, 0.035F).drag(0.88F).size(0.07F, 0.02F)
                    .color(SpellFx.lerpRgb(rgb, WHITE, 0.5F), rgb).alpha(0.7F).fadeIn(3).hold(0.3F).life(12 + r().nextInt(6));
        }
    }

    public static void starshardLaunch(Vec3 p) {
        mote(p).tex(FLASH).size(0.25F, 0.7F).color(WHITE, 0xBFF6FF).alpha(0.9F).hold(0.0F).life(5);
        mote(p).tex(RING).size(0.1F, 0.7F).color(0x9FE8FF).alpha(0.7F).hold(0.0F).life(6);
    }

    public static void starshardTrail(Vec3 p, Vec3 v) {
        mote(p).tex(SHARD).stretch(2.6F).vel(v.scale(0.08)).size(0.07F, 0.03F).color(WHITE, 0x9FE8FF).alpha(0.8F).hold(0.1F).life(7);
        if (r().nextFloat() < 0.25F) {
            mote(p).tex(HAZE).smoke().vel(s(0.01), 0.004, s(0.01)).size(0.18F, 0.55F).color(0x9FB8FF).alpha(0.16F).spin(r().nextFloat() * 6, 0.02F).fadeIn(3).hold(0.1F).life(26 + r().nextInt(16));
        }
    }

    public static void starshardImpact(Vec3 p) {
        mote(p).tex(FLASH).size(0.4F, 1.3F).color(WHITE, 0xBFF6FF).hold(0.0F).life(6);
        mote(p).tex(SOFT).size(0.25F, 0.55F).color(WHITE).hold(0.1F).life(5);
        mote(p).tex(RING).size(0.15F, 1.6F).color(0x9FE8FF, 0xFF9FE0).alpha(0.8F).hold(0.0F).life(9);
        for (int i = 0; i < 10; i++) {
            Vec3 d = dir();
            mote(p).tex(SHARD).stretch(2.2F).vel(d.scale(0.18 + r().nextDouble() * 0.16)).drag(0.88F).gravity(0.008F)
                    .size(0.1F, 0.04F).rainbow(0.01F, r().nextFloat()).hold(0.3F).life(14 + r().nextInt(10));
        }
        for (int i = 0; i < 2; i++) {
            mote(p.add(s(0.2), s(0.2), s(0.2))).tex(HAZE).smoke().vel(s(0.008), 0.01, s(0.008)).size(0.4F, 1.1F).color(0xA9C4FF).alpha(0.2F).spin(r().nextFloat() * 6, 0.015F).fadeIn(4).hold(0.1F).life(45 + r().nextInt(20));
        }
    }

    // ---------------------------------------------------------------- Rift Javelin
    public static void javelinTrail(Vec3 p, Vec3 v) {
        mote(p).tex(SOFT).stretch(3.0F).vel(v.scale(0.05)).size(0.16F, 0.05F).color(0xE0B8FF, PrismaticPalette.NEON_VIOLET).hold(0.1F).life(8);
        mote(p.add(s(0.12), s(0.12), s(0.12))).tex(WISP).smoke().vel(s(0.01), s(0.01), s(0.01)).spin(r().nextFloat() * 6, 0.05F)
                .size(0.25F, 0.6F).color(0x3A1466).alpha(0.55F).fadeIn(2).hold(0.1F).life(22 + r().nextInt(14));
        if (r().nextFloat() < 0.35F) {
            mote(p).tex(STAR).vel(s(0.02), s(0.02), s(0.02)).drag(0.94F).size(0.08F, 0.02F).color(0xD9A8FF).twinkle(0.6F, 1.1F).hold(0.3F).life(28 + r().nextInt(20));
        }
    }

    public static void riftOpen(Vec3 p) {
        mote(p).tex(FLASH).size(0.4F, 1.6F).color(WHITE, PrismaticPalette.NEON_VIOLET).hold(0.0F).life(7);
        mote(p).tex(RING).size(2.6F, 0.4F).color(PrismaticPalette.NEON_VIOLET, 0xE0B8FF).alpha(0.8F).hold(0.2F).life(16);
    }

    /** Space folds inward toward the open rift: streaks pulled from all around. */
    public static void riftPull(Vec3 p, int tick) {
        for (int i = 0; i < 3; i++) {
            Vec3 o = dir().scale(3.0 + r().nextDouble() * 2.5);
            mote(p.add(o)).tex(SOFT).stretch(3.5F).vel(o.scale(-0.02)).attract(p, 0.03F).drag(0.9F)
                    .size(0.07F, 0.03F).color(0xC79BFF, WHITE).fadeIn(3).hold(0.5F).life(14 + r().nextInt(6));
        }
        if (tick % 2 == 0) {
            mote(p.add(s(0.5), s(0.5), s(0.5))).tex(WISP).smoke().spin(r().nextFloat() * 6, -0.12F).attract(p, 0.004F)
                    .size(0.9F, 0.2F).color(0x1A0833).alpha(0.6F).fadeIn(3).hold(0.3F).life(18);
        }
    }

    /** The rift collapses to a point just before the blast. */
    public static void riftCollapse(Vec3 p) {
        mote(p).tex(RING).size(3.2F, 0.05F).color(0xE0B8FF, WHITE).hold(0.0F).life(4);
        mote(p).tex(SOFT).size(1.2F, 0.1F).color(WHITE).hold(0.0F).life(4);
    }

    public static void shatteredSelfGlint(Vec3 center, int ticks) {
        for (int i = 0; i < 24; i++) {
            Vec3 radial = dir();
            Vec3 point = center.add(radial.scale(0.45 + r().nextDouble() * 0.25));
            mote(point).tex(i % 3 == 0 ? SHARD : STAR).size(0.11F, 0.025F)
                    .rainbow(0.012F, i / 24.0F).vel(radial.scale(0.11)).drag(0.925F)
                    .twinkle(0.35F, 0.65F).hold(0.22F).life(ticks - r().nextInt(10));
        }
    }

    public static void aegisDissipate(Vec3 origin, Vec3 facing, float width, float height) {
        Vec3 side = new Vec3(facing.z, 0, -facing.x);
        for (int i = 0; i < 64; i++) {
            double horizontal = s(width * 0.5);
            double vertical = r().nextDouble() * height;
            Vec3 start = origin.add(side.scale(horizontal)).add(0, vertical, 0);
            Vec3 drift = side.scale(horizontal * 0.055).add(facing.scale(s(0.11))).add(0, 0.035 + s(0.07), 0);
            float hue = (float) (horizontal / width + vertical / height);
            mote(start).tex(i % 4 == 0 ? SHARD : STAR).vel(drift).drag(0.94F)
                    .rainbow(0.018F, hue).size(0.07F, 0.015F).twinkle(0.5F, 1.0F)
                    .hold(0.25F).life(19 + r().nextInt(18));
        }
    }

    // ---------------------------------------------------------------- Explosion burst (every afterburn)
    public static void burst(Vec3 p, float radius, int rgb, int style) {
        int hot = SpellFx.lerpRgb(rgb, WHITE, 0.55F);
        ResourceLocationPick pick = ResourceLocationPick.of(style);
        // 1. flash: white core inside a colour bloom
        mote(p.add(0, 0.6, 0)).tex(FLASH).size(radius * 0.5F, radius * 1.25F).color(WHITE, rgb).hold(0.0F).life(7);
        mote(p.add(0, 0.6, 0)).tex(SOFT).size(radius * 0.35F, radius * 0.6F).color(WHITE).hold(0.15F).life(5);
        // 2. shockwave: a ground ring and an expanding shell
        mote(p.add(0, 0.12, 0)).tex(RING).flat().size(0.4F, radius * 1.7F).color(hot, rgb).alpha(0.95F).hold(0.0F).life(13);
        mote(p.add(0, 0.12, 0)).tex(RING).flat().size(0.3F, radius * 1.15F).color(WHITE, rgb).alpha(0.6F).hold(0.0F).life(10);
        mote(p.add(0, 0.8, 0)).tex(RING).size(0.3F, radius * 1.3F).color(WHITE, rgb).alpha(0.7F).hold(0.0F).life(9);
        // 3. shards and debris thrown out
        int shards = 18 + (int) (radius * 3);
        for (int i = 0; i < shards; i++) {
            Vec3 d = dir();
            d = new Vec3(d.x, Math.abs(d.y) * 0.9 + 0.15, d.z).normalize();
            double sp = 0.22 + r().nextDouble() * 0.22 * Math.max(1.0, radius / 3.0);
            SpellFx.Mote m = mote(p.add(0, 0.4, 0)).tex(pick.shard).stretch(2.0F).vel(d.scale(sp)).drag(0.9F).gravity(0.02F)
                    .size(0.16F, 0.05F).hold(0.35F).life(18 + r().nextInt(16));
            if (style == 3) m.rainbow(0.02F, r().nextFloat()); else m.color(hot, rgb);
        }
        for (int i = 0; i < 16; i++) {
            Vec3 d = dir();
            mote(p.add(0, 0.4, 0)).tex(SOFT).vel(d.x * 0.18, Math.abs(d.y) * 0.25 + 0.05, d.z * 0.18).drag(0.93F).gravity(0.012F)
                    .size(0.12F, 0.04F).color(hot, rgb).twinkle(0.4F, 0.9F).hold(0.4F).life(36 + r().nextInt(30));
        }
        // 4. lingering afterglow: smoke or light that thins out, residual shimmer
        for (int i = 0; i < 8; i++) {
            Vec3 o = new Vec3(s(radius * 0.5), 0.3 + r().nextDouble() * 0.6, s(radius * 0.5));
            SpellFx.Mote m = mote(p.add(o)).tex(pick.haze).vel(s(0.01), 0.012 + r().nextDouble() * 0.01, s(0.01)).drag(0.97F)
                    .spin(r().nextFloat() * 6, (r().nextFloat() - 0.5F) * 0.04F).size(radius * 0.25F, radius * 0.7F)
                    .fadeIn(6).hold(0.15F).life(70 + r().nextInt(40));
            if (pick.darkSmoke) m.smoke().color(0x241038).alpha(0.45F); else m.color(rgb).alpha(0.22F);
        }
    }

    /** Afterburn afterglow, called every client tick while it cools. */
    public static void afterglow(Vec3 p, float radius, int rgb, int style, float cool) {
        if (r().nextFloat() > 0.35F + 0.6F * cool) return;
        ResourceLocationPick pick = ResourceLocationPick.of(style);
        double ang = r().nextDouble() * Math.PI * 2, dist = Math.sqrt(r().nextDouble()) * radius * 0.8;
        Vec3 q = p.add(Math.cos(ang) * dist, 0.1, Math.sin(ang) * dist);
        SpellFx.Mote m = mote(q).tex(pick.ember).vel(s(0.006), 0.02 + r().nextDouble() * 0.025, s(0.006)).drag(0.97F)
                .size(0.1F, 0.02F).twinkle(0.6F, 0.8F).fadeIn(4).hold(0.2F).life(40 + r().nextInt(40));
        if (style == 3) m.rainbow(0.008F, r().nextFloat()); else m.color(SpellFx.lerpRgb(rgb, WHITE, 0.4F), rgb);
        if (r().nextFloat() < 0.12F * (0.3F + cool)) {
            SpellFx.Mote h = mote(q.add(0, 0.2, 0)).tex(pick.haze).vel(0, 0.012, 0).drag(0.98F).spin(r().nextFloat() * 6, 0.01F)
                    .size(0.5F, 1.6F).fadeIn(8).hold(0.1F).life(60 + r().nextInt(30));
            if (pick.darkSmoke) h.smoke().color(0x241038).alpha(0.35F); else h.color(rgb).alpha(0.14F);
        }
    }

    /** Texture choice per afterburn style. */
    private record ResourceLocationPick(net.minecraft.resources.ResourceLocation shard, net.minecraft.resources.ResourceLocation ember,
                                        net.minecraft.resources.ResourceLocation haze, boolean darkSmoke) {
        static ResourceLocationPick of(int style) {
            return switch (style) {
                case 1 -> new ResourceLocationPick(SHARD, STAR, HAZE, false);          // hex crystal
                case 2 -> new ResourceLocationPick(SOFT, STAR, WISP, true);            // rift tear
                case 3 -> new ResourceLocationPick(SHARD, STAR, HAZE, false);          // mirror shatter
                case 4 -> new ResourceLocationPick(STAR, STAR, HAZE, false);           // starlight crater
                case 5 -> new ResourceLocationPick(ARC, SOFT, HAZE, false);            // arc scorch
                default -> new ResourceLocationPick(SOFT, SOFT, HAZE, true);           // nuclear melt
            };
        }
    }

    // ---------------------------------------------------------------- Lash of the Choir
    /** Golden blade feathers shed along the cleave, drifting down slowly. */
    public static void choirCleave(Vec3 p, float yRotDeg, float radius) {
        double base = Math.toRadians(-yRotDeg - 90.0);
        for (int i = 0; i < 26; i++) {
            double a = base + (r().nextDouble() - 0.5) * Math.toRadians(150);
            double rr = radius * (0.65 + r().nextDouble() * 0.45);
            Vec3 q = p.add(Math.cos(a) * rr, 0.6 + s(0.9), -Math.sin(a) * rr);
            Vec3 tangent = new Vec3(-Math.sin(a), 0, -Math.cos(a)).scale(0.12);
            int col = i % 3 == 0 ? PrismaticPalette.ELECTRIC_CYAN : i % 3 == 1 ? PrismaticPalette.ASTRAL_GOLD : PrismaticPalette.FESTIVAL_MAGENTA;
            mote(q).tex(FEATHER).vel(tangent.add(0, 0.03, 0)).drag(0.9F).gravity(0.0025F).spin(r().nextFloat() * 6, (r().nextFloat() - 0.5F) * 0.15F)
                    .size(0.22F, 0.14F).color(SpellFx.lerpRgb(col, WHITE, 0.4F), col).fadeIn(2).hold(0.3F).life(45 + r().nextInt(35));
        }
        for (int i = 0; i < 10; i++) {
            double a = base + (r().nextDouble() - 0.5) * Math.toRadians(140);
            Vec3 q = p.add(Math.cos(a) * radius, 0.6, -Math.sin(a) * radius);
            mote(q).tex(FLASH).size(0.3F, 0.9F).color(WHITE, PrismaticPalette.ASTRAL_GOLD).alpha(0.7F).hold(0.0F).life(6 + r().nextInt(3));
            mote(q).tex(STAR).vel(s(0.01), 0.01, s(0.01)).size(0.12F, 0.03F).color(0xFFF1B8).twinkle(0.7F, 0.8F).hold(0.3F).life(40 + r().nextInt(30));
        }
        // sparse twinkling stars scattered along the arc
        for (int i = 0; i < 14; i++) {
            double a = base + (r().nextDouble() - 0.5) * Math.toRadians(150);
            double rr = radius * (0.7 + r().nextDouble() * 0.4);
            Vec3 q = p.add(Math.cos(a) * rr, 0.5 + s(0.7), -Math.sin(a) * rr);
            SpellFx.Mote m = mote(q).tex(STAR).vel(s(0.008), 0.004 + r().nextDouble() * 0.006, s(0.008)).drag(0.95F)
                    .size(0.08F, 0.02F).twinkle(0.8F, 0.9F).fadeIn(3).hold(0.3F).life(30 + r().nextInt(30));
            if (i % 2 == 0) m.rainbow(0.008F, r().nextFloat()); else m.color(WHITE, 0xFFE9A8);
        }
    }

    // ---------------------------------------------------------------- Prismatic Blink
    public static void blinkDepart(Vec3 feet) {
        for (int i = 0; i < 28; i++) {
            Vec3 q = feet.add(s(0.35), r().nextDouble() * 1.9, s(0.35));
            mote(q).tex(SHARD).vel(s(0.03), 0.01 + r().nextDouble() * 0.02, s(0.03)).drag(0.93F).spin(r().nextFloat() * 6, 0.1F)
                    .size(0.12F, 0.05F).rainbow(0.01F, (float) (q.y - feet.y) * 0.3F).fadeIn(1).hold(0.35F).life(26 + r().nextInt(20));
        }
        mote(feet.add(0, 1.0, 0)).tex(FLASH).size(0.6F, 1.6F).color(WHITE, 0xBFE8FF).hold(0.0F).life(6);
        mote(feet.add(0, 0.05, 0)).tex(RING).flat().size(0.3F, 2.2F).color(0xBFE8FF, PrismaticPalette.FESTIVAL_MAGENTA).alpha(0.8F).hold(0.0F).life(10);
    }

    /** The afterimage shatters into mirror glass. */
    public static void blinkShatter(Vec3 feet) {
        Vec3 c = feet.add(0, 1.0, 0);
        mote(c).tex(FLASH).size(0.6F, 2.2F).color(WHITE, 0xE8F4FF).hold(0.0F).life(6);
        mote(c).tex(RING).size(0.3F, 3.6F).color(WHITE, 0xBFE8FF).alpha(0.8F).hold(0.0F).life(9);
        for (int i = 0; i < 30; i++) {
            Vec3 d = dir();
            mote(c.add(d.scale(0.4))).tex(SHARD).stretch(1.6F).vel(d.scale(0.2 + r().nextDouble() * 0.2)).drag(0.9F).gravity(0.015F)
                    .size(0.15F, 0.06F).rainbow(0.015F, r().nextFloat()).hold(0.35F).life(20 + r().nextInt(18));
        }
        for (int i = 0; i < 12; i++) {
            mote(c.add(s(0.9), s(0.9), s(0.9))).tex(STAR).vel(s(0.01), 0.006, s(0.01)).drag(0.96F)
                    .size(0.13F, 0.04F).rainbow(0.006F, r().nextFloat()).twinkle(0.75F, 0.7F).fadeIn(4).hold(0.3F).life(50 + r().nextInt(40));
        }
    }

    // ---------------------------------------------------------------- Chromatic Mending
    /** Petals spiral up around the healed body and drift away. */
    public static void mendingTick(Vec3 feet, int age) {
        int n = age < 6 ? 3 : 2;
        for (int i = 0; i < n; i++) {
            double a = age * 0.35 + i * Math.PI + r().nextDouble() * 0.4;
            double rr = 0.9 + r().nextDouble() * 0.4;
            Vec3 q = feet.add(Math.cos(a) * rr, 0.1 + r().nextDouble() * 0.4, Math.sin(a) * rr);
            Vec3 tan = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.06);
            int col = i == 0 ? PrismaticPalette.ACID_GREEN : PrismaticPalette.ASTRAL_GOLD;
            mote(q).tex(PETAL).vel(tan.add(0, 0.05 + r().nextDouble() * 0.03, 0)).drag(0.96F).spin(r().nextFloat() * 6, 0.06F)
                    .size(0.16F, 0.1F).color(SpellFx.lerpRgb(col, WHITE, 0.5F), col).fadeIn(3).hold(0.35F).life(40 + r().nextInt(25));
        }
        if (age % 2 == 0) {
            mote(feet.add(s(0.7), 0.3 + r().nextDouble() * 1.6, s(0.7))).tex(SOFT).vel(0, 0.025, 0).drag(0.97F)
                    .size(0.1F, 0.03F).color(0xDFFFE8).twinkle(0.5F, 0.9F).fadeIn(3).hold(0.3F).life(35 + r().nextInt(25));
        }
        if (age == 1) {
            mote(feet.add(0, 0.08, 0)).tex(RING).flat().size(2.4F, 0.6F).color(PrismaticPalette.ACID_GREEN, WHITE).alpha(0.7F).hold(0.2F).life(14);
            mote(feet.add(0, 1.0, 0)).tex(FLASH).size(0.4F, 1.4F).color(WHITE, PrismaticPalette.ACID_GREEN).alpha(0.6F).hold(0.0F).life(8);
        }
    }

    // ---------------------------------------------------------------- Chromatic Arcstorm
    public static void arcCrackle(Vec3 from, Vec3 dir, float len) {
        for (int i = 0; i < 2; i++) {
            Vec3 q = from.add(dir.scale(r().nextDouble() * len)).add(s(0.5), s(0.5), s(0.5));
            mote(q).tex(ARC).spin(r().nextFloat() * 6, 0).size(0.35F, 0.25F).rainbow(0.0F, r().nextFloat()).hold(0.0F).life(3 + r().nextInt(2));
        }
    }

    public static void arcStrike(Vec3 p) {
        mote(p).tex(FLASH).size(0.4F, 1.2F).color(WHITE, PrismaticPalette.ELECTRIC_CYAN).hold(0.0F).life(5);
        for (int i = 0; i < 4; i++) {
            mote(p.add(s(0.4), s(0.6), s(0.4))).tex(ARC).spin(r().nextFloat() * 6, 0).size(0.5F, 0.3F).color(WHITE, PrismaticPalette.ELECTRIC_CYAN).hold(0.0F).life(3 + r().nextInt(3));
        }
        for (int i = 0; i < 4; i++) {
            Vec3 d = dir();
            mote(p).tex(SOFT).stretch(2.5F).vel(d.scale(0.2)).drag(0.88F).gravity(0.02F).size(0.06F, 0.02F).color(WHITE, PrismaticPalette.ELECTRIC_CYAN).hold(0.3F).life(14 + r().nextInt(10));
        }
        if (r().nextFloat() < 0.5F) {
            mote(p.add(s(0.3), s(0.3), s(0.3))).tex(STAR).vel(0, 0.008, 0).size(0.1F, 0.03F).rainbow(0.01F, r().nextFloat()).twinkle(0.8F, 1.3F).fadeIn(2).hold(0.3F).life(35 + r().nextInt(25));
        }
    }

    private SpellFxPresets() {}
}

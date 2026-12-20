package com.oculifelis.prismaticanomaly.client.particle;

import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * The Lash of the Choir's rune ring, drawn as the spell circles' line runes. A rune sent with no motion holds its place
 * on the ring (no drift), grows in gold and turns pale as the lash lands. A rune sent with motion is
 * one of the sparks of split light thrown up from the ring when it lands: it keeps exactly the motion it was given and slows.
 */
public class LashRuneParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final boolean mark;
    private final float hue, base;

    protected LashRuneParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.mark = xd == 0 && yd == 0 && zd == 0;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = mark ? 1.0F : 0.86F;
        this.lifetime = mark ? 17 : 12 + this.random.nextInt(6);
        this.base = mark ? 0.30F : 0.16F + this.random.nextFloat() * 0.08F;
        this.quadSize = mark ? 0.0F : base;
        // the tint runs across the ring with position, so the ring reads as one band of split light
        this.hue = (float) Mth.frac(x * 0.13 + z * 0.11);
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.pickSprite(sprites);
        tint(0);
    }

    private void tint(float shift) {
        if (mark) {
            // the gold of the spell circles, going pale as the lash comes down
            float w = Mth.clamp(shift, 0.0F, 1.0F);
            this.setColor(1.0F, Mth.lerp(w, 0.82F, 1.0F), Mth.lerp(w, 0.42F, 0.95F));
            return;
        }
        int rgb = PrismaticFxHelper.rainbowRgb(hue + shift);
        float w = 0.35F;                                     // a little white in it so it glows rather than paints
        this.setColor(Mth.lerp(w, ((rgb >> 16) & 0xFF) / 255.0F, 1.0F), Mth.lerp(w, ((rgb >> 8) & 0xFF) / 255.0F, 1.0F),
                Mth.lerp(w, (rgb & 0xFF) / 255.0F, 1.0F));
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) this.age / (float) this.lifetime;
        this.oRoll = this.roll;
        if (mark) {
            // grow in over 3 ticks, hold, then swell just before the lash lands
            float in = Math.min(1.0F, this.age / 3.0F);
            float swell = this.age > 11 ? 1.0F + 0.35F * Mth.sin((this.age - 11) / 6.0F * Mth.PI) : 1.0F;
            this.quadSize = base * in * swell;
            this.alpha = this.age > 14 ? Math.max(0.0F, 1.0F - (this.age - 14) / 3.0F) : 1.0F;
            this.roll += 0.06F;
            tint(this.age > 9 ? (this.age - 9) / 6.0F : 0.0F);
        } else {
            this.quadSize = base * (1.0F - 0.5F * t);
            this.alpha = Math.max(0.0F, 1.0F - t * t);
            this.roll += 0.25F;
            tint(this.age * 0.03F);
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new LashRuneParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}

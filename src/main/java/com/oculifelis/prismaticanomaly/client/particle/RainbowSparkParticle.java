package com.oculifelis.prismaticanomaly.client.particle;

import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Star spark whose tint cycles through the rainbow as it ages. */
public class RainbowSparkParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float phase;
    private final float hueSpeed;

    protected RainbowSparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.sprites = sprites;
        this.lifetime = 18 + this.random.nextInt(14);
        this.quadSize = 0.18F + this.random.nextFloat() * 0.12F;
        this.gravity = 0.0F;
        this.phase = this.random.nextFloat();
        this.hueSpeed = 0.025F + this.random.nextFloat() * 0.02F;
        this.setSpriteFromAge(sprites);
        applyTint();
    }

    private void applyTint() {
        int rgb = PrismaticFxHelper.rainbowRgb(phase + age * hueSpeed);
        this.setColor(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(sprites);
        this.alpha = Math.max(0.0F, 1.0F - ((float) this.age / (float) this.lifetime));
        applyTint();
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
            return new RainbowSparkParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}

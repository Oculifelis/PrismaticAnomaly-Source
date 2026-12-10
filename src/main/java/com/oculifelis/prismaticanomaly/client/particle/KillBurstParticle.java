package com.oculifelis.prismaticanomaly.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.spell.KillBurstTuning;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Pixel frames for the Chromatic Arcstorm kill burst (spark pop flash and sparks, forked arc facet and hit cross).
 * The art is four greys split into three layers (hi, mid, lo), each tinted on its own like the pixel spell rings,
 * so the white core stays white while the outer pixels take the colour. Sprites run frame by frame, three per frame.
 */
public class KillBurstParticle extends TextureSheetParticle {
    public enum Kind {
        /** One block cross flash that opens into a broken ring. */
        FLASH(4, 0.5F, 0x2BC8F0),
        /** Small rainbow spark; its colour comes from the direction it flies. */
        SPARK(4, 0.25F, -1),
        /** One block diamond outline at the forked arc's kill. */
        FACET(3, 0.5F, 0x2BC8F0),
        /** Small cross where the fork lands. */
        HIT(3, 0.4F, 0xA050F0);

        final int frames;
        final float half;
        final int rgb;

        Kind(int frames, float half, int rgb) {
            this.frames = frames;
            this.half = half;
            this.rgb = rgb;
        }
    }

    private static final int LAYERS = 3;
    private final SpriteSet sprites;
    private final Kind kind;
    private final float[][] layerColours = new float[LAYERS][];

    protected KillBurstParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                SpriteSet sprites, Kind kind) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.sprites = sprites;
        this.kind = kind;
        this.quadSize = kind.half;
        this.hasPhysics = false;
        int rgb = kind.rgb;
        if (kind == Kind.SPARK) {
            // Velocity is set exactly (no vanilla jitter): sparks fly out and drop.
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = 0.55F;
            this.friction = 0.84F;
            this.lifetime = KillBurstTuning.sparkTicks();
            rgb = PrismaticFxHelper.rainbowRgb((float) (Math.atan2(zd, xd) / (Math.PI * 2.0) + 0.5));
        } else {
            this.xd = 0.0;
            this.yd = 0.0;
            this.zd = 0.0;
            this.gravity = 0.0F;
            this.lifetime = switch (kind) {
                case FLASH -> KillBurstTuning.flashTicks();
                case FACET -> KillBurstTuning.facetTicks();
                default -> KillBurstTuning.forkHitTicks();
            };
        }
        float r = ((rgb >> 16) & 0xFF) / 255.0F, g = ((rgb >> 8) & 0xFF) / 255.0F, b = (rgb & 0xFF) / 255.0F;
        layerColours[0] = new float[]{mix(r, 0.85F), mix(g, 0.85F), mix(b, 0.85F)};
        layerColours[1] = new float[]{mix(r, 0.3F), mix(g, 0.3F), mix(b, 0.3F)};
        layerColours[2] = new float[]{r * 0.75F, g * 0.75F, b * 0.75F};
        this.setSprite(sprites.get(0, kind.frames * LAYERS - 1));
    }

    private static float mix(float c, float towardWhite) {
        return c + (1.0F - c) * towardWhite;
    }

    private int frame() {
        return Math.min(kind.frames - 1, this.age * kind.frames / Math.max(1, this.lifetime));
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        int base = frame() * LAYERS;
        int last = kind.frames * LAYERS - 1;
        for (int layer = 0; layer < LAYERS; layer++) {
            this.setSprite(sprites.get(base + layer, last));
            float[] c = layerColours[layer];
            this.setColor(c[0], c[1], c[2]);
            super.render(buffer, camera, partialTicks);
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
        private final Kind kind;

        public Provider(SpriteSet sprites, Kind kind) {
            this.sprites = sprites;
            this.kind = kind;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new KillBurstParticle(level, x, y, z, xd, yd, zd, sprites, kind);
        }
    }
}

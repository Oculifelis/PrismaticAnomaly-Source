package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticArcstormEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class ChromaticArcstormRenderer extends EntityRenderer<ChromaticArcstormEntity> {
    public ChromaticArcstormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ChromaticArcstormEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int rel = entity.getReleaseTick();
        float ramp = PrismaticFxHelper.easeOutCubic(t / 4.0F);
        float alpha = rel < 0 ? ramp : Math.max(0.0F, 1.0F - (t - rel) / ChromaticArcstormEntity.FADE_TICKS);
        float len = entity.getLength() * ramp;
        int seed = entity.getId() * 31 + (entity.tickCount / 2) * 19;

        int skyCol = PrismaticFxHelper.rainbowRgb(t * 0.12F);
        if (entity.tickCount % 5 == 1 && rel < 0) {
            PrismaticCameraShake.trigger(0.32F, 4);
            PrismaticSkyAtmosphere.pulseSky(skyCol, 0.38F, 0.96F);
        }

        Vec3 originWorld = entity.getPosition(partialTick);
        float yawRad = (float) Math.toRadians(-entity.getYRot());
        float pitchRad = (float) Math.toRadians(entity.getXRot());
        Vec3 forward = new Vec3(
                Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(forward).normalize();

        // Gather live locked targets so Force Lightning snaps directly onto enemies!
        List<Vec3> lockedOffsets = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            int tid = entity.getTargetId(k);
            if (tid >= 0) {
                Entity tgt = entity.level().getEntity(tid);
                if (tgt != null && tgt.isAlive()) {
                    lockedOffsets.add(tgt.getPosition(partialTick).add(0, tgt.getBbHeight() * 0.55, 0).subtract(originWorld));
                }
            }
        }

        // 5 Sleek, Long, Razor-Crisp Force Lightning Tendrils arcing from outstretched left & right fingertips!
        int boltCount = 5;
        for (int i = 0; i < boltCount; i++) {
            int hand = (i % 2 == 0) ? -1 : 1;
            Vec3 start = forward.scale(0.85).add(right.scale(hand * 0.48)).add(up.scale(-0.22));
            Vec3 end;
            if (!lockedOffsets.isEmpty()) {
                Vec3 tgt = lockedOffsets.get(i % lockedOffsets.size());
                // Subtle crackle jitter around target torso
                end = tgt.add(Math.sin(seed + i * 3.1) * 0.25, Math.cos(seed + i * 2.7) * 0.25, Math.sin(seed + i * 4.3) * 0.25);
            } else {
                float spreadX = (i - 2) * 1.35F + (float) Math.sin(seed + i * 4.7) * 1.1F;
                float spreadY = ((i % 3) - 1) * 0.95F + (float) Math.cos(seed + i * 3.3) * 0.85F;
                end = forward.scale(len).add(right.scale(spreadX)).add(up.scale(spreadY));
            }

            int col = PrismaticFxHelper.rainbowRgb((i / (float) boltCount) + t * 0.10F);
            // Thin razor-sharp rainbow corona (0.042F) + blinding white-hot electric filament (0.018F), 15 jagged segments!
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                    (float) start.x, (float) start.y, (float) start.z,
                    (float) end.x, (float) end.y, (float) end.z,
                    15, 0.72F, 0.042F, seed + i * 23, col, 0.92F * alpha);
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                    (float) start.x, (float) start.y, (float) start.z,
                    (float) end.x, (float) end.y, (float) end.z,
                    15, 0.58F, 0.018F, seed + i * 23, 0xFFFFFF, alpha);

            // Delicate spider-web secondary fork branching off at 55% distance
            Vec3 mid = start.lerp(end, 0.55);
            Vec3 forkEnd = mid.add(forward.scale(len * 0.26))
                    .add(right.scale(Math.sin(seed * 1.3 + i * 9.1) * 2.6))
                    .add(up.scale(Math.cos(seed * 1.7 + i * 6.3) * 1.8));
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                    (float) mid.x, (float) mid.y, (float) mid.z,
                    (float) forkEnd.x, (float) forkEnd.y, (float) forkEnd.z,
                    7, 0.45F, 0.024F, seed + i * 47, PrismaticFxHelper.rainbowRgb((i / (float) boltCount) + 0.35F + t * 0.10F), 0.78F * alpha);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ChromaticArcstormEntity entity) {
        return PrismaticShaders.LIGHTNING_ARC_TEXTURE;
    }
}

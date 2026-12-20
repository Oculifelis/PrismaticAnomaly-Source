package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.PrismStagEntity;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Prism Stag: the gallop with the chandelier lowered while it charges, and the cast where the three hovering prisms
 * rise and are thrown. The candles of the chandelier and the hovering prisms carry a soft light of their own colour.
 */
public class PrismStagRenderer extends KitMobRenderer<PrismStagEntity> {
    private static final int[] CANDLE = {0xFF58CF, 0x9A5AFF, 0x35DDFF, 0x55FF9C, 0xFFD86B, 0xFF7940};
    private static final int[] FLOAT = {0xFF58CF, 0x35DDFF, 0xFF7940};

    public PrismStagRenderer(EntityRendererProvider.Context context) {
        super(context, "prism_stag", 0.6F, 0.2F);
    }

    @Override
    protected boolean pose(PrismStagEntity stag, KitModel m, float pt) {
        int move = stag.shownMove();
        float age = stag.shownAge(pt);
        if (move == WardenBeastEntity.SPECIAL_MOVE) {
            float in = Mth.clamp(age / 4.0F, 0, 1);
            m.apply("charge", age / 20.0F, in);
            return false;
        }
        if (move == WardenBeastEntity.CAST_MOVE) {
            m.apply("cast", age / 20.0F, 1);
            return false;
        }
        float strike = stag.meleeAge(pt);
        if (strike >= 0 && strike < stag.meleeLength()) m.apply("attack", strike / 20.0F, 1);
        return true;
    }

    @Override
    protected void effects(PrismStagEntity stag, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        float t = stag.tickCount + pt;
        for (int s = 0; s < 2; s++) {
            for (int k = 0; k < 4; k++) {
                Vec3 p = at(m, "candle" + s + k, body).add(0, 0.12, 0);
                float flick = 0.8F + 0.2F * Mth.sin(t * 0.6F + k * 1.7F + s * 2.1F);
                glowAt(p, pose, buffers, 0.22F * flick, CANDLE[(k * 2 + s) % 6], 0.55F);
            }
        }
        boolean casting = stag.shownMove() == WardenBeastEntity.CAST_MOVE;
        float age = stag.shownAge(pt);
        for (int k = 0; k < 3; k++) {
            float a = 0.45F;
            float r = 0.32F;
            if (casting) {
                float rise = Mth.clamp(age / 8.0F, 0, 1);
                float gone = age - PrismStagEntity.SHARD_TICKS[k];
                if (gone > 0) {
                    float back = Mth.clamp((age - 20) / 5.0F, 0, 1);
                    a *= back;
                } else {
                    a += 0.4F * rise;
                    r += 0.25F * rise;
                }
            }
            if (a < 0.02F) continue;
            Vec3 p = at(m, "float" + k, body).add(0, 0.25, 0);
            glowAt(p, pose, buffers, r * (0.9F + 0.1F * Mth.sin(t * 0.3F + k)), FLOAT[k], a);
        }
    }
}

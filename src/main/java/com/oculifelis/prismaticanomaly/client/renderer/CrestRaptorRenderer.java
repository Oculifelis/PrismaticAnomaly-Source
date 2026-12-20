package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.CrestRaptorEntity;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/**
 * The Crest Raptor: the crouch, spring and landing of the pounce, and the flare where it rears and opens the fan of glass
 * behind its skull into a rainbow disc. A spell circle unfolds on the ground under it as far as the slow reaches.
 */
public class CrestRaptorRenderer extends KitMobRenderer<CrestRaptorEntity> {
    public CrestRaptorRenderer(EntityRendererProvider.Context context) {
        super(context, "crest_raptor", 0.5F, 0.2F);
    }

    @Override
    protected boolean pose(CrestRaptorEntity raptor, KitModel m, float pt) {
        int move = raptor.shownMove();
        float age = raptor.shownAge(pt);
        if (move == WardenBeastEntity.SPECIAL_MOVE) {
            m.apply("pounce", age / 20.0F, 1);
            return false;
        }
        if (move == WardenBeastEntity.CAST_MOVE) {
            m.apply("flare", age / 20.0F, 1);
            return false;
        }
        float strike = raptor.meleeAge(pt);
        if (strike >= 0 && strike < raptor.meleeLength()) m.apply("attack", strike / 20.0F, 1);
        return true;
    }

    @Override
    protected void effects(CrestRaptorEntity raptor, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        if (raptor.shownMove() != WardenBeastEntity.CAST_MOVE) return;
        flareCircle(raptor.shownAge(pt), raptor.tickCount + pt, pose, buffers);
    }

    /**
     * The flare's reach, drawn with the mod's own spell circle: the circle unfolds on the ground while the crest opens,
     * flashes white and spins up when the flare goes off, then folds away as the crest closes.
     */
    static void flareCircle(float age, float t, PoseStack pose, MultiBufferSource buffers) {
        float hit = CrestRaptorEntity.FLARE_HIT;
        float open = Mth.clamp(age / hit, 0, 1);
        float fade = 1 - Mth.clamp((age - 18) / 7.0F, 0, 1);
        if (open <= 0 || fade <= 0) return;
        float flash = age < hit ? 0 : 1 - Mth.clamp((age - hit) / 6.0F, 0, 1);
        SpellCircleRenderer.Look look = new SpellCircleRenderer.Look();
        look.radius = (float) CrestRaptorEntity.FLARE_RANGE;
        look.time = t;
        look.color = PrismaticFxHelper.rainbowRgb(t * 0.02F);
        look.alpha = (0.45F + 0.4F * open + 0.15F * flash) * fade;
        look.open = open;
        look.whiten = 0.7F * flash;
        look.spinBoost = 1 + 3 * flash;
        pose.pushPose();
        pose.translate(0, 0.05, 0);
        SpellCircleRenderer.drawEffect(pose, buffers, FLARE_EFFECT, look);
        pose.popPose();
    }

    /** The catalogue effect id of the flare circle (assets/prismatic_anomaly/spell_circles/effects). */
    static final String FLARE_EFFECT = "prismatic_anomaly:crest_raptor_flare";
}

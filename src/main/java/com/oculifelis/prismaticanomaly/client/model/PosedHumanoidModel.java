package com.oculifelis.prismaticanomaly.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * A humanoid model whose arms, body and head take a mob's own moves on top of the vanilla walk and look: the renderer
 * hands in a poser that reads the mob's synced move and its age. {@link #key} eases through (tick, value) pairs, so a
 * move is written as its wind-up, strike, follow-through and settle.
 */
public class PosedHumanoidModel<T extends LivingEntity> extends HumanoidModel<T> {
    public interface Poser<T extends LivingEntity> {
        void pose(PosedHumanoidModel<T> model, T mob, float partialTick);
    }

    private final Poser<T> poser;

    public PosedHumanoidModel(ModelPart root, Poser<T> poser) {
        super(root);
        this.poser = poser;
    }

    @Override
    public void setupAnim(T mob, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(mob, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        poser.pose(this, mob, ageInTicks - mob.tickCount);
        hat.copyFrom(head);
    }

    /** Smooth value through (tick, value) pairs: k(t, t0, v0, t1, v1, ...), eased between each pair, held at the ends. */
    public static float key(float t, float... kv) {
        if (t <= kv[0]) return kv[1];
        for (int i = 0; i + 3 < kv.length; i += 2) {
            float a = kv[i], b = kv[i + 2];
            if (t <= b) {
                float x = Mth.clamp((t - a) / (b - a), 0, 1);
                float e = x * x * x * (x * (x * 6 - 15) + 10);
                return kv[i + 1] + (kv[i + 3] - kv[i + 1]) * e;
            }
        }
        return kv[kv.length - 1];
    }

    /** Blend a part angle toward a move's value by weight w. */
    public static float mix(float from, float to, float w) {
        return from + (to - from) * w;
    }
}

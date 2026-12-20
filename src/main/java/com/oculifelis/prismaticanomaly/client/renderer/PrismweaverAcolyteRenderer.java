package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Prismweaver Acolyte in its three looks (kit models prismweaver_acolyte_spectrum, _hollow and _gemhead), all
 * sharing the two casts: the orb, the right hand drawn back high over the shoulder while the chest turns away and the
 * left hand points, thrown forward as the orb leaves on ORB_RELEASE; and the burst, both hands raised then pumped
 * forward in turn with each bolt. Light gathers in the casting hand through the wind-up and flares as it leaves.
 */
public class PrismweaverAcolyteRenderer extends KitMobRenderer<PrismweaverAcolyteEntity> {
    private static final int CYAN = 0x35DDFF, PALE = 0xF6F8FF;

    public PrismweaverAcolyteRenderer(EntityRendererProvider.Context context) {
        super(context, "prismweaver_acolyte_spectrum", 0.45F, 0.16F);
    }

    @Override
    protected String modelName(PrismweaverAcolyteEntity mob) {
        return "prismweaver_acolyte_" + mob.variant().id;
    }

    /** The hoods, collars and halos sit close round the head, so it turns less than other kit mobs. */
    @Override
    protected float headYawLimit() {
        return 25.0F;
    }

    @Override
    protected float headPitchLimit() {
        return 15.0F;
    }

    /** Ticks each cast is shown for. */
    private static int castLength(int kind) {
        return kind == PrismweaverAcolyteEntity.CAST_ORB ? PrismweaverAcolyteEntity.ORB_RELEASE + 10
                : PrismweaverAcolyteEntity.BURST_RELEASE + PrismweaverAcolyteEntity.BURST_SIZE * PrismweaverAcolyteEntity.BURST_GAP + 6;
    }

    @Override
    protected boolean pose(PrismweaverAcolyteEntity a, KitModel m, float pt) {
        int kind = a.castKind();
        float age = a.castAge(pt);
        if (kind == 0 || age < 0 || age >= castLength(kind)) return true;
        m.apply(kind == PrismweaverAcolyteEntity.CAST_ORB ? "orb" : "burst", age / 20.0F, 1);
        return true;
    }

    @Override
    protected void effects(PrismweaverAcolyteEntity a, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        float t = a.tickCount + pt;
        switch (a.variant()) {
            case HOLLOW -> glowAt(at(m, "face", body), pose, buffers, 0.28F + 0.04F * Mth.sin(t * 0.3F), CYAN, 0.35F);
            case GEMHEAD -> glowAt(at(m, "gem", body).add(0, 0.1, 0), pose, buffers, 0.42F + 0.05F * Mth.sin(t * 0.25F),
                    PrismaticLightGeometry.SPECTRUM[((int) (t / 6)) % PrismaticLightGeometry.SPECTRUM.length], 0.22F);
            default -> { }
        }
        int kind = a.castKind();
        float age = a.castAge(pt);
        int r = PrismweaverAcolyteEntity.ORB_RELEASE;
        if (kind == 0 || age < 0 || age >= r + 3) return;
        float grow = key(age, 0, 0.05F, r - 1, 0.32F, r, 0.5F, r + 3, 0);
        Vec3 hand = at(m, kind == PrismweaverAcolyteEntity.CAST_ORB ? "arm_r_wrist" : "arm_l_wrist", body);
        int c = PrismaticLightGeometry.SPECTRUM[((int) (age / 2)) % PrismaticLightGeometry.SPECTRUM.length];
        glowAt(hand, pose, buffers, grow, c, 0.75F);
        glowAt(hand, pose, buffers, grow * 0.45F, PALE, 0.8F);
    }

    private static float key(float t, float... kv) {
        return com.oculifelis.prismaticanomaly.client.model.PosedHumanoidModel.key(t, kv);
    }
}

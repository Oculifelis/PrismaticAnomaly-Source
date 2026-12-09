package com.oculifelis.prismaticanomaly.client.renderer;

import com.oculifelis.prismaticanomaly.client.model.WardenBeastModel;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Renders a warden beast at 0.8 scale with its glowmask lit. */
public class WardenBeastRenderer<T extends WardenBeastEntity> extends GeoEntityRenderer<T> {
    public WardenBeastRenderer(EntityRendererProvider.Context ctx, float shadow) {
        super(ctx, new WardenBeastModel<>());
        this.shadowRadius = shadow;
        withScale(0.8F);
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}

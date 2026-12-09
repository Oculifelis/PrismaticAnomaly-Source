package com.oculifelis.prismaticanomaly.client.renderer;

import com.oculifelis.prismaticanomaly.client.model.PrismweaverArmorModel;
import com.oculifelis.prismaticanomaly.item.PrismweaverArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class PrismweaverArmorRenderer extends GeoArmorRenderer<PrismweaverArmorItem> {
    public PrismweaverArmorRenderer() {
        super(new PrismweaverArmorModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}

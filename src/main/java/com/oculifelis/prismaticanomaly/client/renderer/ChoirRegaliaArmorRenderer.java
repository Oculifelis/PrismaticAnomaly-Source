package com.oculifelis.prismaticanomaly.client.renderer;

import com.oculifelis.prismaticanomaly.client.model.ChoirRegaliaArmorModel;
import com.oculifelis.prismaticanomaly.item.ChoirRegaliaArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class ChoirRegaliaArmorRenderer extends GeoArmorRenderer<ChoirRegaliaArmorItem> {
    public ChoirRegaliaArmorRenderer() {
        super(new ChoirRegaliaArmorModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}

package com.jhelper.client;

import com.jhelper.entity.JEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JRenderer extends GeoEntityRenderer<JEntity> {
    public JRenderer(EntityRendererProvider.Context context) {
        super(context, new JModel());
    }
}

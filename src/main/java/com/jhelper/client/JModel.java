package com.jhelper.client;

import com.jhelper.JHelperMod;
import com.jhelper.entity.JEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class JModel extends GeoModel<JEntity> {

    @Override
    public ResourceLocation getModelResource(JEntity entity) {
        return new ResourceLocation(JHelperMod.MOD_ID, "geo/helper.geo.json");
    }

    /** Текстура меняется вместе с лицом (эмоцией) J. */
    @Override
    public ResourceLocation getTextureResource(JEntity entity) {
        return new ResourceLocation(JHelperMod.MOD_ID, "textures/entity/skin_" + entity.getFace() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(JEntity entity) {
        return new ResourceLocation(JHelperMod.MOD_ID, "animations/helper.animation.json");
    }
}

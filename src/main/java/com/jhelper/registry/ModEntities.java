package com.jhelper.registry;

import com.jhelper.JHelperMod;
import com.jhelper.entity.JEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES, JHelperMod.MOD_ID);

    public static final RegistryObject<EntityType<JEntity>> J = ENTITIES.register("j",
            () -> EntityType.Builder.of(JEntity::new, MobCategory.CREATURE)
                    .sized(1.0F, 6.0F)
                    .clientTrackingRange(10)
                    .build("j"));
}

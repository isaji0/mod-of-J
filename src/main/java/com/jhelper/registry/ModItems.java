package com.jhelper.registry;

import com.jhelper.JHelperMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, JHelperMod.MOD_ID);

    public static final RegistryObject<Item> J_SPAWN_EGG = ITEMS.register("j_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.J, 0x000000, 0xFFFFFF, new Item.Properties()));
}

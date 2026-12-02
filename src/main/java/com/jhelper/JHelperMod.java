package com.jhelper;

import com.jhelper.logic.JData;
import com.jhelper.registry.ModEntities;
import com.jhelper.registry.ModItems;
import com.jhelper.registry.ModMenus;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(JHelperMod.MOD_ID)
public class JHelperMod {
    public static final String MOD_ID = "jhelper";

    public JHelperMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModMenus.MENUS.register(bus);
        try {
            JData.load();
        } catch (Exception e) {
            throw new RuntimeException("J: не удалось загрузить команды и реплики", e);
        }
    }
}

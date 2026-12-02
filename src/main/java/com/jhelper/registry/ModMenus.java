package com.jhelper.registry;

import com.jhelper.JHelperMod;
import com.jhelper.menu.JMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, JHelperMod.MOD_ID);

    public static final RegistryObject<MenuType<JMenu>> J_MENU =
            MENUS.register("j_menu", () -> IForgeMenuType.create(JMenu::new));
}

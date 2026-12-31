// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.function.Supplier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import org.gt6modern.neoforge.machine.CrusherMenu;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

/** Menu registrations for server-authoritative machine interaction. */
public final class Gt6Menus {
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.BasicProcessingMenu>> BASIC_PROCESSING =
        Gt6Registries.MENUS.register("basic_processing", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.BasicProcessingMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.BasicProcessingMenu>> LV_AUTOCRAFTER =
        Gt6Registries.MENUS.register("lv_autocrafter", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.BasicProcessingMenu::lvAutocrafter, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ToolCraftingTableMenu>> TOOL_CRAFTING_TABLE =
        Gt6Registries.MENUS.register("tool_crafting_table",
            () -> new MenuType<>(ToolCraftingTableMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ToolCraftingTableMenu>> TOOL_CRAFTING_STORAGE =
        Gt6Registries.MENUS.register("tool_crafting_storage",
            () -> new MenuType<>(ToolCraftingTableMenu::storage, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CrusherMenu>> KINETIC_CRUSHER =
        Gt6Registries.MENUS.register(
            "kinetic_crusher",
            () -> new MenuType<>(CrusherMenu::new, FeatureFlags.VANILLA_SET)
        );


    /** P12-G08 S4: the 36-slot Bumbliary machine menu. */
    public static final Supplier<MenuType<org.gt6modern.neoforge.block.BumbliaryMenu>>
        BUMBLIARY = Gt6Registries.MENUS.register(
            "bumbliary",
            () -> new MenuType<>(org.gt6modern.neoforge.block.BumbliaryMenu::new,
                FeatureFlags.VANILLA_SET)
        );

    /** P12-G08 S2: the 3-slot Bumblelyzer analyzer menu. */
    public static final Supplier<MenuType<org.gt6modern.neoforge.block.BumblelyzerMenu>>
        BUMBLELYZER = Gt6Registries.MENUS.register(
            "bumblelyzer",
            () -> new MenuType<>(org.gt6modern.neoforge.block.BumblelyzerMenu::new,
                FeatureFlags.VANILLA_SET)
        );

    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.EnderGarbageBinMenu>> ENDER_GARBAGE_BIN =
        Gt6Registries.MENUS.register("ender_garbage_bin", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.EnderGarbageBinMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.MechanicalSafeMenu>> MECHANICAL_SAFE =
        Gt6Registries.MENUS.register("mechanical_safe", () -> new MenuType<>(
            (id, inventory) -> new org.gt6modern.neoforge.machine.MechanicalSafeMenu(
                Gt6Menus.MECHANICAL_SAFE.get(), id, inventory), FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.FilterMenu>> FILTER =
        Gt6Registries.MENUS.register("filter", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.FilterMenu::new54, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.FilterMenu>> FILTER_PREFIX =
        Gt6Registries.MENUS.register("filter_prefix", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.FilterMenu::prefix1, FeatureFlags.VANILLA_SET));

    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.UsbSwitchMenu>> USB_SWITCH =
        Gt6Registries.MENUS.register("usb_switch", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.UsbSwitchMenu::usb, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<org.gt6modern.neoforge.machine.UsbSwitchMenu>> HDD_SWITCH =
        Gt6Registries.MENUS.register("hdd_switch", () -> new MenuType<>(
            org.gt6modern.neoforge.machine.UsbSwitchMenu::hdd, FeatureFlags.VANILLA_SET));
    private Gt6Menus() {
    }

    static void bootstrap() {
        // Class initialization owns the deferred registration above.
    }
}

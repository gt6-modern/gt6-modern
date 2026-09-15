// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.function.Supplier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import org.gt6modern.neoforge.machine.CrusherMenu;

/** Menu registrations for server-authoritative machine interaction. */
public final class Gt6Menus {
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

    private Gt6Menus() {
    }

    static void bootstrap() {
        // Class initialization owns the deferred registration above.
    }
}

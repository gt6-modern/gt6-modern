// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.entity.Gt6ArrowSpecs;
import org.gt6modern.neoforge.registration.Gt6Registries;

/** The three standalone GT arrow items (wooden, plastic, potion). */
public final class Gt6ArrowItems {
    public static final DeferredHolder<Item, Gt6ArrowItem> WOODEN_ARROW =
        Gt6Registries.ITEMS.register("wooden_arrow",
            () -> new Gt6ArrowItem(Gt6ArrowSpecs.WOODEN, false, new Item.Properties()));

    public static final DeferredHolder<Item, Gt6ArrowItem> PLASTIC_ARROW =
        Gt6Registries.ITEMS.register("plastic_arrow",
            () -> new Gt6ArrowItem(Gt6ArrowSpecs.PLASTIC, false, new Item.Properties()));

    public static final DeferredHolder<Item, Gt6ArrowItem> POTION_ARROW =
        Gt6Registries.ITEMS.register("potion_arrow",
            () -> new Gt6ArrowItem(Gt6ArrowSpecs.POTION, true, new Item.Properties()));

    /** id -> item holder, used by the audit and the dispense registration. */
    public static final Map<NamespacedId, DeferredHolder<Item, Gt6ArrowItem>> ALL = all();

    private static Map<NamespacedId, DeferredHolder<Item, Gt6ArrowItem>> all() {
        Map<NamespacedId, DeferredHolder<Item, Gt6ArrowItem>> result = new LinkedHashMap<>();
        result.put(new NamespacedId("gt6modern", "wooden_arrow"), WOODEN_ARROW);
        result.put(new NamespacedId("gt6modern", "plastic_arrow"), PLASTIC_ARROW);
        result.put(new NamespacedId("gt6modern", "potion_arrow"), POTION_ARROW);
        return Collections.unmodifiableMap(result);
    }

    /** Forces class initialization so the holders register before binding. */
    public static void bootstrap() {}

    private Gt6ArrowItems() {}
}

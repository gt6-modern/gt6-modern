// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.gt6modern.neoforge.registration.Gt6Registries;

/**
 * The five KEYS_CHEAP dungeon keys (P12-G08 S7, GAP-11 lock half, D-5;
 * legacy {@code IL.java} L518 {@code KEYS_CHEAP = {Brass, Bronze, Iron,
 * Lead, Tin}}), one registry id per key material.
 */
public final class DungeonKeyItems {
    public static final DeferredHolder<Item, DungeonKeyItem> BRASS_KEY =
        Gt6Registries.ITEMS.register("dungeon_key_brass",
            () -> new DungeonKeyItem(new Item.Properties()));

    public static final DeferredHolder<Item, DungeonKeyItem> BRONZE_KEY =
        Gt6Registries.ITEMS.register("dungeon_key_bronze",
            () -> new DungeonKeyItem(new Item.Properties()));

    public static final DeferredHolder<Item, DungeonKeyItem> IRON_KEY =
        Gt6Registries.ITEMS.register("dungeon_key_iron",
            () -> new DungeonKeyItem(new Item.Properties()));

    public static final DeferredHolder<Item, DungeonKeyItem> LEAD_KEY =
        Gt6Registries.ITEMS.register("dungeon_key_lead",
            () -> new DungeonKeyItem(new Item.Properties()));

    public static final DeferredHolder<Item, DungeonKeyItem> TIN_KEY =
        Gt6Registries.ITEMS.register("dungeon_key_tin",
            () -> new DungeonKeyItem(new Item.Properties()));

    /** material -> item holder, used by the audit and the key stocking. */
    public static final Map<String, DeferredHolder<Item, DungeonKeyItem>> ALL = all();

    private static Map<String, DeferredHolder<Item, DungeonKeyItem>> all() {
        Map<String, DeferredHolder<Item, DungeonKeyItem>> result = new LinkedHashMap<>();
        for (String material : DungeonKeyPlan.KEY_MATERIALS) {
            result.put(material, switch (material) {
                case "brass" -> BRASS_KEY;
                case "bronze" -> BRONZE_KEY;
                case "iron" -> IRON_KEY;
                case "lead" -> LEAD_KEY;
                case "tin" -> TIN_KEY;
                default -> throw new IllegalStateException("Unknown KEYS_CHEAP material: " + material);
            });
        }
        return Collections.unmodifiableMap(result);
    }

    /** Forces class initialization so the holders register before binding. */
    public static void bootstrap() {}

    private DungeonKeyItems() {}
}

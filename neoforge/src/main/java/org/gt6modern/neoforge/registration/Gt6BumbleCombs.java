// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.bee.BumbleComb;

/**
 * P12-G08 S4: the 20 GT6-native honeycomb product items.
 *
 * <p>Behavioral port of {@code MultiItemBumbles.bumbleProductStack} (pinned legacy
 * {@code 3703e403}): one comb item per product family ({@code meta / 100}). The
 * registry paths are the stable {@link BumbleComb#id()} values; addon combs are
 * intentionally not ported (G08 gap plan).</p>
 */
public final class Gt6BumbleCombs {

    /** Registry item suppliers keyed in {@link BumbleComb#ALL} order. */
    public static final List<java.util.function.Supplier<? extends net.minecraft.world.item.Item>> ITEMS =
        registerCombs();

    private static List<java.util.function.Supplier<? extends net.minecraft.world.item.Item>> registerCombs() {
        List<java.util.function.Supplier<? extends net.minecraft.world.item.Item>> result =
            new ArrayList<>(BumbleComb.ALL.size());
        for (BumbleComb comb : BumbleComb.ALL) {
            // Legacy MultiItemFood.java:226-239: the Honey, Water, Jungle, Shroomy and
            // Royal combs carry a FoodStat row and are edible; the other combs are not.
            var food = org.gt6modern.core.food.CombFoodDefinitions.find(
                org.gt6modern.core.registry.NamespacedId.parse("gt6modern:comb_" + comb.id()));
            result.add(Gt6Registries.ITEMS.register(
                "comb_" + comb.id(),
                () -> food.<net.minecraft.world.item.Item>map(definition ->
                        new org.gt6modern.neoforge.item.CatalogFoodItem(
                            new net.minecraft.world.item.Item.Properties(), definition))
                    .orElseGet(() -> new net.minecraft.world.item.Item(
                        new net.minecraft.world.item.Item.Properties()))));
        }
        return List.copyOf(result);
    }

    /** The comb item for a queen meta (legacy {@code bumbleProductStack}). */
    public static net.minecraft.world.item.Item itemForMeta(int meta) {
        return item(BumbleComb.forMeta(meta));
    }

    public static net.minecraft.world.item.Item item(BumbleComb comb) {
        return ITEMS.get(BumbleComb.ALL.indexOf(comb)).get();
    }

    private Gt6BumbleCombs() {
    }

    /** Forces class initialization before the deferred register is attached. */
    static void bootstrap() {
    }
}

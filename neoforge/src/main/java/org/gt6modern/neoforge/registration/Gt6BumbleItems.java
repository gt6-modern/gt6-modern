// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;

/**
 * P12-G08 S2: bumblebee item registrations.
 *
 * <p>One registry item per caste (drone/princess/queen/dead); species, scan state and
 * genes travel in Data Components. Creative visibility follows the legacy per-variant
 * flags: queen and dead stacks are hidden from the creative tab while drones and
 * princesses are shown (pinned legacy {@code 3703e403}, {@code MultiItemBumbles.make};
 * the global {@code SHOW_BUMBLEBEES=F} hide switch is intentionally not carried over —
 * see {@code docs/reference/DECISIONS.md} D135).</p>
 */
public final class Gt6BumbleItems {
    public static final ResourceLocation DRONE_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumble_drone");
    public static final ResourceLocation PRINCESS_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumble_princess");
    public static final ResourceLocation QUEEN_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumble_queen");
    public static final ResourceLocation DEAD_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumble_dead");

    public static final Supplier<? extends Item> DRONE = Gt6Registries.ITEMS.register(
        "bumble_drone", () -> new BumbleBeeItem(BumbleMeta.DRONE, new Item.Properties()));
    public static final Supplier<? extends Item> PRINCESS = Gt6Registries.ITEMS.register(
        "bumble_princess", () -> new BumbleBeeItem(BumbleMeta.PRINCESS, new Item.Properties()));
    public static final Supplier<? extends Item> QUEEN = Gt6Registries.ITEMS.register(
        "bumble_queen", () -> new BumbleBeeItem(BumbleMeta.QUEEN, new Item.Properties()));
    public static final Supplier<? extends Item> DEAD = Gt6Registries.ITEMS.register(
        "bumble_dead", () -> new BumbleBeeItem(BumbleMeta.DEAD, new Item.Properties()));

    /** P12-G08 S3: BlockItem of the bumble hive block (creative/claiming access). */
    public static final ResourceLocation HIVE_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumble_hive");
    public static final Supplier<net.minecraft.world.item.BlockItem> HIVE =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            "bumble_hive", Gt6Blocks.BUMBLE_HIVE, new Item.Properties());

    /** P12-G08 S4: BlockItems of the Bumbliary machines (legacy MTE 32741 / 32007). */
    public static final ResourceLocation BUMBLIARY_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumbliary");
    public static final ResourceLocation BUMBLIARY_ADVANCED_ID = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "bumbliary_advanced");
    public static final Supplier<net.minecraft.world.item.BlockItem> BUMBLIARY =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            "bumbliary", Gt6Blocks.BUMBLIARY, new Item.Properties());
    public static final Supplier<net.minecraft.world.item.BlockItem> BUMBLIARY_ADVANCED =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            "bumbliary_advanced", Gt6Blocks.BUMBLIARY_ADVANCED, new Item.Properties());

    /** P12-G08 S2: BlockItems of the five Bumblelyzer voltage tiers (MTE 20541-20545). */
    public static final java.util.List<? extends Supplier<net.minecraft.world.item.BlockItem>>
        BUMBLELYZERS = Gt6Blocks.BUMBLELYZER_IDS.stream()
            .map(id -> Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), Gt6Blocks.BUMBLELYZERS.get(Gt6Blocks.BUMBLELYZER_IDS.indexOf(id)),
                new Item.Properties()))
            .toList();

    /** All four caste items keyed by their registry ids. */
    public static Map<ResourceLocation, Supplier<? extends Item>> bumbleItems() {
        return BUMBLE_ITEMS;
    }

    private static final Map<ResourceLocation, Supplier<? extends Item>> BUMBLE_ITEMS =
        registerBumbleItems();

    private static Map<ResourceLocation, Supplier<? extends Item>> registerBumbleItems() {
        Map<ResourceLocation, Supplier<? extends Item>> result = new LinkedHashMap<>();
        result.put(DRONE_ID, DRONE);
        result.put(PRINCESS_ID, PRINCESS);
        result.put(QUEEN_ID, QUEEN);
        result.put(DEAD_ID, DEAD);
        return Collections.unmodifiableMap(result);
    }

    private Gt6BumbleItems() {
    }

    /** Forces class initialization before the deferred register is attached. */
    static void bootstrap() {
    }
}

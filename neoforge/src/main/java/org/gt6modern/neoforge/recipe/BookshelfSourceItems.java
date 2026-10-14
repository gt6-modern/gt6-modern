// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.LinkedHashMap;
import java.util.Map;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.registry.NamespacedId;

/** Exact pinned BOOK_REGISTER / BOOKS_NORMAL / BOOKS_ENCHANTED declarations.
 * Source display tier and enchanting membership are independent: a lever looks like
 * tier 1, but is not a book. Only already registered catalog identities are admitted.
 */
public final class BookshelfSourceItems {
    public record Profile(int tier, int enchantPoints) {}
    private static final Map<String, Profile> SOURCE = sourceEntries();
    private static final Map<NamespacedId, Profile> REGISTERED = registeredEntries();

    private BookshelfSourceItems() {}

    public static Map<String, Profile> sourceIdentities() { return SOURCE; }
    public static Map<NamespacedId, Profile> entries() { return REGISTERED; }

    private static Map<String, Profile> sourceEntries() {
        Map<String, Profile> result = new LinkedHashMap<>();
        // MultiItemBooks.addItems L51-68. The constructor's wildcard tier 3 is
        // overridden by every registered concrete book below.
        int[] coloredTiers = {3, 4, 5, 6, 7, 8, 9, 10, 1, 48, 49};
        for (int i = 0; i < coloredTiers.length; i++) {
            source(result, "MultiItemBooks", i, coloredTiers[i], 1);
            source(result, "MultiItemBooks", 1000 + i, coloredTiers[i], 1);
        }
        source(result, "MultiItemBooks", 32000, 12, 1);
        source(result, "MultiItemBooks", 32001, 12, 1);
        source(result, "MultiItemBooks", 32002, 11, 1);
        source(result, "MultiItemBooks", 32003, 11, 1);
        source(result, "MultiItemBooks", 32004, 10, 1);
        source(result, "MultiItemBooks", 32005, 10, 1);
        source(result, "MultiItemBooks", 32700, 13, 2);
        source(result, "MultiItemBooks", 32765, 53, 1);
        source(result, "MultiItemBooks", 32766, 11, 1);
        // MultiItemRandomTools L429-463, 515-523, 555-580, 589-601.
        source(result, "MultiItemRandomTools", 7002, 26, 0);
        source(result, "MultiItemRandomTools", 7003, 26, 0);
        source(result, "MultiItemRandomTools", 7010, 25, 0);
        source(result, "MultiItemRandomTools", 7011, 28, 0);
        range(result, "MultiItemRandomTools", 7030, 7045, 27);
        range(result, "MultiItemRandomTools", 7990, 7998, 18);
        source(result, "MultiItemRandomTools", 9000, 1, 0);
        range(result, "MultiItemRandomTools", 12000, 12001, 57);
        range(result, "MultiItemRandomTools", 12002, 12003, 58);
        range(result, "MultiItemRandomTools", 12008, 12009, 59);
        range(result, "MultiItemRandomTools", 30000, 30009, 1);
        // MultiItemTechnological explicit shape/mold/blade and data media rows.
        range(result, "MultiItemTechnological", 10000, 10031, 45);
        range(result, "MultiItemTechnological", 10200, 10231, 55);
        range(result, "MultiItemTechnological", 10800, 10805, 45);
        range(result, "MultiItemTechnological", 10896, 10898, 45);
        range(result, "MultiItemTechnological", 10900, 10907, 45);
        range(result, "MultiItemTechnological", 32001, 32004, 54);
        range(result, "MultiItemTechnological", 32021, 32024, 54);
        return Map.copyOf(result);
    }

    private static Map<NamespacedId, Profile> registeredEntries() {
        Map<NamespacedId, Profile> result = new LinkedHashMap<>();
        // LoaderBookList.run L33-53. wooden_button is specifically modern oak_button.
        base(result, "gt6modern:selector_tag", 43, 0);
        for (String path : new String[] {"paper", "name_tag", "map"}) base(result, "minecraft:" + path, 25, 0);
        base(result, "minecraft:filled_map", 26, 0);
        for (String path : new String[] {"book", "writable_book", "written_book"}) base(result, "minecraft:" + path, 1, 1);
        base(result, "minecraft:enchanted_book", 2, 2);
        base(result, "minecraft:item_frame", 34, 0);
        base(result, "minecraft:painting", 34, 0);
        base(result, "minecraft:oak_button", 1, 0);
        base(result, "minecraft:stone_button", 2, 0);
        base(result, "minecraft:lever", 1, 0);
        base(result, "minecraft:redstone_torch", 2, 0);
        base(result, "minecraft:cobblestone", 255, 0);
        for (var item : CompleteContentCatalog.loadDefault().standaloneItems()) {
            Profile profile = SOURCE.get(item.legacyIdentity());
            if (profile != null) result.put(NamespacedId.parse("gt6modern:" + item.registryPath()), profile);
        }
        return Map.copyOf(result);
    }

    private static void base(Map<NamespacedId, Profile> into, String id, int tier, int points) {
        into.put(NamespacedId.parse(id), new Profile(tier, points));
    }
    private static void source(Map<String, Profile> into, String owner, int meta, int tier, int points) {
        into.put(owner + ":" + meta, new Profile(tier, points));
    }
    private static void range(Map<String, Profile> into, String owner, int first, int last, int tier) {
        for (int meta = first; meta <= last; meta++) source(into, owner, meta, tier, 0);
    }
}

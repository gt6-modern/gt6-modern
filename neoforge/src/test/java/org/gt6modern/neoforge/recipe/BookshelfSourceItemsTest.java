// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class BookshelfSourceItemsTest {
    @Test void displayTiersNeverStandInForEnchantingMembership() {
        assertEquals(new BookshelfSourceItems.Profile(1, 1), profile("minecraft:book"));
        assertEquals(new BookshelfSourceItems.Profile(1, 0), profile("minecraft:lever"));
        assertEquals(new BookshelfSourceItems.Profile(2, 2), profile("minecraft:enchanted_book"));
        assertEquals(new BookshelfSourceItems.Profile(2, 0), profile("minecraft:redstone_torch"));
        assertEquals(new BookshelfSourceItems.Profile(13, 2), source("MultiItemBooks:32700"));
        assertEquals(new BookshelfSourceItems.Profile(12, 1), source("MultiItemBooks:32000"));
        assertEquals(new BookshelfSourceItems.Profile(255, 0), profile("minecraft:cobblestone"));
        assertNull(profile("minecraft:spruce_button"));
        assertNull(profile("minecraft:knowledge_book"));
    }

    @Test void onlyConcreteAlreadyRegisteredGtIdentitiesAreAdmitted() {
        var source = BookshelfSourceItems.sourceIdentities();
        var actual = BookshelfSourceItems.entries();
        Map<NamespacedId, BookshelfSourceItems.Profile> expectedGt = new HashMap<>();
        for (var item : CompleteContentCatalog.loadDefault().standaloneItems()) {
            if (source.containsKey(item.legacyIdentity())) expectedGt.put(
                NamespacedId.parse("gt6modern:" + item.registryPath()), source.get(item.legacyIdentity()));
        }
        expectedGt.put(NamespacedId.parse("gt6modern:selector_tag"), new BookshelfSourceItems.Profile(43, 0));
        assertEquals(expectedGt, actual.entrySet().stream().filter(e -> e.getKey().namespace().equals("gt6modern"))
            .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
        assertNull(source.get("MultiItemTechnological:10032"));
        assertNull(source.get("MultiItemTechnological:32000"));
        assertNull(source.get("MultiItemRandomTools:12004"));
    }

    @Test void everyPinnedTechnologicalExplicitBookDeclarationMatchesExactTier() throws Exception {
        String sourceText = legacy("gregtech/items/MultiItemTechnological.java");
        Pattern row = Pattern.compile("addItem\\(\\s*(\\d+),[^\\n]*BooksGT\\.BOOK_REGISTER\\.put\\(last\\(\\), \\(byte\\)(\\d+)\\)");
        var matcher = row.matcher(sourceText);
        Map<String, BookshelfSourceItems.Profile> expected = new HashMap<>();
        while (matcher.find()) expected.put("MultiItemTechnological:" + matcher.group(1),
            new BookshelfSourceItems.Profile(Integer.parseInt(matcher.group(2)), 0));
        assertEquals(89, expected.size(), "pinned technological declarations changed");
        assertEquals(expected, BookshelfSourceItems.sourceIdentities().entrySet().stream()
            .filter(e -> e.getKey().startsWith("MultiItemTechnological:"))
            .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    @Test void sourceBookLoopAndConcretePointsAreCovered() throws Exception {
        String sourceText = legacy("gregtech/items/MultiItemBooks.java");
        assertTrue(sourceText.contains("i < 11"));
        assertTrue(sourceText.contains("i>8?39+i:i==8?1:3+i"));
        for (int i = 0; i < 11; i++) for (int offset : new int[] {0, 1000}) {
            assertEquals(new BookshelfSourceItems.Profile(i > 8 ? 39 + i : i == 8 ? 1 : 3 + i, 1),
                source("MultiItemBooks:" + (offset + i)));
        }
        assertTrue(sourceText.contains("BooksGT.BOOKS_ENCHANTED.add(last()); IL.Book_Aspectonomicon"));
        assertEquals(31, BookshelfSourceItems.sourceIdentities().keySet().stream().filter(k -> k.startsWith("MultiItemBooks:")).count());
        assertTrue(legacy("gregapi/load/LoaderBookList.java").contains("Blocks.wooden_button"));
    }

    @Test void registryPublicationKeepsBasePointsSeparateFromReloadOwnedRecords() {
        OreDictionaryBookRegistry.publish(OreDictionaryBookRegistry.prepareSource(java.util.List.of(), OreDictionaryBookRegistry.baseEntries()));
        assertEquals(1, OreDictionaryBookRegistry.enchantPoints(new ItemStack(Items.WRITTEN_BOOK)));
        assertEquals(2, OreDictionaryBookRegistry.enchantPoints(new ItemStack(Items.ENCHANTED_BOOK)));
        assertEquals(0, OreDictionaryBookRegistry.enchantPoints(new ItemStack(Items.STONE_BUTTON)));
        assertEquals(255, OreDictionaryBookRegistry.tier(new ItemStack(Items.COBBLESTONE)).orElseThrow());
    }

    private static BookshelfSourceItems.Profile source(String id) { return BookshelfSourceItems.sourceIdentities().get(id); }
    private static BookshelfSourceItems.Profile profile(String id) { return BookshelfSourceItems.entries().get(NamespacedId.parse(id)); }
    private static String legacy(String path) throws Exception {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.isDirectory(root.resolve("legacy-reference/src/main/java"))) root = root.getParent();
        assertNotNull(root, "pinned legacy checkout required");
        return Files.readString(root.resolve("legacy-reference/src/main/java/" + path));
    }
}

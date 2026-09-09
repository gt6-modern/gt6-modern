// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.neoforge.registration.Gt6CreativeTabs;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/** Run only with the already game-verified F04/F05 carrier registration closure. */
class OwnerPaletteCreativePresentationTest {
    @Test void approvedWoodAndBalePalettesAreDiscoverableWithoutWorldOrientation() throws Exception {
        for (String id : List.of("beam_1", "beam_2", "beam_3", "beam_1_fireproof",
                "beam_2_fireproof", "beam_3_fireproof", "bale_crop", "bale_grass")) assertPalette(id, 4);
        for (String id : List.of("planks", "planks_fireproof", "planks_slab", "planks_fireproof_slab")) {
            assertPalette(id, 16);
        }
    }

    @Test void singleSpeciesWoodRetainsOnlyItsCanonicalDefault() throws Exception {
        for (String id : List.of("planks2", "planks2_fireproof", "planks2_slab", "planks2_fireproof_slab")) {
            var stacks = emit(id);
            assertEquals(1, stacks.size(), id);
            var item = Gt6Items.catalogBlockItems().get(ResourceLocation.parse("gt6modern:" + id)).get();
            assertTrue(ItemStack.isSameItemSameComponents(new ItemStack(item), stacks.getFirst()), id);
        }
    }

    private static void assertPalette(String id, int count) throws Exception {
        var stacks = emit(id);
        assertEquals(count, stacks.size(), id);
        for (int value = 0; value < count; value++) assertEquals(Map.of("variant", Integer.toString(value)),
            stacks.get(value).getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).properties(), id);
    }

    private static List<ItemStack> emit(String id) throws Exception {
        var item = Gt6Items.catalogBlockItems().get(ResourceLocation.parse("gt6modern:" + id));
        assertNotNull(item, "actual owner carrier required: " + id);
        var method = Gt6CreativeTabs.class.getDeclaredMethod("accept", Supplier.class, Set.class, CreativeModeTab.Output.class);
        method.setAccessible(true);
        var stacks = new ArrayList<ItemStack>();
        CreativeModeTab.Output output = (stack, visibility) -> stacks.add(stack.copy());
        Set<Item> added = new LinkedHashSet<>();
        method.invoke(null, item, added, output);
        method.invoke(null, item, added, output);
        return stacks;
    }
}

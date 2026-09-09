// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.neoforge.registration.Gt6CreativeTabs;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class CreativePalettePresentationTest {
    // Detects default-only creative output and duplicate default palette entries.
    @Test void sevenSourceColorCarriersExposeSixteenUsableDistinctStacks() throws Exception {
        for (String id : List.of("asphalt", "cfoam", "cfoam_fresh", "concrete",
                "concrete_reinforced", "glass", "glass_glow")) {
            var item = Gt6Items.catalogBlockItems().get(ResourceLocation.parse("gt6modern:" + id));
            assertNotNull(item, id);
            List<ItemStack> stacks = emitTwice(item);
            assertEquals(16, stacks.size(), id);
            for (int value = 0; value < 16; value++) {
                assertEquals(item.get(), stacks.get(value).getItem());
                assertEquals(java.util.Map.of("color", Integer.toString(value)),
                    stacks.get(value).getOrDefault(DataComponents.BLOCK_STATE,
                        BlockItemStateProperties.EMPTY).properties(), id);
            }
        }
    }

    @Test void unrelatedItemsRetainOneUnmodifiedDefaultStack() throws Exception {
        var stacks = emitTwice(() -> Items.STONE);
        assertEquals(1, stacks.size());
        assertFalse(stacks.getFirst().has(DataComponents.BLOCK_STATE));
    }

    private static List<ItemStack> emitTwice(Supplier<? extends Item> item) throws Exception {
        var method = Gt6CreativeTabs.class.getDeclaredMethod("accept", Supplier.class,
            Set.class, CreativeModeTab.Output.class);
        method.setAccessible(true);
        var stacks = new ArrayList<ItemStack>();
        CreativeModeTab.Output output = (stack, visibility) -> stacks.add(stack.copy());
        Set<Item> added = new LinkedHashSet<>();
        method.invoke(null, item, added, output);
        method.invoke(null, item, added, output);
        return stacks;
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.junit.jupiter.api.Test;

class InvalidToolAppearanceTest {
    @Test
    void unknownButDecodedMaterialIsVisiblyInvalidWithoutCrashingOrRewritingState() {
        var stack = new ItemStack(Items.IRON_PICKAXE);
        var state = new ToolItemState(1, MaterialId.gt6Modern("absent_display_material"),
            MaterialId.gt6Modern("absent_handle_material"), 100, 0, 0, 0, 0, "default");
        ToolItemStateAdapter.write(stack, state);
        assertEquals(0xffff00ff, assertDoesNotThrow(() -> StandaloneToolPresentation.tint(stack, 0, "pickaxe")));
        assertEquals(0xffff00ff, assertDoesNotThrow(() -> StandaloneToolPresentation.tint(stack, 2, "pickaxe")));
        assertEquals(state, ToolItemStateAdapter.read(stack).orElseThrow(), "Rendering must never repair gameplay state");
    }
}

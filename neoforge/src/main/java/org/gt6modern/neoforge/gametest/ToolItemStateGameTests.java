// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolItemStateGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualToolStackPersistsLongWearAndBothMaterials(GameTestHelper helper) {
        // A vanilla int damage field or a missing custom component loses this real stack state.
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        if (stack.isEmpty()) throw new GameTestAssertException("registered hammer fixture is missing");
        var state = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            10_000_000_000L, 5_000_000_000L, 0, 0, 0, "default");
        ToolItemStateAdapter.write(stack, state);
        var registries = helper.getLevel().registryAccess();
        ItemStack restored = ItemStack.parse(registries, stack.save(registries)).orElse(ItemStack.EMPTY);
        if (!ToolItemStateAdapter.read(restored).filter(state::equals).isPresent()) {
            throw new GameTestAssertException("actual hammer stack lost long wear or material state after serialization");
        }
        helper.succeed();
    }
}

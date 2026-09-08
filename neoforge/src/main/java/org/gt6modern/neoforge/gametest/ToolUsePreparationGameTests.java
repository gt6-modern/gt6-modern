// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolUsePreparationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void electricPreparationSpendsSourceUnitsOnlyWhenCommitted(GameTestHelper helper) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_drill_lv")));
        var initial = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("stainless_steel"),
            100_000, 400, 10_000, 100_000, 32, "default");
        ToolItemStateAdapter.write(stack, initial);
        var prepared = ToolItemStateAdapter.prepareUse(stack, 1_000, RandomSource.create(42));
        // Behavior_Tool: ceil(1000 source work * 100 tool damage / 10000) = 10 EU.
        if (prepared.isEmpty() || prepared.get().storedEnergy() != 9_990) {
            throw new GameTestAssertException("real electric tool preparation did not scale 1000 source work to 10 energy units");
        }
        if (!ToolItemStateAdapter.read(stack).filter(initial::equals).isPresent()) {
            throw new GameTestAssertException("electric preparation mutated the real held tool before world commit");
        }
        ToolItemStateAdapter.write(stack, prepared.get());
        if (ToolItemStateAdapter.read(stack).orElseThrow().storedEnergy() != 9_990) {
            throw new GameTestAssertException("real tool commit did not store the prepared charge");
        }
        helper.succeed();
    }
}

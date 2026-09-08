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
public final class ToolUnknownMaterialGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void unknownPrimaryMaterialRejectsWithoutMutationOrRandomConsumption(GameTestHelper helper) {
        ItemStack input = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_drill_lv")));
        var initial = new ToolItemState(1, MaterialId.gt6Modern("nonexistent_review_material"),
            MaterialId.gt6Modern("stainless_steel"), 100_000, 400, 10_000, 100_000, 32, "default");
        ToolItemStateAdapter.write(input, initial);
        var registries = helper.getLevel().registryAccess();
        ItemStack restored = ItemStack.parse(registries, input.save(registries)).orElseThrow();
        RandomSource used = RandomSource.create(42);
        RandomSource untouched = RandomSource.create(42);
        try {
            if (ToolItemStateAdapter.prepareUse(restored, "drill", 1_000, used).isPresent()) {
                throw new GameTestAssertException("unknown primary material permitted a real tool action");
            }
        } catch (IllegalArgumentException unresolvedMaterial) {
            throw new GameTestAssertException("unknown primary material escaped the real tool action preflight");
        }
        if (!ToolItemStateAdapter.read(restored).filter(initial::equals).isPresent()
            || used.nextLong() != untouched.nextLong()) {
            throw new GameTestAssertException("rejected unknown material changed tool state or consumed wear randomness");
        }
        helper.succeed();
    }
}

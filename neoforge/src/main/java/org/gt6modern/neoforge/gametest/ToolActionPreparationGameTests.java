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
public final class ToolActionPreparationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void universalSpadeUsesTheSelectedSourceCallbackFee(GameTestHelper helper) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_universalspade")));
        var initial = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100_000, 400, 0, 0, 0, "default");
        ToolItemStateAdapter.write(stack, initial);
        var crowbar = ToolItemStateAdapter.prepareUse(stack, "crowbar", 1_000, RandomSource.create(42));
        var shovel = ToolItemStateAdapter.prepareUse(stack, "shovel", 1_000, RandomSource.create(42));
        if (crowbar.isEmpty() || crowbar.get().damage() != 420
            || shovel.isEmpty() || shovel.get().damage() != 410) {
            throw new GameTestAssertException("real universal spade lost its action-specific 200 versus 100 damage ratio");
        }
        if (!ToolItemStateAdapter.read(stack).filter(initial::equals).isPresent()) {
            throw new GameTestAssertException("action preparation mutated the original tool");
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void scissorsExposesKnifeButNotAnInventedDrillBehavior(GameTestHelper helper) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_scissors")));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "default"));
        if (!ToolItemStateAdapter.supportsAction(stack, "knife")
            || ToolItemStateAdapter.supportsAction(stack, "drill")) {
            throw new GameTestAssertException("real scissors did not expose precisely its source knife behavior");
        }
        helper.succeed();
    }
}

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
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinStateGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void existingCoinPreservesExactTwoFaceRows(GameTestHelper helper) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:machine/placeable/32700")), 7);
        if (stack.isEmpty()) throw new GameTestAssertException("existing coin fixture is missing");
        var front = java.util.stream.IntStream.range(0, 16).map(row -> 1 << row).boxed().toList();
        var back = java.util.stream.IntStream.range(0, 16).map(row -> 65535 ^ (1 << row)).boxed().toList();
        var expected = new CoinItemState(1, MaterialId.gt6Modern("copper"), true, front, back);
        CoinItemStateAdapter.write(stack, expected);
        var registries = helper.getLevel().registryAccess();
        ItemStack restored = ItemStack.parse(registries, stack.save(registries)).orElse(ItemStack.EMPTY);
        if (restored.getCount() != 7 || !CoinItemStateAdapter.read(restored).filter(expected::equals).isPresent()) {
            throw new GameTestAssertException("existing coin stack lost material unique flag or exact two face patterns");
        }
        helper.succeed();
    }
}

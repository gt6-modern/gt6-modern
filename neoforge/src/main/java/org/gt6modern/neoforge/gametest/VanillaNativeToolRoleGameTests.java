// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Actual finite tool-role and selector-transition coverage required by F04 native recipes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class VanillaNativeToolRoleGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void finiteNativeToolRolesMatchAndRemainAfterCrafting(GameTestHelper helper) {
        checkTool("screwdriver", "craftingToolScrewdriver", 400);
        checkTool("wrench", "craftingToolWrench", 800);
        checkTool("softhammer", "craftingToolSoftHammer", 800);
        checkTool("scissors", "craftingToolScissors", 100);
        checkTool("knife", "craftingToolBlade", 100);
        checkBrokenBound("screwdriver", 400, 5);
        checkBrokenBound("wrench", 800, 17);
        checkBrokenBound("softhammer", 800, 25);
        checkBrokenBound("scissors", 100, 11);
        checkBrokenBound("knife", 100, 5);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void selectorResetAndScrewdriverTransitionAreActuallyCraftable(GameTestHelper helper) {
        ItemStack configured = selector(12);
        var resetInput = CraftingInput.of(1, 1, List.of(configured));
        var reset = helper.getLevel().getRecipeManager().getRecipeFor(
            RecipeType.CRAFTING, resetInput, helper.getLevel()).orElseThrow(
                () -> new GameTestAssertException("Selector reset recipe must match a configured selector"));
        require(configuration(reset.value().assemble(resetInput, helper.getLevel().registryAccess())) == 0,
            "Selector reset recipe must produce configuration zero");

        var transitionInput = CraftingInput.of(2, 2, List.of(
            tool("screwdriver"), ItemStack.EMPTY, ItemStack.EMPTY, selector(0)));
        var transition = helper.getLevel().getRecipeManager().getRecipeFor(
            RecipeType.CRAFTING, transitionInput, helper.getLevel()).orElseThrow(
                () -> new GameTestAssertException("Source configuration-one screwdriver layout must match"));
        require(configuration(transition.value().assemble(transitionInput, helper.getLevel().registryAccess())) == 1,
            "Source screwdriver layout must produce configuration one");
        helper.succeed();
    }

    private static void checkTool(String form, String role, long expectedCost) {
        ItemStack input = tool(form);
        require(ToolCraftingStateAdapter.matchesCraftingTool(input, role),
            form + " must match " + role);
        ItemStack remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(input,
            net.minecraft.util.RandomSource.create(1)).orElseThrow();
        long original = ToolItemStateAdapter.read(input).orElseThrow().damage();
        long changed = ToolItemStateAdapter.read(remainder).orElseThrow().damage();
        require(changed - original == expectedCost, form + " must use source raw crafting cost " + expectedCost);
        require(ToolItemStateAdapter.read(input).orElseThrow().damage() == original,
            "Crafting remainder must not mutate the input " + form);
    }

    private static void checkBrokenBound(String form, long cost, int expectedMaximum) {
        int observedMaximum = 0;
        for (int seed = 0; seed < 4096 && observedMaximum < expectedMaximum; seed++) {
            ItemStack input = tool(form);
            var state = ToolItemStateAdapter.read(input).orElseThrow();
            ToolItemStateAdapter.write(input, new ToolItemState(state.schemaVersion(), state.primaryMaterialId(),
                state.secondaryMaterialId(), state.maximumDurability(), state.maximumDurability() - cost + 1,
                state.storedEnergy(), state.energyCapacity(), state.voltage(), state.mode()));
            ItemStack remainder = ToolCraftingStateAdapter.prepareCraftingRemainder(input,
                net.minecraft.util.RandomSource.create(seed)).orElseThrow();
            require(BuiltInRegistries.ITEM.getKey(remainder.getItem()).toString().equals("gt6modern:form_scrap_gt"),
                form + " must break into GT scrap");
            require(remainder.getCount() >= 1 && remainder.getCount() <= expectedMaximum,
                form + " broken scrap count escaped source bound " + expectedMaximum);
            observedMaximum = Math.max(observedMaximum, remainder.getCount());
        }
        require(observedMaximum == expectedMaximum,
            form + " did not expose the source broken-item upper bound " + expectedMaximum);
    }

    private static ItemStack selector(int configuration) {
        ItemStack stack = item("selector_tag");
        stack.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), configuration);
        return stack;
    }

    private static int configuration(ItemStack stack) {
        Integer value = stack.get(Gt6DataComponents.SELECTOR_CONFIGURATION.get());
        if (value == null) throw new GameTestAssertException("Selector output lost its configuration");
        return value;
    }

    private static ItemStack tool(String form) {
        ItemStack stack = item("standalone_tool_" + form);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        return stack;
    }

    private static ItemStack item(String path) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
        if (stack.isEmpty()) throw new GameTestAssertException("Missing real F04 carrier " + path);
        return stack;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

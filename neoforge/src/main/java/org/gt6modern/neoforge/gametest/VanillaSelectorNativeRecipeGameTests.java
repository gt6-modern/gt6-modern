// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.HashSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Actual publication boundary for ItemIntegratedCircuit.java's 26 native recipes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class VanillaSelectorNativeRecipeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void publishesTwoZeroRecipesAndEveryConfigurationOneThroughTwentyFour(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
            .filter(holder -> holder.id().getNamespace().equals("gt6modern")
                && holder.id().getPath().startsWith("native/selector/"))
            .toList();
        require(recipes.size() == 26, "Expected 26 selector source recipes but got " + recipes.size());
        var configurations = new HashSet<Integer>();
        int zero = 0;
        for (var holder : recipes) {
            var output = holder.value().getResultItem(helper.getLevel().registryAccess());
            require(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output.getItem()).toString()
                    .equals("gt6modern:selector_tag"),
                "Selector recipe returned a foreign item " + holder.id());
            Integer configuration = output.get(Gt6DataComponents.SELECTOR_CONFIGURATION.get());
            require(configuration != null, "Selector recipe lost configuration " + holder.id());
            if (configuration == 0) zero++;
            else configurations.add(configuration);
        }
        require(zero == 2, "Expected two configuration-zero source recipes but got " + zero);
        require(configurations.equals(java.util.stream.IntStream.rangeClosed(1, 24).boxed()
                .collect(java.util.stream.Collectors.toSet())),
            "Selector recipes did not publish every configuration 1..24: " + configurations);
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

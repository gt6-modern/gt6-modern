// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodListenerConsumptionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void listenerOnlyApplesRestoreSourceNutritionAndReturnTheirOwnCores(GameTestHelper helper) {
        // MultiItemFood436/443/457; excluding listener-only declarations loses these behaviors.
        int[] identities = {210, 220, 240};
        int[] nutrition = {4, 5, 5};
        int[] sugar = {4, 8, 12};
        for (int index = 0; index < identities.length; index++) {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(10);
            var apple = stack("standalone_multi_item_food_" + identities[index]);
            require(apple.get(DataComponents.FOOD) != null, "Listener-only apple has no FOOD component");
            var result = apple.getItem().finishUsingItem(apple, helper.getLevel(), player);
            require(result.is(stack("standalone_multi_item_food_" + (identities[index] + 2)).getItem())
                    && result.getCount() == 1, "Eating apple did not return its exact source core");
            require(result.get(DataComponents.FOOD) == null, "Apple core was incorrectly made edible");
            require(player.getFoodData().getFoodLevel() == 10 + nutrition[index], "Apple source nutrition changed");
            require(PlayerFoodTracker.snapshot(player).sugar() == sugar[index], "Apple source tracker applied incorrectly");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void actualTaggedAppleCanningUsesFourNutritionInsteadOfInedibleFallback(GameTestHelper helper) {
        // Crops' apple helper obtains max(1, ST.food). Source green apple has nutrition4,
        // so RM.food_can selects Fruit tier index1 (can32), not fallback tier0 (can31).
        var adapter = new ItemStackRecipeAdapter();
        var registries = helper.getLevel().registryAccess();
        var apple = adapter.toRecipeInput(stack("standalone_multi_item_food_210"), registries).orElseThrow();
        var emptyCan = adapter.toRecipeInput(stack("standalone_multi_item_random_tools_998"), registries).orElseThrow();
        var match = UniversalProcessingRecipeManager.instance().index(registries).find(
            StarterRecipeMaps.CANNER, List.of(apple, emptyCan), List.of(), StarterEnergyTypes.ELECTRICITY, 16);
        require(match.isPresent(), "Actual registered apple tags were not published to the canning consumer");
        var output = match.orElseThrow().recipe().itemOutputs().getFirst();
        require(output.itemId().equals(NamespacedId.parse("gt6modern:standalone_multi_item_cans_32"))
            && output.itemCount() == 1, "Apple canning used wrong source nutrition tier");
        helper.succeed();
    }

    private static ItemStack stack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

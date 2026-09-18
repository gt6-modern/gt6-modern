// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.FoodProcessingDomain;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodVanillaRegistrationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualSourceSnapshotContainsThreeComponentBackedWheatForms(GameTestHelper helper) {
        // Loader_Recipes_Food93-95 listens to the three OM registrations. These
        // catalog forms share an Item and therefore must be replayed as real
        // component-bearing stacks by the one production source snapshot.
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var registrations = FoodProcessingDomain.sourceRegistrations(registries);
        var forms = List.of("dust", "dust_small", "dust_tiny");
        var names = List.of("dustWheat", "dustSmallWheat", "dustTinyWheat");
        for (int index = 0; index < forms.size(); index++) {
            var expected = MaterialFormStacks.create(MaterialId.gt6Modern("wheat"), forms.get(index), 1);
            var sourceTag = FoodCropRuleCatalog.tag(names.get(index));
            long matches = registrations.stream()
                .filter(registration -> registration.tags().contains(sourceTag))
                .map(registration -> adapter.toMinecraftOutput(registration, registries))
                .filter(actual -> ItemStack.isSameItemSameComponents(actual, expected))
                .count();
            if (matches != 1) throw new GameTestAssertException(
                "Actual source snapshot must contain exactly one component-backed " + names.get(index) + ": " + matches);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void sourceVanillaRegistrationsReachCanningWithoutSyntheticTags(GameTestHelper helper) {
        // LoaderItemData146/494/501: missing native source tag bindings otherwise leave
        // the domain's working callbacks unreachable for these actual vanilla items.
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var emptyCan = adapter.toRecipeInput(new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998"))), registries).orElseThrow();
        var inputs = List.of(Items.APPLE, Items.BEEF, Items.COD);
        int[] expectedCan = {32, 51, 61};
        for (int index = 0; index < inputs.size(); index++) {
            var input = adapter.toRecipeInput(new ItemStack(inputs.get(index)), registries).orElseThrow();
            if (index == 0) {
                long sources = FoodProcessingDomain.sourceRegistrations(registries).stream()
                    .filter(stack -> stack.itemId().equals(input.itemId()))
                    .filter(stack -> stack.tags().contains(FoodCropRuleCatalog.tag("cropAppleRed"))).count();
                if (sources != 1) throw new GameTestAssertException(
                    "Actual vanilla apple source registration count changed: " + sources);
            }
            var match = UniversalProcessingRecipeManager.instance().index(registries).find(
                StarterRecipeMaps.CANNER, List.of(input, emptyCan), List.of(), StarterEnergyTypes.ELECTRICITY, 16);
            if (match.isEmpty()) throw new GameTestAssertException("Native source food registration missing: " + input.itemId());
            var output = match.orElseThrow().recipe().itemOutputs().getFirst();
            if (!output.itemId().equals(NamespacedId.parse("gt6modern:standalone_multi_item_cans_" + expectedCan[index]))
                    || output.itemCount() != 1) {
                throw new GameTestAssertException("Native source canning nutrition/family changed: " + input.itemId());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualSourceRegistrationsInstallEveryRemainingNativeCookingFamily(GameTestHelper helper) {
        var inputs = new java.util.ArrayList<ItemStack>();
        var outputs = new java.util.ArrayList<ItemStack>();
        var forms = List.of("ingot", "billet", "chunk_gt", "nugget", "dust", "dust_small", "dust_tiny");
        for (var family : List.of("meat", "fish")) for (var form : forms) {
            inputs.add(MaterialFormStacks.create(MaterialId.gt6Modern(family + "_raw"), form, 1));
            outputs.add(MaterialFormStacks.create(MaterialId.gt6Modern(family + "_cooked"), form, 1));
        }
        for (var wax : List.of("wax_bee", "wax_plant")) {
            inputs.add(MaterialFormStacks.create(MaterialId.gt6Modern(wax), "dust", 1));
            outputs.add(MaterialFormStacks.create(MaterialId.gt6Modern(wax), "ingot", 1));
        }
        inputs.add(new ItemStack(Items.EGG));
        outputs.add(food(1070));
        inputs.add(food(12400)); outputs.add(food(12098));
        inputs.add(food(12500)); outputs.add(food(12098));
        inputs.add(food(12600)); outputs.add(food(12098));
        inputs.add(food(12701)); outputs.add(food(12098));
        inputs.add(food(100)); outputs.add(food(101));
        for (int index = 0; index < inputs.size(); index++) {
            var recipeInput = new SingleRecipeInput(inputs.get(index));
            var actual = helper.getLevel().getRecipeManager().getRecipeFor(
                RecipeType.SMELTING, recipeInput, helper.getLevel())
                .map(recipe -> recipe.value().assemble(recipeInput, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
            if (!ItemStack.isSameItemSameComponents(actual, outputs.get(index)) || actual.getCount() != 1) {
                boolean nativeIdPresent = index != 0 || helper.getLevel().getRecipeManager().byKey(
                    ResourceLocation.parse("gt6modern:native/f05_food_l97_event_0")).isPresent();
                long sourceMatches = index != 0 ? -1 : FoodProcessingDomain.sourceRegistrations(
                    helper.getLevel().registryAccess()).stream()
                    .filter(stack -> stack.tags().contains(FoodCropRuleCatalog.tag("ingotMeatRaw"))).count();
                throw new GameTestAssertException("Actual native Food/Crops startup output changed: input="
                    + inputs.get(index) + ", output=" + actual + ", firstNativeIdPresent="
                    + nativeIdPresent + ", firstSourceMatches=" + sourceMatches);
            }
        }
        helper.succeed();
    }

    private static ItemStack food(int variant) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_food_" + variant)));
    }
}

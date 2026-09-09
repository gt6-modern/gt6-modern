// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.FoodNativeRecipeProvider;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.NativeRecipeEdits;

/** Real native managers with controlled source registrations; automatic bootstrap is a separate gate. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodNativeRecipeDomainGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void eachGrapeCallbackAddsItsCorrectFallbackToTheActualManager(GameTestHelper helper) {
        var manager = manager(helper);
        var inputs = List.of(new ItemStack(Items.APPLE), new ItemStack(Items.CARROT), new ItemStack(Items.POTATO),
            new ItemStack(Items.BEETROOT), new ItemStack(Items.MELON_SLICE));
        var names = List.of("cropGrapeRed", "cropGrapePurple", "cropGrapeWhite", "cropGrapeGreen", "cropGrape");
        var expected = List.of(67, 71, 64, 61, 61);
        var registrations = raisins(helper);
        for (int index = 0; index < inputs.size(); index++) registrations.add(registration(helper, inputs.get(index), names.get(index)));
        apply(manager, helper, registrations);
        for (int index = 0; index < inputs.size(); index++) {
            var recipe = manager.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(inputs.get(index)), helper.getLevel());
            require(recipe.isPresent(), "Missing native grape fallback for " + names.get(index));
            require(ItemStack.isSameItemSameComponents(result(manager, helper, inputs.get(index)), raisin(expected.get(index))),
                "Color callback must retain its source raisin identity: " + names.get(index));
            require(recipe.orElseThrow().value().getExperience() == 0 && recipe.orElseThrow().value().getCookingTime() == 200,
                "Fallback must have source EXP0 and modern native200 ticks");
        }
        require(manager.getAllRecipesFor(RecipeType.SMOKING).isEmpty() && manager.getAllRecipesFor(RecipeType.BLASTING).isEmpty(),
            "Optional Et Futurum source flags must not invent modern smoker or blast recipes");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void taggedRaisinResultSurvivesButUntaggedResultIsActuallyReplaced(GameTestHelper helper) {
        var apple = new ItemStack(Items.APPLE);
        var carrot = new ItemStack(Items.CARROT);
        var tagged = smelting("tagged", Ingredient.of(Items.APPLE), raisin(64));
        var manager = manager(helper, tagged, smelting("untagged", Ingredient.of(Items.CARROT), new ItemStack(Items.BREAD)));
        var registrations = raisins(helper);
        registrations.add(registration(helper, apple, "cropGrapeRed"));
        registrations.add(registration(helper, carrot, "cropGrapePurple"));
        apply(manager, helper, registrations);
        require(manager.byKey(tagged.id()).orElseThrow() == tagged, "An existing foodRaisins result must retain the native holder unchanged");
        require(ItemStack.isSameItemSameComponents(result(manager, helper, carrot), raisin(71)),
            "Untagged old result must not win lookup ahead of the purple fallback");
        require(apple.getCount() == 1 && carrot.getCount() == 1, "Source smelting query must not consume registration stacks");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void overlappingColorsReplaySeparatelyButGenericColorAliasIsExcluded(GameTestHelper helper) {
        var manager = manager(helper);
        var apple = new ItemStack(Items.APPLE);
        var registrations = raisins(helper);
        var overlap = registration(helper, apple, "cropGrapeRed", "cropGrapePurple", "cropGrape");
        registrations.add(overlap);
        registrations.add(overlap);
        var expansion = FoodNativeRecipeProvider.expand(registrations, helper.getLevel().registryAccess());
        NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
        require(ItemStack.isSameItemSameComponents(result(manager, helper, apple), raisin(67)),
            "Red callback must execute before purple, which then observes the tagged red result");
        var cropSources = expansion.sources().values().stream().filter(source -> source.legacyFile().endsWith("Loader_Recipes_Crops.java")).toList();
        require(cropSources.size() == 4, "Both color callbacks and both same-name registration events must retain distinct source identities");
        require(cropSources.stream().map(source -> source.legacyLines()).toList().equals(List.of("747", "747", "752", "752")),
            "Callbacks use source order and name-local registration replay; generic must exclude colored grapes");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void wheatFormsAndDoughRemovalPreserveUnrelatedMaterialAndCookingType(GameTestHelper helper) {
        var registrations = new ArrayList<RecipeItemStack>();
        var nativeRecipes = new ArrayList<RecipeHolder<?>>();
        var wheats = new ArrayList<ItemStack>();
        var coppers = new ArrayList<ItemStack>();
        var forms = List.of("dust", "dust_small", "dust_tiny");
        var names = List.of("dustWheat", "dustSmallWheat", "dustTinyWheat");
        for (int index = 0; index < forms.size(); index++) {
            var wheat = MaterialFormStacks.create(MaterialId.gt6Modern("wheat"), forms.get(index), 1);
            var copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), forms.get(index), 1);
            require(!wheat.isEmpty() && !copper.isEmpty(), "Source fixture needs real registered material forms");
            wheats.add(wheat);
            coppers.add(copper);
            registrations.add(registration(helper, wheat, names.get(index)));
            nativeRecipes.add(smelting(forms.get(index), Ingredient.of(wheat.getItem()), new ItemStack(Items.BREAD)));
        }
        var dough = new ItemStack(Items.PAPER);
        registrations.add(registration(helper, dough, "foodDough"));
        nativeRecipes.add(smelting("dough", Ingredient.of(Items.PAPER), new ItemStack(Items.BREAD)));
        nativeRecipes.add(new RecipeHolder<>(id("smoker"), new SmokingRecipe("fixture", CookingBookCategory.FOOD,
            Ingredient.of(Items.PAPER), new ItemStack(Items.BREAD), 0.5F, 100)));
        var manager = manager(helper, nativeRecipes.toArray(RecipeHolder<?>[]::new));
        apply(manager, helper, registrations);
        for (int index = 0; index < wheats.size(); index++) {
            require(result(manager, helper, wheats.get(index)).isEmpty(), "Source wheat form must cease matching native smelting: " + forms.get(index));
            require(!result(manager, helper, coppers.get(index)).isEmpty(), "Removing wheat must retain copper on a shared form item");
            wheats.get(index).set(DataComponents.CUSTOM_NAME, Component.literal("Named wheat"));
            require(result(manager, helper, wheats.get(index)).isEmpty(), "Unrelated custom name must not bypass source input removal");
        }
        require(result(manager, helper, dough).isEmpty(), "foodDough listener must remove actual smelting input");
        require(manager.getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(dough), helper.getLevel()).isPresent(),
            "Et Futurum-free helper must retain unrelated modern cooking types");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void singleBucketConversionsDisappearWithoutRemovingMultiInputRecipes(GameTestHelper helper) {
        var manager = manager(helper,
            crafting(helper, "water_only", "{\"item\":\"minecraft:water_bucket\"}"),
            crafting(helper, "milk_only", "{\"item\":\"minecraft:milk_bucket\"}"),
            crafting(helper, "water_wheat", "{\"item\":\"minecraft:water_bucket\"},{\"item\":\"minecraft:wheat\"}"),
            crafting(helper, "milk_wheat", "{\"item\":\"minecraft:milk_bucket\"},{\"item\":\"minecraft:wheat\"}"));
        apply(manager, helper, List.of());
        require(manager.byKey(id("water_only")).isEmpty() && manager.byKey(id("milk_only")).isEmpty(),
            "Food651/652 must remove both exact single-bucket native conversions");
        require(manager.byKey(id("water_wheat")).isPresent() && manager.byKey(id("milk_wheat")).isPresent(),
            "A recipe merely containing water or milk bucket is not the supplied complete source grid");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void incomingManagerRebuildDoesNotRetainRemovedRegistrationOverlays(GameTestHelper helper) {
        var input = new ItemStack(Items.APPLE);
        var registrations = raisins(helper);
        registrations.add(registration(helper, input, "cropGrapeRed"));
        var first = manager(helper);
        apply(first, helper, registrations);
        require(ItemStack.isSameItemSameComponents(result(first, helper, input), raisin(67)), "First source snapshot must create a real overlay");
        var second = manager(helper);
        apply(second, helper, registrations);
        require(first.getRecipes().stream().map(RecipeHolder::id).collect(Collectors.toSet())
            .equals(second.getRecipes().stream().map(RecipeHolder::id).collect(Collectors.toSet())),
            "Rebuilding the same incoming recipe set and registration snapshot must retain stable event IDs");
        second.replaceRecipes(List.of(smelting("new_external", Ingredient.of(Items.APPLE), new ItemStack(Items.BREAD))));
        apply(second, helper, List.of());
        require(result(second, helper, input).is(Items.BREAD), "Removed source registration must not resurrect an old grape overlay into new native input");
        require(second.getRecipes().size() == 1, "Rebuild must use only new external recipes and current source registrations");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void pomegranateCallbackCooksToPomeraisins(GameTestHelper helper) {
        var input = food(100, 1);
        var manager = manager(helper,
            smelting("old_pomegranate", Ingredient.of(input.getItem()), new ItemStack(Items.BREAD)));
        var expansion = FoodNativeRecipeProvider.expand(
            List.of(registration(helper, input, "cropPomegranate")), helper.getLevel().registryAccess());
        NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
        var actual = result(manager, helper, input);
        require(ItemStack.isSameItemSameComponents(actual, food(101, 1)) && actual.getCount() == 1,
            "Crops717 must cook Pomegranate to Pomeraisins");
        require(sourceLines(expansion, "717").equals(List.of("717")), "Pomegranate callback provenance changed");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allFourteenRawMeatAndFishFormCallbacksCookToTheMatchingForm(GameTestHelper helper) {
        var forms = List.of("ingot", "billet", "chunk_gt", "nugget", "dust", "dust_small", "dust_tiny");
        var prefixes = List.of("ingot", "billet", "chunkGt", "nugget", "dust", "dustSmall", "dustTiny");
        for (var family : List.of("meat", "fish")) {
            for (int index = 0; index < forms.size(); index++) {
                var input = MaterialFormStacks.create(MaterialId.gt6Modern(family + "_raw"), forms.get(index), 1);
                var expected = MaterialFormStacks.create(MaterialId.gt6Modern(family + "_cooked"), forms.get(index), 1);
                var old = smelting("old_" + family + "_" + forms.get(index), Ingredient.of(input.getItem()),
                    new ItemStack(Items.BREAD));
                var manager = manager(helper, old);
                var name = prefixes.get(index) + (family.equals("meat") ? "MeatRaw" : "FishRaw");
                var expansion = FoodNativeRecipeProvider.expand(
                    List.of(registration(helper, input, name)), helper.getLevel().registryAccess());
                NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
                require(ItemStack.isSameItemSameComponents(result(manager, helper, input), expected),
                    "Food raw material callback must preserve family and form: " + family + "/" + forms.get(index));
                int sourceLine = (family.equals("meat") ? 97 : 105) + index;
                String expectedLine = Integer.toString(sourceLine);
                require(sourceLines(expansion, expectedLine).equals(List.of(expectedLine)),
                    "Raw material callback provenance/order changed");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void waxUsesItsActualMaterialButInvalidMaterialFallsBackToBeeWax(GameTestHelper helper) {
        var plantDust = MaterialFormStacks.create(MaterialId.gt6Modern("wax_plant"), "dust", 1);
        var plantIngot = MaterialFormStacks.create(MaterialId.gt6Modern("wax_plant"), "ingot", 1);
        var fallback = new ItemStack(Items.HONEYCOMB);
        var beeIngot = MaterialFormStacks.create(MaterialId.gt6Modern("wax_bee"), "ingot", 1);
        var manager = manager(helper,
            smelting("old_plant_wax", Ingredient.of(plantDust.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_fallback_wax", Ingredient.of(fallback.getItem()), new ItemStack(Items.BREAD)));
        var expansion = FoodNativeRecipeProvider.expand(List.of(
            registration(helper, plantDust, "dustWaxPlant"),
            registration(helper, fallback, "dustWaxBee")), helper.getLevel().registryAccess());
        NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
        require(ItemStack.isSameItemSameComponents(result(manager, helper, plantDust), plantIngot),
            "Valid wax source material must select its own ingot");
        require(ItemStack.isSameItemSameComponents(result(manager, helper, fallback), beeIngot),
            "Missing wax material data must select the source bee-wax fallback");
        require(sourceLines(expansion, "117", "119").equals(List.of("117", "119")),
            "Wax valid/fallback branch provenance changed");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void eggSmeltingUsesBigEggAmountAndExcludesMeatSubstitutes(GameTestHelper helper) {
        var normal = new ItemStack(Items.EGG);
        var big = new ItemStack(Items.TURTLE_EGG);
        var substitute = new ItemStack(Items.SPIDER_EYE);
        var manager = manager(helper,
            smelting("old_normal_egg", Ingredient.of(normal.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_big_egg", Ingredient.of(big.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_substitute_egg", Ingredient.of(substitute.getItem()), new ItemStack(Items.BREAD)));
        var expansion = FoodNativeRecipeProvider.expand(List.of(
            registration(helper, normal, "itemEgg"),
            registration(helper, big, "itemEgg", "itemEggBig"),
            registration(helper, substitute, "itemEgg", "listAllmeatsubstitute")), helper.getLevel().registryAccess());
        NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
        var normalResult = result(manager, helper, normal);
        var bigResult = result(manager, helper, big);
        require(ItemStack.isSameItemSameComponents(normalResult, food(1070, 1)) && normalResult.getCount() == 1,
            "Normal egg must fry to one source output");
        require(ItemStack.isSameItemSameComponents(bigResult, food(1070, 4)) && bigResult.getCount() == 4,
            "Big egg must fry to four source outputs");
        require(result(manager, helper, substitute).is(Items.BREAD), "Meat-substitute egg must remain excluded");
        require(sourceLines(expansion, "317").equals(List.of("317", "317")),
            "Only two accepted egg registration events must be recorded");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void animalHardPartsReplayFourCallbacksAndTuskIvoryAliases(GameTestHelper helper) {
        var tusk = food(12400, 1);
        var hoof = food(12500, 1);
        var horn = food(12600, 1);
        var antler = food(12701, 1);
        var substitute = new ItemStack(Items.ROTTEN_FLESH);
        var manager = manager(helper,
            smelting("old_tusk", Ingredient.of(tusk.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_hoof", Ingredient.of(hoof.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_horn", Ingredient.of(horn.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_antler", Ingredient.of(antler.getItem()), new ItemStack(Items.BREAD)),
            smelting("old_substitute_horn", Ingredient.of(substitute.getItem()), new ItemStack(Items.BREAD)));
        var expansion = FoodNativeRecipeProvider.expand(List.of(
            registration(helper, tusk, "itemTusk", "itemIvory"),
            registration(helper, hoof, "itemHoof"), registration(helper, horn, "itemHorn"),
            registration(helper, antler, "itemAntler"),
            registration(helper, substitute, "itemHorn", "listAllmeatsubstitute")), helper.getLevel().registryAccess());
        NativeRecipeEdits.apply(manager, helper.getLevel(), expansion.operations());
        for (var input : List.of(tusk, hoof, horn, antler)) {
            require(ItemStack.isSameItemSameComponents(result(manager, helper, input), food(12098, 1)),
                "Animal hard part must cook to one Sticky Goo: " + input);
        }
        require(result(manager, helper, substitute).is(Items.BREAD), "Meat-substitute hard part must remain excluded");
        var actualLines = sourceLines(expansion, "326", "332", "338", "344");
        require(actualLines.equals(List.of("326", "326", "332", "338", "344")),
            "Tusk/ivory aliases and hard-part callback order changed: " + actualLines);
        var actualIds = expansion.sources().entrySet().stream()
            .filter(entry -> Set.of("326", "332", "338", "344").contains(entry.getValue().legacyLines()))
            .map(entry -> entry.getKey().toString()).toList();
        require(actualIds.equals(List.of(
            "gt6modern:native/f05_food_l326_event_0", "gt6modern:native/f05_food_l326_event_1",
            "gt6modern:native/f05_food_l332_event_0", "gt6modern:native/f05_food_l338_event_0",
            "gt6modern:native/f05_food_l344_event_0")),
            "Hard-part source event identities changed: " + actualIds);
        helper.succeed();
    }

    private static ArrayList<RecipeItemStack> raisins(GameTestHelper helper) {
        var registrations = new ArrayList<RecipeItemStack>();
        for (int variant : List.of(61, 64, 67, 71)) registrations.add(registration(helper, raisin(variant), "foodRaisins"));
        return registrations;
    }

    private static RecipeItemStack registration(GameTestHelper helper, ItemStack input, String... names) {
        var stack = new ItemStackRecipeAdapter().toRecipeInput(input, helper.getLevel().registryAccess()).orElseThrow();
        var tags = new java.util.HashSet<>(stack.tags());
        for (String name : names) tags.add(FoodCropRuleCatalog.tag(name));
        return new RecipeItemStack(stack.itemId(), stack.itemCount(), Set.copyOf(tags), stack.components(), stack.componentPatch(), stack.materialForm());
    }

    private static void apply(RecipeManager manager, GameTestHelper helper, List<RecipeItemStack> registrations) {
        NativeRecipeEdits.apply(manager, helper.getLevel(),
            FoodNativeRecipeProvider.expand(registrations, helper.getLevel().registryAccess()).operations());
    }

    private static List<String> sourceLines(FoodNativeRecipeProvider.Expansion expansion, String... lines) {
        var selected = Set.of(lines);
        return expansion.sources().values().stream().map(source -> source.legacyLines())
            .filter(selected::contains).toList();
    }

    private static ItemStack raisin(int variant) {
        return food(variant, 1);
    }

    private static ItemStack food(int variant, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_" + variant));
        require(item != Items.AIR, "Food fixture requires actual registered GT6 item " + variant);
        return new ItemStack(item, count);
    }

    private static RecipeManager manager(GameTestHelper helper, RecipeHolder<?>... recipes) {
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        manager.replaceRecipes(List.of(recipes));
        return manager;
    }

    private static RecipeHolder<?> smelting(String path, Ingredient input, ItemStack output) {
        return new RecipeHolder<>(id(path), new SmeltingRecipe("fixture", CookingBookCategory.FOOD, input, output, 0.25F, 180));
    }

    private static RecipeHolder<?> crafting(GameTestHelper helper, String path, String ingredients) {
        var json = JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"category\":\"misc\",\"ingredients\":["
            + ingredients + "],\"result\":{\"id\":\"minecraft:glass_bottle\",\"count\":1}}");
        return new RecipeHolder<>(id(path), Recipe.CODEC.parse(helper.getLevel().registryAccess()
            .createSerializationContext(JsonOps.INSTANCE), json).getOrThrow());
    }

    private static ItemStack result(RecipeManager manager, GameTestHelper helper, ItemStack input) {
        return manager.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), helper.getLevel())
            .map(holder -> holder.value().assemble(new SingleRecipeInput(input), helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static ResourceLocation id(String path) { return ResourceLocation.parse("gt6modern:f05_native_fixture/" + path); }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}

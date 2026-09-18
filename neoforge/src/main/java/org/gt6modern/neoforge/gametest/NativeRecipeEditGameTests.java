// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.NativeRecipeEdits;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Real native manager fixtures isolate source helper behavior without mutating the running world's recipes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NativeRecipeEditGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void removingWheatDustPreservesOtherComponentsOfSharedCookingInput(GameTestHelper helper) {
        var wheat = MaterialFormStacks.create(MaterialId.gt6Modern("wheat"), "dust", 1);
        var copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        manager.replaceRecipes(List.of(new RecipeHolder<>(id("shared_dust"), new SmeltingRecipe("fixture",
            CookingBookCategory.MISC, Ingredient.of(wheat.getItem()), new ItemStack(Items.BREAD), 0.25F, 180))));
        require(smelts(manager, wheat, helper) && smelts(manager, copper, helper), "Native cooking fixture must accept both real material identities");
        var wheatIdentity = DataComponentIngredient.of(false, Gt6DataComponents.MATERIAL_ID,
            "gt6modern:wheat", wheat.getItem());
        NativeRecipeEdits.apply(manager, helper.getLevel(), List.of(editor -> editor.removeCooking(RecipeType.SMELTING, wheatIdentity)));
        require(!smelts(manager, wheat, helper), "Source Wheat dust removal must remove that actual native cooking input");
        require(smelts(manager, copper, helper), "Exact removal must preserve another material sharing the same native ingredient");
        wheat.set(DataComponents.CUSTOM_NAME, Component.literal("Named wheat remains wheat"));
        require(!smelts(manager, wheat, helper), "Unrelated components must not restore a removed source material identity");
        var retained = manager.getAllRecipesFor(RecipeType.SMELTING).getFirst();
        require(retained.id().equals(id("shared_dust")) && retained.value().getCookingTime() == 180
            && retained.value().getExperience() == 0.25F, "Native holder id and unchanged cooking properties must survive subtraction");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void bucketRemovalMatchesTheWholeCraftingGridNotAnyBucketIngredient(GameTestHelper helper) {
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        manager.replaceRecipes(List.of(crafting(helper, "single_bucket", "{\"item\":\"minecraft:water_bucket\"}"),
            crafting(helper, "bucket_and_wheat", "{\"item\":\"minecraft:water_bucket\"},{\"item\":\"minecraft:wheat\"}")));
        var grid = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(0, new ItemStack(Items.WATER_BUCKET));
        NativeRecipeEdits.apply(manager, helper.getLevel(), List.of(editor -> editor.removeCrafting(CraftingInput.of(3, 3, grid))));
        require(manager.byKey(id("single_bucket")).isEmpty(), "CR.remove single bucket must delete a recipe matching that complete grid");
        require(manager.byKey(id("bucket_and_wheat")).isPresent(), "CR.remove must retain a multi-input recipe merely containing a bucket");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void failedSourceEditDoesNotPublishAnEarlierPartialRemoval(GameTestHelper helper) {
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        var original = crafting(helper, "single_bucket", "{\"item\":\"minecraft:water_bucket\"}");
        manager.replaceRecipes(List.of(original));
        boolean failed = false;
        try {
            NativeRecipeEdits.apply(manager, helper.getLevel(), List.of(
                editor -> editor.removeCrafting(CraftingInput.of(1, 1, List.of(new ItemStack(Items.WATER_BUCKET)))),
                editor -> { throw new IllegalStateException("intentional failing source operation"); }));
        } catch (IllegalStateException expected) {
            failed = true;
        }
        require(failed, "Invalid source operation must abort rather than silently publish a partial recipe set");
        require(manager.byKey(original.id()).orElseThrow() == original, "Failed staging must leave the original native holder unchanged");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void twoStackSmeltingRemovalRequiresBothInputAndOutputToMatch(GameTestHelper helper) {
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        var ingredient = Ingredient.of(Items.BONE, Items.STICK);
        var exactBone = Ingredient.of(Items.BONE);
        RecipeHolder<?> target = new RecipeHolder<>(id("bone_to_slime"), new SmeltingRecipe("fixture",
            CookingBookCategory.MISC, ingredient, new ItemStack(Items.SLIME_BALL, 2), 0.25F, 200));
        RecipeHolder<?> retained = new RecipeHolder<>(id("bone_to_brick"), new SmeltingRecipe("fixture",
            CookingBookCategory.MISC, exactBone, new ItemStack(Items.BRICK), 0.0F, 200));
        manager.replaceRecipes(List.of(target, retained));

        NativeRecipeEdits.apply(manager, helper.getLevel(), List.of(editor -> {
            if (!editor.removeSmelting(new ItemStack(Items.BONE), exactBone, new ItemStack(Items.SLIME_BALL))) {
                throw new GameTestAssertException("Vanilla40 exact bone-to-slime removal must find its source pair");
            }
        }));
        var edited = (SmeltingRecipe) manager.byKey(target.id()).orElseThrow().value();
        require(!edited.matches(new SingleRecipeInput(new ItemStack(Items.BONE)), helper.getLevel()),
            "The exact source input/output pair must be subtracted from a shared ingredient");
        require(edited.matches(new SingleRecipeInput(new ItemStack(Items.STICK)), helper.getLevel()),
            "Another input in the same cooking holder must survive exact subtraction");
        var assembled = edited.assemble(new SingleRecipeInput(new ItemStack(Items.STICK)), helper.getLevel().registryAccess());
        require(assembled.is(Items.SLIME_BALL) && assembled.getCount() == 2 && edited.getExperience() == 0.25F
            && edited.getCookingTime() == 200, "Output count and unchanged holder properties must survive subtraction");
        require(manager.byKey(retained.id()).isPresent(),
            "A recipe sharing the input but producing a different output must survive two-stack removal");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void outputRemovalIgnoresStackCountButRetainsDifferentResult(GameTestHelper helper) {
        var manager = new RecipeManager(helper.getLevel().registryAccess());
        var target = crafting(helper, "two_bottles", "{\"item\":\"minecraft:sand\"}",
            "minecraft:glass_bottle", 2);
        var retained = crafting(helper, "brick", "{\"item\":\"minecraft:clay_ball\"}",
            "minecraft:brick", 1);
        manager.replaceRecipes(List.of(target, retained));
        NativeRecipeEdits.apply(manager, helper.getLevel(), List.of(
            editor -> editor.removeCraftingOutput(new ItemStack(Items.GLASS_BOTTLE))));
        require(manager.byKey(target.id()).isEmpty(),
            "CR.delate output identity must ignore the native result stack count");
        require(manager.byKey(retained.id()).isPresent(),
            "CR.delate must retain a different output identity");
        helper.succeed();
    }

    private static RecipeHolder<?> crafting(GameTestHelper helper, String path, String ingredients) {
        return crafting(helper, path, ingredients, "minecraft:glass_bottle", 1);
    }

    private static RecipeHolder<?> crafting(
        GameTestHelper helper, String path, String ingredients, String result, int count
    ) {
        var json = JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"category\":\"misc\",\"ingredients\":["
            + ingredients + "],\"result\":{\"id\":\"" + result + "\",\"count\":" + count + "}}");
        return new RecipeHolder<>(id(path), Recipe.CODEC.parse(helper.getLevel().registryAccess()
            .createSerializationContext(JsonOps.INSTANCE), json).getOrThrow());
    }

    private static boolean smelts(RecipeManager manager, ItemStack input, GameTestHelper helper) {
        return manager.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), helper.getLevel()).isPresent();
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("gt6modern", "native_edit_fixture/" + path); }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}

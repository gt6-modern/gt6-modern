// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;

class CatalogFormRecipeAdapterTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void catalogFormStackRoundTripsThroughAdapterWithComponentsPreserved() {
        ItemStack source = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "small_dust", 4);
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Testing Dust"));
        source.remove(DataComponents.RARITY);

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack encoded = adapter.toRecipeInput(source, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();

        assertEquals(StarterMaterialForms.SMALL_DUST.id(),
            encoded.materialForm().orElseThrow().formId());
        assertEquals(StarterMaterials.COPPER_ID,
            encoded.materialForm().orElseThrow().materialId());

        RecipeItemSelector.CatalogMaterial selector =
            new RecipeItemSelector.CatalogMaterial(StarterMaterials.COPPER_ID, "small_dust");
        assertTrue(selector.matches(encoded));

        ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) REGISTRIES);
        assertSame(source.getItem(), restored.getItem());
        assertEquals(source.getCount(), restored.getCount());
        assertEquals(source.getComponents(), restored.getComponents());
        assertTrue(ItemStack.isSameItemSameComponents(source, restored));
    }

    @Test
    void tinyDustAliasesAlsoResolveThroughAdapter() {
        ItemStack source = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "tiny_dust", 9);
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack encoded = adapter.toRecipeInput(source, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();

        assertEquals(StarterMaterialForms.TINY_DUST.id(),
            encoded.materialForm().orElseThrow().formId());
        assertEquals(StarterMaterials.COPPER_ID,
            encoded.materialForm().orElseThrow().materialId());

        assertTrue(new RecipeItemSelector.CatalogMaterial(
            StarterMaterials.COPPER_ID, "tiny_dust").matches(encoded));

        ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) REGISTRIES);
        assertTrue(ItemStack.isSameItemSameComponents(source, restored));
        assertEquals(9, restored.getCount());
    }

    @Test
    void catalogMaterialSelectorRoundTripsThroughRecipeJsonAndMatchesParsedStack() {
        var id = net.minecraft.resources.ResourceLocation.parse("gt6modern:f08/catalog_material");
        var json = JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:extruder",
             "item_inputs":[{"selector":{"kind":"catalog_material","material":"gt6modern:copper","form":"small_dust"},"count":1}],
             "outputs":[{"item":"minecraft:apple","count":1}],
             "duration_ticks":16,"energy_type":"gt6modern:electricity","energy_units_per_tick":16}
            """);
        var recipe = UniversalProcessingRecipeJson.decode(id, json, REGISTRIES);

        assertTrue(recipe.itemInputs().getFirst().selector()
            instanceof RecipeItemSelector.CatalogMaterial);
        RecipeItemSelector.CatalogMaterial selector =
            (RecipeItemSelector.CatalogMaterial) recipe.itemInputs().getFirst().selector();
        assertEquals(StarterMaterials.COPPER_ID, selector.materialId());

        ItemStack source = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "small_dust", 1);
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack parsedItem = adapter.toRecipeInput(source, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();
        assertTrue(recipe.itemInputs().getFirst().selector().matches(parsedItem));

        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, REGISTRIES), REGISTRIES));
    }

    @Test
    void chemicalRuntimeIdsResolveThroughCanonicalCatalogMapping() {
        MaterialRecipeAdapterTestSupport.assertAliasResolution(
            MaterialId.gt6Modern("calcium_carbonate"), REGISTRIES);
        MaterialRecipeAdapterTestSupport.assertAliasResolution(
            MaterialId.gt6Modern("manganese_dioxide"), REGISTRIES);
        MaterialRecipeAdapterTestSupport.assertAliasResolution(
            MaterialId.gt6Modern("osmium"), REGISTRIES);
    }

    @Test
    void savedOldMaterialAliasesResolveThroughAdapter() {
        MaterialRecipeAdapterTestSupport.assertSavedOldAliasResolution(
            MaterialId.gt6Modern("calcium_carbonate"), REGISTRIES);
        MaterialRecipeAdapterTestSupport.assertSavedOldAliasResolution(
            MaterialId.gt6Modern("manganese_dioxide"), REGISTRIES);
        MaterialRecipeAdapterTestSupport.assertSavedOldAliasResolution(
            MaterialId.gt6Modern("osmium"), REGISTRIES);
    }

    @Test
    void unrelatedItemsStillHaveNoMaterialForm() {
        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack stick = adapter.toRecipeInput(new ItemStack(Items.STICK, 3),
            (HolderLookup.Provider) REGISTRIES).orElseThrow();
        assertTrue(stick.materialForm().isEmpty());

        ItemStack forged = new ItemStack(Items.STICK);
        forged.set(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get(),
            StarterMaterials.COPPER_ID.toString());
        java.util.Optional<RecipeItemStack> forgedEncoded = adapter.toRecipeInput(forged,
            (HolderLookup.Provider) REGISTRIES);
        assertTrue(forgedEncoded.map(encoded -> encoded.materialForm().isEmpty()).orElse(true));
    }
}

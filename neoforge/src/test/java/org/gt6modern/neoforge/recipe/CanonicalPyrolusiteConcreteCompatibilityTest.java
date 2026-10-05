// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Semantic alias matching must not disturb concrete native identity. */
class CanonicalPyrolusiteConcreteCompatibilityTest {

    private static final MaterialId PYROLUSITE = MaterialId.gt6Modern("pyrolusite");
    private static final MaterialId MANGANESE_DIOXIDE =
        MaterialId.gt6Modern("manganese_dioxide");

    private static final HolderLookup.Provider PROVIDER =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final ItemStackRecipeAdapter ADAPTER = new ItemStackRecipeAdapter();

    private static MaterialFormVariant concrete(MaterialId id) {
        return new MaterialFormVariant(StarterMaterials.createRegistry().require(id),
            StarterMaterialForms.DUST);
    }

    private static ItemStack concreteItem(MaterialId id) {
        return ADAPTER.toMinecraftOutput(new MaterialFormStack(concrete(id), 1));
    }

    private static RecipeItemStack encode(ItemStack live) {
        return ADAPTER.toRecipeInput(live, PROVIDER).orElseThrow();
    }

    private static ItemStack savedGenericAlias() {
        ItemStack source = MaterialFormStacks.create(PYROLUSITE, "dust", 1);
        source.set(Gt6DataComponents.MATERIAL_ID.get(), MANGANESE_DIOXIDE.toString());
        return ItemStack.parse(PROVIDER, source.save(PROVIDER)).orElseThrow();
    }

    @Test
    void concreteIdentityAndGenericAliasBothAcceptBothSemanticSelectors() {
        ItemStack canonicalItem = concreteItem(PYROLUSITE);
        ItemStack aliasItem = concreteItem(MANGANESE_DIOXIDE);
        ItemStack genericCanonical = MaterialFormStacks.create(PYROLUSITE, "dust", 1);
        ItemStack genericAlias = savedGenericAlias();

        assertEquals(PYROLUSITE, encode(canonicalItem).materialForm().orElseThrow().materialId());
        assertEquals(MANGANESE_DIOXIDE,
            encode(aliasItem).materialForm().orElseThrow().materialId());
        assertEquals(PYROLUSITE,
            encode(genericCanonical).materialForm().orElseThrow().materialId());
        assertEquals(PYROLUSITE, encode(genericAlias).materialForm().orElseThrow().materialId());

        RecipeItemSelector canonicalSelector =
            new RecipeItemSelector.Material(concrete(PYROLUSITE));
        RecipeItemSelector aliasSelector =
            new RecipeItemSelector.Material(concrete(MANGANESE_DIOXIDE));
        RecipeItemSelector resolver =
            CatalogRecipeFormResolver.resolveInputSelector(PYROLUSITE, "dust", 1).orElseThrow();

        for (ItemStack item : new ItemStack[] {canonicalItem, aliasItem, genericCanonical,
                genericAlias}) {
            RecipeItemStack encoded = encode(item);
            assertTrue(canonicalSelector.matches(encoded));
            assertTrue(aliasSelector.matches(encoded));
            assertTrue(resolver.matches(encoded));
        }

        for (ItemStack nativeItem : new ItemStack[] {canonicalItem, aliasItem}) {
            ItemStack restored = ADAPTER.toMinecraftOutput(encode(nativeItem), PROVIDER);
            assertSame(nativeItem.getItem(), restored.getItem());
            assertEquals(nativeItem.getComponents(), restored.getComponents());
            assertEquals(nativeItem.getCount(), restored.getCount());
        }

        ItemStack aliasRestored = ADAPTER.toMinecraftOutput(encode(genericAlias), PROVIDER);
        assertEquals(MANGANESE_DIOXIDE.toString(),
            aliasRestored.get(Gt6DataComponents.MATERIAL_ID.get()));
    }

    @Test
    void semanticSelectorRejectsOtherMaterialsAndWrongForm() {
        RecipeItemSelector selector = new RecipeItemSelector.Material(concrete(PYROLUSITE));
        assertFalse(selector.matches(encode(concreteItem(MaterialId.gt6Modern("copper")))));
        assertFalse(selector.matches(encode(concreteItem(MaterialId.gt6Modern("manganese")))));

        MaterialFormVariant smallDust =
            new MaterialFormVariant(StarterMaterials.createRegistry().require(PYROLUSITE),
                StarterMaterialForms.SMALL_DUST);
        ItemStack smallDustItem =
            ADAPTER.toMinecraftOutput(new MaterialFormStack(smallDust, 1));
        assertFalse(selector.matches(encode(smallDustItem)));
    }

    @Test
    void exactItemSelectorsDistinguishConcreteItems() {
        RecipeItemStack canonical = encode(concreteItem(PYROLUSITE));
        RecipeItemStack alias = encode(concreteItem(MANGANESE_DIOXIDE));
        assertEquals(NamespacedId.parse("gt6modern:pyrolusite_dust"), canonical.itemId());
        assertEquals(NamespacedId.parse("gt6modern:manganese_dioxide_dust"), alias.itemId());

        RecipeItemSelector.Item canonicalSelector =
            new RecipeItemSelector.Item(NamespacedId.parse("gt6modern:pyrolusite_dust"), Map.of());
        RecipeItemSelector.Item aliasSelector = new RecipeItemSelector.Item(
            NamespacedId.parse("gt6modern:manganese_dioxide_dust"), Map.of());
        assertTrue(canonicalSelector.matches(canonical));
        assertFalse(canonicalSelector.matches(alias));
        assertTrue(aliasSelector.matches(alias));
        assertFalse(aliasSelector.matches(canonical));
    }

    @Test
    void generatedMixerOutputKeepsNativeManganeseDioxide() {
        MaterialFormStack output = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(r -> r.id().equals(
                org.gt6modern.core.recipe.RecipeId.gt6Modern(
                    "mixer/manganese_to_manganese_dioxide_minecraft_water")))
            .findFirst().orElseThrow().outputs().getFirst();
        assertEquals(MANGANESE_DIOXIDE, output.variant().materialId());

        ItemStack concrete = ADAPTER.toMinecraftOutput(output);
        assertEquals("gt6modern:manganese_dioxide_dust",
            BuiltInRegistries.ITEM.getKey(concrete.getItem()).toString());

        assertTrue(CatalogRecipeFormResolver.resolveInputSelector(PYROLUSITE, "dust", 1)
            .orElseThrow().matches(encode(concrete)));
    }
}

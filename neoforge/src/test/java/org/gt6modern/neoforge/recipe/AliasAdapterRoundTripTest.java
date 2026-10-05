// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Adapter keeps raw alias components and exact Item/Tag selectors stay literal. */
class AliasAdapterRoundTripTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final NamespacedId MATERIAL_ID_KEY = NamespacedId.parse("gt6modern:material_id");

    @Test
    void adapterRoundTripRetainsRawAliasAndUnrelatedComponents() {
        for (String alias : new String[] {"calcium_carbonate", "manganese_dioxide", "osmium"}) {
            MaterialId runtimeAlias = MaterialId.gt6Modern(alias);
            String rawAlias = runtimeAlias.toString();
            String quotedAlias = "\"" + rawAlias + "\"";

            ItemStack source = MaterialFormStacks.create(runtimeAlias, "dust", 3);
            source.set(Gt6DataComponents.MATERIAL_ID.get(), rawAlias);
            source.set(DataComponents.CUSTOM_NAME, Component.literal("kept " + alias));
            source.remove(DataComponents.RARITY);

            net.minecraft.nbt.Tag savedSource = source.save((HolderLookup.Provider) REGISTRIES);
            ItemStack parsed = ItemStack.parse((HolderLookup.Provider) REGISTRIES, savedSource).orElseThrow();
            assertEquals(rawAlias, parsed.get(Gt6DataComponents.MATERIAL_ID.get()));
            assertEquals(source.getComponents(), parsed.getComponents());
            assertEquals(3, parsed.getCount());

            ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
            RecipeItemStack encoded = adapter.toRecipeInput(parsed, (HolderLookup.Provider) REGISTRIES)
                .orElseThrow();
            assertEquals(quotedAlias, encoded.components().get(MATERIAL_ID_KEY));
            assertEquals(quotedAlias, encoded.componentPatch().added().get(MATERIAL_ID_KEY));

            ItemStack restored = adapter.toMinecraftOutput(encoded, (HolderLookup.Provider) REGISTRIES);
            assertEquals(rawAlias, restored.get(Gt6DataComponents.MATERIAL_ID.get()));
            assertEquals(Component.literal("kept " + alias), restored.get(DataComponents.CUSTOM_NAME));
            assertEquals(3, restored.getCount());
            assertEquals(parsed.getComponents(), restored.getComponents());

            net.minecraft.nbt.Tag resaved = restored.save((HolderLookup.Provider) REGISTRIES);
            ItemStack reparsed = ItemStack.parse((HolderLookup.Provider) REGISTRIES, resaved).orElseThrow();
            assertEquals(restored.getComponents(), reparsed.getComponents());
            assertEquals(rawAlias, reparsed.get(Gt6DataComponents.MATERIAL_ID.get()));
        }
    }

    @Test
    void exactItemAndTagSelectorsTreatAliasLiteral() {
        MaterialId runtimeAlias = MaterialId.gt6Modern("calcium_carbonate");
        String rawAlias = runtimeAlias.toString();
        String quotedAlias = "\"" + rawAlias + "\"";
        String quotedCanonical = "\"" + org.gt6modern.core.content.CatalogMaterialBindings
            .catalogId(runtimeAlias).toString() + "\"";

        ItemStack aliasStack = MaterialFormStacks.create(runtimeAlias, "dust", 1);
        aliasStack.set(Gt6DataComponents.MATERIAL_ID.get(), rawAlias);
        NamespacedId itemId = NamespacedId.parse(
            BuiltInRegistries.ITEM.getKey(aliasStack.getItem()).toString());

        ItemStackRecipeAdapter adapter = new ItemStackRecipeAdapter();
        RecipeItemStack encoded = adapter.toRecipeInput(aliasStack, (HolderLookup.Provider) REGISTRIES)
            .orElseThrow();
        assertEquals(quotedAlias, encoded.components().get(MATERIAL_ID_KEY));
        assertEquals(quotedAlias, encoded.componentPatch().added().get(MATERIAL_ID_KEY));

        RecipeItemSelector.Item literalItem =
            new RecipeItemSelector.Item(itemId, Map.of(MATERIAL_ID_KEY, quotedAlias));
        RecipeItemSelector.Item canonicalItem =
            new RecipeItemSelector.Item(itemId, Map.of(MATERIAL_ID_KEY, quotedCanonical));
        assertTrue(literalItem.matches(encoded));
        assertFalse(canonicalItem.matches(encoded));

        NamespacedId tag = NamespacedId.parse("c:dusts");
        RecipeItemSelector.Tag literalTag =
            new RecipeItemSelector.Tag(tag, Map.of(MATERIAL_ID_KEY, quotedAlias));
        RecipeItemSelector.Tag canonicalTag =
            new RecipeItemSelector.Tag(tag, Map.of(MATERIAL_ID_KEY, quotedCanonical));
        RecipeItemStack tagged = withTag(encoded, tag);
        assertTrue(literalTag.matches(tagged));
        assertFalse(canonicalTag.matches(tagged));
    }

    private static RecipeItemStack withTag(RecipeItemStack base, NamespacedId tag) {
        return new RecipeItemStack(base.itemId(), base.itemCount(), Set.of(tag),
            base.components(), base.componentPatch(), base.materialForm());
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.junit.jupiter.api.Test;

class ItemStackRecipeAdapterTest {
    private static final MaterialFormVariant IRON_ORE = new MaterialFormVariant(
        StarterMaterials.IRON,
        StarterMaterialForms.ORE
    );
    private static final MaterialFormVariant IRON_CRUSHED = new MaterialFormVariant(
        StarterMaterials.IRON,
        StarterMaterialForms.CRUSHED
    );

    @Test
    void starterTaggedInputBecomesCoreMaterialFormStack() {
        Item taggedIronOre = starterItem(IRON_ORE);
        ItemStack stack = new ItemStack(taggedIronOre, 3);
        ItemStackRecipeAdapter adapter = adapter(taggedIronOre, IRON_ORE, IRON_CRUSHED,
            starterItem(IRON_CRUSHED));

        assertEquals(
            new MaterialFormStack(IRON_ORE, 3),
            adapter.toCoreInput(stack).orElseThrow()
        );
    }

    @Test
    void coreStarterOutputBecomesRegisteredItemStack() {
        Item taggedIronOre = starterItem(IRON_ORE);
        Item registeredCrushedIron = starterItem(IRON_CRUSHED);
        ItemStackRecipeAdapter adapter = adapter(
            taggedIronOre,
            IRON_ORE,
            IRON_CRUSHED,
            registeredCrushedIron
        );

        ItemStack output = adapter.toMinecraftOutput(new MaterialFormStack(IRON_CRUSHED, 2));

        assertSame(registeredCrushedIron, output.getItem());
        assertEquals(2, output.getCount());
    }

    @Test
    void unrelatedAndEmptyItemsDoNotAcquireRecipeIdentity() {
        Item taggedIronOre = starterItem(IRON_ORE);
        Item unrelated = Items.STICK;
        ItemStackRecipeAdapter adapter = adapter(taggedIronOre, IRON_ORE, IRON_CRUSHED,
            starterItem(IRON_CRUSHED));

        assertTrue(adapter.toCoreInput(ItemStack.EMPTY).isEmpty());
        assertTrue(adapter.toCoreInput(new ItemStack(unrelated)).isEmpty());
    }

    @Test
    void genericAndStarterCopperIngotsShareOneValidatedMaterialIdentity() {
        var adapter = new ItemStackRecipeAdapter();
        var copperIngot = new MaterialFormVariant(
            StarterMaterials.COPPER, StarterMaterialForms.INGOT);

        var generic = MaterialFormStacks.create(StarterMaterials.COPPER_ID, "ingot", 2);
        assertEquals(new MaterialFormStack(copperIngot, 2),
            adapter.toCoreInput(generic).orElseThrow());
        assertEquals(new MaterialFormStack(copperIngot, 2),
            adapter.toCoreInput(new ItemStack(starterItem(copperIngot), 2)).orElseThrow());

        var missing = new ItemStack(generic.getItem());
        assertTrue(adapter.toCoreInput(missing).isEmpty());

        var malformed = new ItemStack(generic.getItem());
        malformed.set(Gt6DataComponents.MATERIAL_ID.get(), "not a material id");
        assertTrue(adapter.toCoreInput(malformed).isEmpty());

        var unsupported = new ItemStack(generic.getItem());
        unsupported.set(Gt6DataComponents.MATERIAL_ID.get(), StarterMaterials.IRON_ID.toString());
        assertTrue(adapter.toCoreInput(unsupported).isEmpty());

        var forged = new ItemStack(Items.STICK);
        forged.set(Gt6DataComponents.MATERIAL_ID.get(), StarterMaterials.COPPER_ID.toString());
        assertTrue(adapter.toCoreInput(forged).isEmpty());
    }

    @Test
    void invalidOutputIdentityAndCountsFailClosed() {
        Item taggedIronOre = starterItem(IRON_ORE);
        Item registeredCrushedIron = starterItem(IRON_CRUSHED);
        ItemStackRecipeAdapter adapter = adapter(
            taggedIronOre,
            IRON_ORE,
            IRON_CRUSHED,
            registeredCrushedIron
        );
        MaterialFormVariant copperDust = new MaterialFormVariant(
            StarterMaterials.COPPER,
            StarterMaterialForms.DUST
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> adapter.toMinecraftOutput(new MaterialFormStack(copperDust, 1))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> adapter.toMinecraftOutput(new MaterialFormStack(IRON_CRUSHED, 65))
        );
    }

    private static ItemStackRecipeAdapter adapter(
        Item taggedInput,
        MaterialFormVariant inputVariant,
        MaterialFormVariant outputVariant,
        Item outputItem
    ) {
        return new ItemStackRecipeAdapter(
            stack -> stack.getItem() == taggedInput
                ? Optional.of(inputVariant)
                : Optional.empty(),
            variant -> variant.materialId().equals(outputVariant.materialId())
                    && variant.formId().equals(outputVariant.formId())
                ? Optional.of(outputItem)
                : Optional.empty()
        );
    }

    private static Item starterItem(MaterialFormVariant variant) {
        return Gt6Items.materialFormItems().get(RegistryNames.materialFormItem(variant)).get();
    }
}

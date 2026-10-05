// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Saved runtime alias display and canonical semantic read regression. */
class MaterialFormAliasDisplayTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final MaterialId CALCIUM_CARBONATE = MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");
    private static final MaterialId MANGANESE_DIOXIDE = MaterialId.gt6Modern("manganese_dioxide");
    private static final MaterialId PYROLUSITE = MaterialId.gt6Modern("pyrolusite");
    private static final MaterialId OSMIUM = MaterialId.gt6Modern("osmium");
    private static final MaterialId OSMIUM_ELEMENTAL = MaterialId.gt6Modern("osmium_elemental");

    @Test
    void onlyPinnedRuntimeAliasesBindAndCopperStaysIdentity() {
        assertEquals(CALCITE, CatalogMaterialBindings.catalogId(CALCIUM_CARBONATE));
        assertEquals(PYROLUSITE, CatalogMaterialBindings.catalogId(MANGANESE_DIOXIDE));
        assertEquals(OSMIUM_ELEMENTAL, CatalogMaterialBindings.catalogId(OSMIUM));
        assertEquals(MaterialId.gt6Modern("copper"),
            CatalogMaterialBindings.catalogId(MaterialId.gt6Modern("copper")));
    }

    @Test
    void materialReadRejectsAbsentAndMalformedComponent() {
        ItemStack absent = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        absent.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertThrows(IllegalArgumentException.class, () -> MaterialFormStacks.material(absent));

        ItemStack malformed = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        malformed.set(Gt6DataComponents.MATERIAL_ID.get(), "not namespaced");
        assertThrows(IllegalArgumentException.class, () -> MaterialFormStacks.material(malformed));
    }

    @Test
    void allThreeSavedAliasDustItemsSurviveReloadAndReadCanonical() {
        assertSavedAlias(CALCIUM_CARBONATE, CALCITE);
        assertSavedAlias(MANGANESE_DIOXIDE, PYROLUSITE);
        assertSavedAlias(OSMIUM, OSMIUM_ELEMENTAL);
    }

    private static void assertSavedAlias(MaterialId runtimeAlias, MaterialId canonical) {
        ItemStack source = MaterialFormStacks.create(runtimeAlias, "dust", 3);
        source.set(Gt6DataComponents.MATERIAL_ID.get(), runtimeAlias.toString());
        ItemStack reloaded = saveAndReload(source);
        assertEquals(runtimeAlias.toString(), reloaded.get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(source.getComponents(), reloaded.getComponents());
        assertEquals(canonical, MaterialFormStacks.material(reloaded));
        assertEquals(runtimeAlias.toString(), reloaded.get(Gt6DataComponents.MATERIAL_ID.get()));
    }

    @Test
    void allThreeSavedAliasItemsAndBlockItemsTranslateCanonical() {
        assertTranslatedName(CALCIUM_CARBONATE, CALCITE, "dust");
        assertTranslatedName(MANGANESE_DIOXIDE, PYROLUSITE, "dust");
        assertTranslatedName(OSMIUM, OSMIUM_ELEMENTAL, "dust");
        assertTranslatedName(CALCIUM_CARBONATE, CALCITE, "block_dust");
        assertTranslatedName(MANGANESE_DIOXIDE, PYROLUSITE, "block_dust");
        assertTranslatedName(OSMIUM, OSMIUM_ELEMENTAL, "block_dust");
    }

    private static void assertTranslatedName(MaterialId runtimeAlias, MaterialId canonical, String formPath) {
        ItemStack source = MaterialFormStacks.create(runtimeAlias, formPath, 1);
        source.set(Gt6DataComponents.MATERIAL_ID.get(), runtimeAlias.toString());
        ItemStack reloaded = saveAndReload(source);
        if (formPath.equals("dust")) {
            assertInstanceOf(MaterialFormItem.class, reloaded.getItem());
        } else {
            assertInstanceOf(MaterialFormBlockItem.class, reloaded.getItem());
        }
        String actualFormPath = reloaded.getItem() instanceof MaterialFormItem item ? item.form().path()
            : reloaded.getItem() instanceof MaterialFormBlockItem block ? block.form().path() : null;
        assertEquals(formPath, actualFormPath);
        Component expected = Component.translatable("form.gt6modern." + formPath,
            Component.translatable(MaterialFormItem.materialTranslationKey(canonical)));
        assertEquals(expected, reloaded.getItem().getName(reloaded));
    }

    @Test
    void malformedUnknownUnsupportedItemsAndBlocksAreInvalid() {
        assertInvalid(malformedComponent("dust"));
        assertInvalid(malformedComponent("block_dust"));
        assertInvalid(unknownComponent("dust"));
        assertInvalid(unknownComponent("block_dust"));
        assertInvalid(notAMaterialComponent("dust"));
        assertInvalid(notAMaterialComponent("block_dust"));
        assertInvalid(unsupportedComponent("dust"));
        assertInvalid(unsupportedComponent("block_dust"));
    }

    private static void assertInvalid(ItemStack stack) {
        assertEquals(Component.translatable("item.gt6modern.invalid_material_form"),
            stack.getItem().getName(stack));
    }

    private static ItemStack malformedComponent(String formPath) {
        ItemStack stack = MaterialFormStacks.create(CALCIUM_CARBONATE, formPath, 1);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "not namespaced");
        return stack;
    }

    private static ItemStack unknownComponent(String formPath) {
        ItemStack stack = MaterialFormStacks.create(CALCIUM_CARBONATE, formPath, 1);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "othermod:osmium");
        return stack;
    }

    private static ItemStack notAMaterialComponent(String formPath) {
        ItemStack stack = MaterialFormStacks.create(CALCIUM_CARBONATE, formPath, 1);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:not_a_material");
        return stack;
    }

    private static ItemStack unsupportedComponent(String formPath) {
        ItemStack stack = MaterialFormStacks.create(CALCIUM_CARBONATE, formPath, 1);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), MaterialId.gt6Modern("water").toString());
        return stack;
    }

    @Test
    void absentComponentKeepsExistingDisplayFallback() {
        ItemStack item = MaterialFormStacks.create(CALCIUM_CARBONATE, "dust", 1);
        item.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertInstanceOf(MaterialFormItem.class, item.getItem());
        MaterialFormItem materialItem = (MaterialFormItem) item.getItem();
        assertEquals(Component.translatable("item.gt6modern." + materialItem.form().registryPath()),
            item.getHoverName());

        ItemStack block = MaterialFormStacks.create(CALCIUM_CARBONATE, "block_dust", 1);
        block.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertInstanceOf(MaterialFormBlockItem.class, block.getItem());
        MaterialFormBlockItem materialBlockItem = (MaterialFormBlockItem) block.getItem();
        assertEquals(Component.translatable("block.gt6modern." + materialBlockItem.form().registryPath()),
            block.getHoverName());
    }

    private static ItemStack saveAndReload(ItemStack source) {
        net.minecraft.nbt.Tag saved = source.save((HolderLookup.Provider) REGISTRIES);
        return ItemStack.parse((HolderLookup.Provider) REGISTRIES, saved).orElseThrow();
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.SmallOreDrops;
import org.junit.jupiter.api.Test;

/**
 * Issue #395 failure injection for the small-ore drop resolver.
 *
 * <p>{@code BuiltInRegistries.ITEM.get} answers {@link Items#AIR} - not null - for an
 * id that is not registered, so a resolver that only checks for null silently turns an
 * absent drop into an AIR item stack. The injected drop below names a material the
 * catalog does not know, so no vanilla provider, direct item or catalog form can
 * resolve it; the resolver must hand back no stack at all.</p>
 */
class SmallOreDropGuardTest {

    private static final MaterialFormId DUST = MaterialFormId.gt6Modern("dust");

    @Test
    void unresolvableDropYieldsNoStackInsteadOfAnAirStack() {
        MaterialId missing = MaterialId.gt6Modern("definitely_not_a_catalog_material");
        assertFalse(CompleteContentCatalog.loadDefault().supports(missing, DUST.value().path()),
            "fixture material must not be supported by the catalog");
        assertTrue(CatalogMaterialBindings.vanillaItem(missing, DUST.value().path()).isEmpty(),
            "fixture material must have no vanilla provider");
        assertNull(SmallOreDropModifier.dropStack(new SmallOreDrops.Drop(missing, DUST, 1)),
            "an unresolvable drop must resolve to no stack, never an AIR stack");
    }

    @Test
    void aProviderThatResolvesToAirFallsBackInsteadOfReturningAnAirStack() {
        var unregistered = org.gt6modern.core.registry.NamespacedId.parse(
            "gt6modern:not_a_registered_item");
        assertEquals(Items.AIR,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.parse(unregistered.toString())),
            "fixture: the provider id must be unregistered in this test JVM");

        ItemStack stack = SmallOreDropModifier.dropStack(
            new SmallOreDrops.Drop(MaterialId.gt6Modern("copper"), DUST, 1),
            java.util.Optional.of(unregistered));

        assertNotNull(stack, "the catalog fallback must still produce a stack");
        assertFalse(stack.is(Items.AIR),
            "a provider that resolves to AIR must never become an AIR stack");
    }

    @Test
    void supportedDropStillResolvesToARealStack() {
        ItemStack stack = SmallOreDropModifier.dropStack(
            new SmallOreDrops.Drop(MaterialId.gt6Modern("copper"), DUST, 2));
        assertNotNull(stack, "a supported drop must still resolve");
        assertFalse(stack.isEmpty(), "a resolved drop must not be empty");
        assertFalse(stack.is(Items.AIR), "a resolved drop must not be AIR");
        assertEquals(2, stack.getCount(), "the resolved count must be carried through");
    }
}

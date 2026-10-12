// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * Locks the canonical six gem providers (lapis, ender_eye, diamond, emerald, coal,
 * nether_quartz) to their exact material and item identities, and proves no
 * {@code gem_legendary} or gem tier providers are declared alongside.
 */
class CatalogMaterialBindingsGemProviderTest {
    private static final List<CatalogMaterialBindings.VanillaProvider> GEMS = List.of(
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("lapis"), "gem", NamespacedId.parse("minecraft:lapis_lazuli")),
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("ender_eye"), "gem", NamespacedId.parse("minecraft:ender_eye")),
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("diamond"), "gem", NamespacedId.parse("minecraft:diamond")),
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("emerald"), "gem", NamespacedId.parse("minecraft:emerald")),
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("coal"), "gem", NamespacedId.parse("minecraft:coal")),
        new CatalogMaterialBindings.VanillaProvider(
            MaterialId.gt6Modern("nether_quartz"), "gem", NamespacedId.parse("minecraft:quartz")));

    @Test
    void gemProvidersCarryExactIdentities() {
        assertEquals(GEMS, CatalogMaterialBindings.vanillaForms().stream()
            .filter(provider -> provider.formPath().equals("gem")).toList());
        for (CatalogMaterialBindings.VanillaProvider expected : GEMS) {
            assertTrue(
                CatalogMaterialBindings.vanillaForms().contains(expected),
                "missing canonical provider: " + expected);
            assertEquals(
                java.util.Optional.of(expected.itemId()),
                CatalogMaterialBindings.vanillaItem(expected.materialId(), "gem"),
                "gem provider identity mismatch for " + expected.materialId());
        }
    }

    @Test
    void enderEyeUsesOnlyItsCanonicalVanillaGem() {
        MaterialId eye = MaterialId.gt6Modern("ender_eye");
        assertEquals(java.util.Optional.of(NamespacedId.parse("minecraft:ender_eye")),
            CatalogMaterialBindings.vanillaItem(eye, "gem"));
        assertTrue(CatalogMaterialBindings.vanillaItem(
            MaterialId.gt6Modern("ender_pearl"), "gem").isEmpty());
        assertTrue(CatalogMaterialBindings.vanillaItem(eye, "plate").isEmpty());
        assertFalse(CompleteContentCatalog.loadDefault().supports(eye, "gem"),
            "the canonical vanilla provider must not fabricate a catalog form variant");
    }

    @Test
    void noLegendaryOrTierGemProviders() {
        for (CatalogMaterialBindings.VanillaProvider provider : CatalogMaterialBindings.vanillaForms()) {
            assertFalse(provider.formPath().equals("gem_legendary"),
                "no legendary gem provider allowed: " + provider);
            assertFalse(provider.formPath().equals("gem_exquisite"),
                "no gem tier provider allowed: " + provider);
            assertFalse(provider.formPath().equals("gem_flawless"),
                "no gem tier provider allowed: " + provider);
            assertFalse(provider.formPath().equals("gem_flawed"),
                "no gem tier provider allowed: " + provider);
            assertFalse(provider.formPath().equals("gem_chipped"),
                "no gem tier provider allowed: " + provider);
        }
    }

    @Test
    void noDuplicateMaterialFormProviders() {
        List<CatalogMaterialBindings.VanillaProvider> providers = CatalogMaterialBindings.vanillaForms();
        for (int i = 0; i < providers.size(); i++) {
            for (int j = i + 1; j < providers.size(); j++) {
                CatalogMaterialBindings.VanillaProvider a = providers.get(i);
                CatalogMaterialBindings.VanillaProvider b = providers.get(j);
                assertFalse(
                    a.materialId().equals(b.materialId()) && a.formPath().equals(b.formPath()),
                    "duplicate material/form provider: " + a + " vs " + b);
            }
        }
    }
}

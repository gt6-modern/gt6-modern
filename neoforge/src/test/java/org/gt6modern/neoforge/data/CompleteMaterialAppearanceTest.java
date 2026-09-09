// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.TreeMap;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class CompleteMaterialAppearanceTest {
    @Test
    void factoryIndirectionPreservesDistinctLegacyShapeAndColorInputs() {
        assertAppearance("copper", "COPPER", 0xffff825a);
        assertAppearance("gold", "SHINY", 0xffffe650);
        assertAppearance("coal", "LIGNITE", 0xff464646);
        assertAppearance("acacia", "WOOD", 0xffba683b);
        assertAppearance("actinium", "RAD", 0xff7d7171);
    }

    @Test
    void emitDeterministicUsedFamilyClientGallery() {
        var content = CompleteContentCatalog.loadDefault();
        var representatives = new TreeMap<String, String>();
        var blockRepresentatives = new TreeMap<String, String>();
        // Prefer a real family texture across the entire catalog before any
        // external-prefix template. A first material's bottle must not hide a
        // later material's native GT icon for the same family.
        for (boolean nativeOnly : new boolean[] {true, false}) {
        for (var material : MaterialCatalog.loadDefault().entries().stream()
                .sorted(java.util.Comparator.comparing(entry -> entry.id().toString())).toList()) {
            for (String form : new String[] {"ingot", "gem", "dust", "block_solid", "block_dust", "ore"}) {
                if (!content.supports(material.id(), form)) continue;
                var definition = content.activeForms().stream().filter(value -> value.path().equals(form)).findFirst().orElseThrow();
                if (nativeOnly && MaterialFormVisuals.shape(definition).startsWith("minecraft:")) continue;
                var appearance = CompleteMaterialAppearance.require(material.id());
                String row = material.id() + " | form_" + form + " | "
                    + String.format("%08X", appearance.argb());
                representatives.putIfAbsent(appearance.textureSet(), row);
                if (form.startsWith("block_") || form.equals("ore")) {
                    blockRepresentatives.putIfAbsent(appearance.textureSet(), row);
                }
            }
            for (var form : content.activeForms()) {
                if (!content.supports(material.id(), form.path())) continue;
                if (nativeOnly && MaterialFormVisuals.shape(form).startsWith("minecraft:")) continue;
                var appearance = CompleteMaterialAppearance.require(material.id());
                String row = material.id() + " | " + form.registryPath() + " | "
                    + String.format("%08X", appearance.argb());
                representatives.putIfAbsent(appearance.textureSet(), row);
                if (form.kind() == org.gt6modern.core.content.ContentKind.BLOCK) {
                    blockRepresentatives.putIfAbsent(appearance.textureSet(), row);
                }
            }
        }
        }
        representatives.forEach((family, row) -> System.out.println("H02-GALLERY ITEM | " + family + " | " + row));
        blockRepresentatives.forEach((family, row) -> System.out.println("H02-GALLERY BLOCK | " + family + " | " + row));
        for (boolean block : new boolean[] {false, true}) {
            (block ? blockRepresentatives : representatives).forEach((family, row) -> {
                String registryPath = row.split(" \\| ")[1];
                var form = content.activeForms().stream().filter(value -> value.registryPath().equals(registryPath)).findFirst().orElseThrow();
                var textures = MaterialFormVisuals.textures(form, family, MaterialFormVisuals.volume(form, block));
                System.out.println("H02-GALLERY-TEXTURES " + (block ? "BLOCK" : "ITEM") + " | " + family
                    + " | " + registryPath + " | " + textures);
            });
        }
    }

    @Test
    void everyMaterialWithRegisteredFormsHasResolvableAppearance() {
        var content = CompleteContentCatalog.loadDefault();
        for (var material : MaterialCatalog.loadDefault().entries()) {
            boolean used = content.activeForms().stream()
                .anyMatch(form -> content.supports(material.id(), form.path()));
            if (used) assertNotNull(CompleteMaterialAppearance.require(material.id()), material.id().toString());
        }
    }

    private static void assertAppearance(String material, String set, int color) {
        var appearance = CompleteMaterialAppearance.require(MaterialId.gt6Modern(material));
        assertEquals(set, appearance.textureSet(), material);
        assertEquals(color, appearance.argb(), material);
    }
}

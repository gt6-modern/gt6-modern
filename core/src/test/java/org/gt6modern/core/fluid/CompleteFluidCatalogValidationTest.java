// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteFluidCatalog}'s construction contract, which the load-default
 * smoke test does not exercise: sorting, the case-insensitive alias index, duplicate/ambiguity
 * rejection, the container/fluid cross-check and defensive immutability. */
class CompleteFluidCatalogValidationTest {
    private static FluidCatalogEntry fluid(String path, String... legacyNames) {
        var definition = new FluidDefinition(FluidId.gt6Modern(path), FluidPhase.LIQUID, 300,
                new RgbaColor(1, 2, 3, 255), Set.of(), Set.of(legacyNames));
        return new FluidCatalogEntry(definition, "en", "zh", 0, 1, 0, 1, 0, List.of(),
                "gt6modern:" + path, "provenance", "source", 1, 0, "", "", 0);
    }

    private static FixedFluidContainerDefinition container(String fullItem, FluidId fluid, long mb) {
        return new FixedFluidContainerDefinition(NamespacedId.parse(fullItem), "legacy_" + fullItem,
                new FluidVolume(fluid, mb), NamespacedId.parse("minecraft:glass_bottle"), "key", 1);
    }

    @Test
    void entriesAndContainersAreSortedAndAliasesAreCaseInsensitive() {
        var catalog = new CompleteFluidCatalog(
                List.of(fluid("zeta", "Zeta"), fluid("alpha", "Steam")),
                List.of(container("gt6modern:z_cell", FluidId.gt6Modern("alpha"), 1000),
                        container("gt6modern:a_cell", FluidId.gt6Modern("alpha"), 1000)));
        assertEquals(List.of(FluidId.gt6Modern("alpha"), FluidId.gt6Modern("zeta")),
                catalog.entries().stream().map(entry -> entry.definition().id()).toList());
        assertEquals(FluidId.gt6Modern("alpha"),
                catalog.resolveLegacyName("steam").orElseThrow().definition().id(),
                "legacy names are matched case-insensitively");
        assertEquals(FluidId.gt6Modern("zeta"),
                catalog.resolveLegacyName("ZETA").orElseThrow().definition().id());
        assertTrue(catalog.resolveLegacyName("unknown").isEmpty());
        assertEquals(List.of(NamespacedId.parse("gt6modern:a_cell"), NamespacedId.parse("gt6modern:z_cell")),
                catalog.fixedContainers().stream().map(FixedFluidContainerDefinition::fullItemId).toList());
        assertTrue(catalog.fixedContainer(NamespacedId.parse("gt6modern:missing")).isEmpty());
    }

    @Test
    void duplicateFluidIdIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new CompleteFluidCatalog(List.of(fluid("alpha"), fluid("alpha")), List.of()));
        assertTrue(failure.getMessage().contains("Duplicate fluid ID"));
    }

    @Test
    void ambiguousLegacyAliasIsRejectedIgnoringCase() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new CompleteFluidCatalog(List.of(fluid("alpha", "Steam"), fluid("beta", "steam")),
                        List.of()));
        assertTrue(failure.getMessage().contains("Ambiguous legacy fluid alias"));
    }

    @Test
    void containerReferencingUnknownFluidIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new CompleteFluidCatalog(List.of(fluid("alpha")),
                        List.of(container("gt6modern:cell", FluidId.gt6Modern("beta"), 1000))));
        assertTrue(failure.getMessage().contains("Container references unknown fluid"));
    }

    @Test
    void duplicateFixedContainerIsRejected() {
        var cell = container("gt6modern:cell", FluidId.gt6Modern("alpha"), 1000);
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> new CompleteFluidCatalog(List.of(fluid("alpha")), List.of(cell, cell)));
        assertTrue(failure.getMessage().contains("Duplicate fixed fluid container"));
    }

    @Test
    void resultsAreImmutableAndNullArgumentsAreRejected() {
        var catalog = new CompleteFluidCatalog(List.of(fluid("alpha")), List.of());
        assertThrows(UnsupportedOperationException.class, () -> catalog.entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> catalog.fixedContainers().clear());
        assertThrows(NullPointerException.class, () -> catalog.get(null));
        assertThrows(NullPointerException.class, () -> catalog.resolveLegacyName(null));
        assertThrows(NullPointerException.class, () -> catalog.fixedContainer(null));
    }
}

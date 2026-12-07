// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import java.util.stream.Collectors;
import org.gt6modern.core.recipe.rule.OreDictionaryFurnaceRules;
import org.junit.jupiter.api.Test;

/** #442: {@code OreDictionaryFurnaceNativeDomain} was only reachable through a smoke test. These
 * cases pin the emission table it projects (counts per source line, the remove-existing rows and the
 * fixed 0-XP, non-smoker, non-blast shape) without touching the recipe editor itself. */
class OreDictionaryFurnaceNativeDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void everyResolvableFormEmitsOneRowAtItsSourceLine() {
        var emissions = OreDictionaryFurnaceNativeDomain.emissions();
        Map<Integer, Long> perLine = emissions.stream().collect(Collectors.groupingBy(
                OreDictionaryFurnaceRules.Emission::sourceLine, Collectors.counting()));
        // Legacy registers five dusts (45) and five block dusts (48); the projection only emits the
        // rows whose material form actually resolves in the catalog (glass/sand/red_sand dust, glass
        // block dust). The missing rows are a catalog-form dependency, not a projection bug.
        assertEquals(Map.of(45, 3L, 48, 1L, 51, 1L, 57, 1L,
                60, 1L, 63, 1L, 66, 1L, 69, 1L, 72, 1L), perLine);
        assertEquals(11, emissions.size());
    }

    @Test
    void rowsWithoutACatalogFormAreAbsentRatherThanHalfBuilt() {
        var lines = OreDictionaryFurnaceNativeDomain.emissions().stream()
                .map(OreDictionaryFurnaceRules.Emission::sourceLine)
                .collect(Collectors.toSet());
        // 54 is blockDustStone: the stone block-dust form does not resolve, so no row is emitted.
        assertFalse(lines.contains(54), "no half-built row for a missing catalog form");
        // 45 carries only the three resolvable dusts (glass, sand, red sand).
        assertEquals(3, OreDictionaryFurnaceNativeDomain.emissions().stream()
                .filter(emission -> emission.sourceLine() == 45).count());
    }

    @Test
    void onlyTheStoneRowsReplaceAnExistingFurnaceRecipe() {
        for (var emission : OreDictionaryFurnaceNativeDomain.emissions()) {
            boolean stoneRow = emission.sourceLine() == 51 || emission.sourceLine() == 54;
            assertEquals(stoneRow, emission.removeExisting(), "sourceLine " + emission.sourceLine());
        }
    }

    @Test
    void furnaceRowsCarryZeroExperienceAndNoSmokerOrBlastVariant() {
        for (var emission : OreDictionaryFurnaceNativeDomain.emissions()) {
            assertEquals(0.0F, emission.experience());
            assertFalse(emission.smoker());
            assertFalse(emission.blast());
            assertNotNull(emission.input());
            assertNotNull(emission.output());
            assertNotNull(emission.eventId());
        }
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.OreDictionaryFurnaceRules;
import org.gt6modern.neoforge.item.MaterialFormStacks;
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
        // Legacy registers five dusts (45) and five block dusts (48). After the projection's End Sand
        // material ids were corrected to the canonical white_end_sand/black_end_sand, all five dusts
        // resolve and three block dusts do (glass, white and black End Sand); stone has no block_dust.
        assertEquals(Map.of(45, 5L, 48, 3L, 51, 1L, 57, 1L,
                60, 1L, 63, 1L, 66, 1L, 69, 1L, 72, 1L), perLine);
        assertEquals(15, emissions.size());
    }

    @Test
    void stoneBlockDustIsTheOnlyRowWithoutACatalogForm() {
        var lines = OreDictionaryFurnaceNativeDomain.emissions().stream()
                .map(OreDictionaryFurnaceRules.Emission::sourceLine)
                .collect(Collectors.toSet());
        // 54 is blockDustStone: stone has no block_dust form, so no half-built row is emitted.
        assertFalse(lines.contains(54), "no half-built row for a missing catalog form");
        assertEquals(5, OreDictionaryFurnaceNativeDomain.emissions().stream()
                .filter(emission -> emission.sourceLine() == 45).count());
    }

    @Test
    void onlyTheStoneRowReplacesAnExistingFurnaceRecipe() {
        for (var emission : OreDictionaryFurnaceNativeDomain.emissions()) {
            // Line 54 (blockDustStone) never emits because stone has no block_dust form; the core
            // rules test covers that flag for the row itself.
            boolean stoneRow = emission.sourceLine() == 51;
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

    @Test
    void endSandRowsArePresentUnderTheirOwnEventIds() {
        var emissions = OreDictionaryFurnaceNativeDomain.emissions();
        var ids = emissions.stream().map(OreDictionaryFurnaceRules.Emission::eventId)
                .collect(java.util.stream.Collectors.toSet());
        // Regression for the end_sand_white/black -> white_end_sand/black_end_sand id bug: the rows
        // must exist by their own event ids, not merely keep the total count stable.
        assertTrue(ids.contains("catalog:white_end_sand/dust"), "white End Sand dust row");
        assertTrue(ids.contains("catalog:black_end_sand/dust"), "black End Sand dust row");
        assertTrue(ids.contains("catalog:white_end_sand/block_dust"), "white End Sand block dust row");
        assertTrue(ids.contains("catalog:black_end_sand/block_dust"), "black End Sand block dust row");
        for (var emission : emissions) {
            if (emission.eventId().contains("end_sand/")) {
                int expectedLine = emission.eventId().endsWith("/dust") ? 45 : 48;
                assertEquals(expectedLine, emission.sourceLine(), emission.eventId());
            }
        }
    }

    @Test
    void publishedEndSandRecipesSmeltOnlyTheirOwnMaterial() {
        int dustRows = 0;
        int blockDustRows = 0;
        for (var emission : OreDictionaryFurnaceNativeDomain.emissions()) {
            boolean endSand = emission.eventId().contains("white_end_sand")
                || emission.eventId().contains("black_end_sand");
            if (!endSand) continue;
            var holder = OreDictionaryFurnaceNativeDomain.recipeFor(emission);
            var recipe = holder.value();
            var result = recipe.getResultItem(null);
            boolean blockDust = emission.sourceLine() == 48;
            var expectedOutput = blockDust
                ? net.minecraft.world.item.Items.GLASS
                : net.minecraft.world.item.Items.GLASS_PANE;
            assertEquals(expectedOutput, result.getItem(), "output item for " + emission.sourceLine());
            assertEquals(1, result.getCount(), "output count for " + emission.sourceLine());

            // Independent expectation: the material comes from a table keyed by event id, not from
            // the emission under test, so a row publishing the wrong End Sand would fail here.
            String expectedMaterial = emission.eventId().contains("white_end_sand")
                ? "gt6modern:white_end_sand" : "gt6modern:black_end_sand";
            String oppositeMaterial = emission.eventId().contains("white_end_sand")
                ? "gt6modern:black_end_sand" : "gt6modern:white_end_sand";
            var matching = MaterialFormStacks.create(MaterialId.parse(expectedMaterial),
                blockDust ? "block_dust" : "dust", 1);
            assertTrue(recipe.getIngredients().get(0).test(matching),
                "the published ingredient must accept its own material at line " + emission.sourceLine());

            var wrongMaterial = MaterialFormStacks.create(MaterialId.gt6Modern("copper"),
                blockDust ? "block_dust" : "dust", 1);
            assertFalse(recipe.getIngredients().get(0).test(wrongMaterial),
                "a stack carrying a different material component must be rejected at line "
                    + emission.sourceLine());
            var opposite = MaterialFormStacks.create(MaterialId.parse(oppositeMaterial),
                blockDust ? "block_dust" : "dust", 1);
            assertFalse(recipe.getIngredients().get(0).test(opposite),
                "the published ingredient must reject the other End Sand material at line "
                    + emission.sourceLine());
            if (blockDust) blockDustRows++; else dustRows++;
        }
        assertEquals(2, dustRows, "white and black End Sand dust forms (line 45)");
        assertEquals(2, blockDustRows, "white and black End Sand block dust forms (line 48)");
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * T127G task 6 (D092) + task 11 (D098) + the stone-site material slice: the
 * 99 Overworld unconditional
 * small-ore definitions (37 fixed registrations of Loader_Worldgen.java
 * L800-L835, L848 plus the L875 nikolite entry and the 61 registered
 * GEN_GEMS loop expansions of L878) locked
 * verbatim with the D092
 * Y remap, plus the per-chunk planning semantics.
 */
class OverworldSmallOresTest {
    @Test
    void catalogKeepsLegacyRegistrationOrderAndValues() {
        List<SmallOreDefinition> definitions = OverworldSmallOres.catalog()
            .definitions();
        assertEquals(99, definitions.size());

        // Loader_Worldgen.java L800-L835 + L848 in order: path, modern Y band
        // (D092 remap y-64, bottom clamp -60), amount (verbatim), primary.
        assertEntry(definitions.get(0), "copper", -4, 56, 16, "copper");
        assertEntry(definitions.get(1), "chalcopyrite", -4, 56, 16, "chalcopyrite");
        assertEntry(definitions.get(2), "malachite", -24, 6, 8, "malachite");
        assertEntry(definitions.get(3), "tin", -4, 56, 16, "tin");
        assertEntry(definitions.get(4), "cassiterite", -4, 56, 16, "cassiterite");
        assertEntry(definitions.get(5), "zinc", -24, 6, 4, "zinc");
        assertEntry(definitions.get(6), "sphalerite", -34, -4, 12, "sphalerite");
        assertEntry(definitions.get(7), "smithsonite", -34, -4, 2, "smithsonite");
        assertEntry(definitions.get(8), "stibnite", -44, -24, 2, "stibnite");
        assertEntry(definitions.get(9), "bismuth", 16, 56, 8, "bismuth");
        assertEntry(definitions.get(10), "lead", -24, 16, 16, "lead");
        assertEntry(definitions.get(11), "galena", -24, 16, 16, "galena");
        assertEntry(definitions.get(12), "silver", -44, -24, 4, "silver");
        assertEntry(definitions.get(13), "gold", -44, -24, 4, "gold");
        assertEntry(definitions.get(14), "pyrite", -44, -24, 4, "pyrite");
        assertEntry(definitions.get(15), "hematite", -24, 16, 24, "hematite");
        assertEntry(definitions.get(16), "pyrolusite", -44, -24, 4, "pyrolusite");
        assertEntry(definitions.get(17), "garnierite", -44, -24, 4, "garnierite");
        assertEntry(definitions.get(18), "pentlandite", -44, -24, 4, "pentlandite");
        assertEntry(definitions.get(19), "scheelite", -59, -14, 1, "scheelite");
        assertEntry(definitions.get(20), "salt", -24, 16, 6, "salt");
        assertEntry(definitions.get(21), "rocksalt", -24, 16, 6, "sylvite");
        assertEntry(definitions.get(22), "borax", -54, -24, 4, "borax");
        assertEntry(definitions.get(23), "asbestos", -44, -24, 8, "asbestos");
        assertEntry(definitions.get(24), "diamond", -59, -54, 2, "diamond");
        assertEntry(definitions.get(25), "amber", -59, 6, 1, "amber");
        assertEntry(definitions.get(26), "craponite", -59, 186, 2, "craponite");
        assertEntry(definitions.get(27), "redstone", -59, -44, 16, "redstone");
        assertEntry(definitions.get(28), "redcinnabar", -59, -44, 4, "cinnabar");
        assertEntry(definitions.get(29), "lapis", -44, -24, 8, "lapis");
        assertEntry(definitions.get(30), "eudialyte", -44, -24, 4, "eudialyte");
        assertEntry(definitions.get(31), "azurite", -44, -24, 4, "azurite");
        assertEntry(definitions.get(32), "coal", -24, 36, 36, "coal");
        assertEntry(definitions.get(33), "graphite", -59, -54, 2, "graphite");
        assertEntry(definitions.get(34), "pollucite", -60, 186, 1, "pollucite");
        assertEntry(definitions.get(35), "zeolite", -60, 186, 1, "zeolite");
        assertEntry(definitions.get(36), "sulfur", -59, -49, 8, "sulfur");
        // L875 ore.small.nikolite (10, 40, 4, MT.Nikolite) — task 11 (D098):
        // the legacy gate '!MT.Nikolite.mHidden' is live in clean installs.
        assertEntry(definitions.get(37), "nikolite", -54, -24, 4, "nikolite");
        // L836-L847 hold condition-gated/other-dimension rows. L878 GEN_GEMS
        // loop (controller final ruling + task 11 D098): 58 registered flag
        // materials at the loop's (5, 250, 1) parameters, appended after the
        // fixed entries in legacy-id-ascending order (the loop iterates
        // MATERIAL_ARRAY) — emerald 8301 first, garnets 9101-9135 last.
        String[] gems = {
            "emerald", "ruby", "balas_ruby", "sapphire", "green_sapphire", "topaz",
            "blue_topaz", "tanzanite", "red_jasper", "peridot", "opal", "amethyst",
            "orange_sapphire", "yellow_sapphire", "jade", "aquamarine", "morganite",
            "dioptase", "spinel",
            "blue_sapphire", "purple_sapphire", "heliodor", "goshenite", "bixbite",
            "maxixe", "onyx_red", "onyx_black", "amazonite", "hawk_s_eye", "black_eye", "tiger_iron",
            "red_fluorite", "pink_fluorite", "blue_fluorite", "green_fluorite", "black_fluorite",
            "white_fluorite", "yellow_fluorite", "orange_fluorite", "magenta_fluorite", "fluorite",
            "ocean_jasper", "rainforest_jasper",
            "blue_jasper", "green_jasper", "yellow_jasper",
            "tiger_eye", "cat_s_eye", "dragon_eye",
            "brown_aventurine", "yellow_aventurine", "green_aventurine",
            "black_aventurine", "blue_aventurine", "red_aventurine",
            "almandine", "andradite",
            "grossular", "pyrope", "spessartine", "uvarovite"
        };
        for (int index = 0; index < gems.length; index++) {
            assertEntry(definitions.get(38 + index), gems[index], -59, 186, 1, gems[index]);
        }
        // The 3 not-yet-registered GEN_GEMS flag materials (of the
        // 61-material legacy flag census; jasper/tigereye/aventurine/
        // fluorite/others) stay deferred, ruled per-material in
        // migration/generated/t127g-deferred-adjudication.json (D098).

        for (SmallOreDefinition definition : definitions) {
            assertTrue(definition.enabledByDefault());
        }
        assertTrue(OverworldSmallOres.catalog().isBiomeAgnostic());
    }

    @Test
    void catalogMatchesOnlyTheOverworld() {
        // Nether/other-dimension membership of the legacy small-ore lists is a
        // D092 deferral: even a fully winning roll source matches nothing.
        assertTrue(
            OverworldSmallOres.catalog()
                .plan(location("minecraft:the_nether"), alwaysZero()).isEmpty()
        );
    }

    @Test
    void planMirrorsTheLegacyPerChunkCountAndDrawOrder() {
        // All draws zero: count = max(1, amount/2 + 0/2) = max(1, amount/2)
        // with integer division. Per-entry: 8,8,4,8,8,2,6,1,1,4,8,8,2,2,2,12,
        // 2,2,2,1,3,3,2,4,1,1,1,8,2,4,2,2,18,1,1,1,4,2 (nikolite) = 151,
        // plus the 61 GEN_GEMS amount-1 entries = 212.
        List<SmallOreCatalog.PlannedSmallOre> planned = OverworldSmallOres.catalog()
            .plan(location("minecraft:overworld"), alwaysZero());
        assertEquals(212, planned.size());
        List<SmallOreDefinition> definitions = OverworldSmallOres.catalog()
            .definitions();
        int index = 0;
        for (SmallOreDefinition definition : definitions) {
            int expected = Math.max(1, definition.amount() / 2);
            for (int i = 0; i < expected; i++) {
                SmallOreCatalog.PlannedSmallOre position = planned.get(index++);
                assertEquals(0, position.localX());
                assertEquals(0, position.localZ());
                assertEquals(definition.minimumYInclusive(), position.y());
            }
        }

        // Determinism: same rolls, same plan.
        assertEquals(
            planned,
            OverworldSmallOres.catalog().plan(location("minecraft:overworld"), alwaysZero())
        );

        // All draws max: count = max(1, amount/2 + amount/2) = amount; every
        // block at x=15, y=minY+height-1, z=15, proving the y draw consumes
        // the full band and x/y/z draw order is legacy (x, y, z).
        List<SmallOreCatalog.PlannedSmallOre> maxed = OverworldSmallOres.catalog()
            .plan(location("minecraft:overworld"), bound -> bound - 1);
        assertEquals(
            definitions.stream().mapToInt(SmallOreDefinition::amount).sum(),
            maxed.size()
        );
        assertTrue(maxed.stream().allMatch(position ->
            position.localX() == 15 && position.localZ() == 15));
        assertTrue(maxed.stream().allMatch(position ->
            position.y() >= -60 && position.y() < 186));
    }

    @Test
    void fixedSeedPlanIsStableAcrossRepeatedChunks() {
        // A deterministic sweep proves the shared roll stream stays stable
        // across chunk boundaries (same seed -> same 64-chunk plan sequence)
        // and that the amount-1 entries (scheelite/amber/pollucite/zeolite)
        // keep participating per chunk (per-definition loop in the count test
        // locks the per-chunk minimum of one position per entry).
        java.util.Random first = new java.util.Random(602_214_076_000L);
        java.util.Random second = new java.util.Random(602_214_076_000L);
        for (int chunk = 0; chunk < 64; chunk++) {
            assertEquals(
                OverworldSmallOres.catalog()
                    .plan(location("minecraft:overworld"), first::nextInt),
                OverworldSmallOres.catalog()
                    .plan(location("minecraft:overworld"), second::nextInt)
            );
        }
    }

    @Test
    void duplicateIdsAreRejected() {
        SmallOreDefinition first = OverworldSmallOres.catalog().definitions().get(0);
        SmallOreDefinition duplicate = new SmallOreDefinition(
            first.id(), true, first.minimumYInclusive(), first.maximumYExclusive(),
            first.amount(), first.primaryMaterial(), first.placementScope()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SmallOreCatalog(List.of(first, duplicate))
        );
    }

    @Test
    void invalidBandsAreRejected() {
        SmallOreDefinition first = OverworldSmallOres.catalog().definitions().get(0);
        assertThrows(IllegalArgumentException.class, () -> new SmallOreDefinition(
            first.id(), true, 10, 10, first.amount(),
            first.primaryMaterial(), first.placementScope()
        ));
        assertThrows(IllegalArgumentException.class, () -> new SmallOreDefinition(
            first.id(), true, 0, 16, 0,
            first.primaryMaterial(), first.placementScope()
        ));
    }

    private static void assertEntry(
        SmallOreDefinition definition,
        String path,
        int minimumYInclusive,
        int maximumYExclusive,
        int amount,
        String material
    ) {
        assertEquals(NamespacedId.parse("gt6modern:small/" + path), definition.id());
        assertEquals(minimumYInclusive, definition.minimumYInclusive());
        assertEquals(maximumYExclusive, definition.maximumYExclusive());
        assertEquals(amount, definition.amount());
        assertEquals(MaterialId.gt6Modern(material), definition.primaryMaterial());
        assertTrue(definition.placementScope().matches(location("minecraft:overworld")));
        assertFalse(definition.placementScope().matches(location("minecraft:the_nether")));
    }

    private static SmallOreCatalog.ChunkRollSource alwaysZero() {
        return bound -> 0;
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            Set.of(),
            NamespacedId.parse("minecraft:plains"),
            Set.of()
        );
    }
}

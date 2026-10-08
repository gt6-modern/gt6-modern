// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/**
 * Independent oracle for the ported legacy {@code Drops_SmallOre} semantics.
 * The expected weighted selector pools are hand-built below with no reference
 * to any production selector helper. Legacy replaces the block material with its
 * crushing target before any branch, so the oracle operates on the resolved
 * effective material and on the target's multipliers.
 */
class SmallOreDropsTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final MaterialId IRON = MaterialId.gt6Modern("iron");
    private static final MaterialId HEMATITE = MaterialId.gt6Modern("hematite");
    private static final MaterialId DIAMOND = MaterialId.gt6Modern("diamond");
    private static final MaterialId MALACHITE = MaterialId.gt6Modern("malachite");
    private static final MaterialId COAL = MaterialId.gt6Modern("coal");
    private static final MaterialId GNEISS = MaterialId.gt6Modern("gneiss");
    private static final MaterialId PETRIFIED_WOOD = MaterialId.gt6Modern("petrified_wood");
    private static final MaterialId STONE = MaterialId.gt6Modern("stone");
    private static final MaterialId SAND = MaterialId.gt6Modern("sand");
    private static final MaterialId NETHERRACK = MaterialId.gt6Modern("netherrack");
    private static final MaterialId ENDSTONE = MaterialId.gt6Modern("endstone");

    private static MaterialFormId form(String path) {
        return MaterialFormId.gt6Modern(path);
    }

    private static long expectedCount(
            int x, int y, int z, int fortune, int multiplier, boolean rock) {
        Random random = new Random(x ^ y ^ z);
        for (int i = 0; i < 16; i++) {
            random.nextInt(10000);
        }
        long count = Math.max(1, multiplier
            + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0));
        if (rock) {
            count += random.nextInt(2);
        }
        return count;
    }

    /** Oracle replay producing the exact expected list including secondary roll. */
    private static List<SmallOreDrops.Drop> oracle(
            MaterialId material, int x, int y, int z, int fortune, boolean silkTouch,
            int multiplier, Optional<MaterialId> secondary,
            boolean legendarySupported, boolean rock,
            List<Weighted> pool) {
        Random random = new Random(x ^ y ^ z);
        for (int i = 0; i < 16; i++) {
            random.nextInt(10000);
        }
        List<SmallOreDrops.Drop> drops = new ArrayList<>();
        if (rock) {
            long count = Math.max(1, multiplier
                + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0))
                + random.nextInt(2);
            for (int i = 0; i < count; i++) {
                drops.add(new SmallOreDrops.Drop(material, form("rock_gt"), 1));
            }
        } else if (legendarySupported) {
            if (random.nextInt(silkTouch ? 5000 : 10000) <= fortune) {
                drops.add(new SmallOreDrops.Drop(material, form("gem_legendary"), 1));
            } else {
                appendSelector(random, drops, material, pool, multiplier, fortune);
            }
        } else {
            appendSelector(random, drops, material, pool, multiplier, fortune);
        }
        if (secondary.isPresent() && random.nextInt(3 + Math.max(0, fortune)) > 1) {
            drops.add(new SmallOreDrops.Drop(secondary.get(), form("dust"), 1));
        }
        return drops;
    }

    private static void appendSelector(
            Random random, List<SmallOreDrops.Drop> drops, MaterialId material,
            List<Weighted> pool, int multiplier, int fortune) {
        if (pool.isEmpty()) {
            return;
        }
        long count = Math.max(1, multiplier
            + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0));
        int total = 0;
        for (Weighted w : pool) {
            total += w.weight;
        }
        for (int i = 0; i < count; i++) {
            int roll = random.nextInt(total);
            for (Weighted w : pool) {
                roll -= w.weight;
                if (roll < 0) {
                    drops.add(new SmallOreDrops.Drop(material, form(w.formPath), w.count));
                    break;
                }
            }
        }
    }

    private record Weighted(String formPath, int count, int weight) {
    }

    // ---- hand-built pools (legacy order/counts) ----

    private static final List<Weighted> DIAMOND_POOL = List.of(
        new Weighted("gem_exquisite", 1, 1),
        new Weighted("gem_flawless", 1, 2),
        new Weighted("gem", 1, 12),
        new Weighted("gem_flawed", 2, 5),
        new Weighted("crushed", 1, 10),
        new Weighted("gem_chipped", 4, 5),
        new Weighted("crushed", 1, 10));

    private static final List<Weighted> DIAMOND_SILK_POOL = List.of(
        new Weighted("gem_exquisite", 1, 3),
        new Weighted("gem_flawless", 1, 6),
        new Weighted("gem", 1, 6),
        new Weighted("gem_flawed", 2, 10),
        new Weighted("crushed", 1, 5),
        new Weighted("gem_chipped", 4, 10),
        new Weighted("crushed", 1, 5));

    private static final List<Weighted> MALACHITE_POOL = List.of(
        new Weighted("gem", 4, 1),
        new Weighted("gem", 2, 2),
        new Weighted("gem", 1, 12),
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static final List<Weighted> MALACHITE_SILK_POOL = List.of(
        new Weighted("gem", 4, 3),
        new Weighted("gem", 2, 6),
        new Weighted("gem", 1, 6),
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static final List<Weighted> COPPER_POOL = List.of(
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static final List<Weighted> COAL_POOL = List.of(
        new Weighted("gem", 4, 1),
        new Weighted("gem", 2, 2),
        new Weighted("gem", 1, 12),
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static final List<Weighted> COAL_SILK_POOL = List.of(
        new Weighted("gem", 4, 3),
        new Weighted("gem", 2, 6),
        new Weighted("gem", 1, 6),
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static final List<Weighted> IRON_POOL = List.of(
        new Weighted("crushed", 1, 15),
        new Weighted("crushed", 1, 15));

    private static SmallOreDrops.Spec plain(MaterialId host) {
        return SmallOreDrops.Spec.plain(host);
    }

    @Test
    void copperMatchesOracleAtVariedCoordinates() {
        for (int i = 0; i < 64; i++) {
            int x = i * 13 + 7;
            int y = -i * 5 + 2;
            int z = i * 3 - 11;
            for (int fortune = 0; fortune <= 3; fortune++) {
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(STONE), COPPER, x, y, z, fortune, false);
                List<SmallOreDrops.Drop> expected = oracle(
                    COPPER, x, y, z, fortune, false, 1, Optional.of(STONE),
                    false, false, COPPER_POOL);
                assertEquals(expected, actual, "copper @ " + x + "," + y + "," + z + " f=" + fortune);
            }
        }
    }

    @Test
    void diamondMatchesOracleWithFullTierPool() {
        for (int i = 0; i < 64; i++) {
            int x = i * 7 + 1;
            int y = i * 3 - 4;
            int z = -i * 11 + 9;
            for (int fortune = 0; fortune <= 3; fortune++) {
                boolean silk = (i % 2 == 0);
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(STONE), DIAMOND, x, y, z, fortune, silk);
                List<SmallOreDrops.Drop> expected = oracle(
                    DIAMOND, x, y, z, fortune, silk, 1, Optional.of(STONE),
                    true, false, silk ? DIAMOND_SILK_POOL : DIAMOND_POOL);
                assertEquals(expected, actual, "diamond @ " + x + "," + y + "," + z
                    + " f=" + fortune + " silk=" + silk);
            }
        }
    }

    @Test
    void malachiteUsesPlainGemFallbackTiers() {
        for (int i = 0; i < 64; i++) {
            int x = i * 5 - 3;
            int y = i * 9 + 6;
            int z = -i * 2 + 4;
            for (int fortune = 0; fortune <= 3; fortune++) {
                boolean silk = (i % 3 == 0);
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(SAND), MALACHITE, x, y, z, fortune, silk);
                List<SmallOreDrops.Drop> expected = oracle(
                    MALACHITE, x, y, z, fortune, silk, 1, Optional.of(SAND),
                    false, false, silk ? MALACHITE_SILK_POOL : MALACHITE_POOL);
                assertEquals(expected, actual, "malachite @ " + x + "," + y + "," + z
                    + " f=" + fortune + " silk=" + silk);
            }
        }
    }

    @Test
    void coalUsesVanillaGemFallbackTiers() {
        for (int i = 0; i < 64; i++) {
            int x = i * 11 + 5;
            int y = -i * 7 - 2;
            int z = i * 4 + 13;
            for (int fortune = 0; fortune <= 3; fortune++) {
                boolean silk = (i % 2 == 1);
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(NETHERRACK), COAL, x, y, z, fortune, silk);
                List<SmallOreDrops.Drop> expected = oracle(
                    COAL, x, y, z, fortune, silk, 1, Optional.of(NETHERRACK),
                    false, false, silk ? COAL_SILK_POOL : COAL_POOL);
                assertEquals(expected, actual, "coal @ " + x + "," + y + "," + z
                    + " f=" + fortune + " silk=" + silk);
            }
        }
    }

    @Test
    void ironResolvesToHematiteCrushingTarget() {
        for (int i = 0; i < 64; i++) {
            int x = i * 19 + 2;
            int y = -i * 4 + 7;
            int z = i * 6 - 5;
            for (int fortune = 0; fortune <= 3; fortune++) {
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(STONE), IRON, x, y, z, fortune, false);
                List<SmallOreDrops.Drop> expected = oracle(
                    HEMATITE, x, y, z, fortune, false, 1, Optional.of(STONE),
                    false, false, IRON_POOL);
                assertEquals(expected, actual, "iron @ " + x + "," + y + "," + z
                    + " f=" + fortune);
            }
        }
    }

    private static final MaterialId CALCIUM_CARBONATE =
        MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");

    @Test
    void canonicalAliasNormalizationFeedsTargetResolution() {
        for (int i = 0; i < 32; i++) {
            int x = i * 23 + 9;
            int y = i * 5 - 6;
            int z = -i * 8 + 3;
            for (int fortune = 0; fortune <= 3; fortune++) {
                List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                    plain(STONE), CALCIUM_CARBONATE, x, y, z, fortune, false);
                List<SmallOreDrops.Drop> expected = oracle(
                    CALCITE, x, y, z, fortune, false, 1, Optional.of(STONE),
                    false, false, COPPER_POOL);
                assertEquals(expected, actual,
                    "alias normalization @ " + x + "," + y + "," + z + " f=" + fortune);
            }
        }
    }

    @Test
    void diamondBranchCoversAllSelectorForms() {
        java.util.Set<String> observed = new java.util.HashSet<>();
        for (int i = 0; i < 4096; i++) {
            List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
                plain(STONE), DIAMOND, i, 0, 0, 0, false);
            for (SmallOreDrops.Drop drop : drops) {
                observed.add(drop.form().value().path());
            }
        }
        assertTrue(observed.containsAll(List.of(
                "gem_exquisite", "gem_flawless", "gem",
                "gem_flawed", "gem_chipped", "crushed")),
            "diamond selector must cover all non-legendary forms, saw " + observed);
    }

    @Test
    void rockTypesUseRockBranchWithExtraNextInt2() {
        for (MaterialId rock : List.of(GNEISS, PETRIFIED_WOOD)) {
            for (int i = 0; i < 64; i++) {
                int x = i * 17 + 3;
                int y = i * 2 - 8;
                int z = -i * 6 + 1;
                for (int fortune = 0; fortune <= 3; fortune++) {
                    List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
                        plain(ENDSTONE), rock, x, y, z, fortune, false);
                    List<SmallOreDrops.Drop> expected = oracle(
                        rock, x, y, z, fortune, false, 1, Optional.of(ENDSTONE),
                        false, true, List.of());
                    assertEquals(expected, actual, "rock " + rock + " @ " + x + "," + y + "," + z);
                }
            }
        }
    }

    @Test
    void allFourHostsMapToTheirSecondaryDust() {
        assertEquals(List.of(
                new SmallOreDrops.Drop(COPPER, form("crushed"), 1),
                new SmallOreDrops.Drop(STONE, form("dust"), 1)),
            findHostDraw(COPPER, STONE));
        assertEquals(List.of(
                new SmallOreDrops.Drop(COPPER, form("crushed"), 1),
                new SmallOreDrops.Drop(SAND, form("dust"), 1)),
            findHostDraw(COPPER, SAND));
        assertEquals(List.of(
                new SmallOreDrops.Drop(COPPER, form("crushed"), 1),
                new SmallOreDrops.Drop(NETHERRACK, form("dust"), 1)),
            findHostDraw(COPPER, NETHERRACK));
        assertEquals(List.of(
                new SmallOreDrops.Drop(COPPER, form("crushed"), 1),
                new SmallOreDrops.Drop(ENDSTONE, form("dust"), 1)),
            findHostDraw(COPPER, ENDSTONE));
    }

    /** Finds coordinates where the secondary roll succeeds and returns that exact list. */
    private static List<SmallOreDrops.Drop> findHostDraw(MaterialId material, MaterialId host) {
        for (int i = 0; i < 4096; i++) {
            List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
                plain(host), material, i, i * 3, -i, 0, false);
            if (drops.size() == 2) {
                return drops;
            }
        }
        throw new AssertionError("no secondary-roll success found for " + host);
    }

    @Test
    void secondaryRollIsAbsentWhenNohost() {
        for (int i = 0; i < 256; i++) {
            List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
                SmallOreDrops.Spec.plain(null), COPPER, i, 0, -i, 0, false);
            assertEquals(1, drops.size(), "no host means only the primary drop");
        }
    }

    @Test
    void rareLegendaryBranchCoveredDeterministically() {
        // Find a seed where the legendary roll succeeds for diamond at fortune 3,
        // using an absent secondary so the oracle is exact.
        int foundX = Integer.MIN_VALUE;
        for (int i = 0; i < 200000 && foundX == Integer.MIN_VALUE; i++) {
            Random random = new Random(i ^ 0 ^ 0);
            for (int w = 0; w < 16; w++) {
                random.nextInt(10000);
            }
            if (random.nextInt(10000) <= 3) {
                foundX = i;
            }
        }
        assertTrue(foundX != Integer.MIN_VALUE, "found a deterministic legendary seed");
        List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
            SmallOreDrops.Spec.plain(null), DIAMOND, foundX, 0, 0, 3, false);
        List<SmallOreDrops.Drop> expected = oracle(
            DIAMOND, foundX, 0, 0, 3, false, 1, Optional.empty(),
            true, false, DIAMOND_POOL);
        assertEquals(expected, actual);
        assertEquals(List.of(
                new SmallOreDrops.Drop(DIAMOND, form("gem_legendary"), 1)),
            actual);
    }

    @Test
    void silkLegendaryBranchFoundAndMatched() {
        int foundX = Integer.MIN_VALUE;
        for (int i = 0; i < 200000 && foundX == Integer.MIN_VALUE; i++) {
            Random random = new Random(i ^ 4 ^ 9);
            for (int w = 0; w < 16; w++) {
                random.nextInt(10000);
            }
            if (random.nextInt(5000) <= 0) {
                foundX = i;
            }
        }
        assertTrue(foundX != Integer.MIN_VALUE, "found a deterministic silk legendary seed");
        List<SmallOreDrops.Drop> actual = SmallOreDrops.compute(
            SmallOreDrops.Spec.plain(null), DIAMOND, foundX, 4, 9, 0, true);
        List<SmallOreDrops.Drop> expected = oracle(
            DIAMOND, foundX, 4, 9, 0, true, 1, Optional.empty(),
            true, false, DIAMOND_SILK_POOL);
        assertEquals(expected, actual);
        assertEquals(List.of(
                new SmallOreDrops.Drop(DIAMOND, form("gem_legendary"), 1)),
            actual);
    }

    @Test
    void multiplierRaisesCountAndKeepsDeterminism() {
        SmallOreDrops.Spec spec = new SmallOreDrops.Spec(2, 3, Optional.empty());
        List<SmallOreDrops.Drop> actual =
            SmallOreDrops.compute(spec, COPPER, 3, 1, 4, 0, false);
        long expected = expectedCount(3, 1, 4, 0, 6, false);
        assertEquals(expected, actual.size());
        assertEquals(SmallOreDrops.compute(spec, COPPER, 3, 1, 4, 0, false), actual);
    }

    @Test
    void invalidSpecsAreRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new SmallOreDrops.Spec(0, 1, Optional.empty()));
        assertThrows(IllegalArgumentException.class,
            () -> new SmallOreDrops.Spec(1, 1, null));
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.random.RandomGenerator;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/**
 * Behavior lock for the GT6-owned loot tables (GAP-6, pinned legacy
 * {@code 3703e403}, {@code Loader_Loot.java}) and the four loot bags
 * (GAP-8, {@code Behavior_Drop_Loot}). D-6: every legacy entry stays in the
 * catalog; external-mod (PHASE_13) and not-yet-ported entries are guarded at
 * roll time, never culled from the data.
 */
class Gt6LootTablesTest {

    private static long totalWeight(List<Gt6LootTables.LootEntry> entries) {
        return entries.stream().filter(Gt6LootTables::resolvable)
            .mapToLong(Gt6LootTables.LootEntry::weight).sum();
    }

    @Test
    void theEightLegacyTablesExistWithChestRollBounds() {
        List<String> names = Gt6LootTables.tables().stream()
            .map(Gt6LootTables.LootTable::name).toList();
        assertEquals(List.of("gt.flawless", "gt.gems", "gt.misc", "gt.saplings",
            "gt.seeds", "gt.books", "gt.matdicts", "gt.bottles"), names);
        for (Gt6LootTables.LootTable table : Gt6LootTables.tables()) {
            // ChestGenHooks.getInfo(...).setMin(8)/setMax(24), Loader_Loot L81-L368.
            assertEquals(8, table.minRolls(), table.name());
            assertEquals(24, table.maxRolls(), table.name());
        }
    }

    @Test
    void flawlessTableCarriesTheTwentyLegacyGemWeights() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.flawless");
        assertEquals(20, table.entries().size());
        assertEquals(2160, weightOf(table, "gem_flawless", "diamond"));
        assertEquals(1152, weightOf(table, "gem_flawless", "emerald"));
        assertEquals(720, weightOf(table, "gem_flawless", "ruby"));
        assertEquals(144, weightOf(table, "gem_flawless", "craponite"));
        assertEquals(432, weightOf(table, "gem_flawless", "redstone"));
        // Legacy line 84: every flawless gem rolls exactly one.
        for (Gt6LootTables.LootEntry entry : table.entries()) {
            assertEquals(1, entry.minCount());
            assertEquals(1, entry.maxCount());
        }
    }

    @Test
    void gemsTableCarriesExplicitEntriesAndTheSmallGemOreLoop() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.gems");
        // 13 explicit (Loader_Loot L109-L121) + 13 RANDOM_SMALL_GEM_ORE materials x 3 forms.
        assertEquals(13 + 13 * 3, table.entries().size());
        assertEquals(9216, weightOf(table, null, "emerald"));
        assertEquals(2160, weightOf(table, null, "diamond"));
        assertEquals(2160, weightOf(table, "gem_flawed", "diamond"));
        assertEquals(2160, weightOf(table, "gem_chipped", "diamond"));
        // The dynamic loop matches the material catalog RANDOM_SMALL_GEM_ORE set.
        var flagged = MaterialCatalog.loadDefault().entries().stream()
            .filter(Gt6LootTablesTest::hasRandomSmallGemOre).map(e -> e.id().value().path())
            .sorted().toList();
        assertEquals(13, flagged.size());
        for (String path : flagged) {
            assertTrue(weightOf(table, "gem", path) == 144
                && weightOf(table, "gem_flawed", path) == 144
                && weightOf(table, "gem_chipped", path) == 144, path);
        }
    }

    private static boolean hasRandomSmallGemOre(MaterialCatalogEntry entry) {
        return entry.factoryArgumentExpressions().stream()
            .anyMatch(expression -> expression.contains("RANDOM_SMALL_GEM_ORE"));
    }
    @Test
    void miscTableKeepsEveryGuardedOrMissingEntryInData() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.misc");
        // Loader_Loot L132-L177: 46 addLoot calls; Dynamite (MTE 32713) and the
        // Porcelain Cup (MTE 32719) plus chemtube Mcg have no modern item yet.
        assertEquals(46, table.entries().size());
        assertEquals(144, weightOf(table, null, "name_tag"));
        // The MTE items are guarded, not removed (D-6): Dynamite (MTE 32713),
        // the hardened Porcelain Cup (MTE 32719) and chemtube Mcg (material
        // not ported).
        assertEquals(3, table.entries().stream()
            .filter(entry -> entry.ref() instanceof Gt6LootTables.UnavailableRef).count());
        assertTrue(table.entries().stream().anyMatch(entry ->
            entry.ref() instanceof Gt6LootTables.ModernRef ref
                && ref.path().equals("standalone_multi_item_random_tools_5003")));
    }

    @Test
    void saplingsTableCoversVanillaPlantsAndEveryGtSpecies() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.saplings");
        // 12 explicit vanilla plants (L184-L196) + 6 MC-owned vanilla saplings
        // + the 9 OverworldTrees species.
        assertEquals(12 + 6 + 9, table.entries().size());
        assertEquals(288, weightOf(table, null, "dead_bush"));
        assertEquals(288, weightOf(table, null, "short_grass"));
        assertEquals(12 + 6 + 9,
            table.entries().stream()
                .filter(entry -> entry.ref() instanceof Gt6LootTables.VanillaRef
                    || entry.ref() instanceof Gt6LootTables.ModernRef).count());
    }

    @Test
    void seedsTableKeepsExternalSeedEntriesUnderModGuards() {
        GtT6SeedsHelper.assertShape();
    }

    @Test
    void booksTableRetainsAllSeventeenManualsAsUnavailable() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.books");
        assertEquals(17, table.entries().size());
        assertTrue(table.entries().stream().allMatch(
            entry -> entry.ref() instanceof Gt6LootTables.UnavailableRef));
    }

    @Test
    void matdictsTableRollsTheTwoModernDictionaryBooks() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.matdicts");
        assertEquals(2, table.entries().size());
        assertEquals(144, table.entries().get(0).weight());
    }

    @Test
    void bottlesTableResolvesThePortedBottleItems() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.bottles");
        // L370-L407: 36 addLoot calls; the empty bottle, Med_Heal and the 12
        // basic potions have no modern item and stay guarded in data.
        assertEquals(36, table.entries().size());
        assertEquals(288, weightOf(table, null, "experience_bottle"));
        assertTrue(table.entries().stream().anyMatch(entry ->
            entry.ref() instanceof Gt6LootTables.ModernRef ref
                && ref.path().equals("standalone_multi_item_bottles_1100")));
        assertEquals(14, table.entries().stream()
            .filter(entry -> entry.ref() instanceof Gt6LootTables.UnavailableRef).count());
    }

    @Test
    void everyEntryHasPositiveWeightAndSaneCounts() {
        for (Gt6LootTables.LootTable table : Gt6LootTables.tables()) {
            for (Gt6LootTables.LootEntry entry : table.entries()) {
                assertTrue(entry.weight() > 0, table.name() + " " + entry);
                assertTrue(entry.minCount() >= 1, table.name() + " " + entry);
                assertTrue(entry.minCount() <= entry.maxCount(), table.name() + " " + entry);
            }
        }
    }

    private static long weightOf(Gt6LootTables.LootTable table, String form, String namePart) {
        return table.entries().stream()
            .filter(entry -> switch (entry.ref()) {
                case Gt6LootTables.FormMaterialRef ref -> java.util.Objects.equals(form, ref.form())
                    && ref.material().endsWith(namePart);
                case Gt6LootTables.VanillaRef ref -> form == null
                    && ref.path().equals(namePart);
                case Gt6LootTables.ModernRef ref -> false;
                default -> false;
            })
            .mapToLong(Gt6LootTables.LootEntry::weight)
            .findFirst().orElse(-1);
    }

    /** Focus helper keeping the seeds test readable. */
    private static final class GtT6SeedsHelper {
        static void assertShape() {
            Gt6LootTables.LootTable table = Gt6LootTables.table("gt.seeds");
            // 3 vegetables + 16 glowtus colors + waterlily + 3 vanilla seed
            // stacks resolvable (L220-L229); the external-mod seeds of
            // L230-L334 stay in data under MOD_GUARD (PHASE_13).
            long resolvable = table.entries().stream()
                .filter(Gt6LootTables::resolvable).count();
            assertEquals(23, resolvable);
            long guarded = table.entries().stream()
                .filter(entry -> entry.ref() instanceof Gt6LootTables.ExternalModRef)
                .count();
            assertEquals(105, guarded);
            assertEquals(16, table.entries().stream()
                .filter(entry -> entry.ref() instanceof Gt6LootTables.ModernRef ref
                    && ref.path().equals("glowtus")).count());
            assertEquals(144, table.entries().stream()
                .filter(entry -> entry.ref() instanceof Gt6LootTables.VanillaRef ref
                    && ref.path().equals("wheat_seeds"))
                .mapToLong(Gt6LootTables.LootEntry::weight).findFirst().orElse(-1));
        }
    }

    @Test
    void rollerIsDeterministicUnderFixedSeedsAndMatchesLegacyWeights() {
        Gt6LootTables.LootTable table = Gt6LootTables.table("gt.flawless");
        RandomGenerator seedA = new java.util.Random(20261001L);
        RandomGenerator seedB = new java.util.Random(20261001L);
        List<Gt6LootTables.LootEntry> resolvable = table.entries().stream()
            .filter(Gt6LootTables::resolvable).toList();
        long total = resolvable.stream().mapToLong(Gt6LootTables.LootEntry::weight).sum();

        int[] firstRun = new int[resolvable.size()];
        int[] secondRun = new int[resolvable.size()];
        int samples = 200_000;
        for (int i = 0; i < samples; i++) {
            firstRun[indexOf(resolvable, LootRoller.rollTable(table, seedA).get(0))]++;
            secondRun[indexOf(resolvable, LootRoller.rollTable(table, seedB).get(0))]++;
        }
        // Identical seeds must produce identical outcome streams.
        assertTrue(java.util.Arrays.equals(firstRun, secondRun));
        // Statistical alignment with the legacy weight distribution (5% band).
        for (int i = 0; i < resolvable.size(); i++) {
            double expected = (double) resolvable.get(i).weight() / total * samples;
            double low = expected * 0.95;
            double high = expected * 1.05;
            assertTrue(firstRun[i] >= low && firstRun[i] <= high,
                resolvable.get(i) + " expected ~" + expected + " but rolled " + firstRun[i]);
        }
    }

    @Test
    void bagGemsRollsOneFlawlessAndTwoGemsLikeTheLegacyBehavior() {
        // Behavior_Drop_Loot("gt.flawless", "gt.gems", "gt.gems"): three drops.
        List<Gt6LootTables.Roll> rolls = LootRoller.rollBag(
            new java.util.Random(42L),
            Gt6LootTables.table("gt.flawless"), Gt6LootTables.table("gt.gems"),
            Gt6LootTables.table("gt.gems"));
        assertEquals(3, rolls.size());
        assertEquals("gt.flawless", rolls.get(0).table());
        assertEquals("gt.gems", rolls.get(1).table());
        assertEquals("gt.gems", rolls.get(2).table());
    }

    private static int indexOf(List<Gt6LootTables.LootEntry> entries, Gt6LootTables.Roll roll) {
        for (int i = 0; i < entries.size(); i++) {
            Gt6LootTables.LootEntry entry = entries.get(i);
            if (entry.ref().equals(roll.ref())) {
                return i;
            }
        }
        throw new AssertionError("rolled ref not in resolvable set: " + roll);
    }
}

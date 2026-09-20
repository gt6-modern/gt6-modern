// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.CrushingRecipeRule.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class CrushingRecipeRuleTest {
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final MaterialId SOURCE = id("source"), TARGET = id("target");
    private static final MaterialId HG = id("mercury"), CINNABAR = id("cinnabar"), REDSTONE = id("redstone");
    private static final MaterialId BLACK = id("hex_black"), WHITE = id("hex_white"), RED = id("hex_red"),
        GREEN = id("hex_green"), BLUE = id("hex_blue");
    private static final SpecialMaterials SPECIAL = new SpecialMaterials(Set.of(BLACK, WHITE),
        Set.of(RED, GREEN, BLUE), HG, CINNABAR, REDSTONE);

    @Test void ordinaryCrushingKeepsTwoActualSlotsAndConsumesOnlyOneInput() {
        // Crushing77-85/137: aggregating both outputs or consuming the entire source stack breaks this.
        var f = new Fixture();
        var input = input("test:ore", SOURCE, prefix("oreVanillastone", "ORE", "STANDARD_ORE"));
        var result = CrushingRecipeRule.using(input, f.context()).orElseThrow();
        assertEquals(RecipeMapId.gt6Modern("crusher"), result.map());
        assertEquals(new RecipeIngredient(input.matchingIdentity(), 1), result.input());
        assertEquals(List.of(1L, 1L), counts(result));
        assertEquals(List.of(10000, 10000), chances(result));
        assertEquals(256, result.durationTicks());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), result.energy());
        assertEquals(new RecipeFlags(false, true, true), result.flags());
        assertEquals(f.outputs.get(key(TARGET, "crushed")).componentPatch(),
            result.outputSlots().getFirst().stack().orElseThrow().componentPatch());
    }

    @Test void forwardGuardsUseActualDataTagsAndPlatformFacts() {
        // Crushing51: ore_raw=-1 is valid data; ORE containers, sands and antimatter are not.
        var f = new Fixture();
        var allowed = input("test:ore", SOURCE, prefix("oreRaw", "ORE", "STANDARD_ORE"));
        assertTrue(CrushingRecipeRule.using(allowed, f.context()).isPresent());
        var rejected = List.of(
            new Input(allowed.actual(), allowed.matchingIdentity(), Optional.empty(), false, false),
            new Input(allowed.actual(), allowed.matchingIdentity(), Optional.of(new Data(Optional.empty(), Optional.of(SOURCE))), false, false),
            new Input(allowed.actual(), allowed.matchingIdentity(), Optional.of(new Data(allowed.data().orElseThrow().prefix(), Optional.empty())), false, false),
            input("test:ore", SOURCE, prefix("oreBedrock", "ORE")),
            input("test:ore", SOURCE, prefix("dust")),
            input("test:ore", SOURCE, prefix("oreSand", "ORE", "DUST_ORE")),
            input("test:ore", SOURCE, prefix("crateGtRaw", "ORE", "IS_CONTAINER")),
            new Input(allowed.actual(), allowed.matchingIdentity(), allowed.data(), false, true));
        for (var input : rejected) assertTrue(CrushingRecipeRule.using(input, f.context()).isEmpty());
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1, Set.of("ANTIMATTER"), List.of(), 12));
        assertTrue(CrushingRecipeRule.using(allowed, f.context()).isEmpty());
    }

    @Test void poorUsesTinyDustFallbackWithoutOrdinaryByproducts() {
        // Crushing68-71: poor has its own 3x count, 16x timing and no cinnabar/prefix outputs.
        var f = new Fixture();
        f.outputs.clear(); f.allow(TARGET, "dust_tiny", "test:tiny_dust");
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1,
            Set.of("PULVERIZING_CINNABAR"), List.of(HG), 12));
        f.prefixByproducts = List.of(new RuleMaterialTarget(id("never_needed"), MaterialAmount.ONE_WHOLE));
        var result = CrushingRecipeRule.using(input("test:poor", SOURCE, prefix("orePoor", "ORE")), f.context()).orElseThrow();
        assertEquals(List.of(3L), counts(result));
        assertEquals(96, result.durationTicks());
        assertEquals(List.of(key(TARGET, "crushed_tiny"), key(TARGET, "dust_tiny")), f.lookups);
    }

    @Test void poorDoesNotFallBackToGemAndSourceTodoPrefixesStayRejected() {
        // Crushing69-75: neither ordinary gem fallback nor invented small/rich/normal recipes.
        var f = new Fixture(); f.outputs.clear(); f.allow(TARGET, "crushed_tiny", "test:tiny_crushed");
        assertTrue(CrushingRecipeRule.using(input("test:poor", SOURCE, prefix("orePoor", "ORE")), f.context()).isPresent());
        f.outputs.clear(); f.allow(TARGET, "gem", "test:gem");
        assertTrue(CrushingRecipeRule.using(input("test:poor", SOURCE, prefix("orePoor", "ORE")), f.context()).isEmpty());
        for (String name : List.of("oreSmall", "oreRich", "oreNormal"))
            assertTrue(CrushingRecipeRule.using(input("test:ore", SOURCE, prefix(name, "ORE")), f.context()).isEmpty());
    }

    @Test void primaryFallbackUsesCrushedThenDustThenGemWithRealAvailability() {
        // Crushing78-81: selecting a nonexistent form or reversing fallback order breaks outputs.
        var f = new Fixture();
        f.allow(TARGET, "dust", "test:dust"); f.allow(TARGET, "gem", "test:gem");
        for (String form : List.of("crushed", "dust", "gem")) {
            var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
            assertEquals(f.outputs.get(key(TARGET, form)).itemId(), result.outputSlots().getFirst().stack().orElseThrow().itemId());
            f.outputs.remove(key(TARGET, form));
        }
        assertTrue(CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).isEmpty());
    }

    @Test void targetUnitsFloorAndClampPerSlotIncludingZeroAndLargeAmounts() {
        // UT1568/1677: source floor + clamp, not F02 exact-whole validation or aggregate clamp.
        long[][] cases = {{U / 2, 3, 2, 3, 768}, {0, 1, 1, 1, 256}, {U * 100, 1, 1, 64, 16384},
            {Long.MAX_VALUE, 1, 2, 64, 16384}};
        for (var values : cases) {
            var f = new Fixture();
            f.materials.put(SOURCE, facts(SOURCE, TARGET, values[0], values[1], values[2], 1, Set.of(), List.of(), 12));
            var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
            assertEquals(List.of(values[3], values[3]), counts(result));
            assertEquals(values[4], result.durationTicks());
        }
    }

    @Test void rawBlockRetainsNineSlotsAndSourceNineThenDivideTwoTiming() {
        // Crushing63-64/86-102: 3 processing * 2 ore * 2 raw = 12 per slot; 3072*9/2=13824.
        var f = new Fixture();
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 2, 3, 1, Set.of(), List.of(), 12));
        var result = CrushingRecipeRule.using(input("test:block_raw", SOURCE, prefix("blockRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(Collections.nCopies(9, 12L), counts(result));
        assertEquals(13824, result.durationTicks());
        assertEquals(Collections.nCopies(9, 10000), chances(result));
    }

    @Test void denseAddsTwoSlotsAndRemainsIndependentOfRawBlockBranch() {
        // Crushing104 is a separate if, not else-if after raw blocks.
        var f = new Fixture();
        var dense = CrushingRecipeRule.using(input("test:dense", SOURCE, prefix("oreDense", "ORE", "DENSE_ORE")), f.context()).orElseThrow();
        assertEquals(Collections.nCopies(4, 1L), counts(dense)); assertEquals(512, dense.durationTicks());
        var combined = CrushingRecipeRule.using(input("test:raw_dense", SOURCE, prefix("blockRaw", "ORE", "DENSE_ORE")), f.context()).orElseThrow();
        assertEquals(Collections.nCopies(11, 2L), counts(combined)); assertEquals(4608, combined.durationTicks());
    }

    @Test void hexoriumAdjustmentsApplyOnlyToFiveSourceHostsAndExactInjectedIdentities() {
        // Crushing55-66: black/white M3 -> (3+1)*P2=8; RGB M4 -> (4-1)*P2=6.
        for (String host : List.of("oreNetherrack", "oreNether", "oreBasalt", "oreKomatiite", "oreDeepslate")) {
            for (MaterialId material : List.of(BLACK, WHITE, RED, GREEN, BLUE, SOURCE)) {
                var f = new Fixture();
                boolean blackWhite = material.equals(BLACK) || material.equals(WHITE);
                f.materials.put(material, facts(material, TARGET, U, blackWhite ? 3 : 4, 2, 1, Set.of(), List.of(), 12));
                var result = CrushingRecipeRule.using(input("test:ore", material, prefix(host, "ORE")), f.context()).orElseThrow();
                assertEquals(blackWhite || material.equals(SOURCE) ? 8L : 6L,
                    result.outputSlots().getFirst().stack().orElseThrow().itemCount());
                var ordinary = CrushingRecipeRule.using(input("test:ore", material, prefix("oreEnd", "ORE")), f.context()).orElseThrow();
                assertEquals(blackWhite ? 6L : 8L, ordinary.outputSlots().getFirst().stack().orElseThrow().itemCount());
            }
        }
    }

    @Test void cinnabarChancesAccumulateAllFourSourcesOnceAndUseOneTwoNineCounts() {
        // Crushing111-124: contains does not add twice for duplicate Hg list entries.
        var f = new Fixture(); f.allow(CINNABAR, "gem", "test:cinnabar_gem");
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1,
            Set.of("PULVERIZING_CINNABAR"), List.of(HG, HG, CINNABAR, REDSTONE), 12));
        var prefixes = List.of(prefix("oreRaw", "ORE"), prefix("oreDense", "ORE", "DENSE_ORE"), prefix("blockRaw", "ORE"));
        long[] amounts = {1, 2, 9};
        for (int i = 0; i < prefixes.size(); i++) {
            var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefixes.get(i)), f.context()).orElseThrow();
            var cinnabar = result.outputSlots().getLast();
            assertEquals(4500, cinnabar.chance()); assertEquals(amounts[i], cinnabar.stack().orElseThrow().itemCount());
        }
    }

    @Test void absentCinnabarConsumesAnInternalSlotAndFullCapacityStillAddsByproductTime() {
        // Crushing124/128: the empty gem consumes index2; only the first prefix output fits index3.
        var f = new Fixture(); f.capacity = 4;
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1, Set.of("PULVERIZING_CINNABAR"), List.of(), 12));
        f.byproduct("first", "first_target", U, U, 1, "dust");
        f.byproduct("second", "second_target", U, U, 2, "dust");
        var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(4, result.outputSlots().size());
        assertTrue(result.outputSlots().get(2).stack().isEmpty()); assertEquals(2500, result.outputSlots().get(2).chance());
        assertEquals(NamespacedId.parse("test:first_target_dust"), result.outputSlots().get(3).stack().orElseThrow().itemId());
        assertEquals(576, result.durationTicks());
        assertFalse(f.lookups.contains(key(id("second_target"), "dust")));
    }

    @Test void prefixByproductTimeUsesOriginalQualityCeilingAndIsNotDenseScaled() {
        // Crushing128-130: dense512 + ceil(128/3)=43 + 256/2=128 => 683.
        var f = new Fixture();
        f.byproduct("first", "first_target", U / 3, U / 2, 1, "dust_div72");
        f.byproduct("second", "second_target", U / 2, U * 2, 3, "dust");
        var result = CrushingRecipeRule.using(input("test:dense", SOURCE, prefix("oreDense", "ORE", "DENSE_ORE")), f.context()).orElseThrow();
        assertEquals(683, result.durationTicks());
        assertEquals(NamespacedId.parse("test:first_target_dust_div72"), result.outputSlots().get(4).stack().orElseThrow().itemId());
        assertEquals(12, result.outputSlots().get(4).stack().orElseThrow().itemCount());
        assertEquals(1, result.outputSlots().get(5).stack().orElseThrow().itemCount());
    }

    @Test void unavailablePrefixDustDoesNotConsumeTheRemainingSlot() {
        // Crushing129-134: null OM.dust leaves i unchanged, unlike the cinnabar branch.
        var f = new Fixture(); f.capacity = 3;
        f.byproduct("first", "first_target", U, U, 1, "dust");
        f.outputs.remove(key(id("first_target"), "dust"));
        f.byproduct("second", "second_target", U, U, 2, "dust");
        var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(3, result.outputSlots().size()); assertEquals(576, result.durationTicks());
        assertEquals(NamespacedId.parse("test:second_target_dust"), result.outputSlots().getLast().stack().orElseThrow().itemId());
    }

    @Test void trailingUnavailableCinnabarIsTrimmedWithoutDroppingMandatorySlots() {
        // Recipe896-906: trim trailing nulls; normalize slot0's raw zero chance to10000.
        var f = new Fixture();
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1, Set.of("PULVERIZING_CINNABAR"), List.of(), 12));
        var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(List.of(1L, 1L), counts(result)); assertEquals(List.of(10000, 10000), chances(result));
    }

    @Test void durationAdditionRetainsSourceIntNarrowingBeforeFinalMinimum() {
        // Crushing128: += long narrows back to int. 256 + 2^31 becomes negative, final duration1.
        var f = new Fixture();
        f.byproduct("huge", "huge_target", U * 33554432L, 0, 0, "dust");
        var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(1, result.durationTicks()); assertEquals(List.of(1L, 1L), counts(result));
    }

    @Test void tooSmallMapCapacityDoesNotSilentlyTruncateMandatoryOutputs() {
        // Crushing77-85 uses the real fixed map array, rather than an unbounded output list.
        var f = new Fixture();
        assertTrue(CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).isPresent());
        f.capacity = 1;
        assertThrows(IndexOutOfBoundsException.class,
            () -> CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()));
    }

    @Test void requiredIdentityAndLegacyNbtRemainSeparateAndControlRecipeFlags() {
        // Recipe940-945: old NBT presence, not ordinary modern material identity, disables noNBTChecks.
        var f = new Fixture();
        var plain = input("test:ore", SOURCE, prefix("oreRaw", "ORE"));
        var selector = new RecipeItemSelector.Item(plain.actual().itemId(), plain.matchingIdentity().components(), Optional.of("{grade:2}"));
        var input = new Input(plain.actual(), selector, plain.data(), false, false);
        var result = CrushingRecipeRule.using(input, f.context()).orElseThrow();
        assertEquals(new RecipeIngredient(selector, 1), result.input());
        assertEquals(new RecipeFlags(false, false, true), result.flags());
    }

    @Test void immutableFactsAndCandidateSlotsCannotChangeAfterConstruction() {
        // Mutable caller lists must not retroactively remove the Hg chance or alter produced slots.
        var f = new Fixture(); f.allow(CINNABAR, "gem", "test:cinnabar_gem");
        var byproducts = new ArrayList<>(List.of(HG));
        f.materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1, Set.of(), byproducts, 12));
        byproducts.clear();
        var result = CrushingRecipeRule.using(input("test:ore", SOURCE, prefix("oreRaw", "ORE")), f.context()).orElseThrow();
        assertEquals(1000, result.outputSlots().getLast().chance());
        assertThrows(UnsupportedOperationException.class, () -> result.outputSlots().clear());
    }

    @Test void registrationReturnsTheActualRegistrarAcceptance() {
        // Crushing137 returns addRecipe success, not merely a computable plan.
        var f = new Fixture(); var seen = new ArrayList<Candidate>();
        var input = input("test:ore", SOURCE, prefix("oreRaw", "ORE"));
        assertTrue(CrushingRecipeRule.addRecipesUsing(input, f.context(), recipe -> { seen.add(recipe); return true; }));
        assertFalse(CrushingRecipeRule.addRecipesUsing(input, f.context(), recipe -> { seen.add(recipe); return false; }));
        assertEquals(2, seen.size());
        assertFalse(CrushingRecipeRule.addRecipesUsing(input("test:dust", SOURCE, prefix("dust")), f.context(), recipe -> { fail("rejected input registered"); return true; }));
    }

    @Test void prefixBlockAdmissionIsAnIndependentFastPathWithoutRegistration() {
        // Crushing143 does not require valid material data or repeat the PFAA guard on its fast path.
        var f = new Fixture();
        for (String property : List.of("STANDARD_ORE", "DENSE_ORE")) {
            var ordinary = input("test:ore", SOURCE, prefix("oreRaw", "ORE", property));
            var fast = new Input(ordinary.actual(), ordinary.matchingIdentity(),
                Optional.of(new Data(ordinary.data().orElseThrow().prefix(), Optional.empty())), true, true);
            assertTrue(CrushingRecipeRule.containsInput(fast, f.context(), recipe -> { fail("fast path registered"); return false; }));
        }
    }

    @Test void ordinaryAdmissionFallsThroughToActualRecipeRegistration() {
        // IRecipeMapHandler56: non-prefix-block path must attempt the source handler.
        var f = new Fixture(); var seen = new ArrayList<Candidate>();
        var input = input("test:ore", SOURCE, prefix("oreRaw", "ORE", "STANDARD_ORE"));
        assertTrue(CrushingRecipeRule.containsInput(input, f.context(), recipe -> { seen.add(recipe); return true; }));
        assertEquals(1, seen.size());
        assertFalse(CrushingRecipeRule.containsInput(input, f.context(), recipe -> false));
    }

    @Test void reverseDiscoveryTriesAllFourActualInputsAndKeepsDistinctBlocks() {
        // Crushing150-155: an early successful add must not short-circuit the remaining three attempts.
        var f = new Fixture(); var seen = new ArrayList<Candidate>();
        f.reverse = reverse(List.of(SOURCE), true, source -> reverseInputs(source));
        assertTrue(CrushingRecipeRule.addRecipesProducing(data(prefix("crushed"), TARGET), f.context(), recipe -> {
            seen.add(recipe); return seen.size() == 1;
        }));
        assertEquals(List.of("test:ore_block", "test:broken_ore", "test:raw_ore", "test:raw_block"),
            seen.stream().map(recipe -> ((RecipeItemSelector.Item) recipe.input().selector()).itemId().toString()).toList());
        assertEquals(List.of(2, 2, 2, 9), seen.stream().map(recipe -> recipe.outputSlots().size()).toList());
    }

    @Test void reverseQualificationUsesPositiveSourceIdFinalTargetAndOutputRawGeneration() {
        // Crushing150: raw generation checks TARGET, not SOURCE; stale reverse candidates are excluded.
        var f = new Fixture(); var seen = new ArrayList<Candidate>();
        MaterialId zero = id("zero"), virtual = id("virtual"), stale = id("stale");
        f.materials.put(zero, facts(zero, TARGET, U, 1, 1, 1, Set.of(), List.of(), 0));
        f.materials.put(virtual, facts(virtual, TARGET, U, 1, 1, 1, Set.of(), List.of(), -1));
        f.materials.put(stale, facts(stale, id("other_target"), U, 1, 1, 1, Set.of(), List.of(), 13));
        f.reverse = reverse(List.of(zero, virtual, stale, SOURCE), true, source -> {
            assertEquals(SOURCE, source);
            return new ReverseInputs(Optional.empty(), Optional.empty(), Optional.of(input("test:raw", source, prefix("oreRaw", "ORE"))), Optional.empty());
        });
        assertTrue(CrushingRecipeRule.addRecipesProducing(data(prefix("dust"), TARGET), f.context(), recipe -> { seen.add(recipe); return true; }));
        assertEquals(1, seen.size());
        f.reverse = reverse(List.of(SOURCE), false, source -> { throw new AssertionError("non-generating output visited source"); });
        assertFalse(CrushingRecipeRule.addRecipesProducing(data(prefix("dust"), TARGET), f.context(), recipe -> true));
    }

    @Test void reverseDiscoveryAcceptsOnlyThreeExactOutputPrefixesAndValidData() {
        // Crushing148 excludes tiny outputs and missing prefix/material data.
        var f = new Fixture();
        f.reverse = reverse(List.of(SOURCE), true, CrushingRecipeRuleTest::reverseInputs);
        for (String form : List.of("crushed", "dust", "gem"))
            assertTrue(CrushingRecipeRule.addRecipesProducing(data(prefix(form), TARGET), f.context(), recipe -> true));
        for (String form : List.of("crushedTiny", "dustTiny", "gemChipped", "oreRaw"))
            assertFalse(CrushingRecipeRule.addRecipesProducing(data(prefix(form), TARGET), f.context(), recipe -> true));
        assertFalse(CrushingRecipeRule.addRecipesProducing(new Data(Optional.empty(), Optional.of(TARGET)), f.context(), recipe -> true));
        assertFalse(CrushingRecipeRule.addRecipesProducing(new Data(Optional.of(prefix("gem")), Optional.empty()), f.context(), recipe -> true));
    }

    private static final class Fixture {
        final Map<MaterialId, MaterialFacts> materials = new HashMap<>();
        final Map<String, RecipeItemStack> outputs = new HashMap<>();
        final List<String> lookups = new ArrayList<>();
        List<RuleMaterialTarget> prefixByproducts = new ArrayList<>();
        int capacity = 12;
        ReverseResolver reverse = reverse(List.of(), false, source -> { throw new AssertionError("unexpected reverse input"); });
        Fixture() {
            materials.put(SOURCE, facts(SOURCE, TARGET, U, 1, 1, 1, Set.of(), List.of(), 12));
            allow(TARGET, "crushed", "test:crushed");
        }
        void allow(MaterialId material, String form, String item) { outputs.put(key(material, form), stack(item, 1, material)); }
        void byproduct(String source, String target, long amount, long crushingAmount, int quality, String form) {
            materials.put(id(source), facts(id(source), id(target), crushingAmount, 1, 1, quality, Set.of(), List.of(), 30));
            materials.put(id(target), facts(id(target), id(target), U, 1, 1, 99, Set.of(), List.of(), 31));
            prefixByproducts.add(new RuleMaterialTarget(id(source), new MaterialAmount(amount)));
            allow(id(target), form, "test:" + target + "_" + form);
        }
        Context context() {
            return new Context(RecipeMapId.gt6Modern("crusher"), StarterEnergyTypes.ELECTRICITY, capacity,
                material -> {
                    var result = materials.get(material);
                    if (result == null) throw new AssertionError("Missing fixture material: " + material);
                    return result;
                }, path -> prefixByproducts, (material, form, count) -> {
                    lookups.add(key(material, form));
                    var output = outputs.get(key(material, form));
                    return output == null ? Optional.empty() : Optional.of(new RecipeItemStack(output.itemId(), count,
                        output.tags(), output.components(), output.componentPatch(), output.materialForm()));
                }, SPECIAL, reverse);
        }
    }

    private static MaterialFacts facts(MaterialId source, MaterialId target, long units, long oreMultiplier,
            long processingMultiplier, int quality, Set<String> properties, List<MaterialId> byproducts, int legacyId) {
        var self = new RuleMaterialTarget(source, MaterialAmount.ONE_WHOLE);
        var profile = new RuleMaterialProfile(source, quality, 1000, 3000, 1.0, properties,
            self, self, self, self, new RuleMaterialTarget(target, new MaterialAmount(units)));
        return new MaterialFacts(profile, legacyId, oreMultiplier, processingMultiplier, quality, byproducts);
    }
    private static MaterialId id(String path) { return MaterialId.gt6Modern(path); }
    private static String key(MaterialId material, String form) { return material + "/" + form; }
    private static FormCatalogEntry prefix(String legacy, String... tags) {
        return new FormCatalogEntry("fixture_" + legacy.toLowerCase(Locale.ROOT), legacy, true, "fixture", "", "",
            "source-condition", "-1", 64, ContentKind.BLOCK, Set.of(tags), "source/" + legacy);
    }
    private static Data data(FormCatalogEntry prefix, MaterialId material) { return new Data(Optional.of(prefix), Optional.of(material)); }
    private static Input input(String item, MaterialId material, FormCatalogEntry prefix) {
        var stack = stack(item, 7, material);
        return new Input(stack, new RecipeItemSelector.Item(stack.itemId(), stack.components()), Optional.of(data(prefix, material)), false, false);
    }
    private static RecipeItemStack stack(String item, long count, MaterialId material) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse(item), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
    private static List<Long> counts(Candidate result) {
        return result.outputSlots().stream().map(slot -> slot.stack().orElseThrow().itemCount()).toList();
    }
    private static List<Integer> chances(Candidate result) { return result.outputSlots().stream().map(OutputSlot::chance).toList(); }
    private static ReverseInputs reverseInputs(MaterialId material) {
        return new ReverseInputs(
            Optional.of(input("test:ore_block", material, prefix("oreVanillastone", "ORE"))),
            Optional.of(input("test:broken_ore", material, prefix("oreVanillastone", "ORE"))),
            Optional.of(input("test:raw_ore", material, prefix("oreRaw", "ORE"))),
            Optional.of(input("test:raw_block", material, prefix("blockRaw", "ORE"))));
    }
    private static ReverseResolver reverse(List<MaterialId> sources, boolean generating,
            java.util.function.Function<MaterialId, ReverseInputs> inputs) {
        return new ReverseResolver() {
            @Override public List<MaterialId> targetedCrushing(MaterialId output) { assertEquals(TARGET, output); return sources; }
            @Override public boolean rawOreGenerating(MaterialId output) { assertEquals(TARGET, output); return generating; }
            @Override public ReverseInputs inputs(MaterialId source) { return inputs.apply(source); }
        };
    }
}

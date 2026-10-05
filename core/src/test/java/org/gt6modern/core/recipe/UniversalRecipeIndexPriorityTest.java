// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class UniversalRecipeIndexPriorityTest {
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("freezer");
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId ICE = FluidId.parse("gt6modern:ice");
    private static final EnergyTypeId CRYO = StarterEnergyTypes.CRYO;
    private static final EnergyTypeId HEAT = StarterEnergyTypes.HEAT;

    /** The four real public lookup entrypoints. machine/manual take no energy family:
     *  the caller admits the family, so they behave as if family-matching always succeeds. */
    private enum Entrypoint {
        MATCHED, MACHINE_DRIVEN, DEFAULT_SELECTOR, MANUAL;

        Optional<UniversalRecipeMatch> lookup(UniversalRecipeIndex index, EnergyTypeId family,
                int selector, List<RecipeItemStack> items, List<FluidVolume> fluids, long rate) {
            return switch (this) {
                case MATCHED -> index.find(MAP, selector, items, fluids, family, rate);
                case MACHINE_DRIVEN -> index.findMachineDriven(MAP, selector, items, fluids, rate);
                case DEFAULT_SELECTOR -> index.find(MAP, items, fluids, family, rate);
                case MANUAL -> index.findManual(MAP, items, fluids, rate);
            };
        }

        boolean familyAware() {
            return this == MATCHED || this == DEFAULT_SELECTOR;
        }
    }

    private static UniversalProcessingRecipe recipe(String id, List<RecipeIngredient> inputs,
            List<RecipeItemStack> itemOutputs, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, long duration, EnergyRequirement energy,
            int selector) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(id), MAP, inputs, itemOutputs,
            null, fluidInputs, fluidOutputs, duration, energy, 0,
            RecipeFlags.LEGACY_DEFAULTS, selector);
    }

    private static EnergyRequirement cryo(long rate) {
        return new EnergyRequirement(CRYO, rate);
    }

    private static EnergyRequirement heat(long rate) {
        return new EnergyRequirement(HEAT, rate);
    }

    private static RecipeIngredient item(String id) {
        return new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse(id), Map.of()), 1);
    }

    private static RecipeIngredient zeroCountItem(String id) {
        return new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse(id), Map.of()), 0);
    }

    private static RecipeIngredient emptySlot() {
        return new RecipeIngredient(new RecipeItemSelector.EmptySlot(), 0);
    }

    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static final RecipeItemStack LOG = stack("minecraft:oak_log");
    private static final RecipeItemStack GRAVEL = stack("minecraft:gravel");
    private static final RecipeItemStack FROZEN_LOG = stack("gt6modern:log_frozen");
    private static final RecipeItemStack SNOWBALL = stack("minecraft:snowball");

    private static List<FluidVolume> water(long amount) {
        return List.of(new FluidVolume(WATER, amount));
    }

    private static List<FluidVolume> ice(long amount) {
        return List.of(new FluidVolume(ICE, amount));
    }

    // Item-bearing "log" recipe: real item input, fluid input, item output (no fluid output).
    private static UniversalProcessingRecipe logRecipe(String id, int selector, EnergyRequirement energy) {
        return recipe(id, List.of(item("minecraft:oak_log")), List.of(FROZEN_LOG),
            water(1000), List.of(), 16, energy, selector);
    }

    // Itemless fluid-only "ice" recipe: no item input, fluid in and out.
    private static UniversalProcessingRecipe iceRecipe(String id, int selector, EnergyRequirement energy) {
        return recipe(id, List.of(), List.of(), water(250), ice(250), 16, energy, selector);
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void itemBearingBeatsItemlessAtLowerIdAcrossAllEntrypoints(Entrypoint entrypoint) {
        var itemlessLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemBearingHigh = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemlessLow, itemBearingHigh));
        var match = entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(1000), 16)
            .orElseThrow();
        assertEquals(itemBearingHigh.id(), match.recipe().id());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void irrelevantItemFallsBackToFluidRouteWithSufficientWater(Entrypoint entrypoint) {
        var itemlessLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemBearingHigh = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemlessLow, itemBearingHigh));
        // GRAVEL satisfies no item input; 1000 mB water is sufficient for BOTH routes, so
        // only the item-absence/irrelevance decides the fallback here.
        assertEquals(itemlessLow.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(GRAVEL), water(1000), 16)
                .orElseThrow().recipe().id());
        // No item at all: the item-bearing recipe cannot match, fluid route still can.
        assertEquals(itemlessLow.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(), water(1000), 16).orElseThrow()
                .recipe().id());
    }

    @Test
    void missingRequiredItemWithOnlyItemCandidateYieldsNoMatch() {
        var itemBearing = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemBearing));
        assertTrue(index.find(MAP, 0, List.of(GRAVEL), water(1000), CRYO, 16).isEmpty());
        assertTrue(index.find(MAP, 0, List.of(), water(1000), CRYO, 16).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void insufficientWaterForHigherCandidateFallsBack(Entrypoint entrypoint) {
        var itemlessLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemBearingHigh = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemlessLow, itemBearingHigh));
        // Enough item for the higher recipe, but only 250 mB water so it cannot match.
        assertEquals(itemlessLow.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(250), 16).orElseThrow()
                .recipe().id());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void insufficientWaterRejectsEveryCandidate(Entrypoint entrypoint) {
        var itemlessLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemBearingHigh = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemlessLow, itemBearingHigh));
        assertTrue(entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(249), 16).isEmpty());
        assertTrue(entrypoint.lookup(index, CRYO, 0, List.of(LOG), List.of(), 16).isEmpty());
    }

    @Test
    void selectorMismatchExcludesCandidatesFromSelectorAwareLookups() {
        // High item recipe is selector 1; low fluid recipe is selector 0.
        var itemlessLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemBearingHigh = logRecipe("oredict/wood/189/freezer/log", 1, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemlessLow, itemBearingHigh));
        // Selector-aware APIs requested selector 0 must select the fallback fluid recipe.
        assertEquals(itemlessLow.id(),
            index.find(MAP, 0, List.of(LOG), water(1000), CRYO, 16).orElseThrow()
                .recipe().id());
        assertEquals(itemlessLow.id(),
            index.findMachineDriven(MAP, 0, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
        // Selector-1 request finds the item recipe in the selector-aware APIs.
        assertEquals(itemBearingHigh.id(),
            index.find(MAP, 1, List.of(LOG), water(1000), CRYO, 16).orElseThrow()
                .recipe().id());
        assertEquals(itemBearingHigh.id(),
            index.findMachineDriven(MAP, 1, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
        // Default/manual APIs always behave as selector 0 and select the fluid recipe.
        assertEquals(itemlessLow.id(),
            index.find(MAP, List.of(LOG), water(1000), CRYO, 16).orElseThrow()
                .recipe().id());
        assertEquals(itemlessLow.id(),
            index.findManual(MAP, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
    }

    @Test
    void selectorOneFluidRouteIsReachableThroughSelectorAwareApisOnly() {
        var selectorOne = recipe("f04/vanilla_fixed/source_0663/freezer/water", List.of(),
            List.of(SNOWBALL), water(250), List.of(), 16, cryo(16), 1);
        var index = new UniversalRecipeIndex(List.of(selectorOne));
        assertEquals(selectorOne.id(),
            index.find(MAP, 1, List.of(), water(250), CRYO, 16).orElseThrow()
                .recipe().id());
        assertEquals(selectorOne.id(),
            index.findMachineDriven(MAP, 1, List.of(), water(250), 16).orElseThrow()
                .recipe().id());
        // Selector-0 default/manual APIs cannot see the selector-1 recipe.
        assertTrue(index.find(MAP, List.of(), water(250), CRYO, 16).isEmpty());
        assertTrue(index.findManual(MAP, List.of(), water(250), 16).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void insufficientRateFallsBackAndZeroRateIsInformational(Entrypoint entrypoint) {
        var cheap = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(8));
        var expensive = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(cheap, expensive));
        assertEquals(cheap.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(1000), 8).orElseThrow()
                .recipe().id());
        assertTrue(entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(1000), 7).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void zeroRateCandidateIgnoresRequestedFamily(Entrypoint entrypoint) {
        // CRYO-required but zero-rate: consumes no machine energy, so its family is
        // informational and the recipe matches regardless of the requested family.
        var zeroRate = recipe("f04/vanilla_fixed/source_0662/freezer/water", List.of(),
            List.of(), water(250), ice(250), 16, cryo(0), 0);
        var index = new UniversalRecipeIndex(List.of(zeroRate));
        // Requesting HEAT must still match because the zero-rate family is informational;
        // familyless machine/manual APIs admit the family and match too.
        assertEquals(zeroRate.id(),
            entrypoint.lookup(index, HEAT, 0, List.of(), water(250), 0).orElseThrow()
                .recipe().id());
        assertEquals(zeroRate.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(), water(250), 0).orElseThrow()
                .recipe().id());
    }

    /** Selector-aware find enforces the energy family; default find too. A higher
     *  wrong-family item candidate must fall back to a lower matching-family fluid
     *  candidate. machine/manual take no family and admit the caller's family, so they
     *  still select the higher-priority item recipe. */
    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void wrongFamilyHigherCandidateFallsBackForFindFormsOnly(Entrypoint entrypoint) {
        // Both candidates are positive-rate in distinct families; the item candidate is
        // higher priority (item-bearing) but requires CRYO, the fluid candidate requires HEAT.
        var heatFluid = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, heat(16));
        var cryoLog = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(heatFluid, cryoLog));
        // find(selector, ...) requested HEAT: item candidate is wrong family -> fallback.
        assertEquals(heatFluid.id(),
            index.find(MAP, 0, List.of(LOG), water(1000), HEAT, 16).orElseThrow()
                .recipe().id());
        // default find requested HEAT: same fallback.
        assertEquals(heatFluid.id(),
            index.find(MAP, List.of(LOG), water(1000), HEAT, 16).orElseThrow()
                .recipe().id());
        // find(selector, ...) requested CRYO: item candidate matches family -> item wins.
        assertEquals(cryoLog.id(),
            index.find(MAP, 0, List.of(LOG), water(1000), CRYO, 16).orElseThrow()
                .recipe().id());
        // Familyless machine/manual: the caller admits the family, so the higher-priority
        // item-bearing CRYO recipe is selected.
        if (entrypoint == Entrypoint.MACHINE_DRIVEN || entrypoint == Entrypoint.MANUAL) {
            assertEquals(cryoLog.id(),
                entrypoint.lookup(index, HEAT, 0, List.of(LOG), water(1000), 16).orElseThrow()
                    .recipe().id());
        }
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void nonstandardProfileAndWrongMapCandidatesAreSkipped(Entrypoint entrypoint) {
        var production = new RecipeEnergyProfile.Production(StarterEnergyTypes.ELECTRICITY, 1);
        // Both invalid candidates have lower IDs and an item input so they would win were
        // the gate absent; the map/profile gate must skip them.
        var nonstandard = new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/aaa_nonstandard"),
            MAP, List.of(item("minecraft:oak_log")), List.of(FROZEN_LOG), null, water(1000),
            List.of(), 16, cryo(16), 0, RecipeFlags.LEGACY_DEFAULTS, 0,
            new RecipeEnergyProfile(Optional.of(production), false));
        var wrongMap = new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/aab_wrong_map"),
            RecipeMapId.gt6Modern("bath"), List.of(item("minecraft:oak_log")),
            List.of(FROZEN_LOG), null, water(1000), List.of(), 16,
            cryo(16), 0, RecipeFlags.LEGACY_DEFAULTS, 0);
        var valid = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(nonstandard, wrongMap, valid));
        assertEquals(valid.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void candidateClassesRetainIdOrderIndependentOfInputCollectionOrder(Entrypoint entrypoint) {
        var lowItemBearing = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var highItemBearing = logRecipe("oredict/wood/190/freezer/log", 0, cryo(16));
        var lowItemless = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var highItemless = iceRecipe("f04/vanilla_fixed/source_0663/freezer/water", 0, cryo(16));
        var first = new UniversalRecipeIndex(
            List.of(highItemless, highItemBearing, lowItemless, lowItemBearing));
        var second = new UniversalRecipeIndex(
            List.of(lowItemBearing, lowItemless, highItemBearing, highItemless));
        assertEquals(lowItemBearing.id(),
            entrypoint.lookup(first, CRYO, 0, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
        assertEquals(lowItemBearing.id(),
            entrypoint.lookup(second, CRYO, 0, List.of(LOG), water(1000), 16).orElseThrow()
                .recipe().id());
        assertEquals(lowItemless.id(),
            entrypoint.lookup(first, CRYO, 0, List.of(), water(250), 16).orElseThrow()
                .recipe().id());
        assertEquals(lowItemless.id(),
            entrypoint.lookup(second, CRYO, 0, List.of(), water(250), 16).orElseThrow()
                .recipe().id());
    }

    @Test
    void duplicateIdsAreRejectedAcrossCandidateClasses() {
        var itemBearing = logRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var itemless = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        assertThrows(IllegalArgumentException.class,
            () -> new UniversalRecipeIndex(List.of(itemBearing, itemless)));
    }

    @Test
    void sourceCollectionMutationDoesNotAlterConstructedIndex() {
        var mutable = new ArrayList<UniversalProcessingRecipe>();
        var itemBearing = logRecipe("oredict/wood/189/freezer/log", 0, cryo(16));
        var itemless = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        mutable.add(itemless);
        mutable.add(itemBearing);
        var index = new UniversalRecipeIndex(mutable);
        mutable.clear();
        mutable.add(itemless);
        assertEquals(itemBearing.id(),
            index.find(MAP, 0, List.of(LOG), water(1000), CRYO, 16).orElseThrow()
                .recipe().id());
        assertEquals(itemless.id(),
            index.find(MAP, 0, List.of(), water(250), CRYO, 16).orElseThrow()
                .recipe().id());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void zeroCountCatalystIsItemBearingAndAllocationConsumesZero(Entrypoint entrypoint) {
        var itemBearing = recipe("oredict/wood/189/freezer/log",
            List.of(zeroCountItem("minecraft:oak_log")), List.of(FROZEN_LOG), water(1000),
            List.of(), 16, cryo(16), 0);
        var itemless = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var index = new UniversalRecipeIndex(List.of(itemless, itemBearing));
        var match = entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(1000), 16)
            .orElseThrow();
        assertEquals(itemBearing.id(), match.recipe().id());
        assertEquals(0, match.itemAllocations().getFirst().consumedCount());
        assertEquals(0, match.recipe().itemInputs().getFirst().itemCount());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void emptySlotOnlyVsRealItemInSameClassAndSimultaneouslyEligible(Entrypoint entrypoint) {
        // Same class (both itemless): the lower-ID plain fluid recipe wins when only an
        // empty slot is present, and the higher-ID EmptySlot-only recipe does not.
        var plainFluid = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var emptySlotOnly = recipe("f04/vanilla_fixed/source_0663/freezer/water",
            List.of(emptySlot()), List.of(), water(250), ice(250), 16, cryo(16), 0);
        var sameClass = new UniversalRecipeIndex(List.of(emptySlotOnly, plainFluid));
        assertEquals(plainFluid.id(),
            entrypoint.lookup(sameClass, CRYO, 0, List.of(RecipeItemStack.emptySlot()),
                water(250), 16).orElseThrow().recipe().id());

        // Simultaneously eligible: a real-item-bearing recipe must beat an even lower-ID
        // EmptySlot-only recipe when a real log and a distinct physical empty slot are present.
        var emptySlotOnlyLow = recipe("f04/vanilla_fixed/source_0662/freezer/water",
            List.of(emptySlot()), List.of(), water(250), ice(250), 16, cryo(16), 0);
        var itemBearing = logRecipe("oredict/wood/190/freezer/log", 0, cryo(16));
        var mixedClass = new UniversalRecipeIndex(List.of(emptySlotOnlyLow, itemBearing));
        assertEquals(itemBearing.id(),
            entrypoint.lookup(mixedClass, CRYO, 0,
                List.of(LOG, RecipeItemStack.emptySlot()), water(1000), 16).orElseThrow()
                .recipe().id());
    }

    @Test
    void emptySlotOnlyRecipeRejectsAbsentPhysicalSlot() {
        var emptySlotOnly = recipe("f04/vanilla_fixed/source_0662/freezer/water",
            List.of(emptySlot()), List.of(), water(250), ice(250), 16, cryo(16), 0);
        var index = new UniversalRecipeIndex(List.of(emptySlotOnly));
        assertTrue(index.find(MAP, 0, List.of(), water(250), CRYO, 16).isEmpty());
        assertEquals(emptySlotOnly.id(),
            index.find(MAP, 0, List.of(RecipeItemStack.emptySlot()), water(250), CRYO, 16)
                .orElseThrow().recipe().id());
    }

    @ParameterizedTest
    @EnumSource(Entrypoint.class)
    void mixedItemAndEmptySlotWinsOverLowerIdFluidButRequiresDistinctPhysicalSlots(
            Entrypoint entrypoint) {
        // Higher-ID mixed recipe: real log + EmptySlot, item-bearing. Lower-ID plain-fluid
        // competitor is itemless and eligible with sufficient water.
        var plainFluidLow = iceRecipe("f04/vanilla_fixed/source_0662/freezer/water", 0, cryo(16));
        var mixed = recipe("oredict/wood/190/freezer/log",
            List.of(item("minecraft:oak_log"), emptySlot()), List.of(FROZEN_LOG),
            water(250), List.of(), 16, cryo(16), 0);
        var index = new UniversalRecipeIndex(List.of(plainFluidLow, mixed));
        // LOG plus a distinct physical empty slot: both candidates match, the item-bearing
        // mixed recipe wins despite its higher RecipeId.
        assertEquals(mixed.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(LOG, RecipeItemStack.emptySlot()),
                water(250), 16).orElseThrow().recipe().id());
        assertFalse(entrypoint.lookup(index, CRYO, 0,
            List.of(LOG, RecipeItemStack.emptySlot()), water(250), 16).isEmpty());
        // Only LOG: the mixed recipe cannot satisfy its distinct EmptySlot, so the
        // lower-ID plain-fluid fallback wins.
        assertEquals(plainFluidLow.id(),
            entrypoint.lookup(index, CRYO, 0, List.of(LOG), water(250), 16).orElseThrow()
                .recipe().id());

        // Isolated mixed-only index: no match without the distinct empty slot, match with it.
        var mixedOnly = new UniversalRecipeIndex(List.of(mixed));
        assertTrue(entrypoint.lookup(mixedOnly, CRYO, 0, List.of(LOG), water(250), 16).isEmpty());
        assertEquals(mixed.id(),
            entrypoint.lookup(mixedOnly, CRYO, 0, List.of(LOG, RecipeItemStack.emptySlot()),
                water(250), 16).orElseThrow().recipe().id());
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.gt6modern.core.recipe.rule.AlloyRuleCatalog;
import org.junit.jupiter.api.Test;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

class SmelteryStateTest {
    @Test void realCopperTinCatalogMakesFourBronzeUnitsOnlyAtProductMeltingPoint() {
        // MT.java: Bronze.uumAloy(0, Cu, 3*U, Sn, 1*U); four exact units, not four raw micro-units.
        var copper = MaterialId.gt6Modern("copper");
        var tin = MaterialId.gt6Modern("tin");
        var bronze = MaterialId.gt6Modern("bronze");
        long melting = RuleMaterialProfiles.require(bronze).meltingPointKelvin();
        assertEquals(1357, melting); // Source copper() 418; Bronze.heat(Cu.mMeltingPoint, ...).
        for (long temperature : new long[] {melting - 1, melting}) {
            var state = new SmelteryState(new ToolMaterialProfile(RuleMaterialProfiles.require(MaterialId.gt6Modern("carbon")), false),
                temperature, RuleMaterialProfiles::require);
            assertTrue(state.add(List.of(new MoltenMaterialState(copper, MaterialAmount.ofWholeFraction(3, 1)),
                new MoltenMaterialState(tin, MaterialAmount.ONE_WHOLE)), temperature));
            var events = state.tick(temperature, AlloyRuleCatalog.all());
            if (temperature < melting) {
                assertTrue(events.stream().noneMatch(e -> e.kind() == SmelteryState.Kind.ALLOYED));
                assertEquals(2, state.contents().size());
            } else {
                assertEquals(List.of(new MoltenMaterialState(bronze, new MaterialAmount(2594592000L))), state.contents());
                assertTrue(events.stream().anyMatch(e -> e.kind() == SmelteryState.Kind.ALLOYED));
            }
        }
    }
    private static final MaterialId METAL = MaterialId.gt6Modern("test_metal");
    private static final MaterialId VESSEL = MaterialId.gt6Modern("test_vessel");
    private SmelteryState smeltery(long kelvin) {
        return new SmelteryState(new ToolMaterialProfile(MoldStateTest.profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), true),
            kelvin, id -> MoldStateTest.profile(METAL, 1000, 2000, MaterialAmount.ONE_WHOLE));
    }
    @Test void sixteenUnitsAcceptedButSeventeenthRejectedWithoutMutation() {
        var state = smeltery(300);
        assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(16, 1))), 300));
        assertFalse(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300));
        assertEquals(MaterialAmount.ofWholeFraction(16, 1), state.contents().getFirst().amount());
    }
    @Test void vesselSevenUnitMassConsumesSixtyThreeHeatPerKelvinAndRetainsRemainder() {
        // 8 g/cc * 111.111111 * 7 = 6222.222216 kg: 1 + floor(weight/100) = 63.
        var state = smeltery(300);
        state.injectHeat(127);
        state.tick(300);
        assertEquals(302, state.temperatureKelvin());
        assertEquals(1, state.storedHeatUnits());
    }
    @Test void boilingEqualityDestroysContentBeforeHeatIsApplied() {
        var state = smeltery(2000);
        assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 2000));
        assertTrue(state.tick(300).stream().anyMatch(event -> event.kind() == SmelteryState.Kind.BOILED));
        assertTrue(state.contents().isEmpty());
    }
    @Test void mixingUsesExistingVesselThermalMass() {
        var state = smeltery(300);
        assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1100));
        // Legacy integer casts: 1100 - floor(800 * 6222 / 7111) = 401.
        assertEquals(401, state.temperatureKelvin());
    }
    private static RuleMaterialProfile material(MaterialId id, long melt, long boil, double density, Set<String> properties,
            MaterialId target, MaterialAmount targetAmount) {
        var self = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(id, 1, melt, boil, density, properties, self, self,
            new RuleMaterialTarget(target, targetAmount), self);
    }
    private SmelteryState custom(long kelvin, Map<MaterialId, RuleMaterialProfile> profiles, boolean acidProof) {
        return new SmelteryState(new ToolMaterialProfile(MoldStateTest.profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), acidProof),
            kelvin, profiles::get);
    }
    @Test void acidDestroysUnprotectedVesselAndAllOtherContents() {
        var acid = material(METAL, 100, 4000, 2, Set.of("ACID"), METAL, MaterialAmount.ONE_WHOLE);
        var state = custom(300, Map.of(METAL, acid), false);
        assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300));
        assertTrue(state.tick(300).stream().anyMatch(e -> e.kind() == SmelteryState.Kind.ACID_DESTROYED));
        assertTrue(state.contents().isEmpty());
        assertFalse(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300));
    }
    @Test void combustibleExplosiveTriggersOnlyAbove313Kelvin() {
        var explosive = material(METAL, 1000, 4000, 2, Set.of("FLAMMABLE", "EXPLOSIVE"), METAL, MaterialAmount.ONE_WHOLE);
        var state = custom(313, Map.of(METAL, explosive), true);
        assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 313));
        assertTrue(state.tick(313).isEmpty());
        state.injectHeat(65);
        state.tick(313);
        var events = state.tick(313);
        assertTrue(events.stream().anyMatch(e -> e.kind() == SmelteryState.Kind.EXPLODED && e.magnitude() == 1));
        assertTrue(state.contents().isEmpty());
    }
    @Test void lowDensityEscapesEvenBelowBoiling() {
        var gas = material(METAL, 10, 4000, 0.0012, Set.of(), METAL, MaterialAmount.ONE_WHOLE);
        var state = custom(300, Map.of(METAL, gas), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
        assertTrue(state.tick(300).stream().anyMatch(e -> e.kind() == SmelteryState.Kind.GAS_ESCAPED));
        assertTrue(state.contents().isEmpty());
    }
    @Test void incomingColdMaterialConvertsAtMixedTemperatureWithTargetRatio() {
        var target = MaterialId.gt6Modern("test_target");
        var source = material(METAL, 500, 4000, 8, Set.of(), target, MaterialAmount.ofWholeFraction(2, 1));
        var state = custom(2000, Map.of(METAL, source, target, MoldStateTest.profile(target, 500, 4000, MaterialAmount.ONE_WHOLE)), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
        assertEquals(target, state.contents().getFirst().materialId());
        assertEquals(1297296000L, state.contents().getFirst().amount().units());
    }
    @Test void heatingAboveVesselMaximumDestroysContents() {
        var state = smeltery(5000);
        state.injectHeat(63);
        assertTrue(state.tick(300).stream().anyMatch(e -> e.kind() == SmelteryState.Kind.MELTDOWN));
        assertFalse(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300));
    }
    @Test void alloyPrefersLargestYieldAndAllowsOneSolidComponent() {
        var tin = MaterialId.gt6Modern("test_tin");
        var bronze = MaterialId.gt6Modern("test_bronze");
        var lesser = MaterialId.gt6Modern("test_lesser");
        var profiles = Map.of(METAL, MoldStateTest.profile(METAL, 900, 4000, MaterialAmount.ONE_WHOLE),
            tin, MoldStateTest.profile(tin, 2000, 4000, MaterialAmount.ONE_WHOLE),
            bronze, MoldStateTest.profile(bronze, 800, 4000, MaterialAmount.ONE_WHOLE),
            lesser, MoldStateTest.profile(lesser, 800, 4000, MaterialAmount.ONE_WHOLE));
        var state = custom(1000, profiles, true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(3, 1)),
            new MoltenMaterialState(tin, MaterialAmount.ONE_WHOLE)), 1000);
        var components = List.of(new AlloyRuleCatalog.Component(METAL, MaterialAmount.ofWholeFraction(3, 1)),
            new AlloyRuleCatalog.Component(tin, MaterialAmount.ONE_WHOLE));
        var rules = List.of(new AlloyRuleCatalog.Rule(lesser, components, 3), new AlloyRuleCatalog.Rule(bronze, components, 4));
        assertTrue(state.tick(1000, rules).stream().anyMatch(e -> e.kind() == SmelteryState.Kind.ALLOYED));
        assertEquals(List.of(new MoltenMaterialState(bronze, MaterialAmount.ofWholeFraction(4, 1))), state.contents());
    }
    @Test void pourConsumesExactlyMoldAcceptanceAndNeverDuplicates() {
        var state = smeltery(1100);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(2, 1))), 1100);
        var mold = new MoldState(new ToolMaterialProfile(MoldStateTest.profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), true),
            MaterialAmount.ONE_WHOLE, 300, id -> MoldStateTest.profile(METAL, 1000, 2000, MaterialAmount.ONE_WHOLE));
        assertEquals(648648000L, state.pourInto(mold, true));
        assertEquals(0, state.pourInto(mold, true));
        assertEquals(MaterialAmount.ONE_WHOLE, state.contents().getFirst().amount());
    }
    @Test void kineticAirIsInsertedOnlyWithOxygenAndCapacity() {
        var air = MaterialId.gt6Modern("air");
        var state = custom(300, Map.of(air, material(air, 10, 100, 0.0012, Set.of(), air, MaterialAmount.ONE_WHOLE)), true);
        assertEquals(0, state.injectAir(1000, false, air));
        assertEquals(648648000L, state.injectAir(1000, true, air));
        assertEquals(MaterialAmount.ONE_WHOLE, state.contents().getFirst().amount());
        state.tick(300);
        assertTrue(state.contents().isEmpty());
    }
    @Test void reloadPreservesHeatRemainderAndCoolingDelay() {
        var state = smeltery(300);
        state.injectHeat(127);
        state.tick(300);
        var restored = smeltery(900);
        restored.restore(state.snapshot());
        assertEquals(state.snapshot(), restored.snapshot());
        for (int tick = 0; tick < 99; tick++) restored.tick(300);
        assertEquals(302, restored.temperatureKelvin());
        restored.tick(300);
        assertEquals(301, restored.temperatureKelvin());
        assertEquals(1, restored.storedHeatUnits());
    }
    @Test void invalidSnapshotRejectsBeforeReplacingContents() {
        var state = smeltery(300);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
        var before = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.restore(new SmelteryState.Snapshot(2, 999, 300, 0, 0, false, List.of(), false)));
        assertEquals(before, state.snapshot());
    }
    @Test void restoreAcceptsSnapshotExactlyAtCapacity() {
        var state = smeltery(300);
        state.restore(new SmelteryState.Snapshot(1, 300, 300, 0, 0, false,
            List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(16, 1))), false));
        assertEquals(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(16, 1))), state.contents());
    }
    @Test void restoreRejectsOverCapacitySnapshotWithoutReplacingLiveContents() {
        var state = smeltery(300);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
        var before = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.restore(new SmelteryState.Snapshot(1, 300, 300, 0, 0,
            false, List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(17, 1))), false)));
        assertEquals(before, state.snapshot());
    }
    @Test void phaseChangeOccursFollowingHeatTickAndOnlyOnce() {
        var target = MaterialId.gt6Modern("test_target");
        var source = material(METAL, 500, 4000, 8, Set.of(), target, MaterialAmount.ofWholeFraction(2, 1));
        var state = custom(499, Map.of(METAL, source, target, MoldStateTest.profile(target, 500, 4000, MaterialAmount.ONE_WHOLE)), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 499);
        state.injectHeat(72);
        state.tick(499);
        assertEquals(METAL, state.contents().getFirst().materialId());
        state.tick(499);
        assertEquals(List.of(new MoltenMaterialState(target, MaterialAmount.ofWholeFraction(2, 1))), state.contents());
        state.tick(499);
        assertEquals(1297296000L, state.contents().getFirst().amount().units());
    }
    @Test void alloyRejectsTwoSolidComponents() {
        var other = MaterialId.gt6Modern("other");
        var product = MaterialId.gt6Modern("alloy");
        var state = custom(1000, Map.of(METAL, MoldStateTest.profile(METAL, 1500, 4000, MaterialAmount.ONE_WHOLE),
            other, MoldStateTest.profile(other, 1500, 4000, MaterialAmount.ONE_WHOLE),
            product, MoldStateTest.profile(product, 900, 4000, MaterialAmount.ONE_WHOLE)), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), new MoltenMaterialState(other, MaterialAmount.ONE_WHOLE)), 1000);
        var rules = List.of(new AlloyRuleCatalog.Rule(product, List.of(new AlloyRuleCatalog.Component(METAL, MaterialAmount.ONE_WHOLE),
            new AlloyRuleCatalog.Component(other, MaterialAmount.ONE_WHOLE)), 2));
        assertTrue(state.tick(1000, rules).isEmpty());
        assertEquals(2, state.contents().size());
    }
    @Test void crucibleReceptionFallsBackToOneUnitWithoutPartialArbitraryFill() {
        var state = smeltery(1100);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(15, 1))), 1100);
        assertEquals(648648000L, state.fill(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(3, 1)), 1100));
        assertEquals(0, state.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100));
        assertEquals(10378368000L, state.contents().getFirst().amount().units());
    }
    @Test void extractionCannotBorrowMissingUnits() {
        var state = smeltery(300);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
        assertFalse(state.remove(METAL, MaterialAmount.ofWholeFraction(2, 1)));
        assertTrue(state.remove(METAL, MaterialAmount.ofWholeFraction(1, 2)));
        assertEquals(324324000L, state.contents().getFirst().amount().units());
        assertFalse(state.remove(MaterialId.gt6Modern("missing"), MaterialAmount.ONE_WHOLE));
    }
    @Test void pouringSkipsUnsupportedMaterialFormBeforeChoosingNextMaterial() {
        var other = MaterialId.gt6Modern("other");
        var state = custom(1100, Map.of(METAL, MoldStateTest.profile(METAL, 1000, 3000, MaterialAmount.ONE_WHOLE),
            other, MoldStateTest.profile(other, 1000, 3000, MaterialAmount.ONE_WHOLE)), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), new MoltenMaterialState(other, MaterialAmount.ONE_WHOLE)), 1100);
        var mold = new MoldState(new ToolMaterialProfile(MoldStateTest.profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), true),
            MaterialAmount.ONE_WHOLE, 300, id -> MoldStateTest.profile(id, 1000, 3000, MaterialAmount.ONE_WHOLE));
        assertEquals(648648000L, state.pourInto(mold, id -> id.equals(other)));
        assertEquals(648648000L, state.contents().stream().filter(s -> s.materialId().equals(METAL)).findFirst().orElseThrow().amount().units());
    }
    @Test void crucibleTransferCommitsBothEndsAndRejectsSelfTransfer() {
        var source = smeltery(1100);
        var receiver = smeltery(1100);
        source.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(2, 1))), 1100);
        receiver.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(15, 1))), 1100);
        assertEquals(648648000L, source.transferTo(receiver));
        assertEquals(648648000L, source.contents().getFirst().amount().units());
        assertEquals(10378368000L, receiver.contents().getFirst().amount().units());
        assertEquals(0, source.transferTo(receiver));
        assertEquals(0, source.transferTo(source));
    }
    @Test void overCapacityBatchDoesNotConsumeAnyPartOrMixTemperature() {
        var state = smeltery(300);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(15, 1))), 300);
        var before = state.snapshot();
        assertFalse(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE),
            new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1500));
        assertEquals(before, state.snapshot());
    }
    @Test void gasAndBoilingPrecedeAcidDestruction() {
        for (double density : new double[] {0.0012, 2}) {
            var substance = material(METAL, 10, 300, density, Set.of("ACID"), METAL, MaterialAmount.ONE_WHOLE);
            var state = custom(300, Map.of(METAL, substance), false);
            state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300);
            var events = state.tick(300);
            assertFalse(events.stream().anyMatch(e -> e.kind() == SmelteryState.Kind.ACID_DESTROYED));
            assertTrue(events.stream().anyMatch(e -> e.kind() == (density < 1 ? SmelteryState.Kind.GAS_ESCAPED : SmelteryState.Kind.BOILED)));
            assertTrue(state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 300));
        }
    }
    @Test void meltingAndUnburnablePropertiesSuppressLowTemperatureCombustion() {
        for (String protection : List.of("MELTING", "UNBURNABLE")) {
            var substance = material(METAL, 1200, 4000, 8, Set.of("FLAMMABLE", protection), METAL, MaterialAmount.ONE_WHOLE);
            var state = custom(1000, Map.of(METAL, substance), true);
            state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1000);
            assertTrue(state.tick(1000).isEmpty());
            assertEquals(648648000L, state.contents().getFirst().amount().units());
        }
    }
    @Test void signedColdHeatRetainsNegativeRemainderAndRespectsTemperatureFloor() {
        var state = smeltery(300);
        state.injectHeat(-127);
        state.tick(300);
        assertEquals(298, state.temperatureKelvin());
        assertEquals(-1, state.storedHeatUnits());
        state.injectHeat(-63000);
        state.tick(300);
        assertEquals(200, state.temperatureKelvin());
    }
    @Test void hotInputSolidifiesToTargetRatioWhenVesselCoolsItBelowMelting() {
        var solid = MaterialId.gt6Modern("solid");
        var self = new RuleMaterialTarget(METAL, MaterialAmount.ONE_WHOLE);
        var liquid = new RuleMaterialProfile(METAL, 1, 500, 4000, 8, Set.of(), self, self, self,
            new RuleMaterialTarget(solid, MaterialAmount.ofWholeFraction(1, 2)));
        var state = custom(300, Map.of(METAL, liquid, solid, MoldStateTest.profile(solid, 500, 4000, MaterialAmount.ONE_WHOLE)), true);
        state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1000);
        assertEquals(List.of(new MoltenMaterialState(solid, MaterialAmount.ofWholeFraction(1, 2))), state.contents());
    }
    @Test void equalYieldAlloysFollowMoltenContentReferenceOrder() {
        var other = MaterialId.gt6Modern("other");
        var firstProduct = MaterialId.gt6Modern("first_product");
        var secondProduct = MaterialId.gt6Modern("second_product");
        var profiles = Map.of(METAL, MoldStateTest.profile(METAL, 900, 4000, MaterialAmount.ONE_WHOLE),
            other, MoldStateTest.profile(other, 900, 4000, MaterialAmount.ONE_WHOLE),
            firstProduct, MoldStateTest.profile(firstProduct, 900, 4000, MaterialAmount.ONE_WHOLE),
            secondProduct, MoldStateTest.profile(secondProduct, 900, 4000, MaterialAmount.ONE_WHOLE));
        var state = custom(1000, profiles, true);
        state.add(List.of(new MoltenMaterialState(other, MaterialAmount.ONE_WHOLE), new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1000);
        var rules = List.of(new AlloyRuleCatalog.Rule(firstProduct, List.of(new AlloyRuleCatalog.Component(METAL, MaterialAmount.ONE_WHOLE)), 1),
            new AlloyRuleCatalog.Rule(secondProduct, List.of(new AlloyRuleCatalog.Component(other, MaterialAmount.ONE_WHOLE)), 1));
        var events = state.tick(1000, rules);
        assertEquals(secondProduct, events.stream().filter(e -> e.kind() == SmelteryState.Kind.ALLOYED).findFirst().orElseThrow().material().materialId());
    }
    @Test void equalYieldReferencesOfSameMaterialKeepSourceRegistrationOrder() {
        var first = MaterialId.gt6Modern("z_source_first");
        var second = MaterialId.gt6Modern("a_source_second");
        var profiles = Map.of(METAL, MoldStateTest.profile(METAL, 900, 4000, MaterialAmount.ONE_WHOLE),
            first, MoldStateTest.profile(first, 900, 4000, MaterialAmount.ONE_WHOLE),
            second, MoldStateTest.profile(second, 900, 4000, MaterialAmount.ONE_WHOLE));
        var components = List.of(new AlloyRuleCatalog.Component(METAL, MaterialAmount.ONE_WHOLE));
        for (int repeat = 0; repeat < 2; repeat++) {
            var state = custom(1000, profiles, true);
            state.add(List.of(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE)), 1000);
            var events = state.tick(1000, List.of(new AlloyRuleCatalog.Rule(first, components, 1), new AlloyRuleCatalog.Rule(second, components, 1)));
            assertEquals(first, events.stream().filter(e -> e.kind() == SmelteryState.Kind.ALLOYED).findFirst().orElseThrow().material().materialId());
        }
    }
}

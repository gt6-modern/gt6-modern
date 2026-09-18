// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;

class MoldStateTest {
    private static final MaterialId METAL = MaterialId.gt6Modern("test_metal");
    private static final MaterialId VESSEL = MaterialId.gt6Modern("test_vessel");
    static RuleMaterialProfile profile(MaterialId id, long melt, long boil, MaterialAmount solidAmount) {
        var self = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(id, 1, melt, boil, 8, Set.of(), self, self, self,
            new RuleMaterialTarget(id, solidAmount));
    }
    private MoldState mold(MaterialAmount targetAmount) {
        return new MoldState(new ToolMaterialProfile(profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), true),
            MaterialAmount.ONE_WHOLE, 300, id -> profile(METAL, 1000, 2000, targetAmount));
    }
    @Test void fullCastingCoolsBeforeSolidificationAndCannotBeExtractedTwice() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        assertEquals(648648000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1003, true));
        assertTrue(mold.takeOutput().isEmpty());
        assertEquals(MoldState.Kind.SOLIDIFIED, mold.tick(300).getFirst().kind());
        assertEquals(998, mold.temperatureKelvin());
        assertEquals(MaterialAmount.ONE_WHOLE, mold.takeOutput().orElseThrow().amount());
        assertTrue(mold.takeOutput().isEmpty());
    }
    @Test void targetRatioScalesRequiredInputAndRejectsPartialPour() {
        var mold = mold(MaterialAmount.ofWholeFraction(2, 1));
        assertEquals(0, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
        assertEquals(1297296000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(2, 1)), 1100, true));
    }
    @Test void boilingEqualityAfterCoolingDoesNotMeltMold() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        assertEquals(648648000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 2005, true));
        assertTrue(mold.tick(300).isEmpty());
        assertEquals(2000, mold.temperatureKelvin());
    }
    @Test void aboveBoilingAfterCoolingDestroysCast() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        assertEquals(648648000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 2006, true));
        assertEquals(MoldState.Kind.MELTDOWN, mold.tick(300).getFirst().kind());
        assertTrue(mold.takeOutput().isEmpty());
        assertEquals(0, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1000, true));
    }
    @Test void unavailableOutputFormNeverConsumesMaterial() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        assertEquals(0, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, false));
        assertEquals(648648000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
        assertEquals(0, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
    }
    @Test void coolingEnergyCannotCrossAbsoluteZero() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        mold.cool(1000);
        assertEquals(1, mold.temperatureKelvin());
        assertThrows(IllegalArgumentException.class, () -> mold.cool(-1));
    }
    @Test void castingSurvivesReloadBeforeSolidificationAndAfterOutput() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1003, true);
        var loaded = mold(MaterialAmount.ONE_WHOLE);
        loaded.restore(mold.snapshot());
        var events = loaded.tick(300);
        assertFalse(events.isEmpty(), "Restored molten cast must finish solidifying");
        assertEquals(MoldState.Kind.SOLIDIFIED, events.getFirst().kind());
        var ready = mold(MaterialAmount.ONE_WHOLE);
        ready.restore(loaded.snapshot());
        assertEquals(MaterialAmount.ONE_WHOLE, ready.takeOutput().orElseThrow().amount());
        assertTrue(ready.takeOutput().isEmpty());
    }
    @Test void malformedSnapshotRejectsAtomically() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        var before = mold.snapshot();
        assertThrows(IllegalArgumentException.class, () -> mold.restore(new MoldState.Snapshot(2, 400, Optional.empty(), Optional.empty(), false)));
        assertEquals(before, mold.snapshot());
    }
    @Test void emptiedOutputClearsOnNextTickBeforeRefill() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1003, true);
        mold.tick(300);
        mold.takeOutput();
        assertEquals(0, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
        mold.tick(300);
        assertEquals(300, mold.temperatureKelvin());
        assertEquals(648648000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
    }
    @Test void partialExtractionRetainsRemainingCastAcrossReload() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1003, true);
        mold.tick(300);
        var extracted = mold.takeOutput(MaterialAmount.ofWholeFraction(1, 2));
        assertTrue(extracted.isPresent());
        assertEquals(324324000L, extracted.orElseThrow().amount().units());
        var loaded = mold(MaterialAmount.ONE_WHOLE);
        loaded.restore(mold.snapshot());
        loaded.tick(300);
        assertEquals(0, loaded.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1100, true));
        assertEquals(324324000L, loaded.takeOutput().orElseThrow().amount().units());
    }
    @Test void equalityAtMeltingPointIsNotSolidAndVesselMaximumIsInclusive() {
        var mold = mold(MaterialAmount.ONE_WHOLE);
        mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 1005, true);
        assertTrue(mold.tick(300).isEmpty());
        assertTrue(mold.takeOutput().isEmpty());
        assertEquals(MoldState.Kind.SOLIDIFIED, mold.tick(300).getFirst().kind());
        var hot = new MoldState(new ToolMaterialProfile(profile(VESSEL, 4000, 8000, MaterialAmount.ONE_WHOLE), true),
            MaterialAmount.ONE_WHOLE, 300, id -> profile(METAL, 1000, 6000, MaterialAmount.ONE_WHOLE));
        hot.fill(new MoltenMaterialState(METAL, MaterialAmount.ONE_WHOLE), 5005, true);
        assertTrue(hot.tick(300).isEmpty());
        assertEquals(5000, hot.temperatureKelvin());
    }
    @Test void solidifyingIdentityUsesNormalizedAmountOnlyOnce() {
        var solid = MaterialId.gt6Modern("solid");
        var self = new RuleMaterialTarget(METAL, MaterialAmount.ONE_WHOLE);
        var liquid = new RuleMaterialProfile(METAL, 1, 1000, 2000, 8, Set.of(), self, self, self,
            new RuleMaterialTarget(solid, MaterialAmount.ofWholeFraction(2, 1)));
        var mold = new MoldState(new ToolMaterialProfile(profile(VESSEL, 4000, 5000, MaterialAmount.ONE_WHOLE), true),
            MaterialAmount.ONE_WHOLE, 300, id -> id.equals(METAL) ? liquid : profile(solid, 1000, 2000, MaterialAmount.ONE_WHOLE));
        assertEquals(1297296000L, mold.fill(new MoltenMaterialState(METAL, MaterialAmount.ofWholeFraction(2, 1)), 1003, true));
        mold.tick(300);
        assertEquals(new MoltenMaterialState(solid, MaterialAmount.ONE_WHOLE), mold.takeOutput().orElseThrow());
    }
}

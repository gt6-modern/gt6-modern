// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.OptionalLong;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class FluidTapDefinitionTest {
    @Test
    void allSixLegacyIdsCarryLiteralMaterialProofFlags() {
        assertEquals(6, FluidTapDefinition.allByLegacyId().size());
        assertEquals(new FluidTapDefinition(32728, "ceramic", false, false), FluidTapDefinition.forLegacyId(32728));
        assertEquals(new FluidTapDefinition(32729, "plastic", false, false), FluidTapDefinition.forLegacyId(32729));
        assertEquals(new FluidTapDefinition(32730, "stainless_steel", true, false), FluidTapDefinition.forLegacyId(32730));
        assertEquals(new FluidTapDefinition(32731, "tungsten", true, true), FluidTapDefinition.forLegacyId(32731));
        assertEquals(new FluidTapDefinition(32080, "tantalum_hafnium_carbide", false, true), FluidTapDefinition.forLegacyId(32080));
        assertEquals(new FluidTapDefinition(32732, "adamantium", true, true), FluidTapDefinition.forLegacyId(32732));
    }

    @Test
    void legacyGasAndAcidGuardsPrecedeEveryTargetLimit() {
        FluidTapDefinition ceramic = FluidTapDefinition.forLegacyId(32728);
        assertTrue(FluidTapTransferPlan.targetFillLimit(ceramic, FluidPhase.GAS, "water", false, OptionalLong.empty()).isEmpty());
        assertTrue(FluidTapTransferPlan.targetFillLimit(ceramic, FluidPhase.LIQUID, "sulfuricacid", false, OptionalLong.empty()).isEmpty());
        assertEquals(250, FluidTapTransferPlan.targetFillLimit(FluidTapDefinition.forLegacyId(32730), FluidPhase.LIQUID, "sulfuricacid", false, OptionalLong.empty()).orElseThrow());
        // Magic proof is registration metadata only: legacy onBlockActivated3 never reads it.
        assertTrue(FluidTapTransferPlan.targetFillLimit(FluidTapDefinition.forLegacyId(32080), FluidPhase.LIQUID, "sulfuricacid", false, OptionalLong.empty()).isEmpty());
    }

    @Test
    void legacyTopOpenTargetCapsAreLiteral() {
        FluidTapDefinition tap = FluidTapDefinition.forLegacyId(32732);
        assertEquals(1_000, FluidTapTransferPlan.targetFillLimit(tap, FluidPhase.LIQUID, "lava", true, OptionalLong.of(144)).orElseThrow());
        assertEquals(144, FluidTapTransferPlan.targetFillLimit(tap, FluidPhase.LIQUID, "molten_test", false, OptionalLong.of(144)).orElseThrow());
        assertEquals(250, FluidTapTransferPlan.targetFillLimit(tap, FluidPhase.LIQUID, "water", false, OptionalLong.empty()).orElseThrow());
    }

    @Test
    void catalogDerivedAcidClassificationCoversMoreThanTheInitialLiteralNameSet() {
        var chloroauric = CompleteFluidCatalog.loadDefault().get(
            FluidId.parse("gt6modern:chloroauric_acid")
        ).orElseThrow();
        assertFalse(LegacyTapFluidClassification.isLegacyAcidName("chloroauricacid"));
        assertTrue(LegacyTapFluidClassification.isCatalogAcid(chloroauric));
    }

    @Test
    void cauldronPlansFollowTheLegacyThreeTwoOneLevelLadder() {
        assertEquals(new FluidTapCauldronPlan(1_000, 3), FluidTapCauldronPlan.forWater(0, 1_000).orElseThrow());
        assertEquals(new FluidTapCauldronPlan(667, 3), FluidTapCauldronPlan.forWater(1, 667).orElseThrow());
        assertEquals(new FluidTapCauldronPlan(334, 3), FluidTapCauldronPlan.forWater(2, 334).orElseThrow());
        assertTrue(FluidTapCauldronPlan.forWater(3, 1_000).isEmpty());
        assertTrue(FluidTapCauldronPlan.forWater(0, 333).isEmpty());
    }

    @Test
    void plasmaIsRejectedButMagicIsNotASeparateTapGuard() {
        var plasmas = CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.phase() == FluidPhase.PLASMA).toList();
        assertEquals(2, plasmas.size());
        for (var plasma : plasmas) {
            assertFalse(FluidTapTransferPlan.isAllowed(
                FluidTapDefinition.forLegacyId(32732), plasma.phase(), false
            ));
        }
        assertTrue(FluidTapTransferPlan.isAllowed(
            FluidTapDefinition.forLegacyId(32728), FluidPhase.LIQUID, false
        ));
    }

    @Test
    void currentRuntimeCatalogAcidOracleIsExhaustiveAndLeavesKnownNonacidAlone() {
        var catalog = CompleteFluidCatalog.loadDefault();
        Set<FluidId> expected = Set.of(
            FluidId.parse("gt6modern:ammonia"), FluidId.parse("gt6modern:aqua_regia"), FluidId.parse("gt6modern:black_vitriol"),
            FluidId.parse("gt6modern:blue_vitriol"), FluidId.parse("gt6modern:carbon_trioxide"), FluidId.parse("gt6modern:chloroauric_acid"),
            FluidId.parse("gt6modern:chloroplatinic_acid"), FluidId.parse("gt6modern:cyan_vitriol"), FluidId.parse("gt6modern:disulfuric_acid"),
            FluidId.parse("gt6modern:gray_vitriol"), FluidId.parse("gt6modern:green_vitriol"), FluidId.parse("gt6modern:hexafluorosilicic_acid"),
            FluidId.parse("gt6modern:hydrochloric_acid"), FluidId.parse("gt6modern:hydrogen_fluoride"), FluidId.parse("gt6modern:hydrosulfuric_acid"),
            FluidId.parse("gt6modern:martian_vitriol"), FluidId.parse("gt6modern:molten_aluminium_fluoride"), FluidId.parse("gt6modern:molten_cryolite"),
            FluidId.parse("gt6modern:nitric_acid"), FluidId.parse("gt6modern:pink_vitriol"), FluidId.parse("gt6modern:potion_diablosauce"),
            FluidId.parse("gt6modern:potion_diablosauce_strong"), FluidId.parse("gt6modern:red_vitriol"), FluidId.parse("gt6modern:stannic_chloride"),
            FluidId.parse("gt6modern:sulfuric_acid"), FluidId.parse("gt6modern:titanium_tetrachloride"), FluidId.parse("gt6modern:vitriol_of_clay"),
            FluidId.parse("gt6modern:white_vitriol")
        );
        assertEquals(expected, catalog.entries().stream()
            .filter(LegacyTapFluidClassification::isCatalogAcid)
            .map(entry -> entry.id()).collect(java.util.stream.Collectors.toUnmodifiableSet()));
        assertFalse(LegacyTapFluidClassification.isCatalogAcid(catalog.get(
            FluidId.parse("gt6modern:distilled_water")
        ).orElseThrow()));
    }
}

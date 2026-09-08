// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RuleMaterialProjectionSemanticsTest {
    private static final MaterialCatalog CATALOG = MaterialCatalog.loadDefault();

    @Test
    void crimsonGemLensCallEnablesLensForm() {
        // MT1487 + OreDictMaterial418-419; OP186 gates lens on LENSES.
        assertTrue(RuleMaterialProfiles.require(id("CrimsonMiddle")).hasProperty("LENSES"));
    }

    @Test
    void valoniteLensCallEnablesLensForm() {
        // MT1490 has a direct lens() call, not a lens-capable factory group.
        assertTrue(RuleMaterialProfiles.require(id("Valonite")).hasProperty("LENSES"));
    }

    @Test
    void redstoneLensCallEnablesLensForm() {
        // MT1540 redstone factory alone does not add LENSES.
        assertTrue(RuleMaterialProfiles.require(id("Redstone")).hasProperty("LENSES"));
    }

    @Test
    void wholeIdentityCatalogHasNoUnresolvedMaterialExpressions() {
        assertEquals(CATALOG.entries().size(), RuleMaterialProfiles.all().size(),
            () -> RuleMaterialProfiles.unresolved().toString());
    }

    @Test
    void everyDeclaredAnyInitializerAndDirectMemberCanBeEvaluated() {
        var evaluator = new RuleMaterialEvaluator(CATALOG);
        assertTrue(evaluator.unresolvedGroups().isEmpty(), () -> evaluator.unresolvedGroups().toString());
        evaluator.memberships().forEach((name, ids) -> assertEquals(ids,
            RuleMaterialProfiles.members(name).stream().map(RuleMaterialProfile::materialId).toList()));
    }

    @Test
    void ashAndFlourKeepTheSourceRegistrationOrder() {
        // ANY.init adds these members directly; deterministic order is the D135 projection.
        assertEquals(ids("Ash", "DarkAsh", "VolcanicAsh"), members("Ash"));
        assertEquals(ids("Wheat", "Rye", "Oat", "OatAbyssal", "Barley", "Potato", "Corn"), members("Flour"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.members("NotALegacyGroup"));
    }

    @Test
    void woodFactoryAndNestedClassIdentityAreEvaluated() {
        var oak = RuleMaterialProfiles.require(id("WOODS.Oak"));
        assertEquals(400, oak.meltingPointKelvin());
        assertEquals(500, oak.boilingPointKelvin());
        assertTrue(oak.hasProperty("WOOD"));
        assertTrue(oak.hasProperty("FLAMMABLE"));
        assertEquals(id("Ash"), oak.smelting().materialId());
        assertEquals(MaterialAmount.ofWholeFraction(1, 4), oak.smelting().amount());
        assertTrue(members("Wood").contains(id("WOODS.Ash")));
        assertFalse(id("WOODS.Ash").equals(id("Ash")));
    }

    @Test
    void earlyAndLateMutationsOverrideTheirInitialTargets() {
        // MT1879 H2O.setSolidifying(Ice,U); TECH1973 Fe.setCrushing(Fe2O3,U).
        assertEquals(id("Ice"), RuleMaterialProfiles.require(id("H2O")).solidifying().materialId());
        assertEquals(id("Fe2O3"), RuleMaterialProfiles.require(id("Fe")).crushing().materialId());
        assertEquals(id("Fe"), RuleMaterialProfiles.require(id("WroughtIron")).pulverizing().materialId());
        assertEquals(273, RuleMaterialProfiles.require(id("H2O")).meltingPointKelvin());
    }

    @Test
    void factoryGroupTagsAreExpandedAndConditionalMetalTagsAreRetained() {
        var copper = RuleMaterialProfiles.require(id("Cu"));
        assertTrue(copper.hasProperty("INGOTS"));
        assertTrue(copper.hasProperty("PARTS"));
        assertFalse(copper.hasProperty("G_INGOT_MACHINE_ORES"));
        // MT.metal adds FURNACE/MORTAR/EXTRUDER_SIMPLE for melting point <=1200.
        var zinc = RuleMaterialProfiles.require(id("Zn"));
        assertTrue(zinc.hasProperty("FURNACE"));
        assertTrue(zinc.hasProperty("EXTRUDER_SIMPLE"));
    }

    private static MaterialId id(String symbol) {
        return CATALOG.resolveLegacySymbol("MT." + symbol).orElseThrow().id();
    }
    private static List<MaterialId> ids(String... symbols) {
        return java.util.Arrays.stream(symbols).map(RuleMaterialProjectionSemanticsTest::id).toList();
    }
    private static List<MaterialId> members(String name) {
        return RuleMaterialProfiles.members(name).stream().map(RuleMaterialProfile::materialId).toList();
    }
}

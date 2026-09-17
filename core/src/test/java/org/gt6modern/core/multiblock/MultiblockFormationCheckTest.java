// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MultiblockFormationCheckTest {

    /** Probe over an explicit world description keyed by "dx,dy,dz". */
    private static MultiblockFormationCheck.Probe probe(java.util.Map<String, MultiblockFormationResult.Material> world) {
        return (dx, dy, dz, spec) -> world.getOrDefault(dx + "," + dy + "," + dz,
                MultiblockFormationResult.Material.OTHER_BLOCK);
    }

    private static MultiblockFormationCheck.Probe perfect(MultiblockStructureDefinition def) {
        return (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.AIR
                ? MultiblockFormationResult.Material.AIR
                : MultiblockFormationResult.Material.MATCHING_PART;
    }

    @Test
    void perfectWorldForms() {
        MultiblockFormationResult r = MultiblockFormationCheck.evaluate(
                StarterMultiblockStructures.cokeOven(), perfect(null));
        assertTrue(r.formed());
        assertTrue(r.deficiencies().isEmpty());
    }

    @Test
    void missingPartIsReportedWithItsCell() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        MultiblockFormationCheck.Probe p = (dx, dy, dz, spec) ->
                (dx == 1 && dy == -1 && dz == 0 && spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART)
                        ? MultiblockFormationResult.Material.AIR
                        : perfect(def).at(dx, dy, dz, spec);
        MultiblockFormationResult r = MultiblockFormationCheck.evaluate(def, p);
        assertFalse(r.formed());
        assertEquals(1, r.deficiencies().size());
        MultiblockFormationResult.Deficiency d = r.deficiencies().get(0);
        assertEquals(1, d.spec().dx());
        assertEquals(-1, d.spec().dy());
        assertEquals(0, d.spec().dz());
        assertEquals(MultiblockFormationResult.Material.AIR, d.actual());
    }

    @Test
    void occupiedInteriorAirCellFailsFormation() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        MultiblockFormationCheck.Probe p = (dx, dy, dz, spec) ->
                spec.kind() == MultiblockPartSpec.Kind.AIR
                        ? MultiblockFormationResult.Material.OTHER_BLOCK
                        : MultiblockFormationResult.Material.MATCHING_PART;
        MultiblockFormationResult r = MultiblockFormationCheck.evaluate(def, p);
        assertFalse(r.formed());
        assertEquals(1, r.deficiencies().size());
        assertEquals(MultiblockPartSpec.Kind.AIR, r.deficiencies().get(0).spec().kind());
    }

    @Test
    void controllerCellMatchesItsOwnBlock() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        MultiblockFormationCheck.Probe p = (dx, dy, dz, spec) ->
                spec.kind() == MultiblockPartSpec.Kind.CONTROLLER
                        ? MultiblockFormationResult.Material.OTHER_BLOCK
                        : (spec.kind() == MultiblockPartSpec.Kind.AIR
                                ? MultiblockFormationResult.Material.AIR
                                : MultiblockFormationResult.Material.MATCHING_PART);
        assertTrue(MultiblockFormationCheck.evaluate(def, p).formed());
    }

    @Test
    void everyDeficiencyIsListed() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        MultiblockFormationCheck.Probe p = (dx, dy, dz, spec) -> MultiblockFormationResult.Material.OTHER_BLOCK;
        MultiblockFormationResult r = MultiblockFormationCheck.evaluate(def, p);
        assertFalse(r.formed());
        // 25 machine part cells fail; the air cell fails too; the controller cell matches by definition.
        assertEquals(26, r.deficiencies().size());
    }

    @Test
    void formedFactoryIsConsistent() {
        MultiblockFormationResult r = MultiblockFormationResult.ok();
        assertTrue(r.formed());
        assertEquals(List.of(), r.deficiencies());
    }
}

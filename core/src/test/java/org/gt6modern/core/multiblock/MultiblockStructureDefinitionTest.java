// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MultiblockStructureDefinitionTest {

    @Test
    void cokeOvenShapeMatchesLegacy3x3x3Hollow() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        // 27 box cells: 25 part cells + 1 interior air + the controller cell.
        assertEquals(27, def.parts().size());

        MultiblockPartSpec interior = def.cellAt(0, 0, 1);
        assertNotNull(interior);
        assertEquals(MultiblockPartSpec.Kind.AIR, interior.kind());

        MultiblockPartSpec controller = def.cellAt(0, 0, 0);
        assertNotNull(controller);
        assertEquals(MultiblockPartSpec.Kind.CONTROLLER, controller.kind());

        long partCells = def.parts().stream()
                .filter(s -> s.kind() == MultiblockPartSpec.Kind.MACHINE_PART)
                .count();
        assertEquals(25, partCells, "legacy Coke Oven is 25 placed bricks + the controller itself = 26");
    }

    @Test
    void everyPartCellTargetsThePartFamily() {
        for (MultiblockPartSpec spec : StarterMultiblockStructures.cokeOven().parts()) {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART) {
                assertEquals(StarterMultiblockStructures.PART_FAMILY, spec.machineFamilyId());
            }
        }
    }

    @Test
    void everyCokeOvenCasingCellRequiresTheFireBricksMachine() {
        // Legacy checkStructure2 (MultiTileEntityCokeOven L54) matches part
        // MTE 18000 (Fire Bricks); any other multiblock_part machine must not
        // satisfy a casing cell.
        for (MultiblockPartSpec spec : StarterMultiblockStructures.cokeOven().parts()) {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART) {
                assertEquals(StarterMultiblockStructures.FIRE_BRICK_LEGACY_ID,
                    spec.requiredLegacyId(), () -> "cell missing casing id: " + spec);
            }
        }
    }

    @Test
    void casingIdentityIsForbiddenOnNonPartCells() {
        assertThrows(IllegalArgumentException.class,
            () -> new MultiblockPartSpec(0, 0, 0, MultiblockPartSpec.Kind.AIR, null, 0, 18000));
        assertNull(MultiblockPartSpec.part(1, 0, 0, "multiblock_part").requiredLegacyId());
    }

    @Test
    void containsCoversTheWholeBoxAndNothingOutside() {
        MultiblockStructureDefinition def = StarterMultiblockStructures.cokeOven();
        assertTrue(def.contains(0, 0, 1));
        assertTrue(def.contains(-1, -1, 0));
        assertTrue(def.contains(1, 1, 2));
        assertTrue(def.contains(0, 0, 0));
        assertFalse(def.contains(0, 0, 3));
        assertFalse(def.contains(2, 0, 1));
    }

    @Test
    void duplicateCellsAreRejected() {
        List<MultiblockPartSpec> cells = List.of(
                MultiblockPartSpec.air(0, 0, 1),
                MultiblockPartSpec.air(0, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new MultiblockStructureDefinition("dup", "k", 0, 0, 1, cells));
    }

    @Test
    void emptyStructureIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new MultiblockStructureDefinition("empty", "k", 0, 0, 0, List.of()));
    }

    @Test
    void cellAtReturnsNullForUndefinedCells() {
        assertNull(StarterMultiblockStructures.cokeOven().cellAt(9, 9, 9));
    }
}

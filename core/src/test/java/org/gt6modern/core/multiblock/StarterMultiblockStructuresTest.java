// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class StarterMultiblockStructuresTest {

    @Test
    void bedrockDrillMatchesTheLegacyShapeCellByCell() {
        MultiblockStructureDefinition definition = StarterMultiblockStructures.bedrockDrill();

        // 45 cells: five 3x3 layers, the top layer's centre being the controller.
        assertEquals(45, definition.parts().size());
        assertEquals(MultiblockPartSpec.Kind.CONTROLLER, definition.cellAt(0, 0, 0).kind());

        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                MultiblockPartSpec head = definition.cellAt(i, -4, j);
                assertEquals(StarterMultiblockStructures.BEDROCK_DRILL_HEAD_LEGACY_ID,
                    head.requiredLegacyId(), "drill head layer at " + i + "," + j);
                assertEquals(MultiblockPartSpec.MODE_DEFAULT, head.mode());

                for (int dy : new int[] {-3, -2}) {
                    MultiblockPartSpec wall = definition.cellAt(i, dy, j);
                    assertEquals(StarterMultiblockStructures.DENSE_TITANIUM_WALL_LEGACY_ID,
                        wall.requiredLegacyId(), "wall layer at " + i + "," + dy + "," + j);
                    assertEquals(MultiblockPartSpec.MODE_DEFAULT, wall.mode());
                }

                boolean edgeMidpoint = (i == 0) != (j == 0);
                MultiblockPartSpec bottomWall = definition.cellAt(i, -1, j);
                assertEquals(StarterMultiblockStructures.DENSE_TITANIUM_WALL_LEGACY_ID,
                    bottomWall.requiredLegacyId());
                assertEquals(edgeMidpoint
                        ? StarterMultiblockStructures.DENSE_WALL_ENERGY_DESIGN
                        : MultiblockPartSpec.MODE_DEFAULT,
                    bottomWall.mode(), "y-1 design at " + i + "," + j);

                if (i != 0 || j != 0) {
                    MultiblockPartSpec topWall = definition.cellAt(i, 0, j);
                    assertNotNull(topWall, "top ring at " + i + "," + j);
                    assertEquals(StarterMultiblockStructures.DENSE_TITANIUM_WALL_LEGACY_ID,
                        topWall.requiredLegacyId());
                    assertEquals(MultiblockPartSpec.MODE_DEFAULT, topWall.mode());
                }
            }
        }

        // The y-1 layer carries exactly four energy-design cells (the legacy
        // (i == 0) != (j == 0) edge midpoints).
        long energyDesigns = definition.parts().stream()
            .filter(spec -> spec.dy() == -1
                && spec.mode() == StarterMultiblockStructures.DENSE_WALL_ENERGY_DESIGN)
            .count();
        assertEquals(4, energyDesigns);
    }

    @Test
    void depositLayerStaysOutsideTheStructureVolume() {
        MultiblockStructureDefinition definition = StarterMultiblockStructures.bedrockDrill();
        assertTrue(definition.contains(0, -4, 0));
        assertTrue(definition.contains(0, 0, 0));
        assertFalse(definition.contains(0, -5, 0),
            "the sampled deposit layer is a world condition owned by BedrockDrillDeposit");
    }

    @Test
    void completeShapeFormsAndEveryMissingCellIsReported() {
        MultiblockStructureDefinition definition = StarterMultiblockStructures.bedrockDrill();

        MultiblockFormationResult complete = MultiblockFormationCheck.evaluate(
            definition, (dx, dy, dz, spec) -> MultiblockFormationResult.Material.MATCHING_PART);
        assertTrue(complete.formed(), "a complete drill must form");
        assertEquals(List.of(), complete.deficiencies());

        MultiblockFormationResult empty = MultiblockFormationCheck.evaluate(
            definition, (dx, dy, dz, spec) -> MultiblockFormationResult.Material.AIR);
        assertFalse(empty.formed());
        assertEquals(45, empty.deficiencies().size(),
            "an all-air world fails the controller cell too");

        MultiblockFormationResult withoutControllerParts = MultiblockFormationCheck.evaluate(
            definition, (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.CONTROLLER
                ? MultiblockFormationResult.Material.OTHER_BLOCK
                : MultiblockFormationResult.Material.AIR);
        assertEquals(44, withoutControllerParts.deficiencies().size(),
            "the controller cell accepts the controller's own block, the 44 part cells do not");

        MultiblockFormationResult wrongHead = MultiblockFormationCheck.evaluate(
            definition, (dx, dy, dz, spec) -> dx == 1 && dy == -4 && dz == 1
                ? MultiblockFormationResult.Material.OTHER_BLOCK
                : MultiblockFormationResult.Material.MATCHING_PART);
        assertFalse(wrongHead.formed(), "a foreign block in the drill head layer must fail");
        assertEquals(1, wrongHead.deficiencies().size());
        assertEquals(1, wrongHead.deficiencies().get(0).spec().dx());
        assertEquals(-4, wrongHead.deficiencies().get(0).spec().dy());
    }
}

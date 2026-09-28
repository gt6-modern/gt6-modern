// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class BedrockDrillDepositTest {
    private static final MaterialId MALACHITE = MaterialId.gt6Modern("malachite");
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");

    private static List<BedrockDrillDeposit.Sample> all(BedrockDrillDeposit.Cell cell) {
        List<BedrockDrillDeposit.Sample> cells = new ArrayList<>();
        for (int index = 0; index < BedrockDrillDeposit.CELL_COUNT; index++) {
            cells.add(new BedrockDrillDeposit.Sample(cell,
                cell == BedrockDrillDeposit.Cell.PLAIN_BEDROCK
                    || cell == BedrockDrillDeposit.Cell.FOREIGN ? null : MALACHITE));
        }
        return cells;
    }

    @Test
    void controllerBelowYFiveFailsWithItsOwnReason() {
        assertEquals(BedrockDrillDeposit.Failure.CONTROLLER_TOO_LOW,
            BedrockDrillDeposit.evaluate(4, all(BedrockDrillDeposit.Cell.LARGE_ORE)).failure());
        assertFalse(BedrockDrillDeposit.evaluate(4, all(BedrockDrillDeposit.Cell.LARGE_ORE)).valid());

        var atLimit = BedrockDrillDeposit.evaluate(5, all(BedrockDrillDeposit.Cell.LARGE_ORE));
        assertTrue(atLimit.valid(), "the legacy gate is yCoord < 5");
        assertEquals(18, atLimit.materials().size());
    }

    @Test
    void plainBedrockIsValidButContributesNoMaterial() {
        var result = BedrockDrillDeposit.evaluate(64, all(BedrockDrillDeposit.Cell.PLAIN_BEDROCK));
        assertTrue(result.valid(), "plain bedrock is WD.bedrock and must not fail");
        assertEquals(List.of(), result.materials(),
            "nine plain-bedrock cells leave an empty list: the drill then only produces stone");
    }

    @Test
    void largeOreWeighsTwiceAndSmallOreOnceInLegacySweepOrder() {
        List<BedrockDrillDeposit.Sample> cells = new ArrayList<>();
        for (int index = 0; index < BedrockDrillDeposit.CELL_COUNT; index++) {
            cells.add(BedrockDrillDeposit.Sample.plainBedrock());
        }
        cells.set(BedrockDrillDeposit.indexOf(-1, -1), BedrockDrillDeposit.Sample.largeOre(GOLD));
        cells.set(BedrockDrillDeposit.indexOf(1, 1), BedrockDrillDeposit.Sample.smallOre(MALACHITE));

        var result = BedrockDrillDeposit.evaluate(64, cells);

        assertTrue(result.valid());
        assertEquals(List.of(GOLD, GOLD, MALACHITE), result.materials());
    }

    @Test
    void mixedBedrockAndOreStaysValidLikeLegacyHbmCompatibility() {
        List<BedrockDrillDeposit.Sample> cells = all(BedrockDrillDeposit.Cell.PLAIN_BEDROCK);
        for (int i = -1; i <= 1; i++) {
            cells.set(BedrockDrillDeposit.indexOf(i, 0),
                BedrockDrillDeposit.Sample.largeOre(MALACHITE));
        }
        var result = BedrockDrillDeposit.evaluate(64, cells);
        assertTrue(result.valid(), "3x3 need not be all ore; plain bedrock is allowed");
        assertEquals(6, result.materials().size(), "three large-ore cells weigh two each");
    }

    @Test
    void foreignBlockFailsTheDepositAndReportsItsIndex() {
        List<BedrockDrillDeposit.Sample> cells = all(BedrockDrillDeposit.Cell.PLAIN_BEDROCK);
        int offending = BedrockDrillDeposit.indexOf(0, 1);
        cells.set(offending, BedrockDrillDeposit.Sample.foreign());

        var result = BedrockDrillDeposit.evaluate(64, cells);

        assertFalse(result.valid());
        assertEquals(BedrockDrillDeposit.Failure.FOREIGN_BLOCK, result.failure());
        assertEquals(offending, result.offendingIndex());
        assertEquals(List.of(), result.materials(), "a failed deposit yields no material list");
    }

    @Test
    void indexFollowsTheLegacySweepOrder() {
        assertEquals(0, BedrockDrillDeposit.indexOf(-1, -1));
        assertEquals(4, BedrockDrillDeposit.indexOf(0, 0));
        assertEquals(8, BedrockDrillDeposit.indexOf(1, 1));
        assertThrows(IllegalArgumentException.class, () -> BedrockDrillDeposit.indexOf(2, 0));
    }

    @Test
    void rejectsWrongCellCount() {
        assertThrows(IllegalArgumentException.class, () -> BedrockDrillDeposit.evaluate(
            64, List.of(BedrockDrillDeposit.Sample.plainBedrock())));
    }
}

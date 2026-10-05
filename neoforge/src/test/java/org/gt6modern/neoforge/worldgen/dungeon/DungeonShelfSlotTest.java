// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.gt6modern.core.worldgen.dungeon.DungeonGenerationPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.junit.jupiter.api.Test;

/**
 * Unit contract for the narrow 27-slot shelf-carrier adapter
 * {@link Gt6DungeonFeature#shelfSlot(int, int)}. Logical slots use the logical
 * 28-slot space (the last maps onto physical 26 with a non-modulo fold); the
 * hint predicate still receives the untouched logical slot.
 */
class DungeonShelfSlotTest {

    @Test
    void everyLogicalSlotMapsIntoThePhysicalCarrier() {
        for (int logical = 0; logical < DungeonKeyPlan.SHELF_SLOT_COUNT; logical++) {
            int physical = Gt6DungeonFeature.shelfSlot(logical, 27);
            int expected = Math.min(logical, 26);
            assertEquals(expected, physical,
                "logical " + logical + " must map to " + expected);
            assertTrue(physical >= 0 && physical < 27,
                "physical " + physical + " must stay inside the 27-slot carrier");
        }
    }

    @Test
    void lastLogicalSlotFoldsOnto26WithoutWrapping() {
        assertEquals(26, Gt6DungeonFeature.shelfSlot(27, 27),
            "logical 27 must fold onto physical 26, not wrap to 0");
        assertEquals(26, Gt6DungeonFeature.shelfSlot(26, 27),
            "logical 26 already sits at physical 26");
    }

    @Test
    void hintSplitStaysOnTheLogicalSlot() {
        int half = DungeonKeyPlan.SHELF_SLOT_COUNT / 2;
        assertTrue(!DungeonGenerationPlan.hintFromSlot(half - 1),
            "the logical slot just below the split must not hint");
        assertTrue(DungeonGenerationPlan.hintFromSlot(half),
            "the logical slot at the split must hint");
        // The hint decision must never be taken from the folded physical index.
        for (int logical = 0; logical < DungeonKeyPlan.SHELF_SLOT_COUNT; logical++) {
            assertTrue(DungeonGenerationPlan.hintFromSlot(logical) == (logical >= half),
                "hintFromSlot must depend on the logical slot only, was " + logical);
        }
    }

    @Test
    void logicalSlotOutsideTheContractThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> Gt6DungeonFeature.shelfSlot(-1, 27));
        assertThrows(IllegalArgumentException.class,
            () -> Gt6DungeonFeature.shelfSlot(28, 27));
    }

    @Test
    void unsupportedCarrierCapacityThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> Gt6DungeonFeature.shelfSlot(0, 0));
        assertThrows(IllegalArgumentException.class,
            () -> Gt6DungeonFeature.shelfSlot(0, 28));
    }

    @Test
    void actualChestCarrierHasTwentySevenSlots() {
        ChestBlockEntity chest = new ChestBlockEntity(
            BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        assertEquals(27, chest.getContainerSize(),
            "vanilla chest constructor must report the assumed 27 slots");
        assertEquals(0, Gt6DungeonFeature.shelfSlot(0, chest.getContainerSize()),
            "the actual container size must be accepted by the adapter");
        assertEquals(26, Gt6DungeonFeature.shelfSlot(27, chest.getContainerSize()),
            "the actual container size must fold the last logical slot onto 26");
    }
}

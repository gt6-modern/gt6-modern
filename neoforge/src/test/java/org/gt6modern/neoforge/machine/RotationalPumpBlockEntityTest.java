// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class RotationalPumpBlockEntityTest {
    @Test
    void outputFacesAreExactlyTheFourDirectionsPerpendicularToFacingAxis() {
        for (Direction facing : Direction.values()) {
            Set<Direction> outputs = java.util.Arrays.stream(Direction.values())
                .filter(side -> RotationalPumpBlockEntity.isOutputSide(facing, side))
                .collect(Collectors.toSet());
            assertEquals(4, outputs.size());
            assertFalse(outputs.contains(facing));
            assertFalse(outputs.contains(facing.getOpposite()));
            assertTrue(outputs.stream().allMatch(side -> side.getAxis() != facing.getAxis()));
            assertFalse(RotationalPumpBlockEntity.isOutputSide(facing, null));
        }
    }

    @Test
    void saveReloadPreservesTierEnergyAndPauseButForcesARescan() {
        var block = Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/fluid_pump/16001")
        ).get();
        RotationalPumpBlockEntity original = new RotationalPumpBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        var handler = original.nativeEnergyHandler(Direction.SOUTH);
        assertNotNull(handler);
        assertEquals(256, handler.receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 256), false
        ).acceptedPackets());
        original.toggleStopped();

        RotationalPumpBlockEntity restored = new RotationalPumpBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        restored.loadPumpData(original.savePumpData());
        assertEquals(8_192, restored.state().storedRu());
        assertTrue(restored.state().stopped());
        assertEquals(0, restored.state().nextRescanTick(), "runtime frontier/timer must not survive reload");
    }
}

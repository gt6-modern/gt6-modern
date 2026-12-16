// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Issue #395 crash surface 3: a Power Cell collapsing to an empty variant that
 * is not registered (or cannot carry the cell's facing) must not crash the
 * server tick.
 */
class PassiveBatteryCollapseStateTest {
    @BeforeAll
    static void bootstrap() {
        Bootstrap.bootStrap();
    }

    @Test
    void registeredFacingBlockKeepsTheCellFacing() {
        ResourceLocation dispenser = BuiltInRegistries.BLOCK.getKey(Blocks.DISPENSER);
        BlockState state = PassiveBatteryBlockEntity.collapseState(dispenser, Direction.UP);
        assertNotNull(state);
        assertSame(Blocks.DISPENSER, state.getBlock());
        assertEquals(Direction.UP, state.getValue(BlockStateProperties.FACING));
    }

    @Test
    void unregisteredVariantResolvesToAirAndYieldsNoCollapseState() {
        ResourceLocation missing = ResourceLocation.parse("gt6modern:missing_power_cell_variant");
        assertSame(Blocks.AIR, BuiltInRegistries.BLOCK.get(missing),
            "unregistered ids resolve to AIR, so the guard must not assume a real block");
        assertNull(PassiveBatteryBlockEntity.collapseState(missing, Direction.NORTH));
    }

    @Test
    void registeredBlockWithoutSixWayFacingYieldsNoCollapseState() {
        ResourceLocation stone = BuiltInRegistries.BLOCK.getKey(Blocks.STONE);
        assertNull(PassiveBatteryBlockEntity.collapseState(stone, Direction.NORTH));
        ResourceLocation furnace = BuiltInRegistries.BLOCK.getKey(Blocks.FURNACE);
        assertNull(PassiveBatteryBlockEntity.collapseState(furnace, Direction.NORTH),
            "a horizontal-only facing property is not the cell's FACING");
    }
}

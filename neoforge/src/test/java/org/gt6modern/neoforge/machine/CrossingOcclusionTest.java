// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * MultiTileEntityCrossing declares no opaque face, no solid side and LIGHT_OPACITY_NONE, so the
 * eleven-box sparse table must not cull its neighbours. These assertions are discriminating: a
 * return to the inherited full-cube occlusion or light opacity fails them per crossing row, while
 * the non-crossing row keeps the untouched inherited behaviour.
 */
class CrossingOcclusionTest {
    private static final int CROSSING_ROWS = 39;

    @Test
    void everyToolCrossingExposesNoOcclusionShapeAndNoLightOpacity() {
        int checked = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!entry.legacyClass().equals("MultiTileEntityCrossing")) continue;
            MachineBlock block = blockFor(entry);
            BlockState state = block.defaultBlockState();
            assertTrue(block.getOcclusionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(),
                "crossing must not occlude neighbours: " + entry.id());
            assertEquals(0, block.getLightBlock(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                "crossing declares no light opacity: " + entry.id());
            checked++;
        }
        assertEquals(CROSSING_ROWS, checked, "the thirty-nine tool crossings");
    }

    @Test
    void nonCrossingMachineKeepsTheInheritedOcclusionAndLightBehaviour() {
        MachineBlock machine = blockFor(entry(20001));
        BlockState state = machine.defaultBlockState();
        assertTrue(!machine.getOcclusionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(),
            "a generic machine still occludes its neighbours");
        assertTrue(machine.getLightBlock(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 0,
            "a generic machine keeps a non-zero inherited light opacity");
    }

    @Test
    void crossingCollisionShapeStaysDeferred() {
        // Explicit boundary: this task changes occlusion only, never the collision shape.
        MachineBlock crossing = blockFor(entry(1850));
        var shape = crossing.getCollisionShape(crossing.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO,
            net.minecraft.world.phys.shapes.CollisionContext.empty());
        assertTrue(!shape.isEmpty(), "crossing collision stays the untouched inherited full shape");
        // VoxelShape coordinates are block units: the inherited full cube is 0..1 on every axis.
        assertEquals(0.0, shape.min(net.minecraft.core.Direction.Axis.X), 1.0e-6);
        assertEquals(1.0, shape.max(net.minecraft.core.Direction.Axis.X), 1.0e-6);
        assertEquals(1.0, shape.max(net.minecraft.core.Direction.Axis.Y), 1.0e-6);
    }

    private static MachineBlock blockFor(MachineCatalogEntry entry) {
        var holder = Gt6Blocks.machineBlocks().get(
            net.minecraft.resources.ResourceLocation.parse(entry.id().toString()));
        MachineBlock block = (MachineBlock) holder.get();
        assertEquals(entry.id().toString(), block.entry().id().toString());
        return block;
    }

    private static MachineCatalogEntry entry(int legacyId) {
        return MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.legacyId() == legacyId)
            .findFirst().orElseThrow();
    }
}

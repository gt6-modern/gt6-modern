// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import org.gt6modern.core.multiblock.MultiblockFormationVisuals;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;

/**
 * Platform side of the multiblock formation visual feedback (H03 S10): a one
 * shot particle burst at every part cell when a structure forms, mirroring the
 * legacy {@code MultiTileEntityMultiBlockPart} formation poof. Client-visible
 * formed texture state rides the D145 {@code machine_state} channel from
 * {@link MachineBlockEntity} instead.
 */
public final class MultiblockFormationEffects {

    private MultiblockFormationEffects() {
    }

    /** World-space centers (block corner + 0.5) of the feedback cells, facing-rotated. */
    public static List<double[]> feedbackCenters(BlockPos controllerPos, Direction facing,
                                                 MultiblockStructureDefinition definition) {
        List<double[]> centers = new ArrayList<>();
        for (MultiblockFormationVisuals.Corner cell : MultiblockFormationVisuals.feedbackCells(definition)) {
            BlockPos pos = MultiblockStructureRuntime.offset(controllerPos, facing, cell.dx(), cell.dy(), cell.dz());
            centers.add(new double[] { pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5 });
        }
        return centers;
    }

    /** Spawns the formation burst; server-side only, one puff per feedback cell. */
    public static void spawnFormationParticles(Level level, BlockPos controllerPos, Direction facing,
                                               MultiblockStructureDefinition definition) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (double[] center : feedbackCenters(controllerPos, facing, definition)) {
            serverLevel.sendParticles(
                ParticleTypes.POOF, center[0], center[1], center[2], 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}

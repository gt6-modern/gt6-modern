// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.PushReaction;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class LongDistanceFluidSegmentPhysicalTest {
    private static Stream<Block> segments() {
        return Stream.of("stainless_steel", "tungsten", "adamantium", "draconium").map(material ->
            Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + material)).get());
    }
    @Test void allFourActualSegmentsKeepIronBlockHardness() {
        // BlockLongDistPipe45: delegates to the source iron block, hardness5.
        assertAll(segments().map(block -> () -> assertEquals(5.0F,
            block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))));
    }
    @Test void allFourActualSegmentsKeepSourceExplosionResistance() {
        // BlockLongDistPipe46-48: all overloads return20.
        assertAll(segments().map(block -> () -> assertEquals(20.0F, block.getExplosionResistance())));
    }
    @Test void allFourActualSegmentsCannotBeMovedByPistons() {
        // BlockBaseMachineUpdate48: getMobilityFlag2 is BLOCK, not NORMAL or DESTROY.
        assertAll(segments().map(block -> () -> assertEquals(PushReaction.BLOCK,
            block.defaultBlockState().getPistonPushReaction())));
    }
}

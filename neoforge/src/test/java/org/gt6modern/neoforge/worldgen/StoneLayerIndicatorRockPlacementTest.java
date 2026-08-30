// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerNoDeepSubstitution;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Production-used host/material/atomic placement seam. */
class StoneLayerIndicatorRockPlacementTest {
    @Test
    void airAndReplaceablePlantsAreSurfacesButStoneIsNot() {
        assertTrue(StoneLayerIndicatorRockPlacement.isSurfaceCandidate(
            Blocks.AIR.defaultBlockState()
        ));
        assertTrue(StoneLayerIndicatorRockPlacement.isSurfaceCandidate(
            Blocks.SHORT_GRASS.defaultBlockState()
        ));
        assertFalse(StoneLayerIndicatorRockPlacement.isSurfaceCandidate(
            Blocks.STONE.defaultBlockState()
        ));
    }

    @Test
    void legacyOpaqueGroundFamiliesAreTheOnlyEligibleGroundLane() {
        assertTrue(StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(
            Blocks.DIRT.defaultBlockState(), true, false
        ));
        assertTrue(StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(
            Blocks.SAND.defaultBlockState(), false, true
        ));
        assertTrue(StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(
            Blocks.GRAVEL.defaultBlockState(), false, false
        ));
        assertTrue(StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(
            Blocks.CLAY.defaultBlockState(), false, false
        ));
        assertFalse(StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(
            Blocks.IRON_BLOCK.defaultBlockState(), false, false
        ));
    }

    @Test
    void surfaceMaterialUsesPhysicalLayerRockAndNoDeepSentinel() {
        var sulfur = OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals("granite_sulfur"))
            .findFirst().orElseThrow();
        assertEquals(
            MaterialId.gt6Modern("granite"),
            StoneLayerIndicatorRockPlacement.surfaceMaterial(sulfur, sulfur.material())
        );
        assertEquals(
            StoneLayerNoDeepSubstitution.DEEPSLATE,
            StoneLayerIndicatorRockPlacement.surfaceMaterial(
                sulfur, StoneLayerNoDeepSubstitution.DEEPSLATE
            )
        );
    }

    @Test
    void missingBlockEntityRollsTheWorldMutationBack() {
        AtomicReference<BlockState> state = new AtomicReference<>(Blocks.AIR.defaultBlockState());
        var world = access(state, null);

        assertFalse(StoneLayerIndicatorRockPlacement.placeInitialized(
            world,
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState(),
            MaterialId.gt6Modern("basalt")
        ));
        assertTrue(state.get().isAir());
    }

    @Test
    void rollbackRefusalFailsFastInsteadOfLeavingASilentPayloadlessMarker() {
        AtomicReference<BlockState> state = new AtomicReference<>(Blocks.AIR.defaultBlockState());
        AtomicInteger writes = new AtomicInteger();
        var world = new StoneLayerIndicatorRockPlacement.WorldAccess() {
            @Override
            public BlockState blockState() {
                return state.get();
            }

            @Override
            public boolean setBlock(BlockState next) {
                if (writes.getAndIncrement() == 0) {
                    state.set(next);
                    return true;
                }
                return false;
            }

            @Override
            public StoneLayerIndicatorRockBlockEntity blockEntity() {
                return null;
            }
        };

        assertThrows(IllegalStateException.class, () ->
            StoneLayerIndicatorRockPlacement.placeInitialized(
                world,
                Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState(),
                MaterialId.gt6Modern("basalt")
            )
        );
        assertEquals(2, writes.get(), "placement and rollback must each be attempted exactly once");
        assertSame(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get(), state.get().getBlock());
    }

    @Test
    void supportedPayloadCommitsAndUnsupportedPayloadDoesNotMutate() {
        AtomicReference<BlockState> state = new AtomicReference<>(Blocks.AIR.defaultBlockState());
        StoneLayerIndicatorRockBlockEntity entity = new StoneLayerIndicatorRockBlockEntity(
            BlockPos.ZERO,
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState()
        );
        var world = access(state, entity);
        MaterialId basalt = MaterialId.gt6Modern("basalt");

        assertTrue(StoneLayerIndicatorRockPlacement.placeInitialized(
            world, Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState(), basalt
        ));
        assertSame(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get(), state.get().getBlock());
        assertEquals(basalt, entity.material().orElseThrow());

        state.set(Blocks.AIR.defaultBlockState());
        assertFalse(StoneLayerIndicatorRockPlacement.placeInitialized(
            world,
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState(),
            MaterialId.gt6Modern("abyssal_oat")
        ));
        assertTrue(state.get().isAir());
    }

    private static StoneLayerIndicatorRockPlacement.WorldAccess access(
        AtomicReference<BlockState> state,
        StoneLayerIndicatorRockBlockEntity entity
    ) {
        return new StoneLayerIndicatorRockPlacement.WorldAccess() {
            @Override
            public BlockState blockState() {
                return state.get();
            }

            @Override
            public boolean setBlock(BlockState next) {
                state.set(next);
                return true;
            }

            @Override
            public StoneLayerIndicatorRockBlockEntity blockEntity() {
                return state.get().is(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get())
                    ? entity
                    : null;
            }
        };
    }
}

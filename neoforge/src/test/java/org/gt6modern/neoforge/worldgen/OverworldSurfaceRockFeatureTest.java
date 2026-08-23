// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.junit.jupiter.api.Test;

class OverworldSurfaceRockFeatureTest {
    @Test
    void scanStartsAtTheHeightmapSurfaceAndStopsAtTheHighestWaterBlock() {
        assertEquals(99, OverworldSurfaceRockFeature.upperScanY(100, 320));
        assertEquals(319, OverworldSurfaceRockFeature.upperScanY(400, 320));
        assertEquals(62, OverworldSurfaceRockFeature.lowerScanY(-64, 63));
        assertEquals(48, OverworldSurfaceRockFeature.lowerScanY(48, 32));
    }

    @Test
    void farmlandAndFluidsStopWhileTreesAndNonFullBlocksAreSkipped() {
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.STOP,
            classify(Blocks.FARMLAND)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.STOP,
            classify(Blocks.WATER)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classifyTagged(Blocks.OAK_LOG, true, false)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classifyTagged(Blocks.OAK_LEAVES, false, true)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classify(Blocks.OAK_SLAB)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.CONTACT,
            classify(Blocks.DIRT)
        );
    }

    @Test
    void aboveBlockMustBeDryAndReplaceable() {
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.AIR.defaultBlockState()
        ));
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.SHORT_GRASS.defaultBlockState()
        ));
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.OAK_LEAVES.defaultBlockState(),
            true
        ));
        assertFalse(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.WATER.defaultBlockState()
        ));
        assertFalse(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.STONE.defaultBlockState()
        ));
    }

    @Test
    void composedScanAcceptsEveryReviewedGroundAndSkipsReplaceableCover() {
        Set<Block> reviewedGround = Set.of(Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL);
        for (Block ground : reviewedGround) {
            List<String> calls = new ArrayList<>();
            assertEquals(
                OptionalInt.of(70),
                scan(
                    70,
                    62,
                    320,
                    Map.of(
                        70, Blocks.SHORT_GRASS.defaultBlockState(),
                        69, ground.defaultBlockState()
                    ),
                    reviewedGround,
                    calls
                )
            );
            assertEquals(
                List.of("contact:70", "contact:69", "ground:69", "above:70"),
                calls
            );
        }
    }

    @Test
    void composedScanStopsAtFarmlandFluidOrTheFirstNonGroundContact() {
        Set<Block> reviewedGround = Set.of(Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL);
        for (Block blocker : List.of(Blocks.FARMLAND, Blocks.WATER)) {
            List<String> calls = new ArrayList<>();
            assertEquals(
                OptionalInt.empty(),
                scan(
                    70,
                    62,
                    320,
                    Map.of(
                        70, blocker.defaultBlockState(),
                        69, Blocks.DIRT.defaultBlockState()
                    ),
                    reviewedGround,
                    calls
                )
            );
            assertEquals(List.of("contact:70"), calls);
        }

        List<String> stoneCalls = new ArrayList<>();
        assertEquals(
            OptionalInt.empty(),
            scan(
                70,
                62,
                320,
                Map.of(
                    70, Blocks.STONE.defaultBlockState(),
                    69, Blocks.DIRT.defaultBlockState()
                ),
                reviewedGround,
                stoneCalls
            )
        );
        assertEquals(List.of("contact:70", "ground:70"), stoneCalls);
    }

    @Test
    void composedScanRejectsSolidFluidAndBuildHeightAboveTheGround() {
        Set<Block> reviewedGround = Set.of(Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL);
        for (Block above : List.of(Blocks.STONE, Blocks.WATER)) {
            List<String> calls = new ArrayList<>();
            assertEquals(
                OptionalInt.empty(),
                scan(
                    69,
                    62,
                    320,
                    Map.of(
                        70, above.defaultBlockState(),
                        69, Blocks.DIRT.defaultBlockState()
                    ),
                    reviewedGround,
                    calls
                )
            );
            assertEquals(List.of("contact:69", "ground:69", "above:70"), calls);
        }

        List<String> heightCalls = new ArrayList<>();
        assertEquals(
            OptionalInt.empty(),
            scan(
                319,
                62,
                320,
                Map.of(319, Blocks.DIRT.defaultBlockState()),
                reviewedGround,
                heightCalls
            )
        );
        assertEquals(List.of("contact:319", "ground:319"), heightCalls);
    }

    @Test
    void corePayloadsMapExhaustivelyToBlockStateVariants() {
        assertEquals(
            SurfaceRockVariant.STONE_ROCK,
            OverworldSurfaceRockFeature.variantForPayload(SurfaceRockPayload.STONE_ROCK)
        );
        assertEquals(
            SurfaceRockVariant.FLINT,
            OverworldSurfaceRockFeature.variantForPayload(SurfaceRockPayload.FLINT)
        );
        assertEquals(
            SurfaceRockVariant.METEORIC_IRON_ROCK,
            OverworldSurfaceRockFeature.variantForPayload(
                SurfaceRockPayload.METEORIC_IRON_ROCK
            )
        );
        assertEquals(
            SurfaceRockVariant.METEORIC_IRON_RAW_ORE,
            OverworldSurfaceRockFeature.variantForPayload(
                SurfaceRockPayload.METEORIC_IRON_RAW_ORE
            )
        );
    }

    @Test
    void eligibilityUsesTheDedicatedBiomeTagDecision() {
        assertTrue(OverworldSurfaceRockFeature.isAllowedBiome(true));
        assertFalse(OverworldSurfaceRockFeature.isAllowedBiome(false));
    }

    private static OverworldSurfaceRockFeature.ContactDecision classify(
        net.minecraft.world.level.block.Block block
    ) {
        return OverworldSurfaceRockFeature.classifyContact(
            block.defaultBlockState(),
            EmptyBlockGetter.INSTANCE,
            BlockPos.ZERO
        );
    }

    private static OverworldSurfaceRockFeature.ContactDecision classifyTagged(
        net.minecraft.world.level.block.Block block,
        boolean log,
        boolean leaves
    ) {
        return OverworldSurfaceRockFeature.classifyContact(
            block.defaultBlockState(),
            EmptyBlockGetter.INSTANCE,
            BlockPos.ZERO,
            log,
            leaves
        );
    }

    private static OptionalInt scan(
        int upperBound,
        int lowerBound,
        int maximumBuildHeight,
        Map<Integer, BlockState> states,
        Set<Block> ground,
        List<String> calls
    ) {
        return OverworldSurfaceRockFeature.scanPlacementY(
            upperBound,
            lowerBound,
            maximumBuildHeight,
            y -> {
                calls.add("contact:" + y);
                BlockState state = stateAt(states, y);
                return OverworldSurfaceRockFeature.classifyContact(
                    state,
                    EmptyBlockGetter.INSTANCE,
                    BlockPos.ZERO,
                    state.is(Blocks.OAK_LOG),
                    state.is(Blocks.OAK_LEAVES)
                );
            },
            y -> {
                calls.add("ground:" + y);
                return ground.contains(stateAt(states, y).getBlock());
            },
            y -> {
                calls.add("above:" + y);
                BlockState state = stateAt(states, y);
                return OverworldSurfaceRockFeature.isReplaceableAbove(
                    state,
                    state.is(Blocks.OAK_LEAVES)
                );
            }
        );
    }

    private static BlockState stateAt(Map<Integer, BlockState> states, int y) {
        return states.getOrDefault(y, Blocks.AIR.defaultBlockState());
    }
}

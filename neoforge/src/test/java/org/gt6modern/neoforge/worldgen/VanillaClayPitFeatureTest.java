// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.OverworldColoredClayPits;
import org.gt6modern.core.worldgen.ClayPitColumnScanner;
import org.junit.jupiter.api.Test;

class VanillaClayPitFeatureTest {
    @Test
    void targetResolutionCannotInvokePlacementForUnknownOrAirStates() {
        AtomicInteger mutations = new AtomicInteger();
        for (ResourceLocation invalid : List.of(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "not_registered"),
            ResourceLocation.withDefaultNamespace("air"),
            ResourceLocation.withDefaultNamespace("cave_air"),
            ResourceLocation.withDefaultNamespace("void_air")
        )) {
            assertFalse(ClayPitTargetResolver.placeIfValid(invalid, state -> {
                mutations.incrementAndGet();
                return true;
            }));
        }
        assertEquals(0, mutations.get());

        org.gt6modern.neoforge.registration.Gt6Blocks.coloredClayPitBlocks();
        for (var definition : OverworldColoredClayPits.definitions()) {
            ResourceLocation id = ResourceLocation.parse(definition.targetBlock().toString());
            assertTrue(ClayPitTargetResolver.placeIfValid(id, state -> {
                assertEquals(id, BuiltInRegistries.BLOCK.getKey(state.getBlock()));
                mutations.incrementAndGet();
                return true;
            }));
        }
        assertEquals(4, mutations.get());
    }

    @Test
    void legacyScanBoundsUseTheHighestWaterBlockRatherThanTheFillBoundary() {
        assertEquals(78, VanillaClayPitFeature.upperScanY(320, 63, 16));
        assertEquals(54, VanillaClayPitFeature.lowerScanY(-64, 63, 8));
    }

    @Test
    void scanBoundsStayInsideCustomBuildHeight() {
        assertEquals(79, VanillaClayPitFeature.upperScanY(80, 63, 32));
        assertEquals(48, VanillaClayPitFeature.lowerScanY(48, 63, 32));
    }

    @Test
    void onlyConfiguredPlainsAndSavannaBiomesAreEligible() {
        assertTrue(VanillaClayPitFeature.isAllowedBiome(true));
        assertFalse(VanillaClayPitFeature.isAllowedBiome(false));
    }

    @Test
    void blockClassificationMatchesTheLegacyColumnRules() {
        assertEquals(
            ClayPitColumnScanner.BlockKind.TARGET_CLAY,
            VanillaClayPitFeature.classify(Blocks.CLAY.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.DIRT,
            VanillaClayPitFeature.classify(Blocks.DIRT.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.DIRT,
            VanillaClayPitFeature.classify(Blocks.COARSE_DIRT.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.DIRT,
            VanillaClayPitFeature.classify(Blocks.PODZOL.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.SAND,
            VanillaClayPitFeature.classify(
                Blocks.RED_SAND.defaultBlockState(),
                Blocks.CLAY.defaultBlockState(),
                true,
                false
            )
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.ROCK_OR_GRAVEL,
            VanillaClayPitFeature.classify(
                Blocks.STONE.defaultBlockState(),
                Blocks.CLAY.defaultBlockState(),
                false,
                true
            )
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.NON_SOLID,
            VanillaClayPitFeature.classify(Blocks.AIR.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.NON_SOLID,
            VanillaClayPitFeature.classify(Blocks.OAK_SLAB.defaultBlockState())
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.OTHER_SOLID,
            VanillaClayPitFeature.classify(Blocks.IRON_BLOCK.defaultBlockState())
        );
    }

    @Test
    void onlyTheConfiguredTargetStateCountsAsExistingClay() {
        var brown = org.gt6modern.neoforge.registration.Gt6Blocks.coloredClayPitBlocks()
            .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "brown_clay"
            )).get().defaultBlockState();
        var yellow = org.gt6modern.neoforge.registration.Gt6Blocks.coloredClayPitBlocks()
            .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "yellow_clay"
            )).get().defaultBlockState();

        assertEquals(
            ClayPitColumnScanner.BlockKind.TARGET_CLAY,
            VanillaClayPitFeature.classify(brown, brown)
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.VANILLA_CLAY,
            VanillaClayPitFeature.classify(Blocks.CLAY.defaultBlockState(), brown)
        );
        assertEquals(
            ClayPitColumnScanner.BlockKind.OTHER_SOLID,
            VanillaClayPitFeature.classify(yellow, brown)
        );
    }

    @Test
    void logsLeavesAndGourdsProtectTheFirstDirtLayer() {
        assertTrue(VanillaClayPitFeature.protectsCoveredDirt(
            Blocks.OAK_LOG.defaultBlockState(),
            true,
            false
        ));
        assertTrue(VanillaClayPitFeature.protectsCoveredDirt(
            Blocks.OAK_LEAVES.defaultBlockState(),
            false,
            true
        ));
        assertTrue(VanillaClayPitFeature.protectsCoveredDirt(
            Blocks.PUMPKIN.defaultBlockState(),
            false,
            false
        ));
        assertTrue(VanillaClayPitFeature.protectsCoveredDirt(
            Blocks.MELON.defaultBlockState(),
            false,
            false
        ));
        assertFalse(VanillaClayPitFeature.protectsCoveredDirt(
            Blocks.GRASS_BLOCK.defaultBlockState(),
            false,
            false
        ));
    }
}

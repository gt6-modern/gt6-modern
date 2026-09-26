// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Water-host gate shared by the water-family produce scan and the worldgen
 * hive placement: still and flowing water match (legacy {@code BlockWaterlike}),
 * other fluids never do. The unit-test registry has no datapack tag binding,
 * so the vanilla water fluid tag members are bound here (Gt6StoneLayerFeatureTest
 * pattern) and restored afterwards.
 */
class BumbliaryProduceScanWaterTest {

    @BeforeAll
    static void bindWaterFluidTag() {
        Map<TagKey<Fluid>, List<Holder<Fluid>>> tags = new java.util.HashMap<>();
        tags.put(FluidTags.WATER, List.of(
            BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER),
            BuiltInRegistries.FLUID.wrapAsHolder(Fluids.FLOWING_WATER)));
        BuiltInRegistries.FLUID.bindTags(tags);
    }

    @AfterAll
    static void unbindWaterFluidTag() {
        BuiltInRegistries.FLUID.bindTags(Map.of());
    }

    @Test
    void waterGateAcceptsStillAndFlowingWaterOnly() {
        assertTrue(BumbliaryProduceScan.water(Blocks.WATER.defaultBlockState()));
        assertTrue(BumbliaryProduceScan.water(Blocks.WATER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 5)),
                "flowing water satisfies the water-family queen");
        assertTrue(BumbliaryProduceScan.water(net.minecraft.world.level.block.Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true)),
                "waterlogged hosts carry a water fluid state");
        assertFalse(BumbliaryProduceScan.water(Blocks.LAVA.defaultBlockState()));
        assertFalse(BumbliaryProduceScan.water(Blocks.SAND.defaultBlockState()));
    }
}

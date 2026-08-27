// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class FluidSpringBlockEntityTest {
    @Test void everyCurrentDefinitionResolvesItsRegisteredSourceBlock() {
        List<FluidSpringDefinition> definitions = new ArrayList<>(OverworldFluidSprings.springs());
        definitions.add(NetherLavaSprings.LAVA);
        assertEquals(8, definitions.size());
        for (FluidSpringDefinition definition : definitions) {
            var actual = FluidSpringBlockEntity.sourceBlock(definition);
            var expected = "minecraft".equals(definition.bodyBlock().namespace())
                ? Blocks.LAVA : Gt6Blocks.fluidBodyBlock(definition.bodyBlock());
            assertSame(expected, actual, definition.springId());
            assertNotSame(Blocks.AIR, actual, definition.springId());
        }
    }

    @Test void generatedSourceHasNoItemAndBedrockStrength() {
        var block = Gt6Blocks.FLUID_SPRING.get();
        assertSame(net.minecraft.world.item.Items.AIR, block.asItem());
        assertEquals(-1.0F, block.defaultDestroyTime());
        assertTrue(block.getExplosionResistance() >= 3_600_000.0F);
    }

    @Test void productionMatrixAndFirstLegalDirectionAreLiteral() {
        BlockPos above = new BlockPos(0, 1, 0);
        var states = new HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        states.put(above, Blocks.AIR.defaultBlockState());
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.STONE.defaultBlockState());
        assertNull(FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.WATER.defaultBlockState());
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));

        states.put(above, Blocks.LAVA.defaultBlockState());
        for (var side : List.of(net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
                net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST)) {
            states.put(above.relative(side), Blocks.STONE.defaultBlockState());
        }
        assertNull(FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above.relative(net.minecraft.core.Direction.EAST), Blocks.AIR.defaultBlockState());
        states.put(above.relative(net.minecraft.core.Direction.WEST), Blocks.AIR.defaultBlockState());
        assertEquals(above.relative(net.minecraft.core.Direction.WEST),
            FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above.relative(net.minecraft.core.Direction.NORTH),
            Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        assertEquals(above.relative(net.minecraft.core.Direction.NORTH),
            FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
    }

    @Test void blockEntityHasOnlyTheSpringBlockAndResourcesHaveNoItemModel() throws Exception {
        assertEquals(Set.of(Gt6Blocks.FLUID_SPRING.get()),
            org.gt6modern.neoforge.registration.Gt6BlockEntities.FLUID_SPRING.get().getValidBlocks());
        try (var blockstate = getClass().getClassLoader().getResourceAsStream(
                "assets/gt6modern/blockstates/fluid_spring.json")) {
            assertNotNull(blockstate);
            assertTrue(new String(blockstate.readAllBytes()).contains("gt6modern:block/fluid_spring"));
        }
        assertNull(getClass().getClassLoader().getResource("assets/gt6modern/models/item/fluid_spring.json"));
    }
}

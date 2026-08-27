// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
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
}

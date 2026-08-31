// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class StoneLayerIndicatorRockBlockTest {
    @Test
    void markerIsLowNonCollidingAndHasNoBlockItem() {
        StoneLayerIndicatorRockBlock block = Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get();
        var state = block.defaultBlockState();
        assertEquals(
            4.0 / 16.0,
            state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().getYsize()
        );
        assertTrue(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertTrue(state.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertSame(Items.AIR, block.asItem());
        assertEquals(Set.of(block), Gt6BlockEntities.STONE_LAYER_INDICATOR_ROCK.get().getValidBlocks());
    }

    @Test
    void materialPayloadUsesExistingRockFormAndLegacyFortuneBounds() {
        MaterialId gold = MaterialId.gt6Modern("gold");
        var single = StoneLayerIndicatorRockDrops.single(gold);
        assertEquals(gold, MaterialFormStacks.material(single));
        assertEquals(1, single.getCount());
        assertEquals(4, StoneLayerIndicatorRockDrops.breakStack(gold, 3, 3).getCount());
        assertThrows(
            IllegalArgumentException.class,
            () -> StoneLayerIndicatorRockDrops.breakStack(gold, 3, 4)
        );
        assertTrue(StoneLayerIndicatorRockDrops.supports(MaterialId.gt6Modern("deepslate")));
        assertFalse(StoneLayerIndicatorRockDrops.supports(
            MaterialId.gt6Modern("abyssal_oat")
        ));
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class StoneLayerIndicatorRockBlockEntityTest {
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");

    @Test
    void exactMaterialPersistsAndRetargetingFailsClosed() {
        StoneLayerIndicatorRockBlockEntity entity = entity();
        assertTrue(entity.initialize(BASALT));
        assertFalse(entity.initialize(MaterialId.gt6Modern("gold")));

        CompoundTag saved = entity.savePersistentData(null);
        StoneLayerIndicatorRockBlockEntity restored = entity();
        restored.loadPersistentData(saved, null);
        assertEquals(BASALT, restored.material().orElseThrow());
    }

    @Test
    void malformedUnknownAndUnsupportedPayloadsDoNotReplaceInitializedState() {
        StoneLayerIndicatorRockBlockEntity entity = entity();
        assertTrue(entity.initialize(BASALT));

        for (CompoundTag malformed : new CompoundTag[] {
            tag(2, "gt6modern:gold"),
            tag(1, "missing-colon"),
            tag(1, "gt6modern:abyssal_oat"),
            tag(1, "gt6modern:gold"),
            new CompoundTag()
        }) {
            entity.loadPersistentData(malformed, null);
            assertEquals(BASALT, entity.material().orElseThrow());
        }
    }

    @Test
    void chunkAndBlockEntityUpdatesCarryTheExactPayload() {
        StoneLayerIndicatorRockBlockEntity source = entity();
        assertTrue(source.initialize(BASALT));

        StoneLayerIndicatorRockBlockEntity client = entity();
        client.handleUpdateTag(source.getUpdateTag(null), null);

        assertEquals(BASALT, client.material().orElseThrow());
    }

    private static StoneLayerIndicatorRockBlockEntity entity() {
        return new StoneLayerIndicatorRockBlockEntity(
            BlockPos.ZERO,
            Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState()
        );
    }

    private static CompoundTag tag(int schema, String material) {
        CompoundTag data = new CompoundTag();
        data.putInt("schema", schema);
        data.putString("material", material);
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_stone_layer_indicator_rock", data);
        return root;
    }
}

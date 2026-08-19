// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CatalogMaterialFormBlockEntityTest {
    @Test
    void namespacedMaterialIdentityRoundTripsThroughVersionedPlacedState() {
        var block = Gt6Blocks.catalogFormBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "form_block_solid")
        ).get();
        CatalogMaterialFormBlockEntity original = new CatalogMaterialFormBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        original.setMaterialId("gt6modern:copper");
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, null);

        CatalogMaterialFormBlockEntity restored = new CatalogMaterialFormBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );
        restored.loadAdditional(saved, null);

        assertEquals("gt6modern:copper", restored.materialId());
        assertEquals(1, saved.getInt("schema"));
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialPresentationSyncTest {
    @Test
    void chunkUpdateCarriesPlacedMaterialToTheClient() {
        var block = Gt6Blocks.catalogFormBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "form_block_solid")
        ).get();
        var server = new CatalogMaterialFormBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        server.setMaterialId("gt6modern:copper");
        var client = new CatalogMaterialFormBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        client.handleUpdateTag(server.getUpdateTag(RegistryAccess.EMPTY), RegistryAccess.EMPTY);
        assertEquals("gt6modern:copper", client.materialId(),
            "Chunk synchronization must preserve the material rendered by the placed form");
    }
}

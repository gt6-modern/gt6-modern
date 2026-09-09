// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.ArrayList;
import java.util.Collections;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.CoinPatternMesh;
import org.junit.jupiter.api.Test;

class CoinWorldMeshTest {
    @Test
    void placedPilesUseTheirActualFourByFourCellAndCountHeight() {
        var pattern = Collections.nCopies(16, 0);
        var state = new CoinItemState(1, MaterialId.gt6Modern("copper"), false, pattern, pattern);
        var piles = new ArrayList<>(Collections.nCopies(16, 0));
        piles.set(6, 8); // xcell=1, zcell=2; eight coins occupy half a block high.
        var mesh = CoinPatternMesh.world(state, piles, UnitTextureAtlasSprite.INSTANCE, UnitTextureAtlasSprite.INSTANCE);
        assertFalse(mesh.isEmpty(), "An occupied world pile must emit actual faces");
        float minX = 1, maxX = 0, maxY = 0, minZ = 1, maxZ = 0;
        for (var quad : mesh) for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE;
            float x = Float.intBitsToFloat(quad.getVertices()[offset]);
            float y = Float.intBitsToFloat(quad.getVertices()[offset + 1]);
            float z = Float.intBitsToFloat(quad.getVertices()[offset + 2]);
            minX = Math.min(minX, x); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
        }
        assertEquals(.25F, minX); assertEquals(.5F, maxX); assertEquals(.5F, maxY);
        assertEquals(.5F, minZ); assertEquals(.75F, maxZ);
        piles.set(6, 0);
        assertEquals(0, CoinPatternMesh.world(state, piles, UnitTextureAtlasSprite.INSTANCE,
            UnitTextureAtlasSprite.INSTANCE).size(), "Empty cells must not leave phantom coin geometry");
    }
}

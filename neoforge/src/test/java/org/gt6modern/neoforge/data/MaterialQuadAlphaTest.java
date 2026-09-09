// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.gt6modern.neoforge.client.MaterialQuadAlpha;
import org.junit.jupiter.api.Test;

class MaterialQuadAlphaTest {
    @Test
    void placedMaterialAlphaChangesOnlyBaseVerticesWithoutMutatingTheFamilyTemplate() {
        int[] vertices = new int[IQuadTransformer.STRIDE * 4];
        Arrays.fill(vertices, -1);
        var base = new BakedQuad(vertices, 0, Direction.NORTH, null, true);
        var result = MaterialQuadAlpha.apply(base, 127);
        for (int vertex = 0; vertex < 4; vertex++) {
            int index = vertex * IQuadTransformer.STRIDE + IQuadTransformer.COLOR;
            assertEquals(127, result.getVertices()[index] >>> 24);
            assertEquals(255, base.getVertices()[index] >>> 24);
        }
        var overlay = new BakedQuad(vertices, -1, Direction.NORTH, null, true);
        assertSame(overlay, MaterialQuadAlpha.apply(overlay, 127));
    }
}

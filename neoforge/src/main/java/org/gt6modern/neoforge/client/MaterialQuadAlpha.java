// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.neoforged.neoforge.client.model.IQuadTransformer;

/** BlockColor ignores alpha in ModelBlockRenderer; it belongs in vertex data. */
public final class MaterialQuadAlpha {
    private MaterialQuadAlpha() {
    }

    public static BakedQuad apply(BakedQuad quad, int alpha) {
        if (quad.getTintIndex() != 0 || alpha == 255) return quad;
        if (alpha < 0 || alpha > 255) throw new IllegalArgumentException("Invalid material alpha: " + alpha);
        IQuadTransformer transformer = copy -> {
            int[] vertices = copy.getVertices();
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * IQuadTransformer.STRIDE + IQuadTransformer.COLOR;
                int existingAlpha = vertices[offset] >>> 24;
                vertices[offset] = (vertices[offset] & 0x00ffffff)
                    | ((existingAlpha * alpha / 255) << 24);
            }
        };
        return transformer.process(quad);
    }
}

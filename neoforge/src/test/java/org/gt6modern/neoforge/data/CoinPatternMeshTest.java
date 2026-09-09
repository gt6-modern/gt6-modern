// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.CoinPatternMesh;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.junit.jupiter.api.Test;

class CoinPatternMeshTest {
    // Catches a renderer ignoring the actual typed component or swapping row/bit axes.
    @Test
    void engravingChangesActualTopVerticesAndBothFaceBitsCutAHole() {
        var stack = coin(1, 0);
        var front = topAtOrigin(mesh(stack));
        assertEquals(35 / 64.0F, Float.intBitsToFloat(front.getVertices()[1]));
        CoinItemStateAdapter.write(stack, state("copper", 0, 1));
        assertEquals(34 / 64.0F,
            Float.intBitsToFloat(topAtOrigin(mesh(stack)).getVertices()[1]));
        CoinItemStateAdapter.write(stack, state("copper", 1, 1));
        assertFalse(mesh(stack).stream().anyMatch(CoinPatternMeshTest::isOriginTop));
        assertEquals(255, mesh(stack).stream().filter(q -> q.getDirection() == Direction.UP).count());
    }

    // Catches fixed iron/material colors and stale same-stack component caches.
    @Test
    void materialComponentColorsTheBakedVerticesWithoutASeparateTintHandler() {
        var stack = coin(0, 0);
        var copper = mesh(stack);
        assertFalse(copper.isEmpty(), "Coin must produce actual baked faces");
        assertEquals(0xff5a82ff, copper.getFirst().getVertices()[IQuadTransformer.COLOR]);
        CoinItemStateAdapter.write(stack, state("gold", 0, 0));
        assertEquals(0xff50e6ff, mesh(stack).getFirst().getVertices()[IQuadTransformer.COLOR]);
    }

    private static List<BakedQuad> mesh(ItemStack stack) {
        return CoinPatternMesh.inventory(stack, UnitTextureAtlasSprite.INSTANCE,
            UnitTextureAtlasSprite.INSTANCE);
    }

    private static BakedQuad topAtOrigin(List<BakedQuad> quads) {
        assertFalse(quads.isEmpty(), "Coin pattern must produce actual baked faces");
        return quads.stream().filter(CoinPatternMeshTest::isOriginTop).findFirst().orElseThrow();
    }

    private static boolean isOriginTop(BakedQuad quad) {
        if (quad.getDirection() != Direction.UP) return false;
        float minX = 1, minZ = 1;
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE;
            minX = Math.min(minX, Float.intBitsToFloat(quad.getVertices()[offset]));
            minZ = Math.min(minZ, Float.intBitsToFloat(quad.getVertices()[offset + 2]));
        }
        return minX == 0 && minZ == 0;
    }

    private static ItemStack coin(int front, int back) {
        var stack = new ItemStack(Items.GOLD_NUGGET);
        CoinItemStateAdapter.write(stack, state("copper", front, back));
        return stack;
    }

    private static CoinItemState state(String material, int front, int back) {
        var frontRows = new ArrayList<>(Collections.nCopies(16, 0));
        var backRows = new ArrayList<>(Collections.nCopies(16, 0));
        frontRows.set(0, front);
        backRows.set(0, back);
        return new CoinItemState(1, MaterialId.gt6Modern(material), false, frontRows, backRows);
    }
}

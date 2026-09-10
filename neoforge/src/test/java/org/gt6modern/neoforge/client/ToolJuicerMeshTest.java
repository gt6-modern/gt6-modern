// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class ToolJuicerMeshTest {
    private static final FluidId JUICE = FluidId.parse("gt6modern:fish_oil");
    private static final String PREFIX = "gt6modern:block/legacy/machines/tools/juicer/";

    @Test void sourceWallsFloorAndReamerUseEveryColoredAndOverlaySurfaceWithoutSolidLid() {
        var textures = new TreeSet<String>();
        var quads = ToolJuicerMesh.bake(Optional.empty(), 0xff112233, texture -> {
            textures.add(texture); return UnitTextureAtlasSprite.INSTANCE;
        }, fluid -> { fail("empty Juicer requested a fluid texture"); return null; });
        assertEquals(38, quads.size()); // 12 wall + 2 floor + 5 middle faces, each colored + overlay.
        for (String name : List.of("sides", "insides", "top", "bottom", "middletop", "middleside")) {
            assertTrue(textures.contains(PREFIX + "colored/" + name));
            assertTrue(textures.contains(PREFIX + "overlay/" + name));
        }
        assertEquals(12, textures.size());
        assertEquals(8, quads.stream().filter(q -> q.getDirection() == Direction.UP && coordinate(q, 1) == .25F).count());
        assertEquals(2, quads.stream().filter(q -> q.getDirection() == Direction.UP && coordinate(q, 1) == 7 / 16F).count());
        assertEquals(2, quads.stream().filter(q -> q.getDirection() == Direction.DOWN && coordinate(q, 1) == 0).count());
        assertTrue(quads.stream().noneMatch(q -> coordinate(q, 1) > 7 / 16F));
    }

    @Test void fluidIdentityAddsOnlyItsOwnFixedHeightSurfaceWithoutChangingShell() {
        var requested = new java.util.ArrayList<FluidId>();
        var quads = ToolJuicerMesh.bake(Optional.of(JUICE), 0xff112233,
            texture -> UnitTextureAtlasSprite.INSTANCE, fluid -> {
                requested.add(fluid);
                return new ToolJuicerMesh.FluidSurface(UnitTextureAtlasSprite.INSTANCE, 0xffaabbcc);
            });
        assertEquals(List.of(JUICE), requested);
        assertEquals(39, quads.size());
        var liquid = quads.stream().filter(q -> q.getDirection() == Direction.UP && coordinate(q, 1) == 3 / 16F).toList();
        assertEquals(1, liquid.size());
        assertEquals(.125F, minimum(liquid.getFirst(), 0));
        assertEquals(.875F, maximum(liquid.getFirst(), 2));
        assertEquals(0xffccbbaa, liquid.getFirst().getVertices()[IQuadTransformer.COLOR]);
    }

    @Test void coloredLayersUseVesselTintAndOverlayLayersStayUncolored() {
        var quads = ToolJuicerMesh.bake(Optional.empty(), 0xff112233,
            texture -> UnitTextureAtlasSprite.INSTANCE, fluid -> null);
        assertEquals(19, quads.stream().filter(q -> q.getVertices()[IQuadTransformer.COLOR] == 0xff332211).count());
        assertEquals(19, quads.stream().filter(q -> q.getVertices()[IQuadTransformer.COLOR] == 0xffffffff).count());
    }

    private static float coordinate(BakedQuad quad, int axis) { return Float.intBitsToFloat(quad.getVertices()[axis]); }
    private static float minimum(BakedQuad quad, int axis) {
        float result = Float.POSITIVE_INFINITY;
        int stride = quad.getVertices().length / 4;
        for (int vertex = 0; vertex < 4; vertex++) result = Math.min(result, Float.intBitsToFloat(quad.getVertices()[vertex * stride + axis]));
        return result;
    }
    private static float maximum(BakedQuad quad, int axis) {
        float result = Float.NEGATIVE_INFINITY;
        int stride = quad.getVertices().length / 4;
        for (int vertex = 0; vertex < 4; vertex++) result = Math.max(result, Float.intBitsToFloat(quad.getVertices()[vertex * stride + axis]));
        return result;
    }
}

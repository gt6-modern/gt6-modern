// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.junit.jupiter.api.Test;

class ToolMoldMeshTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    // Missing grid faces or wrong x/z neighbor exposure changes the actual cavity mesh.
    @Test void carvingCornerRemovesItsTopAndExposesTwoNeighbourWalls() {
        assertEquals(95, mesh(false, 0, empty()).size());
        var carved = mesh(false, 1, empty());
        assertEquals(96, carved.size());
        assertEquals(24, carved.stream().filter(q -> q.getDirection() == Direction.UP && y(q) == 3 / 16F).count());
        assertEquals(70, mesh(false, 0x1ffffff, empty()).size());
    }
    // A full-cube fallback fails the hollow walls and open top consumer contract.
    @Test void basinHasFourHollowWallsAndTwoFloorFacesWithoutAnOpaqueLid() {
        var quads = mesh(true, 0, empty());
        assertEquals(14, quads.size());
        assertEquals(4, quads.stream().filter(q -> q.getDirection() == Direction.UP && y(q) == 1).count());
        assertEquals(1, quads.stream().filter(q -> q.getDirection() == Direction.UP && y(q) == 1 / 16F).count());
    }
    // Ignoring content versus output state loses both phase height and material surface.
    @Test void realThermalPhaseControlsOnlyTheContentsSurfaceHeight() {
        var amount = new MoltenMaterialState(COPPER, new MaterialAmount(648648000));
        var hot = new MoldState.Snapshot(1, 1400, Optional.of(amount), Optional.empty(), false);
        var solid = new MoldState.Snapshot(1, 293, Optional.empty(), Optional.of(amount), false);
        var moltenMesh = mesh(false, 0x1ffffff, hot);
        assertEquals(71, moltenMesh.size());
        assertTrue(moltenMesh.stream().anyMatch(q -> q.getDirection() == Direction.UP && Math.abs(y(q) - (3 / 16F - .005F)) < .000001F));
        assertTrue(mesh(false, 0x1ffffff, solid).stream().anyMatch(q -> q.getDirection() == Direction.UP && Math.abs(y(q) - (2 / 16F - .005F)) < .000001F));
        assertEquals(15, mesh(true, 0, hot).size());
        assertTrue(mesh(true, 0, hot).stream().anyMatch(q -> q.getDirection() == Direction.UP && y(q) == 15 / 16F));
    }
    // Vertex color must come from the vessel identity, not a hardcoded neutral shell.
    @Test void copperVesselUsesActualMaterialColorOnBakedVertices() {
        var quads = mesh(false, 0, empty());
        assertFalse(quads.isEmpty());
        assertEquals(0xff5a82ff, quads.getFirst().getVertices()[IQuadTransformer.COLOR]);
    }
    private static float y(BakedQuad quad) { return Float.intBitsToFloat(quad.getVertices()[1]); }
    private static MoldState.Snapshot empty() { return new MoldState.Snapshot(1, 293, Optional.empty(), Optional.empty(), false); }
    private static List<BakedQuad> mesh(boolean basin, int shape, MoldState.Snapshot state) {
        return ToolMoldMesh.bake(basin, shape, COPPER, state, (material, molten) -> UnitTextureAtlasSprite.INSTANCE);
    }
}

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

class ToolMoldSurfaceMeshTest {
    // H02 source surface contract: steel liquid is ff ff14 0a, not its solid gray.
    @Test void moltenSteelUsesItsLiquidColorInActualVertexBytes() {
        assertEquals(0xff0a14ff, contents().getVertices()[IQuadTransformer.COLOR]);
    }
    // The source molten texture is luminous; the vessel itself must not inherit it.
    @Test void moltenContentsCarryFullLightButTheVesselDoesNot() {
        assertEquals(0x00f000f0, contents().getVertices()[IQuadTransformer.UV2]);
        assertEquals(0, mesh().getFirst().getVertices()[IQuadTransformer.UV2]);
    }
    private static BakedQuad contents() {
        return mesh().stream().filter(quad -> quad.getDirection() == Direction.UP
            && Math.abs(Float.intBitsToFloat(quad.getVertices()[1]) - (3 / 16F - .005F)) < .000001F)
            .findFirst().orElseThrow();
    }
    private static List<BakedQuad> mesh() {
        var steel = MaterialId.gt6Modern("steel");
        var state = new MoldState.Snapshot(1, 3000,
            Optional.of(new MoltenMaterialState(steel, new MaterialAmount(648648000))), Optional.empty(), false);
        return ToolMoldMesh.bake(false, 0x1ffffff, steel, state,
            (material, molten) -> UnitTextureAtlasSprite.INSTANCE);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.audit.WorldgenAuditBounds;
import org.gt6modern.neoforge.worldgen.Gt6BedrockOreCatalogs;
import org.junit.jupiter.api.Test;

class Gt6WorldgenAuditTest {
    @Test
    void runtimeAuditResolutionAcceptsTheRegisteredNetherBedrockCatalog() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "nether_bedrock_ores"
        );

        assertTrue(Gt6WorldgenAudit.resolvePlannedVeinCatalog(id).isEmpty());
        assertSame(
            NetherBedrockOres.catalog(),
            Gt6BedrockOreCatalogs.find(id).orElseThrow()
        );
        assertEquals(
            39,
            Gt6BedrockOreCatalogs.find(id).orElseThrow().definitions().size()
        );
    }

    @Test
    void runtimeAuditResolutionRejectsAnUnknownCatalog() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "missing_catalog"
        );

        IllegalStateException failure = assertThrows(
            IllegalStateException.class,
            () -> Gt6WorldgenAudit.resolvePlannedVeinCatalog(id)
        );
        assertEquals(
            "Worldgen audit catalog is not registered: " + id,
            failure.getMessage()
        );
    }

    @Test
    void preparationTraversalIsInclusiveHaloAscendingXThenAscendingZ() {
        WorldgenAuditBounds bounds =
            new WorldgenAuditBounds(0, 0, 0, 0, -64, 320);
        List<String> visited = new ArrayList<>();
        Gt6WorldgenAudit.prepareFeaturesInExpandedBounds(
            bounds,
            (chunkX, chunkZ) -> visited.add(chunkX + "," + chunkZ)
        );

        assertEquals(
            List.of(
                "-1,-1", "-1,0", "-1,1",
                "0,-1", "0,0", "0,1",
                "1,-1", "1,0", "1,1"
            ),
            visited
        );
    }

    @Test
    void preparationTraversalIsInclusiveHaloWithNegativeCoordinates() {
        WorldgenAuditBounds bounds =
            new WorldgenAuditBounds(-1, 0, -1, 0, -64, 320);
        List<String> visited = new ArrayList<>();
        Gt6WorldgenAudit.prepareFeaturesInExpandedBounds(
            bounds,
            (chunkX, chunkZ) -> visited.add(chunkX + "," + chunkZ)
        );

        assertEquals(
            List.of(
                "-2,-2", "-2,-1", "-2,0", "-2,1",
                "-1,-2", "-1,-1", "-1,0", "-1,1",
                "0,-2", "0,-1", "0,0", "0,1",
                "1,-2", "1,-1", "1,0", "1,1"
            ),
            visited
        );
    }
}

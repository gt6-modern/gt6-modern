// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.NetherBedrockOres;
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
}

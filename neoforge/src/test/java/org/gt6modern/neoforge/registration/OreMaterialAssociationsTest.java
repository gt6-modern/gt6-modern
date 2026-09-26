// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.StoneLayerOreHosts;
import org.junit.jupiter.api.Test;

/**
 * G08/G03 review lock: the block → ore-material association also covers the
 * stone-layer carriers (legacy OM.anyassociation over the ore prefixes used
 * by prospectOre/prospectStone).
 */
class OreMaterialAssociationsTest {

    @Test
    void everyStoneLayerCarrierKeepsItsOreMaterial() {
        int covered = 0;
        for (StoneLayerOreHosts.Entry entry : StoneLayerOreHosts.entries()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
            var block = Gt6Blocks.stoneLayerOreBlocks().get(id);
            if (block == null) continue;
            covered++;
            assertEquals(java.util.Optional.of(entry.material()),
                OreMaterialAssociations.materialFor(block.get()),
                () -> "stone-layer carrier lost its material: " + id);
        }
        assertTrue(covered > 0, "no stone-layer carriers were mapped");
        assertEquals(Gt6Blocks.stoneLayerOreBlocks().size(), covered,
            "every registered stone-layer carrier must be associated");
    }

    @Test
    void veinSmallOreCarriersStayMapped() {
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                var block = Gt6Blocks.oreBlocks().get(id);
                assertNotNull(block, () -> "small-ore block missing: " + id);
                assertEquals(java.util.Optional.of(
                    org.gt6modern.core.material.MaterialId.gt6Modern(
                        family.material().id().value().path())),
                    OreMaterialAssociations.materialFor(block.get()),
                    () -> "small-ore carrier lost its material: " + id);
            }
        }
    }
}

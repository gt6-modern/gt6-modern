// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.material.MaterialId;

/**
 * Server-side block → ore-material association for the small-ore and normal
 * ore carriers, mirroring the legacy {@code OM.anyassociation(...)} ore-prefix
 * check used by {@code prospectOre} / {@code prospectStone}
 * (legacy-reference 3703e403, {@code gregapi/block/ToolCompat.java} L382-L436).
 */
public final class OreMaterialAssociations {
    private static volatile Map<Block, MaterialId> ORE_MATERIALS;

    private OreMaterialAssociations() {
    }

    /** The ore material of a registered ore-carrier block, or empty. */
    public static java.util.Optional<MaterialId> materialFor(Block block) {
        return java.util.Optional.ofNullable(oreMaterials().get(block));
    }

    public static Map<Block, MaterialId> oreMaterials() {
        Map<Block, MaterialId> map = ORE_MATERIALS;
        if (map == null) {
            synchronized (OreMaterialAssociations.class) {
                map = ORE_MATERIALS;
                if (map == null) {
                    map = build();
                    ORE_MATERIALS = map;
                }
            }
        }
        return map;
    }

    private static Map<Block, MaterialId> build() {
        Map<Block, MaterialId> map = new HashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            MaterialId material = MaterialId.gt6Modern(family.material().id().value().path());
            for (var id : family.oreIds()) {
                var block = Gt6Blocks.oreBlocks().get(id);
                if (block != null) {
                    map.putIfAbsent(block.get(), material);
                }
            }
        }
        // G08/G03 review: the stone-layer ore carriers (thousands of
        // stone_layer_<host>__<material>[_small]_ore blocks) carry their own
        // ore material and must answer the same OM.anyassociation-style
        // lookup as the vein carriers.
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
            var block = Gt6Blocks.stoneLayerOreBlocks().get(id);
            if (block != null) {
                map.putIfAbsent(block.get(), entry.material());
            }
        }
        return Map.copyOf(map);
    }
}

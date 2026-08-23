// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 7 (D093): one Overworld stone-layer identity of the legacy
 * {@code StoneLayer.LAYERS} list (gregapi/worldgen/StoneLayer.java L136).
 *
 * <p>Legacy layers carry (host block, material, ore table); a layer's
 * selection frequency is its share of list entries - there is no explicit
 * weight, Y band or thickness field (the strata thickness emerges from the
 * noise Y frequency, see {@link StoneLayerNoise}). The modern record keeps the
 * semantic core: the rock material and the host-aware block identities
 * ({@code <rock>} above the deepslate boundary, {@code deepslate_<rock>}
 * below, mirroring the established stone/deepslate ore-block duality). The
 * per-layer {@code StoneLayerOres} inline ore table and the layer-interface
 * conversion-ore map are deferred to task 8; the {@code mNoDeep} deepslate
 * substitution only matters once those exist (no selected layer carries it).</p>
 */
public record StoneLayerDefinition(
    String layerId,
    MaterialId material,
    NamespacedId stoneBlock,
    NamespacedId deepslateBlock
) {
    public StoneLayerDefinition {
        Objects.requireNonNull(layerId, "layerId");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(stoneBlock, "stoneBlock");
        Objects.requireNonNull(deepslateBlock, "deepslateBlock");
        if (layerId.isBlank()) {
            throw new IllegalArgumentException("Stone layer id must not be blank");
        }
        if (!stoneBlock.path().equals(material.value().path())) {
            throw new IllegalArgumentException(
                "Stone layer block path must equal the material path: " + layerId
            );
        }
        if (!deepslateBlock.path().equals("deepslate_" + material.value().path())) {
            throw new IllegalArgumentException(
                "Deepslate layer block path must be deepslate_ + material path: " + layerId
            );
        }
    }
}

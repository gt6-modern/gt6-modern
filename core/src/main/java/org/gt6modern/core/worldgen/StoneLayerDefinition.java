// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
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
 * below, mirroring the established stone/deepslate ore-block duality).</p>
 *
 * <p>T127G task 9 (D096): the record additionally carries the legacy
 * per-layer {@code StoneLayerOres} inline ore table ({@code mOres}, the
 * constructor's varargs; Loader_Worldgen.java L110-L475) as
 * {@link #inlineSites}, and the legacy {@code setNoDeep()} flag
 * ({@code mNoDeep}, StoneLayer.java L131) as {@link #noDeep}. Task F4 adds
 * the explicit {@link #randomSmallGemEligible} capability corresponding to
 * legacy {@code mOreSmall != null}; all currently migrated layers have that
 * carrier. Legacy allowed several list entries to share one rock material -
 * frequency is entry share - and a missing mod host may fall back to a
 * different GT rock without implying {@code mNoDeep} (for example Dolomite
 * on a Limestone host). Duplicate materials and such fallback hosts are legal
 * here; only the layer id must stay unique (it is the audit identity, not the
 * noise index).</p>
 */
public record StoneLayerDefinition(
    String layerId,
    MaterialId material,
    NamespacedId stoneBlock,
    NamespacedId deepslateBlock,
    List<StoneLayerOreSite> inlineSites,
    boolean noDeep,
    boolean randomSmallGemEligible
) {
    public StoneLayerDefinition {
        Objects.requireNonNull(layerId, "layerId");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(stoneBlock, "stoneBlock");
        Objects.requireNonNull(deepslateBlock, "deepslateBlock");
        Objects.requireNonNull(inlineSites, "inlineSites");
        inlineSites = List.copyOf(inlineSites);
        if (layerId.isBlank()) {
            throw new IllegalArgumentException("Stone layer id must not be blank");
        }
        boolean vanillaFallback = stoneBlock.toString().equals("minecraft:stone")
            && deepslateBlock.toString().equals("minecraft:deepslate")
            && material.value().namespace().equals("gt6modern");
        if (!vanillaFallback && !stoneBlock.namespace().equals(material.value().namespace())) {
            throw new IllegalArgumentException(
                "Stone layer material and fallback host must share a namespace: " + layerId
            );
        }
        if (!vanillaFallback && (!deepslateBlock.namespace().equals(stoneBlock.namespace())
            || !deepslateBlock.path().equals("deepslate_" + stoneBlock.path()))) {
            throw new IllegalArgumentException(
                "Deepslate layer block must share the host namespace and use deepslate_ + path: "
                    + layerId
            );
        }
    }

    /** Task 7 (D093) shape: no inline ore table, no mNoDeep flag. */
    public StoneLayerDefinition(
        String layerId,
        MaterialId material,
        NamespacedId stoneBlock,
        NamespacedId deepslateBlock
    ) {
        this(layerId, material, stoneBlock, deepslateBlock, List.of(), false, true);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 7 (D093): the first auditable Overworld slice of the legacy
 * stone-layer list ({@code Loader_Worldgen.java} L110-L475,
 * {@code StoneLayer.LAYERS.add}).
 *
 * <p>Selection rationale (the full list is 123 entries and far beyond one
 * auditable batch): the slice takes 8 rock types that (a) are hosted on GT's
 * own {@code BlocksGT.*} stone blocks with a "bare" own-identity entry (no
 * mod-block host, no inline ore table required for the layer to exist), and
 * (b) cover the three dominant legacy groups - the basaltic (Basalt,
 * Andesite), the chalky (Marble, Limestone) and the granite (GraniteBlack,
 * GraniteRed, Granite, Diorite) sections. Komatiite/Kimberlite (rare
 * ultramafic) and the schist/shale/slate/quartzite tails stay deferred with
 * the next layer batch, as do the ~115 mod-hosted/vanilla-stone entries that
 * collapse to vanilla Stone without their optional 1.7.10 host mods.</p>
 *
 * <p>Order = legacy first-appearance order of the selected own-identity
 * entries (L231 Basalt, L259 Andesite, L278 Marble, L297 Limestone, L342
 * GraniteBlack, L357 GraniteRed, L367 Granite, L384 Diorite). In legacy the
 * list order feeds the noise index mapping, so order is semantic, not
 * cosmetic; with a reduced slice the absolute distribution cannot match
 * legacy (see D093 intentional differences).</p>
 */
public final class OverworldStoneLayers {
    private static final List<StoneLayerDefinition> LAYERS = List.of(
        layer("basalt"),
        layer("andesite"),
        layer("marble"),
        layer("limestone"),
        layer("granite_black"),
        layer("granite_red"),
        layer("granite"),
        layer("diorite")
    );

    private OverworldStoneLayers() {
    }

    /** The ordered layer list; index positions are the noise-index targets. */
    public static List<StoneLayerDefinition> layers() {
        return LAYERS;
    }

    static StoneLayerDefinition layer(String materialPath) {
        return new StoneLayerDefinition(
            materialPath,
            MaterialId.gt6Modern(materialPath),
            NamespacedId.parse("gt6modern:" + materialPath),
            NamespacedId.parse("gt6modern:deepslate_" + materialPath)
        );
    }

    static {
        Set<String> ids = new HashSet<>();
        Set<MaterialId> materials = new HashSet<>();
        for (StoneLayerDefinition definition : LAYERS) {
            if (!ids.add(definition.layerId())) {
                throw new IllegalStateException(
                    "Duplicate stone layer id: " + definition.layerId()
                );
            }
            if (!materials.add(definition.material())) {
                throw new IllegalStateException(
                    "Duplicate stone layer material: " + definition.material()
                );
            }
        }
    }
}

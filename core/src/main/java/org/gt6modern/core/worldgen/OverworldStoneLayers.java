// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;

/**
 * Complete clean-install ordered layers from pinned Loader_Worldgen L110-L472.
 * Each add is one frequency share; repeated hosts/materials remain distinct
 * layer identities. Ore bands retain the established D092 Y remap.
 */
public final class OverworldStoneLayers {
    private static final List<StoneLayerDefinition> LAYERS = CompleteStoneLayers.ordered();

    private OverworldStoneLayers() {}

    public static List<StoneLayerDefinition> layers() {
        return LAYERS;
    }
}

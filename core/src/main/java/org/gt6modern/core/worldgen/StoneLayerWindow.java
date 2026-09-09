// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.material.MaterialId;

/** Exact source-share identities and the shared mNoDeep sentinel in the seven-slot scan. */
public final class StoneLayerWindow {
    private StoneLayerWindow() {}

    public record Slot(StoneLayerDefinition layer, MaterialId material) {}

    public static Slot initial(StoneLayerDefinition layer) {
        return new Slot(layer, StoneLayerNoDeepSubstitution.initialMaterial(layer));
    }

    public static Slot rolling(StoneLayerDefinition layer, int y) {
        return new Slot(layer, StoneLayerNoDeepSubstitution.rollingMaterial(layer, y));
    }

    public static boolean different(Slot first, Slot second) {
        boolean firstDeep = StoneLayerNoDeepSubstitution.isDeepslate(first.material());
        boolean secondDeep = StoneLayerNoDeepSubstitution.isDeepslate(second.material());
        if (firstDeep || secondDeep) {
            return firstDeep != secondDeep;
        }
        return !first.layer().layerId().equals(second.layer().layerId());
    }
}

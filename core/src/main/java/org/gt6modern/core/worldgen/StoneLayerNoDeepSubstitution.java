// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure oracle for legacy {@code StoneLayer.mNoDeep} window substitution.
 *
 * <p>{@code WorldgenStoneLayers.java} does <em>not</em> express this as a
 * simple Y cutoff. Its initial seven scan entries are all substituted when
 * {@code mNoDeep} is set (L75-L78); after every processed block, only the
 * newly appended entry is substituted when its candidate Y is below 24
 * (L193-L196). The material sentinel represents legacy
 * {@code StoneLayer.DEEPSLATE} in the Minecraft-free stratum window.</p>
 */
public final class StoneLayerNoDeepSubstitution {
    /** Stable semantic marker for legacy {@code StoneLayer.DEEPSLATE}. */
    public static final MaterialId DEEPSLATE = MaterialId.gt6Modern("deepslate");

    private StoneLayerNoDeepSubstitution() {
    }

    /** Legacy L75-L78: initial window slots replace every mNoDeep entry. */
    public static MaterialId initialMaterial(StoneLayerDefinition layer) {
        Objects.requireNonNull(layer, "layer");
        return layer.noDeep() ? DEEPSLATE : layer.material();
    }

    /**
     * Legacy L193-L196: a rolling entry replaces mNoDeep only below Y 24.
     */
    public static MaterialId rollingMaterial(StoneLayerDefinition layer, int candidateY) {
        Objects.requireNonNull(layer, "layer");
        return layer.noDeep() && candidateY < 24 ? DEEPSLATE : layer.material();
    }

    public static boolean isDeepslate(MaterialId material) {
        return DEEPSLATE.equals(material);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.AventurineBMaterials;
import org.gt6modern.core.material.JasperColorMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.TigerEyeAMaterials;

/**
 * T127G-W-F4: the random-small-gem fallback in the legacy stone-layer pass
 * ({@code Loader_Worldgen.java L877-L879}, {@code WorldgenStoneLayers.java
 * L112-L116/L165-L169).
 *
 * <p>The ordered candidates are the currently registered subset of the
 * legacy {@code StoneLayer.RANDOM_SMALL_GEM_ORES} list. The loader builds
 * that list by ascending {@code MATERIAL_ARRAY} id; Emerald is its first
 * entry. Although legacy calls {@code UT.Code.select(MT.Emerald, list)}, the
 * replacement is used only for an empty list, and this branch itself requires
 * a non-empty list. Thus the active fixed list starts with Emerald rather than
 * giving it a second weight.</p>
 */
public final class RandomSmallGemOres {
    public static final MaterialId EMERALD = MaterialId.gt6Modern("emerald");

    /** Registered, fixed legacy-id order; do not derive this from a Set. */
    public static final List<MaterialId> MATERIALS = List.of(
        EMERALD,
        MaterialId.gt6Modern("ruby"),
        MaterialId.gt6Modern("balas_ruby"),
        MaterialId.gt6Modern("sapphire"),
        MaterialId.gt6Modern("green_sapphire"),
        MaterialId.gt6Modern("topaz"),
        MaterialId.gt6Modern("blue_topaz"),
        MaterialId.gt6Modern("tanzanite"),
        MaterialId.gt6Modern("red_jasper"),
        MaterialId.gt6Modern("peridot"),
        MaterialId.gt6Modern("opal"),
        MaterialId.gt6Modern("amethyst"),
        MaterialId.gt6Modern("orange_sapphire"),
        MaterialId.gt6Modern("yellow_sapphire"),
        MaterialId.gt6Modern("jade"),
        MaterialId.gt6Modern("aquamarine"),
        MaterialId.gt6Modern("morganite"),
        MaterialId.gt6Modern("spinel"),
        MaterialId.gt6Modern("blue_sapphire"),
        MaterialId.gt6Modern("purple_sapphire"),
        MaterialId.gt6Modern("heliodor"),
        MaterialId.gt6Modern("goshenite"),
        MaterialId.gt6Modern("bixbite"),
        MaterialId.gt6Modern("maxixe"),
        MaterialId.gt6Modern("onyx_red"),
        MaterialId.gt6Modern("onyx_black"),
        MaterialId.gt6Modern("amazonite"),
        MaterialId.gt6Modern("hawk_s_eye"),
        MaterialId.gt6Modern("black_eye"),
        MaterialId.gt6Modern("tiger_iron"),
        MaterialId.gt6Modern("red_fluorite"),
        MaterialId.gt6Modern("pink_fluorite"),
        MaterialId.gt6Modern("blue_fluorite"),
        MaterialId.gt6Modern("green_fluorite"),
        MaterialId.gt6Modern("black_fluorite"),
        MaterialId.gt6Modern("white_fluorite"),
        MaterialId.gt6Modern("yellow_fluorite"),
        MaterialId.gt6Modern("orange_fluorite"),
        MaterialId.gt6Modern("magenta_fluorite"),
        MaterialId.gt6Modern("fluorite"),
        MaterialId.gt6Modern("ocean_jasper"),
        MaterialId.gt6Modern("rainforest_jasper"),
        JasperColorMaterials.BLUE_JASPER.id(),
        JasperColorMaterials.GREEN_JASPER.id(),
        JasperColorMaterials.YELLOW_JASPER.id(),
        TigerEyeAMaterials.TIGER_EYE.id(),
        TigerEyeAMaterials.CAT_S_EYE.id(),
        TigerEyeAMaterials.DRAGON_EYE.id(),
        MaterialId.gt6Modern("brown_aventurine"),
        MaterialId.gt6Modern("yellow_aventurine"),
        MaterialId.gt6Modern("green_aventurine"),
        AventurineBMaterials.BLACK.id(),
        AventurineBMaterials.BLUE.id(),
        AventurineBMaterials.RED.id(),
        MaterialId.gt6Modern("almandine"),
        MaterialId.gt6Modern("andradite"),
        MaterialId.gt6Modern("grossular"),
        MaterialId.gt6Modern("pyrope"),
        MaterialId.gt6Modern("spessartine"),
        MaterialId.gt6Modern("uvarovite")
    );

    private RandomSmallGemOres() {
    }

    @FunctionalInterface
    public interface SmallGemPlacement {
        boolean place(MaterialId material);
    }

    /** The feature RNG stream: only the legacy 1/100 gate may consume it. */
    @FunctionalInterface
    public interface GateRollSource {
        int nextInt(int bound);
    }

    /**
     * A deterministic replacement for legacy {@code CS.RNGSUS}; it is
     * deliberately separate from the worldgen gate stream.
     */
    @FunctionalInterface
    public interface CandidateSelector {
        MaterialId select(int x, int y, int z);
    }

    /**
     * Attempts the legacy fallback after the normal/interface ore pass. The
     * 1/100 gate is deliberately after every non-RNG eligibility check; only
     * {@code gateRolls} consumes the feature worldgen stream. The candidate
     * selector runs only after a hit, and a failed platform placement leaves
     * the caller to perform ordinary host replacement.
     */
    public static boolean tryPlace(
        boolean strataAtMinus1AndPlus1Differ,
        boolean currentLayerHasSmallOre,
        int x,
        int y,
        int z,
        GateRollSource gateRolls,
        CandidateSelector candidateSelector,
        SmallGemPlacement placement
    ) {
        Objects.requireNonNull(gateRolls, "gateRolls");
        Objects.requireNonNull(candidateSelector, "candidateSelector");
        Objects.requireNonNull(placement, "placement");
        if (!strataAtMinus1AndPlus1Differ
            || !currentLayerHasSmallOre) {
            return false;
        }
        if (gateRolls.nextInt(100) != 0) {
            return false;
        }
        return placement.place(candidateSelector.select(x, y, z));
    }
}

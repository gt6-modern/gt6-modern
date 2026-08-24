// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import org.gt6modern.core.material.MaterialId;

/**
 * T127G task 8 (D094): the pure per-block ore-selection core of the legacy
 * stone-layer pass (WorldgenStoneLayers.java L96-L123 and L148-L176),
 * shared by the interior, interface and deepslate branches.
 *
 * <p>Legacy control flow carried over exactly:</p>
 * <ul>
 * <li><b>Interior</b> ({@code tScan[5] == tScan[1]}, i.e. the stratum at
 *     Y+3 equals the stratum at Y-1): iterate the current layer's inline
 *     table; the first site whose band passes, roll passes and biome
 *     passes places {@code tScan[6] == tScan[0] ? normal : small} — the
 *     wide test compares the stratum at Y+4 with the stratum at Y-2.</li>
 * <li><b>Interface</b>: {@code StoneLayer.get(tScan[5], tScan[1])} lookup
 *     on the (Y+3, Y-1) pair; the legacy {@code set} places the small
 *     variant at the band edges (Y == minY || Y == maxY) and otherwise
 *     splits 50/50 between small and normal.</li>
 * <li><b>Roll order</b>: for every site, in list order: band check first,
 *     then exactly one {@code random.nextInt((int)U)} roll (only consumed
 *     when the band passes — short-circuit of StoneLayerOres.java L87),
 *     then the biome check, then placement; a failed placement (missing
 *     block family) falls through to the next site, a successful one wins
 *     and stops the iteration (L100/L106 {@code && ... && break}).</li>
 * </ul>
 *
 * <p>Modern slice (D094): the deepslate special table applies to
 * deepslate-family hosts (the D093(c) host-aware generalization of
 * legacy's mNoDeep Y&lt;24 substitution — legacy gated it on the selected
 * layer carrying {@code setNoDeep()}, and none of the 8 migrated layers
 * does); when no deepslate site fires, selection falls through to the
 * stratum tables so the low-band interface ores are not silently dead in
 * the modern deepslate zone — an intentional difference recorded in
 * D094. The inline in-layer tables of the 8 migrated rocks are empty this
 * batch (deferred), so interior strata currently fall straight through to
 * stone replacement.</p>
 */
public final class StoneLayerOreSelector {
    private StoneLayerOreSelector() {
    }

    /** The host-side placement callback; false = placement failed, keep iterating. */
    public interface OrePlacement {
        boolean place(MaterialId material, boolean small);
    }

    /** The outcome of a successful selection. */
    public record OreChoice(MaterialId material, boolean small) {
    }

    /**
     * Selects and places one ore for a stone-family host block.
     *
     * @param deepslateHost whether the host is deepslate-family (OreBlockResolver
     *                      resolves the ore block host-aware)
     * @param layerAtMinus2 the noise stratum material at Y-2 (legacy {@code tScan[0]})
     * @param layerAtMinus1 the noise stratum material at Y-1 (legacy {@code tScan[1]})
     * @param layerAtPlus3  the noise stratum material at Y+3 (legacy {@code tScan[5]})
     * @param layerAtPlus4  the noise stratum material at Y+4 (legacy {@code tScan[6]})
     * @param y             the block Y
     * @param biomeMatches  whether each biome group is matched by the current biome
     * @param random        the per-feature random source
     */
    public static Optional<OreChoice> select(
        boolean deepslateHost,
        MaterialId layerAtMinus2,
        MaterialId layerAtMinus1,
        MaterialId layerAtPlus3,
        MaterialId layerAtPlus4,
        int y,
        Predicate<StoneLayerBiomeGroup> biomeMatches,
        Random random,
        OrePlacement placement
    ) {
        if (deepslateHost) {
            // D094 generalization: deepslate hosts consult the DEEPSLATE
            // special table with the wide interior/small decision taken
            // from the rock strata window (mirroring the legacy
            // substitution-boundary behavior where the window mixed
            // DEEPSLATE and rock identities).
            Optional<OreChoice> deepslate = runSites(
                StoneLayerOreTables.DEEPSLATE_SITES,
                layerAtMinus2,
                layerAtPlus4,
                false,
                y,
                biomeMatches,
                random,
                placement
            );
            if (deepslate.isPresent()) {
                return deepslate;
            }
            // Fall through to the stratum tables (D094 intentional
            // difference; see class doc).
        }
        if (layerAtPlus3.equals(layerAtMinus1)) {
            // Interior of a stratum: the inline table of the current layer
            // (empty for all 8 migrated rocks this batch).
            return Optional.empty();
        }
        List<StoneLayerOreSite> sites = StoneLayerOreTables.interfaceSites(layerAtPlus3, layerAtMinus1);
        if (sites.isEmpty()) {
            return Optional.empty();
        }
        return runSites(sites, layerAtMinus2, layerAtPlus4, true, y, biomeMatches, random, placement);
    }

    private static Optional<OreChoice> runSites(
        List<StoneLayerOreSite> sites,
        MaterialId layerAtMinus2Wide,
        MaterialId layerAtPlus4,
        boolean interfaceSet,
        int y,
        Predicate<StoneLayerBiomeGroup> biomeMatches,
        Random random,
        OrePlacement placement
    ) {
        for (StoneLayerOreSite site : sites) {
            // StoneLayerOres.java L87 short-circuit order: band, roll,
            // biome. The roll is consumed only when the band passes.
            if (!site.bandContains(y)) {
                continue;
            }
            int roll = random.nextInt((int) StoneLayerOreSite.CHANCE_DENOMINATOR);
            if (roll >= StoneLayerOreSite.chanceOf(site.chanceDivisor())) {
                continue;
            }
            if (!site.isBiomeAgnostic()
                && site.biomes().stream().noneMatch(biomeMatches)) {
                continue;
            }
            boolean small = interfaceSet
                ? (site.isBandEdge(y) || random.nextBoolean())
                : !layerAtPlus4.equals(layerAtMinus2Wide);
            if (placement.place(site.material(), small)) {
                return Optional.of(new OreChoice(site.material(), small));
            }
        }
        return Optional.empty();
    }
}

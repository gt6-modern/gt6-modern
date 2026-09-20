// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import org.gt6modern.core.material.MaterialId;

/**
 * T127G task 8 (D095): the pure per-block ore-selection core of the legacy
 * stone-layer pass (WorldgenStoneLayers.java L96-L123 and L148-L176),
 * shared by the interior, interface and deepslate branches.
 *
 * <p>Stratum-window semantics (fix-round B-1): the legacy processing-time
 * invariant is {@code tScan[k] = L(Y+k-3)} (L75-78 initialize at k-2 with
 * the loop starting at tY=1; L193-194's roll injects L(tY+4), the Y'+3
 * slot of the next block). Therefore {@code tScan[3] = L(Y)},
 * {@code tScan[1] = L(Y-2)}, {@code tScan[5] = L(Y+2)},
 * {@code tScan[0] = L(Y-3)} and {@code tScan[6] = L(Y+3)}.</p>
 *
 * <p>Legacy control flow carried over exactly:</p>
 * <ul>
 * <li><b>Interior</b> ({@code tScan[5] == tScan[1]}, i.e. the stratum at
 *     Y+2 equals the stratum at Y-2 — a symmetric comparison): iterate the
 *     current layer's inline table; the first site whose band passes, roll
 *     passes and biome passes places {@code tScan[6] == tScan[0] ? normal
 *     : small} — the wide test compares the stratum at Y+3 with the
 *     stratum at Y-3.</li>
 * <li><b>Interface</b>: {@code StoneLayer.get(tScan[5], tScan[1])} lookup
 *     on the (Y+2, Y-2) pair; the legacy {@code set} places the small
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
 * <p>Modern slice (D095): the deepslate special table applies to
 * deepslate-family hosts (the D093(c) host-aware generalization of
 * legacy's mNoDeep Y&lt;24 substitution). D118 additionally restores the
 * original trigger whenever the current stratum-window slot is the
 * DEEPSLATE sentinel produced by a migrated {@code setNoDeep()} layer.
 * When no deepslate site fires, selection falls through to the
 * stratum tables so the low-band interface ores are not silently dead in
 * the modern deepslate zone — an intentional difference recorded in
 * D095. Task 9 (D096) fills the interior branch: the migrated inline
 * in-layer tables run exactly like the legacy {@code tScan[3].mOres}
 * iteration (wide-window small/normal decision, no band-edge rule);
 * P12-G04 supplies every clean-install inline table. Source shares without
 * inline sites keep empty tables and fall through to stone replacement.</p>
 */
public final class StoneLayerOreSelector {
    private StoneLayerOreSelector() {
    }

    /** Exact source-share window; material identity is used only for interface table lookup. */
    public static Optional<OreChoice> selectWindow(boolean deepslateSites,
        StoneLayerWindow.Slot[] window, List<StoneLayerOreSite> inlineSites, int y,
        Predicate<StoneLayerBiomeGroup> biomeMatches, Random random, OrePlacement placement) {
        return selectWindow(deepslateSites, window, inlineSites, y, biomeMatches,
            random, placement, StoneLayerOreSettings.DEFAULT);
    }

    public static Optional<OreChoice> selectWindow(boolean deepslateSites,
        StoneLayerWindow.Slot[] window, List<StoneLayerOreSite> inlineSites, int y,
        Predicate<StoneLayerBiomeGroup> biomeMatches, Random random, OrePlacement placement,
        StoneLayerOreSettings settings) {
        boolean wideSame = !StoneLayerWindow.different(window[0], window[6]);
        if (deepslateSites) {
            var selected = runSites(settings.deepslateSites(), wideSame, false,
                y, biomeMatches, random, placement);
            if (selected.isPresent()) return selected;
        }
        if (!StoneLayerWindow.different(window[1], window[5])) {
            return runSites(inlineSites, wideSame, false, y, biomeMatches, random, placement);
        }
        return runSites(settings.interfaceSites(window[5].material(), window[1].material()),
            wideSame, true, y, biomeMatches, random, placement);
    }

    /** The host-side placement callback; false = placement failed, keep iterating. */
    public interface OrePlacement {
        boolean place(MaterialId material, boolean small);

        /** Site-aware runtime path; old callers keep material-only behavior. */
        default boolean place(StoneLayerOreSite site, boolean small) {
            return place(site.material(), small);
        }
    }

    /** The outcome of a successful selection. */
    public record OreChoice(
        MaterialId material,
        boolean small,
        boolean generateIndicators
    ) {
    }

    /**
     * Selects and places one ore for a stone-family host block.
     *
     * @param deepslateSites whether the DEEPSLATE special table applies,
     *                       either through the physical host generalization
     *                       or the current mNoDeep sentinel
     * @param layerAtMinus3 the noise stratum material at Y-3 (legacy {@code tScan[0]})
     * @param layerAtMinus2 the noise stratum material at Y-2 (legacy {@code tScan[1]})
     * @param layerAtPlus2  the noise stratum material at Y+2 (legacy {@code tScan[5]})
     * @param layerAtPlus3  the noise stratum material at Y+3 (legacy {@code tScan[6]})
     * @param inlineSites   the current layer's inline ore table (legacy
     *                      {@code tScan[3].mOres}; task 9 (D096) migrated
     *                      tables - empty entries fall straight through)
     * @param y             the block Y
     * @param biomeMatches  whether each biome group is matched by the current biome
     * @param random        the per-feature random source
     */
    public static Optional<OreChoice> select(
        boolean deepslateSites,
        MaterialId layerAtMinus3,
        MaterialId layerAtMinus2,
        MaterialId layerAtPlus2,
        MaterialId layerAtPlus3,
        List<StoneLayerOreSite> inlineSites,
        int y,
        Predicate<StoneLayerBiomeGroup> biomeMatches,
        Random random,
        OrePlacement placement
    ) {
        if (deepslateSites) {
            // D095 generalization: deepslate hosts consult the DEEPSLATE
            // special table with the wide interior/small decision taken
            // from the rock strata window (mirroring the legacy
            // substitution-boundary behavior where the window mixed
            // DEEPSLATE and rock identities).
            Optional<OreChoice> deepslate = runSites(
                StoneLayerOreTables.DEEPSLATE_SITES,
                layerAtMinus3.equals(layerAtPlus3),
                false,
                y,
                biomeMatches,
                random,
                placement
            );
            if (deepslate.isPresent()) {
                return deepslate;
            }
            // Fall through to the stratum tables (D095 intentional
            // difference; see class doc).
        }
        if (layerAtPlus2.equals(layerAtMinus2)) {
            // Interior of a stratum: the inline table of the current layer
            // (legacy WorldgenStoneLayers.java L152-L157; the migrated
            // source tables; bare source entries have no inline sites).
            return runSites(
                inlineSites,
                layerAtMinus3.equals(layerAtPlus3),
                false,
                y,
                biomeMatches,
                random,
                placement
            );
        }
        List<StoneLayerOreSite> sites = StoneLayerOreTables.interfaceSites(layerAtPlus2, layerAtMinus2);
        if (sites.isEmpty()) {
            return Optional.empty();
        }
        return runSites(sites, layerAtMinus3.equals(layerAtPlus3), true,
            y, biomeMatches, random, placement);
    }

    private static Optional<OreChoice> runSites(
        List<StoneLayerOreSite> sites,
        boolean wideSame,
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
            boolean small = site.explicitBlock().isEmpty() && (interfaceSet
                ? (site.isBandEdge(y) || random.nextBoolean())
                : !wideSame);
            if (placement.place(site, small)) {
                return Optional.of(new OreChoice(
                    site.material(), small, site.generateIndicators()
                ));
            }
        }
        return Optional.empty();
    }
}

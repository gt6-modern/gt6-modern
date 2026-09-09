// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;

/**
 * T127G task 8 (D094): one legacy {@code StoneLayerOres} assignment
 * (gregapi/worldgen/StoneLayerOres.java L37-118).
 *
 * <p>Legacy semantics carried over verbatim:</p>
 * <ul>
 * <li>chance is "X of U" with {@code U = 648648000} (CS.java L120): the
 *     per-block check rolls {@code random.nextInt((int)U) < mChance} with
 *     {@code mChance = UT.Code.bind(1, U, aChance)}; every legacy
 *     constructor chance is {@code U/n}, stored here as the divisor n and
 *     re-derived by {@link #chanceOf(int)} with the same integer-floor
 *     division as the legacy constant table;</li>
 * <li>the Y band is inclusive on both ends and self-normalizing
 *     (StoneLayerOres.java L82, L87);</li>
 * <li>an empty biome-group set is biome-agnostic
 *     ({@code mTargetBiomes.isEmpty() || contains(biome)},
 *     StoneLayerOres.java L87);</li>
 * <li>{@code generateIndicators} feeds the surface indicator-rock feature
 *     (WorldgenStoneLayers.java L92/L101/L107/L154/L160); only a successfully
 *     placed site updates the column's remembered ore payload.</li>
 * </ul>
 *
 * <p>Y bands follow the established D092 remap {@code y' = y - 64} with the
 * bottom clamped at -60 (1.7.10 0..255 band to the 1.21.1 signed band);
 * both clamp and remap are applied by the catalog constructors, not here.</p>
 */
public record StoneLayerOreSite(
    MaterialId material,
    int chanceDivisor,
    int minimumYInclusive,
    int maximumYInclusive,
    Set<StoneLayerBiomeGroup> biomes,
    boolean generateIndicators,
    java.util.Optional<org.gt6modern.core.registry.NamespacedId> explicitBlock
) {
    /** Legacy {@code U} (CS.java L120): the chance denominator. */
    public static final long CHANCE_DENOMINATOR = 648_648_000L;

    public StoneLayerOreSite {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(explicitBlock, "explicitBlock");
        Objects.requireNonNull(biomes, "biomes");
        if (chanceDivisor < 1) {
            throw new IllegalArgumentException("Chance divisor must be positive");
        }
        if (chanceOf(chanceDivisor) < 1L) {
            throw new IllegalArgumentException(
                "Chance divisor " + chanceDivisor + " floors to zero (legacy bind lower bound is 1)"
            );
        }
        if (minimumYInclusive > maximumYInclusive) {
            throw new IllegalArgumentException("Y band must be normalized (min <= max)");
        }
        biomes = Set.copyOf(biomes);
    }

    public StoneLayerOreSite(MaterialId material, int chanceDivisor,
        int minimumYInclusive, int maximumYInclusive, Set<StoneLayerBiomeGroup> biomes,
        boolean generateIndicators) {
        this(material, chanceDivisor, minimumYInclusive, maximumYInclusive,
            biomes, generateIndicators, java.util.Optional.empty());
    }

    /**
     * The legacy constant-table derivation of {@code U/n} chances: integer
     * division exactly as the compiled {@code CS.java} constants
     * (e.g. {@code U128 = U/128 = 5067562}).
     */
    public static long chanceOf(int divisor) {
        return CHANCE_DENOMINATOR / divisor;
    }

    /** Legacy {@code check} band predicate (StoneLayerOres.java L87). */
    public boolean bandContains(int y) {
        return y >= minimumYInclusive && y <= maximumYInclusive;
    }

    /**
     * Legacy interface-ore {@code set} band-edge rule (StoneLayerOres.java
     * L100): the first and last Y of the band always place the small
     * variant; the interior splits 50/50.
     */
    public boolean isBandEdge(int y) {
        return y == minimumYInclusive || y == maximumYInclusive;
    }

    public boolean isBiomeAgnostic() {
        return biomes.isEmpty();
    }
}

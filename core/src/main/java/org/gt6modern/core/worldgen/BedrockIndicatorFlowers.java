// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/**
 * The 17 flower identities referenced by the 33 active GEN_FLOOR bedrock-ore
 * definitions (Loader_Worldgen.java L725-L757).
 *
 * <p>Legacy exposed two metadata blocks. Modern registry identities are split
 * per used metadata value so a placed flower remains unambiguous without
 * persisting a numeric block metadata ordinal. The palette/meta pair remains
 * the lookup key and therefore stays lossless.</p>
 */
public final class BedrockIndicatorFlowers {
    private static final BedrockOreDefinition.IndicatorFlower.Palette A =
        BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A;
    private static final BedrockOreDefinition.IndicatorFlower.Palette B =
        BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_B;

    private static final List<BedrockIndicatorFlower> DEFINITIONS = List.of(
        flower(A, 0, "altered_andesite_buckwheat", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 1, "crosby_buckwheat", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 2, "alpine_catchfly", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 3, "viola_calaminaria", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 4, "thlaspi_lereschianum", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 5, "tufted_evening_primrose", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 6, "narcissus_sheldonia", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 7, "orechid", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(A, 9, "vindicator_flower", BedrockIndicatorFlower.GroundKind.PLAINS),
        flower(B, 0, "artemisia_tridentata", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 1, "atriplex_canescens", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 2, "desert_trumpet", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 3, "becium_homblei", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 4, "princes_plume", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 5, "thompsons_locoweed", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 6, "pandanus_candelabrum", BedrockIndicatorFlower.GroundKind.DESERT),
        flower(B, 7, "tungstus", BedrockIndicatorFlower.GroundKind.DESERT)
    );
    private static final Map<BedrockOreDefinition.IndicatorFlower, BedrockIndicatorFlower>
        BY_LEGACY_IDENTITY = index();

    private BedrockIndicatorFlowers() {
    }

    public static List<BedrockIndicatorFlower> definitions() {
        return DEFINITIONS;
    }

    public static Optional<BedrockIndicatorFlower> find(
        BedrockOreDefinition.IndicatorFlower legacyIdentity
    ) {
        return Optional.ofNullable(BY_LEGACY_IDENTITY.get(legacyIdentity));
    }

    private static BedrockIndicatorFlower flower(
        BedrockOreDefinition.IndicatorFlower.Palette palette,
        int meta,
        String path,
        BedrockIndicatorFlower.GroundKind groundKind
    ) {
        return new BedrockIndicatorFlower(
            new BedrockOreDefinition.IndicatorFlower(palette, meta),
            NamespacedId.parse("gt6modern:bedrock_indicator_" + path),
            groundKind
        );
    }

    private static Map<BedrockOreDefinition.IndicatorFlower, BedrockIndicatorFlower> index() {
        Map<BedrockOreDefinition.IndicatorFlower, BedrockIndicatorFlower> indexed =
            new LinkedHashMap<>();
        for (BedrockIndicatorFlower definition : DEFINITIONS) {
            BedrockIndicatorFlower duplicate = indexed.putIfAbsent(
                definition.legacyIdentity(), definition
            );
            if (duplicate != null) {
                throw new IllegalStateException(
                    "Duplicate bedrock indicator flower identity: "
                        + definition.legacyIdentity()
                );
            }
        }
        return Map.copyOf(indexed);
    }
}

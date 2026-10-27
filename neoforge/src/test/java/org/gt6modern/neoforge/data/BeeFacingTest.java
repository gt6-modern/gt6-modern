// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.gt6modern.neoforge.block.BumblelyzerBlock;
import org.gt6modern.neoforge.client.BeeBlockColors;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * D187: the five Bumblelyzer tiers are directional and their colored layer is tinted.
 *
 * <p>Both assertions exist because Codex reproduced the opposite on #457: the model pinned
 * {@code front} to the north face while the block had no facing property, and the greyscale
 * {@code colored/*} masks were emitted without a {@code tintindex} and with no colour
 * handler, so all five voltage tiers rendered identically.</p>
 *
 * <p>The Bumbliary and Bumble Hive families are out of scope here: their art sets are not
 * imported on this branch, so they still render a placeholder with no mask to tint.</p>
 */
class BeeFacingTest {

    /** facing -> expected y rotation, exactly the four horizontals. */
    private static final Map<String, Integer> EXPECTED = new LinkedHashMap<>();

    static {
        EXPECTED.put("north", 0);
        EXPECTED.put("east", 90);
        EXPECTED.put("south", 180);
        EXPECTED.put("west", 270);
    }

    private static final String[] TIERS = {
        "bumblelyzer", "bumblelyzer_tier_2", "bumblelyzer_tier_3",
        "bumblelyzer_tier_4", "bumblelyzer_tier_5",
    };

    @Test
    void everyTierBlockstateHasExactlyTheFourHorizontalVariants() {
        for (String tier : TIERS) {
            JsonObject variants = BumbliaryAssetsProvider.blockstateJson(tier)
                .getAsJsonObject("variants");
            assertEquals(EXPECTED.size(), variants.size(),
                tier + " must expose exactly the four horizontal facings");

            for (var expected : EXPECTED.entrySet()) {
                String key = "facing=" + expected.getKey();
                assertTrue(variants.has(key), tier + " is missing variant " + key);
                JsonObject variant = variants.getAsJsonObject(key);
                int y = variant.has("y") ? variant.get("y").getAsInt() : 0;
                assertEquals(expected.getValue().intValue(), y,
                    tier + " rotates " + key + " by the wrong amount");
            }
            assertFalse(variants.has(""), tier + " must not keep the unrotated empty variant");
            assertFalse(variants.has("facing=up"), tier + " must not face vertically");
            assertFalse(variants.has("facing=down"), tier + " must not face vertically");
        }
    }

    @Test
    void onlyTheBasePassIsTinted() {
        JsonObject model = BumbliaryAssetsProvider.layeredBlockModelJson("basicmachines/bumblelyzer");
        int baseTinted = 0;
        int overlayTinted = 0;
        boolean sawOverlay = false;
        for (var element : model.getAsJsonArray("elements")) {
            JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
            boolean overlay = faces.entrySet().stream()
                .anyMatch(face -> face.getValue().getAsJsonObject().get("texture")
                    .getAsString().startsWith("#overlay_"));
            sawOverlay |= overlay;
            for (var face : faces.entrySet()) {
                if (!face.getValue().getAsJsonObject().has("tintindex")) {
                    continue;
                }
                assertEquals(0, face.getValue().getAsJsonObject().get("tintindex").getAsInt(),
                    "tint index must be 0 for the base pass");
                if (overlay) {
                    overlayTinted++;
                } else {
                    baseTinted++;
                }
            }
        }
        assertEquals(6, baseTinted, "all six base faces are tinted");
        assertTrue(sawOverlay, "the tier model must still have an overlay element");
        assertEquals(0, overlayTinted, "the overlay pass must stay untinted");
    }

    @Test
    void theFiveTiersGetDistinctMaterialColours() {
        var tiers = Gt6Blocks.BUMBLELYZERS;
        assertEquals(5, tiers.size(), "five Bumblelyzer voltage tiers");
        Set<Integer> seen = new LinkedHashSet<>();
        for (var holder : tiers) {
            int colour = BeeBlockColors.tint(holder.get());
            assertNotEquals(0xFFFF00FF, colour,
                "tier " + ((BumblelyzerBlock) holder.get()).tier()
                    + " resolved to the unknown-material magenta");
            seen.add(colour);
        }
        assertEquals(5, seen.size(),
            "the five tiers map to five distinct materials, so their tints must differ");
    }

    @Test
    void onlyTheTierFamilyIsRegisteredForTinting() {
        assertEquals(5, BeeBlockColors.tintedBlocks().size(),
            "only the five Bumblelyzer tiers carry an imported greyscale mask");
        assertEquals(0xFFFFFFFF, BeeBlockColors.tint(Gt6Blocks.BUMBLE_HIVE.get()),
            "the hive has no imported mask on this branch, so it must stay untinted");
        assertEquals(0xFFFFFFFF, BeeBlockColors.tint(Gt6Blocks.BUMBLIARY.get()),
            "the bumbliary has no imported mask on this branch, so it must stay untinted");
    }
}

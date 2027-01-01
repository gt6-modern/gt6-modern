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
import org.gt6modern.neoforge.block.BumblelyzerVisualState;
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

    /** Literal legacy mapping, independent of the enum methods the provider calls. */
    private static final Map<BumblelyzerVisualState, String> STATE_NAME = new LinkedHashMap<>();
    private static final Map<BumblelyzerVisualState, String> STATE_MODEL_SUFFIX = new LinkedHashMap<>();
    private static final Map<BumblelyzerVisualState, String> STATE_OVERLAY = new LinkedHashMap<>();

    static {
        STATE_NAME.put(BumblelyzerVisualState.IDLE, "idle");
        STATE_NAME.put(BumblelyzerVisualState.RUNNING, "running");
        STATE_NAME.put(BumblelyzerVisualState.ACTIVE, "active");
        STATE_MODEL_SUFFIX.put(BumblelyzerVisualState.IDLE, "");
        STATE_MODEL_SUFFIX.put(BumblelyzerVisualState.RUNNING, "_running");
        STATE_MODEL_SUFFIX.put(BumblelyzerVisualState.ACTIVE, "_active");
        STATE_OVERLAY.put(BumblelyzerVisualState.IDLE, "overlay");
        STATE_OVERLAY.put(BumblelyzerVisualState.RUNNING, "overlay_running");
        STATE_OVERLAY.put(BumblelyzerVisualState.ACTIVE, "overlay_active");
    }

    @Test
    void everyTierBlockstateCoversFourFacingsAndThreeVisualStates() {
        int expectedVariants = EXPECTED.size() * BumblelyzerVisualState.values().length;
        for (String tier : TIERS) {
            JsonObject variants = BumbliaryAssetsProvider.blockstateJson(tier)
                .getAsJsonObject("variants");
            assertEquals(expectedVariants, variants.size(),
                tier + " must expose every horizontal facing and visual state");

            for (var expected : EXPECTED.entrySet()) {
                for (BumblelyzerVisualState state : BumblelyzerVisualState.values()) {
                    String key = "facing=" + expected.getKey()
                        + ",machine_state=" + STATE_NAME.get(state);
                    assertTrue(variants.has(key), tier + " is missing variant " + key);
                    JsonObject variant = variants.getAsJsonObject(key);
                    int y = variant.has("y") ? variant.get("y").getAsInt() : 0;
                    assertEquals(expected.getValue().intValue(), y,
                        tier + " rotates " + key + " by the wrong amount");
                    String expectedModel = "gt6modern:block/" + tier
                        + STATE_MODEL_SUFFIX.get(state);
                    assertEquals(expectedModel, variant.get("model").getAsString(),
                        tier + " selects the wrong model for " + STATE_NAME.get(state));
                }
            }
            assertFalse(variants.has(""), tier + " must not keep the unrotated empty variant");
            assertFalse(variants.has("facing=north"),
                tier + " must qualify every facing with machine_state");
            assertFalse(variants.has("facing=up"), tier + " must not face vertically");
            assertFalse(variants.has("facing=down"), tier + " must not face vertically");
        }
    }

    @Test
    void onlyTheBasePassIsTinted() {
        for (BumblelyzerVisualState state : BumblelyzerVisualState.values()) {
            JsonObject model = BumbliaryAssetsProvider.layeredBlockModelJson(
                "basicmachines/bumblelyzer", state);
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
            assertEquals(6, baseTinted, state + ": all six base faces are tinted");
            assertTrue(sawOverlay, state + ": the tier model must still have an overlay element");
            assertEquals(0, overlayTinted, state + ": the overlay pass must stay untinted");
        }
    }

    @Test
    void bumblelyzerStateModelsUseLegacyOverlayDirectories() {
        for (BumblelyzerVisualState state : BumblelyzerVisualState.values()) {
            JsonObject textures = BumbliaryAssetsProvider.layeredBlockModelJson(
                "basicmachines/bumblelyzer", state).getAsJsonObject("textures");
            for (String leaf : new String[] {"bottom", "top", "front", "back", "left", "right"}) {
                assertEquals("gt6modern:block/machine/basicmachines/bumblelyzer/colored/" + leaf,
                    textures.get(leaf).getAsString(), state + " base " + leaf);
                assertEquals("gt6modern:block/machine/basicmachines/bumblelyzer/"
                    + STATE_OVERLAY.get(state) + "/" + leaf,
                    textures.get("overlay_" + leaf).getAsString(), state + " overlay " + leaf);
            }
        }
    }

    @Test
    void bumblelyzerBlockDeclaresMachineStateWithIdleDefault() {
        assertEquals("machine_state", BumblelyzerBlock.VISUAL_STATE.getName());
        var defaults = Gt6Blocks.BUMBLELYZERS.get(0).get().defaultBlockState();
        assertEquals(BumblelyzerVisualState.IDLE, defaults.getValue(BumblelyzerBlock.VISUAL_STATE));
        assertEquals(12, defaults.getBlock().getStateDefinition().getPossibleStates().size(),
            "four horizontal facings times three visual states");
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

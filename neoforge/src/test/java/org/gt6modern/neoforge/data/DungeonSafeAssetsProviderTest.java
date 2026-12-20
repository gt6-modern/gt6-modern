// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * #483: {@code dungeon_safe} is registered but used to have no resources at all, so a real
 * client logged {@code missing model for variant} for every one of its chest states.
 *
 * <p>The assertions here deliberately cover both halves: the provider emits the right thing,
 * and the committed generated files are that same thing. Checking only the provider would
 * stay green if datagen never wrote the files — exactly the failure that produced the bug.</p>
 */
class DungeonSafeAssetsProviderTest {
    /** ChestBlock: four horizontal facings × three chest types × waterlogged. */
    private static final int EXPECTED_VARIANTS = 4 * 3 * 2;

    @Test
    void blockstateCoversEveryChestBlockState() {
        JsonObject state = DungeonSafeAssetsProvider.blockstate();
        JsonObject variants = state.getAsJsonObject("variants");
        assertEquals(EXPECTED_VARIANTS, variants.size(),
            "every chest state must have a variant, or the client logs a missing model");

        // Enumerate the real block's states and require each one to be present by name.
        // neoforge.unitTest.enable (neoforge/build.gradle) binds the mod DeferredRegisters for
        // the JUnit run, so the registered block resolves here (as in TransportShellAssetsTest).
        var block = Gt6Blocks.DUNGEON_SAFE.get();
        int seen = 0;
        for (BlockState possible : block.getStateDefinition().getPossibleStates()) {
            String key = variantKey(possible);
            assertTrue(variants.has(key), "no variant for real block state " + key);
            assertEquals(RenderShape.MODEL, possible.getRenderShape(),
                "ChestBlock defaults to ENTITYBLOCK_ANIMATED, which expects a renderer the safe"
                    + " does not have; the safe must opt into its block model: " + key);
            seen++;
        }
        assertEquals(EXPECTED_VARIANTS, seen,
            "the block's own state count must match the emitted variant count");
    }

    @Test
    void everyVariantResolvesToTheSafeModelWithAFacingRotation() {
        JsonObject variants = DungeonSafeAssetsProvider.blockstate().getAsJsonObject("variants");
        for (String key : variants.keySet()) {
            JsonObject variant = variants.getAsJsonObject(key);
            assertEquals("gt6modern:block/dungeon_safe", variant.get("model").getAsString(), key);
            int expectedRotation = expectedRotationFor(key);
            if (expectedRotation == 0) {
                assertFalse(variant.has("y"), "north needs no rotation: " + key);
            } else {
                assertEquals(expectedRotation, variant.get("y").getAsInt(), key);
            }
        }
    }

    /**
     * The safe is one fixed block, not a material row, so its model draws a dedicated
     * full-colour sheet with no tint and no overlay layer.
     */
    @Test
    void blockModelIsUntintedOnTheDedicatedSheet() {
        JsonObject model = DungeonSafeAssetsProvider.blockModel();
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals("gt6modern:block/machine/chests/dungeon_safe",
            textures.get("base").getAsString());
        assertEquals("gt6modern:block/machine/chests/dungeon_safe",
            textures.get("particle").getAsString());
        assertFalse(textures.has("overlay"),
            "the dedicated sheet is already the whole picture; an overlay would z-fight");

        var elements = model.getAsJsonArray("elements");
        assertEquals(3, elements.size(), "base, lid and latch");
        for (var element : elements) {
            var faces = element.getAsJsonObject().getAsJsonObject("faces");
            assertEquals(6, faces.size(), "a cuboid needs all six faces");
            for (var face : faces.entrySet()) {
                assertFalse(face.getValue().getAsJsonObject().has("tintindex"),
                    "no face may be tinted: " + face.getKey());
            }
        }
    }

    @Test
    void itemModelParentsTheBlockModel() {
        JsonObject item = DungeonSafeAssetsProvider.itemModel();
        assertEquals("gt6modern:block/dungeon_safe", item.get("parent").getAsString());
    }

    @Test
    void lootTableDropsTheSafeItself() {
        JsonObject table = DungeonSafeAssetsProvider.lootTable();
        assertEquals("minecraft:block", table.get("type").getAsString());
        JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        JsonObject entry = pool.getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("minecraft:item", entry.get("type").getAsString());
        assertEquals(Gt6Blocks.DUNGEON_SAFE_ID.toString(), entry.get("name").getAsString());
    }

    /**
     * The committed resources must equal what the provider produces. This is the half that
     * would have caught the original bug: before this change the files did not exist.
     */
    @Test
    void committedResourcesMatchTheProviderOutput() throws Exception {
        assertCommittedEquals("/assets/gt6modern/blockstates/dungeon_safe.json",
            DungeonSafeAssetsProvider.blockstate());
        assertCommittedEquals("/assets/gt6modern/models/block/dungeon_safe.json",
            DungeonSafeAssetsProvider.blockModel());
        assertCommittedEquals("/assets/gt6modern/models/item/dungeon_safe.json",
            DungeonSafeAssetsProvider.itemModel());
        assertCommittedEquals("/data/gt6modern/loot_table/blocks/dungeon_safe.json",
            DungeonSafeAssetsProvider.lootTable());
    }

    /** The dedicated sheet the model references has to be packaged, or the safe renders magenta. */
    @Test
    void referencedSheetIsPackaged() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream(
                "/assets/gt6modern/textures/block/machine/chests/dungeon_safe.png")) {
            assertNotNull(stream, "missing chest sheet dungeon_safe.png");
        }
    }

    private static void assertCommittedEquals(String resourcePath, JsonObject expected)
            throws Exception {
        try (InputStream stream = DungeonSafeAssetsProviderTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "missing generated resource " + resourcePath);
            JsonObject committed = JsonParser.parseReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(expected, committed,
                "committed " + resourcePath + " differs from the provider output");
        }
    }

    /** Rebuilds the variant key from a real state, using the block's own property names. */
    private static String variantKey(BlockState state) {
        return "facing=" + state.getValue(ChestBlock.FACING).getSerializedName()
            + ",type=" + state.getValue(ChestBlock.TYPE).getSerializedName()
            + ",waterlogged=" + state.getValue(ChestBlock.WATERLOGGED);
    }

    private static int expectedRotationFor(String key) {
        String facing = key.split(",")[0].substring("facing=".length());
        return switch (facing) {
            case "north" -> 0;
            case "east" -> 90;
            case "south" -> 180;
            case "west" -> 270;
            default -> throw new AssertionError("unexpected facing in " + key);
        };
    }
}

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
import net.minecraft.world.level.block.state.properties.ChestType;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * #849: {@code dungeon_chest} pointed its blockstate at {@code minecraft:block/chest} (no
 * elements) and inherited {@code ChestBlock}'s {@code ENTITYBLOCK_ANIMATED} render shape with no
 * block entity renderer registered — so the chest drew nothing in world.
 */
class DungeonChestAssetsProviderTest {
    private static final int EXPECTED_VARIANTS = 4 * 3 * 2;

    @Test
    void blockstateCoversEveryChestBlockStateAndOptsIntoTheBlockModel() {
        JsonObject state = DungeonChestAssetsProvider.blockstate();
        JsonObject variants = state.getAsJsonObject("variants");
        assertEquals(EXPECTED_VARIANTS, variants.size());
        var block = Gt6Blocks.DUNGEON_CHEST.get();
        int seen = 0;
        for (BlockState possible : block.getStateDefinition().getPossibleStates()) {
            String key = variantKey(possible);
            assertTrue(variants.has(key), "no variant for real block state " + key);
            assertEquals(RenderShape.MODEL, possible.getRenderShape(),
                "ChestBlock returns ENTITYBLOCK_ANIMATED and no renderer is registered: " + key);
            seen++;
        }
        assertEquals(EXPECTED_VARIANTS, seen);
    }

    @Test
    void everyVariantResolvesToTheClosedLootChestModelWithAFacingRotation() {
        JsonObject variants = DungeonChestAssetsProvider.blockstate().getAsJsonObject("variants");
        for (String key : variants.keySet()) {
            JsonObject variant = variants.getAsJsonObject(key);
            assertEquals(DungeonChestAssetsProvider.MODEL, variant.get("model").getAsString(), key);
            int expected = expectedRotationFor(key);
            if (expected == 0) {
                assertFalse(variant.has("y"), "north needs no rotation: " + key);
            } else {
                assertEquals(expected, variant.get("y").getAsInt(), key);
            }
        }
    }

    @Test
    void itemModelParentsTheClosedModel() {
        assertEquals(DungeonChestAssetsProvider.MODEL,
            DungeonChestAssetsProvider.itemModel().get("parent").getAsString());
    }

    @Test
    void lootTableDropsTheChestItself() {
        JsonObject table = DungeonChestAssetsProvider.blockstate() == null ? null
            : DungeonChestAssetsProvider.lootTable();
        assertNotNull(table);
        JsonObject entry = table.getAsJsonArray("pools").get(0).getAsJsonObject()
            .getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals(Gt6Blocks.DUNGEON_CHEST_ID.toString(), entry.get("name").getAsString());
    }

    @Test
    void committedResourcesMatchTheProviderOutput() throws Exception {
        assertCommittedEquals("/assets/gt6modern/blockstates/dungeon_chest.json",
            DungeonChestAssetsProvider.blockstate());
        assertCommittedEquals("/assets/gt6modern/models/item/dungeon_chest.json",
            DungeonChestAssetsProvider.itemModel());
        assertCommittedEquals("/data/gt6modern/loot_table/blocks/dungeon_chest.json",
            DungeonChestAssetsProvider.lootTable());
    }

    @Test
    void modelTheChestDrawsIsAnElementModelNotTheEmptyVanillaChest() throws Exception {
        JsonObject model;
        try (InputStream stream = getClass().getResourceAsStream(
                "/assets/gt6modern/models/block/machine/storage_item/loot_chest_closed.json")) {
            assertNotNull(stream, "the closed loot-chest model must be packaged");
            model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
        assertEquals(6, model.getAsJsonArray("elements").size(),
            "the closed loot chest has base, lid and latch faces as six elements");
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals("gt6modern:block/machine/chests/loot_colored", textures.get("base").getAsString());
        assertEquals("gt6modern:block/machine/chests/loot_plain", textures.get("overlay").getAsString());
    }

    private static void assertCommittedEquals(String resourcePath, JsonObject expected)
            throws Exception {
        try (InputStream stream = DungeonChestAssetsProviderTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "missing committed resource " + resourcePath);
            JsonObject committed = JsonParser.parseReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(expected, committed,
                "committed " + resourcePath + " differs from the provider output");
        }
    }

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

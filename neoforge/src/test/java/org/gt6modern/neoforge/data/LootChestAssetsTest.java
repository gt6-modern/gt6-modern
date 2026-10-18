// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.machine.CatalogChestRuntime;
import org.junit.jupiter.api.Test;

class LootChestAssetsTest {
    @Test void onlyStandaloneLootIdentityUsesDedicatedResourcesAndFamilyRemains180() throws Exception {
        var entry = MachineCatalog.loadDefault().get(NamespacedId.parse("gt6modern:machine/storage_item/32745")).orElseThrow();
        assertTrue(CatalogChestRuntime.isLootChest(entry));
        assertFalse(CatalogChestRuntime.isLootChest(null));
        assertEquals(1, MachineCatalog.loadDefault().entries().stream().filter(CatalogChestRuntime::isLootChest).count());
        assertEquals("gt6modern:stone", entry.materialId());
        assertTrue(MaterialChestLockerVariant.forEntry(entry).isEmpty());
        assertEquals(180, MaterialChestLockerVariant.all().size());
        assertEquals(MachineBlockAssetsProvider.materialChestWorldModel("loot"), json("models/block/machine/storage_item/32745.json"));
        assertEquals(MachineBlockAssetsProvider.materialChestItemModel("loot"), json("models/item/machine/storage_item/32745.json"));
        var closed = json("models/block/machine/storage_item/loot_chest_closed.json");
        assertEquals(MachineBlockAssetsProvider.materialChestClosedModel("loot"), closed);
        assertEquals(6, closed.getAsJsonArray("elements").size());
        assertEquals("gt6modern:block/machine/chests/loot_colored", closed.getAsJsonObject("textures").get("base").getAsString());
        assertEquals("gt6modern:block/machine/chests/loot_plain", closed.getAsJsonObject("textures").get("overlay").getAsString());
        assertEquals(MachineBlockAssetsProvider.bookshelfBlockstateJson(
            net.minecraft.resources.ResourceLocation.parse(entry.id().toString())),
            json("blockstates/machine/storage_item/32745.json"));
    }

    @Test void lootDoesNotOccludeOrBlockLightWhileCollisionAndSupportStayUnchanged() {
        var world = net.minecraft.world.level.EmptyBlockGetter.INSTANCE;
        var pos = net.minecraft.core.BlockPos.ZERO;
        for (String tail : java.util.List.of("0177", "500178", "32745")) {
            var block = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(
                net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/" + tail)).get();
            var state = block.defaultBlockState();
            assertFalse(state.canOcclude(), tail);
            assertFalse(state.isSolidRender(world, pos), tail);
            assertEquals(0, state.getLightBlock(world, pos), tail);
            if (tail.equals("32745")) {
                var full = new net.minecraft.world.phys.AABB(0, 0, 0, 1, 1, 1);
                assertEquals(full, state.getShape(world, pos).bounds());
                assertEquals(full, state.getCollisionShape(world, pos).bounds());
                for (var face : net.minecraft.core.Direction.values()) assertTrue(state.isFaceSturdy(world, pos, face));
            }
        }
    }

    @Test void bothLootAtlasesRetainPinnedCc0SourceBytes() throws Exception {
        for (var source : Map.of("colored", "2173d8eee124c6c2256c953af27bca7fe25abe5de5e138d4ba2121aef538c1cc",
                "plain", "680cad00851d1929123b40cd3897483009eb36e15993afc965288ebd5ddec15e").entrySet()) {
            try (var stream = getClass().getResourceAsStream("/assets/gt6modern/textures/block/machine/chests/loot_" + source.getKey() + ".png")) {
                assertNotNull(stream); byte[] bytes = stream.readAllBytes();
                assertEquals(source.getValue(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                var image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertEquals(64, image.getWidth()); assertEquals(64, image.getHeight());
                assertEquals(0, image.getRGB(63, 63) >>> 24);
            }
        }
    }

    private JsonObject json(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/gt6modern/" + path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}

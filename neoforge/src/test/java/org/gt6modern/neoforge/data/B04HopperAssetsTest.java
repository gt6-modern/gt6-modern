/*
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;

import static org.junit.jupiter.api.Assertions.*;

class B04HopperAssetsTest {

    private static final String ID_HOPPER = "gt6modern:machine/storage_item/8000190";
    private static final String ID_QUEUE = "gt6modern:machine/storage_item/8200191";

    @Test
    void testTextureDirectories() {
        List<MachineCatalogEntry> entries = MachineCatalog.loadDefault().entries();
        int matched = 0;
        for (MachineCatalogEntry entry : entries) {
            String id = entry.id().toString();
            String dir = MachineBlockAssetsProvider.hopperTextureDirectory(entry);
            if (ID_HOPPER.equals(id)) {
                assertEquals("automation/hopper", dir);
                matched++;
            } else if (ID_QUEUE.equals(id)) {
                assertEquals("automation/queuehopper", dir);
                matched++;
            } else {
                assertNull(dir);
            }
        }
        assertEquals(2, matched);
    }

    @Test
    void testBlockstateJson() {
        assertBlockstate(ID_HOPPER, "storage_item/8000190");
        assertBlockstate(ID_QUEUE, "storage_item/8200191");
    }

    private void assertBlockstate(String id, String modelPath) {
        ResourceLocation rl = ResourceLocation.parse(id);
        JsonObject json = MachineBlockAssetsProvider.hopperBlockstateJson(rl);

        JsonObject variants = json.getAsJsonObject("variants");
        assertEquals(6, variants.keySet().size());
        assertTrue(variants.has("facing=down"));
        assertTrue(variants.has("facing=up"));
        assertTrue(variants.has("facing=north"));
        assertTrue(variants.has("facing=south"));
        assertTrue(variants.has("facing=east"));
        assertTrue(variants.has("facing=west"));
        assertFalse(variants.has("machine_state"));

        for (String key : variants.keySet()) {
            JsonObject v = variants.getAsJsonObject(key);
            assertFalse(v.has("x"), "no x rotation: " + key);
            assertFalse(v.has("y"), "no y rotation: " + key);
            String model = v.get("model").getAsString();
            if ("facing=down".equals(key)) {
                assertEquals("gt6modern:block/machine/" + modelPath, model);
            } else {
                assertEquals("gt6modern:block/machine/" + modelPath + "_" + key.substring("facing=".length()), model);
            }
        }

        JsonObject idle = variants.getAsJsonObject("facing=north");
        assertNotNull(idle);
    }


    @Test
    void modelsPreserveSourceBoundsFacesAndTextures() {
        String[] directories = {"automation/hopper", "automation/queuehopper"};
        String[] facings = {"up", "down", "north", "south", "west", "east"};
        int[][] baseBounds = {
            {0, 10, 0, 16, 16, 16},
            {4, 4, 4, 12, 10, 12},
            {6, 0, 6, 10, 4, 10},
            {6, 4, 0, 10, 8, 4},
            {6, 4, 12, 10, 8, 16},
            {0, 4, 6, 4, 8, 10},
            {12, 4, 6, 16, 8, 10}
        };
        String[] suffixes = {"down", "up", "north", "south", "west", "east"};
        for (String directory : directories) {
            for (String facing : facings) {
                JsonObject root = MachineBlockAssetsProvider.hopperModelJson(directory, facing);
                assertEquals("minecraft:cutout_mipped", root.get("render_type").getAsString());
                JsonObject textures = root.getAsJsonObject("textures");
                JsonArray elements = root.getAsJsonArray("elements");
                assertEquals("up".equals(facing) ? 4 : 6, elements.size());
                int[][] bounds = "up".equals(facing)
                    ? new int[][] {baseBounds[0], baseBounds[1]}
                    : new int[][] {baseBounds[0], baseBounds[1], switch (facing) {
                case "down" -> baseBounds[2];
                case "north" -> baseBounds[3];
                case "south" -> baseBounds[4];
                case "west" -> baseBounds[5];
                case "east" -> baseBounds[6];
                default -> throw new IllegalArgumentException(facing);
            }};
                for (int part = 0; part < bounds.length; part++) {
                    int[] b = bounds[part];
                    for (int overlay = 0; overlay < 2; overlay++) {
                        JsonObject element = elements.get(part * 2 + overlay).getAsJsonObject();
                        JsonArray from = element.getAsJsonArray("from");
                        JsonArray to = element.getAsJsonArray("to");
                        for (int c = 0; c < 3; c++) {
                            assertEquals(b[c], from.get(c).getAsInt());
                            assertEquals(b[c + 3], to.get(c).getAsInt());
                        }
                        assertFalse(element.has("rotation"));
                        JsonObject faces = element.getAsJsonObject("faces");
                        int expectedCount = part == 1 ? 5 : 6;
                        assertEquals(expectedCount, faces.size());
                        for (int s = 0; s < 6; s++) {
                            String side = suffixes[s];
                            boolean skip = part == 1 && "up".equals(side);
                            if (skip) {
                                assertFalse(faces.has(side));
                                continue;
                            }
                            String suffix = "up".equals(side) ? "top" : "down".equals(side) ? "bottom" : "side";
                            String key = (overlay == 1 ? "overlay_" : "") + suffix;
                            JsonObject face = faces.getAsJsonObject(side);
                            assertEquals("#" + key, face.get("texture").getAsString());
                            String expectedTexture = "gt6modern:block/machine/" + directory + "/"
                                + (overlay == 1 ? "overlay" : "colored") + "/" + suffix;
                            assertEquals(expectedTexture, textures.get(key).getAsString());
                            boolean cullExpected = "down".equals(side) ? b[1] == 0
                                : "up".equals(side) ? b[4] == 16
                                : "north".equals(side) ? b[2] == 0
                                : "south".equals(side) ? b[5] == 16
                                : "west".equals(side) ? b[0] == 0
                                : b[3] == 16;
                            assertEquals(cullExpected, face.has("cullface"));
                            if (cullExpected) {
                                assertEquals(side, face.get("cullface").getAsString());
                            }
                        }
                    }
                }
                assertEquals("gt6modern:block/machine/" + directory + "/colored/side",
                    root.getAsJsonObject("textures").get("particle").getAsString());
            }
        }
    }
}

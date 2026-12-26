// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D209: every generated {@code models/item} model whose parent chain ends at a parentless
 * {@code elements} block model must carry the standard block-item display transforms itself.
 * Such a world model inherits nothing from {@code minecraft:block/block}, so the BlockItem used
 * to render untransformed (full-size, unrotated) in the inventory, in the hand and on the
 * ground. The world block models stay untouched; the fix lives on the item model only.
 */
class MachineItemDisplayAssetsTest {
    private static final Set<String> CONTEXTS = Set.of(
        "gui", "ground", "fixed", "thirdperson_righthand", "firstperson_righthand", "firstperson_lefthand"
    );

    private static final Map<String, String> EXPECTED = Map.of(
        "gui", "30,225,0|0,0,0|0.625,0.625,0.625",
        "ground", "0,0,0|0,3,0|0.25,0.25,0.25",
        "fixed", "0,0,0|0,0,0|0.5,0.5,0.5",
        "thirdperson_righthand", "75,45,0|0,2.5,0|0.375,0.375,0.375",
        "firstperson_righthand", "0,45,0|0,0,0|0.40,0.40,0.40",
        "firstperson_lefthand", "0,225,0|0,0,0|0.40,0.40,0.40"
    );

    @Test
    void everyItemModelFacingAParentlessElementModelCarriesTheStandardBlockDisplay() throws IOException {
        Path itemDir = generatedRoot().resolve("models/item");
        List<String> flagged = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        try (Stream<Path> files = Files.walk(itemDir)) {
            for (Path itemFile : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonObject item = read(itemFile);
                String parent = item.has("parent") ? item.get("parent").getAsString() : "";
                if (!parent.startsWith("gt6modern:block/")) {
                    continue;
                }
                JsonObject worldModel = resolveWorldModel(parent);
                if (worldModel == null || worldModel.has("parent") || worldModel.has("display")
                    || !worldModel.has("elements")) {
                    // Inherits the standard display set from a parent chain, or is not an element model.
                    continue;
                }
                String rel = generatedRoot().relativize(itemFile).toString().replace('\\', '/');
                if (!item.has("display")) {
                    flagged.add(rel + " -> " + parent);
                    continue;
                }
                if (!item.get("display").isJsonObject()) {
                    problems.add(rel + ": display is not an object");
                    continue;
                }
                if (!CONTEXTS.containsAll(item.getAsJsonObject("display").keySet())) {
                    problems.add(rel + ": display is missing a standard context");
                    continue;
                }
                for (String context : CONTEXTS) {
                    String actual = transform(item.getAsJsonObject("display"), context);
                    if (!EXPECTED.get(context).equals(actual)) {
                        problems.add(rel + " " + context + " = " + actual);
                    }
                }
            }
        }
        assertTrue(flagged.isEmpty(),
            "item models pointing at a parentless element model inherit no display transforms: "
                + flagged.size() + " offenders, first " + flagged.subList(0, Math.min(10, flagged.size())));
        assertTrue(problems.isEmpty(), "item display transforms must equal vanilla minecraft:block/block: " + problems);
    }

    @Test
    void machineItemModelsKeepTheirWorldParentAndWorldModelsStayParentless() throws IOException {
        // The fix is on the item model; the world shape stays exactly as generated before D209.
        Map<String, String> inherited = new TreeMap<>();
        inherited.put("machine/tool_machine/32025", "gt6modern:block/machine/tool_machine/32025");
        inherited.put("bumbliary", "gt6modern:block/bumbliary");
        for (var row : inherited.entrySet()) {
            JsonObject item = read(generatedRoot().resolve("models/item/" + row.getKey() + ".json"));
            assertEquals(row.getValue(), item.get("parent").getAsString());
            assertFalse(item.has("display"), row.getKey() + " already inherits the standard display");
        }
        for (String world : List.of(
            "machine/energy_converter/10001", "machine/basic_processing/20001", "machine/storage_item/10060",
            "machine/portal/32000", "machine/boiler_tank/1200", "bumblelyzer"
        )) {
            JsonObject model = read(generatedRoot().resolve("models/block/" + world + ".json"));
            assertTrue(model.has("elements"), world + " is an element model");
            assertFalse(model.has("parent"), world + " world model must not gain a parent");
            assertFalse(model.has("display"), world + " world model must not gain item display transforms");
        }
    }

    @Test
    void representativeFlaggedItemsCarryTheSixContextsAndAStockParent() throws IOException {
        for (String path : List.of(
            "machine/basic_processing/20001", "machine/energy_converter/10001", "machine/storage_item/10060",
            "machine/portal/32000", "machine/boiler_tank/1200", "machine/placeable/1859",
            "machine/fluid_pump/16001", "machine/steam_engine/1300", "bumblelyzer", "bumblelyzer_tier_5"
        )) {
            JsonObject item = read(generatedRoot().resolve("models/item/" + path + ".json"));
            assertEquals("gt6modern:block/" + path, item.get("parent").getAsString(), path);
            JsonObject display = item.getAsJsonObject("display");
            assertEquals(CONTEXTS, display.keySet(), path);
            for (String context : CONTEXTS) {
                assertEquals(EXPECTED.get(context), transform(display, context), path + " " + context);
            }
        }
    }

    @Test
    void itemJsonAddsStandardDisplayOnlyForAParentlessElementWorldModel() {
        JsonObject elementModel = new JsonObject();
        elementModel.add("elements", new com.google.gson.JsonArray());
        JsonObject elementItem = MachineBlockAssetsProvider.itemJson(
            ResourceLocation.parse("gt6modern:machine/demo/1"), elementModel);
        assertEquals("gt6modern:block/machine/demo/1", elementItem.get("parent").getAsString());
        assertEquals(StandardItemDisplay.display(), elementItem.get("display"),
            "a parentless element world model must give the item the standard display set");

        JsonObject inheritingModel = new JsonObject();
        inheritingModel.addProperty("parent", "minecraft:block/block");
        inheritingModel.add("elements", new com.google.gson.JsonArray());
        assertFalse(MachineBlockAssetsProvider.itemJson(
            ResourceLocation.parse("gt6modern:machine/demo/2"), inheritingModel).has("display"),
            "a world model with a parent already inherits the display set");

        JsonObject paletteModel = new JsonObject();
        paletteModel.addProperty("parent", "minecraft:block/cube_all");
        assertFalse(MachineBlockAssetsProvider.itemJson(
            ResourceLocation.parse("gt6modern:machine/demo/3"), paletteModel).has("display"));

        JsonObject ownDisplay = new JsonObject();
        ownDisplay.add("display", new JsonObject());
        ownDisplay.add("elements", new com.google.gson.JsonArray());
        assertFalse(MachineBlockAssetsProvider.itemJson(
            ResourceLocation.parse("gt6modern:machine/demo/4"), ownDisplay).has("display"),
            "a world model that defines its own display is left alone");
    }

    @Test
    void bumbliaryItemModelJsonAddsDisplayOnlyForTheParentlessBumblelyzerTierModel() {
        JsonObject tierItem = BumbliaryAssetsProvider.itemModelJson(
            "bumblelyzer", BumbliaryAssetsProvider.layeredBlockModelJson("basicmachines/bumblelyzer"));
        assertEquals("gt6modern:block/bumblelyzer", tierItem.get("parent").getAsString());
        assertEquals(StandardItemDisplay.display(), tierItem.get("display"));

        JsonObject parented = new JsonObject();
        parented.addProperty("parent", "minecraft:block/block");
        assertFalse(BumbliaryAssetsProvider.itemModelJson("bumbliary", parented).has("display"),
            "bumbliary inherits the display set through BeeCubeModel");
    }

    @Test
    void providerRunsEmitDisplayOnFlaggedItemsAndLeaveInheritingItemsParentOnly(@TempDir Path output) throws IOException {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        new BumbliaryAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        JsonObject flagged = read(output.resolve("assets/gt6modern/models/item/machine/energy_converter/10001.json"));
        assertEquals(StandardItemDisplay.display(), flagged.get("display"),
            "provider run must emit the standard display on a flagged item model");
        assertFalse(read(output.resolve(
            "assets/gt6modern/models/item/machine/tool_machine/32025.json")).has("display"),
            "provider run leaves a palette-cube item parent-only");
        assertEquals(StandardItemDisplay.display(),
            read(output.resolve("assets/gt6modern/models/item/bumblelyzer.json")).get("display"));
        assertFalse(read(output.resolve("assets/gt6modern/models/item/bumbliary.json")).has("display"));
    }

    /** {@code rot|trans|scale} of one display context, for readable failure messages. */
    private static String transform(JsonObject display, String context) {
        JsonObject entry = display.getAsJsonObject(context);
        return array(entry, "rotation") + "|" + array(entry, "translation") + "|" + array(entry, "scale");
    }

    private static String array(JsonObject entry, String name) {
        List<String> values = new ArrayList<>();
        entry.getAsJsonArray(name).forEach(v -> values.add(v.getAsString()));
        return String.join(",", values);
    }

    private static JsonObject resolveWorldModel(String parent) throws IOException {
        String current = parent;
        for (int hops = 0; hops < 16; hops++) {
            if (!current.startsWith("gt6modern:")) {
                return null;
            }
            Path file = generatedRoot().resolve("models/" + current.substring("gt6modern:".length()) + ".json");
            if (!Files.isRegularFile(file)) {
                throw new AssertionError("dangling gt6modern parent chain from " + parent
                    + ": missing models/" + current.substring("gt6modern:".length()) + ".json");
            }
            JsonObject model = read(file);
            if (!model.has("parent")) {
                return model;
            }
            current = model.get("parent").getAsString();
        }
        throw new IOException("parent chain of " + parent + " does not terminate");
    }

    private static JsonObject read(Path file) throws IOException {
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Path generatedRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        assertNotNull(dir, "repository root not found above " + System.getProperty("user.dir"));
        return dir.resolve("neoforge/src/generated/resources/assets/gt6modern");
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;
import java.util.List;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import com.google.gson.JsonArray;
import org.junit.jupiter.api.Test;

class MachineBlockAssetsProviderTest {
    @Test
    void blockstateVariantsUseObjectMapFormat() {
        JsonObject state = MachineBlockAssetsProvider.blockstateJson(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/autotool/15001")
        );
        assertTrue(state.get("variants").isJsonObject(), "variants must be a JSON object");
        JsonObject variants = state.getAsJsonObject("variants");
        assertTrue(variants.has(""), "default variant must be keyed by empty string");
        assertEquals(
            "gt6modern:block/machine/autotool/15001",
            variants.getAsJsonObject("").get("model").getAsString()
        );
    }

    @Test
    void s4FacingMachineResolvesFamilyAndModelLayers() {
        MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/energy_converter/10040")
        );
        assertEquals("transformers/transformer_electric", family.dir());
        JsonObject idle = MachineBlockAssetsProvider.s4MachineJson(family, false);
        JsonObject textures = idle.getAsJsonObject("textures");
        assertEquals(
            "gt6modern:block/machine/transformers/transformer_electric/colored/front",
            textures.get("front").getAsString()
        );
        assertEquals(
            "gt6modern:block/machine/transformers/transformer_electric/overlay/side",
            textures.get("overlay_side").getAsString()
        );
        JsonObject active = MachineBlockAssetsProvider.s4MachineJson(family, true);
        assertEquals(
            "gt6modern:block/machine/transformers/transformer_electric/overlay_active/front",
            active.getAsJsonObject("textures").get("overlay_front").getAsString()
        );
    }

    @Test
    void s4NonEnergyIdsResolveToNull() {
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/energy_converter/10061")
        ));
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")
        ));
    }
    @Test
    void massStorageTintTouchesOnlyColoredFaces() throws Exception {
        int[] ids = {6000186, 6200187, 6983, 6984, 6985, 6986, 6987, 6988, 6989, 6990,
                     6991, 6992, 6993, 6994, 6995, 6996, 6997, 6998, 6999, 4000185, 7300183};
        for (int id : ids) {
            try (java.io.InputStream in = getClass().getResourceAsStream(
                    "/assets/gt6modern/models/block/machine/storage_item/" + id + ".json")) {
                org.junit.jupiter.api.Assertions.assertNotNull(in);
                com.google.gson.JsonObject root =
                        com.google.gson.JsonParser.parseReader(
                                new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                                .getAsJsonObject();
                com.google.gson.JsonArray elems = root.getAsJsonArray("elements");
                assertEquals(2, elems.size());
                for (int e = 0; e < 2; e++) {
                    com.google.gson.JsonObject faces =
                            elems.get(e).getAsJsonObject().getAsJsonObject("faces");
                    for (String face : new String[]{"north", "south", "east", "west", "up", "down"}) {
                        com.google.gson.JsonObject f = faces.getAsJsonObject(face);
                        if (e == 0) {
                            assertEquals(0, f.get("tintindex").getAsInt(), "colored tint for " + id);
                        } else {
                            org.junit.jupiter.api.Assertions.assertFalse(f.has("tintindex"));
                        }
                    }
                }
            }
        }
    }


    @Test
    void enderGarbageBinUsesSourceTwoPartGeometryAndLayerTint() throws Exception {
        JsonObject model = MachineBlockAssetsProvider.enderGarbageBinJson();
        assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
        var elements = model.getAsJsonArray("elements");
        assertEquals(4, elements.size(), "two source cuboids, colored and overlay layers");
        int[][] from = {{0, 12, 0}, {0, 12, 0}, {1, 0, 1}, {1, 0, 1}};
        int[][] to = {{16, 16, 16}, {16, 16, 16}, {15, 12, 15}, {15, 12, 15}};
        for (int index = 0; index < 4; index++) {
            JsonObject element = elements.get(index).getAsJsonObject();
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(from[index][axis], element.getAsJsonArray("from").get(axis).getAsInt());
                assertEquals(to[index][axis], element.getAsJsonArray("to").get(axis).getAsInt());
            }
            JsonObject faces = element.getAsJsonObject("faces");
            boolean body = index >= 2;
            boolean overlay = index % 2 == 1;
            assertEquals(body ? 5 : 6, faces.size());
            assertEquals(!body, faces.has("up"), "body top is hidden by the cap");
            for (var entry : faces.entrySet()) {
                String side = entry.getKey();
                JsonObject face = entry.getValue().getAsJsonObject();
                String texture = side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                assertEquals("#" + (overlay ? "overlay_" : "") + texture, face.get("texture").getAsString());
                assertEquals(!overlay, face.has("tintindex"));
                if (!overlay) assertEquals(0, face.get("tintindex").getAsInt());
                boolean boundary = body ? side.equals("down") : !side.equals("down");
                assertEquals(boundary, face.has("cullface"), "exposed inset face " + index + "/" + side);
                if (boundary) assertEquals(side, face.get("cullface").getAsString());
            }
        }
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals(7, textures.size(), "six source textures plus particle");
        for (String side : new String[]{"bottom", "top", "side"}) {
            for (String layer : new String[]{"colored", "overlay"}) {
                String path = "gt6modern:block/machine/endergarbage/bin/" + layer + "/" + side;
                assertEquals(path, textures.get((layer.equals("overlay") ? "overlay_" : "") + side).getAsString());
                try (var png = getClass().getResourceAsStream(
                        "/assets/gt6modern/textures/block/machine/endergarbage/bin/" + layer + "/" + side + ".png")) {
                    org.junit.jupiter.api.Assertions.assertNotNull(png, "missing imported source texture " + path);
                }
            }
        }
        assertEquals("gt6modern:block/machine/endergarbage/bin/colored/side", textures.get("particle").getAsString());
        try (var resource = getClass().getResourceAsStream(
                "/assets/gt6modern/models/block/machine/storage_item/32709.json")) {
            org.junit.jupiter.api.Assertions.assertNotNull(resource);
            assertEquals(model, com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(
                resource, java.nio.charset.StandardCharsets.UTF_8)), "published Bin model must match its source shape");
        }
    }

    /**
     * The H03 S9 batch 4/5 flux_compat converters and dynamite are CustomIcon
     * classes, so their catalog ids must resolve through S4 (their real legacy
     * directory) and must NOT fall through the basicmachines/ basicMachineJson
     * shape, whose face set needs bottom/top/left/right that these dirs do not
     * have. Before the fix these 38 ids produced 144 texture ids that resolved
     * nowhere, i.e. missing-texture models.
     */
    @Test
    void fluxCompatAndDynamiteIdsResolveToTheirCustomIconFamilies() {
        // id -> expected S4 family directory, mirroring the legacy CustomIcon paths.
        var expected = new java.util.LinkedHashMap<Integer, String>();
        for (int id = 11001; id <= 11005; id++) expected.put(id, "heaters/heat_flux");
        for (int id = 11011; id <= 11015; id++) expected.put(id, "engines/kinetic_flux");
        for (int id = 11021; id <= 11025; id++) expected.put(id, "motors/rotation_flux");
        for (int id = 11031; id <= 11035; id++) expected.put(id, "magnets/magnet_flux");
        for (int id = 11101; id <= 11105; id++) expected.put(id, "lasers/laser_flux");
        for (int id = 11111; id <= 11115; id++) expected.put(id, "dynamos/flux_rotation");
        for (int id = 11161; id <= 11165; id++) expected.put(id, "cooler/cryo_flux");
        for (int id : new int[] {32104, 32712, 32713}) expected.put(id, "tools/dynamite");
        assertEquals(38, expected.size(), "the batch is 7 families of 5 plus 3 dynamite ids");

        for (var entry : expected.entrySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/flux_compat/" + entry.getKey());
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + entry.getKey());
            assertEquals(entry.getValue(), family.dir(), "family dir for " + entry.getKey());
            // The basic-machine shape must not claim these ids any more.
            assertEquals(null, MachineBlockAssetsProvider.basicProcessingTexture(id),
                "id " + entry.getKey() + " must not stay in the basicmachines table");
        }
    }

    /**
     * The burning_* / hot_fluid generators are the only S4 families whose legacy icon sets
     * name all six faces (bottom, top, left, front, right, back). Routing them through the
     * front/back/side S4 shape lost three of those faces: their dirs have no side.png, so
     * the colored side resolved to nothing, and the overlaid left/right and top/bottom
     * pairs collapsed onto one file each. They now use the six-face shell.
     */
    @Test
    void generatorFamiliesUseTheSixFaceShell() {
        // id -> generator dir, one per family (including hot_fluid, which is not a range).
        var expected = new java.util.LinkedHashMap<Integer, String>();
        expected.put(1199, "generators/burning_brick");
        expected.put(1100, "generators/burning_solid");
        expected.put(1402, "generators/burning_liquid");
        expected.put(1602, "generators/burning_gas");
        expected.put(9000, "generators/burning_fluidbed");
        expected.put(9103, "generators/hot_fluid");
        assertEquals(6, expected.size(), "six generator families");

        for (var entry : expected.entrySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/burning_box_generator/" + entry.getKey());
            assertEquals(entry.getValue(), MachineBlockAssetsProvider.s6GeneratorDir(id),
                "generator dir for " + entry.getKey());
            // These must not fall through the front/back/side S4 shape.
            assertEquals(null, MachineBlockAssetsProvider.s4Family(id),
                "id " + entry.getKey() + " must not use the S4 front/back/side shape");
        }

        // Non-generator ids must not claim a generator directory. The steam engine matters
        // most: it is an S6 power id but has no generator texture, so the lookup reaches the
        // family map with a null key, and an immutable map throws on that instead of
        // returning null.
        assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/energy_converter/10040")),
            "a non-power id must not claim a generator directory");
        assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/steam_engine/1300")),
            "a steam engine must not claim a generator directory");
        assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/burning_box_generator/12345")),
            "an unknown burning tail must not claim a generator directory");

        JsonObject idle = MachineBlockAssetsProvider.sixFaceMachineJson(
            "generators/burning_solid", false);
        JsonObject idleTextures = idle.getAsJsonObject("textures");
        for (String face : new String[] {"bottom", "top", "front", "back", "left", "right"}) {
            assertEquals("gt6modern:block/machine/generators/burning_solid/colored/" + face,
                idleTextures.get(face).getAsString(), "colored " + face);
            assertEquals("gt6modern:block/machine/generators/burning_solid/overlay/" + face,
                idleTextures.get("overlay_" + face).getAsString(), "overlay " + face);
        }
        assertTrue(!idleTextures.has("side"),
            "the six-face shell must not reference the absent side file");

        JsonObject active = MachineBlockAssetsProvider.sixFaceMachineJson(
            "generators/burning_solid", true);
        assertEquals(
            "gt6modern:block/machine/generators/burning_solid/overlay_active/top",
            active.getAsJsonObject("textures").get("overlay_top").getAsString());

        // up/down carry top/bottom, and the shell keeps two render passes.
        assertEquals(2, idle.getAsJsonArray("elements").size());
        JsonObject baseFaces = idle.getAsJsonArray("elements").get(0)
            .getAsJsonObject().getAsJsonObject("faces");
        assertEquals("#top", baseFaces.getAsJsonObject("up").get("texture").getAsString());
        assertEquals("#bottom", baseFaces.getAsJsonObject("down").get("texture").getAsString());
        assertEquals("#left", baseFaces.getAsJsonObject("east").get("texture").getAsString());
        assertEquals("#right", baseFaces.getAsJsonObject("west").get("texture").getAsString());
    }

    /**
     * The quantum energizer lasers 10121-10125 (MultiTileEntityQuantumEnergizerLaser) declare
     * the S4 front/back/side set with an overlay_active layer under
     * machines/quantumenergizer/quantum_laser. They previously fell through to the placeholder.
     * Their rows are hosted by the generic MachineBlock, so unlike the converter-hosted lasers
     * the active model really is reachable through the idle/active blockstate variants.
     */
    @Test
    void quantumEnergizerLaserIdsResolveToTheirOwnCustomIconFamily() {
        for (int tail = 10121; tail <= 10125; tail++) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/laser_chain/" + tail);
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + tail);
            assertEquals("quantumenergizer/quantum_laser", family.dir(), "family dir for " + tail);
            assertEquals("colored", family.baseActive(), "base layer for " + tail);
            assertEquals("overlay_active", family.overlayActive(), "overlay layer for " + tail);
            assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(id),
                "id " + tail + " must not be a burning generator");
        }
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")));

        for (String layer : new String[] {"colored", "overlay", "overlay_active"}) {
            for (String face : new String[] {"front", "back", "side"}) {
                String path = "/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/"
                    + layer + "/" + face + ".png";
                try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                    assertTrue(stream != null, "missing imported texture: " + path);
                } catch (java.io.IOException exception) {
                    throw new AssertionError(path, exception);
                }
            }
        }
    }

    /**
     * The crystal chargers 10130-10149 (MultiTileEntityCrystalCharger / ...Large) and the ZPM
     * dechargers 11170/11171 declare their S4 icon sets under machines/energystorages. The
     * chargers name only front/side (hasBack=false), the dechargers name all three; the legacy
     * overlay_blinking layer is not ported because D145 exposes exactly two states.
     */
    @Test
    void crystalChargerAndZpmRowsResolveToTheirOwnCustomIconFamilies() {
        var expected = new java.util.LinkedHashMap<Integer, String>();
        expected.put(101301015, "energystorages/crystal_laser");
        for (int i = 10131; i <= 10139; i++) expected.put(i, "energystorages/crystal_laser");
        expected.put(101401016, "energystorages/crystal_laser_large");
        for (int i = 10141; i <= 10149; i++) expected.put(i, "energystorages/crystal_laser_large");
        expected.put(11170, "energystorages/zpm_quantum");
        expected.put(11171, "energystorages/zpm_electricity");
        assertEquals(22, expected.size(), "twenty chargers plus two dechargers");

        for (var entry : expected.entrySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/crystal_charger/" + entry.getKey());
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + entry.getKey());
            assertEquals(entry.getValue(), family.dir(), "family dir for " + entry.getKey());
            assertEquals("colored", family.baseActive(), "base layer for " + entry.getKey());
            assertEquals("overlay_active", family.overlayActive(), "overlay layer for " + entry.getKey());
        }
        // Only the chargers lack a back face; the dechargers name all three.
        assertEquals(false, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/crystal_charger/10131")).hasBack());
        assertEquals(true, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/crystal_charger/11170")).hasBack());

        // Every referenced texture must be packaged.
        for (String dir : new String[] {"crystal_laser", "crystal_laser_large",
            "zpm_electricity", "zpm_quantum"}) {
            boolean back = dir.startsWith("zpm");
            for (String layer : new String[] {"colored", "overlay", "overlay_active"}) {
                for (String face : new String[] {"front", "side", "back"}) {
                    if (face.equals("back") && !back) continue;
                    String path = "/assets/gt6modern/textures/block/machine/energystorages/"
                        + dir + "/" + layer + "/" + face + ".png";
                    try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                        assertTrue(stream != null, "missing imported texture: " + path);
                    } catch (java.io.IOException exception) {
                        throw new AssertionError(path, exception);
                    }
                }
            }
        }
    }

    /**
     * The 21 redstone sensors (31000-31023) each declare their own
     * machines/redstone/sensors/<name> set with colored/overlay front/back/side and no active
     * layer. They all share the stainless-steel material, so their icons carry the difference.
     */
    @Test
    void redstoneSensorRowsResolveToTheirOwnCustomIconFamilies() {
        var expected = new java.util.LinkedHashMap<Integer, String>();
        expected.put(31000, "redstone/sensors/thermometer");
        expected.put(31001, "redstone/sensors/gibblometer");
        expected.put(31002, "redstone/sensors/luminometer");
        expected.put(31003, "redstone/sensors/chronometer");
        expected.put(31004, "redstone/sensors/itemometer");
        expected.put(31005, "redstone/sensors/stackometer");
        expected.put(31006, "redstone/sensors/fluidometer");
        expected.put(31007, "redstone/sensors/bucketometer");
        expected.put(31010, "redstone/sensors/lightweightometer");
        expected.put(31011, "redstone/sensors/mediumweightometer");
        expected.put(31012, "redstone/sensors/heavyweightometer");
        expected.put(31013, "redstone/sensors/superheavyweightometer");
        expected.put(31015, "redstone/sensors/electrometer");
        expected.put(31016, "redstone/sensors/tpsmeter");
        expected.put(31017, "redstone/sensors/playercounter");
        expected.put(31018, "redstone/sensors/progressmeter");
        expected.put(31019, "redstone/sensors/tachometer");
        expected.put(31020, "redstone/sensors/geigercounter");
        expected.put(31021, "redstone/sensors/laserometer");
        expected.put(31022, "redstone/sensors/kilobucketometer");
        expected.put(31023, "redstone/sensors/kilogibblometer");
        assertEquals(21, expected.size(), "twenty-one sensor rows");

        for (var entry : expected.entrySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/sensor/" + entry.getKey());
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + entry.getKey());
            assertEquals(entry.getValue(), family.dir(), "family dir for " + entry.getKey());
            assertEquals("colored", family.baseActive(), "base layer for " + entry.getKey());
            assertEquals("overlay", family.overlayActive(), "overlay layer for " + entry.getKey());
            assertEquals(true, family.hasBack(), "sensors name a back face: " + entry.getKey());
        }
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")));

        // The six referenced textures of every sensor must be packaged.
        for (var entry : expected.entrySet()) {
            for (String layer : new String[] {"colored", "overlay"}) {
                for (String face : new String[] {"front", "back", "side"}) {
                    String path = "/assets/gt6modern/textures/block/machine/" + entry.getValue()
                        + "/" + layer + "/" + face + ".png";
                    try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                        assertTrue(stream != null, "missing imported texture: " + path);
                    } catch (java.io.IOException exception) {
                        throw new AssertionError(path, exception);
                    }
                }
            }
        }
    }

    /**
     * The thirteen multiblock_energy mains this batch owns resolve through S9_MULTIBLOCK_MAINS to
     * their own NBT_TEXTURE directory, and their colored layer carries the per-material tint
     * while the overlay layer does not.
     */
    @Test
    void remainingMultiblockEnergyMainsResolveTheirNbtTextureDirectories() throws IOException {
        int[][] groups = {{17197, 17197}, {17211, 17214}, {17221, 17224}, {17231, 17234}};
        String[] dirs = {"largeheatexchanger", "largeturbine", "largedynamo", "gasturbine"};
        int checked = 0;
        for (int g = 0; g < groups.length; g++) {
            for (int tail = groups[g][0]; tail <= groups[g][1]; tail++) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "machine/multiblock_energy/" + tail);
                MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(
                    entryFor(tail), id);
                assertTrue(model != null, "no S9 model for " + tail);
                assertEquals(true, model.facing(), "mains are facing machines: " + tail);
                JsonObject json = model.json();
                JsonObject textures = json.getAsJsonObject("textures");
                assertTrue(!textures.has("all"), id + " must not fall through to the placeholder");
                assertEquals("gt6modern:block/machine/multiblockmains/" + dirs[g] + "/colored/side",
                    textures.get("side").getAsString(), "side of " + tail);
                // The base pass is tinted per material; the overlay pass is not.
                JsonArray elements = json.getAsJsonArray("elements");
                assertEquals(2, elements.size(), "base plus overlay: " + tail);
                assertTrue(elements.get(0).getAsJsonObject().getAsJsonObject("faces")
                    .getAsJsonObject("north").has("tintindex"), "base must be tinted: " + tail);
                assertTrue(!elements.get(1).getAsJsonObject().getAsJsonObject("faces")
                    .getAsJsonObject("north").has("tintindex"), "overlay must not be tinted: " + tail);
                checked++;
            }
        }
        assertEquals(13, checked, "the thirteen multiblock energy mains");
    }

    private static MachineCatalogEntry entryFor(int tail) {
        return MachineCatalog.loadDefault().entries().stream()
            .filter(e -> e.id().path().endsWith("/" + tail)).findFirst().orElseThrow();
    }

    /**
     * The five large-boiler mains 17201-17205 resolve through S9_MULTIBLOCK_MAINS to their own
     * NBT_TEXTURE directory, with the colored layer tinted per material and the overlay untinted.
     */
    @Test
    void largeBoilerMainsUseTheNbtTextureMultiblockMainsShape() throws IOException {
        for (int tail = 17201; tail <= 17205; tail++) {
            int id = tail;
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/multiblock_energy/" + id);
            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(
                MachineCatalog.loadDefault().entries().stream()
                    .filter(e -> e.id().path().endsWith("/" + id)).findFirst().orElseThrow(),
                loc);
            assertTrue(model != null, "no S9 model for " + id);
            assertEquals(true, model.facing(), "mains are facing machines: " + id);
            JsonObject json = model.json();
            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(!textures.has("all"), loc + " must not fall through to the placeholder");
            assertEquals("gt6modern:block/machine/multiblockmains/largeboiler/colored/side",
                textures.get("side").getAsString(), "side of " + id);
            JsonArray elements = json.getAsJsonArray("elements");
            assertEquals(2, elements.size(), "base plus overlay: " + id);
            assertTrue(elements.get(0).getAsJsonObject().getAsJsonObject("faces")
                .getAsJsonObject("north").has("tintindex"), "base must be tinted: " + id);
            assertTrue(!elements.get(1).getAsJsonObject().getAsJsonObject("faces")
                .getAsJsonObject("north").has("tintindex"), "overlay must not be tinted: " + id);
        }
    }

    /**
     * The five BuildCraft laser rows 10071-10075 declare thirteen CustomIcons and a five-pass
     * layout, so they use their own generator rather than any of the S4/S7 cube shapes.
     * Authority: pinned MultiTileEntityLaserBuildcraft setBlockBounds2 L111-121 (passes) and
     * getTexture2 L123-131 (layers/tints). Every box is asserted per coordinate, not by count.
     */
    @Test
    void buildcraftLaserRowsResolveToTheFivePassBeamShape() throws IOException {
        for (int i = 10071; i <= 10075; i++) {
            int tail = i;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/buildcraft_compat/" + tail);
            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(
                MachineCatalog.loadDefault().entries().stream()
                    .filter(e -> e.id().path().endsWith("/" + tail)).findFirst().orElseThrow(),
                id);
            assertTrue(model != null, "no S9 model for " + tail);
            assertTrue(model.facing(), "buildcraft lasers are facing machines: " + tail);

            JsonObject json = model.json();
            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(!textures.has("all"), "id " + tail + " must not fall through to the placeholder");
            assertEquals("gt6modern:block/machine/lasers/laser_buildcraft/colored/front",
                textures.get("front").getAsString(), "front of " + tail);
            assertEquals("gt6modern:block/machine/lasers/laser_buildcraft/laser1",
                textures.get("laser1").getAsString(), "laser1 of " + tail);
            // Every declared texture alias must be a packaged id: the 13 source CustomIcons
            // plus the particle alias.
            for (var texture : textures.entrySet()) {
                assertTrue(texture.getValue().getAsString()
                    .startsWith("gt6modern:block/machine/lasers/laser_buildcraft/"),
                    "undeclared texture " + texture.getKey() + " in " + tail);
            }

            JsonArray elements = json.getAsJsonArray("elements");
            // pass 0 (body) x2 layers + pass 1 (core) x2 layers + three beams.
            assertEquals(7, elements.size(), "element count of " + tail);

            // pass 0: half-depth slab on the facing (Z) axis at 8..16 (the half behind the front;
            // legacy case 0 maps PX_P[8:0] to PX_N[8:0]), full 0..16 on the two lateral axes.
            assertBounds(elements.get(0), 0, 0, 8, 16, 16, 16, "body colored " + tail);
            assertBounds(elements.get(1), 0, 0, 8, 16, 16, 16, "body overlay " + tail);
            assertFaceTexture(elements.get(0), "north", "#front", "body front " + tail);
            assertFaceTexture(elements.get(0), "south", "#back", "body back " + tail);
            assertFaceTexture(elements.get(0), "up", "#side", "body up " + tail);
            assertFaceTexture(elements.get(1), "north", "#overlay_front", "body overlay front " + tail);
            assertFaceTexture(elements.get(1), "south", "#overlay_back", "body overlay back " + tail);
            assertFaceTexture(elements.get(1), "up", "#overlay_side", "body overlay up " + tail);
            // Only the boundary faces of the slab cull; the internal front cut at z=8 does not.
            assertTrue(!element(elements.get(0)).getAsJsonObject("faces")
                .getAsJsonObject("north").has("cullface"), "body front is an interior cut: " + tail);
            assertTrue(element(elements.get(0)).getAsJsonObject("faces")
                .getAsJsonObject("south").has("cullface"), "body back lies on the block boundary: " + tail);

            // pass 1: 4..12 core, no back face, colored + overlay.
            assertBounds(elements.get(2), 4, 4, 4, 12, 12, 12, "core colored " + tail);
            assertBounds(elements.get(3), 4, 4, 4, 12, 12, 12, "core overlay " + tail);
            assertFaceTexture(elements.get(2), "north", "#laser_front", "core front " + tail);
            assertFaceTexture(elements.get(2), "west", "#laser_side", "core side " + tail);
            assertFaceTexture(elements.get(3), "north", "#overlay_laser_front", "core overlay front " + tail);
            assertTrue(!element(elements.get(2)).getAsJsonObject("faces").has("south"),
                "legacy getTexture2 draws no core back face: " + tail);
            assertTrue(!element(elements.get(3)).getAsJsonObject("faces").has("south"),
                "legacy getTexture2 draws no core overlay back face: " + tail);

            // passes 2-4: lateral 5..11 / 6..10 / 7..9, facing axis from -0.99 blocks to PX_N.
            int[][] lateral = {{5, 11}, {6, 10}, {7, 9}};
            for (int beam = 0; beam < 3; beam++) {
                JsonObject box = element(elements.get(4 + beam));
                assertBounds(box, lateral[beam][0], lateral[beam][0], -15.84F,
                    lateral[beam][1], lateral[beam][1], lateral[beam][1], "beam " + beam + " of " + tail);
                // sLasers[renderPass-2]: widest box gets laser3.
                assertFaceTexture(elements.get(4 + beam), "west",
                    "#laser" + (3 - beam), "beam " + beam + " sprite of " + tail);
                // ALONG_AXIS guard: no beam end caps on the facing axis.
                assertTrue(!box.getAsJsonObject("faces").has("north")
                    && !box.getAsJsonObject("faces").has("south"),
                    "beam " + beam + " must not draw along-axis caps: " + tail);
            }
            // The three beams differ in their lateral bounds, so no two boxes are nested copies.
            assertTrue(!element(elements.get(4)).getAsJsonArray("to")
                .equals(element(elements.get(5)).getAsJsonArray("to")), "beams are distinct: " + tail);
            assertTrue(!element(elements.get(5)).getAsJsonArray("to")
                .equals(element(elements.get(6)).getAsJsonArray("to")), "beams are distinct: " + tail);

            // Tint: body colored layer is material tint 0, core colored layer and the three beam
            // sprites the constant Diamond tint 1 (getTexture2 L127-128 pass MT.Diamond.fRGBaSolid
            // to both), overlays untinted (sOverlays is read with no colour argument).
            assertTint(elements.get(0), 0, "body colored " + tail);
            assertTint(elements.get(1), null, "body overlay " + tail);
            assertTint(elements.get(2), 1, "core colored " + tail);
            assertTint(elements.get(3), null, "core overlay " + tail);
            for (int beam = 0; beam < 3; beam++) {
                assertTint(elements.get(4 + beam), 1, "beam " + beam + " of " + tail);
            }

            // Every referenced texture must be packaged, including the animated sprites.
            for (String tex : new String[] {"colored/front", "colored/back", "colored/side",
                "colored/laser_front", "colored/laser_side", "overlay/front", "overlay/back",
                "overlay/side", "overlay/laser_front", "overlay/laser_side",
                "laser1", "laser2", "laser3"}) {
                String path = "/assets/gt6modern/textures/block/machine/lasers/laser_buildcraft/"
                    + tex + ".png";
                try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                    assertTrue(stream != null, "missing imported texture: " + path);
                }
            }
            // The overlay icons must actually be referenced by the elements, not merely declared.
            java.util.Set<String> used = new java.util.HashSet<>();
            for (int e = 0; e < elements.size(); e++) {
                for (var face : element(elements.get(e)).getAsJsonObject("faces").entrySet()) {
                    used.add(face.getValue().getAsJsonObject().get("texture").getAsString());
                }
            }
            for (String alias : new String[] {"#overlay_front", "#overlay_back", "#overlay_side",
                "#overlay_laser_front", "#overlay_laser_side"}) {
                assertTrue(used.contains(alias), "overlay texture never used: " + alias + " in " + tail);
            }
        }
    }

    private static JsonObject element(com.google.gson.JsonElement element) {
        return element.getAsJsonObject();
    }

    private static void assertBounds(com.google.gson.JsonElement element, float x0, float y0, float z0,
                                     float x1, float y1, float z1, String what) {
        JsonObject box = element(element);
        assertEquals(List.of(x0, y0, z0), numbers(box.getAsJsonArray("from")), "from of " + what);
        assertEquals(List.of(x1, y1, z1), numbers(box.getAsJsonArray("to")), "to of " + what);
    }

    private static List<Float> numbers(JsonArray array) {
        List<Float> values = new java.util.ArrayList<>();
        for (var value : array) values.add(value.getAsFloat());
        return values;
    }

    private static void assertFaceTexture(com.google.gson.JsonElement element, String side,
                                          String texture, String what) {
        JsonObject faces = element(element).getAsJsonObject("faces");
        assertTrue(faces.has(side), what + ": missing face " + side);
        assertEquals(texture, faces.getAsJsonObject(side).get("texture").getAsString(), what);
    }

    private static void assertTint(com.google.gson.JsonElement element, Integer tint, String what) {
        for (var face : element(element).getAsJsonObject("faces").entrySet()) {
            var value = face.getValue().getAsJsonObject();
            if (tint == null) {
                assertTrue(!value.has("tintindex"), what + ": face " + face.getKey() + " must not be tinted");
            } else {
                assertTrue(value.has("tintindex"), what + ": face " + face.getKey() + " must be tinted");
                assertEquals(tint.intValue(), value.get("tintindex").getAsInt(),
                    what + ": tint of face " + face.getKey());
            }
        }
    }
}

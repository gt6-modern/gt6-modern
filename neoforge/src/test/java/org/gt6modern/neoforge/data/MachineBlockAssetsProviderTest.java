// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import com.google.gson.JsonArray;
import java.util.Map;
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
     * D188 (#495 option 1): datagen must skip the 40 compatibility rows. The real
     * output is proven by the double-run datagen gate; this test pins the shared
     * predicate the provider uses, so the skip cannot silently drift.
     */
    @Test
    void compatibilityFamiliesAreExcludedFromAssetGeneration() {
        var compat = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> !entry.family().isModernRegistrationEligible())
            .toList();
        assertEquals(40, compat.size());
        assertTrue(compat.stream().allMatch(entry ->
            entry.family() == org.gt6modern.core.machine.MachineFamily.FLUX_COMPAT
                || entry.family() == org.gt6modern.core.machine.MachineFamily.BUILDCRAFT_COMPAT));
        // Historical source textures remain packaged for provenance.
        assertTrue(getClass().getResource(
            "/assets/gt6modern/textures/block/machine/heaters/heat_flux/colored/front.png") != null);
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
     * The AutoTool hammer (15001-15004) and igniter (15010-15015) declare the S4 icon set in
     * machines/autotools. The hammer names front/back/side; the igniter only front/side, so its
     * family must report hasBack=false and its back faces reuse side.
     */
    @Test
    void autoToolIdsResolveToTheirOwnCustomIconFamilies() {
        var expected = new java.util.LinkedHashMap<Integer, String>();
        expected.put(15001, "autotools/hammer");
        expected.put(15002, "autotools/hammer");
        expected.put(15003, "autotools/hammer");
        expected.put(15004, "autotools/hammer");
        expected.put(15010, "autotools/igniter");
        expected.put(15011, "autotools/igniter");
        expected.put(15012, "autotools/igniter");
        expected.put(15013, "autotools/igniter");
        expected.put(15014, "autotools/igniter");
        expected.put(15015, "autotools/igniter");

        for (var entry : expected.entrySet()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/autotool/" + entry.getKey());
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + entry.getKey());
            assertEquals(entry.getValue(), family.dir(), "family dir for " + entry.getKey());
            assertEquals("colored", family.baseActive(), "base layer for " + entry.getKey());
            assertEquals("overlay", family.overlayActive(), "overlay layer for " + entry.getKey());
        }
        // Only the hammer names a back face; the igniter reuses side for it.
        assertEquals(true, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/autotool/15001")).hasBack());
        assertEquals(false, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/autotool/15010")).hasBack());
        // A neighbouring non-autotool id must not claim the families.
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")));

        // Every referenced texture must be packaged.
        for (String dir : new String[] {"autotools/hammer", "autotools/igniter"}) {
            for (String layer : new String[] {"colored", "overlay"}) {
                for (String face : new String[] {"front", "back", "side"}) {
                    String path = "/assets/gt6modern/textures/block/machine/" + dir + "/"
                        + layer + "/" + face + ".png";
                    if (!dir.endsWith("igniter") || !face.equals("back")) {
                        try (java.io.InputStream stream =
                                 MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                            assertTrue(stream != null, "missing imported texture: " + path);
                        } catch (java.io.IOException exception) {
                            throw new AssertionError(path, exception);
                        }
                    } else {
                        // The igniter deliberately has no back art; its family reuses side.
                        try (java.io.InputStream stream =
                                 MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                            assertEquals(null, stream, "igniter must not ship a back file: " + path);
                        } catch (java.io.IOException exception) {
                            throw new AssertionError(path, exception);
                        }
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
        String[] dirs = {"large_heat_exchanger", "large_turbine", "large_dynamo", "gas_turbine"};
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

    /**
     * B10: the three remaining Bumble placeable rows resolve to the source CustomIcon sets
     * instead of the cube_all/iron_block placeholder.
     *
     * <p>Authority for every expectation is the pinned legacy class body, not the task brief.
     * All three {@code getTexture2} implementations are the identical
     * {@code BlockTextureMulti.get(BlockTextureDefault.get(sColoreds[FACES_TBS[aSide]], mRGBa),
     * BlockTextureDefault.get(sOverlays[FACES_TBS[aSide]]))} expression, i.e. they index the
     * top/bottom/side triple and never read a facing state, so {@code facing} is false for all
     * three and the shared cube-overlay shell is the right shape. The leaf names differ on
     * purpose: both bumbliaries declare {@code .../colored/sides} while the hive declares
     * {@code nature/bumblehive/colored/side} (singular). Unifying them would break one row.
     */
    @Test
    void bumbleRowsResolveToTheirSourceCustomIconSets() throws IOException {
        // tail -> {family dir, side leaf, class name}; the side leaf is the row-specific one.
        var expected = new java.util.LinkedHashMap<Integer, String[]>();
        expected.put(32741, new String[] {"tools/bumbliary", "sides", "MultiTileEntityBumbliary"});
        expected.put(32007, new String[] {"tools/bumbliary_adv", "sides", "MultiTileEntityBumbliaryAdvanced"});
        expected.put(32755, new String[] {"nature/bumblehive", "side", "MultiTileEntityBumbleHive"});
        assertEquals(3, expected.size(), "three bumble rows");

        for (var row : expected.entrySet()) {
            int tail = row.getKey();
            String dir = row.getValue()[0];
            String sideLeaf = row.getValue()[1];
            var id = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/placeable/" + tail);
            MachineCatalogEntry entry = entryFor(tail);
            assertEquals(row.getValue()[2], entry.legacyClass(), "legacy class of " + tail);

            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(entry, id);
            assertTrue(model != null, "no S9 model for " + tail);
            // FACES_TBS has no facing channel, so the emitted blockstate must not rotate.
            // Note the scope of this assertion: the S9_PLACEABLE_CUBEOVERLAY branch hardcodes
            // S9Model(..., false), so it asserts the OUTCOME (the row renders unrotated) and
            // does not prove the S7Texture.facing component is read — in this branch it is
            // inert, exactly as it is for every other row of that map.
            assertEquals(false, model.facing(), "the bumble rows are not facing machines: " + tail);

            JsonObject json = model.json();
            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(!textures.has("all"), id + " must not fall through to the placeholder");
            String base = "gt6modern:block/machine/" + dir + "/";
            assertEquals(base + "colored/top", textures.get("top").getAsString(), "top of " + tail);
            assertEquals(base + "colored/bottom", textures.get("bottom").getAsString(), "bottom of " + tail);
            assertEquals(base + "colored/" + sideLeaf, textures.get("side").getAsString(), "side of " + tail);
            assertEquals(base + "overlay/top", textures.get("overlay_top").getAsString(), "overlay top of " + tail);
            assertEquals(base + "overlay/bottom", textures.get("overlay_bottom").getAsString(),
                "overlay bottom of " + tail);
            assertEquals(base + "overlay/" + sideLeaf, textures.get("overlay_side").getAsString(),
                "overlay side of " + tail);

            // Two passes: the colored base carries the material tint, the overlay does not.
            JsonArray elements = json.getAsJsonArray("elements");
            assertEquals(2, elements.size(), "colored plus overlay: " + tail);
            for (String face : new String[] {"north", "south", "east", "west", "up", "down"}) {
                var baseFace = elements.get(0).getAsJsonObject().getAsJsonObject("faces")
                    .getAsJsonObject(face);
                assertTrue(baseFace.get("texture").getAsString().startsWith("#")
                    && !baseFace.get("texture").getAsString().startsWith("#overlay_"),
                    "base pass must use the colored layer on " + face + " of " + tail);
                var overlayFace = elements.get(1).getAsJsonObject().getAsJsonObject("faces")
                    .getAsJsonObject(face);
                assertEquals("#overlay_" + (face.equals("up") ? "top" : face.equals("down") ? "bottom" : "side"),
                    overlayFace.get("texture").getAsString(), "overlay pass on " + face + " of " + tail);
            }

            // Every referenced texture must actually be packaged, otherwise the model is valid
            // JSON that bakes to the missing-texture placeholder.
            for (String layer : new String[] {"colored", "overlay"}) {
                for (String face : new String[] {"top", "bottom", sideLeaf}) {
                    String path = "/assets/gt6modern/textures/block/machine/" + dir
                        + "/" + layer + "/" + face + ".png";
                    try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                        assertTrue(stream != null, "missing imported texture: " + path);
                    }
                }
            }
        }

        // Neighbouring rows must not be hijacked by the three new entries: the fluid-tap
        // 32728 keeps its own set, and the coin 32700 keeps its bottom/top shape.
        assertEquals("gt6modern:block/machine/tools/tap/colored/side", MachineBlockAssetsProvider.s9Model(
            entryFor(32728), ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/placeable/32728"))
            .json().getAsJsonObject("textures").get("side").getAsString());
        assertTrue(MachineBlockAssetsProvider.s9Model(
            entryFor(32700), ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/placeable/32700"))
            .json().getAsJsonObject("textures").get("side").getAsString()
            .startsWith("gt6modern:block/machine/placeablesets/coin/"),
            "the coin row must keep its own iconset set");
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
            assertEquals("gt6modern:block/machine/multiblockmains/large_boiler/colored/side",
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
     * The 39 tool crossing rows (MultiTileEntityCrossing) are a flat cross table built from
     * eleven axis-aligned boxes and drawn with the material's own solid block texture tinted by
     * its colour, so they need neither a per-row CustomIcon nor a per-row asset.
     */
    @Test
    void crossingRowsUseTheElevenBoxTintedTableShape() throws IOException {
        var entries = MachineCatalog.loadDefault().entries();
        int checked = 0;
        for (int idx = 0; idx < entries.size(); idx++) {
            MachineCatalogEntry entry = entries.get(idx);
            if (!entry.legacyClass().equals("MultiTileEntityCrossing")) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", entry.id().path());
            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(entry, id);
            assertTrue(model != null, "no S9 model for " + entry.id().path());
            assertEquals(false, model.facing(), "crossings are not facing machines: " + id);

            JsonObject json = model.json();
            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(!textures.has("all"), "id " + id + " must not fall through to the placeholder");
            String base = textures.get("base").getAsString();
            String prefix = "gt6modern:block/material_family/";
            assertTrue(base.startsWith(prefix),
                "crossing base must come from the material family: " + base);
            String overlay = textures.get("overlay").getAsString();
            assertTrue(overlay.startsWith(prefix),
                "crossing overlay must come from the material family: " + overlay);
            // S3a: both layers are content-addressed artifacts, so the overlay is looked up
            // rather than derived by string concatenation. Variant indexes are assigned per
            // shape, so base and overlay need not carry the same index; what must hold is
            // that each layer names its own family shape and that both artifacts are
            // packaged (a stale map would otherwise render the missing-texture checkerboard).
            assertTrue(base.substring(prefix.length()).matches("blocksolid(_v\\d+)?"),
                "crossing base must be blocksolid: " + base);
            assertTrue(overlay.substring(prefix.length()).matches("blocksolid_overlay(_v\\d+)?"),
                "crossing overlay must be blocksolid_overlay: " + overlay);
            for (String layer : new String[] {base, overlay}) {
                String packaged = "assets/gt6modern/textures/"
                    + layer.substring("gt6modern:".length()) + ".png";
                assertTrue(getClass().getClassLoader().getResource(packaged) != null,
                    "crossing layer must be packaged: " + layer);
            }

            // Eleven boxes, twice: the tinted base pass and the untinted overlay pass.
            JsonArray elements = json.getAsJsonArray("elements");
            assertEquals(22, elements.size(), "boxes of " + id);
            JsonObject firstFace = elements.get(0).getAsJsonObject()
                .getAsJsonObject("faces").getAsJsonObject("north");
            assertEquals(0, firstFace.get("tintindex").getAsInt(), "base pass is tinted: " + id);
            JsonObject overlayFace = elements.get(11).getAsJsonObject()
                .getAsJsonObject("faces").getAsJsonObject("north");
            assertTrue(!overlayFace.has("tintindex"), "overlay pass is not tinted: " + id);
            checked++;
        }
        assertEquals(39, checked, "the thirty-nine tool crossings");
    }

    /**
     * The electric laser absorbers 10151-10155 (MultiTileEntityLaserAbsorberElectric) declare
     * the S4 front/back/side icon set with an overlay_active layer in
     * machines/laserabsorbers/electric_laser. They previously fell through to the placeholder.
     */
    @Test
    void laserAbsorberIdsResolveToTheirOwnCustomIconFamily() {
        for (int tail = 10151; tail <= 10155; tail++) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/laser_chain/" + tail);
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + tail);
            assertEquals("laserabsorbers/electric_laser", family.dir(), "family dir for " + tail);
            assertEquals("colored", family.baseActive(), "base layer for " + tail);
            assertEquals("overlay_active", family.overlayActive(), "overlay layer for " + tail);
            assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(id),
                "id " + tail + " must not be a burning generator");
        }
        // A neighbouring non-absorber id must not claim the family.
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")));

        // The nine referenced textures must be packaged.
        for (String layer : new String[] {"colored", "overlay", "overlay_active"}) {
            for (String face : new String[] {"front", "back", "side"}) {
                String path = "/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/"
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
     * The electric CO2 lasers 10101-10105 (MultiTileEntityLaserElectric) declare the S4
     * front/back/side icon set with an overlay_active layer in machines/lasers/laser_electric,
     * exactly like laser_flux. They previously fell through to the placeholder cube.
     */
    @Test
    void electricLaserIdsResolveToTheirOwnCustomIconFamily() {
        for (int tail = 10101; tail <= 10105; tail++) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "machine/laser_chain/" + tail);
            MachineBlockAssetsProvider.S4Family family = MachineBlockAssetsProvider.s4Family(id);
            assertTrue(family != null, "no S4 family for " + tail);
            assertEquals("lasers/laser_electric", family.dir(), "family dir for " + tail);
            assertEquals("colored", family.baseActive(), "base layer for " + tail);
            assertEquals("overlay_active", family.overlayActive(), "overlay layer for " + tail);
            // The six-face generator shape must not claim them.
            assertEquals(null, MachineBlockAssetsProvider.s6GeneratorDir(id),
                "id " + tail + " must not be a burning generator");
        }
        // A neighbouring non-laser id must not claim the family.
        assertEquals(null, MachineBlockAssetsProvider.s4Family(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/basic_processing/20001")));

        // The nine referenced textures must be packaged.
        for (String layer : new String[] {"colored", "overlay", "overlay_active"}) {
            for (String face : new String[] {"front", "back", "side"}) {
                String path = "/assets/gt6modern/textures/block/machine/lasers/laser_electric/"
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
     * The nineteen miniature portal rows reproduce {@code MultiTileEntityMiniPortal.sBlockBounds}
     * box for box. Every coordinate is asserted, not just the element count: the previous lock
     * counted thirteen elements and passed while four of them were zero-thickness
     * {@code z: 0->0} planes that sheared the model, so a count is not evidence of shape.
     *
     * <p>Expected bounds are the pinned source's {@code PX_P[n] = n/16} / {@code PX_N[n] =
     * 1 - n/16} pixel values, written out independently of the generator table so that editing
     * one coordinate in either place fails here.
     */
    @Test
    void miniPortalRowsUseTheThirteenSourceBoxes() throws IOException {
        int[][] expected = {
            {1, 1, 1, 15, 15, 15},   // pass 0 pane, L283
            {0, 0, 0, 16, 2, 2},     // pass 1, L285
            {0, 2, 0, 2, 14, 2},     // pass 2, L286
            {0, 0, 0, 2, 2, 16},     // pass 3, L287
            {14, 0, 0, 16, 2, 16},   // pass 4, L288
            {14, 2, 0, 16, 14, 2},   // pass 5, L289
            {0, 14, 0, 2, 16, 16},   // pass 6, L290
            {0, 14, 0, 16, 16, 2},   // pass 7, L291
            {0, 2, 14, 2, 14, 16},   // pass 8, L292
            {0, 0, 14, 16, 2, 16},   // pass 9, L293
            {0, 14, 14, 16, 16, 16}, // pass 10, L294
            {14, 2, 14, 16, 14, 16}, // pass 11, L295
            {14, 14, 0, 16, 16, 16}, // pass 12, L296
        };
        var entries = MachineCatalog.loadDefault().entries();
        int checked = 0;
        for (MachineCatalogEntry entry : entries) {
            if (entry.family() != org.gt6modern.core.machine.MachineFamily.PORTAL) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", entry.id().path());
            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(entry, id);
            assertTrue(model != null, "no S9 model for " + entry.id().path());
            JsonObject json = model.json();
            assertTrue(!json.getAsJsonObject("textures").has("all"),
                "id " + id + " must not fall through to the placeholder");
            JsonArray elements = json.getAsJsonArray("elements");
            assertEquals(13, elements.size(), "boxes of " + id);
            for (int pass = 0; pass < expected.length; pass++) {
                JsonObject element = elements.get(pass).getAsJsonObject();
                int[] from = ints(element.getAsJsonArray("from"));
                int[] to = ints(element.getAsJsonArray("to"));
                for (int axis = 0; axis < 3; axis++) {
                    assertEquals(expected[pass][axis], from[axis],
                        "pass " + pass + " from[" + axis + "] of " + id);
                    assertEquals(expected[pass][axis + 3], to[axis],
                        "pass " + pass + " to[" + axis + "] of " + id);
                    assertTrue(to[axis] > from[axis],
                        "pass " + pass + " axis " + axis + " must span, not be a plane: " + id);
                }
            }
            checked++;
        }
        assertEquals(19, checked, "the nineteen miniature portals");
    }

    /**
     * The pane must render in the translucent pass: its texture is the animated semi-transparent
     * nether portal, which {@code cutout_mipped} would alpha-test into opaque speckle.
     */
    @Test
    void miniPortalRowsRenderThePaneTranslucently() throws IOException {
        var entries = MachineCatalog.loadDefault().entries();
        int checked = 0;
        for (MachineCatalogEntry entry : entries) {
            if (entry.family() != org.gt6modern.core.machine.MachineFamily.PORTAL) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", entry.id().path());
            JsonObject json = MachineBlockAssetsProvider.s9Model(entry, id).json();
            assertEquals("minecraft:translucent", json.get("render_type").getAsString(),
                "render type of " + id);
            JsonArray elements = json.getAsJsonArray("elements");
            for (int pass = 0; pass < 13; pass++) {
                JsonObject faces = elements.get(pass).getAsJsonObject().getAsJsonObject("faces");
                String expectedTexture = pass == 0 ? "#portal" : "#frame";
                for (int side = 0; side < FACES.size(); side++) {
                    boolean rendered = MINI_PORTAL_SIDES[pass][side];
                    assertEquals(rendered, faces.has(FACES.get(side)),
                        "pass " + pass + " face " + FACES.get(side) + " of " + id);
                    if (rendered) {
                        assertEquals(expectedTexture,
                            faces.getAsJsonObject(FACES.get(side)).get("texture").getAsString(),
                            "pass " + pass + " face " + FACES.get(side) + " of " + id);
                    }
                }
            }
            checked++;
        }
        assertEquals(19, checked, "the nineteen miniature portals");
    }

    /** Source face order: SIDE_Y_NEG, SIDE_Y_POS, SIDE_Z_NEG, SIDE_Z_POS, SIDE_X_NEG, SIDE_X_POS. */
    private static final java.util.List<String> FACES =
        java.util.List.of("down", "up", "north", "south", "west", "east");

    /** {@code MultiTileEntityMiniPortal.sRenderedSides} L300-313, pass order, source side order. */
    private static final boolean[][] MINI_PORTAL_SIDES = {
        {true, true, true, true, true, true},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
        {true, true, false, false, true, true},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, true, true, false, false},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
    };

    /**
     * Every row's frame and pane texture, read from its own subclass's
     * {@code getFrameTexture}/{@code getPortalTexture} declaration in the pinned source, including
     * the {@code ST.block(mod, name, <replacement>)} third argument for the mod-compat rows.
     * Three rows are the #455 counterexamples: Erebus 32002 falls back to stone (not the portal),
     * Aroma 32096 to stone bricks, Atum 32005 to the GT limestone stone host.
     */
    @Test
    void miniPortalRowsCarryTheirOwnSubclassTextures() throws IOException {
        java.util.Map<String, String[]> expected = java.util.Map.ofEntries(
            java.util.Map.entry("32766", new String[]{
                "minecraft:block/obsidian", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32000", new String[]{
                "minecraft:block/end_portal_frame_top", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32001", new String[]{
                "minecraft:block/grass_block_top", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32002", new String[]{
                "minecraft:block/stone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32005", new String[]{
                "gt6modern:block/legacy/stone_hosts/gt.stone.limestone/stone",
                "minecraft:block/nether_portal"}),
            java.util.Map.entry("32006", new String[]{
                "minecraft:block/stone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32015", new String[]{
                "minecraft:block/glowstone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32051", new String[]{
                "minecraft:block/bedrock", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32096", new String[]{
                "minecraft:block/stone_bricks", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32097", new String[]{
                "minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32098", new String[]{
                "minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32099", new String[]{
                "minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32100", new String[]{
                "minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32101", new String[]{
                "minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32052", new String[]{
                "minecraft:block/oak_planks", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32053", new String[]{
                "minecraft:block/oak_planks", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32054", new String[]{
                "minecraft:block/quartz_block_side", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32003", new String[]{
                "minecraft:block/bedrock", "minecraft:block/nether_portal"}),
            java.util.Map.entry("32004", new String[]{
                "minecraft:block/cracked_stone_bricks", "minecraft:block/nether_portal"})
        );
        var entries = MachineCatalog.loadDefault().entries();
        int checked = 0;
        for (MachineCatalogEntry entry : entries) {
            if (entry.family() != org.gt6modern.core.machine.MachineFamily.PORTAL) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", entry.id().path());
            String tail = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
            String[] textures = expected.get(tail);
            assertTrue(textures != null, "unexpected portal row " + id);
            JsonObject json = MachineBlockAssetsProvider.s9Model(entry, id).json()
                .getAsJsonObject("textures");
            assertEquals(textures[0], json.get("frame").getAsString(), "frame of " + id);
            assertEquals(textures[1], json.get("portal").getAsString(), "pane of " + id);
            assertEquals(textures[0], json.get("particle").getAsString(), "particle of " + id);
            checked++;
        }
        assertEquals(19, checked, "the nineteen miniature portals");
    }

    @Test void exactlyThirteenCustomGearboxesHaveDedicatedThreeResourceDispatch() throws Exception {
        var entries = MachineCatalog.loadDefault().entries().stream().filter(CustomGearboxAssets::handles).toList();
        assertEquals(java.util.Set.of(24779,24789,24799,24809,24819,24829,24839,24849,24859,24869,24879,24889,24899),
            entries.stream().map(MachineCatalogEntry::legacyId).collect(java.util.stream.Collectors.toSet()));
        assertEquals(13, entries.size());
        for (var entry : entries) {
            var id = ResourceLocation.parse(entry.id().toString());
            for (String type : new String[]{"blockstates/", "models/block/", "models/item/"}) {
                try (var input = getClass().getResourceAsStream("/assets/gt6modern/" + type + id.getPath() + ".json")) {
                    org.junit.jupiter.api.Assertions.assertNotNull(input);
                    var actual = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8));
                    assertEquals(type.equals("blockstates/") ? CustomGearboxAssets.blockstate(id)
                        : type.equals("models/block/") ? CustomGearboxAssets.model(entry) : CustomGearboxAssets.item(id), actual);
                }
            }
        }
    }

    /**
     * D201: the four Crusher catalog shells 20021-20024 (MultiTileEntityBasicMachine, NBT_TEXTURE
     * "crusher") are real placed blocks — B02 #824's survival recipe outputs 20021 — and used to
     * fall through to the cube_all/iron_block placeholder because the T111 kinetic_crusher model
     * was mistaken for their art. They must now draw the imported machine/crusher layers with
     * the same facing x machine_state shape as every other basic_processing row, while every
     * other row's model stays on machine/basicmachines/<family>/.
     */
    @Test
    void crusherShellRowsUseImportedCrusherLayersInFacingStateShape() throws IOException {
        String base = "gt6modern:block/machine/crusher/";
        // facing -> y rotation of the north-authored model, and the face the model shows north.
        var facingRotations = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
        // Named texture keys are the face names the model refers to (#front, #back, ...); the
        // north face carries the legacy "front" layer, matching every basic_processing row.
        var faceForSide = Map.of(
            "north", "front", "south", "back", "west", "left", "east", "right", "up", "top", "down", "bottom");
        int checked = 0;
        for (int tail : new int[] {20021, 20022, 20023, 20024}) {
            MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(tail).getFirst();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern", entry.id().path());
            assertEquals("MultiTileEntityBasicMachine", entry.legacyClass(), "catalog class of " + tail);
            assertEquals("crusher", entry.texture(), "NBT_TEXTURE of " + tail);
            assertTrue(MachineCatalog.loadDefault().getByLegacyId(tail).stream()
                .anyMatch(e -> e.isModernRegistrationEligible()), "row " + tail + " is still delivered");
            assertEquals("crusher", MachineBlockAssetsProvider.basicProcessingTexture(id), "family of " + tail);

            // Blockstate: object-map variants for exactly four horizontal facings x two states.
            String statePath = "assets/gt6modern/blockstates/machine/basic_processing/" + tail + ".json";
            JsonObject state = generatedJson(statePath);
            JsonObject variants = state.getAsJsonObject("variants");
            assertEquals(8, variants.size(), "facing x machine_state variants of " + tail);
            for (var facing : facingRotations.entrySet()) {
                for (String mode : new String[] {"idle", "active"}) {
                    JsonObject variant = variants.getAsJsonObject(
                        "facing=" + facing.getKey() + ",machine_state=" + mode);
                    assertTrue(variant != null, "missing variant " + facing.getKey() + "/" + mode + " of " + tail);
                    assertEquals("gt6modern:block/machine/basic_processing/" + tail
                        + ("active".equals(mode) ? "_active" : ""), variant.get("model").getAsString());
                    assertEquals(facing.getValue(), variant.has("y") ? variant.get("y").getAsInt() : 0,
                        "y rotation of " + facing.getKey());
                }
            }

            // Models: cutout_mipped layered cube under the vanilla display-transform parent,
            // tinted by nothing, idle overlay vs active overlay_active.
            for (String mode : new String[] {"idle", "active"}) {
                String suffix = "idle".equals(mode) ? "" : "_active";
                String modelPath = "assets/gt6modern/models/block/machine/basic_processing/" + tail + suffix + ".json";
                String raw = generatedText(modelPath);
                assertTrue(!raw.contains("minecraft:block/iron_block"), "no placeholder in " + modelPath);
                JsonObject model = generatedJson(modelPath);
                assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
                // An element-only model inherits no display transforms; the crusher shells used
                // to get them through cube_all -> cube -> block/block and must keep them now.
                assertEquals("minecraft:block/block", model.get("parent").getAsString(),
                    "vanilla display-transform parent of " + modelPath);
                JsonObject textures = model.getAsJsonObject("textures");
                assertEquals(base + "colored/front", textures.get("particle").getAsString());
                for (var face : faceForSide.entrySet()) {
                    assertEquals(base + "colored/" + face.getValue(),
                        textures.get(face.getValue()).getAsString(), "colored " + face.getValue() + " of " + modelPath);
                    assertEquals(base + ("idle".equals(mode) ? "overlay/" : "overlay_active/") + face.getValue(),
                        textures.get("overlay_" + face.getValue()).getAsString(),
                        "overlay " + face.getValue() + " of " + modelPath);
                }
                assertEquals(13, textures.size(), "six colored, six overlay and particle in " + modelPath);
                JsonArray elements = model.getAsJsonArray("elements");
                assertEquals(2, elements.size(), "base + overlay cube in " + modelPath);
                for (int pass = 0; pass < 2; pass++) {
                    JsonObject element = elements.get(pass).getAsJsonObject();
                    int[] from = {element.getAsJsonArray("from").get(0).getAsInt(),
                        element.getAsJsonArray("from").get(1).getAsInt(),
                        element.getAsJsonArray("from").get(2).getAsInt()};
                    int[] to = {element.getAsJsonArray("to").get(0).getAsInt(),
                        element.getAsJsonArray("to").get(1).getAsInt(),
                        element.getAsJsonArray("to").get(2).getAsInt()};
                    org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {0, 0, 0}, from,
                        "full cube from in " + modelPath);
                    org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {16, 16, 16}, to,
                        "full cube to in " + modelPath);
                    JsonObject faces = element.getAsJsonObject("faces");
                    assertEquals(6, faces.size(), "six faces per pass in " + modelPath);
                    for (String face : faceForSide.keySet()) {
                        JsonObject value = faces.getAsJsonObject(face);
                        // The element refers to its layer by name: north/south/up/down use the
                        // face name; east takes the legacy "left" layer and west the "right" one.
                        String layerRef = face.equals("north") ? "front" : face.equals("south") ? "back"
                            : face.equals("up") ? "top" : face.equals("down") ? "bottom"
                            : face.equals("east") ? "left" : "right";
                        assertEquals("#" + (pass == 1 ? "overlay_" : "") + layerRef,
                            value.get("texture").getAsString(), "face " + face + " pass " + pass + " of " + modelPath);
                        assertEquals(face, value.get("cullface").getAsString(), "cullface " + face);
                        // Legacy tints the colored layer with mRGBa, whose default is UNCOLORED (white):
                        // no tint index here, matching every other basic_processing row.
                        assertTrue(!value.has("tintindex"), "no tint on pass " + pass + " of " + modelPath);
                    }
                }
                // Every referenced layer must be a packaged texture.
                for (var texture : textures.entrySet()) {
                    String ref = texture.getValue().getAsString();
                    assertTrue(ref.startsWith(base), "layer under machine/crusher: " + ref);
                    String png = "assets/gt6modern/textures/" + ref.substring("gt6modern:".length()) + ".png";
                    assertTrue(getClass().getClassLoader().getResource(png) != null, "packaged layer " + png);
                }
            }

            // Item model unchanged: still the idle block model, so the inventory icon is the static shell.
            String itemPath = "assets/gt6modern/models/item/machine/basic_processing/" + tail + ".json";
            assertEquals("gt6modern:block/machine/basic_processing/" + tail,
                generatedJson(itemPath).get("parent").getAsString(), "item parent of " + tail);
            checked++;
        }
        assertEquals(4, checked, "the four Crusher catalog shells");

        // Every other basic_processing family keeps the basicmachines/<name>/ roots.
        for (var sample : Map.of(20001, "oven", 20011, "shredder", 20111, "rollingmill", 22004, "autoclave").entrySet()) {
            String dir = MachineBlockAssetsProvider.basicProcessingDirectory(sample.getValue());
            assertEquals("gt6modern:block/machine/basicmachines/" + sample.getValue() + "/", dir);
            JsonObject model = generatedJson("assets/gt6modern/models/block/machine/basic_processing/" + sample.getKey() + ".json");
            assertEquals(dir + "colored/front", model.getAsJsonObject("textures").get("front").getAsString());
        }
    }

    private static String generatedText(String resource) throws IOException {
        try (var in = MachineBlockAssetsProviderTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertTrue(in != null, "missing generated resource " + resource);
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static JsonObject generatedJson(String resource) throws IOException {
        return com.google.gson.JsonParser.parseString(generatedText(resource)).getAsJsonObject();
    }

    private static int[] ints(JsonArray array) {
        int[] values = new int[array.size()];
        for (int i = 0; i < values.length; i++) values[i] = array.get(i).getAsInt();
        return values;
    }
}

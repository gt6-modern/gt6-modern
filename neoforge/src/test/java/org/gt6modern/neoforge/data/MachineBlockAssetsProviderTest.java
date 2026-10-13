// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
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
            boolean mass = id != 4000185 && id != 7300183;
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
                            assertEquals(mass, f.has("tintindex"));
                            if (mass) {
                                assertEquals(0, f.get("tintindex").getAsInt());
                            }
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
     * The five large-boiler multiblock mains (MultiTileEntityLargeBoiler, family
     * multiblock_energy, ids 17201-17205) must render the multiblockmains shape from the
     * texture name the loader registers them with, not the bare placeholder.
     *
     * <p>The authority is NOT the class's own sColoreds/sOverlays: those name
     * machines/tanks/boiler_steam but have no reader anywhere in the pinned tree (the class's
     * getTexture2 only calls super), and boiler_steam is the small boiler tank's set.
     * Loader_MultiTileEntities registers these rows with NBT_TEXTURE "largeboiler" and
     * TileEntityBase10MultiBlockBase resolves
     * machines/multiblockmains/large_boiler/colored (modern directory; the loader's NBT_TEXTURE name is "large_boiler"){,_front}/overlay{,_front}/{bottom,top,side}
     * from it - which is what ASSET_PROVENANCE states is the authority for this batch.
     */
    @Test
    void largeBoilerMainsUseTheNbtTextureMultiblockMainsShape() throws IOException {
        String dir = "multiblockmains/large_boiler";
        String base = "gt6modern:block/machine/" + dir + "/";
        // The shape's front/back/side naming, mirroring TileEntityBase10MultiBlockBase
        // (colored + colored_front for the base layer, overlay + overlay_front for the overlay).
        java.util.Map<String, String> expectedColored = java.util.Map.of(
            "bottom", base + "colored/bottom",
            "top", base + "colored/top",
            "side", base + "colored/side",
            "front", base + "colored_front/side");
        java.util.Map<String, String> expectedOverlay = java.util.Map.of(
            "overlay_bottom", base + "overlay/bottom",
            "overlay_top", base + "overlay/top",
            "overlay_side", base + "overlay/side",
            "overlay_front", base + "overlay_front/side");

        MachineCatalog catalog = MachineCatalog.loadDefault();
        int checked = 0;
        for (MachineCatalogEntry entry : catalog.entries()) {
            if (!entry.id().path().startsWith("machine/multiblock_energy/")) continue;
            int tail = entry.legacyId();
            if (tail < 17201 || tail > 17205) continue;
            assertEquals("MultiTileEntityLargeBoiler", entry.legacyClass(), "legacy class of " + tail);

            MachineBlockAssetsProvider.S9Model model = MachineBlockAssetsProvider.s9Model(
                entry, ResourceLocation.fromNamespaceAndPath("gt6modern", entry.id().path()));
            assertTrue(model != null, "no S9 model for " + tail);
            JsonObject textures = model.json().getAsJsonObject("textures");
            expectedColored.forEach((face, id) ->
                assertEquals(id, textures.get(face).getAsString(), face + " of " + tail));
            expectedOverlay.forEach((face, id) ->
                assertEquals(id, textures.get(face).getAsString(), face + " of " + tail));
            // Not the placeholder: no single "all" texture, and real elements.
            assertTrue(!textures.has("all"), "id " + tail + " must not fall through to the placeholder");
            assertTrue(model.json().has("elements"), "id " + tail + " must have elements");

            // Face-level binding, so a front/back swap cannot pass on the texture table alone.
            // Two render passes: the base element first, then the overlay element.
            assertEquals(2, model.json().getAsJsonArray("elements").size(), "render passes of " + tail);
            JsonObject baseFaces = model.json().getAsJsonArray("elements").get(0)
                .getAsJsonObject().getAsJsonObject("faces");
            assertEquals("#front", baseFaces.getAsJsonObject("north").get("texture").getAsString(), "north of " + tail);
            assertEquals("#back", baseFaces.getAsJsonObject("south").get("texture").getAsString(), "south of " + tail);
            assertEquals("#bottom", baseFaces.getAsJsonObject("down").get("texture").getAsString(), "down of " + tail);
            assertEquals("#top", baseFaces.getAsJsonObject("up").get("texture").getAsString(), "up of " + tail);
            JsonObject overlayFaces = model.json().getAsJsonArray("elements").get(1)
                .getAsJsonObject().getAsJsonObject("faces");
            assertEquals("#overlay_front", overlayFaces.getAsJsonObject("north").get("texture").getAsString(),
                "overlay north of " + tail);
            checked++;
        }
        assertEquals(5, checked, "the five large-boiler mains");

        // The multiblockmains shape is a facing machine: S9Model.facing is the dispatch input
        // that selects the facing blockstate form over the single-default-variant one, so
        // assert it directly - asserting the shape's own output would hold even if the
        // dispatch stopped asking for it.
        MachineCatalogEntry first = MachineCatalog.loadDefault().entries().stream()
            .filter((e) -> e.id().path().equals("machine/multiblock_energy/17201"))
            .findFirst().orElseThrow();
        assertTrue(MachineBlockAssetsProvider.s9Model(
            first, ResourceLocation.fromNamespaceAndPath("gt6modern", first.id().path())).facing(),
            "the large-boiler shape must request the facing blockstate");

        // These rows are hosted by the generic MachineBlock, whose FACING is horizontal-only
        // (HorizontalDirectionalBlock.FACING), so the blockstate must carry exactly the four
        // horizontal variants: the loader throws "Unknown value" for a facing=up/down value
        // the property does not have.
        JsonObject variants = MachineBlockAssetsProvider.horizontalFacingBlockstateJson(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/multiblock_energy/17201"))
            .getAsJsonObject("variants");
        assertEquals(4, variants.size(), "facing variants: " + variants.keySet());
        assertTrue(variants.has("facing=north"), "north variant present");
        assertTrue(!variants.has("facing=up") && !variants.has("facing=down"),
            "a horizontal-only machine must not emit vertical facings");
        // The dedicated blocks that really carry BlockStateProperties.FACING keep six.
        assertEquals(6, MachineBlockAssetsProvider.facingBlockstateJson(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/fluid_tank/10061"))
            .getAsJsonObject("variants").size(), "the dedicated pipeline keeps six facings");
        // The single-default-variant form is what a non-facing machine would get instead.
        assertEquals(1, MachineBlockAssetsProvider.blockstateJson(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/multiblock_energy/17201"))
            .getAsJsonObject("variants").size(), "the default form stays single-variant");

        // Every one of the twelve referenced textures must be packaged.
        for (String layer : new String[] {"colored", "colored_front", "overlay", "overlay_front"}) {
            for (String face : new String[] {"bottom", "top", "side"}) {
                String path = "/assets/gt6modern/textures/block/machine/" + dir + "/" + layer + "/" + face + ".png";
                try (java.io.InputStream stream = MachineBlockAssetsProviderTest.class.getResourceAsStream(path)) {
                    assertTrue(stream != null, "missing imported texture: " + path);
                }
            }
        }
    }
    /**
     * The large boiler rows carry five distinct catalog materials but one shared grayscale
     * shell, so the provider must give the base pass tintindex 0 (letting the client colour it)
     * and the overlay pass must stay untinted. Also pins the five material ids the client
     * registration resolves, so a catalog change that collapses them would fail here.
     */
    @Test
    void largeBoilerMainsTintTheirBasePassPerMaterial() throws IOException {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "machine/multiblock_energy/17201");
        JsonObject model = MachineBlockAssetsProvider.s9MultiBlockMainJson("multiblockmains/large_boiler", true);
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size(), "base pass plus overlay pass");
        JsonObject baseFaces = elements.get(0).getAsJsonObject().getAsJsonObject("faces");
        JsonObject overlayFaces = elements.get(1).getAsJsonObject().getAsJsonObject("faces");
        for (String side : new String[] {"north", "south", "west", "east", "up", "down"}) {
            assertEquals(0, baseFaces.getAsJsonObject(side).get("tintindex").getAsInt(),
                "base pass must be tintable on " + side);
            assertTrue(!overlayFaces.getAsJsonObject(side).has("tintindex"),
                "overlay pass must stay untinted on " + side);
        }

        var expected = new java.util.LinkedHashMap<Integer, String>();
        expected.put(17201, "gt6modern:stainless_steel");
        expected.put(17202, "gt6modern:titanium");
        expected.put(17203, "gt6modern:tungstensteel");
        expected.put(17204, "gt6modern:adamantium");
        expected.put(17205, "gt6modern:invar");
        var seen = new java.util.LinkedHashSet<String>();
        for (var entry : expected.entrySet()) {
            MachineCatalogEntry row = MachineCatalog.loadDefault().entries().stream()
                .filter((e) -> e.legacyId() == entry.getKey())
                .findFirst().orElseThrow();
            assertEquals(entry.getValue(), row.materialId(), "material of " + entry.getKey());
            seen.add(row.materialId());
        }
        assertEquals(5, seen.size(), "the five boilers must stay five distinct materials");
    }
}

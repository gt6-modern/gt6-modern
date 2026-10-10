// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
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
}

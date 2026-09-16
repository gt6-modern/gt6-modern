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
}

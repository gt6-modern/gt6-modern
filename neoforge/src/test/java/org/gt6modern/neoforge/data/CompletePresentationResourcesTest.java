// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Checks actual datagen artifacts consumed by the client model loader. */
class CompletePresentationResourcesTest {
    @Test
    void lemonAndLemonSliceKeepTheirDistinctLegacyInventoryArt() throws Exception {
        // MultiItemFood.java:273-274 at 3703e403: metadata 0 and 1 are
        // separate icons, not the same broad FOOD family placeholder.
        var lemon = item("standalone_multi_item_food_0").getAsJsonObject("textures");
        var slice = item("standalone_multi_item_food_1").getAsJsonObject("textures");
        assertNotEquals(lemon.get("layer0"), slice.get("layer0"),
            "Lemon and Lemon Slice must not both render as the vanilla bread icon");
        assertEquals("gt6modern:item/legacy/standalone/gt.multiitem.food/0",
            lemon.get("layer0").getAsString());
        assertEquals("gt6modern:item/legacy/standalone/gt.multiitem.food/1",
            slice.get("layer0").getAsString());
    }

    @Test
    void standaloneToolsUseTheirLayeredMaterialSensitiveModel() throws Exception {
        for (String tool : new String[] {"pickaxe", "chainsaw_lv", "pocket_knife", "rifle"}) {
            var model = item("standalone_tool_" + tool);
            assertNotNull(model.get("loader"), "ToolsGT tool cannot remain the vanilla iron pickaxe: " + tool);
            assertEquals("gt6modern:standalone_tool", model.get("loader").getAsString());
            assertEquals(tool, model.get("tool").getAsString());
        }
    }

    @Test
    void allHazmatInventoryIconsRetainTheirExactSetAndSlot() throws Exception {
        // Loader_Tools.java:68-96 and ItemArmorBase.java:157.
        for (String kind : new String[] {"biochemgas", "frost", "heat", "insect", "radiation", "universal"}) {
            String sourceKind = kind.equals("insect") ? "insects" : kind;
            String[] slots = {"head", "chest", "legs", "boots"};
            for (int slot = 0; slot < slots.length; slot++) {
                String texture = item("standalone_armor_hazmat_" + kind + "_" + slots[slot])
                    .getAsJsonObject("textures").get("layer0").getAsString();
                assertEquals("gt6modern:item/legacy/armor/hazard_" + sourceKind + "/" + slot, texture);
            }
        }
    }

    @Test
    void materialFormsDelegateToMaterialSensitiveModels() throws Exception {
        for (String form : new String[] {"ingot", "gem"}) {
            JsonObject model = item("form_" + form);
            assertNotNull(model.get("loader"),
                "A universal form model must consume the ItemStack material identity: " + form);
            assertEquals("gt6modern:material_form", model.get("loader").getAsString());
            assertEquals(form, model.get("form").getAsString());
        }
    }

    @Test
    void allFiveCompassesUseSixteenSourceNeedleFramesOverTheirOwnBase() throws Exception {
        for (int metadata = 11000; metadata <= 11004; metadata++) {
            var model = item("standalone_multi_item_random_tools_" + metadata);
            assertNotNull(model.get("overrides"), "Compass must select its needle from actual player/target inputs");
            assertEquals(16, model.getAsJsonArray("overrides").size());
        }
    }

    private static JsonObject item(String path) throws Exception {
        String resource = "/assets/gt6modern/models/item/" + path + ".json";
        try (var input = CompletePresentationResourcesTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, resource);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
    }
}

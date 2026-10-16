// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;
class UsbSwitchAssetsAndRecipesTest {
    @Test void fourteenFreshSourceRecipesHaveExactCountsShapesToolsAndProvenance() {
        var recipes=UsbSwitchCraftingRecipeProvider.recipes();assertEquals(14,recipes.size());
        for(int tier=1;tier<=4;tier++) for(String kind:List.of("stick","cable","hdd")) {
            var json=recipes.get(kind+"_"+tier);assertNotNull(json);assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());assertEquals(Set.of("id","count"),json.getAsJsonObject("result").keySet());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            int base=kind.equals("stick")?32000:kind.equals("cable")?32010:32020;
            assertEquals("gt6modern:standalone_multi_item_technological_"+(base+tier),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(kind.equals("hdd")?"PLT":"xWd",json.getAsJsonArray("pattern").get(0).getAsString());
            assertEquals(kind.equals("hdd")?"dRW":"PCP",json.getAsJsonArray("pattern").get(1).getAsString());
            assertEquals(kind.equals("hdd")?"TCP":"TCT",json.getAsJsonArray("pattern").get(2).getAsString());
            assertEquals("craftingToolScrewdriver",json.getAsJsonObject("key").getAsJsonObject("d").get("tool").getAsString());
            if(!kind.equals("hdd"))assertEquals("craftingToolWireCutter",json.getAsJsonObject("key").getAsJsonObject("x").get("tool").getAsString());
            int first=kind.equals("stick")?796:kind.equals("cable")?808:819;
            assertEquals(Integer.toString(first+tier-1),json.getAsJsonObject("source").get("legacyLines").getAsString());
        }
        assertEquals("UPU",recipes.get("usb_switch").getAsJsonArray("pattern").get(0).getAsString());
        assertEquals("CPC",recipes.get("hdd_switch").getAsJsonArray("pattern").get(0).getAsString());
        assertEquals("1132",recipes.get("usb_switch").getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("1133",recipes.get("hdd_switch").getAsJsonObject("source").get("legacyLines").getAsString());
    }
    @Test void exactConductorCircuitLaserAndNativeDiscBindingsDoNotInventProviders() {
        var recipes=UsbSwitchCraftingRecipeProvider.recipes();int[] wires={28700,29000,29250,29800},cables={28716,29016,29266,29800};
        for(int i=0;i<4;i++) {
            var stick=recipes.get("stick_"+(i+1)).getAsJsonObject("key");
            assertEquals("gt6modern:transport/electric_wire/"+wires[i],stick.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+(i+3),stick.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            var cable=recipes.get("cable_"+(i+1)).getAsJsonObject("key");
            assertEquals("gt6modern:transport/"+(i==3?"electric_wire/":"electric_cable/")+cables[i],cable.getAsJsonObject("C").getAsJsonObject("ingredient").get("item").getAsString());
            var disk=recipes.get("hdd_"+(i+1)).getAsJsonObject("key");
            assertEquals("gt6modern:standalone_multi_item_technological_11001",disk.getAsJsonObject("L").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(12,disk.getAsJsonObject("R").getAsJsonArray("ingredient").size());
            assertEquals("minecraft:music_disc_13",disk.getAsJsonObject("R").getAsJsonArray("ingredient").get(0).getAsJsonObject().get("item").getAsString());
        }
        for(String name:List.of("usb_switch","hdd_switch"))
            assertEquals("gt6modern:standalone_multi_item_technological_30503",recipes.get(name).getAsJsonObject("key").getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
    }
    @Test void sourceCubeHasSixUnrotatedPhysicalFacesAndOnlyBaseIsMaterialColored() {
        for(int id:List.of(19000,19001)) {
            var entry=MachineCatalog.loadDefault().getByLegacyId(id).getFirst();assertTrue(UsbSwitchAssets.handles(entry));
            var json=UsbSwitchAssets.model(entry);assertEquals(2,json.getAsJsonArray("elements").size());
            for(int layer=0;layer<2;layer++) {
                var faces=json.getAsJsonArray("elements").get(layer).getAsJsonObject().getAsJsonObject("faces");assertEquals(6,faces.size());
                for(String side:List.of("down","up","north","south","west","east")) {
                    var face=faces.getAsJsonObject(side);assertEquals(side,face.get("cullface").getAsString());
                    assertEquals(layer==0,face.has("neoforge_data"));assertFalse(face.has("rotation"));
                }
            }
            var variants=UsbSwitchAssets.blockstate(ResourceLocation.parse(entry.id().toString())).getAsJsonObject("variants");
            assertEquals(Set.of(""),variants.keySet());
            String family=id==19000?"usb_switch":"hdd_switch";
            assertEquals("gt6modern:block/machine/"+family+"/colored/bottom",json.getAsJsonObject("textures").get("colored_down").getAsString());
            assertEquals("gt6modern:block/machine/"+family+"/overlay/top",json.getAsJsonObject("textures").get("overlay_up").getAsString());
        }
    }
    @Test void officialGeneratedResourcesMustMatchProviderOutput() throws Exception {
        for(var e:UsbSwitchCraftingRecipeProvider.recipes().entrySet())assertEquals(e.getValue(),resource("data/gt6modern/recipe/b04/usb_switch/"+e.getKey()+".json"));
        for(int id:List.of(19000,19001)) {
            var entry=MachineCatalog.loadDefault().getByLegacyId(id).getFirst();String path="machine/computer/"+id;
            assertEquals(UsbSwitchAssets.model(entry),resource("assets/gt6modern/models/block/"+path+".json"));
            assertEquals(UsbSwitchAssets.blockstate(ResourceLocation.parse(entry.id().toString())),resource("assets/gt6modern/blockstates/"+path+".json"));
            assertEquals("gt6modern:block/"+path,resource("assets/gt6modern/models/item/"+path+".json").get("parent").getAsString());
        }
    }
    private static JsonObject resource(String path) throws Exception {
        try(var stream=UsbSwitchAssetsAndRecipesTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream,"Official datagen resource missing: "+path);
            return JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}

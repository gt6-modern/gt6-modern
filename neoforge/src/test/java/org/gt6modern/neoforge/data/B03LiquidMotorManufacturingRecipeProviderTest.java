// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.data.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03LiquidMotorManufacturingRecipeProviderTest {
    @Test void eightSourceRecipesHaveExactMaterialsContainersAndStableBytes(@TempDir Path root) throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        assertTrue(Files.isDirectory(folder),"missing liquid motor recipes");
        int[] ids={9147,9146,9145,9148,9149,9197,9198,9199};
        String[] materials={"bronze","arsenic_copper","arsenic_bronze","steel","invar","titanium","tungstensteel","iridium"};
        var bytes=new TreeMap<Path,String>();
        try(var files=Files.list(folder)){assertEquals(113,files.count());}
        for(int hot:new int[]{9103,9107,9108,9109,9153,9157,9158,9159}) assertTrue(Files.isRegularFile(folder.resolve("hot_fluid_generator_"+hot+".json")));
        for(int i=0;i<ids.length;i++) {
            var path=folder.resolve("liquid_motor_"+ids[i]+".json");bytes.put(path,Files.readString(path));
            var r=JsonParser.parseString(bytes.get(path)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",r.get("type").getAsString());
            assertEquals(List.of("PLP","SMS","GPC"),r.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(r.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/energy_converter/"+ids[i],r.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,r.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(""+(722+i),r.getAsJsonObject("source").get("legacyLines").getAsString());
            var keys=r.getAsJsonObject("key");assertEquals(Set.of("P","L","S","M","G","C"),keys.keySet());
            for(var entry:Map.of("P","plate_curved","S","stick","M","casing_machine_double","G","gear_gt","C","gear_gt_small").entrySet()) {
                var ingredient=keys.getAsJsonObject(entry.getKey()).get("ingredient");
                var alternatives=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
                var actual=new HashSet<String>();
                for(var e:alternatives) {var o=e.getAsJsonObject();assertEquals("gt6modern:form_"+entry.getValue(),o.get("items").getAsString());actual.add(o.getAsJsonObject("components").get("gt6modern:material_id").getAsString());}
                for(String materialId:actual) assertTrue(org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(
                    org.gt6modern.core.material.MaterialId.parse(materialId),entry.getValue(),1).isPresent(),materialId+"/"+entry.getValue());
                assertEquals(i==3?Set.of("gt6modern:steel","gt6modern:knightmetal","gt6modern:meteoric_steel"):Set.of("gt6modern:"+materials[i]),actual);
            }
            var lubricant=keys.getAsJsonObject("L").getAsJsonArray("ingredient");
            var expected=new HashSet<String>(List.of("gt6modern:lubricant_bucket","gt6modern:standalone_multi_item_bottles_32764"));
            for(int full:new int[]{2010,2110,2210,2310,2410,2510,2610,2710,2810})expected.add("gt6modern:standalone_multi_item_random_tools_"+full);
            assertEquals(11,lubricant.size());assertEquals(expected,lubricant.asList().stream().map(e->e.getAsJsonObject().get("item").getAsString()).collect(java.util.stream.Collectors.toSet()));
        }
        provider.run(CachedOutput.NO_CACHE).join();for(var e:bytes.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }
}

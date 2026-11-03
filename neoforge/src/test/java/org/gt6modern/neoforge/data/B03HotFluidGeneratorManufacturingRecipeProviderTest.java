// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.data.*;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03HotFluidGeneratorManufacturingRecipeProviderTest {
    @Test void eightRecipesUseRegisteredPartsExactSourceFlagsAndStableBytes(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        int[] ids = {9103,9107,9108,9109,9153,9157,9158,9159};
        int[] lines = {709,710,711,712,714,715,716,717};
        String[] casings = {"invar","tungsten","tungstensteel","tantalum_hafnium_carbide"};
        var bytes = new TreeMap<Path,String>();
        for(int i=0;i<8;i++) {
            var path = root.resolve("data/gt6modern/recipe/b03/hot_fluid_generator_"+ids[i]+".json");
            assertTrue(Files.exists(path), "missing HOT recipe "+ids[i]);
            bytes.put(path,Files.readString(path));
            var r = JsonParser.parseString(bytes.get(path)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",r.get("type").getAsString());
            assertEquals(List.of("PCP","OwO","PMP"),r.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(r.get("mirrored").getAsBoolean());
            assertEquals(""+lines[i],r.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityGeneratorHotFluid",r.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            assertEquals("gt6modern:machine/burning_box_generator/"+ids[i],r.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,r.getAsJsonObject("result").get("count").getAsInt());
            var key=r.getAsJsonObject("key");
            assertEquals(Set.of("P","C","O","M","w"),key.keySet());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals(Set.of("tool"),key.getAsJsonObject("w").keySet());
            assertParts(key,"P",i<4?"plate":"plate_quadruple",Set.of("lead"));
            assertParts(key,"C",i<4?"plate_double":"plate_dense",i%4==0?Set.of("copper","annealed_copper"):Set.of("annealed_copper"));
            assertParts(key,"M",i<4?"casing_machine":"casing_machine_quadruple",i%4==1?Set.of("tungsten","tungsten_sintered"):Set.of(casings[i%4]));
            assertEquals("gt6modern:transport/fluid_pipe/"+(i<4?26101:26103),key.getAsJsonObject("O").getAsJsonObject("ingredient").get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:bytes.entrySet()) assertEquals(e.getValue(),Files.readString(e.getKey()));
    }
    private static void assertParts(JsonObject keys,String symbol,String form,Set<String> expected) {
        var ingredient=keys.getAsJsonObject(symbol).get("ingredient");
        var members=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
        var actual=new HashSet<String>();
        for(var member:members) {
            var o=member.getAsJsonObject();
            assertEquals("neoforge:components",o.get("type").getAsString());
            assertEquals("gt6modern:form_"+form,o.get("items").getAsString());
            var material=o.getAsJsonObject("components").get("gt6modern:material_id").getAsString();
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.parse(material),form,1).isPresent());
            actual.add(material.substring("gt6modern:".length()));
        }
        assertEquals(expected.size(),members.size());assertEquals(expected,actual);
    }
}

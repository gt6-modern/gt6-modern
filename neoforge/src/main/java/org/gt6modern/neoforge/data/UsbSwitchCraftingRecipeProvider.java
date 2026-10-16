// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
/** Exact source USB/HDD recipes. This consumes registered parts; it does not manufacture B02 dependencies. */
public final class UsbSwitchCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public UsbSwitchCraftingRecipeProvider(PackOutput output) {this.output=output;}
    private static final String ITEMS="src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final String MACHINES="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String[] MATERIALS={"aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRES={28700,29000,29250,29800}, CABLES={28716,29016,29266,29800};
    static Map<String,JsonObject> recipes() {
        Map<String,JsonObject> result=new LinkedHashMap<>();
        for(int i=0;i<4;i++) {
            Map<String,JsonObject> keys=metal(MATERIALS[i]);
            keys.put("x",tool("craftingToolWireCutter"));keys.put("d",tool("craftingToolScrewdriver"));
            keys.put("W",conductor(WIRES[i],TransportKind.ELECTRIC_WIRE));keys.put("C",tag("gt6modern:circuit"+(i+3)));
            result.put("stick_"+(i+1),shaped(itemId(32001+i),List.of("xWd","PCP","TCT"),keys,ITEMS,796+i));
            keys=new LinkedHashMap<>(keys);keys.put("C",conductor(CABLES[i],i==3?TransportKind.ELECTRIC_WIRE:TransportKind.ELECTRIC_CABLE));
            result.put("cable_"+(i+1),shaped(itemId(32011+i),List.of("xWd","PCP","TCT"),keys,ITEMS,808+i));
            keys=metal(MATERIALS[i]);keys.put("d",tool("craftingToolScrewdriver"));keys.put("W",item(itemId(32011+i)));
            keys.put("C",tag("gt6modern:circuit"+(i+3)));keys.put("L",item(itemId(11001)));keys.put("R",records());
            result.put("hdd_"+(i+1),shaped(itemId(32021+i),List.of("PLT","dRW","TCP"),keys,ITEMS,819+i));
        }
        Map<String,JsonObject> keys=new LinkedHashMap<>();
        keys.put("M",material("casing_machine","steel_galvanized"));keys.put("T",material("screw","steel_galvanized"));
        keys.put("U",item(itemId(32013)));keys.put("P",item(itemId(30503)));keys.put("d",tool("craftingToolScrewdriver"));
        result.put("usb_switch",shaped("gt6modern:machine/computer/19000",List.of("UPU","TMT","UdU"),keys,MACHINES,1132));
        keys=new LinkedHashMap<>(keys);keys.put("C",tag("gt6modern:circuit3"));
        result.put("hdd_switch",shaped("gt6modern:machine/computer/19001",List.of("CPC","TMT","UdU"),keys,MACHINES,1133));
        return Collections.unmodifiableMap(result);
    }
    private static Map<String,JsonObject> metal(String material) {
        Map<String,JsonObject> keys=new LinkedHashMap<>();keys.put("P",material("plate",material));keys.put("T",material("screw",material));return keys;
    }
    private static JsonObject shaped(String id,List<String> rows,Map<String,JsonObject> bindings,String path,int line) {
        JsonObject r=new JsonObject();r.addProperty("type","gt6modern:source_crafting");r.addProperty("mirrored",false);
        JsonArray pattern=new JsonArray();rows.forEach(pattern::add);r.add("pattern",pattern);JsonObject keys=new JsonObject();
        bindings.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->keys.add(e.getKey(),e.getValue()));r.add("key",keys);
        JsonObject result=new JsonObject();result.addProperty("id",id);result.addProperty("count",1);r.add("result",result);
        String symbol=path.equals(ITEMS)?"CR.shaped":"aRegistry.add";JsonObject source=new JsonObject();
        source.addProperty("sourceEntryKey","source/"+path+"#L"+line+"#"+symbol+"@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath",path);source.addProperty("legacyLines",Integer.toString(line));source.addProperty("legacySymbol",symbol);r.add("source",source);return r;
    }
    private static JsonObject binding(JsonElement ingredient) {JsonObject r=new JsonObject();r.add("ingredient",ingredient);return r;}
    private static JsonObject item(String id) {JsonObject i=new JsonObject();i.addProperty("item",id);return binding(i);}
    private static JsonObject tag(String id) {JsonObject i=new JsonObject();i.addProperty("tag",id);return binding(i);}
    private static JsonObject tool(String role) {JsonObject b=new JsonObject();b.addProperty("tool",role);return b;}
    private static JsonObject material(String form,String name) {
        JsonObject i=new JsonObject(),components=new JsonObject();i.addProperty("type","neoforge:components");i.addProperty("items",MaterialFormKeys.formItemId(form).toString());
        components.addProperty("gt6modern:material_id","gt6modern:"+name);i.add("components",components);return binding(i);
    }
    private static JsonObject conductor(int legacy,TransportKind expected) {
        var conductor=CompleteTransportCatalog.loadDefault().byLegacyId(legacy).orElseThrow();
        if(conductor.kind()!=expected)throw new IllegalStateException("USB conductor kind mismatch: "+legacy);
        return item(conductor.id().toString());
    }
    private static JsonObject records() {
        // Native pinned record set; optional foreign record providers remain B12. No form_record substitute.
        JsonArray choices=new JsonArray();
        for(String name:new String[]{"13","cat","blocks","chirp","far","mall","mellohi","stal","strad","ward","11","wait"})
            choices.add(item("minecraft:music_disc_"+name).get("ingredient"));
        return binding(choices);
    }
    private static String itemId(int meta) {return "gt6modern:standalone_multi_item_technological_"+meta;}
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes=new ArrayList<>();recipes().forEach((name,recipe)->writes.add(DataProvider.saveStable(cache,recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("gt6modern/recipe/b04/usb_switch/"+name+".json"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    @Override public String getName() {return "Pinned USB/HDD switch and physical media acquisition";}
}

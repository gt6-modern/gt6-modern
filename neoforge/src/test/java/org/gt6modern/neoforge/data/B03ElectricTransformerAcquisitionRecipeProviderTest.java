// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03ElectricTransformerAcquisitionRecipeProviderTest {
    private static final String[] CASINGS={"tin_alloy","steel_galvanized","aluminium","stainless_steel",
        "chromium","titanium","iridium","osmium_elemental","trinitanium"};
    private static final String[] EXTRA_PLATES={"wrought_iron","cast_iron","iron_compressed","pig_iron",
        "meteoric_iron","meteorite","knightmetal","meteoric_steel"};
    private static final Set<String> PLATES=Set.of("iron","wrought_iron","cast_iron","iron_compressed","pig_iron",
        "meteoric_iron","meteorite","steel","knightmetal","meteoric_steel");
    private static final int[] W_SLOTS={0,2,6,8};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private record Variant(String label,List<ItemStack> grid) {}
    private record Wrong(int slot,ItemStack replacement,String label) {}

    @Test void exactPhysicalIronIntersectionAndCopperGroup() {
        var catalog=CompleteContentCatalog.loadDefault();
        var members=RuleMaterialProfiles.members("Iron").stream().map(p->p.materialId()).collect(Collectors.toSet());
        var actual=members.stream().filter(m->catalog.supports(m,"plate_double")).collect(Collectors.toSet());
        var expected=PLATES.stream().map(MaterialId::gt6Modern).collect(Collectors.toSet());
        assertEquals(expected,actual);
        assertEquals(11,members.size());
        assertTrue(members.contains(MaterialId.gt6Modern("enori")));
        assertFalse(catalog.supports(MaterialId.gt6Modern("enori"),"plate_double"));
        assertEquals(Set.of(MaterialId.gt6Modern("copper"),MaterialId.gt6Modern("annealed_copper")),
            RuleMaterialProfiles.members("Cu").stream().map(p->p.materialId()).collect(Collectors.toSet()));
        for(var m:PLATES)assertFalse(form(m,"plate_double").isEmpty());
    }

    @Test void sourceMetadataTypedBindingsNineUniqueOutputsAndStableBytes(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.list(folder)){assertEquals(196,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(9,paths.filter(p->p.getFileName().toString().startsWith("electric_transformer_")).count());}
        var counts=new HashMap<String,Integer>();
        try(var paths=Files.walk(root.resolve("data/gt6modern/recipe"))) {
            for(var p:paths.filter(Files::isRegularFile).toList()) {
                var json=JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                if(json.has("result")&&json.get("result").isJsonObject()&&json.getAsJsonObject("result").has("id")) {
                    counts.merge(json.getAsJsonObject("result").get("id").getAsString(),1,Integer::sum);
                }
            }
        }
        var before=new TreeMap<Path,String>();
        for(int i=0;i<CASINGS.length;i++) {
            int id=10040+i;var p=folder.resolve("electric_transformer_"+id+".json");before.put(p,Files.readString(p));
            var j=JsonParser.parseString(before.get(p)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
            assertEquals(List.of("WIW","XMx","WIW"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            var source=j.getAsJsonObject("source");
            assertEquals(Integer.toString(881+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityTransformerElectric",source.get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(881+i)+"#MultiTileEntityTransformerElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            var result="gt6modern:machine/energy_converter/"+id;
            assertEquals(result,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());assertEquals(1,counts.get(result));
            var key=j.getAsJsonObject("key");assertEquals(Set.of("W","I","X","M","x"),key.keySet());
            assertEquals("craftingToolWireCutter",key.getAsJsonObject("x").get("tool").getAsString());
            var plates=key.getAsJsonObject("I").getAsJsonArray("ingredient");
            assertEquals(10,plates.size());
            var materials=new HashSet<String>();
            for(var plate:plates)materials.add(typed(plate.getAsJsonObject(),"plate_double"));
            assertEquals(PLATES,materials);
            assertEquals(CASINGS[i],typed(key.getAsJsonObject("M").getAsJsonObject("ingredient"),"casing_machine"));
            assertWires(key,"W",i<3?List.of(28350,28400):List.of(28400));
            assertWires(key,"X",i<3?List.of(28353,28403):List.of(28403));
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }
    private static String typed(JsonObject ingredient,String form) {
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        var components=ingredient.getAsJsonObject("components");
        assertEquals(Set.of("gt6modern:material_id"),components.keySet());
        var id=components.get("gt6modern:material_id").getAsString();assertTrue(id.startsWith("gt6modern:"));
        return id.substring("gt6modern:".length());
    }
    private static void assertWires(JsonObject key,String symbol,List<Integer> ids) {
        var value=key.getAsJsonObject(symbol).get("ingredient");
        var expected=ids.stream().map(i->"gt6modern:transport/electric_wire/"+i).toList();
        var actual=value.isJsonArray()?value.getAsJsonArray().asList().stream().map(v->v.getAsJsonObject().get("item").getAsString()).toList()
            :List.of(value.getAsJsonObject().get("item").getAsString());
        assertEquals(expected,actual);
    }

    @Test void actualCodec77Legal111WrongAndNineMirrors(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int legal=0,wrong=0,mirrors=0;
        for(int i=0;i<CASINGS.length;i++) {
            int id=10040+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/electric_transformer_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var canonical=canonical(i);
            for(var variant:variants(canonical,i)) {
                var grid=variant.grid();assertTrue(grid.stream().noneMatch(ItemStack::isEmpty));
                var snapshots=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),id+" "+variant.label());
                var result=recipe.assemble(input,REG);
                assertEquals("gt6modern:machine/energy_converter/"+id,BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1,result.getCount());
                var remainder=recipe.getRemainingItems(input);
                assertEquals(ToolItemStateAdapter.read(grid.get(5)).orElseThrow().use(400,true).orElseThrow(),
                    ToolItemStateAdapter.read(remainder.get(5)).orElseThrow());
                assertEquals(grid.get(5).getItem(),remainder.get(5).getItem());assertEquals(1,remainder.get(5).getCount());
                for(int k=0;k<9;k++){assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));if(k!=5)assertTrue(remainder.get(k).isEmpty());}
                legal++;
            }
            for(var negative:negatives(i)) {
                assertFalse(negative.replacement().isEmpty());
                reject(recipe,replace(canonical,negative.slot(),negative.replacement()),id+" "+negative.label());wrong++;
            }
            var mirror=List.of(canonical.get(2),canonical.get(1),canonical.get(0),canonical.get(5),canonical.get(4),
                canonical.get(3),canonical.get(8),canonical.get(7),canonical.get(6));
            reject(recipe,mirror,id+" mirror");mirrors++;
        }
        assertEquals(77,legal);assertEquals(111,wrong);assertEquals(9,mirrors);
    }
    private static List<ItemStack> canonical(int tier) {
        int w=tier<3?28350:28400,x=tier<3?28353:28403;
        return List.of(transport("electric_wire",w),form("iron","plate_double"),transport("electric_wire",w),
            transport("electric_wire",x),form(CASINGS[tier],"casing_machine"),physicalTool("wirecutter"),
            transport("electric_wire",w),form("iron","plate_double"),transport("electric_wire",w));
    }
    private static List<Variant> variants(List<ItemStack> canonical,int tier) {
        var variants=new ArrayList<Variant>();
        variants.add(new Variant("canonical",canonical));
        if(tier<3) {
            for(int slot:W_SLOTS) variants.add(new Variant("annealed-W"+slot,
                replace(canonical,slot,transport("electric_wire",28400))));
            variants.add(new Variant("annealed-X3",replace(canonical,3,transport("electric_wire",28403))));
            var all=new ArrayList<>(canonical);
            for(int slot:W_SLOTS)all.set(slot,transport("electric_wire",28400));
            all.set(3,transport("electric_wire",28403));
            variants.add(new Variant("all-annealed",all));
        }
        for(int slot:new int[]{1,7}) {
            variants.add(new Variant("steel-I"+slot,replace(canonical,slot,form("steel","plate_double"))));
            if(tier==0||tier==8) for(String material:EXTRA_PLATES) variants.add(new Variant(material+"-I"+slot,
                replace(canonical,slot,form(material,"plate_double"))));
        }
        return variants;
    }

    private static List<Wrong> negatives(int tier) {
        int narrow=tier<3?28351:28401;
        int one=tier<3?28350:28400;
        int cableOne=tier<3?28366:28416;
        int cableFour=tier<3?28369:28419;
        var wrong=new ArrayList<>(List.of(
            new Wrong(4,form("bronze","casing_machine"),"wrong-casing-material"),
            new Wrong(4,form(CASINGS[tier],"casing_machine_double"),"wrong-casing-thickness"),
            new Wrong(1,form("iron","plate"),"wrong-single-plate"),
            new Wrong(7,form("bronze","plate_double"),"wrong-plate-material"),
            new Wrong(0,transport("electric_wire",narrow),"wrong-W-width"),
            new Wrong(3,transport("electric_wire",one),"wrong-X-width"),
            new Wrong(2,transport("electric_wire",28300),"wrong-W-material"),
            new Wrong(3,transport("electric_wire",28303),"wrong-X-material"),
            new Wrong(6,transport("electric_cable",cableOne),"insulated-W"),
            new Wrong(3,transport("electric_cable",cableFour),"insulated-X"),
            new Wrong(5,physicalTool("screwdriver"),"wrong-tool")));
        if(tier>=3) {
            wrong.add(new Wrong(8,transport("electric_wire",28350),"high-ordinary-copper-W"));
            wrong.add(new Wrong(3,transport("electric_wire",28353),"high-ordinary-copper-X"));
        }
        return wrong;
    }


    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> grid,String label) {
        var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null),label);assertTrue(recipe.assemble(input,REG).isEmpty(),label);
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty),label);
    }
    private static List<ItemStack> replace(List<ItemStack> grid,int slot,ItemStack replacement) {
        var result=new ArrayList<>(grid);result.set(slot,replacement);return result;
    }
    private static ItemStack physicalTool(String kind) {
        var tool=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+kind)));
        ToolItemStateAdapter.write(tool,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,5000,0,0,0,kind));return tool;
    }
    private static ItemStack form(String material,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(material),type,1);}
    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        assertEquals(key,BuiltInRegistries.ITEM.getKey(item));assertNotEquals(Items.AIR,item);return new ItemStack(item);
    }
}

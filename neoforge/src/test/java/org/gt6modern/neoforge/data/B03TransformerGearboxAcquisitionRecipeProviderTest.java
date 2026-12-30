// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03TransformerGearboxAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();
    private record Row(int id,int line,String mat,boolean early) {
        boolean wood(){return id==24808;}
        int axleSlot(){return 0;}
        int smallSlot(){return 1;}
        int caseSlot(){return 6;}
        String pattern(){return wood()?"ASL/SGS/PSA":"ASL/SGS/MSA";}
        String axle(){return "gt6modern:transport/rotational_axle/"+(id-7);}
        String result(){return "gt6modern:machine/energy_converter/"+id;}
    }
    private static final List<Row> ROWS=List.of(
        new Row(24808,1668,"wood_treated",true),new Row(24818,1677,"bronze",true),
        new Row(24778,1685,"brass",true),new Row(24788,1693,"arsenic_copper",true),
        new Row(24798,1701,"arsenic_bronze",true),new Row(24828,1709,"steel",false),
        new Row(24838,1717,"titanium",false),new Row(24848,1725,"tungstensteel",false),
        new Row(24858,1733,"iridium",false),new Row(24868,1741,"titanium_iridium",false),
        new Row(24878,1749,"trinitanium",false),new Row(24888,1757,"trinaquadalloy",false),
        new Row(24898,1765,"adamantium",false));

    @Test void exactUniqueTypedSourceAndStableProvider(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var p=Files.list(folder)){assertEquals(237,p.count());}
        try(var p=Files.list(folder)){assertEquals(13,p.filter(f->f.getFileName().toString().startsWith("transformer_gearbox_")).count());}
        var counts=new HashMap<String,Integer>();
        try(var ps=Files.walk(root.resolve("data/gt6modern/recipe"))) {
            for(var p:ps.filter(Files::isRegularFile).toList()) {
                var json=read(p);if(json.has("result")&&json.get("result").isJsonObject()&&json.getAsJsonObject("result").has("id"))
                    counts.merge(json.getAsJsonObject("result").get("id").getAsString(),1,Integer::sum);
            }
        }
        var before=new TreeMap<Path,byte[]>();
        for(var row:ROWS) {
            var path=folder.resolve("transformer_gearbox_"+row.id()+".json");before.put(path,Files.readAllBytes(path));var json=read(path);
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertEquals(List.of(row.pattern().split("/")),json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            var source=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+row.line()
                +"#MultiTileEntityTransformerRotation@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            assertEquals(row.result(),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());assertEquals(1,counts.get(row.result()));
            var keys=json.getAsJsonObject("key");assertEquals(Set.of("A","S","G","L",row.wood()?"P":"M"),keys.keySet());
            assertEquals(row.axle(),keys.getAsJsonObject("A").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(row.early()?Set.of("gt6modern:lubricant_bucket","gt6modern:seed_oil_bucket"):Set.of("gt6modern:lubricant_bucket"),
                Set.copyOf(ingredients(keys,"L").stream().map(x->x.get("item").getAsString()).toList()));
            var expected=row.id()==24828?Set.of("steel","knightmetal","meteoric_steel"):Set.of(row.mat());
            assertMaterial(keys,"S","gear_gt_small",expected);assertMaterial(keys,"G","gear_gt",expected);
            assertMaterial(keys,row.wood()?"P":"M",row.wood()?"plate":"casing_machine_double",expected);
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var p:before.entrySet())assertArrayEquals(p.getValue(),Files.readAllBytes(p.getKey()));
    }

    @Test void mapAndNetworkCodecNineteenLegalNinetyNineIndependentRejectedGrids(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int positives=0,negatives=0;
        for(int index=0;index<ROWS.size();index++) {
            var row=ROWS.get(index);var json=read(root.resolve("data/gt6modern/recipe/b03/transformer_gearbox_"+row.id()+".json"));
            var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
            var canonical=grid(row,false);
            accept(recipe,row,canonical);positives++;
            RegistryFriendlyByteBuf buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
            try {
                CODEC.streamCodec().encode(buffer,recipe);var roundTrip=CODEC.streamCodec().decode(buffer);
                assertEquals(recipe.source(),roundTrip.source());assertEquals(recipe.pattern(),roundTrip.pattern());
                assertTrue(ItemStack.matches(recipe.result(),roundTrip.result()));accept(roundTrip,row,canonical);
                if(row.early()){accept(recipe,row,grid(row,true));accept(roundTrip,row,grid(row,true));positives++;}
                if(row.id()==24828) {
                    var mixed=grid(row,false);mixed.set(1,part("knightmetal","gear_gt_small"));mixed.set(3,part("meteoric_steel","gear_gt_small"));
                    mixed.set(4,part("meteoric_steel","gear_gt"));mixed.set(6,part("knightmetal","casing_machine_double"));
                    mixed.set(7,part("meteoric_steel","gear_gt_small"));
                    accept(recipe,row,mixed);accept(roundTrip,row,mixed);positives++;
                }
            } finally {buffer.release();}
            var neighbor=ROWS.get(index==0?1:index-1);
            for(int slot:new int[]{row.axleSlot(),8}){reject(recipe,canonical,slot,item(neighbor.axle()));negatives++;}
            String wrong=row.wood()?"oak":row.mat().equals("bronze")?"brass":"bronze";
            reject(recipe,canonical,row.smallSlot(),part(wrong,"gear_gt_small"));negatives++;
            reject(recipe,canonical,4,part(wrong,"gear_gt"));negatives++;
            reject(recipe,canonical,row.caseSlot(),part(wrong,row.wood()?"plate":"casing_machine_double"));negatives++;
            reject(recipe,canonical,7,part(row.mat(),"gear_gt"));negatives++;
            reject(recipe,canonical,2,new ItemStack(Items.WATER_BUCKET));negatives++;
            if(!row.early()){reject(recipe,canonical,2,item("gt6modern:seed_oil_bucket"));negatives++;}
        }
        assertEquals(19,positives);assertEquals(99,negatives);
    }
    private static void assertMaterial(JsonObject keys,String key,String form,Set<String> expected) {
        var typed=ingredients(keys,key);assertEquals(expected.size(),typed.size());
        var actual=new HashSet<String>();
        for(var j:typed) {
            assertEquals("neoforge:components",j.get("type").getAsString());assertEquals("gt6modern:form_"+form,j.get("items").getAsString());
            assertEquals(Set.of("gt6modern:material_id"),j.getAsJsonObject("components").keySet());
            assertTrue(actual.add(j.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(expected.stream().map(x->"gt6modern:"+x).collect(java.util.stream.Collectors.toSet()),actual);
    }
    private static List<JsonObject> ingredients(JsonObject keys,String key) {
        var bound=keys.getAsJsonObject(key);assertEquals(Set.of("ingredient"),bound.keySet());var e=bound.get("ingredient");
        return e.isJsonArray()?e.getAsJsonArray().asList().stream().map(JsonElement::getAsJsonObject).toList():List.of(e.getAsJsonObject());
    }
    private static JsonObject read(Path p)throws Exception{return JsonParser.parseString(Files.readString(p)).getAsJsonObject();}
    private static List<ItemStack> grid(Row row,boolean seed) {
        String m=row.mat();var a=item(row.axle());var b=item(row.axle());
        return new ArrayList<>(List.of(a,part(m,"gear_gt_small"),item("gt6modern:"+(seed?"seed_oil_bucket":"lubricant_bucket")),
            part(m,"gear_gt_small"),part(m,"gear_gt"),part(m,"gear_gt_small"),part(m,row.wood()?"plate":"casing_machine_double"),
            part(m,"gear_gt_small"),b));
    }
    private static void accept(SourceCraftingRecipe recipe,Row row,List<ItemStack> grid) {
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertTrue(recipe.matches(input,null),row.result());var output=recipe.assemble(input,REG);
        assertEquals(row.result(),BuiltInRegistries.ITEM.getKey(output.getItem()).toString());assertEquals(1,output.getCount());
        var remain=recipe.getRemainingItems(input);assertEquals(9,remain.size());
        assertTrue(remain.get(2).is(Items.BUCKET));assertEquals(1,remain.get(2).getCount());
        for(int i=0;i<9;i++){if(i!=2)assertTrue(remain.get(i).isEmpty());assertTrue(ItemStack.matches(before.get(i),grid.get(i)));}
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> base,int slot,ItemStack wrong) {
        assertFalse(wrong.isEmpty());assertFalse(ItemStack.matches(base.get(slot),wrong));
        var grid=new ArrayList<>(base);grid.set(slot,wrong);var before=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
    private static ItemStack part(String material,String form) {
        var s=MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);assertFalse(s.isEmpty(),material+"/"+form);return s;
    }
    private static ItemStack item(String id) {
        var key=ResourceLocation.parse(id);var i=BuiltInRegistries.ITEM.get(key);assertNotEquals(Items.AIR,i);assertEquals(key,BuiltInRegistries.ITEM.getKey(i));
        return new ItemStack(i);
    }
}

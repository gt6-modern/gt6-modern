// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

class B02CompactMotorPistonAcquisitionRecipeProviderTest {
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final int[][] CABLES = {{28066}, {28366,28416}, {28716}, {29016}};
    private static final int[][] WIRES = {{28350,28400}, {28351,28401}, {28352,28402}, {28403}};
    private record Wrong(int slot, ItemStack replacement) {}

    @Test void compactMotorRetainsFiveSourceRowsAndOneHundredThirteenLegalGrids() {
        var recipes = B02AdvancedManufacturingRecipeProvider.recipes();
        var registry = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        int legal = 0, negatives = 0;
        for (int tier = 0; tier < 4; tier++) {
            var magnetic = tier == 0 ? List.of("iron_magnetic", "steel_magnetic")
                : List.of(tier == 3 ? "neodymium_magnetic" : "steel_magnetic");
            var decoders = new ArrayList<SourceCraftingRecipe>();
            for (int variant = 0; variant < magnetic.size(); variant++) {
                var name = "tier" + (tier + 1) + "_motor" + (tier == 0 ? "_" + magnetic.get(variant) : "");
                var j = recipes.get(name);
                int id = 12001 + tier;
                assertHeader(j, id, tier == 0 ? 407 + variant : 408 + tier, List.of("CWR", "WIW", "PWC"));
                var key = j.getAsJsonObject("key");
                assertEquals(java.util.Set.of("C","W","R","I","P"), key.keySet());
                assertConductors(key, "C", "electric_cable", CABLES[tier]);
                assertConductors(key, "W", "electric_wire", WIRES[tier]);
                assertMaterial(key, "R", TIERS.get(tier), "stick");
                assertMaterial(key, "P", TIERS.get(tier), "plate_curved");
                assertMaterial(key, "I", magnetic.get(variant), "stick");
                var recipe = decode(j, registry);
                decoders.add(recipe);
                int[] widths = WIRES[tier];
                for (int c0 : CABLES[tier]) for (int c8 : CABLES[tier])
                    for (int w1 : widths) for (int w3 : widths) for (int w5 : widths) for (int w7 : widths) {
                        var grid = motorGrid(tier, magnetic.get(variant), c0, c8, List.of(w1,w3,w5,w7));
                        assertPaid(recipe, registry, id, grid, Map.of());
                        legal++;
                    }
            }
            var canonical = motorGrid(tier, magnetic.getFirst(), CABLES[tier][0], CABLES[tier][0],
                java.util.Collections.nCopies(4, WIRES[tier][0]));
            var wrong = List.of(
                new Wrong(4, form(List.of("iron","steel","steel","neodymium").get(tier), "stick")),
                new Wrong(4, form(List.of("neodymium_magnetic","iron_magnetic","iron_magnetic","steel_magnetic").get(tier), "stick")),
                new Wrong(0, wire(List.of(28050,28350,28700,29000).get(tier))),
                new Wrong(1, wire(List.of(28351,28350,28351,28402).get(tier))),
                new Wrong(6, form(TIERS.get(tier), "plate")), new Wrong(2, form("bronze", "stick")));
            for (var bad : wrong) {
                for (var recipe : decoders) assertRejected(recipe, registry, canonical, bad);
                negatives++;
            }
        }
        assertEquals(113, legal);
        assertEquals(24, negatives);

        var previousIv = recipes.get("tier5_motor");
        assertHeader(previousIv,12005,412,List.of("CWR","WIW","PWC"));
        var key = previousIv.getAsJsonObject("key");
        assertConductors(key,"C","electric_cable",new int[]{29266});
        assertEquals("gt6modern:transport/electric_wire/28404", key.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
        assertMaterial(key,"I","neodymium_magnetic","stick");
        assertMaterial(key,"R","titanium","stick");
        assertMaterial(key,"P","titanium","plate_curved");
        assertPaid(decode(previousIv,registry),registry,12005,motorGrid(4,"neodymium_magnetic",29266,29266,
            java.util.Collections.nCopies(4,28404)),Map.of());
    }

    @Test void fiveCompactPistonsConsumeExactTierMotorAndScrewdriverRemainder() {
        var recipes = B02AdvancedManufacturingRecipeProvider.recipes();
        var registry = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        int legal = 0, negatives = 0;
        for (int tier = 0; tier < 5; tier++) {
            var j = recipes.get("tier" + (tier+1) + "_piston");
            int id = 12061 + tier;
            assertHeader(j,id,421,List.of("TPP","dSS","TMG"));
            var key = j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("T","P","d","S","M","G"),key.keySet());
            var material = TIERS.get(tier);
            assertMaterial(key,"T",material,"screw");
            assertMaterial(key,"P",material,"plate");
            assertMaterial(key,"S",material,"stick");
            assertMaterial(key,"G",material,"gear_gt_small");
            assertEquals("craftingToolScrewdriver",key.getAsJsonObject("d").get("tool").getAsString());
            assertEquals(techId(12001+tier),key.getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            var recipe = decode(j,registry);
            var grid = pistonGrid(tier);
            assertPaid(recipe,registry,id,grid,Map.of(3,400));
            legal++;
            var wrong = List.of(new Wrong(7, registered(techId(tier == 0 ? 12002 : 12001))),
                new Wrong(1,form(material,"plate_double")),new Wrong(0,form(material,"bolt")),
                new Wrong(4,form(material,"stick_long")),new Wrong(8,form(material,"gear_gt")),
                new Wrong(3,tool("hardhammer")));
            for (var bad : wrong) {
                assertRejected(recipe,registry,grid,bad);
                negatives++;
            }
        }
        assertEquals(5,legal);
        assertEquals(30,negatives);
    }

    private static void assertHeader(JsonObject j, int id, int line, List<String> rows) {
        assertNotNull(j);
        assertFalse(j.get("mirrored").getAsBoolean());
        assertEquals(rows,j.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList());
        assertEquals(techId(id),j.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
        var source = j.getAsJsonObject("source");
        assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java",source.get("legacyPath").getAsString());
        assertEquals(Integer.toString(line),source.get("legacyLines").getAsString());
        assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L"+line
            +"#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
    }

    private static void assertMaterial(JsonObject key,String symbol,String material,String form) {
        var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    private static void assertConductors(JsonObject key,String symbol,String family,int[] ids) {
        var actual=key.getAsJsonObject(symbol).getAsJsonArray("ingredient").asList().stream()
            .map(x -> x.getAsJsonObject().get("item").getAsString()).toList();
        var expected=java.util.Arrays.stream(ids).mapToObj(id -> "gt6modern:transport/"+family+"/"+id).toList();
        assertEquals(expected,actual);
        for (var i:expected) assertFalse(registered(i).isEmpty());
    }

    private static SourceCraftingRecipe decode(JsonObject j,RegistryAccess registry) {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(registry.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
    }

    private static List<ItemStack> motorGrid(int tier,String magnetic,int c0,int c8,List<Integer> w) {
        return List.of(cable(c0),wire(w.get(0)),form(TIERS.get(tier),"stick"),
            wire(w.get(1)),form(magnetic,"stick"),wire(w.get(2)),form(TIERS.get(tier),"plate_curved"),wire(w.get(3)),cable(c8));
    }

    private static List<ItemStack> pistonGrid(int tier) {
        var material=TIERS.get(tier);
        var screw=form(material,"screw");var plate=form(material,"plate");var rod=form(material,"stick");
        return List.of(screw,plate,plate,tool("screwdriver"),rod,rod,screw,registered(techId(12001+tier)),form(material,"gear_gt_small"));
    }

    private static void assertPaid(SourceCraftingRecipe recipe,RegistryAccess registry,int id,List<ItemStack> grid,Map<Integer,Integer> costs) {
        assertEquals(9,grid.size());
        assertTrue(grid.stream().allMatch(s -> !s.isEmpty() && s.getCount()==1));
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);
        assertTrue(recipe.matches(input,null), "lawful compact source "+id);
        assertTrue(ItemStack.matches(registered(techId(id)),recipe.assemble(input,registry)));
        var remains=recipe.getRemainingItems(input);
        for (int slot=0;slot<9;slot++) {
            assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
            if(costs.containsKey(slot)) {
                var before=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                assertTrue(remains.get(slot).is(grid.get(slot).getItem()));
                assertEquals(1,remains.get(slot).getCount());
                assertEquals(before.use(costs.get(slot),true).orElseThrow(),ToolItemStateAdapter.read(remains.get(slot)).orElseThrow());
            } else assertTrue(remains.get(slot).isEmpty());
        }
    }

    private static void assertRejected(SourceCraftingRecipe recipe,RegistryAccess registry,List<ItemStack> canonical,Wrong wrong) {
        assertFalse(wrong.replacement().isEmpty());
        assertFalse(ItemStack.matches(canonical.get(wrong.slot()),wrong.replacement()));
        var grid=new ArrayList<>(canonical);grid.set(wrong.slot(),wrong.replacement());
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null));
        assertTrue(recipe.assemble(input,registry).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for (int slot=0;slot<9;slot++) assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
    }

    private static String techId(int id) { return "gt6modern:standalone_multi_item_technological_"+id; }
    private static ItemStack cable(int id) { return registered("gt6modern:transport/electric_cable/"+id); }
    private static ItemStack wire(int id) { return registered("gt6modern:transport/electric_wire/"+id); }
    private static ItemStack form(String material,String variant) { return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1); }

    private static ItemStack registered(String id) {
        var location=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(location);
        assertNotSame(Items.AIR,item);assertEquals(location,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }

    private static ItemStack tool(String kind) {
        var stack=registered("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,5000,0,0,0,kind));
        return stack;
    }
}

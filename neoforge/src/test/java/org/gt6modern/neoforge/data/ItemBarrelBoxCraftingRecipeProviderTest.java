// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;

class ItemBarrelBoxCraftingRecipeProviderTest {
    static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    static final SourceCraftingRecipe.Serializer SHAPED = new SourceCraftingRecipe.Serializer();
    static final SourceShapelessRecipe.Serializer RESET = new SourceShapelessRecipe.Serializer();
    @org.junit.jupiter.api.Test void exact15RecipesAnd4ResetDirectionsKeepSourceToolsAndPatterns() {
        var recipes = ItemBarrelBoxCraftingRecipeProvider.recipes(); assertEquals(19, recipes.size());
        for (var v : ItemBarrelBoxVariant.values()) {
            var json = recipes.get("" + v.legacyId());
            if (!v.nativeRecipe()) { assertNull(json); continue; }
            var recipe = shaped(json); assertEquals(v.pattern(), recipe.pattern()); assertFalse(recipe.mirrored());
            assertEquals("" + v.sourceLine(), recipe.source().get("legacyLines"));
            assertTrue(recipe.matches(input(grid(v)), null)); assertTrue(recipe.assemble(input(grid(v)), REG).is(stack(v.id().toString()).getItem()));
            assertEquals(1, recipe.getResultItem(REG).getCount());
            var key = json.getAsJsonObject("key");
            if (!v.box()) assertEquals("craftingToolSoftHammer", key.getAsJsonObject("r").get("tool").getAsString());
            assertEquals("[{\"item\":\"minecraft:chest\"},{\"item\":\"minecraft:trapped_chest\"}]", key.getAsJsonObject("C").get("ingredient").toString());
            if (v.box()) {
                var reset = recipes.get("convert_" + v.legacyId() + "_to_" + v.resetTarget().legacyId());
                assertEquals("" + v.resetSourceLine(), reset.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals(v.resetTarget().id().toString(), reset.getAsJsonObject("result").get("id").getAsString());
            }
        }
    }
    @org.junit.jupiter.api.Test void anyWoodAcceptsSixSourceVanillaAll17NativeBothKindsAndSupportedPlateFamily() {
        var recipe = shaped(ItemBarrelBoxCraftingRecipeProvider.recipes().get("6998"));
        List<ItemStack> choices = new ArrayList<>();
        for (String species : List.of("oak","spruce","birch","jungle","acacia","dark_oak")) choices.add(stack("minecraft:"+species+"_planks"));
        for (var wood : NativeWoodStorageVariant.values()) for (String suffix : List.of("", "_fireproof")) {
            var plank = stack(wood.planksId() + suffix);
            if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) plank.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(java.util.Map.of("variant", ""+wood.plankVariant())));
            choices.add(plank);
        }
        for (var profile : RuleMaterialProfiles.members("Wood")) if (CompleteContentCatalog.loadDefault().supports(profile.materialId(), "plate")) choices.add(MaterialFormStacks.create(profile.materialId(), "plate", 1));
        assertTrue(choices.size() > 40);
        for (var choice : choices) { var grid = grid(ItemBarrelBoxVariant.LEAD); grid.set(3, choice); assertTrue(recipe.matches(input(grid), null), choice.toString()); }
        for (var wrong : List.of(new ItemStack(Items.OAK_LOG),new ItemStack(Items.MANGROVE_PLANKS),form("plate","plastic"))) { var grid=grid(ItemBarrelBoxVariant.LEAD);grid.set(3,wrong);assertFalse(recipe.matches(input(grid),null)); }
    }
    @org.junit.jupiter.api.Test void anyIronAndMagicIronUseOnlyActualLongRods() {
        for (var v : List.of(ItemBarrelBoxVariant.TREATED, ItemBarrelBoxVariant.DREAMWOOD)) {
            String family = v.fasteningMaterial().substring(4); var json = ItemBarrelBoxCraftingRecipeProvider.recipes().get(""+v.legacyId());
            var ingredient = json.getAsJsonObject("key").getAsJsonObject("S").getAsJsonArray("ingredient");
            Set<String> actual = new java.util.HashSet<>();
            var recipe = shaped(json);
            for (var element : ingredient) actual.add(element.getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            assertEquals(RuleMaterialProfiles.members(family).stream().filter(p -> CompleteContentCatalog.loadDefault().supports(p.materialId(),"stick_long")).map(p -> p.materialId().toString()).collect(Collectors.toSet()),actual);
            for (String material : actual) { var grid=grid(v);grid.set(4,MaterialFormStacks.create(MaterialId.parse(material),"stick_long",1));assertTrue(recipe.matches(input(grid),null)); }
        }
    }
    @org.junit.jupiter.api.Test void wrongMaterialFormChestToolAndUnmirroredBoxPositionsReject() {
        for (var v : ItemBarrelBoxVariant.values()) if (v.nativeRecipe()) {
            var recipe=shaped(ItemBarrelBoxCraftingRecipeProvider.recipes().get(""+v.legacyId())); var valid=grid(v);
            for(int i=0;i<9;i++) {
                var changed=new ArrayList<>(valid);changed.set(i,ItemStack.EMPTY);assertFalse(recipe.matches(input(changed),null));
                changed=new ArrayList<>(valid);changed.set(i,new ItemStack(Items.DIRT));assertFalse(recipe.matches(input(changed),null));
            }
            if(v.box()) {
                var mirror=new ArrayList<>(valid); for(int y=0;y<3;y++)for(int x=0;x<3;x++)mirror.set(y*3+x,valid.get(y*3+2-x));
                assertFalse(recipe.matches(input(mirror),null)); // may intentionally match the other canonical Box recipe
            }
            var remaining=recipe.getRemainingItems(input(valid));
            for(int i=0;i<9;i++) {
                if(ToolItemStateAdapter.read(valid.get(i)).isPresent()) {
                    assertFalse(remaining.get(i).isEmpty()); long wear=switch(v.pattern().get(i/3).charAt(i%3)){case 'r'->800;case 's'->100;case 'd'->400;default->throw new IllegalStateException();};
                    assertEquals(ToolItemStateAdapter.read(valid.get(i)).orElseThrow().damage()+wear,ToolItemStateAdapter.read(remaining.get(i)).orElseThrow().damage());
                } else assertTrue(remaining.get(i).isEmpty());
            }
        }
    }
    @org.junit.jupiter.api.Test void resetAcceptsFilledNamedMalformedAndPaidCoverCarrierButReturnsFreshAndCopiesNoState() {
        for(var v:ItemBarrelBoxVariant.values()) if(v.box()) {
            var recipe=reset(v);var base=stack(v.id().toString());
            var runtime=new CatalogMassStorageRuntime(v.capacity(),()->{},()->true);runtime.insert(new ItemStack(Items.DIAMOND,7),false);runtime.setMode(MassStorageState.MODE_SEALED);
            var filled=base.copy();var envelope=new CompoundTag();envelope.putInt("schema",1);envelope.putString("machine_id",v.id().toString());envelope.put("state",runtime.previewPortableState(REG,false));
            var saved=new CompoundTag();saved.put("gt6modern_mass_storage",envelope);filled.set(DataComponents.CUSTOM_DATA,CustomData.of(saved));filled.set(DataComponents.MAX_STACK_SIZE,1);
            assertEquals(1,filled.getMaxStackSize());
            var malformed=base.copy();var bad=new CompoundTag();bad.putString("gt6modern_mass_storage","malformed");malformed.set(DataComponents.CUSTOM_DATA,CustomData.of(bad));
            for(var carrier:List.of(base,filled,malformed)) {
                carrier.set(DataComponents.CUSTOM_NAME,Component.literal("Named paid box"));
                var data=carrier.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();data.putString("paid-cover-marker","installed");carrier.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
                var before=carrier.copy();var input=CraftingInput.of(1,1,List.of(carrier));assertTrue(recipe.matches(input,null));
                var output=recipe.assemble(input,REG);assertTrue(ItemStack.matches(stack(v.resetTarget().id().toString()),output));assertEquals(64,output.getMaxStackSize());
                assertTrue(recipe.getRemainingItems(input).getFirst().isEmpty());assertTrue(ItemStack.matches(before,carrier));
                assertFalse(recipe.matches(CraftingInput.of(2,1,List.of(carrier,new ItemStack(Items.STICK))),null));
                assertFalse(recipe.matches(CraftingInput.of(1,1,List.of(stack(v.resetTarget().id().toString()))),null));
            }
        }
    }
    @org.junit.jupiter.api.Test void all19CodecAndNetworkRoundTripBindings() {
        for(var v:ItemBarrelBoxVariant.values()) if(v.nativeRecipe()) {
            var recipe=shaped(ItemBarrelBoxCraftingRecipeProvider.recipes().get(""+v.legacyId()));
            recipe=shaped(SHAPED.codec().codec().encodeStart(REG.createSerializationContext(JsonOps.INSTANCE),recipe).getOrThrow().getAsJsonObject());
            var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
            try { SHAPED.streamCodec().encode(buf,recipe);var copy=SHAPED.streamCodec().decode(buf);assertTrue(copy.matches(input(grid(v)),null));assertEquals(recipe.source(),copy.source());assertEquals(0,buf.readableBytes()); } finally {buf.release();}
            if(v.box()) { var reset=reset(v);reset=RESET.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),RESET.codec().codec().encodeStart(REG.createSerializationContext(JsonOps.INSTANCE),reset).getOrThrow()).getOrThrow();buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
                try {RESET.streamCodec().encode(buf,reset);var copy=RESET.streamCodec().decode(buf);assertTrue(copy.matches(CraftingInput.of(1,1,List.of(stack(v.id().toString()))),null));assertEquals(reset.source(),copy.source());assertEquals(0,buf.readableBytes());}finally{buf.release();}
            }
        }
    }
    static SourceCraftingRecipe shaped(JsonObject json) { return SHAPED.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),json).getOrThrow(); }
    static SourceShapelessRecipe reset(ItemBarrelBoxVariant v) { return RESET.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),ItemBarrelBoxCraftingRecipeProvider.recipes().get("convert_"+v.legacyId()+"_to_"+v.resetTarget().legacyId())).getOrThrow(); }
    static CraftingInput input(List<ItemStack> grid) {return CraftingInput.of(3,3,grid);}
    static ItemStack stack(String id) {return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
    static ItemStack form(String form,String material) {return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    static ItemStack tool(String role) {var stack=stack("gt6modern:standalone_tool_"+role);ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("spruce"),100000,0,0,0,0,"default"));return stack;}
    static List<ItemStack> grid(ItemBarrelBoxVariant v) {
        List<ItemStack> grid=new ArrayList<>();
        for(var row:v.pattern())for(char c:row.toCharArray())grid.add(switch(c){
            case 'r'->tool("softhammer");case 's'->tool("saw");case 'd'->tool("screwdriver");case 'C'->new ItemStack(Items.CHEST);
            case 'P'->v.plankInput().equals("plankAnyWood")?new ItemStack(Items.OAK_PLANKS):form("plate",v.materialId().value().path());
            case 'T'->form("screw","plastic");case 'S'->form("stick_long",v.fasteningMaterial().equals("ANY.Iron")?"iron":v.fasteningMaterial().equals("ANY.MagicIron")?"manasteel":v.fasteningMaterial());default->throw new IllegalStateException();});
        return grid;
    }
}

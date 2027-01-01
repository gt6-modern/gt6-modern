// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.junit.jupiter.api.Test;

class B02LvAutocrafterPoweredPaperRecipeTest {
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void onlyOneExactTypedUsedPaperSlotIsEligible(){
        var used=paper(7011,new ItemStack(Items.OAK_LOG),false);
        var grid=LvAutocrafterPaperRecipeResolver.singleTemplate(used,REG).orElseThrow();
        assertEquals(9,grid.size());
        assertTrue(ItemStack.matches(new ItemStack(Items.OAK_LOG),grid.get(0)));
        assertTrue(grid.subList(1,9).stream().allMatch(ItemStack::isEmpty));
        assertTrue(LvAutocrafterPaperRecipeResolver.singleTemplate(paper(7010,new ItemStack(Items.OAK_LOG),false),REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.singleTemplate(paper(7011,new ItemStack(Items.OAK_LOG,2),false),REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.singleTemplate(paper(7011,new ItemStack(Items.OAK_LOG),true),REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.singleTemplate(ItemStack.EMPTY,REG).isEmpty());
    }
    @Test void exactPhysicalSourceSlotsOnlyPreserveIndicesAndRejectDifferentItemComponents(){
        var plan=new ItemStack(Items.OAK_LOG);var owned=new ArrayList<ItemStack>();
        for(int i=0;i<12;i++)owned.add(ItemStack.EMPTY);
        owned.set(0,new ItemStack(Items.BIRCH_LOG));owned.set(4,new ItemStack(Items.OAK_LOG,2));owned.set(9,plan.copy());
        var altered=plan.copy();var data=new CompoundTag();data.putBoolean("different",true);altered.set(DataComponents.CUSTOM_DATA,CustomData.of(data));owned.set(3,altered);
        var exact=LvAutocrafterPaperRecipeResolver.exactInputs(plan,owned,REG,new ItemStackRecipeAdapter());
        assertEquals(12,exact.size());assertEquals(2,exact.get(4).itemCount());
        for(int i=0;i<12;i++)if(i!=4)assertEquals(0,exact.get(i).itemCount());
        assertEquals(2,owned.get(4).getCount());assertTrue(ItemStack.matches(altered,owned.get(3)));
    }
    private static ItemStack paper(int id,ItemStack stack,boolean extra){
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_"+id));
        var paper=new ItemStack(item);var data=new CompoundTag();data.putInt("version",1);data.put("slot_0",stack.save(REG));
        if(extra)data.put("slot_1",stack.save(REG));var root=new CompoundTag();root.put("gt6modern_crafting_blueprint",data);
        paper.set(DataComponents.CUSTOM_DATA,CustomData.of(root));return paper;
    }
}

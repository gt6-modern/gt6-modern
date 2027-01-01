// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Shared real survival cursor, payment and recovery witness for B03 source diagnostics. */
final class B03AcquisitionWorkbenchTestSupport {
    private final String marker;

    B03AcquisitionWorkbenchTestSupport(String marker) {
        this.marker = marker;
    }

    void positive(GameTestHelper h,boolean heater){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=open(h,actor);
            paidControl(actor,menu,heater,"standalone");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    void paidControl(ServerPlayer actor,CraftingMenu menu,boolean heater,String context){
        int id=heater?10001:20041;
        try {
            List<ItemStack> grid;
            if(heater){
                var screw=typed("steel_galvanized","screw");
                var wire=item("transport/electric_wire/28350");
                grid=List.of(screw.copy(),wire.copy(),screw.copy(),wire.copy(),
                    typed("steel_galvanized","casing_machine_double"),wire.copy(),
                    screw.copy(),wire.copy(),physicalTool(actor));
            } else {
                grid=List.of(typed("bronze","screw"),typed("diamond","plate_gem_tiny"),
                    typed("bronze","gear_gt_small"),physicalTool(actor),
                    typed("bronze","casing_machine_double"),typed("bronze","gear_gt"),
                    ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
            }
            var before=transfer(actor,menu,grid);
            var expected=item((heater?"machine/energy_converter/":"machine/basic_processing/")+id);
            fixture(matchesResult(menu,expected),"known source control preview "+id);
            actualPay(actor,menu,before,expected,Map.of(heater?8:3,400),heater?8:5);
            System.out.println(marker+"_CONTROL id="+id+" context="+context+
                " actualPaid=1 solidsConsumed="+(heater?8:5)+" screwdriverWear=400 repeatTake=0 result=PASS");
        } catch(GameTestAssertException failure){
            fixture(false,context+" real prerequisite "+id+" failed: "+failure.getMessage());
        }
    }

    CraftingMenu open(GameTestHelper h,ServerPlayer actor){
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()&&actor.mayBuild()
            &&actor.connection!=null,"ordinary connected noncreative survival actor");
        try{return bench(h,actor);}
        catch(GameTestAssertException failure){fixture(false,"actual workbench: "+failure.getMessage());throw failure;}
    }

    boolean matchesResult(CraftingMenu menu,ItemStack expected){
        var preview=menu.getSlot(0).getItem();
        return preview.is(expected.getItem())&&preview.getCount()==1;
    }

    List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        fixture(grid.size()==9&&menu.getCarried().isEmpty(),"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty destination "+i);
            if(before.get(i).isEmpty())continue;
            fixture(before.get(i).getCount()==1,"one registered physical ingredient "+i);
            menu.setCarried(before.get(i).copy());
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor placement "+i);
        }
        unchanged(menu,before);
        return before;
    }

    void unchanged(CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++)boundary(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
            "actual preview or TAKE debited slot "+i);
    }

    void emptyTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        unchanged(menu,before);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        boundary(menu.getCarried().isEmpty(),"empty actual TAKE yielded item");
        unchanged(menu,before);
    }

    void recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++){
            boundary(menu.getCarried().isEmpty(),"empty recovery cursor");
            if(before.get(i).isEmpty()){
                boundary(menu.getSlot(i+1).getItem().isEmpty(),"expected empty recovery slot "+i);
                continue;
            }
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            boundary(ItemStack.matches(before.get(i),menu.getCarried())&&menu.getSlot(i+1).getItem().isEmpty(),
                "actual physical cursor recovery slot "+i);
            menu.setCarried(ItemStack.EMPTY);
        }
    }

    ItemStack actualPay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,ItemStack expected,
                                  Map<Integer,Integer> costs,int expectedSolids){
        unchanged(menu,before);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();
        boundary(actual.is(expected.getItem())&&actual.getCount()==1,"actual exact result TAKE1 "+key(expected));
        menu.setCarried(ItemStack.EMPTY);
        var remainder=new ArrayList<ItemStack>(9);
        int solids=0;
        for(int i=0;i<9;i++){
            var current=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)){
                var old=ToolItemStateAdapter.read(before.get(i));
                var now=ToolItemStateAdapter.read(current);
                boundary(old.isPresent()&&now.isPresent()&&current.is(before.get(i).getItem())
                    &&current.getCount()==1&&old.get().use(costs.get(i),true).equals(now),"typed tool remainder "+i);
            } else {
                boundary(current.isEmpty(),"unpaid or unexpected component remainder "+i);
                if(!before.get(i).isEmpty())solids++;
            }
            remainder.add(current.copy());
        }
        boundary(solids==expectedSolids,"actual paid solid count "+solids+" expected "+expectedSolids);
        boundary(menu.getSlot(0).getItem().isEmpty(),"repeat preview after source TAKE");
        emptyTake(actor,menu,remainder);
        recover(actor,menu,remainder);
        return actual;
    }

    ItemStack typed(String material,String kind){
        try {
            var stack=form(material,kind);
            fixture(!stack.isEmpty()&&stack.getCount()==1,"physical supplied form "+material+"/"+kind);
            return stack;
        } catch(IllegalArgumentException failure){fixture(false,"unsupported supplied form "+material+"/"+kind);throw failure;}
    }

    private ItemStack physicalTool(ServerPlayer actor){
        try {
            var stack=tool(actor,"iron_screwdriver");
            fixture(!stack.isEmpty()&&stack.getCount()==1&&ToolItemStateAdapter.read(stack).isPresent(),"physical screwdriver");
            return stack;
        } catch(java.util.NoSuchElementException failure){fixture(false,"registered screwdriver unavailable");throw failure;}
    }

    ItemStack item(String path){
        var id=ResourceLocation.parse("gt6modern:"+path);
        var item=BuiltInRegistries.ITEM.get(id);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"registered exact item "+id);
        return new ItemStack(item);
    }

    String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}

    void fixture(boolean ok,String detail){
        if(!ok){
            System.out.println(marker+"_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);
        }
    }

    private void boundary(boolean ok,String detail){
        if(!ok){
            System.out.println(marker+"_PAYMENT_BOUNDARY "+detail);
            throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);
        }
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual tier-four workbench diagnosis; legal parts and tools are explicit fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TungstensteelCoreMachineAcquisitionDiagnosticGameTests {
    private record Shape(int id,String grid,String casing,String small) {}
    private record Payment(String status,ItemStack machine) {}
    private static final String DOUBLE="casing_machine_double";
    private static final List<Shape> ORE_WOOD=List.of(
        new Shape(20014,"GDGhMw   ",DOUBLE,"gear_gt_small"),
        new Shape(20024,"DMDhSw   ",DOUBLE,"spring"),
        new Shape(20044,"TDSdMG   ",DOUBLE,"gear_gt_small"),
        new Shape(20054,"WxWRMRSwS",DOUBLE,"spring"),
        new Shape(20064,"DGSwMS   ",DOUBLE,"gear_gt_small"));
    private static final List<Shape> FORMING=List.of(
        new Shape(20104,"PPRwMS   ",DOUBLE,"spring"),
        new Shape(20114,"Gh M  Gw ",DOUBLE,"gear_gt_small"),
        new Shape(20124,"wS GMG Sh",DOUBLE,"gear_gt_small"),
        new Shape(20134,"wG GMG Gh",DOUBLE,"gear_gt_small"),
        new Shape(20144,"SSSwGhSMS","casing_machine_quadruple","gear_gt_small"),
        new Shape(20154,"SGSwMh   ","casing_machine","gear_gt_small"));

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void tungstensteelOreWoodSourceWorkbenchBaseline(GameTestHelper helper) { run(helper,ORE_WOOD); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void tungstensteelFormingSourceWorkbenchBaseline(GameTestHelper helper) { run(helper,FORMING); }

    private static void run(GameTestHelper helper,List<Shape> shapes) {
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table=helper.absolutePos(new BlockPos(1,1,1));var level=helper.getLevel();
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1,0,0));
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(player.containerMenu instanceof CraftingMenu,"actual survival workbench not open");
        var menu=(CraftingMenu)player.containerMenu;
        var absent=new ArrayList<String>();
        for(var shape:shapes) {
            require(probe(helper,player,menu,shape,"titanium",shape.id()-1).status().equals("PASS"),"paid titanium control failed "+(shape.id()-1));
            rejectWrongCasing(helper,player,menu,shape);
            if(shape.id()==20064)rejectWrongSawHead(helper,player,menu,shape);
            if(shape.id()==20154)rejectWrongGear(helper,player,menu,shape);
            String result=probe(helper,player,menu,shape,"tungstensteel",shape.id()).status();
            if(!result.equals("PASS"))absent.add(shape.id()+":"+result);
        }
        player.closeContainer();
        require(absent.isEmpty(),"legal tungstensteel source workbench routes absent/conflicting with paid titanium controls "+absent);
        helper.succeed();
    }

    private static Payment probe(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape,String material,int id) {
        var before=fill(helper,menu,shape,material,-1,ItemStack.EMPTY);
        var expected=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id));
        require(expected!=Items.AIR,"missing registered identity "+id);
        var preview=menu.getSlot(0).getItem();
        unchanged(menu,before,"preview debited "+id);
        String result;
        ItemStack acquired=ItemStack.EMPTY;
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"empty preview produced output "+id);
            unchanged(menu,before,"absent preview debited "+id);
            result="ABSENT_NO_DEBIT";
        } else if(!preview.is(expected)) {
            result="OTHER_PREVIEW:"+BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().is(expected)&&menu.getCarried().getCount()==1,"wrong single paid result "+id);
            acquired=menu.getCarried().copy();
            menu.setCarried(ItemStack.EMPTY);
            for(int slot=0;slot<9;slot++) {
                char symbol=shape.grid().charAt(slot);var remain=menu.getSlot(slot+1).getItem();
                if("hwdx".indexOf(symbol)>=0) {
                    var old=ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                    var now=ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(slot).getItem())&&remain.getCount()==1
                        &&now.equals(old.use(symbol=='w'?800:400,true).orElseThrow()),"wrong actual tool wear "+id+" "+slot);
                } else require(remain.isEmpty(),"unpaid input "+id+" "+slot);
            }
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"unpaid repeated TAKE "+id);
            result="PASS";
        }
        clear(menu);
        System.out.println("B02_TUNGSTENSTEEL_CORE_ACQUISITION id="+id+" material="+material+" result="+result);
        return new Payment(result,acquired);
    }
    private static void rejectWrongCasing(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape) {
        int index=shape.grid().indexOf('M');require(index>=0,"missing source casing slot");
        var before=fill(helper,menu,shape,"tungstensteel",index,form("titanium",shape.casing()));
        require(menu.getSlot(0).getItem().isEmpty(),"wrong-tier casing preview "+shape.id());
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"mixed grade payout "+shape.id());unchanged(menu,before,"mixed grade debit");
        clear(menu);System.out.println("B02_TUNGSTENSTEEL_CORE_REJECT id="+shape.id()+" noPreviewNoDebit=true");
    }
    private static void rejectWrongSawHead(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape){
        int slot=shape.grid().indexOf('G');
        var wrong=form("steel","tool_head_buzz_saw");
        require(!wrong.isEmpty(),"missing wrong saw fixture");
        var before=fill(helper,menu,shape,"tungstensteel",slot,wrong);
        require(menu.getSlot(0).getItem().isEmpty(),"wrong Steel blade previewed Tungstensteel Buzzsaw");
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"wrong blade produced unpaid Buzzsaw");
        unchanged(menu,before,"wrong blade debit");clear(menu);
        System.out.println("B02_TUNGSTENSTEEL_CORE_REJECT id=20064 symbol=G noPreviewNoDebit=true");
    }
    private static void rejectWrongGear(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape) {
        int slot=shape.grid().indexOf('G');
        var before=fill(helper,menu,shape,"tungstensteel",slot,form("titanium","gear_gt"));
        require(menu.getSlot(0).getItem().isEmpty(),"wrong Titanium gear previewed Tungstensteel Wiremill");
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"wrong gear produced payout");
        unchanged(menu,before,"wrong gear debit");clear(menu);
        System.out.println("B02_TUNGSTENSTEEL_CORE_REJECT id=20154 symbol=G noPreviewNoDebit=true");
    }
    private static List<ItemStack> fill(GameTestHelper helper,CraftingMenu menu,Shape shape,String material,int changed,ItemStack substitute) {
        require(shape.grid().length()==9,"source grid width "+shape.id());
        var before=new ArrayList<ItemStack>();
        for(int slot=0;slot<9;slot++) {
            char symbol=shape.grid().charAt(slot);
            var item=slot==changed?substitute.copy():component(helper,shape,material,symbol);
            require(symbol==' '||!item.isEmpty(),"fixture unavailable "+shape.id()+" "+material+" slot "+slot);
            before.add(item.copy());menu.getSlot(slot+1).set(item);
        }
        return before;
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before,String message) {
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),message+" "+i);
    }
    private static void clear(CraftingMenu menu) { for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY); }
    private static ItemStack component(GameTestHelper helper,Shape shape,String material,char c) {
        return switch(c) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper,"iron_wrench");
            case 'h' -> tool(helper,"iron_hardhammer");
            case 'd' -> tool(helper,"iron_screwdriver");
            case 'x' -> tool(helper,"iron_wirecutter");
            case 'M' -> form(material,shape.casing());
            case 'G' -> shape.id()==20064?form("cobalt_brass","tool_head_buzz_saw"):form(material,"gear_gt");
            case 'D' -> switch(shape.id()) {
                case 20014 -> form("diamond","plate_gem");
                case 20024 -> new ItemStack(Items.DIAMOND);
                case 20044 -> form("diamond","plate_gem_tiny");
                case 20064 -> form("diamond","dust");
                default -> throw new IllegalArgumentException("unknown source diamond slot");
            };
            case 'S' -> form(material,shape.small());
            case 'T' -> form(material,"screw");
            case 'W' -> form(material,"wire_fine");
            case 'R' -> form(material,"stick");
            case 'P' -> form(material,"plate_quintuple");
            default -> throw new IllegalArgumentException("unknown source component "+c);
        };
    }
    private static ItemStack form(String material,String form) {return form(material,form,1);}
    private static ItemStack form(String material,String form,int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);
    }
    private static ItemStack tool(GameTestHelper helper,String name) {
        var level=helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name)).orElseThrow()
            .value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean condition,String message) {if(!condition)throw new GameTestAssertException(message);}
}

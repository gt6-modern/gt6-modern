// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.item.BlockItem;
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

/** Sole Loader288 source acquisition with supplied registered plates; not ore, alloy or heat processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TaHfCInnerCrucibleAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_TAHFC_INNER_CRUCIBLE_ACQUISITION";
    private static final String MATERIAL="tantalum_hafnium_carbide";
    private static final Map<Integer,Integer> COSTS=Map.of(1,400,4,800);
    private record Probe(String label,int id,List<ItemStack> grid,Map<Integer,Integer> costs){}
    private record Wrong(String reason,List<ItemStack> grid){}

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void tantalumHafniumCarbideInnerCrucibleRequiresSourceWorkbenchPayment(GameTestHelper helper){
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var menu=bench(helper,actor);var issues=new ArrayList<String>();
        int paid=0,absent=0,negative=0,other=0,fixture=0,controls=0;
        for(var control:List.of(new Probe("w-family",1024,grid(actor,"tungsten"),COSTS),
            new Probe("iridium",1039,grid(actor,"iridium"),COSTS))){
            try{
                requireFullFixture(control.grid());fill(menu,control.grid());take(actor,menu,control);
                controls++;System.out.println(MARKER+"_CONTROL id="+control.id()+" actualTake=1 paidParts=7 hammerWear=400 wrenchWear=800 repeat0=true");
            }catch(RuntimeException failure){
                System.out.println(MARKER+"_FIXTURE_BLOCKED controlsPaid="+controls+" sourceAbsenceNotClassified=true reason="+failure.getMessage());
                clear(menu);actor.closeContainer();throw failure;
            }finally{clear(menu);}
        }
        var legal=new Probe("tahfc-ordinary-plate",1043,grid(actor,MATERIAL),COSTS);
        var expected=registeredMachine(1043);
        requireFullFixture(legal.grid());
        try{
            fill(menu,legal.grid());unchanged(menu,legal.grid(),"lawful preview");
            var preview=menu.getSlot(0).getItem().copy();
            if(preview.isEmpty()){
                noTake(actor,menu,legal.grid());absent++;issues.add(legal.label()+" ABSENT_NO_DEBIT");
                System.out.println(MARKER+"_SOURCE id=1043 label="+legal.label()+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
            }else if(ItemStack.matches(preview,expected)){
                take(actor,menu,legal);paid++;
                System.out.println(MARKER+"_SOURCE id=1043 label="+legal.label()+" actualTake=1 paidParts=7 hammerWear=400 wrenchWear=800 repeat0=true result=PAID");
            }else{
                other++;issues.add(legal.label()+" unexpected preview");
                System.out.println(MARKER+"_OTHER_PREVIEW id=1043 actual="+BuiltInRegistries.ITEM.getKey(preview.getItem())+" unchangedSlots=9 leftUnpaid=true");
            }
        }catch(RuntimeException failure){
            fixture++;issues.add(legal.label()+" fixture/payment "+failure.getMessage());
        }finally{clear(menu);}
        var wrong=List.of(
            changed(legal.grid(),0,form("tungsten","plate"),"wrong-tungsten-plate"),
            changed(legal.grid(),2,form("iridium","plate"),"wrong-iridium-plate"),
            changed(legal.grid(),3,form(MATERIAL,"plate_quintuple"),"wrong-quintuple-thickness"),
            changed(legal.grid(),1,tool(actor,"iron_screwdriver"),"wrong-hammer"),
            changed(legal.grid(),4,tool(actor,"iron_screwdriver"),"wrong-wrench"),
            swapped(legal.grid(),1,4,"reversed-tools"),
            changed(legal.grid(),4,ItemStack.EMPTY,"missing-wrench"),
            changed(legal.grid(),8,ItemStack.EMPTY,"missing-plate"));
        for(var w:wrong){
            try{
                fill(menu,w.grid());unchanged(menu,w.grid(),"negative preview");
                var preview=menu.getSlot(0).getItem().copy();
                if(preview.isEmpty()){
                    noTake(actor,menu,w.grid());negative++;
                    System.out.println(MARKER+"_NEGATIVE reason="+w.reason()+" preview=EMPTY actualTake=EMPTY unchangedSlots=9");
                }else{
                    other++;issues.add(w.reason()+" unexpected preview");
                    System.out.println(MARKER+"_OTHER_PREVIEW reason="+w.reason()+" actual="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                        +" unchangedSlots=9 leftUnpaid=true");
                }
            }catch(RuntimeException failure){
                fixture++;issues.add(w.reason()+" fixture/payment "+failure.getMessage());
            }finally{clear(menu);}
        }
        actor.closeContainer();
        System.out.println(MARKER+"_SUMMARY legalPaid="+paid+" legalAbsent="+absent+" negativeNoDebit="+negative
            +" otherPreview="+other+" fixtureOrPaymentMismatch="+fixture+" controlsPaid="+controls
            +" suppliedRegisteredTaHfCPlates=true rawSynthesisNotVerified=true issues="+issues);
        require(paid==1&&absent==0&&negative==8&&other==0&&fixture==0&&controls==2,
            "actual TaHfC inner crucible source discrepancy "+issues);
        helper.succeed();
    }
    private static List<ItemStack> grid(ServerPlayer actor,String material){
        var plate=form(material,"plate");
        return List.of(plate.copy(),tool(actor,"iron_hardhammer"),plate.copy(),plate.copy(),tool(actor,"iron_wrench"),
            plate.copy(),plate.copy(),plate.copy(),plate.copy());
    }
    private static void requireFullFixture(List<ItemStack> grid){
        require(grid.size()==9&&grid.stream().allMatch(stack->!stack.isEmpty()&&stack.getCount()==1),
            "registered full source fixture missing");
    }
    private static Wrong changed(List<ItemStack> src,int slot,ItemStack replacement,String reason){
        require(replacement!=null&&(reason.startsWith("missing-")?replacement.isEmpty():!replacement.isEmpty()&&replacement.getCount()==1),
            "registered wrong-control fixture missing or malformed "+reason);
        var altered=new ArrayList<>(src);altered.set(slot,replacement);return new Wrong(reason,altered);
    }
    private static Wrong swapped(List<ItemStack> src,int a,int b,String reason){
        var altered=new ArrayList<>(src);java.util.Collections.swap(altered,a,b);return new Wrong(reason,altered);
    }
    private static CraftingMenu bench(GameTestHelper helper,ServerPlayer actor){
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.getLevel().setBlockAndUpdate(pos,Blocks.CRAFTING_TABLE.defaultBlockState());
        actor.setPos(pos.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,helper.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
        require(actor.containerMenu instanceof CraftingMenu&&!actor.getAbilities().instabuild,"actual survival workbench not available");
        return (CraftingMenu)actor.containerMenu;
    }
    private static void fill(CraftingMenu menu,List<ItemStack> grid){
        require(grid.size()==9&&grid.stream().allMatch(s->s.isEmpty()||s.getCount()==1)&&menu.getCarried().isEmpty(),"invalid registered grid/cursor");
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(grid.get(i).copy());
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> grid,String label){
        for(int i=0;i<9;i++)require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),label+" debited or mutated slot "+i);
        require(menu.getCarried().isEmpty(),label+" changed cursor");
    }
    private static void noTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        require(menu.getSlot(0).getItem().isEmpty(),"expected empty source");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty(),"empty preview produced unintended output");unchanged(menu,grid,"empty source actual TAKE");
    }
    private static void take(ServerPlayer actor,CraftingMenu menu,Probe p){
        var expected=registeredMachine(p.id());require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"actual lawful preview differs "+p.label());
        unchanged(menu,p.grid(),"lawful preview");menu.clicked(0,0,ClickType.PICKUP,actor);
        require(ItemStack.matches(menu.getCarried(),expected),"actual paid output differs "+p.label());
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++){
            var rest=menu.getSlot(i+1).getItem();
            if(p.costs().containsKey(i)){
                var before=ToolItemStateAdapter.read(p.grid().get(i)).orElseThrow();var after=ToolItemStateAdapter.read(rest).orElseThrow();
                require(rest.is(p.grid().get(i).getItem())&&rest.getCount()==1&&after.equals(before.use(p.costs().get(i),true).orElseThrow()),
                    "actual exact tool wear mismatch slot "+i);
            }else require(rest.isEmpty(),"actual source unpaid component slot "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeated free workbench TAKE");
    }
    private static void clear(CraftingMenu menu){
        menu.setCarried(ItemStack.EMPTY);for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
    private static ItemStack registeredMachine(int id){
        var key=ResourceLocation.parse("gt6modern:machine/tool_machine/"+id);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"exact registered inner source machine absent "+key);
        return new ItemStack(item);
    }
    private static ItemStack form(String material,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1);}
    private static ItemStack tool(ServerPlayer actor,String name){
        var level=actor.serverLevel();return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean v,String message){if(!v)throw new GameTestAssertException(message);}
}

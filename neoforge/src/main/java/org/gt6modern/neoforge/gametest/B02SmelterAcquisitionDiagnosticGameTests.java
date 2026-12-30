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

/** Finite Loader1431–1434 source acquisition with actual registered supplied parts; not upstream acquisition or Smelter processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SmelterAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_SMELTER_ACQUISITION";
    private static final Map<Integer,Integer> COSTS=Map.of(0,800,2,400);
    private record Source(int id,String material,int pipe,int inner) {}
    private record Wrong(String reason,List<ItemStack> grid) {}
    private static final List<Source> SOURCES=List.of(
        new Source(20241,"steel",26142,1024),new Source(20242,"invar",26402,1019),
        new Source(20243,"titanium",26182,1019),new Source(20244,"tungsten_carbide",26242,1043));

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void fourSmeltersRequireSourceWorkbenchPayment(GameTestHelper helper){
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var menu=bench(helper,actor);require(!actor.getAbilities().instabuild,"actual survival actor absent");
        var issues=new ArrayList<String>();
        int paid=0,absent=0,negative=0,other=0,control=0,fixture=0;
        try {
            var dryer=List.of(tool(actor,"iron_wrench"),pipe(26142),tool(actor,"iron_hardhammer"),
                new ItemStack(Items.BRICKS),form("steel","casing_machine"),new ItemStack(Items.BRICKS),
                new ItemStack(Items.BRICKS),form("copper","plate_double"),new ItemStack(Items.BRICKS));
            positive(actor,menu,20311,dryer);control++;
            var crystallisation=List.of(tool(actor,"iron_wrench"),inner(1018),tool(actor,"iron_hardhammer"),
                pipe(26142),form("steel","casing_machine_double"),pipe(26142),new ItemStack(Items.BRICKS),
                form("copper","plate_double"),new ItemStack(Items.BRICKS));
            positive(actor,menu,20251,crystallisation);control++;
        }catch(RuntimeException failure){
            System.out.println(MARKER+"_FIXTURE_BLOCKED controlsPaid="+control+" sourceAbsenceNotClassified=true reason="+failure.getMessage());
            actor.closeContainer();throw failure;
        }
        for(var source:SOURCES){
            var canonical=grid(actor,source,source.material(),"copper");
            require(canonical.stream().allMatch(stack->!stack.isEmpty()&&stack.getCount()==1),"canonical registered fixture missing "+source.id());
            var wrong=List.of(
                changed(canonical,1,inner(1039),"wrong-inner-crucible"),
                changed(canonical,3,pipe(26122),"wrong-bronze-medium-pipe"),
                changed(canonical,5,ItemStack.EMPTY,"missing-pipe"),
                changed(canonical,4,form("bronze","casing_machine"),"wrong-casing-material"),
                changed(canonical,4,form(source.material(),"casing_machine_double"),"wrong-casing-thickness"),
                changed(canonical,7,form("copper","plate"),"wrong-plate-thickness"),
                changed(canonical,7,form("bronze","plate_double"),"wrong-plate-material"),
                changed(canonical,0,tool(actor,"iron_screwdriver"),"wrong-wrench"),
                changed(canonical,2,tool(actor,"iron_screwdriver"),"wrong-hammer"),
                changed(canonical,0,ItemStack.EMPTY,"missing-wrench"),
                swapped(canonical,0,2,"reversed-tools"),
                changed(canonical,6,new ItemStack(Items.STONE),"wrong-brick"),
                changed(canonical,8,ItemStack.EMPTY,"missing-brick"));
            for(var x:wrong){
                try{
                    fill(menu,x.grid());unchanged(menu,x.grid(),"wrong preview");
                    var preview=menu.getSlot(0).getItem().copy();
                    if(preview.isEmpty()){
                        noTake(actor,menu,x.grid());negative++;
                        System.out.println(MARKER+"_NEGATIVE id="+source.id()+" reason="+x.reason()+" preview=EMPTY actualTake=EMPTY unchangedSlots=9");
                    }else{
                        other++;issues.add(source.id()+" wrong "+x.reason()+" unexpected preview");
                        System.out.println(MARKER+"_OTHER_PREVIEW id="+source.id()+" reason="+x.reason()+" actual="
                            +BuiltInRegistries.ITEM.getKey(preview.getItem())+" unchangedSlots=9 leftUnpaid=true");
                    }
                }catch(RuntimeException failure){
                    fixture++;issues.add(source.id()+" wrong "+x.reason()+" fixture/payment "+failure.getMessage());
                }finally{clear(menu);}
            }
            var casings=source.id()==20241?List.of("steel","knightmetal","meteoric_steel"):List.of(source.material());
            for(var casing:casings)for(var copper:List.of("copper","annealed_copper")){
                var label="id="+source.id()+" casing="+casing+" copper="+copper+" pipe="+source.pipe()+" inner="+source.inner();
                try{
                    var legal=grid(actor,source,casing,copper);
                    require(legal.stream().allMatch(stack->!stack.isEmpty()&&stack.getCount()==1),"lawful registered source fixture missing");
                    fill(menu,legal);unchanged(menu,legal,"lawful preview");
                    var preview=menu.getSlot(0).getItem().copy();
                    if(preview.isEmpty()){
                        noTake(actor,menu,legal);absent++;issues.add(label+" ABSENT_NO_DEBIT");
                        System.out.println(MARKER+"_SOURCE "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                    }else if(ItemStack.matches(preview,registered("machine/basic_processing/"+source.id(),true))){
                        take(actor,menu,"machine/basic_processing/"+source.id(),legal);paid++;
                        System.out.println(MARKER+"_SOURCE "+label+" actualTake=1 paidParts=7 wrenchWear=800 hammerWear=400 repeat0=true result=PAID");
                    }else{
                        other++;issues.add(label+" unexpected preview");
                        System.out.println(MARKER+"_OTHER_PREVIEW "+label+" actual="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                            +" unchangedSlots=9 leftUnpaid=true");
                    }
                }catch(RuntimeException failure){
                    fixture++;issues.add(label+" fixture/payment "+failure.getMessage());
                }finally{clear(menu);}
            }
        }
        actor.closeContainer();
        System.out.println(MARKER+"_SUMMARY legalPaid="+paid+" legalAbsent="+absent+" negativeNoDebit="+negative
            +" otherPreview="+other+" fixtureOrPaymentMismatch="+fixture+" controlsPaid="+control
            +" suppliedRegisteredInnerCrucibles=true supplied1043NotEarned=true suppliedOtherParts=true issues="+issues);
        require(paid==12&&absent==0&&negative==52&&other==0&&fixture==0&&control==2,
            "actual Smelter source acquisition discrepancies "+issues);
        helper.succeed();
    }

    private static void positive(ServerPlayer actor,CraftingMenu menu,int id,List<ItemStack> grid){
        require(grid.stream().allMatch(stack->!stack.isEmpty()&&stack.getCount()==1),"positive fixture missing");
        try{
            fill(menu,grid);unchanged(menu,grid,"positive preview");take(actor,menu,"machine/basic_processing/"+id,grid);
            System.out.println(MARKER+"_CONTROL id="+id+" actualTake=1 paidParts=7 wrenchWear=800 hammerWear=400 repeat0=true");
        }finally{clear(menu);}
    }

    private static List<ItemStack> grid(ServerPlayer actor,Source source,String casing,String copper){
        return List.of(tool(actor,"iron_wrench"),inner(source.inner()),tool(actor,"iron_hardhammer"),pipe(source.pipe()),
            form(casing,"casing_machine"),pipe(source.pipe()),new ItemStack(Items.BRICKS),
            form(copper,"plate_double"),new ItemStack(Items.BRICKS));
    }
    private static Wrong changed(List<ItemStack> source,int slot,ItemStack replacement,String reason){
        require(replacement!=null&&(reason.startsWith("missing-")?replacement.isEmpty():!replacement.isEmpty()&&replacement.getCount()==1),
            "registered wrong-control fixture missing or malformed "+reason);
        var modified=new ArrayList<>(source);modified.set(slot,replacement);return new Wrong(reason,modified);
    }
    private static Wrong swapped(List<ItemStack> source,int a,int b,String reason){
        var modified=new ArrayList<>(source);java.util.Collections.swap(modified,a,b);return new Wrong(reason,modified);
    }
    private static CraftingMenu bench(GameTestHelper helper,ServerPlayer actor){
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.getLevel().setBlockAndUpdate(pos,Blocks.CRAFTING_TABLE.defaultBlockState());
        actor.setPos(pos.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,helper.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
        require(actor.containerMenu instanceof CraftingMenu,"actual survival craft menu not open");
        return (CraftingMenu)actor.containerMenu;
    }
    private static void fill(CraftingMenu menu,List<ItemStack> grid){
        require(grid.size()==9&&grid.stream().allMatch(s->s.isEmpty()||s.getCount()==1)&&menu.getCarried().isEmpty(),
            "registered grid count or stale cursor");
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(grid.get(i).copy());
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> grid,String label){
        for(int i=0;i<9;i++)require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),label+" debited or mutated slot "+i);
        require(menu.getCarried().isEmpty(),label+" changed cursor");
    }
    private static void noTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        require(menu.getSlot(0).getItem().isEmpty(),"empty source expected");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty(),"empty preview yielded unintended paid output");unchanged(menu,grid,"empty source TAKE");
    }
    private static void take(ServerPlayer actor,CraftingMenu menu,String path,List<ItemStack> grid){
        var expected=registered(path,true);
        require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"lawful expected preview differs "+path);
        unchanged(menu,grid,"lawful preview");menu.clicked(0,0,ClickType.PICKUP,actor);
        require(ItemStack.matches(menu.getCarried(),expected),"actual paid output differs "+path);
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++){
            var remainder=menu.getSlot(i+1).getItem();
            if(COSTS.containsKey(i)){
                var before=ToolItemStateAdapter.read(grid.get(i)).orElseThrow();
                var after=ToolItemStateAdapter.read(remainder).orElseThrow();
                require(remainder.is(grid.get(i).getItem())&&remainder.getCount()==1
                    &&after.equals(before.use(COSTS.get(i),true).orElseThrow()),"wrong tool remainder slot "+i+" "+path);
            }else require(remainder.isEmpty(),"actual source component remained unpaid slot "+i+" "+path);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeated unpaid source TAKE "+path);
    }
    private static void clear(CraftingMenu menu){
        menu.setCarried(ItemStack.EMPTY);for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
    private static ItemStack registered(String path,boolean machine){
        var id=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(id);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id)&&(!machine||item instanceof BlockItem),
            "registered exact physical fixture absent "+id);
        return new ItemStack(item);
    }
    private static ItemStack pipe(int id){return registered("transport/fluid_pipe/"+id,false);}
    private static ItemStack inner(int id){return registered("machine/tool_machine/"+id,true);}
    private static ItemStack form(String material,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1);}
    private static ItemStack tool(ServerPlayer actor,String name){
        var level=actor.serverLevel();return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean v,String message){if(!v)throw new GameTestAssertException(message);}
}

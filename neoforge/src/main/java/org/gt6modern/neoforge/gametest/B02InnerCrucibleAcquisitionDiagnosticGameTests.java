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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Finite source acquisition, supplied registered raw materials and tools, not upstream supply or heat processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02InnerCrucibleAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_INNER_CRUCIBLE_ACQUISITION";
    private static final List<String> QUARTZ=List.of("blaze_quartz","certus_quartz","charged_certus_quartz","elven_quartz","fluix",
        "lavender_quartz","mana_quartz","milky_quartz","quartz_black","quartzite","red_quartz","smokey_quartz","sunny_quartz","void_quartz","nether_quartz");
    private static final Map<Integer,Integer> CHISEL_COSTS=Map.of(1,400,4,400);
    private static final Map<Integer,Integer> WRENCH_COSTS=Map.of(1,400,4,800);
    private record Probe(String label,int id,List<ItemStack> grid,Map<Integer,Integer> costs){}
    private record Wrong(String reason,List<ItemStack> grid){}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void quartzAndIridiumInnerCruciblesRequireSourceWorkbenchPayment(GameTestHelper helper){
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var menu=bench(helper,actor);var issues=new ArrayList<String>();
        int legalPaid=0,absent=0,other=0,fixture=0,negative=0,controls=0;
        var positive=List.of(new Probe("carbon-control",1019,plateGrid(actor,"graphene",true),CHISEL_COSTS),
            new Probe("w-family-control",1024,plateGrid(actor,"tungsten",false),WRENCH_COSTS));
        for(var p:positive){
            try {
                fill(menu,p.grid());take(actor,menu,p);
                controls++;System.out.println(MARKER+"_CONTROL id="+p.id()+" label="+p.label()+" actualTake=1 paidParts=7 toolWear="+p.costs()+" repeat0=true");
            }catch(RuntimeException ex){fixture++;issues.add(p.label()+" fixture/payment "+ex.getMessage());}
            finally{clear(menu);}
        }
        var legal=new ArrayList<Probe>();
        for(var m:QUARTZ)legal.add(new Probe("quartz-uniform-"+m,1018,quartzGrid(actor,java.util.Collections.nCopies(7,m)),CHISEL_COSTS));
        legal.add(new Probe("quartz-mixed-a",1018,quartzGrid(actor,List.of("nether_quartz","certus_quartz","fluix",
            "milky_quartz","quartzite","red_quartz","void_quartz")),CHISEL_COSTS));
        legal.add(new Probe("quartz-mixed-b",1018,quartzGrid(actor,List.of("smokey_quartz","nether_quartz","mana_quartz",
            "quartz_black","blaze_quartz","charged_certus_quartz","elven_quartz")),CHISEL_COSTS));
        legal.add(new Probe("iridium-plate",1039,plateGrid(actor,"iridium",false),WRENCH_COSTS));
        for(var p:legal){
            try{
                require(p.grid().stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"lawful registered fixture incomplete");
                fill(menu,p.grid());unchanged(menu,p.grid(),"legal preview");
                var preview=menu.getSlot(0).getItem().copy();
                if(preview.isEmpty()){
                    noTake(actor,menu,p.grid());absent++;issues.add(p.label()+" ABSENT_NO_DEBIT");
                    System.out.println(MARKER+"_SOURCE id="+p.id()+" label="+p.label()+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                }else if(ItemStack.matches(preview,registeredMachine(p.id()))){
                    take(actor,menu,p);legalPaid++;
                    System.out.println(MARKER+"_SOURCE id="+p.id()+" label="+p.label()+" actualTake=1 paidParts=7 toolWear="+p.costs()+" repeat0=true result=PAID");
                }else{
                    other++;issues.add(p.label()+" unexpected preview");
                    System.out.println(MARKER+"_OTHER_PREVIEW id="+p.id()+" label="+p.label()+" actual="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                        +" unchangedSlots=9 leftUnpaid=true");
                }
            }catch(RuntimeException ex){fixture++;issues.add(p.label()+" fixture/payment "+ex.getMessage());}
            finally{clear(menu);}
        }
        var q=quartzGrid(actor,java.util.Collections.nCopies(7,"milky_quartz"));
        var ir=plateGrid(actor,"iridium",false);
        var wrong=List.of(
            changed(q,0,new ItemStack(Items.DIAMOND),"quartz-wrong-nonquartz-gem"),
            changed(q,2,form("quartzite","dust"),"quartz-wrong-dust"),
            changed(q,3,new ItemStack(Items.QUARTZ_BLOCK),"quartz-wrong-block"),
            changed(q,8,ItemStack.EMPTY,"quartz-missing-gem"),
            changed(q,1,tool(actor,"iron_screwdriver"),"quartz-wrong-hammer"),
            changed(q,4,tool(actor,"iron_wrench"),"quartz-wrong-chisel"),
            changed(q,4,ItemStack.EMPTY,"quartz-missing-chisel"),
            swapped(q,1,4,"quartz-reversed-tools"),
            changed(ir,0,form("platinum","plate"),"iridium-wrong-material"),
            changed(ir,2,form("iridium","ingot"),"iridium-wrong-ingot"),
            changed(ir,3,form("iridium","dust"),"iridium-wrong-dust"),
            changed(ir,8,ItemStack.EMPTY,"iridium-missing-plate"),
            changed(ir,1,tool(actor,"iron_screwdriver"),"iridium-wrong-hammer"),
            changed(ir,4,chisel(),"iridium-wrong-wrench"),
            changed(ir,4,ItemStack.EMPTY,"iridium-missing-wrench"),
            swapped(ir,1,4,"iridium-reversed-tools"));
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
            }catch(RuntimeException ex){fixture++;issues.add(w.reason()+" fixture/payment "+ex.getMessage());}
            finally{clear(menu);}
        }
        actor.closeContainer();
        System.out.println(MARKER+"_SUMMARY legalPaid="+legalPaid+" legalAbsent="+absent+" negativeNoDebit="+negative
            +" otherPreview="+other+" fixtureOrPaymentMismatch="+fixture+" controlsPaid="+controls+" suppliedRegisteredRaw=true issues="+issues);
        require(legalPaid==18&&absent==0&&negative==16&&other==0&&fixture==0&&controls==2,"actual inner crucible source discrepancies "+issues);
        helper.succeed();
    }
    private static List<ItemStack> quartzGrid(ServerPlayer actor,List<String> materials){
        require(materials.size()==7,"seven actual independent gem inputs required");
        return List.of(gem(materials.get(0)),tool(actor,"iron_hardhammer"),gem(materials.get(1)),gem(materials.get(2)),
            chisel(),gem(materials.get(3)),gem(materials.get(4)),gem(materials.get(5)),gem(materials.get(6)));
    }
    private static List<ItemStack> plateGrid(ServerPlayer actor,String material,boolean useChisel){
        var plate=form(material,"plate");
        return List.of(plate.copy(),tool(actor,"iron_hardhammer"),plate.copy(),plate.copy(),
            useChisel?chisel():tool(actor,"iron_wrench"),plate.copy(),plate.copy(),plate.copy(),plate.copy());
    }
    private static Wrong changed(List<ItemStack> src,int slot,ItemStack replacement,String reason){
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
    private static ItemStack gem(String m){return m.equals("nether_quartz")?new ItemStack(Items.QUARTZ):form(m,"gem");}
    private static ItemStack tool(ServerPlayer actor,String name){
        var level=actor.serverLevel();return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static ItemStack chisel(){
        var id=ResourceLocation.parse("gt6modern:standalone_tool_chisel");var item=BuiltInRegistries.ITEM.get(id);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"real chisel fixture absent");
        var stack=new ItemStack(item);ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"),100000,0,0,0,0,"default"));return stack;
    }
    private static void require(boolean v,String message){if(!v)throw new GameTestAssertException(message);}
}

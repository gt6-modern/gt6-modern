// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Actual ordinary GUI and UP input admission behind a genuinely held LV paper; no powered recipe claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvAutocrafterOrdinaryIngredientAdmissionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_LV_AUTOCRAFTER_ORDINARY_ADMISSION";
    private static final int SOURCE_INPUTS=9;
    private record Blueprint(ItemStack paper,ItemStack output) {}

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void lvAutocrafter20341GenuinePaperOrdinaryIngredientAdmissionDiagnostic(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,2,1)));
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.mayBuild()&&actor.connection!=null,"ordinary connected survival actor");
        try {
            var tablePos=place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var target=machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/20341"),20341);
            h.startSequence().thenIdle(5).thenExecute(()->{
                try {exercise(h,actor,tablePos,target);}
                finally {B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        } catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }

    private static void exercise(GameTestHelper h,ServerPlayer actor,BlockPos tablePos,MachineBlockEntity target){
        var source=encodeAndPaySource(h,actor,tablePos);
        var paperExpected=source.paper().copy();
        var menu=openMachine(h,actor,target);
        verifyMenu(menu);
        put(actor,menu,39,source.paper());
        actor.closeContainer();
        menu=openMachine(h,actor,target);
        verifyMenu(menu);
        fixture(ItemStack.matches(paperExpected,menu.getSlot(39).getItem())
            &&menu.getSlot(39).getMaxStackSize()==1&&menu.getCarried().isEmpty(),
            "genuine held paper retained through actual reopen");
        fixture(target.basicProcessing().energyBuffer().storedUnits()==0
            &&ordinaryEmpty(menu),"unpowered target with all ordinary inputs and outputs empty");
        System.out.println(MARKER+"_PAPER_CONTROL id=20341 exactPaperRetained=true specialIndex=39 playerStart=40"
            +" initialOrdinaryEmpty=true initialEnergy=0 result=PASS");

        // Supply one physical ordinary ingredient, independent of the two actual table logs.
        int playerSlot=menu.playerStart();
        while(playerSlot<menu.slots.size()&&!menu.getSlot(playerSlot).getItem().isEmpty())playerSlot++;
        fixture(playerSlot<menu.slots.size(),"real empty player inventory destination");
        var expected=new ItemStack(Items.OAK_LOG);
        put(actor,menu,playerSlot,new ItemStack(Items.OAK_LOG));
        menu.clicked(playerSlot,0,ClickType.PICKUP,actor);
        fixture(ItemStack.matches(expected,menu.getCarried())&&menu.getSlot(playerSlot).getItem().isEmpty(),
            "actual owned log recovered from real player inventory cursor");

        // Each click uses the same one returned physical log. Source has nine logical inputs.
        int guiAccepted=0,guiRejected=0,extraAccepted=0,extraRejected=0;
        for(int i=0;i<SOURCE_INPUTS;i++){
            if(probeGui(actor,menu,i,expected,paperExpected,target))guiAccepted++;
            else guiRejected++;
        }
        // Extra modern input positions are observational, not source substitutes.
        if(guiAccepted==0)for(int i=SOURCE_INPUTS;i<BasicProcessingInventory.INPUT_SLOTS;i++){
            if(probeGui(actor,menu,i,expected,paperExpected,target))extraAccepted++;
            else extraRejected++;
        }

        // This is a separate actual public UP offer, not the unrestricted legacy normal GUI predicate.
        var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),Direction.UP);
        fixture(cap!=null&&cap.getSlots()>=SOURCE_INPUTS,"actual lawful UP input capability covering the source region");
        check(ItemStack.matches(expected,menu.getCarried())&&ordinaryEmpty(menu),"one exact log before UP probe");
        var offered=menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        int upAccepted=0,upRejected=0;
        for(int i=0;i<SOURCE_INPUTS;i++){
            var sim=cap.insertItem(i,offered,true);
            check((sim.isEmpty()||ItemStack.matches(expected,sim))&&ordinaryEmpty(menu)
                &&ItemStack.matches(expected,offered),"simulation changed real UP input "+i);
            verifyUnchanged(menu,paperExpected,target);
            int simulatedRemainder=sim.getCount();
            var actual=cap.insertItem(i,offered,false);
            int actualRemainder=actual.getCount();
            if(actual.isEmpty()){
                int slot=locateOnlyOwnedLog(menu,expected);
                check(slot>=0,"UP accepted without exactly one recoverable ordinary ingredient");
                menu.clicked(slot,0,ClickType.PICKUP,actor);
                check(ItemStack.matches(expected,menu.getCarried())&&ordinaryEmpty(menu),
                    "actual UP menu recovery of exactly one unchanged ingredient");
                offered=menu.getCarried();
                menu.setCarried(ItemStack.EMPTY);
                check(sim.isEmpty(),"UP actual acceptance disagreed with simulation");
                upAccepted++;
            }else{
                check(ItemStack.matches(expected,actual)&&ordinaryEmpty(menu),"UP refusal changed exact item or inventory");
                check(ItemStack.matches(expected,sim),"UP actual refusal disagreed with simulation");
                offered=actual;
                upRejected++;
            }
            verifyUnchanged(menu,paperExpected,target);
            System.out.println(MARKER+"_UP_SLOT slot="+i+" simulationRemainder="+simulatedRemainder
                +" actualRemainder="+actualRemainder+" recovered="+offered.getCount()+" recoveredExact=true");
            if(upAccepted>0)break;
        }

        check(ItemStack.matches(expected,offered)&&menu.getCarried().isEmpty(),"one exact returned owned log after UP");
        put(actor,menu,playerSlot,offered);
        check(ItemStack.matches(expected,menu.getSlot(playerSlot).getItem())&&menu.getCarried().isEmpty(),
            "actual returned log in player inventory once");
        verifyUnchanged(menu,paperExpected,target);
        String result=guiAccepted==SOURCE_INPUTS&&upAccepted==1?"PASS"
            :guiAccepted==0&&upAccepted==0?"SOURCE_ORDINARY_ADMISSION_RED":"PARTIAL_ORDINARY_ADMISSION_RED";
        System.out.println(MARKER+"_SUMMARY id=20341 sourcePaid=1 sourceOutput="+source.output().getCount()
            +" paperUnchanged=true guiAccepted="+guiAccepted+" guiRejected="+guiRejected
            +" extraAccepted="+extraAccepted+" extraRejected="+extraRejected+" upAccepted="+upAccepted
            +" upRejected="+upRejected+" returnedExactLog=true finalOwnedCount=1 targetEnergy=0"
            +" ordinaryInputsEmpty=true outputsEmpty=true processing=NOT_TESTED extraction=NOT_TESTED result="+result);
        if(!result.equals("PASS"))throw new GameTestAssertException(result);
    }

    private static boolean probeGui(ServerPlayer actor,BasicProcessingMenu menu,int index,ItemStack expected,
                                    ItemStack paperExpected,MachineBlockEntity target){
        check(ItemStack.matches(expected,menu.getCarried())&&ordinaryEmpty(menu),"one exact cursor log before GUI slot "+index);
        var slot=menu.getSlot(index);
        boolean mayPlace=slot.mayPlace(menu.getCarried());
        menu.clicked(index,0,ClickType.PICKUP,actor);
        boolean accepted=menu.getCarried().isEmpty();
        if(accepted){
            check(locateOnlyOwnedLog(menu,expected)==index,"GUI accepted without one recoverable exact ingredient");
            menu.clicked(index,0,ClickType.PICKUP,actor);
        }
        check(ItemStack.matches(expected,menu.getCarried())&&ordinaryEmpty(menu),
            "GUI cursor return/recovery changed exact item or ordinary inventory slot "+index);
        verifyUnchanged(menu,paperExpected,target);
        System.out.println(MARKER+"_GUI_SLOT slot="+index+" sourceEquivalent="+(index<SOURCE_INPUTS)
            +" mayPlace="+mayPlace+" actualAdmitted="+(accepted?1:0)+" returned=1 returnedExact=true");
        return accepted;
    }

    private static int locateOnlyOwnedLog(BasicProcessingMenu menu,ItemStack expected){
        int found=-1;
        for(int i=0;i<BasicProcessingInventory.SLOT_COUNT;i++){
            var stack=menu.getSlot(i).getItem();
            if(stack.isEmpty())continue;
            if(found>=0||i>=BasicProcessingInventory.INPUT_SLOTS||!ItemStack.matches(expected,stack))return -1;
            found=i;
        }
        return found;
    }

    private static boolean ordinaryEmpty(BasicProcessingMenu menu){
        for(int i=0;i<BasicProcessingInventory.SLOT_COUNT;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }

    private static void verifyMenu(BasicProcessingMenu menu){
        fixture(menu.getType()==Gt6Menus.LV_AUTOCRAFTER.get()&&menu.slots.size()==76
            &&menu.blueprintSlotIndex()==39&&menu.playerStart()==40&&!BasicProcessingMenu.displaySlot(39),
            "actual dedicated LV server menu");
    }

    private static void verifyUnchanged(BasicProcessingMenu menu,ItemStack paperExpected,MachineBlockEntity target){
        check(ItemStack.matches(paperExpected,menu.getSlot(39).getItem())&&ordinaryEmpty(menu)
            &&target.basicProcessing().energyBuffer().storedUnits()==0,
            "ordinary admission probe changed paper, unpowered energy, or left nonempty ordinary slots");
    }

    private static Blueprint encodeAndPaySource(GameTestHelper h,ServerPlayer actor,BlockPos pos){
        var menu=openTable(h,actor,pos,Direction.UP);
        var table=(ToolCraftingTableBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(table!=null,"actual advanced table block entity");
        put(actor,menu,21,new ItemStack(Items.OAK_LOG));
        put(actor,menu,30,registered("standalone_multi_item_random_tools_7010"));
        menu.quickMoveStack(actor,30);
        var encoded=menu.getSlot(30).getItem().copy();
        fixture(encoded.is(registered("standalone_multi_item_random_tools_7011").getItem())&&encoded.getCount()==1,
            "actual source encode returned registered used paper");
        var data=encoded.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
            .getCompound("gt6modern_crafting_blueprint");
        fixture(data.getInt("version")==1&&data.contains("slot_0")
            &&ItemStack.parse(h.getLevel().registryAccess(),data.getCompound("slot_0"))
                .filter(s->s.is(Items.OAK_LOG)&&s.getCount()==1).isPresent(),"actual encoded oak source data");
        for(int slot=1;slot<9;slot++)fixture(!data.contains("slot_"+slot),"actual empty template slot "+slot);
        take(actor,menu,21,new ItemStack(Items.OAK_LOG));
        menu.broadcastChanges();
        menu.clickMenuButton(actor,menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        fixture(menu.getCarried().isEmpty(),"no free output from paper alone");
        actor.closeContainer();
        var facing=h.getLevel().getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var storage=openTable(h,actor,pos,facing);
        put(actor,storage,0,new ItemStack(Items.OAK_LOG));
        fixture(table.inventory().getStackInSlot(35).is(Items.OAK_LOG)
            &&table.inventory().getStackInSlot(35).getCount()==1,"actual axial storage owns one log");
        actor.closeContainer();
        menu=openTable(h,actor,pos,Direction.UP);
        menu.broadcastChanges();
        var expected=menu.getSlot(33).getItem().copy();
        fixture(expected.is(Items.OAK_PLANKS)&&expected.getCount()>0,"actual native oak recipe preview");
        menu.clickMenuButton(actor,menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        fixture(ItemStack.matches(expected,menu.getCarried())&&table.inventory().getStackInSlot(35).isEmpty()
            &&ItemStack.matches(encoded,menu.getSlot(30).getItem()),"actual native source payment and intact paper");
        menu.setCarried(ItemStack.EMPTY);
        menu.broadcastChanges();
        menu.clickMenuButton(actor,menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        fixture(menu.getCarried().isEmpty(),"source control repeated free take");
        var actualPaper=take(actor,menu,30,encoded);
        actor.closeContainer();
        System.out.println(MARKER+"_TABLE_CONTROL actualEncoded=7011 ownedOakPaid=1 actualReturned="+expected.getCount()
            +" exactOakPlanks=true blueprintUnchanged=true repeat=0 result=PASS");
        return new Blueprint(actualPaper,expected);
    }

    private static BlockPos place(GameTestHelper h,ServerPlayer actor,BlockPos relative,String path){
        var pos=h.absolutePos(relative);var level=h.getLevel();
        var stack=registered(path);
        fixture(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),"in-bounds clear physical placement "+path);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(1,0,0));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        fixture(stack.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&stack.isEmpty()&&actor.getMainHandItem().isEmpty(),"ordinary physical placement spent stack "+path);
        var key=ResourceLocation.parse("gt6modern:"+path);
        fixture(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).equals(key)
            &&level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH,"exact physical NORTH placement "+path);
        return pos;
    }

    private static MachineBlockEntity machine(GameTestHelper h,BlockPos pos,int id){
        var be=h.getLevel().getBlockEntity(pos);
        fixture(be instanceof MachineBlockEntity,"exact machine block entity "+id);
        var m=(MachineBlockEntity)be;
        fixture(m.entry().legacyId()==id&&m.basicProcessing()!=null,"actual basic processing runtime "+id);
        return m;
    }
    private static ToolCraftingTableMenu openTable(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction face){
        open(h,actor,pos,face);
        fixture(actor.containerMenu instanceof ToolCraftingTableMenu,"actual table menu "+face);
        return(ToolCraftingTableMenu)actor.containerMenu;
    }
    private static BasicProcessingMenu openMachine(GameTestHelper h,ServerPlayer actor,MachineBlockEntity target){
        open(h,actor,target.getBlockPos(),Direction.UP);
        fixture(actor.containerMenu instanceof BasicProcessingMenu,"actual basic processing menu");
        return(BasicProcessingMenu)actor.containerMenu;
    }
    private static void open(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction face){
        actor.setPos(pos.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,h.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(face.getStepX()*.5,face.getStepY()*.5,face.getStepZ()*.5),face,pos,false));
    }

    private static void put(ServerPlayer actor,AbstractContainerMenu menu,int slot,ItemStack stack){
        fixture(menu.getCarried().isEmpty()&&menu.getSlot(slot).getItem().isEmpty(),"empty physical menu destination "+slot);
        var expected=stack.copy();
        menu.setCarried(stack);
        menu.clicked(slot,0,ClickType.PICKUP,actor);
        fixture(menu.getCarried().isEmpty()&&ItemStack.matches(expected,menu.getSlot(slot).getItem()),"actual physical menu input "+slot);
    }
    private static ItemStack take(ServerPlayer actor,AbstractContainerMenu menu,int slot,ItemStack expected){
        check(menu.getCarried().isEmpty(),"empty actual extraction cursor");
        menu.clicked(slot,0,ClickType.PICKUP,actor);
        var result=menu.getCarried();
        check(ItemStack.matches(expected,result)&&menu.getSlot(slot).getItem().isEmpty(),"actual cursor recovery slot "+slot);
        menu.setCarried(ItemStack.EMPTY);
        return result;
    }
    private static ItemStack registered(String path){
        var id=ResourceLocation.parse("gt6modern:"+path);
        var item=BuiltInRegistries.ITEM.get(id);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"registered actual fixture "+id);
        return new ItemStack(item);
    }
    private static void fixture(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void check(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_RECOVERY_BOUNDARY "+detail);throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
}

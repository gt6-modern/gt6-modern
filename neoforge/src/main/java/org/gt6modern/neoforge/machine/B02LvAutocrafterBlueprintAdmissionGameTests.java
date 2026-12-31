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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Genuine paper special-slot admission and ownership only; no powered autocrafting claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvAutocrafterBlueprintAdmissionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_LV_AUTOCRAFTER_BLUEPRINT_ADMISSION";
    private record Blueprint(ItemStack paper,ItemStack output) {}

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void lvAutocrafter20341GenuinePaperSlotAdmissionAndRemoval(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,2,1)));
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.mayBuild()&&actor.connection!=null,"ordinary connected survival actor");
        try {
            var tablePos=place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var target=machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/20341"),20341);
            var generic=machine(h,place(h,actor,new BlockPos(1,2,5),"machine/basic_processing/20351"),20351);
            h.startSequence().thenIdle(5).thenExecute(()->{
                try {exercise(h,actor,tablePos,target,generic);}
                finally {B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        } catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }

    private static void exercise(GameTestHelper h,ServerPlayer actor,BlockPos tablePos,
                                 MachineBlockEntity target,MachineBlockEntity generic){
        var source=encodeAndPaySource(h,actor,tablePos);
        var expected=source.paper().copy();
        var neighborMenu=openMachine(h,actor,generic);
        check(neighborMenu.getType()==Gt6Menus.BASIC_PROCESSING.get()&&neighborMenu.slots.size()==75
            &&neighborMenu.blueprintSlotIndex()==-1&&neighborMenu.playerStart()==39,"ordinary generic host menu unchanged");
        actor.closeContainer();
        var menu=openMachine(h,actor,target);
        verifyDedicatedMenu(menu);
        reject(actor,menu,39,registered("standalone_multi_item_random_tools_7010"));
        reject(actor,menu,39,new ItemStack(Items.OAK_LOG));
        put(actor,menu,39,source.paper());
        check(ItemStack.matches(expected,menu.getSlot(39).getItem())&&menu.getSlot(39).getMaxStackSize()==1,
            "actual dedicated one-paper slot owns genuine used paper");
        actor.closeContainer();
        menu=openMachine(h,actor,target);
        verifyDedicatedMenu(menu);
        check(ItemStack.matches(expected,menu.getSlot(39).getItem()),"genuine paper retained on real close/reopen");
        var returned=take(actor,menu,39,expected);
        int playerSlot=menu.playerStart();
        while(playerSlot<menu.slots.size()&&!menu.getSlot(playerSlot).getItem().isEmpty())playerSlot++;
        fixture(playerSlot<menu.slots.size(),"real empty player inventory destination");
        put(actor,menu,playerSlot,returned);
        var shifted=menu.quickMoveStack(actor,playerSlot);
        check(ItemStack.matches(expected,shifted)&&menu.getSlot(playerSlot).getItem().isEmpty()
            &&ItemStack.matches(expected,menu.getSlot(39).getItem()),"real shiftclick transfers same paper to dedicated slot");
        for(Direction side:Direction.values()){
            var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),side);
            if(cap!=null)for(int i=0;i<cap.getSlots();i++)
                check(!ItemStack.isSameItemSameComponents(expected,cap.getStackInSlot(i)),"special paper exposed through ordinary port "+side);
        }
        for(int i=0;i<BasicProcessingInventory.INPUT_SLOTS;i++)
            check(menu.getSlot(i).getItem().isEmpty(),"special slot changed ordinary input "+i);
        System.out.println(MARKER+"_SPECIAL id=20341 actualPaper7011=true mouseTake=true reopen=true shiftReinsert=true"
            +" exactPaperRetained=true specialIndex=39 playerStart=40 wrongBlankNoDebit=true wrongIdentityNoDebit=true");

        // This stage changes no ordinary-ingredient admission. Observe, but do not promote it to a processing verdict.
        String ordinary=observeOrdinaryInput(h,actor,menu,target);
        check(ItemStack.matches(expected,menu.getSlot(39).getItem()),"ordinary observation altered held paper");
        actor.closeContainer();
        var runtime=target.basicProcessing();
        var captured=runtime.save(h.getLevel().registryAccess());
        check(captured.contains("autocrafter_paper_blueprint",net.minecraft.nbt.Tag.TAG_COMPOUND),"genuine held paper captured in save");
        var detached=new BasicProcessingMachineRuntime(target.entry(),()->{});
        detached.load(captured,h.getLevel().registryAccess());
        check(ItemStack.matches(expected,detached.lvAutocrafterPaperSlot().getStackInSlot(0))
            &&captured.equals(detached.save(h.getLevel().registryAccess())),"actual captured paper detached exact roundtrip");
        check(ItemStack.matches(expected,runtime.lvAutocrafterPaperSlot().getStackInSlot(0)),"detached readback altered real owner");
        System.out.println(MARKER+"_SAVE genuineCapturedPaper=true detachedExact=true coldRestart=false");

        var pos=target.getBlockPos();var level=h.getLevel();
        actor.setPos(h.absolutePos(new BlockPos(0,2,5)).getCenter());
        int prior=paperDrops(h,pos,expected);
        check(prior==0,"no pre-existing paper drop in isolated fixture");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        int first=paperDrops(h,pos,expected)-prior;
        check(first==1&&runtime.lvAutocrafterPaperSlot().getStackInSlot(0).isEmpty(),"actual removal emits and clears one exact used paper");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        int second=paperDrops(h,pos,expected)-prior-first;
        check(second==0,"repeated actual removal duplicated paper");
        System.out.println(MARKER+"_SUMMARY id=20341 actualSourcePaid=1 observedSourceOutput="+source.output().getCount()
            +" paperAdmission=PASS mouseTake=true reopen=true shiftReinsert=true paperUnchanged=true"
            +" detachedSave=true dropOnce="+first+" dropRepeat="+second+" ordinaryObservation="+ordinary
            +" processing=NOT_TESTED extraction=NOT_TESTED result=PASS");
    }

    private static void verifyDedicatedMenu(BasicProcessingMenu menu){
        check(menu.getType()==Gt6Menus.LV_AUTOCRAFTER.get()&&menu.slots.size()==76
            &&menu.blueprintSlotIndex()==39&&menu.playerStart()==40&&!BasicProcessingMenu.displaySlot(39),
            "exact LV-only specialized server menu");
    }

    private static void reject(ServerPlayer actor,BasicProcessingMenu menu,int index,ItemStack stack){
        var expected=stack.copy();
        check(menu.getCarried().isEmpty()&&menu.getSlot(index).getItem().isEmpty(),"empty actual wrong item test");
        menu.setCarried(stack);
        menu.clicked(index,0,ClickType.PICKUP,actor);
        check(ItemStack.matches(expected,menu.getCarried())&&menu.getSlot(index).getItem().isEmpty(),
            "actual wrong identity debited");
        menu.setCarried(ItemStack.EMPTY);
    }

    private static String observeOrdinaryInput(GameTestHelper h,ServerPlayer actor,BasicProcessingMenu menu,MachineBlockEntity target){
        var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),Direction.UP);
        var log=new ItemStack(Items.OAK_LOG);
        if(cap==null)return "TOP_PORT_ABSENT";
        for(int i=0;i<cap.getSlots();i++){
            var sim=cap.insertItem(i,log,true);
            var actual=cap.insertItem(i,log,false);
            if(actual.isEmpty()){
                for(int j=0;j<BasicProcessingInventory.INPUT_SLOTS;j++){
                    if(ItemStack.matches(log,menu.getSlot(j).getItem())){
                        take(actor,menu,j,log);
                        System.out.println(MARKER+"_ORDINARY_OBSERVATION actualLogAdmitted=1 actualRecovered=1 simulationAccepted="+sim.isEmpty());
                        return "ADMITTED_AND_RECOVERED";
                    }
                }
                throw new GameTestAssertException("Actual ordinary admission could not recover physical log");
            }
            check(ItemStack.matches(log,actual),"actual ordinary refusal changed raw log");
        }
        System.out.println(MARKER+"_ORDINARY_OBSERVATION actualLogAdmitted=0 returnedExactLog=true processingNotClaimed=true");
        return "REJECTED";
    }

    private static int paperDrops(GameTestHelper h,BlockPos pos,ItemStack expected){
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2)).stream()
            .filter(entity->ItemStack.isSameItemSameComponents(expected,entity.getItem()))
            .mapToInt(entity->entity.getItem().getCount()).sum();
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
        if(!ok){System.out.println(MARKER+"_PAYMENT_BOUNDARY "+detail);throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
}

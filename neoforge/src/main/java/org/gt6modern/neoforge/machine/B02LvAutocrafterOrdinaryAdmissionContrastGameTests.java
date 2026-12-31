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

/** Genuine-paper GUI versus external input contrast; no powered recipe claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvAutocrafterOrdinaryAdmissionContrastGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_LV_AUTOCRAFTER_ORDINARY_CONTRAST";
    private record Blueprint(ItemStack paper,ItemStack output) {}

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void lvAutocrafter20341GenuinePaperOrdinaryAdmissionContrast(GameTestHelper h){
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
        fixture(menu.getType()==Gt6Menus.LV_AUTOCRAFTER.get()&&menu.slots.size()==76
            &&menu.blueprintSlotIndex()==39&&menu.playerStart()==40,"actual dedicated LV menu");
        fixture(menu.getSlot(39).getItem().isEmpty()&&menu.getCarried().isEmpty()
            &&ordinaryEmpty(menu)&&target.basicProcessing().energyBuffer().storedUnits()==0,
            "actual absent paper and unpowered clean ordinary inventory");
        var input=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),Direction.UP);
        fixture(input!=null&&input.getSlots()>=9,"actual lawful UP ordinary input capability");

        // The source's normal menu permits ordinary items even without a blueprint.
        var oakExpected=new ItemStack(Items.OAK_LOG);
        int oakPlayer=emptyPlayerSlot(menu);
        put(actor,menu,oakPlayer,new ItemStack(Items.OAK_LOG));
        var oak=take(actor,menu,oakPlayer,oakExpected);
        oak=gui(actor,menu,oak,oakExpected,true,"absent_oak_gui");
        oak=up(actor,menu,input,oak,oakExpected,false,"absent_oak_up");
        put(actor,menu,oakPlayer,oak);
        checkState(menu,target,ItemStack.EMPTY);

        // The same physically produced paper is now held in the real separate slot.
        put(actor,menu,39,source.paper());
        actor.closeContainer();
        menu=openMachine(h,actor,target);
        check(ItemStack.matches(paperExpected,menu.getSlot(39).getItem()),"genuine used paper retained after reopen");
        System.out.println(MARKER+"_PAPER_CONTROL genuinePaper=true specialIndex=39 exactRetained=true result=PASS");

        var birchExpected=new ItemStack(Items.BIRCH_LOG);
        int birchPlayer=emptyPlayerSlot(menu);
        put(actor,menu,birchPlayer,new ItemStack(Items.BIRCH_LOG));
        var birch=take(actor,menu,birchPlayer,birchExpected);
        birch=gui(actor,menu,birch,birchExpected,true,"held_birch_gui");
        birch=up(actor,menu,input,birch,birchExpected,false,"held_birch_up");
        put(actor,menu,birchPlayer,birch);
        oak=take(actor,menu,oakPlayer,oakExpected);
        oak=up(actor,menu,input,oak,oakExpected,true,"held_oak_up");
        put(actor,menu,oakPlayer,oak);
        checkState(menu,target,paperExpected);

        // Remove/reinsert the same physical paper; predicate must query live held special slot.
        var genuine=take(actor,menu,39,paperExpected);
        oak=take(actor,menu,oakPlayer,oakExpected);
        oak=up(actor,menu,input,oak,oakExpected,false,"removed_oak_up");
        put(actor,menu,oakPlayer,oak);
        checkState(menu,target,ItemStack.EMPTY);
        genuine=gui(actor,menu,genuine,paperExpected,false,"used_paper_not_ordinary_gui");
        var blankExpected=registered("standalone_multi_item_random_tools_7010");
        int blankPlayer=emptyPlayerSlot(menu);
        put(actor,menu,blankPlayer,blankExpected.copy());
        var blank=take(actor,menu,blankPlayer,blankExpected);
        blank=gui(actor,menu,blank,blankExpected,false,"blank_paper_not_ordinary_gui");
        put(actor,menu,blankPlayer,blank);
        put(actor,menu,39,genuine);
        checkState(menu,target,paperExpected);
        check(ItemStack.matches(oakExpected,menu.getSlot(oakPlayer).getItem())
            &&ItemStack.matches(birchExpected,menu.getSlot(birchPlayer).getItem())
            &&ItemStack.matches(blankExpected,menu.getSlot(blankPlayer).getItem())&&menu.getCarried().isEmpty(),
            "all exact returned owned items present once in their real player slots");
        System.out.println(MARKER+"_SUMMARY id=20341 sourcePaid=1 sourceOutput="+source.output().getCount()
            +" absentOakGui=1 absentOakUp=0 heldBirchGui=1 heldBirchUp=0 heldOakUp=1 removedOakUp=0"
            +" usedPaperGui=0 blankPaperGui=0 exactOwnedOak=1 exactOwnedBirch=1 exactOwnedBlank=1"
            +" paperUnchanged=true targetEnergy=0 ordinaryInputsEmpty=true outputsEmpty=true"
            +" processing=NOT_TESTED extraction=NOT_TESTED result=PASS");
    }

    private static int emptyPlayerSlot(BasicProcessingMenu menu){
        for(int i=menu.playerStart();i<menu.slots.size();i++)
            if(menu.getSlot(i).getItem().isEmpty())return i;
        throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: no empty real player slot");
    }

    private static ItemStack gui(ServerPlayer actor,BasicProcessingMenu menu,ItemStack offered,
                                 ItemStack expected,boolean accept,String label){
        check(ItemStack.matches(expected,offered)&&ordinaryEmpty(menu)&&menu.getCarried().isEmpty(),label+" initial owned item");
        menu.setCarried(offered);
        boolean allowed=menu.getSlot(0).mayPlace(offered);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        boolean admitted=menu.getCarried().isEmpty();
        if(admitted){
            check(ItemStack.matches(expected,menu.getSlot(0).getItem()),label+" exact GUI received");
            menu.clicked(0,0,ClickType.PICKUP,actor);
        }
        var returned=menu.getCarried();
        check(ItemStack.matches(expected,returned)&&ordinaryEmpty(menu),label+" exact GUI recovered");
        menu.setCarried(ItemStack.EMPTY);
        System.out.println(MARKER+"_GUI label="+label+" mayPlace="+allowed+" actualAdmitted="+(admitted?1:0)
            +" returned=1 returnedExact=true");
        check(admitted==accept&&allowed==accept,label+" GUI admission boundary");
        return returned;
    }

    private static ItemStack up(ServerPlayer actor,BasicProcessingMenu menu,
                                net.neoforged.neoforge.items.IItemHandler input,ItemStack offered,
                                ItemStack expected,boolean accept,String label){
        check(ItemStack.matches(expected,offered)&&ordinaryEmpty(menu)&&menu.getCarried().isEmpty(),label+" initial owned item");
        boolean permitted=input.isItemValid(0,offered);
        var sim=input.insertItem(0,offered,true);
        int simRemainder=sim.getCount();
        check((sim.isEmpty()||ItemStack.matches(expected,sim))&&ordinaryEmpty(menu)
            &&ItemStack.matches(expected,offered),label+" simulation no debit");
        var actual=input.insertItem(0,offered,false);
        int actualRemainder=actual.getCount();
        if(actual.isEmpty()){
            check(ItemStack.matches(expected,menu.getSlot(0).getItem()),label+" exact external received");
            actual=take(actor,menu,0,expected);
        }
        check(ItemStack.matches(expected,actual)&&ordinaryEmpty(menu),label+" exact external recovered");
        System.out.println(MARKER+"_UP label="+label+" valid="+permitted+" simulationRemainder="+simRemainder
            +" actualRemainder="+actualRemainder+" returned=1 returnedExact=true");
        check(permitted==accept&&simRemainder==(accept?0:1)&&actualRemainder==(accept?0:1),label+" UP admission boundary");
        return actual;
    }

    private static boolean ordinaryEmpty(BasicProcessingMenu menu){
        for(int i=0;i<BasicProcessingInventory.SLOT_COUNT;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }

    private static void checkState(BasicProcessingMenu menu,MachineBlockEntity target,ItemStack paper){
        check(ItemStack.matches(paper,menu.getSlot(39).getItem())&&ordinaryEmpty(menu)
            &&target.basicProcessing().energyBuffer().storedUnits()==0,"unchanged paper, unpowered and empty ordinary inventory");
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

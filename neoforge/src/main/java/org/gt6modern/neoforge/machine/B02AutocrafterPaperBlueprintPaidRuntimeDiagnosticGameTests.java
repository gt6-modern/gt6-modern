// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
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
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineEnergySides;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Physical LV paper-blueprint diagnosis; no machine acquisition or fabricated plan/output. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02AutocrafterPaperBlueprintPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_AUTOCRAFTER_PAPER_RUNTIME";
    private static final int ID=20341;
    private static final int RAW_TICKS=1024;
    private static final long RAW_WORK=RAW_TICKS*16L;

    private record Blueprint(ItemStack paper,ItemStack output) {}
    private record Admission(int specialSlot,boolean ordinaryAdmitted,ItemStack expectedPaper,ItemStack recoveredPaper) {}
    private static final class Observation {
        final List<String> issues=new ArrayList<>();
        Blueprint blueprint;
        Admission admission;
        boolean ingredientsAdmitted;
        int observedTicks;
        long paid;
        long actualDuration;
        long actualRate;
        boolean observedPlan;
        boolean outputSeen;
        boolean negativeBlankAdmitted;
        boolean negativeLogAdmitted;
        long negativePaid;
        String processing="COVERAGE_BLOCKED";
        String extraction="COVERAGE_BLOCKED";
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1400)
    public void lvAutocrafter20341ActualPaperBlueprintPaidRuntime(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,2,1)));
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.mayBuild()&&actor.connection!=null,"ordinary connected survival actor");
        try {
            var tablePos=place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var target=machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/"+ID),ID);
            var mixer=machine(h,place(h,actor,new BlockPos(1,2,5),"machine/basic_processing/20351"),20351);
            var negative=machine(h,place(h,actor,new BlockPos(5,2,1),"machine/basic_processing/"+ID),ID);
            var o=new Observation();
            h.startSequence().thenIdle(5).thenExecute(()->guard(actor,()->{
                calibrateMixer(h,mixer);
                o.blueprint=encodeAndPaySource(h,actor,tablePos);
                openMachine(h,actor,target);
                // Observe the target without paper or stock before any valid datum.
                o.paid=probeEnergy(h,target,o.issues);
                actor.closeContainer();
                var negativeMenu=openMachine(h,actor,negative);
                var blank=registered("standalone_multi_item_random_tools_7010");
                var blankResult=probeBlueprint(negativeMenu,actor,blank,true);
                o.negativeBlankAdmitted=blankResult.ordinaryAdmitted()||blankResult.specialSlot()>=0;
                var wrong=offer(h,negative,Direction.UP,new ItemStack(Items.OAK_LOG));
                o.negativeLogAdmitted=wrong==1;
                o.negativePaid=16*receive(h,negative,Direction.DOWN,16,false);
                var subBefore=negative.basicProcessing().energyBuffer().storedUnits();
                long sub=receive(h,negative,Direction.DOWN,15,false);
                System.out.println(MARKER+"_ENERGY_CURRENT_GATE subminimum15Accepted="+sub
                    +" storedDelta="+(negative.basicProcessing().energyBuffer().storedUnits()-subBefore));
                // This is an observation of the current profile, not an asserted legacy rejection.
                // An empty or blank blueprint must not authorize real output.
                actor.closeContainer();
            })).thenIdle(8).thenExecute(()->guard(actor,()->{
                fixture(mixer.basicProcessing().energyBuffer().storedUnits()==16&&emptyOutputs(mixer),
                    "independent real Mixer idle retained genuine payment");
                if(!emptyOutputs(negative)||negative.basicProcessing().state().phase()!=ProcessingPhase.IDLE
                    ||(o.negativeLogAdmitted&&count(negative,new ItemStack(Items.OAK_LOG),true)!=1))
                    o.issues.add("BLANK_OR_ABSENT_BLUEPRINT_MUTATION");
                System.out.println(MARKER+"_NEGATIVE id="+ID+" blankAdmitted="+o.negativeBlankAdmitted
                    +" normalLogAdmitted="+o.negativeLogAdmitted+" paidEU="+o.negativePaid
                    +" storedEU="+negative.basicProcessing().energyBuffer().storedUnits()+" phase="
                    +negative.basicProcessing().state().phase()+" outputEmpty="+emptyOutputs(negative));
                var menu=openMachine(h,actor,target);
                o.admission=probeBlueprint(menu,actor,o.blueprint.paper(),true);
                if(o.admission.specialSlot()<0){
                    o.issues.add("SOURCE_BLUEPRINT_ADMISSION_RED");
                    actor.closeContainer();
                    return;
                }
                var log=new ItemStack(Items.OAK_LOG);
                Direction left=sourceSide(target,4),right=sourceSide(target,16);
                // Independent wrong-side offers use real matching ingredient only after the blueprint is admitted.
                for(Direction side:Direction.values())if(side!=Direction.UP&&side!=left){
                    int n=offer(h,target,side,log);
                    if(n!=0){
                        o.issues.add("WRONG_INPUT_FACE_"+side);
                        recoverInput(actor,menu,target,log);
                    }
                }
                var birch=new ItemStack(Items.BIRCH_LOG);
                int invalid=offer(h,target,Direction.UP,birch);
                if(invalid!=0){
                    o.issues.add("WRONG_BLUEPRINT_INGREDIENT_ADMITTED");
                    recoverInput(actor,menu,target,birch);
                }
                int top=offer(h,target,Direction.UP,log);
                ItemStack physical=top==1?recoverInput(actor,menu,target,log):log;
                int lateral=offer(h,target,left,physical);
                // Only one log remains admitted; the top probe's actual return is transferred.
                if(top!=1)o.issues.add("SOURCE_TOP_INPUT_REJECTED");
                if(lateral!=1)o.issues.add("SOURCE_LEFT_INPUT_REJECTED");
                o.ingredientsAdmitted=lateral==1||(top==1&&offer(h,target,Direction.UP,physical)==1);
                if(!o.ingredientsAdmitted)o.issues.add("SOURCE_INGREDIENT_ADMISSION_RED");
                System.out.println(MARKER+"_INPUT id="+ID+" relativeLeft="+left+" relativeRight="+right
                    +" topActual="+top+" leftActual="+lateral+" wrongBirch="+invalid+" legalLogRetained="+count(target,log,true));
                // Leave the real GUI open for read-only observation of the actual special slot.
            })).thenIdle(12).thenExecute(()->guard(actor,()->{
                if(o.admission.specialSlot()<0||!o.ingredientsAdmitted){
                    if(!emptyOutputs(target)||target.basicProcessing().state().phase()!=ProcessingPhase.IDLE)
                        o.issues.add("UNADMITTED_TARGET_MUTATED");
                    report(target,o,"COVERAGE_BLOCKED","COVERAGE_BLOCKED");
                    throw new GameTestAssertException("SOURCE_BOUNDARY_RED "+o.issues+"; processing and extraction unobservable");
                }
                if(o.paid!=32||o.issues.stream().anyMatch(issue->issue.startsWith("SOURCE_ENERGY")||issue.equals("SOURCE_WRONG_ENERGY_FAMILY"))){
                    o.issues.add("SOURCE_ENERGY_UNCALIBRATED");
                    report(target,o,"COVERAGE_BLOCKED","COVERAGE_BLOCKED");
                    throw new GameTestAssertException("SOURCE_ENERGY_RED "+o.issues);
                }
            })).thenExecuteFor(RAW_TICKS+20,()->guard(actor,()->{
                if(count(target,o.blueprint.output(),false)>0){o.outputSeen=true;return;}
                var r=target.basicProcessing();
                var state=r.state();
                if(state.phase()!=ProcessingPhase.IDLE){
                    o.observedPlan=true;
                    o.actualDuration=state.durationTicks();
                    o.actualRate=state.energyUnitsPerTick();
                }
                if(o.paid<RAW_WORK){
                    long accepted=receive(h,target,Direction.UP,16,false);
                    if(accepted==1)o.paid+=16;
                    else if(accepted!=0)o.issues.add("UNEXPECTED_PACKET_COUNT_"+accepted);
                }
                o.observedTicks++;
            })).thenIdle(12).thenExecute(()->guard(actor,()->{
                if(!o.outputSeen&&count(target,o.blueprint.output(),false)==0){
                    o.issues.add("SOURCE_PROCESSING_NO_ACTUAL_OUTPUT");
                    report(target,o,"SOURCE_PROCESSING_RED","COVERAGE_BLOCKED");
                    throw new GameTestAssertException("SOURCE_PROCESSING_RED "+o.issues);
                }
                int actualOut=count(target,o.blueprint.output(),false);
                if(actualOut!=o.blueprint.output().getCount()||count(target,new ItemStack(Items.OAK_LOG),true)!=0)
                    o.issues.add("SOURCE_OUTPUT_OR_INPUT_COUNT");
                if(o.paid-target.basicProcessing().energyBuffer().storedUnits()!=RAW_WORK)
                    o.issues.add("RAW_SOURCE_WORK_MISMATCH");
                if(!(actor.containerMenu instanceof BasicProcessingMenu current)
                    ||!ItemStack.matches(current.getSlot(o.admission.specialSlot()).getItem(),o.admission.expectedPaper()))
                    o.issues.add("BLUEPRINT_NOT_RETAINED");
                o.extraction=extractActual(h,target,o.blueprint.output(),actualOut,o.issues);
                o.processing=o.issues.contains("SOURCE_OUTPUT_OR_INPUT_COUNT")||o.issues.contains("RAW_SOURCE_WORK_MISMATCH")
                    ?"SOURCE_PROCESSING_RED":"OUTPUT_OBSERVED";
                actor.closeContainer();
            })).thenIdle(8).thenExecute(()->guard(actor,()->{
                if(!emptyOutputs(target))o.issues.add("REPEATED_UNPAID_OUTPUT");
                report(target,o,o.processing,o.extraction);
                if(!o.issues.isEmpty())throw new GameTestAssertException("SOURCE_BOUNDARY_RED "+o.issues);
                B04FilterTestSupport.closePlayer(actor);
            })).thenSucceed();
        } catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }

    private static void report(MachineBlockEntity target,Observation o,String processing,String extraction){
        System.out.println(MARKER+"_SUMMARY id="+ID+" specialSlot="+o.admission.specialSlot()
            +" ordinaryAdmitted="+o.admission.ordinaryAdmitted()+" paperRecovered="+ItemStack.matches(o.admission.expectedPaper(),o.admission.recoveredPaper())
            +" ingredientAdmitted="+o.ingredientsAdmitted
            +" actualPaidEU="+o.paid+" retainedEU="+target.basicProcessing().energyBuffer().storedUnits()
            +" observedPlan="+o.observedPlan+" actualDuration="+o.actualDuration+" actualRate="+o.actualRate
            +" naturalObservedTicks="+o.observedTicks+" processing="+processing+" extraction="+extraction
            +" issues="+o.issues+" result="+(o.issues.isEmpty()?"PASS":"SOURCE_BOUNDARY_RED"));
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

    private static Admission probeBlueprint(BasicProcessingMenu menu,ServerPlayer actor,ItemStack paper,boolean keepSpecial){
        var before=inventory(menu);
        var expected=paper.copy();
        boolean ordinary=false;
        int special=-1;
        var physical=paper;
        for(int i=0;i<BasicProcessingMenu.PLAYER_START;i++){
            if(i>=BasicProcessingInventory.INPUT_SLOTS&&!menu.getSlot(i).mayPlace(physical))continue;
            fixture(menu.getCarried().isEmpty()&&menu.getSlot(i).getItem().isEmpty(),"empty physical menu destination "+i);
            menu.setCarried(physical);
            menu.clicked(i,0,ClickType.PICKUP,actor);
            boolean accepted=menu.getCarried().isEmpty()&&ItemStack.matches(expected,menu.getSlot(i).getItem());
            if(accepted){
                if(i>=BasicProcessingMenu.ITEMS){
                    special=i;
                    if(!keepSpecial)physical=take(actor,menu,i,expected);
                } else {
                    ordinary=true;
                    physical=take(actor,menu,i,expected);
                }
            } else {
                check(ItemStack.matches(expected,menu.getCarried())&&menu.getSlot(i).getItem().isEmpty(),"actual paper refusal/recovery "+i);
                physical=menu.getCarried();
                menu.setCarried(ItemStack.EMPTY);
            }
            System.out.println(MARKER+"_BLUEPRINT_OFFER slot="+i+" actualAdmitted="+accepted+" dedicated="+(special==i));
            if(special>=0&&keepSpecial)break;
        }
        for(int i=0;i<before.size();i++)if(i!=special||!keepSpecial)
            check(ItemStack.matches(before.get(i),menu.getSlot(i).getItem()),"other machine slot mutation "+i);
        if(special<0||!keepSpecial)check(ItemStack.matches(expected,physical),"exact real paper recovered");
        return new Admission(special,ordinary,expected,special>=0&&keepSpecial?ItemStack.EMPTY:physical);
    }

    private static List<ItemStack> inventory(BasicProcessingMenu menu){
        var snapshots=new ArrayList<ItemStack>();
        for(int i=0;i<BasicProcessingMenu.PLAYER_START;i++)snapshots.add(menu.getSlot(i).getItem().copy());
        return snapshots;
    }

    private static int offer(GameTestHelper h,MachineBlockEntity host,Direction side,ItemStack stack){
        var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,host.getBlockPos(),side);
        if(cap==null)return 0;
        long before=count(host,stack,true);
        var original=stack.copy();
        for(int i=0;i<cap.getSlots();i++){
            var sim=cap.insertItem(i,stack,true);
            check(count(host,stack,true)==before&&ItemStack.matches(original,stack),"sided simulation debited input "+side);
            var remainder=cap.insertItem(i,stack,false);
            int paid=original.getCount()-remainder.getCount();
            check(ItemStack.matches(original,stack),"physical handler modified caller-owned stack "+side);
            check(paid==0||paid==1,"physical input count "+side);
            check(count(host,stack,true)==before+paid,"actual sided input accounting "+side);
            check(paid==original.getCount()-sim.getCount(),"simulation/actual input admission disagrees "+side);
            if(paid!=0)return paid;
            check(ItemStack.matches(original,remainder),"returned wrong physical ingredient "+side);
        }
        return 0;
    }

    private static ItemStack recoverInput(ServerPlayer actor,BasicProcessingMenu menu,MachineBlockEntity host,ItemStack stack){
        for(int i=0;i<BasicProcessingInventory.INPUT_SLOTS;i++){
            if(ItemStack.matches(stack,menu.getSlot(i).getItem())){
                var recovered=take(actor,menu,i,stack);
                check(count(host,stack,true)==0,"real ingredient recovery left duplicate");
                return recovered;
            }
        }
        throw new GameTestAssertException("Cannot recover physically accepted input "+stack);
    }

    private static String extractActual(GameTestHelper h,MachineBlockEntity target,ItemStack expected,int amount,List<String> issues){
        if(amount<=0)return "COVERAGE_BLOCKED";
        Direction right=sourceSide(target,16);
        int recovered=0;
        int issueCount=issues.size();
        for(Direction side:Direction.values()){
            var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),side);
            int simulated=extract(cap,expected,1,true).getCount();
            check(count(target,expected,false)==amount,"actual output simulation mutation");
            if(simulated!=(side==right||side==Direction.DOWN?1:0))issues.add("SOURCE_OUTPUT_SIM_"+side);
        }
        for(Direction side:Direction.values()){
            if(side==right||side==Direction.DOWN)continue;
            var cap=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),side);
            var wrong=extract(cap,expected,1,false);
            recovered+=wrong.getCount();
            if(!wrong.isEmpty())issues.add("WRONG_PORT_RECOVERY_"+side);
        }
        var rightTake=extract(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),right),expected,1,false);
        recovered+=rightTake.getCount();
        if(rightTake.isEmpty())issues.add("SOURCE_RIGHT_OUTPUT_REJECTED");
        var bottom=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),Direction.DOWN);
        if(recovered<amount)recovered+=extract(bottom,expected,amount-recovered,false).getCount();
        if(recovered<amount)recovered+=extract(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,target.getBlockPos(),right),
            expected,amount-recovered,false).getCount();
        if(recovered!=amount||!emptyOutputs(target))issues.add("ACTUAL_OUTPUT_RECOVERY_MISMATCH");
        check(extract(bottom,expected,1,false).isEmpty(),"repeat source output extraction");
        System.out.println(MARKER+"_EXTRACTION right="+right+" actualRight="+rightTake.getCount()+" totalRecovered="+recovered
            +" expectedActual="+amount+" remaining="+count(target,expected,false));
        return issues.size()==issueCount?"PASS":"SOURCE_OUTPUT_SIDE_RED";
    }

    private static ItemStack extract(IItemHandler cap,ItemStack expected,int amount,boolean simulate){
        if(cap==null||amount<=0)return ItemStack.EMPTY;
        for(int i=0;i<cap.getSlots();i++){
            if(!ItemStack.isSameItemSameComponents(expected,cap.getStackInSlot(i)))continue;
            var result=cap.extractItem(i,amount,simulate);
            if(!result.isEmpty()){
                check(ItemStack.isSameItemSameComponents(expected,result),"unexpected physically extracted output");
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    private static long probeEnergy(GameTestHelper h,MachineBlockEntity target,List<String> issues){
        long paid=0;
        for(Direction side:Direction.values()){
            long before=target.basicProcessing().energyBuffer().storedUnits();
            long sim=receive(h,target,side,16,true);
            check(before==target.basicProcessing().energyBuffer().storedUnits(),"native EU simulation debit");
            long actual=receive(h,target,side,side==Direction.DOWN?-16:16,false);
            long delta=target.basicProcessing().energyBuffer().storedUnits()-before;
            boolean legal=side==Direction.UP||side==Direction.DOWN;
            if(sim!=(legal?1:0)||actual!=(legal?1:0)||delta!=(legal?16:0))issues.add("SOURCE_ENERGY_FACE_"+side);
            paid+=delta;
            System.out.println(MARKER+"_ENERGY side="+side+" expectedLegal="+legal+" sim="+sim+" actual="+actual+" storedDelta="+delta);
        }
        long before=target.basicProcessing().energyBuffer().storedUnits();
        var cap=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,target.getBlockPos(),Direction.UP);
        long wrong=cap==null?0:cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false).acceptedPackets();
        long delta=target.basicProcessing().energyBuffer().storedUnits()-before;
        if(wrong!=0||delta!=0)issues.add("SOURCE_WRONG_ENERGY_FAMILY");
        System.out.println(MARKER+"_ENERGY_WRONG_FAMILY accepted="+wrong+" storedDelta="+delta);
        return paid+delta;
    }

    private static void calibrateMixer(GameTestHelper h,MachineBlockEntity mixer){
        var cap=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,mixer.getBlockPos(),Direction.DOWN);
        fixture(cap!=null&&cap.energyType().equals(StarterEnergyTypes.ELECTRICITY),"real separate Mixer bottom EU capability");
        fixture(receive(h,mixer,Direction.DOWN,16,true)==1&&mixer.basicProcessing().energyBuffer().storedUnits()==0,
            "real Mixer simulation legal/no debit");
        fixture(receive(h,mixer,Direction.UP,16,false)==0
            &&cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false).acceptedPackets()==0,
            "real Mixer negative energy control");
        fixture(receive(h,mixer,Direction.DOWN,16,false)==1&&mixer.basicProcessing().energyBuffer().storedUnits()==16,
            "real Mixer actual bottom paid16");
        System.out.println(MARKER+"_MIXER_CONTROL id=20351 paidEU=16 simDebit=0 wrongFaceOrFamily=0 result=PASS");
    }

    private static long receive(GameTestHelper h,MachineBlockEntity target,Direction side,long size,boolean simulate){
        var cap=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,target.getBlockPos(),side);
        return cap==null?0:cap.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,1),simulate).acceptedPackets();
    }

    private static Direction sourceSide(MachineBlockEntity target,int bit){
        for(Direction side:Direction.values())if(MachineEnergySides.sideAllowed(bit,target.facing().ordinal(),side.ordinal()))return side;
        throw new GameTestAssertException("missing source relative side");
    }
    private static int count(MachineBlockEntity target,ItemStack stack,boolean input){
        var inv=target.basicProcessing().inventory();
        int result=0;
        for(int i=input?0:BasicProcessingInventory.OUTPUT_START;i<(input?BasicProcessingInventory.INPUT_SLOTS:BasicProcessingInventory.SLOT_COUNT);i++)
            if(ItemStack.isSameItemSameComponents(stack,inv.getStackInSlot(i)))result+=inv.getStackInSlot(i).getCount();
        return result;
    }
    private static boolean emptyOutputs(MachineBlockEntity target){
        return target.basicProcessing().inventory().outputsEmpty();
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
    private static void guard(ServerPlayer actor,Runnable work){
        try{work.run();}catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }
    private static void fixture(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void check(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_PAYMENT_BOUNDARY "+detail);throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
}

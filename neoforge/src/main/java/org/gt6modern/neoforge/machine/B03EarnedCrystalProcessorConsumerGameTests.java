// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Real earned Press outputs transferred to B03 source crafting; no LU/QU runtime claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03EarnedCrystalProcessorConsumerGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_EARNED_PROCESSOR_CONSUMER";
    private static final int PRESS_RATE=16;
    private static final int PRESS_TICKS=16;
    private static final int PROCESSOR_COUNT=4;
    private static final B03AcquisitionWorkbenchTestSupport BENCH=new B03AcquisitionWorkbenchTestSupport(MARKER);

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void fourEarnedEmeraldProcessorsToTierSixLargeCharger(GameTestHelper h) {
        chain(h,30403,30503,false);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void fourEarnedSapphireProcessorsToTierOneQuantumEnergizer(GameTestHelper h) {
        chain(h,30404,30504,true);
    }

    private static void chain(GameTestHelper h,int circuit,int processor,boolean quantum) {
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        var press=placePress(h,actor);
        var earned=new ArrayDeque<ItemStack>();
        long[] paid={0};
        var seq=h.startSequence().thenIdle(4);
        for(int i=0;i<PROCESSOR_COUNT;i++) {
            pressOne(h,seq,press,circuit,processor,earned,paid);
        }
        seq.thenExecute(()->{
            check(earned.size()==PROCESSOR_COUNT&&paid[0]==(long)PROCESSOR_COUNT*PRESS_RATE*PRESS_TICKS,
                "exact four paid processors");
            var menu=BENCH.open(h,actor);
            int id;
            int ordinaryDebit=0;
            if(quantum) {
                var quantumGrid=List.of(ItemStack.EMPTY,component(12101),ItemStack.EMPTY,
                    component(12141),BENCH.typed("osmiridium","casing_machine"),component(12121),
                    ItemStack.EMPTY,component(12101),ItemStack.EMPTY);
                var before=new ArrayList<>(BENCH.transfer(actor,menu,quantumGrid));
                for(int slot:new int[]{0,2,6,8}) moveEarned(actor,menu,before,slot,earned.removeFirst(),component(processor));
                var result=BENCH.item("machine/laser_chain/10121");
                check(BENCH.matchesResult(menu,result),"paid quantum result preview");
                var actual=BENCH.actualPay(actor,menu,before,result,Map.of(),9);
                check(ItemStack.matches(actual,result),"exact paid quantum output");
                id=10121;
            }else {
                var field=component(12106);var circuit6=component(30306);
                var ordinary=BENCH.item("machine/crystal_charger/10136");
                var smallGrid=List.of(field,circuit6,field.copy(),field.copy(),circuit6.copy(),field.copy(),
                    ItemStack.EMPTY,BENCH.typed("iridium","casing_machine"),ItemStack.EMPTY);
                var small=new ArrayList<>(BENCH.transfer(actor,menu,smallGrid));
                for(int slot:new int[]{6,8}) moveEarned(actor,menu,small,slot,earned.removeFirst(),component(processor));
                check(BENCH.matchesResult(menu,ordinary),"paid T6 ordinary result preview");
                var actualOrdinary=BENCH.actualPay(actor,menu,small,ordinary,Map.of(),9);
                var largeGrid=List.of(field.copy(),circuit6.copy(),field.copy(),field.copy(),circuit6.copy(),field.copy(),
                    ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
                var large=new ArrayList<>(BENCH.transfer(actor,menu,largeGrid));
                moveEarned(actor,menu,large,6,earned.removeFirst(),component(processor));
                moveEarned(actor,menu,large,7,actualOrdinary,ordinary);
                moveEarned(actor,menu,large,8,earned.removeFirst(),component(processor));
                var result=BENCH.item("machine/crystal_charger/10146");
                check(BENCH.matchesResult(menu,result),"paid T6 large result preview");
                var actual=BENCH.actualPay(actor,menu,large,result,Map.of(),9);
                check(ItemStack.matches(actual,result),"exact paid T6 large output");
                id=10146;ordinaryDebit=1;
            }
            check(earned.isEmpty()&&menu.getCarried().isEmpty(),"all actual earned processors spent with no duplicate");
            System.out.println(MARKER+"_SUMMARY id="+id+" processor="+processor
                +" paidPressKU="+paid[0]+" earnedProcessors=4 spentProcessors=4 earnedOrdinaryDebit="+ordinaryDebit
                +" actualTake=1 repeat=0 suppliedPressAndComponents=true noRuntimeClaim=true result=PASS");
            B04FilterTestSupport.closePlayer(actor);
        }).thenSucceed();
    }

    private static void pressOne(GameTestHelper h,GameTestSequence seq,MachineBlockEntity press,int circuit,int processor,
            ArrayDeque<ItemStack> earned,long[] totalPaid) {
        var run=press.basicProcessing();
        var input=run.inventory().inputView();
        var output=run.inventory().outputView();
        int[] packets={0};long[] start={0};
        long[] previousTick = {0};
        long[] previousProgress = {0};
        String source = circuit == 30403 ? "source_0769/emerald_processor" : "source_0770/sapphire_processor";
        var expectedRecipe = RecipeId.gt6Modern("b02/advanced/" + source);
        seq.thenExecute(()->{
            check(press.observedServerTicks()>0&&run.energyBuffer().storedUnits()==0
                &&input.getStackInSlot(0).isEmpty()&&input.getStackInSlot(1).isEmpty()
                &&output.getStackInSlot(0).isEmpty(),"clean real Press");
            var socket=component(30500);var crystal=component(circuit);
            check(input.insertItem(0,socket,false).isEmpty()&&ItemStack.matches(socket,input.getStackInSlot(0))
                &&input.insertItem(1,crystal,false).isEmpty()&&ItemStack.matches(crystal,input.getStackInSlot(1)),
                "real supplied crystal and socket admission");
            start[0]=press.observedServerTicks();
            previousTick[0]=start[0];
        }).thenWaitUntil(()->{
            if(!output.getStackInSlot(0).isEmpty())return;
            var state = run.state();
            check(state.phase() == ProcessingPhase.PROCESSING
                && state.selectedRecipeId().filter(expectedRecipe::equals).isPresent(),
                "waiting for actual pinned Press plan");
            long tick = press.observedServerTicks();
            check(state.progressTicks() >= previousProgress[0]
                && state.progressTicks() - previousProgress[0] <= tick - previousTick[0],
                "actual monotonic natural Press progress");
            previousProgress[0] = state.progressTicks();
            previousTick[0] = tick;
            if(packets[0]<PRESS_TICKS&&run.energyBuffer().storedUnits()<PRESS_RATE){
                var capability=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    press.getBlockPos(),Direction.UP);
                check(capability!=null&&capability.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"real Press KU");
                long before=run.energyBuffer().storedUnits();
                var receipt=capability.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,PRESS_RATE,1),false);
                check(receipt.acceptedPackets()==1&&!receipt.overcharged()&&run.energyBuffer().storedUnits()-before==PRESS_RATE,
                    "exact KU debit");
                packets[0]++;
            }
            check(false,"awaiting actual earned processor");
        }).thenExecute(()->{
            var expected=component(processor);
            check(run.state().phase()==ProcessingPhase.IDLE,"actual completed Press idle state");
            check(ItemStack.matches(expected,output.getStackInSlot(0))&&input.getStackInSlot(0).isEmpty()
                &&input.getStackInSlot(1).isEmpty()&&packets[0]==PRESS_TICKS&&run.energyBuffer().storedUnits()==0
                &&press.observedServerTicks()-start[0]>=PRESS_TICKS,"actual source result/inputs/natural timing/paid energy");
            var actual=output.extractItem(0,64,false);
            check(ItemStack.matches(actual,expected)&&output.extractItem(0,64,false).isEmpty(),"actual exact extracted once");
            earned.addLast(actual);
            System.out.println(MARKER + "_PRESS source=" + expectedRecipe + " paidKU=" + (packets[0]*PRESS_RATE)
                + " naturalTicks=" + (press.observedServerTicks()-start[0]) + " actualProcessor=" + processor);
            totalPaid[0]+=(long)packets[0]*PRESS_RATE;
        }).thenIdle(3).thenExecute(()->check(output.getStackInSlot(0).isEmpty(),"no repeated free processor"));
    }

    private static void moveEarned(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,int slot,
            ItemStack actual,ItemStack expected) {
        check(ItemStack.matches(actual,expected)&&menu.getCarried().isEmpty()&&menu.getSlot(slot+1).getItem().isEmpty(),
            "earned source and destination identity");
        var witness=actual.copy();
        menu.setCarried(actual);
        menu.clicked(slot+1,0,ClickType.PICKUP,actor);
        check(menu.getCarried().isEmpty()&&ItemStack.matches(witness,menu.getSlot(slot+1).getItem()),"move actual earned stack");
        before.set(slot,witness);
    }

    private static MachineBlockEntity placePress(GameTestHelper h,ServerPlayer actor) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(4,1,2));
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/20231");
        var block=BuiltInRegistries.BLOCK.get(key);
        check(block!=Blocks.AIR&&BuiltInRegistries.BLOCK.getKey(block).equals(key),"registered Press");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);actor.setXRot(0);
        var actual=new ItemStack(block);
        actor.setItemInHand(InteractionHand.MAIN_HAND,actual);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        check(!actor.getAbilities().instabuild&&actual.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,actual,hit)).consumesAction()
            &&actual.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "survival placement of supplied Press");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        check(host.entry().legacyId()==20231&&host.basicProcessing()!=null,"exact Press host");
        return host;
    }

    private static ItemStack component(int id) {
        return BENCH.item("standalone_multi_item_technological_"+id);
    }
    private static void check(boolean ok,String message){
        if(!ok)throw new GameTestAssertException(message);
    }
}

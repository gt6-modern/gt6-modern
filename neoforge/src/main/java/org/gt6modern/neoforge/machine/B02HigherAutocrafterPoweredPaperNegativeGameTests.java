// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B02LvAutocrafterOrdinaryAdmissionContrastGameTests.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HigherAutocrafterPoweredPaperNegativeGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_HIGHER_AUTOCRAFTER_POWERED_NEGATIVE";

    private static final int PACKETS_PER_CONTROL = 16;

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void mv20342PoweredAbsentAndMismatchNoDebit(GameTestHelper h) { exercise(h,20342,128); }
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void hv20343PoweredAbsentAndMismatchNoDebit(GameTestHelper h) { exercise(h,20343,512); }
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void ev20344PoweredAbsentAndMismatchNoDebit(GameTestHelper h) { exercise(h,20344,2048); }
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void iv20345PoweredAbsentAndMismatchNoDebit(GameTestHelper h) { exercise(h,20345,8192); }

    private static void exercise(GameTestHelper h,int id,long nominal){
        long units = nominal * PACKETS_PER_CONTROL;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,2,1)));
        try{
            var table=place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var host=machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/"+id),id);
            var runtime=host.basicProcessing();
            BasicProcessingMenu[] menu={null};
            ItemStack[] paper={ItemStack.EMPTY};
            var oak=new ItemStack(Items.OAK_LOG);var birch=new ItemStack(Items.BIRCH_LOG);
            h.startSequence().thenIdle(5).thenExecute(()->{
                var source=encodeAndPaySource(h,actor,table);
                paper[0]=source.paper();
                require(source.output().is(Items.OAK_PLANKS)&&source.output().getCount()==2,"actual paid source");
                menu[0]=openMachine(h,actor,host);
                require(menu[0].getSlot(39).getItem().isEmpty(),"actual absent paper");
                put(actor,menu[0],0,oak.copy());
                pay(h,host,nominal,units);
            }).thenIdle(64).thenExecute(()->{
                verifyIdle(host,menu[0],oak,ItemStack.EMPTY,units);
                var returned=take(actor,menu[0],0,oak);put(actor,menu[0],emptyPlayerSlot(menu[0]),returned);
                put(actor,menu[0],39,paper[0].copy());
                put(actor,menu[0],0,birch.copy());
                pay(h,host,nominal,units);
            }).thenIdle(64).thenExecute(()->{
                try{
                    verifyIdle(host,menu[0],birch,paper[0],units*2);
                    var returned=take(actor,menu[0],0,birch);put(actor,menu[0],emptyPlayerSlot(menu[0]),returned);
                    var actualPaper=take(actor,menu[0],39,paper[0]);put(actor,menu[0],emptyPlayerSlot(menu[0]),actualPaper);
                    System.out.println(MARKER+"_SUMMARY id="+id+" absentPaid="+units+" mismatchPaid="+units+" retained="+runtime.energyBuffer().storedUnits()
                        +" used=0 absentNoDebit=true mismatchNoDebit=true exactRetrieved=true outputs=0 result=PASS");
                }finally{B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        }catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }
    private static void pay(GameTestHelper h,MachineBlockEntity host,long nominal,long units){
        var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),Direction.DOWN);
        require(port!=null&&port.energyType().equals(StarterEnergyTypes.ELECTRICITY),"real lawful native EU");
        long before=host.basicProcessing().energyBuffer().storedUnits();
        var result=port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,nominal,units/nominal),false);
        require(result.acceptedPackets()==units/nominal&&!result.overcharged()&&host.basicProcessing().energyBuffer().storedUnits()-before==units,"actual packet balance");
    }
    private static void verifyIdle(MachineBlockEntity host,BasicProcessingMenu menu,ItemStack input,ItemStack paper,long retained){
        var runtime=host.basicProcessing();
        require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.state().selectedRecipeId().isEmpty()
            &&runtime.energyBuffer().storedUnits()==retained&&ItemStack.matches(input,menu.getSlot(0).getItem())
            &&ItemStack.matches(paper,menu.getSlot(39).getItem()),"actual powered negative no debit/plan");
        for(int i=12;i<24;i++)require(menu.getSlot(i).getItem().isEmpty(),"no output on powered negative");
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}

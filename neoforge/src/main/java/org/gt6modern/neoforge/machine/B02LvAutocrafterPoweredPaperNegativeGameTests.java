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
public final class B02LvAutocrafterPoweredPaperNegativeGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_LV_AUTOCRAFTER_POWERED_NEGATIVE";

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void lvAutocrafter20341PoweredAbsentAndMismatchNoDebit(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,2,1)));
        try{
            var table=place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var host=machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/20341"),20341);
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
                pay(h,host,512);
            }).thenIdle(64).thenExecute(()->{
                verifyIdle(host,menu[0],oak,ItemStack.EMPTY,512);
                var returned=take(actor,menu[0],0,oak);put(actor,menu[0],emptyPlayerSlot(menu[0]),returned);
                put(actor,menu[0],39,paper[0].copy());
                put(actor,menu[0],0,birch.copy());
                pay(h,host,512);
            }).thenIdle(64).thenExecute(()->{
                try{
                    verifyIdle(host,menu[0],birch,paper[0],1024);
                    var returned=take(actor,menu[0],0,birch);put(actor,menu[0],emptyPlayerSlot(menu[0]),returned);
                    var actualPaper=take(actor,menu[0],39,paper[0]);put(actor,menu[0],emptyPlayerSlot(menu[0]),actualPaper);
                    System.out.println(MARKER+"_SUMMARY id=20341 absentPaid=512 mismatchPaid=512 retained="+runtime.energyBuffer().storedUnits()
                        +" used=0 absentNoDebit=true mismatchNoDebit=true exactRetrieved=true outputs=0 result=PASS");
                }finally{B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        }catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }
    private static void pay(GameTestHelper h,MachineBlockEntity host,long units){
        var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),Direction.DOWN);
        require(port!=null&&port.energyType().equals(StarterEnergyTypes.ELECTRICITY),"real lawful native EU");
        long before=host.basicProcessing().energyBuffer().storedUnits();
        var result=port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,units/32),false);
        require(result.acceptedPackets()==units/32&&!result.overcharged()&&host.basicProcessing().energyBuffer().storedUnits()-before==units,"actual packet balance");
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

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03TransformerGearboxPaidRuntimeDiagnosticGameTests.*;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.attachment.Gt6Attachments;

/** Physical reverse intake/control/drain acceptance for every source identity. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03TransformerGearboxRuntimeBoundaryGameTests {
    private static final String T="transportconnectiongametests.airexplosion";
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24808ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[0]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24818ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[1]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24778ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[2]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24788ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[3]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24798ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[4]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24828ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[5]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24838ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[6]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24848ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[7]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24858ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[8]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24868ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[9]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24878ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[10]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24888ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[11]);}
    @GameTest(template=T,timeoutTicks=200) public void transformerGearbox24898ReversePaidBoundary(GameTestHelper h){boundary(h,ROWS[12]);}
    private static void boundary(GameTestHelper h,Row row){
        var actor=actor(h);
        var plus=host(h,actor,at(h,2,4,2),row);
        var minus=host(h,actor,at(h,6,4,2),row);
        var reload=host(h,actor,at(h,10,4,2),row);
        var hosts=new EnergyConverterBlockEntity[]{plus,minus,reload};
        var rebuilt=new EnergyConverterBlockEntity[1];
        h.startSequence().thenIdle(25).thenExecute(()->{
            for(var target:hosts){
                var pos=target.getBlockPos();
                isolated(h,pos);
                var cached=port(h,pos,Direction.UP);
                fixture(cached!=null,"physical normal FRONT handler");
                long normalMin=row.high()<=16?1:row.high()/2;
                if(normalMin>1)fixture(cached.receive(ru(normalMin-1,1),true).acceptedPackets()==1
                    &&cached.receive(ru(normalMin-1,1),false).acceptedPackets()==1&&target.storageEnergy()==0,
                    "source normal subminimum is consumed without storage");
                fixture(cached.receive(ru(row.high(),1),false).acceptedPackets()==1
                    &&target.storageEnergy()==row.high(),"actual paid normal buffer before switch");
                var wrench=tool("monkey_wrench");
                fixture(use(h,actor,target,wrench).consumesAction()&&damage(wrench)==100
                    &&target.storageEnergy()==0&&target.totalEmittedUnits()==0,"actual wrench clears only paid buffer");
                fixture(cached.receive(ru(row.low(),4),true).acceptedPackets()==0
                    &&cached.receive(ru(row.low(),4),false).acceptedPackets()==0,"old cached FRONT refuses real reverse payment");
                for(var side:Direction.values()){
                    var cap=port(h,pos,side);
                    fixture(target.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side)==(side==Direction.UP),"reverse actual output face");
                    if(side==Direction.DOWN)fixture(cap!=null,"reverse actual BACK input");
                    else if(cap!=null)fixture(cap.receive(ru(row.low(),4),true).acceptedPackets()==0
                        &&cap.receive(ru(row.low(),4),false).acceptedPackets()==0,"wrong reverse port no debit");
                }
                fixture(target.storageEnergy()==0,"wrong and cached ports preserve source buffer");
                var reverse=port(h,pos,Direction.DOWN);
                target.setMachineOn(false);
                fixture(reverse.receive(ru(row.low(),4),true).acceptedPackets()==0
                    &&reverse.receive(ru(row.low(),4),false).acceptedPackets()==0&&target.storageEnergy()==0,"stopped legal reverse no payment");
                target.setMachineOn(true);
                long reverseMin=row.low()/2<=8?1:row.low()/2;
                if(reverseMin>1)fixture(reverse.receive(ru(reverseMin-1,1),true).acceptedPackets()==1
                    &&reverse.receive(ru(reverseMin-1,1),false).acceptedPackets()==1&&target.storageEnergy()==0,
                    "source reverse subminimum is consumed without storage");
                long sign=target==minus?-1:1;
                fixture(reverse.receive(ru(sign*row.low(),4),true).acceptedPackets()==4&&target.storageEnergy()==0,
                    "same callback four Q simulation no storage");
                fixture(reverse.receive(ru(sign*row.low(),4),false).acceptedPackets()==4&&target.storageEnergy()==row.high(),
                    "same callback four actual signed Q payment");
            }
            var pos=reload.getBlockPos();var saved=reload.saveWithoutMetadata(h.getLevel().registryAccess());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            var target=host(h,actor,pos,row);target.loadAdditional(saved,h.getLevel().registryAccess());
            fixture(saved.equals(target.saveWithoutMetadata(h.getLevel().registryAccess()))
                &&target.storageEnergy()==row.high()&&target.totalEmittedUnits()==0
                &&target.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,Direction.UP),"real same-identity paid reversed reload");
            rebuilt[0]=target;
        }).thenIdle(1).thenExecute(()->{
            for(var target:new EnergyConverterBlockEntity[]{plus,minus,rebuilt[0]})
                fixture(target.storageEnergy()==0&&target.totalEmittedUnits()==0,"natural no-sink waste after actual reverse payment");
            var target=plus;
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            var prior=port(h,target.getBlockPos(),Direction.DOWN);
            target.attachments().install(target.attachmentSide(Direction.DOWN),shutter);
            fixture(prior.receive(ru(row.low(),4),false).acceptedPackets()==0&&target.storageEnergy()==0,
                "cached legal reverse input revalidates shutter");
            System.out.println("B03_GEARBOX_REVERSE_BOUNDARY id="+row.id()+" trueSignedPayments=12 paidMagnitude="+3*row.high()
                +" wrenchPaid=3 actualPaidReload=1 noSinkWaste=3 cachedAndStoppedNoDebit=true");
        }).thenIdle(2).thenExecute(()->{
            for(var target:new EnergyConverterBlockEntity[]{plus,minus,rebuilt[0]})
                fixture(target.storageEnergy()==0&&target.totalEmittedUnits()==0,"no repeated waste or emission");
        }).thenSucceed();
    }
}

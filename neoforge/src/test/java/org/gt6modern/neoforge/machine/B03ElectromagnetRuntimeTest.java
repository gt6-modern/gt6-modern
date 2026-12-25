// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.EnergyConverterLogic;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03ElectromagnetRuntimeTest {
    private static final EnergyTypeId MU=EnergyTypeId.gt6Modern("mu");
    private static final String ROOT="gt6modern_energy_converter";
    private static final String OLD="gt6modern_machine";

    @Test void exactFiveDedicatedIdentitiesAndSixAxisOutputProjectionRespectCovers(){
        long[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++)for(var facing:Direction.values()){
            var host=host(10031+i,facing);
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),host.getType());
            assertEquals(inputs[i],host.inputRecommended());
            assertEquals(2*inputs[i],host.storageCapacity());
            for(var side:Direction.values()){
                assertEquals(side==facing||side==facing.getOpposite(),host.emitsEnergyTo(MU,side));
                assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                assertEquals(StarterEnergyTypes.ELECTRICITY,host.nativeEnergyHandler(side).energyType());
            }
            assertFalse(host.emitsEnergyTo(MU,null));
            // Closed cover on each output independently; the opposing output remains available.
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            host.attachments().install(host.attachmentSide(facing),shutter);
            assertFalse(host.emitsEnergyTo(MU,facing));assertTrue(host.emitsEnergyTo(MU,facing.getOpposite()));
            host.attachments().install(host.attachmentSide(facing.getOpposite()),shutter);
            assertFalse(host.emitsEnergyTo(MU,facing.getOpposite()));
            assertNull(host.nativeEnergyHandler(facing));assertNull(host.nativeEnergyHandler(facing.getOpposite()));
        }
        // Existing nonbipolar converter projection remains single-face, not all same-axis.
        var heater=host(10001,Direction.UP);
        assertTrue(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.UP));
        assertFalse(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.DOWN));
        assertFalse(heater.emitsEnergyTo(MU,Direction.UP));
    }

    @Test void sourceModeAndSignedPacketAccountingUseOneConvertedPass(){
        for(long input:new long[]{32,128,512,2048,8192}){
            long output=input/2;
            var logic=new EnergyConverterLogic(input,output,output/2,output*2,1,false,true);
            var pass=logic.convert(input,0,10);
            assertTrue(pass.canEmit());assertEquals(output,pass.outputUnits());assertEquals(0,pass.storageEnergy());
            var plus=new EnergyPacket(MU,pass.outputUnits(),1);var minus=new EnergyPacket(MU,-pass.outputUnits(),1);
            assertEquals(output,plus.totalAbsoluteUnits());assertEquals(output,minus.totalAbsoluteUnits());
            assertEquals(input,plus.totalAbsoluteUnits()+minus.totalAbsoluteUnits());
            // Source waste happens once, independently of accepted receiver packet count.
            var mode=logic.convert(2*input,8,10);
            assertEquals(output,mode.outputUnits());assertEquals(input,mode.storageEnergy());
            var next=logic.convert(mode.storageEnergy(),8,11);
            assertEquals(output,next.outputUnits());assertEquals(0,next.storageEnergy());
            var low=logic.convert(1,0,10);
            assertFalse(low.canEmit());assertEquals(0,low.outputUnits());assertEquals(0,low.storageEnergy());
        }
    }

    @Test void currentSnapshotModeStopCountCoverAndIdentityRemainBound(){
        var original=host(10031,Direction.DOWN);var data=original.saveWithFullMetadata(registries());
        var root=data.getCompound(ROOT);
        root.putLong("storage",32);root.putInt("mode",8);root.putBoolean("stopped",true);
        root.putLong("total_emitted",16);root.putInt("overload_strikes",3);
        var restored=load(10031,Direction.DOWN,data);
        assertEquals(32,restored.storageEnergy());assertEquals(16,restored.totalEmittedUnits());
        var saved=restored.saveWithFullMetadata(registries()).getCompound(ROOT);
        assertEquals(8,saved.getInt("mode"));assertTrue(saved.getBoolean("stopped"));assertEquals(3,saved.getInt("overload_strikes"));
        restored.setMachineOn(true);assertFalse(restored.saveWithFullMetadata(registries()).getCompound(ROOT).getBoolean("stopped"));
        var foreign=load(10032,Direction.DOWN,data);
        assertEquals(0,foreign.storageEnergy());assertEquals(0,foreign.totalEmittedUnits());
        var invalid=data.copy();invalid.getCompound(ROOT).putString("storage","not a number");
        assertEquals(0,load(10031,Direction.DOWN,invalid).storageEnergy());
    }

    @Test void oldGenericIdentityAndInputFamilyPreserveOnlyRealBufferAndCovers(){
        var fixture=host(10031,Direction.DOWN);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        fixture.attachments().install(AttachmentSide.DOWN,shutter);
        for(var type:new EnergyTypeId[]{StarterEnergyTypes.ELECTRICITY,MU}){
            var tag=new CompoundTag();tag.putString("id","gt6modern:machine_energy_converter");
            tag.putInt("x",0);tag.putInt("y",0);tag.putInt("z",0);
            var payload=new CompoundTag();payload.putInt("schema_version",1);
            payload.putString("machine_id","gt6modern:machine/energy_converter/10031");
            payload.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,type,32,1)));
            payload.put("covers",fixture.attachments().savePersistent());tag.put(OLD,payload);
            var restored=load(10031,Direction.DOWN,tag);
            boolean valid=type.equals(StarterEnergyTypes.ELECTRICITY);
            assertEquals(valid?32:0,restored.storageEnergy());
            assertEquals(0,restored.totalEmittedUnits());
            assertEquals(!valid,restored.emitsEnergyTo(MU,Direction.DOWN));
            assertTrue(restored.emitsEnergyTo(MU,Direction.UP));
            // The existing converter rejects an invalid generic energy payload as a unit:
            // only the valid matching EU identity may commit its separately validated cover.
            if(valid)assertEquals(shutter,restored.attachments().attachment(AttachmentSide.DOWN).orElseThrow());
            else assertTrue(restored.attachments().attachment(AttachmentSide.DOWN).isEmpty());
            var wrong=load(10032,Direction.DOWN,tag);
            assertEquals(0,wrong.storageEnergy());assertTrue(wrong.attachments().attachment(AttachmentSide.DOWN).isEmpty());
        }
    }

    private static BlockState state(int id,Direction facing){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        assertInstanceOf(EnergyConverterBlock.class,block);
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing){
        var state=state(id,facing);
        return (EnergyConverterBlockEntity)((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state);
    }
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),tag,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}

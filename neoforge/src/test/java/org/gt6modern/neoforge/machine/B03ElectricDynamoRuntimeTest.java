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

class B03ElectricDynamoRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final String OLD="gt6modern_machine";

    @Test void exactFiveRearOnlyRotationsAndExistingCoverGate(){
        long[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++)for(var facing:Direction.values()){
            var host=host(10111+i,facing);var rear=facing.getOpposite();
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),host.getType());
            assertEquals(inputs[i],host.inputRecommended());assertEquals(2*inputs[i],host.storageCapacity());
            for(var side:Direction.values()){
                assertEquals(side==facing,host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                assertFalse(host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
                var port=host.nativeEnergyHandler(side);
                if(side!=rear) assertNull(port);
                else {
                    assertNotNull(port);assertTrue(port.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION));
                    assertFalse(port.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY));
                }
            }
            assertNull(host.nativeEnergyHandler(null));assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,null));
            var held=host.nativeEnergyHandler(rear);
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            host.attachments().install(host.attachmentSide(facing),shutter);
            assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,facing));assertNotNull(host.nativeEnergyHandler(rear));
            host.attachments().remove(host.attachmentSide(facing));
            host.attachments().install(host.attachmentSide(rear),shutter);assertNull(host.nativeEnergyHandler(rear));
            // Detached fixture cannot pay. Real held-handle rotation/cover/stop tests run in native GameTest.
            assertEquals(0,held.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,-inputs[i],1),false).acceptedPackets());
            host.attachments().remove(host.attachmentSide(rear));
            host.setBlockState(host.getBlockState().setValue(BlockStateProperties.FACING,rear));
            assertNull(host.nativeEnergyHandler(rear));assertEquals(0,host.storageEnergy());
            assertNotNull(host.nativeEnergyHandler(facing));
        }
    }

    @Test void exactSourceRatesModeAndSingleWasteDebitUnchanged(){
        long[] inputs={32,128,512,2048,8192},outputs={22,88,352,1408,5632};
        for(int i=0;i<inputs.length;i++){
            long in=inputs[i],out=outputs[i];var logic=new EnergyConverterLogic(in,out,out/2,out*2,1,false,true);
            var rated=logic.convert(in,0,10);assertTrue(rated.canEmit());assertEquals(out,rated.outputUnits());assertEquals(0,rated.storageEnergy());
            var maximum=logic.convert(in*2,0,10);assertTrue(maximum.canEmit());assertEquals(out*2,maximum.outputUnits());assertEquals(0,maximum.storageEnergy());
            var mode=logic.convert(in*2,8,10);assertEquals(out,mode.outputUnits());assertEquals(in,mode.storageEnergy());
            var second=logic.convert(mode.storageEnergy(),8,11);assertEquals(out,second.outputUnits());assertEquals(0,second.storageEnergy());
            var insufficient=logic.convert(1,0,12);assertFalse(insufficient.canEmit());assertEquals(0,insufficient.outputUnits());assertEquals(0,insufficient.storageEnergy());
            for(long sign:new long[]{-1,1}){
                var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,sign*out,1);
                assertEquals(sign*out,packet.signedSize());assertEquals(1,packet.packetCount());assertEquals(out,packet.totalAbsoluteUnits());
            }
        }
    }

    @Test void existingTypedAndVersionlessSnapshotsKeepPaidStateNotTransientSign(){
        var original=host(10111,Direction.UP);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.DOWN,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        original.attachments().install(AttachmentSide.DOWN,shutter);
        var saved=original.saveWithFullMetadata(registries());var raw=saved.getCompound(ROOT);
        assertEquals(7,raw.getAllKeys().size()); // schema, identity and five existing numeric/control fields.
        raw.putLong("storage",32);raw.putInt("mode",8);raw.putBoolean("stopped",true);
        raw.putLong("total_emitted",44);raw.putInt("overload_strikes",3);
        assertFalse(raw.contains("dynamo_negative_input"));
        var restored=load(10111,Direction.UP,saved);assertEquals(raw,save(restored));
        assertEquals(32,restored.storageEnergy());assertEquals(44,restored.totalEmittedUnits());
        assertEquals(shutter,restored.attachments().attachment(AttachmentSide.DOWN).orElseThrow());assertNull(restored.nativeEnergyHandler(Direction.DOWN));
        restored.setMachineOn(true);assertFalse(save(restored).getBoolean("stopped"));
        var v0=saved.copy();var v0Fields=v0.getCompound(ROOT);v0Fields.remove("schema_version");v0Fields.remove("machine_id");
        var migrated=load(10111,Direction.UP,v0);
        assertEquals(32,migrated.storageEnergy());assertEquals(44,migrated.totalEmittedUnits());assertEquals(8,save(migrated).getInt("mode"));
        assertFalse(save(migrated).contains("dynamo_negative_input"));
        var foreign=load(10112,Direction.UP,saved);assertEquals(0,foreign.storageEnergy());assertEquals(0,foreign.totalEmittedUnits());
        assertTrue(foreign.attachments().attachment(AttachmentSide.DOWN).isEmpty());
        var invalid=saved.copy();invalid.getCompound(ROOT).putString("storage","invalid");
        var rejected=load(10111,Direction.UP,invalid);assertEquals(0,rejected.storageEnergy());assertEquals(0,rejected.totalEmittedUnits());
        assertTrue(rejected.attachments().attachment(AttachmentSide.DOWN).isEmpty());
    }

    @Test void legacyRuIdentityPreservesPaidBufferAndExistingAdjacentProjections(){
        var fixture=host(10111,Direction.UP);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.DOWN,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        fixture.attachments().install(AttachmentSide.DOWN,shutter);
        for(var type:new EnergyTypeId[]{StarterEnergyTypes.KINETIC_ROTATION,StarterEnergyTypes.ELECTRICITY}){
            var tag=new CompoundTag();tag.putString("id","gt6modern:machine_energy_converter");tag.putInt("x",0);tag.putInt("y",0);tag.putInt("z",0);
            var payload=new CompoundTag();payload.putInt("schema_version",1);payload.putString("machine_id","gt6modern:machine/energy_converter/10111");
            payload.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,type,32,-1)));
            payload.put("covers",fixture.attachments().savePersistent());tag.put(OLD,payload);
            var legacy=load(10111,Direction.UP,tag);boolean valid=type.equals(StarterEnergyTypes.KINETIC_ROTATION);
            assertEquals(valid?32:0,legacy.storageEnergy());assertEquals(0,legacy.totalEmittedUnits());
            assertFalse(save(legacy).contains("dynamo_negative_input"));
            if(valid)assertEquals(shutter,legacy.attachments().attachment(AttachmentSide.DOWN).orElseThrow());
            else assertTrue(legacy.attachments().attachment(AttachmentSide.DOWN).isEmpty());
        }
        var engine=host(10011,Direction.DOWN);assertNotNull(engine.nativeEnergyHandler(Direction.UP));assertNull(engine.nativeEnergyHandler(Direction.NORTH));
        assertTrue(engine.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,Direction.DOWN));
        var cooler=host(10161,Direction.DOWN);assertNull(cooler.nativeEnergyHandler(Direction.UP));assertNotNull(cooler.nativeEnergyHandler(Direction.NORTH));
        assertTrue(cooler.emitsEnergyTo(StarterEnergyTypes.CRYO,Direction.DOWN));assertTrue(cooler.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.UP));
        var magnet=host(10031,Direction.DOWN);var mu=EnergyTypeId.gt6Modern("mu");
        assertTrue(magnet.emitsEnergyTo(mu,Direction.DOWN));assertTrue(magnet.emitsEnergyTo(mu,Direction.UP));
        var motor=host(10021,Direction.DOWN);assertNotNull(motor.nativeEnergyHandler(Direction.NORTH));assertNotNull(motor.nativeEnergyHandler(Direction.UP));
        assertTrue(motor.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,Direction.DOWN));
    }

    private static BlockState state(int id,Direction facing){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing){var state=state(id,facing);
        return (EnergyConverterBlockEntity)((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state);}
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),tag,registries()));}
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag save(EnergyConverterBlockEntity host){return host.saveWithoutMetadata(registries()).getCompound(ROOT);}
}

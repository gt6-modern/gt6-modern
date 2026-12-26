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

class B03ThermoelectricCoolerRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final String OLD="gt6modern_machine";

    @Test void exactFiveCoolersProjectSeparateThermalFamiliesAndLateralEuAcrossSixFacings() {
        long[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++)for(var facing:Direction.values()){
            var host=host(10161+i,facing);var rear=facing.getOpposite();
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),host.getType());
            assertEquals(inputs[i],host.inputRecommended());assertEquals(2*inputs[i],host.storageCapacity());
            for(var side:Direction.values()){
                assertEquals(side==facing,host.emitsEnergyTo(StarterEnergyTypes.CRYO,side));
                assertEquals(side==rear,host.emitsEnergyTo(StarterEnergyTypes.HEAT,side));
                assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                var port=host.nativeEnergyHandler(side);
                if(side.getAxis()==facing.getAxis())assertNull(port);
                else {
                    assertNotNull(port);assertTrue(port.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY));
                    assertFalse(port.acceptsEnergyType(StarterEnergyTypes.HEAT));assertFalse(port.acceptsEnergyType(StarterEnergyTypes.CRYO));
                }
            }
            assertNull(host.nativeEnergyHandler(null));assertFalse(host.emitsEnergyTo(StarterEnergyTypes.CRYO,null));
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            host.attachments().install(host.attachmentSide(facing),shutter);
            assertFalse(host.emitsEnergyTo(StarterEnergyTypes.CRYO,facing));assertTrue(host.emitsEnergyTo(StarterEnergyTypes.HEAT,rear));
            host.attachments().remove(host.attachmentSide(facing));
            host.attachments().install(host.attachmentSide(rear),shutter);
            assertTrue(host.emitsEnergyTo(StarterEnergyTypes.CRYO,facing));assertFalse(host.emitsEnergyTo(StarterEnergyTypes.HEAT,rear));
            var lateral=Direction.values()[0];if(lateral.getAxis()==facing.getAxis())lateral=Direction.NORTH;
            if(lateral.getAxis()==facing.getAxis())lateral=Direction.EAST;
            var held=host.nativeEnergyHandler(lateral);assertNotNull(held);
            host.attachments().install(host.attachmentSide(lateral),shutter);assertNull(host.nativeEnergyHandler(lateral));
            // Detached unit host has no actual server intake. The named native case tests
            // the held handler with a real level, live facing and actual cover changes.
            assertEquals(0,held.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,inputs[i],1),false).acceptedPackets());
            host.attachments().remove(host.attachmentSide(lateral));
            host.setBlockState(host.getBlockState().setValue(BlockStateProperties.FACING,lateral));
            assertNull(host.nativeEnergyHandler(lateral));assertEquals(0,host.storageEnergy());
        }
    }

    @Test void existingSourceCapAndOneWastePassSupplyTwoPositiveCountedThermalPackets(){
        for(long input:new long[]{32,128,512,2048,8192}){
            long out=input/4;var logic=new EnergyConverterLogic(input,out,out/2,out*2,1,false,true);
            var rated=logic.convert(input,0,10);
            assertTrue(rated.canEmit());assertEquals(out,rated.outputUnits());assertEquals(0,rated.storageEnergy());
            var max=logic.convert(2*input,0,10);assertEquals(2*out,max.outputUnits());assertEquals(0,max.storageEnergy());
            var capped=logic.convert(2*input,8,10);assertEquals(out,capped.outputUnits());assertEquals(input,capped.storageEnergy());
            var next=logic.convert(capped.storageEnergy(),8,11);assertEquals(out,next.outputUnits());assertEquals(0,next.storageEnergy());
            var small=logic.convert(input/4,0,12);assertFalse(small.canEmit());assertEquals(0,small.outputUnits());assertEquals(0,small.storageEnergy());
            for(var type:new EnergyTypeId[]{StarterEnergyTypes.CRYO,StarterEnergyTypes.HEAT}){
                var packet=new EnergyPacket(type,1,rated.outputUnits());assertEquals(1,packet.signedSize());
                assertEquals(out,packet.packetCount());assertEquals(out,packet.totalAbsoluteUnits());
            }
        }
    }

    @Test void sameIdentityExistingTypedAndLegacyBufferPreserveCoverAndHistoricalCounter(){
        var original=host(10161,Direction.EAST);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        original.attachments().install(AttachmentSide.WEST,shutter);
        var saved=original.saveWithFullMetadata(registries());var raw=saved.getCompound(ROOT);
        raw.putLong("storage",32);raw.putInt("mode",8);raw.putBoolean("stopped",true);
        raw.putInt("overload_strikes",3);raw.putLong("total_emitted",271);
        var restored=load(10161,Direction.EAST,saved);assertEquals(raw,save(restored));
        assertEquals(32,restored.storageEnergy());assertEquals(271,restored.totalEmittedUnits());
        assertEquals(shutter,restored.attachments().attachment(AttachmentSide.WEST).orElseThrow());
        assertTrue(restored.emitsEnergyTo(StarterEnergyTypes.CRYO,Direction.EAST));
        assertFalse(restored.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.WEST));
        restored.setMachineOn(true);assertFalse(save(restored).getBoolean("stopped"));
        var foreign=load(10162,Direction.EAST,saved);assertEquals(0,foreign.storageEnergy());
        assertEquals(0,foreign.totalEmittedUnits());assertTrue(foreign.attachments().attachment(AttachmentSide.WEST).isEmpty());
        var invalid=saved.copy();invalid.getCompound(ROOT).putString("storage","invalid");
        var rejected=load(10161,Direction.EAST,invalid);assertEquals(0,rejected.storageEnergy());
        assertEquals(0,rejected.totalEmittedUnits());assertTrue(rejected.attachments().attachment(AttachmentSide.WEST).isEmpty());
        for(var type:new EnergyTypeId[]{StarterEnergyTypes.ELECTRICITY,StarterEnergyTypes.CRYO}){
            var tag=new CompoundTag();tag.putString("id","gt6modern:machine_energy_converter");tag.putInt("x",0);tag.putInt("y",0);tag.putInt("z",0);
            var payload=new CompoundTag();payload.putInt("schema_version",1);payload.putString("machine_id","gt6modern:machine/energy_converter/10161");
            payload.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,type,32,1)));
            payload.put("covers",original.attachments().savePersistent());tag.put(OLD,payload);
            var legacy=load(10161,Direction.EAST,tag);boolean valid=type.equals(StarterEnergyTypes.ELECTRICITY);
            assertEquals(valid?32:0,legacy.storageEnergy());assertEquals(0,legacy.totalEmittedUnits());
            if(valid)assertEquals(shutter,legacy.attachments().attachment(AttachmentSide.WEST).orElseThrow());
            else assertTrue(legacy.attachments().attachment(AttachmentSide.WEST).isEmpty());
        }
    }

    @Test void adjacentConverterProjectionRemainsUnchanged(){
        for(int id:new int[]{10001,10021,10031,10040}) {
            var other=host(id,Direction.DOWN);
            assertNotNull(other.nativeEnergyHandler(Direction.UP));assertNotNull(other.nativeEnergyHandler(Direction.NORTH));
            assertFalse(other.emitsEnergyTo(StarterEnergyTypes.CRYO,Direction.DOWN));
        }
        var heater=host(10001,Direction.DOWN);
        assertTrue(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.DOWN));assertFalse(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.UP));
        var engine=host(10011,Direction.DOWN);
        assertNotNull(engine.nativeEnergyHandler(Direction.UP));assertNull(engine.nativeEnergyHandler(Direction.NORTH));
        assertTrue(engine.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,Direction.DOWN));
        var magnet=host(10031,Direction.DOWN);var mu=EnergyTypeId.gt6Modern("mu");
        assertTrue(magnet.emitsEnergyTo(mu,Direction.DOWN));assertTrue(magnet.emitsEnergyTo(mu,Direction.UP));
    }

    private static BlockState state(int id,Direction facing){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing){
        var state=state(id,facing);return (EnergyConverterBlockEntity)((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state);
    }
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),tag,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag save(EnergyConverterBlockEntity host){return host.saveWithoutMetadata(registries()).getCompound(ROOT);}
}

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
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.EnergyConverterLogic;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03ElectricLaserAbsorberRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final long[] V={32,128,512,2048,8192};

    @Test void exactFiveRegisteredRearOnlyLightFrontOnlyEuAllOrientations(){
        for(int i=0;i<V.length;i++)for(var facing:Direction.values()){
            long nominal=V[i];int id=10151+i;var host=host(id,facing);var rear=facing.getOpposite();
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),host.getType());
            assertEquals(id,((EnergyConverterBlock)host.getBlockState().getBlock()).entry().legacyId());
            assertEquals(nominal,host.inputRecommended());assertEquals(2*nominal,host.storageCapacity());
            for(var side:Direction.values()){
                assertEquals(side==facing,host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                assertFalse(host.emitsEnergyTo(StarterEnergyTypes.LIGHT,side));
                var handler=host.nativeEnergyHandler(side);
                if(side!=rear)assertNull(handler);
                else{
                    assertNotNull(handler);assertTrue(handler.acceptsEnergyType(StarterEnergyTypes.LIGHT));
                    assertFalse(handler.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY));
                    // Detached fixtures must not credit a real or simulated packet.
                    for(boolean simulate:new boolean[]{true,false}){
                        assertEquals(0,handler.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,nominal,1),simulate).acceptedPackets());
                        assertEquals(0,handler.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,nominal/2-1,1),simulate).acceptedPackets());
                        assertEquals(0,handler.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,nominal,1),simulate).acceptedPackets());
                        assertEquals(0,host.storageEnergy());
                    }
                }
            }
            assertNull(host.nativeEnergyHandler(null));assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,null));
            var held=host.nativeEnergyHandler(rear);
            assertNotNull(held);
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            host.attachments().install(host.attachmentSide(facing),shutter);
            assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,facing));
            assertNotNull(host.nativeEnergyHandler(rear));
            host.attachments().remove(host.attachmentSide(facing));
            host.attachments().install(host.attachmentSide(rear),shutter);
            assertNull(host.nativeEnergyHandler(rear));
            assertEquals(0,held.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,nominal,1),false).acceptedPackets());
            host.attachments().remove(host.attachmentSide(rear));
            host.setBlockState(host.getBlockState().setValue(BlockStateProperties.FACING,rear));
            assertNull(host.nativeEnergyHandler(rear));assertNotNull(host.nativeEnergyHandler(facing));
            assertEquals(0,held.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,nominal,1),true).acceptedPackets());
            assertEquals(0,held.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,nominal,1),false).acceptedPackets());
            assertEquals(0,host.storageEnergy());
        }
    }

    @Test void sourceFiveNominalRatesAndWasteConversionMathUnchanged(){
        for(long nominal:V){
            long out=nominal/2;
            var logic=new EnergyConverterLogic(nominal,out,out/2,out*2,1,false,true);
            var rated=logic.convert(nominal,0,1);
            assertTrue(rated.canEmit());assertEquals(out,rated.outputUnits());assertEquals(0,rated.storageEnergy());
            var maximum=logic.convert(nominal*2,0,2);
            assertTrue(maximum.canEmit());assertEquals(out*2,maximum.outputUnits());assertEquals(0,maximum.storageEnergy());
            var empty=logic.convert(0,0,3);assertFalse(empty.canEmit());assertEquals(0,empty.outputUnits());
        }
    }

    @Test void validTypedFixtureKeepsExistingPaidStorageHistoryAndStoppedState(){
        for(int i=0;i<V.length;i++){
            int id=10151+i;long nominal=V[i];var original=host(id,Direction.UP);
            var full=original.saveWithFullMetadata(registries());var data=full.getCompound(ROOT);
            // Typed valid-schema fixture, not a claim of real-world payment; separate native
            // test pays the buffer through an actual world capability and naturally consumes it.
            assertEquals("gt6modern:machine/laser_chain/"+id,data.getString("machine_id"));
            assertEquals(7,data.getAllKeys().size());
            data.putLong("storage",nominal);data.putLong("total_emitted",nominal/2);
            data.putInt("mode",3);data.putInt("overload_strikes",2);data.putBoolean("stopped",true);
            var restored=load(id,Direction.UP,full);
            assertEquals(data,save(restored));assertEquals(nominal,restored.storageEnergy());
            assertEquals(nominal/2,restored.totalEmittedUnits());assertTrue(save(restored).getBoolean("stopped"));
            restored.setMachineOn(true);assertFalse(save(restored).getBoolean("stopped"));
            assertEquals(nominal,restored.storageEnergy());assertEquals(nominal/2,restored.totalEmittedUnits());
        }
    }

    private static BlockState state(int id,Direction facing){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/laser_chain/"+id)).get();
        assertInstanceOf(EnergyConverterBlock.class,block);
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing){
        var state=state(id,facing);
        return assertInstanceOf(EnergyConverterBlockEntity.class,((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state));
    }
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag nbt){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),nbt,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag save(EnergyConverterBlockEntity host){return host.saveWithoutMetadata(registries()).getCompound(ROOT);}
}

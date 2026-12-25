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
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03ElectricEngineRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final String[] ENGINE_KEYS={"engine_source_state","engine_piston","engine_active","engine_emitting"};

    @Test void fiveExactEngineIdentitiesRearOnlyAndFrontOnlyAcrossAllAxes() {
        long[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++)for(var facing:Direction.values()) {
            var host=host(10011+i,facing);var rear=facing.getOpposite();
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),host.getType());
            assertEquals(inputs[i],host.inputRecommended());assertEquals(inputs[i]*2,host.storageCapacity());
            for(var side:Direction.values()) {
                assertEquals(side==facing,host.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,side));
                assertFalse(host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                if(side==rear) {
                    var port=assertDoesNotThrow(()->host.nativeEnergyHandler(side));
                    assertNotNull(port);assertTrue(port.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY));
                    assertFalse(port.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH));
                    // This detached unit fixture has no real world intake; world debit is tested in GameTests.
                    assertEquals(0,port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,inputs[i],1),true).acceptedPackets());
                    assertEquals(0,host.storageEnergy());
                } else assertNull(host.nativeEnergyHandler(side));
            }
            assertNull(host.nativeEnergyHandler(null));
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            host.attachments().install(host.attachmentSide(facing),shutter);
            assertFalse(host.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,facing));
            host.attachments().install(host.attachmentSide(rear),shutter);
            assertNull(host.nativeEnergyHandler(rear));
        }
        for(int id:new int[]{10001,10021,10031,10040}) {
            var other=host(id,Direction.DOWN);
            assertNotNull(other.nativeEnergyHandler(Direction.NORTH));
            assertNotNull(other.nativeEnergyHandler(Direction.UP));
            for(var field:ENGINE_KEYS)assertFalse(save(other).contains(field));
        }
        var magnet=host(10031,Direction.DOWN);var mu=EnergyTypeId.gt6Modern("mu");
        assertTrue(magnet.emitsEnergyTo(mu,Direction.DOWN));assertTrue(magnet.emitsEnergyTo(mu,Direction.UP));
        var heater=host(10001,Direction.DOWN);
        assertTrue(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.DOWN));assertFalse(heater.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.UP));
    }

    @Test void validatedSourceStateFlagsAndExistingFieldsRoundTrip() {
        var original=host(10011,Direction.DOWN);var data=original.saveWithFullMetadata(registries());var root=data.getCompound(ROOT);
        assertEquals(15,root.getInt(ENGINE_KEYS[0]));assertEquals(0,root.getInt(ENGINE_KEYS[1]));
        assertFalse(root.getBoolean(ENGINE_KEYS[2]));assertFalse(root.getBoolean(ENGINE_KEYS[3]));
        root.putLong("storage",16);root.putInt("mode",7);root.putBoolean("stopped",true);
        root.putLong("total_emitted",128);root.putInt("overload_strikes",4);
        root.putInt(ENGINE_KEYS[0],31);root.putInt(ENGINE_KEYS[1],2);root.putBoolean(ENGINE_KEYS[2],true);root.putBoolean(ENGINE_KEYS[3],true);
        var restored=load(10011,Direction.DOWN,data);assertEquals(root,save(restored));assertEquals(16,restored.storageEnergy());
        restored.setMachineOn(true);assertFalse(save(restored).getBoolean("stopped"));
        assertEquals(31,save(restored).getInt(ENGINE_KEYS[0]));assertEquals(2,save(restored).getInt(ENGINE_KEYS[1]));
    }

    @Test void oldGenericAndVersionlessPayloadKeepPaidStorageButDefaultSourceState() {
        var fixture=host(10011,Direction.DOWN);var data=fixture.saveWithFullMetadata(registries());var root=data.getCompound(ROOT);
        root.putLong("storage",16);root.putInt("mode",8);root.putLong("total_emitted",64);
        root.putBoolean("stopped",true);root.putInt("overload_strikes",3);
        for(var key:ENGINE_KEYS)root.remove(key);
        var old=load(10011,Direction.DOWN,data);assertDefaultMigrated(old);
        var versionless=data.copy();var unbound=versionless.getCompound(ROOT);
        unbound.remove("schema_version");unbound.remove("machine_id");
        unbound.putInt(ENGINE_KEYS[0],31);unbound.putInt(ENGINE_KEYS[1],3);
        unbound.putBoolean(ENGINE_KEYS[2],true);unbound.putBoolean(ENGINE_KEYS[3],true);
        assertDefaultMigrated(load(10011,Direction.DOWN,versionless));
    }

    @Test void malformedGroupedStateAndForeignIdentityFailClosedWithoutCoverCommit() {
        var fixture=host(10011,Direction.DOWN);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        fixture.attachments().install(AttachmentSide.DOWN,shutter);
        var data=fixture.saveWithFullMetadata(registries());var root=data.getCompound(ROOT);
        root.putLong("storage",32);root.putInt(ENGINE_KEYS[0],31);
        root.putInt(ENGINE_KEYS[1],3);root.putBoolean(ENGINE_KEYS[2],true);root.putBoolean(ENGINE_KEYS[3],true);
        var valid=load(10011,Direction.DOWN,data);
        assertEquals(32,valid.storageEnergy());assertFalse(valid.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,Direction.DOWN));
        var foreign=load(10012,Direction.DOWN,data);
        assertEquals(0,foreign.storageEnergy());assertTrue(foreign.attachments().attachment(AttachmentSide.DOWN).isEmpty());
        for(int i=0;i<5;i++){
            var invalid=data.copy();var bad=invalid.getCompound(ROOT);
            switch(i){
                case 0 -> bad.remove(ENGINE_KEYS[0]);
                case 1 -> bad.putInt(ENGINE_KEYS[0],32);
                case 2 -> bad.putInt(ENGINE_KEYS[1],4);
                case 3 -> bad.putString(ENGINE_KEYS[2],"true");
                case 4 -> bad.putByte(ENGINE_KEYS[3],(byte)2);
            }
            var rejected=load(10011,Direction.DOWN,invalid);
            assertEquals(0,rejected.storageEnergy());assertTrue(rejected.attachments().attachment(AttachmentSide.DOWN).isEmpty());
            valid.loadAdditional(invalid,registries());assertEquals(root,save(valid));
        }
    }

    private static void assertDefaultMigrated(EnergyConverterBlockEntity host){
        var root=save(host);assertEquals(16,host.storageEnergy());assertEquals(8,root.getInt("mode"));
        assertTrue(root.getBoolean("stopped"));assertEquals(64,host.totalEmittedUnits());assertEquals(3,root.getInt("overload_strikes"));
        assertEquals(15,root.getInt(ENGINE_KEYS[0]));assertEquals(0,root.getInt(ENGINE_KEYS[1]));
        assertFalse(root.getBoolean(ENGINE_KEYS[2]));assertFalse(root.getBoolean(ENGINE_KEYS[3]));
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
    private static CompoundTag save(EnergyConverterBlockEntity host){return host.saveWithFullMetadata(registries()).getCompound(ROOT);}
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}

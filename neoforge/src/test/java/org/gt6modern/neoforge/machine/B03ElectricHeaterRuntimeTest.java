// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class B03ElectricHeaterRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final String HISTORY="heater_activity_history";

    @Test void heaterIdentityBoundPaidHistoryPersistsAndStopsImmediately(){
        long[] expectedOutput={16,64,256,1024,4096};
        for(int i=0;i<expectedOutput.length;i++){
            var heater=host(10001+i);
            var saved=save(heater);
            assertEquals(0,saved.getCompound(ROOT).getLong(HISTORY));
            saved.getCompound(ROOT).putLong(HISTORY,5L);
            heater.loadAdditional(saved,registries());
            assertEquals(Math.min(10F,expectedOutput[i]/10F),heater.heaterContactDamage(),0.00001F);
            assertEquals(5L,save(heater).getCompound(ROOT).getLong(HISTORY));
            heater.setMachineOn(false);
            assertEquals(0F,heater.heaterContactDamage());
            var reloaded=host(10001+i);
            reloaded.loadAdditional(save(heater),registries());
            assertEquals(0F,reloaded.heaterContactDamage());
            assertEquals(5L,save(reloaded).getCompound(ROOT).getLong(HISTORY));
            reloaded.setMachineOn(true);
            assertEquals(Math.min(10F,expectedOutput[i]/10F),reloaded.heaterContactDamage(),0.00001F);
        }
    }

    @Test void oldModernAbsentHistoryMigratesColdAndMalformedOwnPayloadDoesNotCommit(){
        var heater=host(10001);
        var paid=save(heater);
        paid.getCompound(ROOT).putLong(HISTORY,Long.MIN_VALUE);
        paid.getCompound(ROOT).putLong("storage",32);
        heater.loadAdditional(paid,registries());
        assertEquals(1.6F,heater.heaterContactDamage(),0.00001F);
        assertEquals(32,heater.storageEnergy());
        var malformed=paid.copy();
        malformed.getCompound(ROOT).putString(HISTORY,"wrong type");
        malformed.getCompound(ROOT).putLong("storage",0);
        heater.loadAdditional(malformed,registries());
        assertEquals(Long.MIN_VALUE,save(heater).getCompound(ROOT).getLong(HISTORY));
        assertEquals(32,heater.storageEnergy());
        var foreign=paid.copy();
        foreign.getCompound(ROOT).putString("machine_id","gt6modern:machine/energy_converter/10002");
        foreign.getCompound(ROOT).putLong(HISTORY,0);
        heater.loadAdditional(foreign,registries());
        assertEquals(Long.MIN_VALUE,save(heater).getCompound(ROOT).getLong(HISTORY));
        var unbound=paid.copy();
        unbound.getCompound(ROOT).remove("schema_version");
        unbound.getCompound(ROOT).remove("machine_id");
        unbound.getCompound(ROOT).putLong(HISTORY,-1);
        unbound.getCompound(ROOT).putLong("storage",16);
        unbound.getCompound(ROOT).putBoolean("stopped",false);
        heater.loadAdditional(unbound,registries());
        assertEquals(0,save(heater).getCompound(ROOT).getLong(HISTORY));
        assertEquals(16,heater.storageEnergy());
        assertEquals(0F,heater.heaterContactDamage());
        unbound.getCompound(ROOT).putString(HISTORY,"unbound wrong type ignored");
        unbound.getCompound(ROOT).putLong("storage",8);
        heater.loadAdditional(unbound,registries());
        assertEquals(8,heater.storageEnergy());
        assertEquals(0,save(heater).getCompound(ROOT).getLong(HISTORY));
        var prior=paid.copy();prior.getCompound(ROOT).remove(HISTORY);
        heater.loadAdditional(prior,registries()); // old modern v1
        assertEquals(0F,heater.heaterContactDamage());
        assertEquals(0,save(heater).getCompound(ROOT).getLong(HISTORY));
        heater.loadAdditional(paid,registries());
        prior.getCompound(ROOT).remove("schema_version");
        prior.getCompound(ROOT).remove("machine_id");
        heater.loadAdditional(prior,registries()); // old modern v0
        assertEquals(0F,heater.heaterContactDamage());
        assertEquals(0,save(heater).getCompound(ROOT).getLong(HISTORY));
        heater.loadAdditional(paid,registries());
        CompoundTag old=new CompoundTag(), machine=new CompoundTag();
        machine.putInt("schema_version",1);
        machine.putString("machine_id","gt6modern:machine/energy_converter/10001");
        machine.put("energy",org.gt6modern.neoforge.energy.PacketEnergyNbt.write(
            new org.gt6modern.core.energy.PacketEnergySnapshot(1,org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,16,1)));
        old.put("gt6modern_machine",machine);
        heater.loadAdditional(old,registries());
        assertEquals(16,heater.storageEnergy());
        assertEquals(0F,heater.heaterContactDamage());
        assertEquals(0,save(heater).getCompound(ROOT).getLong(HISTORY));
    }

    @Test void nonHeaterConvertersKeepExistingPersistenceAndNeverGainHeatContact(){
        var transformer=host(10040);
        var save=save(transformer);
        assertFalse(save.getCompound(ROOT).contains(HISTORY));
        save.getCompound(ROOT).putLong(HISTORY,-1);
        transformer.loadAdditional(save,registries());
        assertFalse(save(transformer).getCompound(ROOT).contains(HISTORY));
        assertEquals(0F,transformer.heaterContactDamage());
    }
    @Test void sourceFrontCollisionRecessPreservesAllOtherFacesAndSelection(){
        var full=new net.minecraft.world.phys.AABB(0,0,0,1,1,1);
        var empty=net.minecraft.world.level.EmptyBlockGetter.INSTANCE;
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
        for(int id=10001;id<=10005;id++){
            for(var dir:net.minecraft.core.Direction.values()){
                var state=host(id).getBlockState().setValue(facing,dir);
                var expected=switch(dir){
                    case DOWN -> new net.minecraft.world.phys.AABB(0,.125,0,1,1,1);
                    case UP -> new net.minecraft.world.phys.AABB(0,0,0,1,.875,1);
                    case NORTH -> new net.minecraft.world.phys.AABB(0,0,.125,1,1,1);
                    case SOUTH -> new net.minecraft.world.phys.AABB(0,0,0,1,1,.875);
                    case WEST -> new net.minecraft.world.phys.AABB(.125,0,0,1,1,1);
                    case EAST -> new net.minecraft.world.phys.AABB(0,0,0,.875,1,1);
                };
                assertEquals(expected,state.getCollisionShape(empty,BlockPos.ZERO).bounds(),id+" "+dir);
                assertEquals(full,state.getShape(empty,BlockPos.ZERO).bounds(),id+" "+dir);
            }
        }
        for(var dir:net.minecraft.core.Direction.values()){
            var state=host(10040).getBlockState().setValue(facing,dir);
            assertEquals(full,state.getCollisionShape(empty,BlockPos.ZERO).bounds());
            assertEquals(full,state.getShape(empty,BlockPos.ZERO).bounds());
        }
    }
    private static EnergyConverterBlockEntity host(int id){
        var entry=MachineCatalog.loadDefault().getByLegacyId(id).getFirst();
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
        return (EnergyConverterBlockEntity)((EnergyConverterBlock)block).newBlockEntity(BlockPos.ZERO,block.defaultBlockState());
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag save(EnergyConverterBlockEntity be){return be.saveWithoutMetadata(registries());}
}

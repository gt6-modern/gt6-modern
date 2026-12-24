// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class B03GasBurningBoxRuntimeTest {
    @ParameterizedTest
    @ValueSource(ints={1602,1604,1652,1659})
    void identityBoundSaveAndNoGenericEnergyReceiver(int id){
        var host=machine(id);
        var runtime=host.liquidBurningBox();
        assertNotNull(runtime);assertTrue(host.supportsMachineControl());assertTrue(runtime.box.gas());
        assertNull(host.survivalSteam());
        for(var side:Direction.values())assertNull(host.nativeEnergyHandler(side));
        runtime.box.fill(new FluidVolume(FluidId.parse("gt6modern:methane"),10),false);
        runtime.box.ignite();runtime.box.tick(true);
        host.setMachineOn(false);assertFalse(runtime.box.snapshot().burning());assertEquals(0,runtime.box.snapshot().cooldown());
        host.setMachineOn(true);assertFalse(runtime.box.snapshot().burning());
        var state=runtime.box.snapshot();
        var saved=new CompoundTag();host.saveAdditional(saved,registries());
        var restored=machine(id);restored.loadAdditional(saved,registries());
        assertFalse(restored.hasUnreadableSurvivalSteamState());
        assertEquals(state,restored.liquidBurningBox().box.snapshot());
        var malformed=saved.copy();
        malformed.getCompound("gt6modern_machine").getCompound("liquid_burning_box").putLong("energy",-1);
        restored.loadAdditional(malformed,registries());
        assertTrue(restored.hasUnreadableSurvivalSteamState());
        for(var side:Direction.values()){
            assertNull(restored.nativeEnergyHandler(side));assertNull(restored.fluidHandler(side));
        }
        var retained=new CompoundTag();restored.saveAdditional(retained,registries());
        assertEquals(malformed.getCompound("gt6modern_machine"),retained.getCompound("gt6modern_machine"));
        assertEquals(state,restored.liquidBurningBox().box.snapshot());
        restored.loadAdditional(saved,registries());assertFalse(restored.hasUnreadableSurvivalSteamState());
        assertEquals(state,restored.liquidBurningBox().box.snapshot());
    }
    private static MachineBlockEntity machine(int id){
        return new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),
            MachineCatalog.loadDefault().getByLegacyId(id).getFirst());
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}

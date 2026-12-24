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
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class B03FluidBedBurningBoxRuntimeTest {
    @ParameterizedTest
    @ValueSource(ints={9002,9004,9052,9059})
    void identityBoundSaveRetainsFuelCalciteHeatAndAsh(int id){
        var host=machine(id);
        var runtime=host.fluidBedBurningBox();
        assertNotNull(runtime);assertNull(host.liquidBurningBox());assertNull(host.survivalSteam());
        for(var side:Direction.values())assertNull(host.nativeEnergyHandler(side));
        runtime.box.insert(NamespacedId.parse("gt6modern:charcoal"),"dust",2,false);
        runtime.box.fill(new FluidVolume(FluidId.parse("gt6modern:molten_calcite"),144),false);
        runtime.box.ignite();runtime.box.tick(true);
        var state=runtime.box.snapshot();
        var saved=new CompoundTag();host.saveAdditional(saved,registries());
        var restored=machine(id);restored.loadAdditional(saved,registries());
        assertFalse(restored.hasUnreadableSurvivalSteamState());
        assertEquals(state,restored.fluidBedBurningBox().box.snapshot());
        for(var key:new String[]{"heat","id","schema","pending"}) {
            var malformed=saved.copy();
            malformed.getCompound("gt6modern_machine").getCompound("fluid_bed").putString(key,"wrong type");
            restored.loadAdditional(malformed,registries());
            assertTrue(restored.hasUnreadableSurvivalSteamState());
            for(var side:Direction.values()){
                assertNull(restored.nativeEnergyHandler(side));assertNull(restored.fluidHandler(side));assertNull(restored.itemHandler(side));
            }
            var retained=new CompoundTag();restored.saveAdditional(retained,registries());
            assertEquals(malformed.getCompound("gt6modern_machine"),retained.getCompound("gt6modern_machine"));
            assertEquals(state,restored.fluidBedBurningBox().box.snapshot());
            restored.loadAdditional(saved,registries());
            assertFalse(restored.hasUnreadableSurvivalSteamState());
        }
        var wrong=saved.copy();
        wrong.getCompound("gt6modern_machine").getCompound("fluid_bed").putInt("id",id==9002?9004:9002);
        restored.loadAdditional(wrong,registries());assertTrue(restored.hasUnreadableSurvivalSteamState());
        assertEquals(state,restored.fluidBedBurningBox().box.snapshot());
    }

    @Test void sourcePetCokeAliasMapsOnlySameMaterial8390(){
        var source=NamespacedId.parse("gt6modern:pet_coke");
        var canonical=org.gt6modern.core.material.MaterialId.gt6Modern("petroleum_coke");
        var legacy=org.gt6modern.core.material.MaterialCatalog.loadDefault().get(canonical).orElseThrow();
        assertEquals("8390",legacy.legacyId());
        assertEquals("MT.PetCoke",legacy.legacySymbol());
        assertEquals(canonical,FluidBedBurningBoxRuntime.catalogMaterial(source));
        assertEquals(canonical,FluidBedBurningBoxRuntime.catalogMaterial(canonical.value()));
        assertNotEquals(canonical,FluidBedBurningBoxRuntime.catalogMaterial(NamespacedId.parse("gt6modern:coal_coke")));
        assertNotEquals(canonical,FluidBedBurningBoxRuntime.catalogMaterial(NamespacedId.parse("other:pet_coke")));
        var catalog=org.gt6modern.core.content.CompleteContentCatalog.loadDefault();
        for(var row:org.gt6modern.core.fuel.StarterFuelMaps.FLUID_BED.entries()){
            var form=org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(row.inputForm());
            assertTrue(catalog.supports(FluidBedBurningBoxRuntime.catalogMaterial(row.inputMaterial()),form));
        }
    }
    @Test void priorGenericEnergyCannotBecomePaidHeat(){
        var host=machine(9002);
        var saved=new CompoundTag();host.saveAdditional(saved,registries());
        var old=saved.getCompound("gt6modern_machine");
        old.remove("fluid_bed");
        old.put("energy",org.gt6modern.neoforge.energy.PacketEnergyNbt.write(
            new org.gt6modern.core.energy.PacketEnergySnapshot(1,org.gt6modern.core.energy.StarterEnergyTypes.HEAT,0,0)));
        var restored=machine(9002);
        restored.loadAdditional(saved,registries());
        assertFalse(restored.hasUnreadableSurvivalSteamState());
        assertEquals(0,restored.fluidBedBurningBox().box.snapshot().heat());
        assertFalse(restored.fluidBedBurningBox().box.snapshot().burning());
        old.put("energy",org.gt6modern.neoforge.energy.PacketEnergyNbt.write(
            new org.gt6modern.core.energy.PacketEnergySnapshot(1,org.gt6modern.core.energy.StarterEnergyTypes.HEAT,96,1)));
        restored.loadAdditional(saved,registries());
        assertTrue(restored.hasUnreadableSurvivalSteamState());
        assertEquals(0,restored.fluidBedBurningBox().box.snapshot().heat());
    }

    private static MachineBlockEntity machine(int id){
        return new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),
            MachineCatalog.loadDefault().getByLegacyId(id).getFirst());
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}

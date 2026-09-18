// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.*;
import org.gt6modern.core.machine.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.junit.jupiter.api.Test;

class MachineDrivenProcessingRuntimeTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final RecipeId ID=RecipeId.gt6Modern("f08/machine_driven_fixture");

    @Test void actualRuAndEuMixersExecuteTheSameRegistrationUsingTheirOwnHardwareEnergy() {
        // Source machine identities1392/1504; items isolate this consumer contract, not a domain recipe.
        var index=index();
        for(int machineId:List.of(20181,20351)) {
            var runtime=runtime(machineId);
            runtime.inventory().setStackInSlot(0,new ItemStack(Items.STICK));
            assertEquals(ProcessingTickEvent.PAUSED,runtime.tick(index,REGISTRIES).event());
            assertEquals(ID,runtime.state().selectedRecipeId().orElseThrow());
            var own=runtime.config().acceptedEnergyType();
            assertEquals(1,runtime.nativeEnergyHandler().receive(new EnergyPacket(own,32,1),false).acceptedPackets());
            assertEquals(ProcessingTickEvent.PROGRESSED,runtime.tick(index,REGISTRIES).event());
            assertEquals(16,runtime.energyBuffer().storedUnits());
            assertEquals(1,runtime.state().progressTicks());
        }
    }

    @Test void wrongHardwareFamilyAndUndersizedPacketsCannotFundEitherMixer() {
        for(int machineId:List.of(20181,20351)) {
            var runtime=runtime(machineId);
            var own=runtime.config().acceptedEnergyType();
            var wrong=own.equals(StarterEnergyTypes.ELECTRICITY)?StarterEnergyTypes.KINETIC_ROTATION:StarterEnergyTypes.ELECTRICITY;
            assertEquals(0,runtime.nativeEnergyHandler().receive(new EnergyPacket(wrong,32,1),false).acceptedPackets());
            assertEquals(0,runtime.nativeEnergyHandler().receive(new EnergyPacket(own,1,1),false).acceptedPackets());
            assertEquals(0,runtime.energyBuffer().storedUnits());
        }
    }
    private static BasicProcessingMachineRuntime runtime(int id) {
        return new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(id).getFirst(),()->{});
    }
    private static UniversalRecipeIndex index() {
        var output=new ItemStackRecipeAdapter().toRecipeInput(new ItemStack(Items.PAPER),REGISTRIES).orElseThrow();
        return new UniversalRecipeIndex(List.of(new UniversalProcessingRecipe(ID,RecipeMapId.gt6Modern("mixer"),
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:stick"),Map.of()),1)),
            List.of(output),List.of(10000),List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION,16),0,RecipeFlags.LEGACY_DEFAULTS)));
    }
}

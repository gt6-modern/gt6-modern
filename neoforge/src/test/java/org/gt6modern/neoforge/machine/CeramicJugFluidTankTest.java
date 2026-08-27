// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.CeramicJugState;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class CeramicJugFluidTankTest {
    @Test void componentIdentityAndSimulationCannotDriftIntoExecution() {
        AtomicInteger changes = new AtomicInteger();
        CeramicJugFluidTank tank = tank(changes);
        FluidStack named = new FluidStack(Fluids.WATER, 1_500);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("preserve me"));
        assertEquals(1_500, tank.fill(named, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(1_500, tank.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        FluidStack ordinary = new FluidStack(Fluids.WATER, 500);
        assertEquals(0, tank.fill(ordinary, IFluidHandler.FluidAction.SIMULATE));
        assertEquals(0, tank.fill(ordinary, IFluidHandler.FluidAction.EXECUTE));
        FluidStack contents = tank.getFluidInTank(0);
        assertEquals(1_500, contents.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(named, contents));
        assertTrue(tank.drain(ordinary, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(1_500, tank.getFluidInTank(0).getAmount());
    }

    @Test void overflowWrongPhaseAndTemperatureAreRejectedBeforeMutation() {
        CeramicJugFluidTank tank = tank(new AtomicInteger());
        assertEquals(2_000, tank.fill(new FluidStack(Fluids.WATER, 2_500), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(2_000, tank.getFluidInTank(0).getAmount());
    }

    @Test void registeredCatalogClassifierCoversEveryProofAndTemperatureRejection() {
        assertEquals(250, freshCatalogFill("distilled_water"));
        assertEquals(0, freshCatalogFill("nitrogen"), "GAS must be rejected");
        assertEquals(0, freshCatalogFill("heliumplasma"), "PLASMA must be rejected");
        assertEquals(0, freshCatalogFill("sulfuric_acid"), "acid LIQUID must be rejected");
        assertEquals(0, freshCatalogFill("cryotheum"), "magic LIQUID must be rejected");
        assertEquals(0, freshCatalogFill("hotheavywater"), "power LIQUID must be rejected");
        assertEquals(0, freshCatalogFill("molten_alumina"), ">2000 K LIQUID must be rejected");
    }

    @Test void persistenceAndPortableHandlersPreserveFullComponentsAndReloadSharedState() {
        FluidStack named = new FluidStack(Fluids.WATER, 2_000);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("preserve exactly"));
        CeramicJugFluidTank persisted = new CeramicJugFluidTank(
            new CeramicJugState(), () -> { }, CeramicJugFluidPolicy::classify
        );
        assertEquals(2_000, persisted.fill(named, IFluidHandler.FluidAction.EXECUTE));
        CompoundTag saved = persisted.save(registries());
        CeramicJugFluidTank restored = new CeramicJugFluidTank(
            new CeramicJugState(), () -> { }, CeramicJugFluidPolicy::classify
        );
        restored.load(saved, registries());
        assertTrue(FluidStack.isSameFluidSameComponents(named, restored.getFluidInTank(0)));
        assertEquals(2_000, restored.getFluidInTank(0).getAmount());
        CompoundTag future = saved.copy();
        future.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> restored.load(future, registries()));
        assertEquals(2_000, restored.getFluidInTank(0).getAmount());

        ItemStack item = new ItemStack(Items.BOWL);
        CeramicJugItemFluidHandler stale = new CeramicJugItemFluidHandler(item);
        CeramicJugItemFluidHandler writer = new CeramicJugItemFluidHandler(item);
        assertEquals(2_000, writer.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertTrue(CeramicJugItemFluidHandler.isValidPlacementState(item));
        assertEquals(0, stale.fill(
            new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE
        ));
        assertTrue(FluidStack.isSameFluidSameComponents(named, stale.getFluidInTank(0)));
        assertEquals(2_000, stale.drain(named, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertTrue(writer.getFluidInTank(0).isEmpty());
        assertNull(item.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()));

        ItemStack duplicated = item.copy();
        duplicated.set(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
            net.neoforged.neoforge.fluids.SimpleFluidContent.copyOf(named)
        );
        duplicated.set(DataComponents.MAX_STACK_SIZE, 1);
        duplicated.setCount(2);
        assertFalse(CeramicJugItemFluidHandler.isValidPlacementState(duplicated));
        duplicated.setCount(1);
        duplicated.remove(DataComponents.MAX_STACK_SIZE);
        assertFalse(CeramicJugItemFluidHandler.isValidPlacementState(duplicated));
    }

    private static CeramicJugFluidTank tank(AtomicInteger changes) {
        return new CeramicJugFluidTank(new CeramicJugState(), changes::incrementAndGet, stack -> {
            if (stack.getFluid() == Fluids.LAVA) return Optional.of(new CeramicJugFluid(
                FluidId.parse("minecraft:lava"), stack.getAmount(), CeramicJugFluid.Phase.GAS,
                false, false, false, false, 2_001, "lava"));
            if (stack.getFluid() != Fluids.WATER) return Optional.empty();
            return Optional.of(new CeramicJugFluid(
                FluidId.parse(ResourceLocation.parse("minecraft:water").toString()), stack.getAmount(),
                CeramicJugFluid.Phase.LIQUID, false, false, false, false, 300,
                Integer.toUnsignedString(FluidStack.hashFluidAndComponents(stack))));
        });
    }

    private static int freshCatalogFill(String path) {
        CeramicJugFluidTank tank = new CeramicJugFluidTank(
            new CeramicJugState(), () -> { }, CeramicJugFluidPolicy::classify
        );
        return tank.fill(new FluidStack(
            Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), 250
        ), IFluidHandler.FluidAction.EXECUTE);
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}

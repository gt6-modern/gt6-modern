// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class BronzeDrumFluidTankTest {
    @Test void hasOne64kTankAndSimulationOrComponentMismatchCannotMutateIt() {
        AtomicInteger changed = new AtomicInteger();
        BronzeDrumFluidTank tank = new BronzeDrumFluidTank(new BronzeDrumState(), changed::incrementAndGet);
        FluidStack water = new FluidStack(Fluids.WATER, 64_100);
        assertEquals(64_000, tank.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(64_000, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changed.get());
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(64_000, tank.getFluidInTank(0).getAmount());
    }

    @Test void realCatalogPolicyComponentsPersistenceAndOvercapacityFailClosed() {
        BronzeDrumFluidTank tank = new BronzeDrumFluidTank(new BronzeDrumState(), () -> { });
        FluidStack namedGas = fluid("nitrogen", 1_000);
        namedGas.set(DataComponents.CUSTOM_NAME, Component.literal("component identity"));
        assertEquals(1_000, tank.fill(namedGas, IFluidHandler.FluidAction.EXECUTE));
        assertTrue(FluidStack.isSameFluidSameComponents(namedGas, tank.getFluidInTank(0)));
        assertRejectedOnFreshEmptyTank("steam");
        assertRejectedOnFreshEmptyTank("heliumplasma");
        assertRejectedOnFreshEmptyTank("hydrochloric_acid");
        assertRejectedOnFreshEmptyTank("cryotheum");

        CompoundTag saved = tank.save(registries());
        BronzeDrumFluidTank restored = new BronzeDrumFluidTank(new BronzeDrumState(), () -> { });
        restored.load(saved, registries());
        assertTrue(FluidStack.isSameFluidSameComponents(namedGas, restored.getFluidInTank(0)));

        CompoundTag future = saved.copy();
        future.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> restored.load(future, registries()));
        CompoundTag oversized = saved.copy();
        FluidStack huge = namedGas.copyWithAmount(64_001);
        oversized.put("contents", huge.saveOptional(registries()));
        assertThrows(IllegalArgumentException.class, () -> restored.load(oversized, registries()));
        CompoundTag wrongContentsType = saved.copy();
        wrongContentsType.putString("contents", "not a fluid stack");
        assertThrows(IllegalArgumentException.class, () -> restored.load(wrongContentsType, registries()));
        CompoundTag disallowed = saved.copy();
        disallowed.put("contents", fluid("cryotheum", 1_000).saveOptional(registries()));
        assertThrows(IllegalArgumentException.class, () -> restored.load(disallowed, registries()));
        assertTrue(FluidStack.isSameFluidSameComponents(namedGas, restored.getFluidInTank(0)));
        assertEquals(1_000, restored.getFluidInTank(0).getAmount());
    }

    @Test void realMoltenCatalogBoundaryAcceptsSiliconAndRejectsNickel() {
        BronzeDrumFluidTank silicon = new BronzeDrumFluidTank(new BronzeDrumState(), () -> { });
        assertEquals(250, silicon.fill(fluid("molten_silicon", 250), IFluidHandler.FluidAction.EXECUTE));
        BronzeDrumFluidTank nickel = new BronzeDrumFluidTank(new BronzeDrumState(), () -> { });
        assertEquals(0, nickel.fill(fluid("molten_nickel", 250), IFluidHandler.FluidAction.EXECUTE));
    }
    @Test void invarAndStainlessKeepDistinctRealAcidPolicies() {
        BronzeDrumFluidTank invar = new BronzeDrumFluidTank(
            new BronzeDrumState(BronzeDrumDefinition.INVAR), BronzeDrumDefinition.INVAR, () -> { }
        );
        BronzeDrumFluidTank stainless = new BronzeDrumFluidTank(
            new BronzeDrumState(BronzeDrumDefinition.STAINLESS_STEEL), BronzeDrumDefinition.STAINLESS_STEEL, () -> { }
        );
        assertEquals(1_000, invar.fill(fluid("nitrogen", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, new BronzeDrumFluidTank(new BronzeDrumState(BronzeDrumDefinition.INVAR), BronzeDrumDefinition.INVAR, () -> { })
            .fill(fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1_000, stainless.fill(fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE));
    }

    private static FluidStack fluid(String path, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), amount);
    }

    private static void assertRejectedOnFreshEmptyTank(String path) {
        BronzeDrumFluidTank fresh = new BronzeDrumFluidTank(new BronzeDrumState(), () -> { });
        assertEquals(0, fresh.fill(fluid(path, 1), IFluidHandler.FluidAction.EXECUTE), path);
        assertTrue(fresh.getFluidInTank(0).isEmpty(), path + " must leave a fresh drum empty");
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}

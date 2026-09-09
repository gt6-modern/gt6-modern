// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BarometerGasCylinderBlockEntityTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test
    void realCatalogGasPolicyAndAllPhysicalFacesAreBoundToTheSteelVariant() {
        BarometerGasCylinderBlockEntity cylinder = cylinder(32055);
        assertEquals(32055, cylinder.definition().legacyId());
        assertNull(cylinder.fluidHandler(null));
        for (Direction direction : Direction.values()) assertNotNull(cylinder.fluidHandler(direction));

        IFluidHandler tank = cylinder.fluidHandler(Direction.NORTH);
        assertEquals(8_000, tank.fill(fluid("nitrogen", 9_000), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(0, tank.fill(fluid("steam", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("heliumplasma", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("aerotheum", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("dragonbreath", 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(cylinder.state().contents().isEmpty());
        assertEquals(8_000, tank.fill(fluid("nitrogen", 9_000), IFluidHandler.FluidAction.EXECUTE));
    }

    @Test
    void proofVariantsAndStrictPersistenceUseTheExactMachineIdentity() {
        BarometerGasCylinderBlockEntity magicProof = cylinder(32057);
        assertEquals(1_000, magicProof.fluidHandler(Direction.EAST).fill(
            fluid("aerotheum", 1_000), IFluidHandler.FluidAction.EXECUTE
        ));
        BarometerGasCylinderBlockEntity noAcidProof = cylinder(32078);
        assertEquals(0, noAcidProof.fluidHandler(Direction.WEST).fill(
            fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE
        ));

        BarometerGasCylinderBlockEntity tungsten = cylinder(32057);
        IFluidHandler tank = tungsten.fluidHandler(Direction.UP);
        assertEquals(1_000, tank.fill(
            fluid("hydrochloric_acid", 1_000), IFluidHandler.FluidAction.EXECUTE
        ));
        assertEquals(0, tank.fill(fluid("aerotheum", 1_000), IFluidHandler.FluidAction.EXECUTE),
            "a second fluid cannot replace existing contents");
        tungsten.state().setLimit(100);
        CompoundTag saved = new CompoundTag();
        tungsten.saveAdditional(saved, REGISTRIES);

        BarometerGasCylinderBlockEntity restored = cylinder(32057);
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(100, restored.state().limitMb());
        assertEquals(1_000, restored.fluidHandler(Direction.DOWN).getFluidInTank(0).getAmount());

        CompoundTag wrongMachine = saved.copy();
        wrongMachine.getCompound("gt6modern_barometer_gas_cylinder")
            .putString("machine_id", "gt6modern:machine/fluid_tank/32055");
        restored.loadAdditional(wrongMachine, REGISTRIES);
        assertEquals(100, restored.state().limitMb());
        assertEquals(1_000, restored.fluidHandler(Direction.DOWN).getFluidInTank(0).getAmount());
    }

    @Test
    void platformAdjustmentUsesTheCoreEightBandStateMachine() {
        BarometerGasCylinderBlockEntity cylinder = cylinder(32056);
        cylinder.state().setLimit(4_000);
        assertEquals(4_500, cylinder.adjustLimit(true, false, 15.0 / 16.0, false));
        assertEquals(4_510, cylinder.adjustLimit(true, false, 9.0 / 16.0, false));
        assertEquals(4_500, cylinder.adjustLimit(true, false, 7.0 / 16.0, false));
        assertEquals(4_500, cylinder.adjustLimit(false, false, 1.0, false));
        assertEquals(4_500, cylinder.adjustLimit(true, true, 1.0, false));
    }

    private static FluidStack fluid(String path, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + path)).get(), amount);
    }

    private static BarometerGasCylinderBlockEntity cylinder(int legacyId) {
        BarometerGasCylinderBlock block = (BarometerGasCylinderBlock)
            org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
                .filter(entry -> entry.legacyId() == legacyId)
                .findFirst()
                .map(entry -> Gt6Blocks.machineBlocks().get(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()
                    )).get())
                .orElseThrow();
        return new BarometerGasCylinderBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}

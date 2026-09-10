// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.ToolBasinBlockEntity;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldCapabilityGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void nativeCryoAcceptsSignedSmallPacketsAndSimulationDoesNotCool(GameTestHelper helper) {
        var basin = place(helper);
        var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, basin.getBlockPos(), Direction.DOWN);
        require(energy != null, "real basin CU capability missing");
        require(energy.energyType().equals(StarterEnergyTypes.CRYO), "CU capability used another energy family");
        long before = basin.temperatureKelvin();
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.CRYO, -1, 3), true).acceptedPackets() == 3
            && basin.temperatureKelvin() == before, "negative size1 CU simulation mutated heat or rejected size-irrelevant packets");
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.CRYO, -1, 3), false).acceptedPackets() == 3
            && basin.temperatureKelvin() == before - 3, "real CU did not subtract absolute size times amount");
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 20, 1), false).acceptedPackets() == 0,
            "mold accepted HU as though it were CU");
        energy.receive(new EnergyPacket(StarterEnergyTypes.CRYO, 1000, 1), false);
        require(basin.temperatureKelvin() == 1, "CU cooling crossed the one-Kelvin floor");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualMoltenBronzeFluidRequires1296MbAndNeverDrains(GameTestHelper helper) {
        var basin = place(helper);
        var fluid = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, basin.getBlockPos(), Direction.DOWN);
        require(fluid != null, "basin real fluid handler missing");
        var offered = new FluidStack(Gt6Fluids.MOLTEN_BRONZE.get(), 1296);
        require(fluid.fill(new FluidStack(Gt6Fluids.MOLTEN_BRONZE.get(), 1295), IFluidHandler.FluidAction.EXECUTE) == 0,
            "basin partially accepted an underfilled cast");
        require(fluid.fill(new FluidStack(Gt6Fluids.STEAM.get(), 10000), IFluidHandler.FluidAction.EXECUTE) == 0,
            "gas fluid was accepted for casting");
        var before = basin.thermalSnapshot();
        require(fluid.fill(offered, IFluidHandler.FluidAction.SIMULATE) == 1296 && before.equals(basin.thermalSnapshot()),
            "fluid simulation changed state or lost 9U times 144mB ratio");
        require(fluid.fill(offered, IFluidHandler.FluidAction.EXECUTE) == 1296,
            "source fluid API incorrectly inherited material top-only side gate");
        require(fluid.fill(offered, IFluidHandler.FluidAction.EXECUTE) == 0
            && fluid.drain(1296, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "occupied cast refilled or leaked through drain");
        require(basin.thermalSnapshot().content().orElseThrow().amount().units() == 5837832000L,
            "fluid cast stored something other than nine material units");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualAcidFluorideDistinguishesDirectMaterialAndLegacyFluidPaths(GameTestHelper helper) {
        var basin = place(helper); // Ceramic's explicit NBT_ACIDPROOF is false.
        var acid = MaterialCatalog.loadDefault().resolveLegacySymbol("MT.AlF3").orElseThrow().id();
        var stack = new MoltenMaterialState(acid, MaterialAmount.ofWholeFraction(9, 1));
        require(basin.fillMold(stack, 1560, Direction.UP, false) == 0, "non-acid-proof vessel accepted direct AlF3");
        var fluid = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, basin.getBlockPos(), Direction.UP);
        require(fluid != null, "basin real fluid handler missing for source acid-path distinction");
        var entry = Gt6Fluids.catalog().entries().stream().filter(e -> e.materialId().equals(acid.toString())
            && e.phase() == FluidPhase.LIQUID).findFirst().orElseThrow();
        require(entry.amountPerMaterialUnitMb() == 144, "source molten AlF3 chemical-fluid ratio fixture changed");
        require(fluid.fill(new FluidStack(Gt6Fluids.source(entry.id()).get(), 1296), IFluidHandler.FluidAction.EXECUTE) == 1296,
            "legacy fluid path incorrectly acquired direct-material acid-proof rejection");
        require(basin.thermalSnapshot().content().orElseThrow().materialId().equals(acid), "acid fluid lost actual material identity");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void itemAutomationRejectsInsertionAndNeedsStrictlyLessThanAmbientPlus50(GameTestHelper helper) {
        var basin = place(helper);
        var items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, basin.getBlockPos(), Direction.DOWN);
        require(items != null, "basin sided output handler missing");
        require(items.insertItem(0, new ItemStack(Items.IRON_INGOT), false).getCount() == 1, "mold accepted item insertion");
        require(basin.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(9, 1)),
            1360, Direction.UP, false) == 5837832000L, "bronze casting prerequisite failed");
        ToolMoldBlockEntity.serverTick(helper.getLevel(), basin.getBlockPos(), basin.getBlockState(), basin);
        var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, basin.getBlockPos(), Direction.UP);
        require(energy != null, "CU prerequisite missing");
        long boundary = ToolThermalEnvironment.ambientKelvin(helper.getLevel(), basin.getBlockPos()) + 50;
        energy.receive(new EnergyPacket(StarterEnergyTypes.CRYO, 1, basin.temperatureKelvin() - boundary), false);
        require(items.extractItem(0, 1, false).isEmpty(), "automation allowed equality at ambient plus50");
        energy.receive(new EnergyPacket(StarterEnergyTypes.CRYO, 1, 1), false);
        var before = basin.thermalSnapshot();
        require(items.extractItem(0, 1, true).getCount() == 1 && before.equals(basin.thermalSnapshot()),
            "safe-temperature simulation removed output or did not expose cast");
        require(items.extractItem(0, 1, false).getCount() == 1 && items.extractItem(0, 1, false).isEmpty(),
            "safe automation lost or duplicated final cast");
        helper.succeed();
    }
    private static ToolBasinBlockEntity place(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1755")).get().defaultBlockState());
        return (ToolBasinBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

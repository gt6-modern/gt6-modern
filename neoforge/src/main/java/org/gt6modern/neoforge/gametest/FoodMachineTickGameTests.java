// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.machine.BasicProcessingMachineRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Real server-tick regression for the F05 machine seam: a placed MachineBlockEntity must run a
 * published mixed item+fluid F05 recipe to completion through its live server tick entry.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodMachineTickGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    // Crops L160 rice mash: 1 rice + 250mB water -> 250mB ricewater, 16 EU/t for 16 ticks.
    private static final int DURATION_TICKS = 16;
    private static final int ENERGY_PER_TICK = 16;
    private static final int EXPECTED_MASH_MB = 250;

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void liveServerTickCompletesPublishedRiceMashMixedRecipe(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        var rice = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_food_12007")), 1);
        var riceInput = new ItemStackRecipeAdapter().toRecipeInput(rice, registries).orElseThrow();
        var water = new FluidVolume(FluidId.parse("minecraft:water"), 250);
        require(index.find(StarterRecipeMaps.MIXER, List.of(riceInput), List.of(water),
                StarterEnergyTypes.ELECTRICITY, 16).isPresent(),
            "published rice mash recipe missing from the production index");

        record Fixture(org.gt6modern.core.machine.MachineCatalogEntry entry, BasicProcessingConfig config) {}
        var fixture = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream()
            .map(entry -> new Fixture(entry, BasicProcessingConfig.fromCatalog(entry)))
            .filter(candidate -> candidate.config().recipeMapId().equals(StarterRecipeMaps.MIXER)
                && candidate.config().maximumInputUnits() >= ENERGY_PER_TICK)
            .findFirst()
            .orElseThrow(() -> new GameTestAssertException(
                "no placed basic-processing machine exposes the mixer map with maximumInputUnits >= "
                    + ENERGY_PER_TICK));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(fixture.entry().id().toString()));
        require(block != null, "mixer machine block is not registered: " + fixture.entry().id());
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, block.get().defaultBlockState());
        MachineBlockEntity placed = (MachineBlockEntity) helper.getBlockEntity(pos);
        BasicProcessingMachineRuntime basic = placed.basicProcessing();
        require(basic != null, "placed mixer has no basic-processing runtime");
        var energy = fixture.config().acceptedEnergyType();
        final long recommended = fixture.config().recommendedInputUnits();
        // Enough natural ticks for the chosen catalog efficiency, plus start slack.
        final int budgetTicks = (int) Math.ceilDiv(
            DURATION_TICKS * 10_000L, fixture.config().efficiencyBasisPoints()) + 8;

        // One natural server tick first: the runtime binds universal input admission during it.
        var sequence = helper.startSequence().thenIdle(1);
        sequence = sequence.thenExecute(() -> {
            var remainder = basic.inventory().inputView().insertItem(0, rice, false);
            require(remainder.isEmpty(), "mixer rejected the rice input: " + remainder);
            int filled = basic.fluids().inputView()
                .fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 250, "mixer rejected the water input: filled " + filled + "mB of 250mB");
            var reception = basic.energyBuffer()
                .receive(new EnergyPacket(energy, recommended, 1), false);
            require(reception.acceptedPackets() >= 1,
                "mixer rejected an energy packet in its accepted family");
        });
        for (int tick = 0; tick < budgetTicks; tick++) {
            sequence = sequence.thenExecute(() -> basic.energyBuffer()
                    .receive(new EnergyPacket(energy, recommended, 1), false))
                .thenIdle(1);
        }
        sequence.thenExecute(() -> {
            require(basic.inventory().getStackInSlot(0).isEmpty(),
                "live server tick never consumed the rice input item");
            require(basic.fluids().inputView().getFluidInTank(0).isEmpty(),
                "live server tick never consumed the 250mB water input");
            var produced = basic.fluids().outputView().getFluidInTank(0);
            require(!produced.isEmpty() && produced.getAmount() == EXPECTED_MASH_MB,
                "live server tick did not complete the rice mash: produced "
                    + produced.getAmount() + "mB instead of " + EXPECTED_MASH_MB + "mB");
            require(BuiltInRegistries.FLUID.getKey(produced.getFluid())
                    .equals(ResourceLocation.parse("gt6modern:ricewater")),
                "rice mash produced " + BuiltInRegistries.FLUID.getKey(produced.getFluid())
                    + " instead of gt6modern:ricewater");
        }).thenSucceed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

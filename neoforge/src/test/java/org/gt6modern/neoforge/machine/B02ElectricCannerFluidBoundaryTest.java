// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B02ElectricCannerFluidBoundaryTest {
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("canner");
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final List<Direction> FRONTS = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    @Test void fiveCatalogBasesAndFourHorizontalFacingsHaveIndependentSourceRoles() {
        long[] caps = {128000, 512000, 2048000, 8192000, 32768000};
        for (int i = 0; i < caps.length; i++) for (var front : FRONTS) {
            var host = host(20161 + i, front);
            var runtime = host.basicProcessing();
            runtime.bindCannerFluidRecipeIndex(() -> index(1000));
            var input = runtime.fluids().inputView();
            var output = runtime.fluids().outputView();
            assertEquals(caps[i], host.entry().tankCapacity());
            assertSame(input, host.fluidHandler(null), "preserve unsided input compatibility");
            for (int tank = 0; tank < input.getTanks(); tank++) assertEquals(caps[i], input.getTankCapacity(tank));
            for (int tank = 0; tank < output.getTanks(); tank++) assertEquals(Integer.MAX_VALUE, output.getTankCapacity(tank));
            for (var side : Direction.values()) {
                var actual = host.fluidHandler(side);
                if (side == Direction.UP || side == front.getClockWise()) assertSame(input, actual, front + "/" + side);
                else if (side == Direction.DOWN || side == front.getCounterClockWise()) assertSame(output, actual, front + "/" + side);
                else assertNull(actual, front + "/" + side);
            }
            var water = new FluidStack(Fluids.WATER, 1);
            assertEquals(1, host.fluidHandler(Direction.UP).fill(water, FluidAction.SIMULATE));
            assertTrue(input.getFluidInTank(0).isEmpty());
            assertEquals(1, host.fluidHandler(front.getClockWise()).fill(water, FluidAction.EXECUTE));
            assertEquals(1, input.getFluidInTank(0).getAmount());
            assertEquals(caps[i], input.getTankCapacity(0));
            assertEquals(0, host.fluidHandler(front.getCounterClockWise()).fill(water, FluidAction.EXECUTE));
            assertTrue(host.fluidHandler(Direction.UP).drain(water, FluidAction.EXECUTE).isEmpty());
            assertEquals(1, input.getFluidInTank(0).getAmount());
            // Deliberately seeded unit output transaction, not an actual L401 fluid-output recipe.
            runtime.fluids().insertOutputsExact(List.of(new FluidVolume(LAVA, 3)));
            var quote = host.fluidHandler(front.getCounterClockWise()).drain(2, FluidAction.SIMULATE);
            assertEquals(2, quote.getAmount());
            assertEquals(3, output.getFluidInTank(0).getAmount());
            assertEquals(2, host.fluidHandler(front.getCounterClockWise()).drain(2, FluidAction.EXECUTE).getAmount());
            assertEquals(1, host.fluidHandler(Direction.DOWN).drain(2, FluidAction.EXECUTE).getAmount());
            assertTrue(output.getFluidInTank(0).isEmpty());
            assertEquals(Integer.MAX_VALUE, output.getTankCapacity(0));
        }
    }

    @Test void offeredFluidAndCurrentPublishedIndexRaiseOnlyInputCapacityWithoutStaleRecipe() {
        var runtime = host(20161, Direction.NORTH).basicProcessing();
        var current = new AtomicReference<>(index(100_000));
        runtime.bindCannerFluidRecipeIndex(current::get);
        var in = runtime.fluids().inputView();
        assertEquals(128000, in.getTankCapacity(0), "empty input reports configured base");
        var incoming = new FluidStack(Fluids.WATER, 200000);
        assertEquals(200000, in.fill(incoming, FluidAction.SIMULATE));
        assertTrue(in.getFluidInTank(0).isEmpty());
        assertEquals(128000, in.getTankCapacity(0));
        assertEquals(200000, in.fill(incoming, FluidAction.EXECUTE));
        assertEquals(200000, in.getFluidInTank(0).getAmount());
        assertEquals(200000, in.getTankCapacity(0));
        assertEquals(128000, in.getTankCapacity(1));
        current.set(index(150_000));  // published map replacement fixture, not a stale selected recipe
        assertEquals(300000, in.getTankCapacity(0));
        assertEquals(1, in.fill(incoming.copyWithAmount(1), FluidAction.EXECUTE));
        assertEquals(200001, in.getFluidInTank(0).getAmount());
        current.set(index(1000));
        assertEquals(200001, in.getTankCapacity(0), "reload below current amount preserves existing contents");
        assertEquals(128000, in.getTankCapacity(1));
        var lava = new FluidStack(Fluids.LAVA, 100);
        assertEquals(100, in.fill(lava, FluidAction.EXECUTE));
        assertEquals(128000, in.getTankCapacity(1), "unrelated fluid remains at base");
        assertEquals(Integer.MAX_VALUE, runtime.fluids().outputView().getTankCapacity(0));
        current.set(index(Long.MAX_VALUE / 2 + 1));
        assertEquals(Integer.MAX_VALUE, in.getTankCapacity(0), "safe saturating int platform boundary");
    }

    @Test void oldAboveBaseSavedInputPreservesExactIdentityAndCannotOverfillExistingTank() {
        // Construct an old unbounded-capacity storage save, without forcing a current Canner tank write.
        var old = new BasicProcessingFluidStorage(() -> { });
        var first = componentWater("old actual identity", 200001);
        assertEquals(200001, old.inputView().fill(first, FluidAction.EXECUTE));
        // Occupy the other existing modern input tanks distinctly. This tests the exact old tank,
        // not a change to the modern multi-tank topology or aggregate capacity.
        for (int i = 1; i < old.inputView().getTanks(); i++) {
            assertEquals(128000, old.inputView().fill(componentWater("fixture " + i, 128000), FluidAction.EXECUTE));
        }
        var runtime = host(20161, Direction.NORTH).basicProcessing();
        var current = new AtomicReference<>(index(1000));
        runtime.bindCannerFluidRecipeIndex(current::get);
        CompoundTag save = runtime.save(REG);
        save.put("fluids", old.save(REG));
        runtime.load(save, REG);
        var actual = runtime.fluids().inputView();
        assertTrue(FluidStack.isSameFluidSameComponents(first, actual.getFluidInTank(0)));
        assertEquals(200001, actual.getFluidInTank(0).getAmount());
        assertEquals(200001, actual.getTankCapacity(0));
        assertEquals(old.save(REG), runtime.fluids().save(REG));
        var exact = runtime.save(REG);
        assertEquals(0, actual.fill(first.copyWithAmount(1), FluidAction.SIMULATE));
        assertEquals(0, actual.fill(first.copyWithAmount(1), FluidAction.EXECUTE));
        assertEquals(exact, runtime.save(REG));
        var restored = host(20161, Direction.NORTH).basicProcessing();
        restored.bindCannerFluidRecipeIndex(current::get);
        restored.load(exact, REG);
        assertEquals(exact, restored.save(REG));
        assertTrue(FluidStack.isSameFluidSameComponents(first, restored.fluids().inputView().getFluidInTank(0)));
    }

    @Test void genericAndDryerRetainExistingFluidRoleAndUnboundedStorage() {
        for (var front : FRONTS) {
            var oven = host(20001, front);
            var ovenFluids = oven.basicProcessing().fluids();
            for (var side : Direction.values()) assertSame(side == Direction.DOWN
                ? ovenFluids.outputView() : ovenFluids.inputView(), oven.fluidHandler(side));
            assertSame(ovenFluids.inputView(), oven.fluidHandler(null));
            assertEquals(Integer.MAX_VALUE, ovenFluids.inputView().getTankCapacity(0));
            var dryer = host(20311, front);
            var dryerFluids = dryer.basicProcessing().fluids();
            assertSame(dryerFluids.inputView(), dryer.fluidHandler(null));
            assertSame(dryerFluids.outputView(), dryer.fluidHandler(Direction.UP));
            assertSame(dryerFluids.inputView(), dryer.fluidHandler(front.getOpposite()));
            assertSame(dryerFluids.inputView(), dryer.fluidHandler(front.getClockWise()));
            assertNull(dryer.fluidHandler(front));
            assertNull(dryer.fluidHandler(front.getCounterClockWise()));
            assertNull(dryer.fluidHandler(Direction.DOWN));
            assertEquals(Integer.MAX_VALUE, dryerFluids.inputView().getTankCapacity(0));
        }
    }

    @Test void installedShutterStillGatesOnlyTheSelectedCannerFace() {
        var host = host(20163, Direction.NORTH);
        var fluids = host.basicProcessing().fluids();
        host.basicProcessing().bindCannerFluidRecipeIndex(() -> index(1000));
        var shutter = Gt6Attachments.SHUTTER.interact(AttachmentSide.UP,
            Gt6Attachments.SHUTTER.defaultAttachment(), AttachmentInteraction.use(0, 0, false)).attachment();
        host.installCover(Direction.UP, shutter);
        host.installCover(Direction.WEST, shutter);
        assertNull(host.fluidHandler(Direction.UP));
        assertNull(host.fluidHandler(Direction.WEST));
        assertSame(fluids.inputView(), host.fluidHandler(Direction.EAST));
        assertSame(fluids.outputView(), host.fluidHandler(Direction.DOWN));
        assertSame(fluids.inputView(), host.fluidHandler(null));
        assertNull(host.fluidHandler(Direction.NORTH));
        assertNull(host.fluidHandler(Direction.SOUTH));
        host.removeCover(Direction.UP);
        host.removeCover(Direction.WEST);
        assertSame(fluids.inputView(), host.fluidHandler(Direction.UP));
        assertSame(fluids.outputView(), host.fluidHandler(Direction.WEST));
    }

    @Test void historicalSchemaOneInputAboveConfiguredBaseRemainsReadable() {
        var runtime = host(20161, Direction.NORTH).basicProcessing();
        runtime.bindCannerFluidRecipeIndex(() -> index(1000));
        var fluids = new CompoundTag();
        fluids.putInt("schema_version", 1);
        var inputs = new ListTag();
        var old = new CompoundTag();
        old.putString("fluid", "minecraft:water");
        old.putLong("amount_mb", 200001);
        inputs.add(old);
        for (int i = 1; i < BasicProcessingFluidStorage.INPUT_TANKS; i++) inputs.add(new CompoundTag());
        fluids.put("inputs", inputs);
        var outputs = new ListTag();
        for (int i = 0; i < BasicProcessingFluidStorage.OUTPUT_TANKS; i++) outputs.add(new CompoundTag());
        fluids.put("outputs", outputs);
        var envelope = runtime.save(REG);
        envelope.put("fluids", fluids);
        runtime.load(envelope, REG);
        var exact = runtime.fluids().inputView().getFluidInTank(0);
        assertTrue(FluidStack.isSameFluidSameComponents(exact, new FluidStack(Fluids.WATER, 200001)));
        assertEquals(200001, exact.getAmount());
        assertEquals(200001, runtime.fluids().inputView().getTankCapacity(0));
        assertEquals(128000, runtime.fluids().inputView().getTankCapacity(1));
        var reloaded = host(20161, Direction.NORTH).basicProcessing();
        reloaded.bindCannerFluidRecipeIndex(() -> index(1000));
        reloaded.load(runtime.save(REG), REG);
        assertEquals(runtime.save(REG), reloaded.save(REG));
    }

    private static MachineBlockEntity host(int id, Direction front) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        return new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front));
    }

    private static FluidStack componentWater(String name, int amount) {
        var stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        var data = new CompoundTag();
        data.putString("fixture_identity", name);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    private static UniversalRecipeIndex index(long input) {
        var recipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("test/canner_capacity/input"), MAP,
            List.of(), List.of(), List.of(), List.of(new FluidVolume(WATER, input)),
            List.of(new FluidVolume(LAVA,1)), 1, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY,16),
            0, RecipeFlags.LEGACY_DEFAULTS);
        return new UniversalRecipeIndex(List.of(recipe));
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class MultiplayerAbuseAndDuplicationTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final RecipeIndex RECIPES = new RecipeIndex(StarterProcessingRecipes.all());

    @Test
    void rapidControlClicksCannotCreateOrConsumeMachineResources() {
        BronzeSteamEngineBlockEntity engine = engine();
        engine.fluidHandler(Direction.SOUTH).fill(
            new FluidStack(Gt6Fluids.STEAM.get(), 200),
            IFluidHandler.FluidAction.EXECUTE
        );

        for (int click = 0; click < 100; click++) {
            engine.toggleStoppedByPlayer();
        }
        assertEquals(200, engine.engine().steamTank().amountMb());
        assertEquals(0, engine.engine().storedKineticUnits());
        engine.tickServer();
        assertEquals(0, engine.engine().steamTank().amountMb());
        assertEquals(50, engine.engine().storedKineticUnits());
        assertEquals(1, engine.engine().condensateTank().amountMb());
    }

    @Test
    void closingUiMidTransactionCannotReturnInputOrDuplicateOutput() {
        CrusherBlockEntity crusher = crusher();
        CrusherMenu menu = new CrusherMenu(1, new Inventory(null), crusher);
        menu.getSlot(CrusherMenu.INPUT_MENU_SLOT).set(new ItemStack(Items.STONE));

        crusher.tickProcessing(RECIPES, 16);
        assertEquals(1, crusher.processingState().progressTicks());
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
        menu.removed(null);

        runTicks(crusher, StarterProcessingRecipes.COPPER_ORE.durationTicks() - 1);
        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        runTicks(crusher, 20);
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void chunkUnloadReloadAtBlockedCompletionCommitsPendingOutputOnce() {
        CrusherBlockEntity crusher = crusher();
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        sendPacket(crusher, 16); crusher.tickPoweredProcessing(RECIPES);
        crusher.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 63));
        for (int tick = 1; tick < StarterProcessingRecipes.COPPER_ORE.durationTicks(); tick++) { sendPacket(crusher, 16); crusher.tickPoweredProcessing(RECIPES); }
        sendPacket(crusher, -16); crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, crusher.processingState().phase());

        CompoundTag unloadedState = crusher.saveMachineData(REGISTRIES);
        CrusherBlockEntity reloaded = crusher();
        reloaded.loadMachineData(unloadedState, REGISTRIES);
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, reloaded.processingState().phase());
        assertEquals(
            63,
            reloaded.inventory().outputView().extractItem(0, 63, false).getCount()
        );
        sendPacket(reloaded, 16); reloaded.tickPoweredProcessing(RECIPES);
        sendPacket(reloaded, -16); reloaded.tickPoweredProcessing(RECIPES);
        assertEquals(2, reloaded.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());

        CompoundTag completedState = reloaded.saveMachineData(REGISTRIES);
        CrusherBlockEntity secondReload = crusher();
        secondReload.loadMachineData(completedState, REGISTRIES);
        runTicks(secondReload, 20);
        assertEquals(
            2,
            secondReload.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount()
        );
    }

    @Test
    void disconnectedViewerCannotAuthorMachineProgress() {
        CrusherBlockEntity crusher = crusher();
        CrusherMenu disconnected = new CrusherMenu(1, new Inventory(null), crusher);
        CrusherMenu connected = new CrusherMenu(2, new Inventory(null), crusher);
        disconnected.getSlot(CrusherMenu.INPUT_MENU_SLOT).set(new ItemStack(Items.STONE));
        crusher.tickProcessing(RECIPES, 16);

        disconnected.removed(null);
        disconnected.setData(0, 2_000_000_000);
        assertEquals(1, connected.progressTicks());
        assertEquals(1, crusher.processingState().progressTicks());
        runTicks(crusher, StarterProcessingRecipes.COPPER_ORE.durationTicks() - 1);
        assertEquals(2, connected.getSlot(CrusherMenu.OUTPUT_MENU_SLOT).getItem().getCount());
    }

    @Test
    void twoPlayersRapidShiftClickConservesBothInputsAndOutputs() {
        CrusherBlockEntity crusher = crusher();
        Inventory firstInventory = new Inventory(null);
        Inventory secondInventory = new Inventory(null);
        firstInventory.setItem(0, new ItemStack(Items.STONE));
        secondInventory.setItem(0, new ItemStack(Items.STONE));
        CrusherMenu first = new CrusherMenu(1, firstInventory, crusher);
        CrusherMenu second = new CrusherMenu(2, secondInventory, crusher);
        int firstHotbarSlot = CrusherMenu.MACHINE_SLOT_COUNT + 27;

        first.quickMoveStack(null, firstHotbarSlot);
        second.quickMoveStack(null, firstHotbarSlot);
        for (int click = 0; click < 50; click++) {
            first.quickMoveStack(null, firstHotbarSlot);
            second.quickMoveStack(null, firstHotbarSlot);
        }

        assertTrue(firstInventory.getItem(0).isEmpty());
        assertTrue(secondInventory.getItem(0).isEmpty());
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        runTicks(crusher, StarterProcessingRecipes.COPPER_ORE.durationTicks() * 2);
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
        assertEquals(4, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    private static void runTicks(CrusherBlockEntity crusher, long count) {
        for (long tick = 0; tick < count; tick++) {
            crusher.tickProcessing(RECIPES, 16);
        }
    }

    private static void sendPacket(CrusherBlockEntity crusher, long size) {
        assertEquals(1, crusher.kineticHandler(Direction.SOUTH).receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, size, 1), false));
    }

    private static CrusherBlockEntity crusher() {
        return new CrusherBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            stack -> stack.is(Items.STONE)
                ? Optional.of(new MaterialFormStack(
                    StarterProcessingRecipes.COPPER_ORE.input().variant(),
                    stack.getCount()
                ))
                : Optional.empty(),
            output -> new ItemStack(Items.COBBLESTONE, Math.toIntExact(output.itemCount()))
        );
    }

    private static BronzeSteamEngineBlockEntity engine() {
        return new BronzeSteamEngineBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(
                HorizontalDirectionalBlock.FACING,
                Direction.NORTH
            )
        );
    }
}

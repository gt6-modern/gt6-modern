// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.BronzeSteamEngine;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.SteamEngineSnapshot;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class PoweredCrusherTest {
    private static final RecipeIndex RECIPES = new RecipeIndex(StarterProcessingRecipes.all());
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void crusherCannotStartOrAdvanceWithoutRealKu() {
        CrusherBlockEntity crusher = crusherFacing(Direction.NORTH);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());

        assertNull(crusher.kineticHandler(Direction.NORTH));
        assertNull(crusher.kineticHandler(Direction.UP));
        assertEquals(
            1,
            crusher.kineticHandler(Direction.SOUTH).receive(
                new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1),
                false
            )
        );
        crusher.tickPoweredProcessing(RECIPES);

        assertEquals(ProcessingPhase.PROCESSING, crusher.processingState().phase());
        assertEquals(1, crusher.processingState().progressTicks());
        assertEquals(0, crusher.kineticEnergy().storedUnits());
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());

        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(1, crusher.processingState().progressTicks());
    }

    @Test
    void exactPacketsDriveOneDeterministicRecipeWithoutDuplication() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        for (long tick = 0; tick < StarterProcessingRecipes.COPPER_ORE.durationTicks(); tick++) {
            assertEquals(
                1,
                crusher.kineticHandler(Direction.WEST).receive(
                    new EnergyPacket(
                        StarterEnergyTypes.KINETIC_PUSH,
                        tick % 4 < 2 ? 16 : -16,
                        1
                    ),
                    false
                )
            );
            crusher.tickPoweredProcessing(RECIPES);
        }

        assertEquals(ProcessingPhase.AWAITING_COMPLETION, crusher.processingState().phase());
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(crusher, Direction.WEST, 16);
        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.AWAITING_COMPLETION, crusher.processingState().phase());
        sendPacket(crusher, Direction.WEST, -16);
        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(0, crusher.kineticEnergy().storedUnits());
    }

    @Test
    void pushOnlyDepletionAndReloadCannotCompleteButLaterPullCompletesOnce() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        for (long tick = 0; tick < StarterProcessingRecipes.COPPER_ORE.durationTicks(); tick++) {
            sendPacket(crusher, Direction.WEST, 16);
            crusher.tickPoweredProcessing(RECIPES);
        }
        assertEquals(ProcessingPhase.AWAITING_COMPLETION, crusher.processingState().phase());
        assertTrue(crusher.kineticEnergy().storedUnits() == 0);
        CompoundTag persisted = crusher.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusherFacing(Direction.EAST);
        restored.loadMachineData(persisted, REGISTRIES);
        restored.tickPoweredProcessing(RECIPES);
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(restored, Direction.WEST, 16);
        restored.tickPoweredProcessing(RECIPES);
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(restored, Direction.WEST, -16);
        restored.tickPoweredProcessing(RECIPES);
        assertEquals(2, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        restored.tickPoweredProcessing(RECIPES);
        assertEquals(2, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void blockedFirstPullRequiresAnotherPushToPullAfterOutputRecovery() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        for (long tick = 0; tick < StarterProcessingRecipes.COPPER_ORE.durationTicks(); tick++) {
            sendPacket(crusher, Direction.WEST, 16);
            crusher.tickPoweredProcessing(RECIPES);
        }
        crusher.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 63));
        sendPacket(crusher, Direction.WEST, -16);
        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, crusher.processingState().phase());

        crusher.inventory().outputView().extractItem(0, 63, false);
        crusher.tickPoweredProcessing(RECIPES);
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(crusher, Direction.WEST, 16);
        crusher.tickPoweredProcessing(RECIPES);
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(crusher, Direction.WEST, -16);
        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void fourWayBatchUsesSixteenKuPerTickAndCompletesOnlyOnLaterPull() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        long duration = StarterProcessingRecipes.COPPER_ORE.durationTicks() * 4;
        for (long tick = 0; tick < duration; tick++) {
            sendPacket(crusher, Direction.WEST, 16);
            crusher.tickPoweredProcessing(RECIPES);
            assertEquals(tick + 1, crusher.processingState().progressTicks());
            assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        }
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        assertEquals(ProcessingPhase.AWAITING_COMPLETION, crusher.processingState().phase());
        crusher.tickPoweredProcessing(RECIPES);
        assertTrue(crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(crusher, Direction.WEST, -16);
        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(8, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void fourWayAwaitingReloadStillNeedsLaterPull() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        for (int tick = 0; tick < 512; tick++) { sendPacket(crusher, Direction.WEST, 16); crusher.tickPoweredProcessing(RECIPES); }
        CompoundTag saved = crusher.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusherFacing(Direction.EAST);
        restored.loadMachineData(saved, REGISTRIES);
        sendPacket(restored, Direction.WEST, 16); restored.tickPoweredProcessing(RECIPES);
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(restored, Direction.WEST, -16); restored.tickPoweredProcessing(RECIPES);
        assertEquals(8, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(1, restored.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void fourWayProcessingReloadUsesRealSignedKuWithoutChangingFrozenBatch() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        for (int tick = 0; tick < 32; tick++) {
            sendPacket(crusher, Direction.WEST, tick % 2 == 0 ? 16 : -16);
            crusher.tickPoweredProcessing(RECIPES);
        }
        assertEquals(ProcessingPhase.PROCESSING, crusher.processingState().phase());
        assertEquals(32, crusher.processingState().progressTicks());
        assertEquals(512, crusher.processingState().durationTicks());
        assertEquals(1, crusher.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        CompoundTag saved = crusher.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusherFacing(Direction.EAST);
        restored.loadMachineData(saved, REGISTRIES);
        sendPacket(restored, Direction.WEST, 16);
        restored.tickPoweredProcessing(RECIPES);
        assertEquals(33, restored.processingState().progressTicks());
        assertEquals(512, restored.processingState().durationTicks());
        assertEquals(1, restored.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void fourWayBlockedReloadRequiresFreshPushToPull() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        for (int tick = 0; tick < 512; tick++) { sendPacket(crusher, Direction.WEST, 16); crusher.tickPoweredProcessing(RECIPES); }
        crusher.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 63));
        sendPacket(crusher, Direction.WEST, -16); crusher.tickPoweredProcessing(RECIPES);
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, crusher.processingState().phase());
        CompoundTag saved = crusher.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusherFacing(Direction.EAST); restored.loadMachineData(saved, REGISTRIES);
        restored.inventory().outputView().extractItem(0, 63, false);
        sendPacket(restored, Direction.WEST, 16); restored.tickPoweredProcessing(RECIPES);
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(restored, Direction.WEST, -16); restored.tickPoweredProcessing(RECIPES);
        assertEquals(8, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(1, restored.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
    }

    @Test
    void schemaTwoBlockedReloadKeepsOutputPendingUntilFreshPushToPull() {
        CrusherBlockEntity crusher = crusherFacing(Direction.EAST);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        for (int tick = 0; tick < 512; tick++) { sendPacket(crusher, Direction.WEST, 16); crusher.tickPoweredProcessing(RECIPES); }
        crusher.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 63));
        sendPacket(crusher, Direction.WEST, -32); crusher.tickPoweredProcessing(RECIPES);
        CompoundTag schemaTwo = crusher.saveMachineData(REGISTRIES);
        assertEquals(16, crusher.kineticEnergy().storedUnits());
        assertEquals("pull", schemaTwo.getCompound("kinetic_energy").getString("last_phase"));
        schemaTwo.putInt("schema_version", 2);
        schemaTwo.remove("awaiting_pull");
        schemaTwo.remove("last_ku_phase");
        CrusherBlockEntity restored = crusherFacing(Direction.EAST); restored.loadMachineData(schemaTwo, REGISTRIES);
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, restored.processingState().phase());
        restored.inventory().outputView().extractItem(0, 63, false);
        restored.tickPoweredProcessing(RECIPES);
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).isEmpty());
        sendPacket(restored, Direction.WEST, 16); restored.tickPoweredProcessing(RECIPES);
        sendPacket(restored, Direction.WEST, -16); restored.tickPoweredProcessing(RECIPES);
        assertEquals(8, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void steamEngineOfferIsConservedAcrossReceiverAndWork() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.restore(new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            FluidTankSnapshot.empty(),
            FluidTankSnapshot.empty(),
            18_000,
            false,
            0
        ));
        CrusherBlockEntity crusher = crusherFacing(Direction.NORTH);
        crusher.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);

        long engineBefore = engine.storedKineticUnits();
        EnergyPacket offered = engine.emitKineticPacket().orElseThrow();
        assertEquals(18, offered.totalAbsoluteUnits());
        assertEquals(1, crusher.kineticHandler(Direction.SOUTH).receive(offered, false));
        assertEquals(
            engineBefore,
            engine.storedKineticUnits() + crusher.kineticEnergy().storedUnits()
        );

        crusher.tickPoweredProcessing(RECIPES);
        assertEquals(1, crusher.processingState().progressTicks());
        assertEquals(2, crusher.kineticEnergy().storedUnits());
        assertEquals(
            engineBefore - 16,
            engine.storedKineticUnits() + crusher.kineticEnergy().storedUnits()
        );
    }

    private static CrusherBlockEntity crusherFacing(Direction facing) {
        return new CrusherBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(
                HorizontalDirectionalBlock.FACING,
                facing
            ),
            stack -> stack.is(Items.STONE)
                ? Optional.of(new MaterialFormStack(
                    StarterProcessingRecipes.COPPER_ORE.input().variant(),
                    stack.getCount()
                ))
                : Optional.empty(),
            output -> new ItemStack(Items.COBBLESTONE, Math.toIntExact(output.itemCount()))
        );
    }

    private static void sendPacket(CrusherBlockEntity crusher, Direction side, long signedSize) {
        assertEquals(1, crusher.kineticHandler(side).receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, signedSize, 1), false
        ));
    }
}

// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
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

        assertEquals(ProcessingPhase.IDLE, crusher.processingState().phase());
        assertEquals(2, crusher.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        assertEquals(0, crusher.kineticEnergy().storedUnits());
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
}

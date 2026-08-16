// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class CrusherPersistenceTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final RecipeIndex RECIPES = new RecipeIndex(StarterProcessingRecipes.all());

    @Test
    void halfwaySaveReloadResumesWithoutInputLossOrOutputDuplication() {
        CrusherBlockEntity original = crusher();
        original.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        long halfway = StarterProcessingRecipes.COPPER_ORE.durationTicks() / 2;
        for (long tick = 0; tick < halfway; tick++) {
            original.tickProcessing(RECIPES, 16);
        }
        assertEquals(halfway, original.processingState().progressTicks());
        assertTrue(original.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());

        CompoundTag persisted = original.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusher();
        restored.loadMachineData(persisted, REGISTRIES);

        assertEquals(original.processingState(), restored.processingState());
        assertTrue(restored.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).isEmpty());
        for (long tick = halfway; tick < StarterProcessingRecipes.COPPER_ORE.durationTicks(); tick++) {
            restored.tickProcessing(RECIPES, 16);
        }

        assertEquals(ProcessingPhase.IDLE, restored.processingState().phase());
        assertEquals(2, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
        restored.tickProcessing(RECIPES, 16);
        assertEquals(2, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
    }

    @Test
    void unknownSchemaFailsBeforePersistentStateIsAccepted() {
        CrusherBlockEntity crusher = crusher();
        CompoundTag persisted = crusher.saveMachineData(REGISTRIES);
        persisted.putInt("schema_version", CrusherBlockEntity.PERSISTENCE_SCHEMA_VERSION + 1);

        assertThrows(
            IllegalArgumentException.class,
            () -> crusher.loadMachineData(persisted, REGISTRIES)
        );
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
}

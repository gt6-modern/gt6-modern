// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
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
    void fourWayProcessingReloadRetainsScaledWorkAndInputConservation() {
        CrusherBlockEntity original = crusher();
        original.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 5), false);
        for (int tick = 0; tick < 32; tick++) original.tickProcessing(RECIPES, 16);
        assertEquals(512, original.processingState().durationTicks());
        assertEquals(32, original.processingState().progressTicks());
        assertEquals(1, original.inventory().getStackInSlot(CrusherInventory.INPUT_SLOT).getCount());
        CompoundTag saved = original.saveMachineData(REGISTRIES);
        CrusherBlockEntity restored = crusher();
        restored.loadMachineData(saved, REGISTRIES);
        assertEquals(original.processingState(), restored.processingState());
        for (int tick = 32; tick < 512; tick++) restored.tickProcessing(RECIPES, 16);
        assertEquals(8, restored.inventory().getStackInSlot(CrusherInventory.OUTPUT_SLOT).getCount());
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

    @Test
    void kineticBufferRoundTripsAndSchemaOneMigratesToEmpty() {
        CrusherBlockEntity original = crusher();
        original.kineticEnergy().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -32, 1),
            false
        );
        CompoundTag current = original.saveMachineData(REGISTRIES);

        CrusherBlockEntity restored = crusher();
        restored.loadMachineData(current, REGISTRIES);
        assertEquals(original.kineticEnergy().snapshot(), restored.kineticEnergy().snapshot());

        CompoundTag legacySchema = current.copy();
        legacySchema.putInt("schema_version", 1);
        legacySchema.remove("kinetic_energy");
        CompoundTag migratedTag = CrusherStateMigrations.migrate(legacySchema);
        assertEquals(1, legacySchema.getInt("schema_version"));
        assertEquals(3, migratedTag.getInt("schema_version"));
        assertTrue(migratedTag.contains("kinetic_energy", net.minecraft.nbt.Tag.TAG_COMPOUND));
        CrusherBlockEntity migrated = crusher();
        migrated.loadMachineData(legacySchema, REGISTRIES);
        assertEquals(0, migrated.kineticEnergy().storedUnits());
    }

    @Test
    void schemaTwoMigrationMapsOnlyBlockedCompletionStateToTheConservativeGate() {
        for (ProcessingPhase phase : new ProcessingPhase[] {
            ProcessingPhase.IDLE, ProcessingPhase.PROCESSING, ProcessingPhase.OUTPUT_BLOCKED
        }) {
            CompoundTag schemaTwo = crusher().saveMachineData(REGISTRIES);
            schemaTwo.putInt("schema_version", 2);
            schemaTwo.remove("awaiting_pull");
            schemaTwo.remove("last_ku_phase");
            schemaTwo.getCompound("processing").putString("phase", phase.name());
            CompoundTag migrated = CrusherStateMigrations.migrate(schemaTwo);
            assertEquals(3, migrated.getInt("schema_version"));
            assertEquals(phase == ProcessingPhase.OUTPUT_BLOCKED, migrated.getBoolean("awaiting_pull"));
            if (phase == ProcessingPhase.OUTPUT_BLOCKED) {
                assertEquals("pull", migrated.getString("last_ku_phase"));
            } else {
                assertFalse(migrated.contains("last_ku_phase"));
            }
        }
    }

    @Test
    void schemaTwoMigrationPreservesAValidObservedPhaseBeforeConsultingCurrentKu() {
        CompoundTag schemaTwo = crusher().saveMachineData(REGISTRIES);
        schemaTwo.putInt("schema_version", 2);
        schemaTwo.getCompound("processing").putString("phase", ProcessingPhase.OUTPUT_BLOCKED.name());
        schemaTwo.getCompound("processing").putLong("progress", schemaTwo.getCompound("processing").getLong("duration"));
        schemaTwo.putString("last_ku_phase", "push");
        schemaTwo.getCompound("kinetic_energy").putString("last_phase", "pull");
        assertEquals("push", CrusherStateMigrations.migrate(schemaTwo).getString("last_ku_phase"));
    }

    @Test
    void malformedCompletionMetadataCannotPartiallyReplaceLiveMachineState() {
        CrusherBlockEntity live = crusher();
        live.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 2), false);
        live.tickProcessing(RECIPES, 16);
        live.inventory().inputView().insertItem(0, new ItemStack(Items.STONE), false);
        live.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 5));
        live.kineticEnergy().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1), false
        );
        CompoundTag before = live.saveMachineData(REGISTRIES);
        CrusherBlockEntity source = crusher();
        source.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 3), false);
        source.tickProcessing(RECIPES, 16);
        source.tickProcessing(RECIPES, 16);
        source.inventory().inputView().insertItem(0, new ItemStack(Items.STONE, 2), false);
        source.inventory().insertOutputExact(new ItemStack(Items.COBBLESTONE, 13));
        source.kineticEnergy().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -16, 1), false
        );
        CompoundTag differentButOtherwiseValid = source.saveMachineData(REGISTRIES);

        CompoundTag missing = differentButOtherwiseValid.copy();
        missing.remove("awaiting_pull");
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(missing, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));

        CompoundTag wrongType = differentButOtherwiseValid.copy();
        wrongType.putString("awaiting_pull", "false");
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(wrongType, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));

        CompoundTag inconsistent = differentButOtherwiseValid.copy();
        CompoundTag processing = inconsistent.getCompound("processing");
        processing.putString("phase", ProcessingPhase.OUTPUT_BLOCKED.name());
        processing.putLong("progress", processing.getLong("duration"));
        inconsistent.putBoolean("awaiting_pull", false);
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(inconsistent, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));

        CompoundTag missingLastPhase = differentButOtherwiseValid.copy();
        CompoundTag completed = missingLastPhase.getCompound("processing");
        completed.putString("phase", ProcessingPhase.AWAITING_COMPLETION.name());
        completed.putLong("progress", completed.getLong("duration"));
        missingLastPhase.putBoolean("awaiting_pull", true);
        missingLastPhase.remove("last_ku_phase");
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(missingLastPhase, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));

        CompoundTag wrongLastPhase = missingLastPhase.copy();
        wrongLastPhase.putString("last_ku_phase", "sideways");
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(wrongLastPhase, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));

        CompoundTag extraLastPhase = differentButOtherwiseValid.copy();
        extraLastPhase.putString("last_ku_phase", "push");
        assertThrows(IllegalArgumentException.class, () -> live.loadMachineData(extraLastPhase, REGISTRIES));
        assertEquals(before, live.saveMachineData(REGISTRIES));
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

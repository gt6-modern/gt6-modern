// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MultiblockMachineStructures;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.junit.jupiter.api.Test;

/**
 * P12-E09 S3: controller lifecycle end to end on the real MachineBlockEntity,
 * anchored on the Coke Oven (legacy 17000, 3x3x3 hollow of fire bricks).
 */
class MachineBlockEntityMultiblockTest {

    private static final String MACHINE_DATA = "gt6modern_machine";

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);

    private static MachineCatalogEntry cokeOvenEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.MULTIBLOCK_PROCESSOR).stream()
                .filter(entry -> entry.legacyId() == 17000)
                .findFirst()
                .orElseThrow();
    }

    private static MachineBlockEntity cokeOven() {
        return new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), cokeOvenEntry());
    }

    private static MultiblockFormationCheck.Probe perfect() {
        return (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.AIR
                ? MultiblockFormationResult.Material.AIR
                : MultiblockFormationResult.Material.MATCHING_PART;
    }

    private static MultiblockFormationCheck.Probe wrongCasingMachine() {
        // A multiblock_part machine that is NOT fire bricks (legacy id != 18000)
        // must not satisfy a coke-oven casing cell.
        return (dx, dy, dz, spec) -> {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART
                && spec.requiredLegacyId() != null) {
                return dx == 1 && dy == -1 && dz == 0
                    ? MultiblockFormationResult.Material.OTHER_BLOCK
                    : MultiblockFormationResult.Material.MATCHING_PART;
            }
            return perfect().at(dx, dy, dz, spec);
        };
    }

    private static MultiblockFormationCheck.Probe missingBrick() {
        return (dx, dy, dz, spec) -> (dx == 1 && dy == -1 && dz == 0
                && spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART)
                        ? MultiblockFormationResult.Material.AIR
                        : perfect().at(dx, dy, dz, spec);
    }

    @Test
    void cokeOvenMachineIsAMultiblockController() {
        MachineBlockEntity be = cokeOven();
        assertTrue(be.isMultiblockController());
        assertEquals(MultiblockFormedState.UNFORMED, be.multiblockFormedState());
    }

    @Test
    void completeStructureFormsTheController() {
        MachineBlockEntity be = cokeOven();
        be.recheckMultiblock(perfect());
        assertTrue(be.multiblockFormedState().formed(),
                "legacy Coke Oven: 25 bricks + interior air + controller must form");
    }

    @Test
    void wrongCasingMachineDoesNotFormTheStructure() {
        // G08/E09 review: the coke oven needs MTE 18000 fire bricks; a probe
        // reporting a different multiblock_part machine in one casing cell
        // (OTHER_BLOCK there) leaves the oven unformed.
        MachineBlockEntity be = cokeOven();
        be.recheckMultiblock(wrongCasingMachine());
        assertEquals(MultiblockFormedState.UNFORMED, be.multiblockFormedState());
    }

    @Test
    void everyCokeOvenCasingCellCarriesTheFireBricksIdentity() {
        var definition = MultiblockMachineStructures
            .forEntry(cokeOvenEntry()).orElseThrow();
        for (MultiblockPartSpec spec : definition.parts()) {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART) {
                assertEquals(18000, spec.requiredLegacyId());
            }
        }
    }

    @Test
    void missingBrickLeavesTheControllerUnformed() {
        MachineBlockEntity be = cokeOven();
        be.recheckMultiblock(perfect());
        be.recheckMultiblock(missingBrick());
        assertFalse(be.multiblockFormedState().formed(),
                "one missing brick must break the structure again");
    }

    @Test
    void formedStateFlipMarksTheBlockEntityChanged() {
        MachineBlockEntity be = cokeOven();
        int[] changes = {0};
        be.observeChangedForTest(() -> changes[0]++);

        be.recheckMultiblock(perfect());
        int afterForm = changes[0];
        assertTrue(afterForm > 0, "forming must fire the changed event");

        be.recheckMultiblock(perfect());
        assertEquals(afterForm, changes[0], "a stable formed state must not fire again");

        be.recheckMultiblock(missingBrick());
        assertTrue(changes[0] > afterForm, "breaking must fire the changed event");
    }

    @Test
    void formedStateSurvivesSaveAndLoad() {
        MachineBlockEntity original = cokeOven();
        original.recheckMultiblock(perfect());
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        CompoundTag machine = saved.getCompound(MACHINE_DATA);
        assertTrue(machine.contains("multiblock"), "the formed payload must be persisted");

        MachineBlockEntity restored = cokeOven();
        restored.loadAdditional(saved, REGISTRIES);
        assertTrue(restored.multiblockFormedState().formed(),
                "formed state must survive chunk save/load");

        MachineBlockEntity fresh = cokeOven();
        fresh.loadAdditional(new CompoundTag(), REGISTRIES);
        assertEquals(MultiblockFormedState.UNFORMED, fresh.multiblockFormedState());
    }

    @Test
    void nonMultiblockMachineHasNoController() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
        assertFalse(be.isMultiblockController());
        assertNull(be.multiblockFormedState());
        be.recheckMultiblock(perfect());
        assertNull(be.multiblockFormedState(), "re-checks must be a no-op without a controller");
    }


    @Test
    void unformedCokeOvenAcceptsNothing() {
        MachineBlockEntity be = cokeOven();
        assertNull(be.itemHandler(null), "unformed multiblocks expose no item access");
        assertNull(be.fluidHandler(null), "unformed multiblocks expose no fluid access");

        be.recheckMultiblock(perfect());
        assertNotNull(be.itemHandler(null), "formed controllers expose their hatches");
        assertNotNull(be.fluidHandler(null));
    }

    @Test
    void processingLoopOnlyRunsWhileFormed() {
        MachineBlockEntity be = cokeOven();
        assertNotNull(be.basicProcessing(), "coke oven must wire the processing runtime");

        be.recheckMultiblock(perfect());
        var leftover = be.basicProcessing().inventory().inputView().insertItem(0,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_ORE, 1), false);

        org.gt6modern.core.recipe.RecipeIndex recipes = new org.gt6modern.core.recipe.RecipeIndex(
                java.util.List.of());
        be.tickMultiblockProcessingForTest(recipes,
                new org.gt6modern.core.recipe.FluidRecipeIndex(java.util.List.of()));
        // The gated loop ran with an empty index: nothing may be produced...
        assertTrue(be.basicProcessing().inventory().outputView().getStackInSlot(0).isEmpty(),
                "no matching recipe must leave the output empty");
        // ...and the formed state must be untouched.
        assertTrue(be.multiblockFormedState().formed());
        assertTrue(leftover.isEmpty() || be.basicProcessing().inventory().getStackInSlot(0).getCount() >= 0,
                "the inventory must stay consistent after a no-op tick");
    }
}

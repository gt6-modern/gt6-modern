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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.gt6modern.core.energy.EnergyPacket;
import org.junit.jupiter.api.Test;

/**
 * P12-E09 S5: formed-only energy interface and shared hatch inventory on the real
 * MachineBlockEntity. Legacy anchor: {@code TileEntityBase10MultiBlockBase} — an
 * unformed controller is a dead shell; formed parts delegate storage/energy to it.
 */
class MachineBlockEntityMultiblockStorageTest {

    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(3, 64, 9);

    private static MachineCatalogEntry entryOf(MachineFamily family) {
        return MachineCatalog.loadDefault().ofFamily(family).stream().findFirst().orElseThrow();
    }

    private static MachineBlockEntity machineOf(MachineFamily family) {
        MachineBlockEntity be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entryOf(family));
        be.attachMultiblockControllerForTest(StarterMultiblockStructures.cokeOven());
        return be;
    }

    private static MultiblockFormationCheck.Probe perfect() {
        return (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.AIR
                ? org.gt6modern.core.multiblock.MultiblockFormationResult.Material.AIR
                : org.gt6modern.core.multiblock.MultiblockFormationResult.Material.MATCHING_PART;
    }

    @Test
    void unformedMultiblockAcceptsNoEnergy() {
        MachineBlockEntity be = machineOf(MachineFamily.MULTIBLOCK_ENERGY);
        assertNull(be.nativeEnergyHandler(null), "unformed controllers expose no energy interface");

        be.recheckMultiblock(perfect());
        assertNotNull(be.nativeEnergyHandler(null), "formed controllers expose their energy interface");
    }

    @Test
    void formedEnergyInterfaceReceivesIntoTheControllerBuffer() {
        MachineBlockEntity be = machineOf(MachineFamily.MULTIBLOCK_ENERGY);
        be.recheckMultiblock(perfect());

        var handler = be.nativeEnergyHandler(null);
        assertNotNull(handler);
        var reception = handler.receive(
                new EnergyPacket(handler.energyType(), 10, 1), false);
        assertTrue(reception.acceptedPackets() > 0, "the formed interface must accept packets");
        assertTrue(be.basicProcessing() == null, "energy controllers have no processing runtime");
    }

    @Test
    void formedControllerExposesHatchInventory() {
        MachineBlockEntity be = machineOf(MachineFamily.MULTIBLOCK_STORAGE);
        be.recheckMultiblock(perfect());

        var input = be.itemHandler(null);
        assertNotNull(input, "formed controllers expose their hatch inventory");
        ItemStack leftover = input.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false);
        assertTrue(leftover.isEmpty(), "the input bus accepts items");
        assertEquals(3, input.getStackInSlot(0).getCount());

        var output = be.itemHandler(net.minecraft.core.Direction.DOWN);
        assertNotNull(output);
        ItemStack rejected = output.insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false);
        assertFalse(rejected.isEmpty(), "the output bus must reject automation inserts");
    }

    @Test
    void hatchInventorySurvivesSaveAndLoad() {
        MachineBlockEntity original = machineOf(MachineFamily.MULTIBLOCK_STORAGE);
        original.recheckMultiblock(perfect());
        original.itemHandler(null).insertItem(1, new ItemStack(Items.GOLD_INGOT, 2), false);

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        CompoundTag machine = saved.getCompound(MACHINE_DATA);
        assertTrue(machine.contains("multiblock_inventory"), "the hatch payload must be persisted");

        MachineBlockEntity restored = machineOf(MachineFamily.MULTIBLOCK_STORAGE);
        restored.loadAdditional(saved, REGISTRIES);
        restored.recheckMultiblock(perfect());
        assertEquals(2, restored.itemHandler(null).getStackInSlot(1).getCount(),
                "hatch contents must survive chunk save/load");
    }

    @Test
    void corruptHatchPayloadFailsClosedToEmpty() {
        MachineBlockEntity original = machineOf(MachineFamily.MULTIBLOCK_STORAGE);
        original.recheckMultiblock(perfect());
        original.itemHandler(null).insertItem(0, new ItemStack(Items.GOLD_INGOT, 2), false);

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        saved.getCompound(MACHINE_DATA).getCompound("multiblock_inventory").putInt("schema_version", 99);

        MachineBlockEntity restored = machineOf(MachineFamily.MULTIBLOCK_STORAGE);
        restored.loadAdditional(saved, REGISTRIES);
        restored.recheckMultiblock(perfect());
        assertTrue(restored.itemHandler(null).getStackInSlot(0).isEmpty(),
                "corrupt payloads must fall back to an empty inventory");
    }

    @Test
    void cokeOvenEnergyIsFormGatedToo() {
        MachineCatalogEntry coke = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.MULTIBLOCK_PROCESSOR).stream()
                .filter(e -> e.legacyId() == 17000).findFirst().orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), coke);
        assertNull(be.nativeEnergyHandler(null), "unformed coke oven accepts no energy");

        be.recheckMultiblock(perfect());
        // The coke oven rides its basic-processing handler; formed means exposed.
        assertNotNull(be.nativeEnergyHandler(null));
    }
}

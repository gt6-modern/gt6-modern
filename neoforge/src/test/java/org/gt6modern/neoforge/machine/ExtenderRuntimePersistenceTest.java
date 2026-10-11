// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for {@link ExtenderRuntime} facing, persistence and facade
 * behaviour against the actual machine catalog and the existing vanilla-typed
 * package-private host fixture. Registered world hosts are covered by GameTests.
 */
class ExtenderRuntimePersistenceTest {

    private static final int[] PROFILE_IDS = {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755};
    private static final int[] FILTER_IDS = {30256, 30257, 30258, 30259};

    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_FRONT = "front";
    private static final String TAG_SECOND = "second";

    private static MachineCatalogEntry entryById(int id) {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(id);
        assertNotNull(matches, "catalog returned null list for id " + id);
        assertFalse(matches.isEmpty(), "no catalog entry for legacy id " + id);
        return matches.get(0);
    }

    private static MachineBlockEntity hostFor(MachineCatalogEntry entry, Direction facing) {
        return new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing),
            entry);
    }

    private static ExtenderRuntime runtimeOn(MachineCatalogEntry entry, Direction facing) {
        return new ExtenderRuntime(hostFor(entry, facing), entry);
    }

    @Test
    void allEightCatalogIdsSupport() {
        for (int id : PROFILE_IDS) {
            MachineCatalogEntry entry = entryById(id);
            assertTrue(ExtenderRuntime.supports(entry), "profile id should be supported: " + id);
            ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
            assertEquals(runtime.profile(), ExtenderRuntime.Profile.of(entry));
        }
    }

    @Test
    void filterIdsRejectedByCatalogEntries() {
        for (int id : FILTER_IDS) {
            List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(id);
            if (matches == null) {
                continue;
            }
            for (MachineCatalogEntry entry : matches) {
                assertFalse(ExtenderRuntime.supports(entry), "filter id must be rejected: " + id);
            }
        }
    }

    @Test
    void initialHostFacingRespected() {
        MachineCatalogEntry entry = entryById(30000);
        ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
        assertEquals(Direction.EAST, runtime.front());
        assertEquals(Direction.EAST.getOpposite(), runtime.second());
    }

    @Test
    void settersAllowEqualFacings() {
        MachineCatalogEntry entry = entryById(30000);
        ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
        // Starting EAST means the initial second is WEST.
        assertEquals(Direction.EAST, runtime.front());
        assertEquals(Direction.WEST, runtime.second());
        assertTrue(runtime.setFront(Direction.WEST));
        assertEquals(Direction.WEST, runtime.front());
        // second is preserved across a front change
        assertEquals(Direction.WEST, runtime.second());
        // setting second to the current second returns false
        assertFalse(runtime.setSecond(Direction.WEST));
        assertEquals(Direction.WEST, runtime.second());
        assertEquals(Direction.WEST, runtime.front());
    }

    @Test
    void saveLoadRoundTripsAllDirectionNames() {
        MachineCatalogEntry entry = entryById(30000);
        ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
        for (Direction front : Direction.values()) {
            for (Direction second : Direction.values()) {
                runtime.setFront(front);
                runtime.setSecond(second);
                CompoundTag saved = runtime.save();
                assertEquals(ExtenderRuntime.SCHEMA_VERSION, saved.getInt(TAG_SCHEMA));

                ExtenderRuntime reloaded = runtimeOn(entry, Direction.EAST);
                reloaded.load(saved);
                assertEquals(front, reloaded.front());
                assertEquals(second, reloaded.second());
            }
        }
    }

    @Test
    void invalidLoadThrowsAndLeavesStateUnchanged() {
        MachineCatalogEntry entry = entryById(30000);
        ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
        runtime.setFront(Direction.UP);
        runtime.setSecond(Direction.DOWN);
        Direction beforeFront = runtime.front();
        Direction beforeSecond = runtime.second();

        CompoundTag missingSchema = new CompoundTag();
        assertThrows(IllegalArgumentException.class, () -> runtime.load(missingSchema));
        assertEquals(beforeFront, runtime.front());
        assertEquals(beforeSecond, runtime.second());

        CompoundTag wrongVersion = new CompoundTag();
        wrongVersion.putInt(TAG_SCHEMA, 2);
        wrongVersion.putString(TAG_FRONT, Direction.NORTH.getName());
        wrongVersion.putString(TAG_SECOND, Direction.SOUTH.getName());
        assertThrows(IllegalArgumentException.class, () -> runtime.load(wrongVersion));
        assertEquals(beforeFront, runtime.front());
        assertEquals(beforeSecond, runtime.second());

        CompoundTag invalidName = new CompoundTag();
        invalidName.putInt(TAG_SCHEMA, 1);
        invalidName.putString(TAG_FRONT, "not_a_direction");
        invalidName.putString(TAG_SECOND, Direction.SOUTH.getName());
        assertThrows(IllegalArgumentException.class, () -> runtime.load(invalidName));
        assertEquals(beforeFront, runtime.front());
        assertEquals(beforeSecond, runtime.second());
    }

    @Test
    void unsupportedHandlerProfileSideReturnsNull() {
        MachineCatalogEntry inventoryOnly = entryById(30000);
        ExtenderRuntime invRuntime = runtimeOn(inventoryOnly, Direction.EAST);
        assertNotNull(invRuntime.items(Direction.NORTH));
        assertNull(invRuntime.fluids(Direction.NORTH));

        MachineCatalogEntry fluidOnly = entryById(30001);
        ExtenderRuntime fluidRuntime = runtimeOn(fluidOnly, Direction.EAST);
        assertNull(fluidRuntime.items(Direction.NORTH));
        assertNotNull(fluidRuntime.fluids(Direction.NORTH));

        MachineCatalogEntry bridge = entryById(30500);
        ExtenderRuntime bridgeRuntime = runtimeOn(bridge, Direction.EAST);
        assertNull(bridgeRuntime.items(null));
    }

    @Test
    void disconnectedLiveFacadeReportsZeroAndEmpty() {
        MachineCatalogEntry entry = entryById(30000);
        ExtenderRuntime runtime = runtimeOn(entry, Direction.EAST);
        IItemHandler handler = runtime.items(Direction.UP);
        assertNotNull(handler);
        assertEquals(0, handler.getSlots());
        assertEquals(ItemStack.EMPTY, handler.getStackInSlot(0));
        assertEquals(0, handler.getSlotLimit(0));
        assertFalse(handler.isItemValid(0, new ItemStack(net.minecraft.world.item.Items.STONE)));

        ItemStack offered = new ItemStack(net.minecraft.world.item.Items.STONE, 3);
        ItemStack remainder = handler.insertItem(0, offered, true);
        assertEquals(offered.getCount(), remainder.getCount());
        assertEquals(ItemStack.EMPTY, handler.extractItem(0, 1, true));

        MachineCatalogEntry fluidEntry = entryById(30001);
        ExtenderRuntime fluidRuntime = runtimeOn(fluidEntry, Direction.EAST);
        IFluidHandler fluidHandler = fluidRuntime.fluids(Direction.UP);
        assertNotNull(fluidHandler);
        assertEquals(0, fluidHandler.getTanks());
        assertEquals(FluidStack.EMPTY, fluidHandler.getFluidInTank(0));
        assertEquals(0, fluidHandler.getTankCapacity(0));
        assertFalse(fluidHandler.isFluidValid(0, FluidStack.EMPTY));
        assertEquals(FluidStack.EMPTY, fluidHandler.drain(1, IFluidHandler.FluidAction.SIMULATE));
    }

}

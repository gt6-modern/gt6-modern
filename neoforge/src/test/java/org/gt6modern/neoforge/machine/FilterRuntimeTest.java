// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;
import org.junit.jupiter.api.Test;

/** Off-world adapter contracts; registered capability and player interaction evidence lives in GameTests. */
class FilterRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP,
        Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private static FilterRuntime runtime(FilterProfile profile) {
        var entries = MachineCatalog.loadDefault().getByLegacyId(profile.legacyId());
        assertEquals(1, entries.size());
        var entry = entries.getFirst();
        var host = new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), entry);
        return new FilterRuntime(host, entry, () -> true);
    }

    @Test void fourExactProfilesRetainStableSevenSideFacadesWithoutInventedStorage() {
        for (FilterProfile profile : FilterProfile.values()) {
            var runtime = runtime(profile);
            assertSame(profile, runtime.profile());
            assertFalse(ExtenderRuntime.supports(runtime.host().entry()));
            assertTrue(FilterRuntime.supports(runtime.host().entry()));
            assertEquals(profile.prefix() ? 1 : 54, runtime.slotCount());
            assertEquals(Direction.EAST, runtime.front());
            assertEquals(Direction.WEST, runtime.second());
            for (Direction side : SIDES) {
                if (profile.inventory()) {
                    var items = runtime.items(side);
                    assertNotNull(items);
                    assertSame(items, runtime.items(side));
                    assertEquals(0, items.getSlots());
                    assertEquals(0, items.getSlotLimit(0));
                    assertTrue(items.getStackInSlot(0).isEmpty());
                    assertFalse(items.isItemValid(0, new ItemStack(Items.IRON_INGOT)));
                } else assertNull(runtime.items(side));
                if (profile.fluid()) {
                    var fluids = runtime.fluids(side);
                    assertNotNull(fluids);
                    assertSame(fluids, runtime.fluids(side));
                    assertEquals(0, fluids.getTanks());
                    assertEquals(0, fluids.getTankCapacity(0));
                    assertTrue(fluids.getFluidInTank(0).isEmpty());
                    assertFalse(fluids.isFluidValid(0, new FluidStack(Fluids.WATER, 1)));
                } else assertNull(runtime.fluids(side));
            }
        }
        assertFalse(FilterRuntime.supports(null));
        assertFalse(FilterRuntime.supports(MachineCatalog.loadDefault().getByLegacyId(30000).getFirst()));
    }

    @Test void everyPairOfFacingsIsLegalAndSaveLoadPreservesRulesInversionAndStableViews() {
        var runtime = runtime(FilterProfile.BOTH);
        ItemStack item = new ItemStack(Items.IRON_INGOT, 19);
        item.set(DataComponents.CUSTOM_NAME, Component.literal("saved sample"));
        assertTrue(runtime.setItemRule(2, item));
        assertTrue(runtime.setFluidRule(53, new FluidStack(Fluids.WATER, 999)));
        assertTrue(runtime.toggleInverted());
        var heldItems = runtime.items(Direction.NORTH);
        var heldFluids = runtime.fluids(null);
        for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
            Direction previousSecond = runtime.second();
            runtime.setFront(front);
            assertEquals(previousSecond, runtime.second(), "primary preserves legal secondary");
            runtime.setSecond(second);
            assertFalse(runtime.setFront(front));
            assertFalse(runtime.setSecond(second));
            CompoundTag saved = runtime.save(REGISTRIES);
            var restored = runtime(FilterProfile.BOTH);
            restored.load(saved, REGISTRIES);
            assertEquals(front, restored.front());
            assertEquals(second, restored.second());
            assertEquals(runtime.state().rules(), restored.state().rules());
            assertTrue(restored.state().inverted());
            assertEquals(1, restored.sample(2).getCount());
            assertTrue(ItemStack.isSameItemSameComponents(item, restored.sample(2)));
            assertEquals(saved, restored.save(REGISTRIES));
            assertSame(heldItems, runtime.items(Direction.NORTH));
            assertSame(heldFluids, runtime.fluids(null));
        }
        assertThrows(NullPointerException.class, () -> runtime.setFront(null));
        assertThrows(NullPointerException.class, () -> runtime.setSecond(null));
    }

    @Test void ghostSamplesAndDisplaySnapshotsDoNotAliasInputOrOneAnother() {
        var runtime = runtime(FilterProfile.ITEMS);
        ItemStack offered = new ItemStack(Items.IRON_INGOT, 37);
        offered.set(DataComponents.CUSTOM_NAME, Component.literal("original"));
        assertTrue(runtime.setItemRule(0, offered));
        assertEquals(37, offered.getCount());
        assertEquals(FilterState.Mode.EXACT, runtime.state().rule(0).mode());
        CompoundTag before = runtime.save(REGISTRIES);
        offered.setCount(1);
        offered.set(DataComponents.CUSTOM_NAME, Component.literal("changed input"));
        ItemStack sample = runtime.sample(0);
        ItemStack display = runtime.displayStack(0);
        sample.setCount(64);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("changed sample"));
        display.setCount(64);
        display.set(DataComponents.CUSTOM_NAME, Component.literal("changed display"));
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(1, runtime.sample(0).getCount());
        assertEquals("original", runtime.sample(0).get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(1, runtime.displayStack(0).getCount());
        assertTrue(runtime.relaxRule(0));
        assertEquals(FilterState.Mode.RELAXED, runtime.state().rule(0).mode());
        assertTrue(runtime.relaxRule(0));
        assertEquals(FilterState.Mode.WILDCARD, runtime.state().rule(0).mode());
        assertFalse(runtime.relaxRule(0));
    }

    @Test void fluidRulesFollowSourceRegistryIdentityAcrossComponentsAndPersistence() {
        // Pinned MultiTileEntityFilter.java:106–112 unwraps FluidStack to Fluid;
        // line 265 stores FL.display(tFluid.getFluid()), not stack NBT.
        for (FilterProfile profile : new FilterProfile[] {FilterProfile.FLUIDS, FilterProfile.BOTH}) {
            var runtime = runtime(profile);
            FluidStack alpha = new FluidStack(Fluids.WATER, 500);
            alpha.set(DataComponents.CUSTOM_NAME, Component.literal("alpha"));
            FluidStack beta = new FluidStack(Fluids.WATER, 900);
            beta.set(DataComponents.CUSTOM_NAME, Component.literal("beta"));
            assertFalse(FluidStack.isSameFluidSameComponents(alpha, beta));
            assertTrue(runtime.setFluidRule(0, alpha));
            CompoundTag saved = runtime.save(REGISTRIES);
            assertFalse(runtime.setFluidRule(0, beta), "same fluid ID must not change source rule");
            assertEquals(saved, runtime.save(REGISTRIES));
            assertEquals(500, alpha.getAmount());
            assertEquals("alpha", alpha.get(DataComponents.CUSTOM_NAME).getString());
            var restored = runtime(profile);
            restored.load(saved, REGISTRIES);
            assertEquals(FilterState.Rule.fluid("minecraft:water"), restored.state().rule(0));
            for (FluidStack variant : new FluidStack[] {alpha, beta, new FluidStack(Fluids.WATER, 1)}) {
                String id = BuiltInRegistries.FLUID.getKey(variant.getFluid()).toString();
                assertTrue(restored.state().allowsFluid(id));
            }
            assertFalse(restored.state().allowsFluid("minecraft:lava"));
            restored.toggleInverted();
            CompoundTag inverted = restored.save(REGISTRIES);
            runtime.load(inverted, REGISTRIES);
            for (FluidStack variant : new FluidStack[] {alpha, beta, new FluidStack(Fluids.WATER, 1)}) {
                assertFalse(runtime.state().allowsFluid(BuiltInRegistries.FLUID.getKey(variant.getFluid()).toString()));
            }
            assertTrue(runtime.state().allowsFluid("minecraft:lava"));
            assertEquals(inverted, runtime.save(REGISTRIES));
        }
    }

    @Test void malformedConfigurationIndicesAndUnsupportedMediaDoNotReplaceLiveState() {
        var runtime = runtime(FilterProfile.ITEMS);
        assertTrue(runtime.setItemRule(0, new ItemStack(Items.IRON_INGOT)));
        CompoundTag before = runtime.save(REGISTRIES);
        for (int slot : new int[] {-1, 54, Integer.MAX_VALUE}) {
            assertFalse(runtime.setItemRule(slot, new ItemStack(Items.GOLD_INGOT)));
            assertFalse(runtime.clearRule(slot));
            assertFalse(runtime.relaxRule(slot));
            assertTrue(runtime.displayStack(slot).isEmpty());
        }
        assertFalse(runtime.setItemRule(0, ItemStack.EMPTY));
        assertFalse(runtime.setFluidRule(0, new FluidStack(Fluids.WATER, 1)));
        assertEquals(before, runtime.save(REGISTRIES));
        CompoundTag malformed = before.copy();
        malformed.putString("front", "diagonal");
        assertThrows(IllegalArgumentException.class, () -> runtime.load(malformed, REGISTRIES));
        assertEquals(before, runtime.save(REGISTRIES));
        var fluids = runtime(FilterProfile.FLUIDS);
        assertFalse(fluids.setItemRule(0, new ItemStack(Items.STONE)));
        assertFalse(fluids.setFluidRule(0, FluidStack.EMPTY));
        assertEquals(FilterState.Mode.EMPTY, fluids.state().rule(0).mode());
    }

    @Test void clearResetsAllFiftyFourRulesAndInversionButPreservesBothFacings() {
        var runtime = runtime(FilterProfile.BOTH);
        runtime.setFront(Direction.UP);
        runtime.setSecond(Direction.UP);
        for (int slot = 0; slot < 54; slot++) {
            if (slot % 2 == 0) runtime.setItemRule(slot, new ItemStack(Items.IRON_INGOT));
            else runtime.setFluidRule(slot, new FluidStack(Fluids.WATER, 100));
        }
        runtime.toggleInverted();
        assertTrue(runtime.clear());
        assertFalse(runtime.state().inverted());
        assertEquals(Direction.UP, runtime.front());
        assertEquals(Direction.UP, runtime.second());
        for (int slot = 0; slot < 54; slot++) {
            assertEquals(FilterState.Mode.EMPTY, runtime.state().rule(slot).mode());
            assertTrue(runtime.sample(slot).isEmpty());
            assertTrue(runtime.displayStack(slot).isEmpty());
        }
        assertFalse(runtime.clear());
    }

    @Test void disconnectedAndRemovedHostsCannotCreateItemsOrFluidsOnSimulateOrExecute() {
        var runtime = runtime(FilterProfile.BOTH);
        runtime.toggleInverted();
        for (boolean removed : new boolean[] {false, true}) {
            if (removed) runtime.host().setRemoved();
            for (Direction side : SIDES) {
                var items = runtime.items(side);
                var fluids = runtime.fluids(side);
                for (boolean simulate : new boolean[] {false, true}) {
                    ItemStack input = new ItemStack(Items.IRON_INGOT, 31);
                    assertTrue(ItemStack.matches(input, items.insertItem(0, input, simulate)));
                    assertEquals(31, input.getCount());
                    assertTrue(items.extractItem(0, 31, simulate).isEmpty());
                    var action = simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
                    FluidStack water = new FluidStack(Fluids.WATER, 1234);
                    assertEquals(0, fluids.fill(water, action));
                    assertEquals(1234, water.getAmount());
                    assertTrue(fluids.drain(water, action).isEmpty());
                    assertTrue(fluids.drain(1234, action).isEmpty());
                }
            }
        }
    }
}

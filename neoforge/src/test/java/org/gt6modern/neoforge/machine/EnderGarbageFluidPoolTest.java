// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
import static org.junit.jupiter.api.Assertions.*;

class EnderGarbageFluidPoolTest {
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void simulationHasNoRowsOrDirtyData() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        assertFalse(pool.isDirty());
        assertEquals(500, pool.fill(water(500), SIMULATE));
        assertTrue(pool.drain(100, SIMULATE).isEmpty());
        assertEquals(0, pool.getTanks());
        try (var funnel = pool.openFunnel(() -> true)) {
            assertNotNull(funnel);
            assertEquals(500, funnel.fill(water(500), true));
            assertEquals(0, pool.getTanks());
        }
        assertFalse(pool.isDirty());
    }

    @Test void longSaturationAcceptsAndVoidsExcessWithoutOverflow() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        assertEquals(Long.MAX_VALUE - 10, pool.deposit(water(1), Long.MAX_VALUE - 10));
        assertEquals(1000, pool.fill(water(1000), EXECUTE));
        assertEquals(Long.MAX_VALUE, pool.getQuantityInTank(0));
        pool.setDirty(false);
        assertEquals(1000, pool.fill(water(1000), SIMULATE));
        assertEquals(1000, pool.fill(water(1000), EXECUTE));
        assertEquals(Long.MAX_VALUE, pool.getQuantityInTank(0));
        assertFalse(pool.isDirty(), "Already saturated fill accepts input but changes no persisted quantity");
        assertEquals(Integer.MAX_VALUE, pool.getFluidInTank(0).getAmount());
        assertEquals(Integer.MAX_VALUE, pool.drain(Integer.MAX_VALUE, EXECUTE).getAmount());
        assertEquals(Long.MAX_VALUE - Integer.MAX_VALUE, pool.getQuantityInTank(0));
    }

    @Test void fullComponentsSeparateIdentityAndAllCopiesAreDetached() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        FluidStack original = namedWater("first", 50);
        pool.fill(original, EXECUTE);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("changed input"));
        pool.fill(namedWater("second", 75), EXECUTE);
        CompoundTag custom = new CompoundTag();
        custom.putString("payload", "third");
        FluidStack third = namedWater("first", 20);
        third.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        pool.fill(third, EXECUTE);
        assertEquals(3, pool.getTanks());
        FluidStack read = pool.getFluidInTank(0);
        read.setAmount(9000);
        read.set(DataComponents.CUSTOM_NAME, Component.literal("changed getter"));
        assertEquals(50, pool.getQuantityInTank(0));
        assertEquals(75, pool.drain(namedWater("second", 100), EXECUTE).getAmount());
        assertTrue(pool.getFluidInTank(1).isEmpty());
        assertTrue(pool.drain(original, EXECUTE).isEmpty());
        assertEquals(50, pool.drain(100, EXECUTE).getAmount());
        assertEquals(20, pool.drain(100, EXECUTE).getAmount());
        assertTrue(pool.drain(1, EXECUTE).isEmpty());
    }

    @Test void transferOffersIntMaxOnceAndDebitsOnlyActualAcceptance() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        pool.deposit(water(1), 4_000_000_000L);
        assertEquals(23, pool.transfer(0, offer -> {
            assertEquals(Integer.MAX_VALUE, offer.getAmount());
            offer.setAmount(1);
            assertTrue(pool.drain(500, EXECUTE).isEmpty());
            assertTrue(pool.drain(500, SIMULATE).isEmpty());
            assertEquals(0, pool.fill(water(500), EXECUTE));
            assertEquals(0, pool.deposit(water(1), 500));
            assertEquals(0, pool.transfer(0, ignored -> 100));
            assertNull(pool.openFunnel(() -> true));
            assertNull(pool.openSource(false, () -> true));
            return 23;
        }));
        assertEquals(3_999_999_977L, pool.getQuantityInTank(0));
        assertEquals(0, pool.transfer(0, offer -> 0));
        assertThrows(IllegalStateException.class, () -> pool.transfer(0, offer -> -1));
        assertThrows(IllegalArgumentException.class, () -> pool.transfer(0, offer -> { throw new IllegalArgumentException(); }));
        assertEquals(3_999_999_977L, pool.getQuantityInTank(0));
        assertEquals(1, pool.drain(1, EXECUTE).getAmount());
    }

    @Test void saturatedFunnelRollbackRestoresExactPriorAmountAndInput() {
        for (long amount : new long[] {Long.MAX_VALUE, Long.MAX_VALUE - 3, 400}) {
            EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
            pool.deposit(water(1), amount);
            try (var funnel = pool.openFunnel(() -> true)) {
                assertEquals(1000, funnel.fill(water(1000), false));
                assertEquals(0, pool.fill(water(10), EXECUTE));
                assertTrue(pool.drain(10, EXECUTE).isEmpty());
                assertEquals(1000, funnel.removeExactly(water(1000)).getAmount());
                assertEquals(amount, pool.getQuantityInTank(0));
                assertThrows(IllegalStateException.class, () -> funnel.removeExactly(water(1000)));
            }
            assertEquals(amount, pool.getQuantityInTank(0));
        }
    }

    @Test void failedFunnelContainerDrainRestoresSaturatedPoolThroughRealTransfer() {
        for (boolean throwsFailure : new boolean[] {false, true}) {
            EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
            pool.deposit(water(1), Long.MAX_VALUE - 5);
            try (var target = pool.openFunnel(() -> true)) {
                var container = new FailingContainer(throwsFailure);
                if (throwsFailure) {
                    assertThrows(IllegalStateException.class,
                        () -> FluidFunnelTransfer.transfer(new ItemStack(Items.WATER_BUCKET), container, target));
                } else {
                    assertEquals(0, FluidFunnelTransfer.transfer(new ItemStack(Items.WATER_BUCKET), container, target).transferredMb());
                }
                assertEquals(Long.MAX_VALUE - 5, pool.getQuantityInTank(0));
            }
        }
    }

    @Test void rollbackNewFunnelRowRemovesItButCommittedDrainRetainsEmptyIdentity() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        try (var funnel = pool.openFunnel(() -> true)) {
            assertEquals(1000, funnel.fill(water(1000), false));
            assertThrows(IllegalStateException.class, () -> funnel.removeExactly(water(999)));
            assertEquals(1000, funnel.removeExactly(water(1000)).getAmount());
        }
        assertEquals(0, pool.getTanks());
        pool.fill(water(1000), EXECUTE);
        pool.drain(1000, EXECUTE);
        assertEquals(1, pool.getTanks());
        assertTrue(pool.getFluidInTank(0).isEmpty());
        assertEquals(0, pool.getQuantityInTank(0));
    }

    @Test void sessionsRevalidateForwardOperationsButAllowTheirOwnRollbackAfterInvalidation() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        AtomicBoolean valid = new AtomicBoolean(true);
        try (var funnel = pool.openFunnel(valid::get)) {
            assertEquals(50, funnel.fill(water(50), false));
            valid.set(false);
            assertEquals(0, funnel.fill(water(50), false));
            assertEquals(50, funnel.removeExactly(water(50)).getAmount());
        }
        valid.set(true);
        pool.fill(water(500), EXECUTE);
        FluidTapTransactionalSource retained;
        try (var source = pool.openSource(false, valid::get)) {
            retained = source;
            assertEquals(400, source.drain(400, EXECUTE).getAmount());
            valid.set(false);
            assertTrue(source.drain(100, EXECUTE).isEmpty());
            source.restoreExactly(water(150));
            source.restoreExactly(water(250));
            assertThrows(IllegalStateException.class, () -> source.restoreExactly(water(1)));
            assertEquals(500, pool.getQuantityInTank(0));
        }
        valid.set(true);
        assertTrue(retained.drain(1, EXECUTE).isEmpty());
        assertThrows(IllegalStateException.class, () -> retained.restoreExactly(water(1)));
        assertEquals(500, pool.drain(1000, EXECUTE).getAmount());
    }

    @Test void tapAndNozzlePreferTheirPhaseThenFallBackInInsertionOrder() {
        FluidStack gas = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:nitrogen")).get(), 1000);
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        pool.fill(gas, EXECUTE);
        pool.fill(water(2000), EXECUTE);
        try (var tap = pool.openSource(false, () -> true)) {
            assertTrue(tap.drain(1, SIMULATE).is(Fluids.WATER));
            assertEquals(2000, tap.drain(2000, EXECUTE).getAmount());
        }
        try (var tap = pool.openSource(false, () -> true)) {
            assertTrue(FluidStack.isSameFluidSameComponents(gas, tap.drain(1, SIMULATE)));
        }
        pool.fill(water(300), EXECUTE);
        try (var nozzle = pool.openSource(true, () -> true)) {
            assertTrue(FluidStack.isSameFluidSameComponents(gas, nozzle.drain(1, SIMULATE)));
            assertEquals(1000, nozzle.drain(1000, EXECUTE).getAmount());
        }
        try (var nozzle = pool.openSource(true, () -> true)) {
            assertTrue(nozzle.drain(1, SIMULATE).is(Fluids.WATER));
        }
    }

    @Test void sourceTypedDrainAndRollbackMatchFullComponentsAndExactOutstanding() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        pool.fill(namedWater("first", 700), EXECUTE);
        pool.fill(namedWater("second", 900), EXECUTE);
        try (var source = pool.openSource(false, () -> true)) {
            assertTrue(source.drain(water(1000), EXECUTE).isEmpty());
            assertEquals(600, source.drain(namedWater("second", 600), EXECUTE).getAmount());
            assertEquals(300, pool.getQuantityInTank(1));
            assertEquals(0, pool.fill(water(1), SIMULATE));
            assertThrows(IllegalStateException.class, () -> source.restoreExactly(namedWater("first", 600)));
            assertThrows(IllegalStateException.class, () -> source.restoreExactly(namedWater("second", 601)));
            source.restoreExactly(namedWater("second", 400));
            assertEquals(700, pool.getQuantityInTank(1));
        }
        assertEquals(700, pool.getQuantityInTank(0));
        assertEquals(700, pool.getQuantityInTank(1));
    }

    @Test void versionedPersistencePreservesLongComponentsOrderAndCompactsEmptyRows() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        pool.deposit(namedWater("first", 1), Long.MAX_VALUE - 7);
        pool.fill(namedWater("empty", 10), EXECUTE);
        pool.drain(namedWater("empty", 10), EXECUTE);
        pool.fill(namedWater("third", 123), EXECUTE);
        CompoundTag saved = pool.save(new CompoundTag(), REGISTRIES);
        assertEquals(EnderGarbageFluidPool.SCHEMA_VERSION, saved.getInt("version"));
        assertEquals(3, saved.getList("entries", Tag.TAG_COMPOUND).size());
        EnderGarbageFluidPool restored = EnderGarbageFluidPool.load(saved, REGISTRIES);
        assertEquals(2, restored.getTanks());
        assertFalse(restored.isDirty());
        assertEquals(Long.MAX_VALUE - 7, restored.getQuantityInTank(0));
        assertEquals(123, restored.getQuantityInTank(1));
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater("first", 1), restored.getFluidInTank(0)));
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater("third", 1), restored.getFluidInTank(1)));
        saved.putInt("version", 200);
        assertEquals(0, EnderGarbageFluidPool.load(saved, REGISTRIES).getTanks());
    }

    @Test void loadRejectsInvalidRowsAndMergesDuplicateIdentityWithoutOverflow() {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        pool.deposit(water(1), Long.MAX_VALUE - 3);
        CompoundTag saved = pool.save(new CompoundTag(), REGISTRIES);
        var rows = saved.getList("entries", Tag.TAG_COMPOUND);
        CompoundTag duplicate = rows.getCompound(0).copy();
        duplicate.putLong("quantity", 100);
        rows.add(duplicate);
        CompoundTag invalid = duplicate.copy();
        invalid.putLong("quantity", -1);
        rows.add(invalid);
        rows.add(new CompoundTag());
        EnderGarbageFluidPool restored = EnderGarbageFluidPool.load(saved, REGISTRIES);
        assertEquals(1, restored.getTanks());
        assertEquals(Long.MAX_VALUE, restored.getQuantityInTank(0));
    }

    private static FluidStack water(int amount) { return new FluidStack(Fluids.WATER, amount); }
    private static FluidStack namedWater(String name, int amount) {
        FluidStack fluid = water(amount);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return fluid;
    }
    private static final class FailingContainer implements IFluidHandlerItem {
        private final boolean fail;
        private FailingContainer(boolean fail) { this.fail = fail; }
        @Override public ItemStack getContainer() { return new ItemStack(Items.WATER_BUCKET); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return water(1000); }
        @Override public int getTankCapacity(int tank) { return 1000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack stack, FluidAction action) { return stack.getAmount(); }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return drain(stack.getAmount(), action); }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (action.simulate()) return water(Math.min(amount, 1000));
            if (fail) throw new IllegalStateException("Fixture container failed its execute drain");
            return FluidStack.EMPTY;
        }
    }
}

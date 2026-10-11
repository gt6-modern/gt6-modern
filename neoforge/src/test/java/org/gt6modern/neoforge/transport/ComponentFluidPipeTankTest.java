// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.RegistryAccess;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.junit.jupiter.api.Test;

final class ComponentFluidPipeTankTest {

    private static final HolderLookup.Provider PROVIDER =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static FluidStack water(String name, int amount) {
        FluidStack stack = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amount);
        if (name != null) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
        return stack;
    }

    private static ComponentFluidPipeTank tank(long cap) {
        return new ComponentFluidPipeTank(cap, () -> {}, s -> true);
    }

    @Test
    void namedIdentityGettersAreCopiesAndSimulationUnchanged() {
        ComponentFluidPipeTank t = tank(1000);
        FluidStack in = water("alpha", 40);
        assertEquals(40, t.fill(in, FluidAction.EXECUTE));
        assertEquals(40, t.storedAmount());

        FluidStack got = t.getFluidInTank(0);
        assertEquals("alpha", got.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(40, got.getAmount());

        // getter returns a copy: mutating it must not affect stored identity
        got.set(DataComponents.CUSTOM_NAME, Component.literal("beta"));
        FluidStack again = t.getFluidInTank(0);
        assertEquals("alpha", again.get(DataComponents.CUSTOM_NAME).getString());

        // beta has a different component: rejected, no mixing
        assertEquals(0, t.fill(water("beta", 10), FluidAction.EXECUTE));
        assertEquals("alpha", t.getFluidInTank(0).get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(40, t.storedAmount());

        // simulate drains nothing
        FluidStack sim = t.drain(30, FluidAction.SIMULATE);
        assertEquals(30, sim.getAmount());
        assertEquals("alpha", sim.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(40, t.storedAmount());
    }

    @Test
    void threeCallOverflowSaveLoadDrainExact() {
        long cap = 2L * Integer.MAX_VALUE + 7L;
        ComponentFluidPipeTank t = tank(cap);
        FluidStack unit = water(null, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, t.fill(unit, FluidAction.EXECUTE));
        assertEquals(Integer.MAX_VALUE, t.fill(unit, FluidAction.EXECUTE));
        assertEquals(7, t.fill(water(null, 7), FluidAction.EXECUTE));
        assertEquals(cap, t.storedAmount());

        CompoundTag saved = t.save(PROVIDER);
        ComponentFluidPipeTank loaded = tank(cap);
        loaded.load(saved, PROVIDER);
        assertEquals(cap, loaded.storedAmount());

        long total = 0L;
        for (int i = 0; i < 3; i++) {
            int want = i < 2 ? Integer.MAX_VALUE : 7;
            FluidStack d = loaded.drain(want, FluidAction.EXECUTE);
            assertEquals(want, d.getAmount());
            total += d.getAmount();
        }
        assertEquals(cap, total);
        assertEquals(0L, loaded.storedAmount());
        assertTrue(loaded.getFluidInTank(0).isEmpty());
    }

    @Test
    void originalPreservedOnRejectedLoads() {
        ComponentFluidPipeTank t = tank(100);
        assertEquals(100, t.fill(water("alpha", 100), FluidAction.EXECUTE));

        // malformed schema type
        CompoundTag badSchema = new CompoundTag();
        badSchema.putString("schema_version", "x");
        assertThrows(IllegalArgumentException.class, () -> t.load(badSchema, PROVIDER));

        // string amount
        CompoundTag badAmount = new CompoundTag();
        badAmount.putInt("schema_version", 1);
        badAmount.putString("amount_mb", "5");
        assertThrows(IllegalArgumentException.class, () -> t.load(badAmount, PROVIDER));

        // wrong contents type
        CompoundTag badContents = new CompoundTag();
        badContents.putInt("schema_version", 1);
        badContents.putLong("amount_mb", 1);
        badContents.putString("contents", "nope");
        assertThrows(IllegalArgumentException.class, () -> t.load(badContents, PROVIDER));

        // excessive amount
        CompoundTag excessive = new CompoundTag();
        excessive.putInt("schema_version", 1);
        excessive.putLong("amount_mb", 101);
        assertThrows(IllegalArgumentException.class, () -> t.load(excessive, PROVIDER));

        // original state intact
        assertEquals(100, t.storedAmount());
        assertEquals("alpha", t.getFluidInTank(0).get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void legacyMigrationAndRejections() {
        // schema1 alone empties
        ComponentFluidPipeTank empty = tank(100);
        assertEquals(100, empty.fill(water("alpha", 100), FluidAction.EXECUTE));
        CompoundTag schemaOnly = new CompoundTag();
        schemaOnly.putInt("schema_version", 1);
        empty.loadLegacy(schemaOnly);
        assertEquals(0L, empty.storedAmount());
        assertTrue(empty.getFluidInTank(0).isEmpty());

        // actual schema1 legacy water amount250 migrates
        ComponentFluidPipeTank legacy = tank(1000);
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putString("fluid_id", "minecraft:water");
        tag.putLong("amount_mb", 250);
        legacy.loadLegacy(tag);
        assertEquals(250L, legacy.storedAmount());
        assertEquals(250, legacy.getFluidInTank(0).getAmount());

        // missing schema rejects
        ComponentFluidPipeTank a = tank(100);
        assertThrows(IllegalArgumentException.class, () -> a.loadLegacy(new CompoundTag()));

        // partial id/amount rejects
        ComponentFluidPipeTank b = tank(100);
        CompoundTag partial = new CompoundTag();
        partial.putInt("schema_version", 1);
        partial.putString("fluid_id", "minecraft:water");
        assertThrows(IllegalArgumentException.class, () -> b.loadLegacy(partial));
    }

    @Test
    void transactionMoveExactAndIdentity() {
        ComponentFluidPipeTank source = tank(1000);
        FluidStack alpha = water("alpha", 500);
        source.fill(alpha, FluidAction.EXECUTE);
        FluidTank dest = new FluidTank(1000) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (action.simulate()) {
                    return Math.min(resource.getAmount(), 300);
                }
                return super.fill(resource.copyWithAmount(Math.min(resource.getAmount(), 100)), action);
            }
        };
        try (ComponentFluidPipeTank.TransferSession session = source.openTransfer()) {
            TransactionalFluidTransfer.move(session, dest, 300);
        }
        assertEquals(100, dest.getFluidAmount());
        assertEquals(400, source.storedAmount());
        assertEquals(100, dest.getFluid().getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(alpha, dest.getFluid()));
        
    }

    @Test
    void targetCallbackFlipsPolicyAndRollsBack() {
        boolean[] allow = {true};
        ComponentFluidPipeTank source = new ComponentFluidPipeTank(1000, () -> {}, s -> allow[0]);
        FluidStack alpha = water("alpha", 500);
        source.fill(alpha, FluidAction.EXECUTE);
        FluidTank dest = new FluidTank(1000) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (action.simulate()) {
                    return resource.getAmount();
                }
                assertEquals(0, source.fill(water("alpha", 10), FluidAction.EXECUTE));
                assertTrue(source.drain(10, FluidAction.EXECUTE).isEmpty());
                allow[0] = false;
                return 0;
            }
        };
        try (ComponentFluidPipeTank.TransferSession session = source.openTransfer()) {
            assertEquals(0, TransactionalFluidTransfer.move(session, dest, 300));
        }
        assertTrue(FluidStack.isSameFluidSameComponents(alpha, source.getFluidInTank(0)));
        assertEquals(500, source.storedAmount());
        assertEquals(0, dest.getFluidAmount());
        
    }

    @Test
    void sessionSimulateNoOutstandingAndRollback() {
        ComponentFluidPipeTank t = tank(Long.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, t.fill(water(null, Integer.MAX_VALUE), FluidAction.EXECUTE));
        assertEquals(Integer.MAX_VALUE, t.fill(water(null, Integer.MAX_VALUE), FluidAction.EXECUTE));

        try (ComponentFluidPipeTank.TransferSession s = t.openTransfer()) {
            // simulate drain creates no outstanding
            FluidStack sim = s.drain(100, FluidAction.SIMULATE);
            assertEquals(100, sim.getAmount());
            assertEquals(0, s.fill(water(null, 100), FluidAction.EXECUTE));

            // two real intMAX drains
            FluidStack d1 = s.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
            assertEquals(Integer.MAX_VALUE, d1.getAmount());
            FluidStack d2 = s.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
            assertEquals(Integer.MAX_VALUE, d2.getAmount());
            assertEquals(0L, t.storedAmount());

            // rollback both
            assertEquals(Integer.MAX_VALUE, s.fill(water(null, Integer.MAX_VALUE), FluidAction.EXECUTE));
            assertEquals(Integer.MAX_VALUE, s.fill(water(null, Integer.MAX_VALUE), FluidAction.EXECUTE));
            assertEquals(2L * Integer.MAX_VALUE, t.storedAmount());

            // ordinary fill rejected while session open
            assertEquals(0, t.fill(water(null, 10), FluidAction.EXECUTE));
        }

        // after close ordinary fill works
        assertEquals(10, t.fill(water(null, 10), FluidAction.EXECUTE));
    }

    @Test
    void staleSessionRejectedAndSecondOpenFails() {
        ComponentFluidPipeTank t = tank(1000);
        assertEquals(500, t.fill(water("alpha", 500), FluidAction.EXECUTE));

        ComponentFluidPipeTank.TransferSession first = t.openTransfer();
        assertThrows(IllegalStateException.class, t::openTransfer);

        // active-session load rejected (load checks activeSession)
        CompoundTag tag = t.save(PROVIDER);
        assertThrows(IllegalStateException.class, () -> t.load(tag, PROVIDER));

        first.close();

        // close releases: new session openable, stale session drained rejected
        assertTrue(first.drain(10, FluidAction.EXECUTE).isEmpty());
        ComponentFluidPipeTank.TransferSession second = t.openTransfer();
        assertNotNull(second);
        second.close();
    }
    @Test
    void finalSimulationGateClosurePreventsExecuteDrain() {
        boolean[] gate = {true};
        ComponentFluidPipeTank source = tank(1000);
        source.fill(water("water", 500), FluidAction.EXECUTE);

        FluidTank target = new FluidTank(1000) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (action.simulate()) {
                    gate[0] = false;
                    return resource.getAmount();
                }
                return super.fill(resource, action);
            }
        };

        ComponentFluidPipeTank.TransferSession session = source.openTransfer(() -> gate[0]);

        assertEquals(0, TransactionalFluidTransfer.move(session, target, 300));
        assertEquals(0, target.getFluidAmount());

        assertEquals(500, source.storedAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(source.getFluidInTank(0),
            water("water", 500)));

        session.close();
        assertFalse(session.isActive());
        assertEquals(1, source.fill(water("water", 1), FluidAction.EXECUTE));
    }

    @Test
    void executeGateClosureStillRestoresShortfall() {
        ComponentFluidPipeTank source = tank(1000);
        source.fill(water("water", 500), FluidAction.EXECUTE);
        boolean[] gate = {true};

        FluidTank target = new FluidTank(1000) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (action.simulate()) {
                    return resource.getAmount();
                }
                gate[0] = false;
                return super.fill(
                    resource.copyWithAmount(Math.min(100, resource.getAmount())),
                    action);
            }
        };

        ComponentFluidPipeTank.TransferSession session = source.openTransfer(() -> gate[0]);

        assertEquals(100, TransactionalFluidTransfer.move(session, target, 300));

        assertEquals(400, source.storedAmount());
        assertEquals(100, target.getFluidAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(source.getFluidInTank(0),
            water("water", 400)));
        assertTrue(FluidStack.isSameFluidSameComponents(target.getFluid(),
            water("water", 100)));

        session.close();
        assertFalse(session.isActive());
        assertEquals(1, source.fill(water("water", 1), FluidAction.EXECUTE));
    }

}

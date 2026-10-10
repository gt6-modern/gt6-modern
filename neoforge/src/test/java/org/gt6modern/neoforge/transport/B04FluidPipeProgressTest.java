// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CatalogFluidPipeRuntime} storage / persistence / telemetry.
 */
class B04FluidPipeProgressTest {

    private static RegistryAccess regs() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static SideAttachmentComponent attachments() {
        return new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
    }

    private static CatalogFluidPipeRuntime fresh(TransportCatalogEntry def) {
        return new CatalogFluidPipeRuntime(def, attachments(), () -> {}, () -> false);
    }

    private static TransportCatalogEntry def(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow();
    }

    @Test
    void sameEpochFixtureRetainsReadingWithoutMutatingSavedState() {
        TransportCatalogEntry d = def(26125);
        CatalogFluidPipeRuntime rt = fillAllChannels(d, "fixture", 100);
        CompoundTag fixture = rt.save(regs());
        fixture.putLong("last_flow_game_time", 777L);
        fixture.putLong("transferred_amount", 9000L);

        CatalogFluidPipeRuntime reloaded = fresh(d);
        reloaded.load(fixture, regs());
        for (int i = 0; i < 5; i++) {
            assertEquals(9000L, reloaded.progressReading().value());
        }
        assertEquals(fixture, reloaded.save(regs()), "progress reads must not mutate saved state");
    }

    private static FluidStack namedWater(String name, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static CatalogFluidPipeRuntime fillAllChannels(TransportCatalogEntry d, String name, int perChannel) {
        CatalogFluidPipeRuntime rt = fresh(d);
        IFluidHandler h = rt.fluidHandler(null);
        int channels = d.channelCount();
        for (int c = 0; c < channels; c++) {
            int filled = h.fill(namedWater(name + "-" + c, perChannel), IFluidHandler.FluidAction.EXECUTE);
            assertTrue(filled > 0, "channel " + c + " should accept fill");
            assertEquals(perChannel, rt.storedAmount(c), "channel " + c + " stored amount");
        }
        return rt;
    }

    // ------------------------------------------------------------------
    // Catalog definitions and progress reading
    // ------------------------------------------------------------------

    @Test
    void allActualFluidDefinitionsConstructFreshAndAtChannelMax() {
        List<TransportCatalogEntry> defs = CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE);
        assertFalse(defs.isEmpty(), "catalog must expose FLUID_PIPE definitions");
        for (TransportCatalogEntry d : defs) {
            assertTrue(d.capacity() > 0L, "capacity > 0 for legacy " + d.legacyId());
            int ch = d.channelCount();
            assertTrue(ch == 1 || ch == 4 || ch == 9, "channel count " + ch);
            CatalogFluidPipeRuntime rt = fresh(d);
            assertEquals(ch, rt.fluidHandler(null).getTanks());
            assertEquals(0L, rt.progressReading().value(), "fresh counter zero");
            assertEquals(Math.multiplyExact(d.capacity(), (long) ch), rt.progressReading().max());
            for (int c = 0; c < ch; c++) {
                assertEquals(0L, rt.storedAmount(c));
                assertEquals(d.capacity(), rt.channel(c).capacity());
            }
        }
    }

    @Test
    void progressReadingReflectsPersistedCounterUnclamped() {
        TransportCatalogEntry d = def(26125);
        CatalogFluidPipeRuntime rt = fresh(d);
        assertEquals(0L, rt.progressReading().value(), "fresh counter zero");
        saveCounter(rt, 6_000_000_000L);
        assertEquals(6_000_000_000L, rt.progressReading().value());
        saveCounter(rt, d.capacity() * d.channelCount() + 1_000L);
        assertTrue(rt.progressReading().value() > rt.progressReading().max(), "counter not clamped");
    }

    private static void saveCounter(CatalogFluidPipeRuntime rt, long counter) {
        CompoundTag tag = rt.save(regs());
        tag.putLong("transferred_amount", counter);
        rt.load(tag, regs());
    }

    // ------------------------------------------------------------------
    // Getter purity across all definitions
    // ------------------------------------------------------------------

    @Test
    void gettersDoNotInvokeChangedCallbackForAllDefinitions() {
        for (TransportCatalogEntry d : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            AtomicInteger calls = new AtomicInteger();
            CatalogFluidPipeRuntime rt = new CatalogFluidPipeRuntime(d, attachments(), calls::incrementAndGet, () -> false);
            CompoundTag before = rt.save(regs());
            int rounds = 3 + d.channelCount();
            for (int i = 0; i < rounds; i++) {
                rt.storedAmount(0);
                rt.channel(0);
                rt.fluidHandler(null);
                rt.fluidHandler(Direction.NORTH);
                assertNotNull(rt.progressReading());
            }
            CompoundTag after = rt.save(regs());
            assertEquals(before, after, "reads must not mutate saved state for legacy " + d.legacyId());
            assertEquals(0, calls.get(), "read-only getters must not trigger changed for legacy " + d.legacyId());
        }
    }

    // ------------------------------------------------------------------
    // Inbound fill / external drain accounting (does not touch counter)
    // ------------------------------------------------------------------

    @Test
    void inboundFillsAndExternalDrainsDoNotCountTowardProgress() {
        for (int legacyId : new int[] {26122, 26125, 26126}) {
            TransportCatalogEntry d = def(legacyId);
            CatalogFluidPipeRuntime rt = fillAllChannels(d, "inbound", 200);
            assertEquals(0L, rt.progressReading().value(), "fills must not touch counter for legacy " + legacyId);

            IFluidHandler h = rt.fluidHandler(null);
            h.fill(namedWater("inbound-0", 50), IFluidHandler.FluidAction.SIMULATE);
            h.drain(namedWater("inbound-0", 50), IFluidHandler.FluidAction.SIMULATE);
            h.drain(10, IFluidHandler.FluidAction.SIMULATE);
            assertEquals(0L, rt.progressReading().value(), "simulations must not touch counter for legacy " + legacyId);

            FluidStack drainedStack = h.drain(namedWater("inbound-0", 50), IFluidHandler.FluidAction.EXECUTE);
            assertEquals(50, drainedStack.getAmount(), "executed stack drain amount for legacy " + legacyId);
            int drainedAmt = h.drain(10, IFluidHandler.FluidAction.EXECUTE).getAmount();
            assertEquals(10, drainedAmt, "executed amount drain for legacy " + legacyId);
            assertEquals(0L, rt.progressReading().value(), "external drains must not touch counter for legacy " + legacyId);

            AtomicBoolean unavailable = new AtomicBoolean(true);
            CatalogFluidPipeRuntime rt2 = new CatalogFluidPipeRuntime(d, attachments(), () -> {}, unavailable::get);
            IFluidHandler h2 = rt2.fluidHandler(null);
            assertEquals(0, h2.fill(namedWater("blocked", 100), IFluidHandler.FluidAction.EXECUTE), "unavailable rejects fill for legacy " + legacyId);
            assertEquals(0L, rt2.progressReading().value());
        }
    }

    // ------------------------------------------------------------------
    // Persistence roundtrip
    // ------------------------------------------------------------------

    @Test
    void v2RoundtripPreservesFilledTanksMasksAndCounter() {
        TransportCatalogEntry d = def(26125);
        CatalogFluidPipeRuntime rt = fillAllChannels(d, "roundtrip", 150);
        CompoundTag tag = rt.save(regs());
        tag.putLong("transferred_amount", 4_000_000_000L);
        tag.putLong("last_flow_game_time", 12345L);
        ListTag channels = tag.getList("channels", Tag.TAG_COMPOUND);
        CompoundTag first = channels.getCompound(0);
        first.putInt("received_from", 0b101);
        channels.set(0, first);

        CatalogFluidPipeRuntime reloaded = fresh(d);
        reloaded.load(tag, regs());
        CompoundTag again = reloaded.save(regs());
        assertEquals(tag, again, "complete reloaded tag must match fixture");
        assertEquals(2, again.getInt("schema"), "schema must be 2 after roundtrip");
        assertTrue(again.contains("transferred_amount", Tag.TAG_LONG), "transferred_amount must be TAG_LONG");
    }

    @Test
    void v1SaveWithoutCounterUpgradesOverExistingRuntime() {
        TransportCatalogEntry d = def(26125);
        CatalogFluidPipeRuntime v1 = fillAllChannels(d, "v1", 120);
        CompoundTag v1Tag = v1.save(regs());
        v1Tag.putInt("schema", 1);
        v1Tag.remove("transferred_amount");
        v1Tag.putLong("last_flow_game_time", 4242L);
        ListTag channels = v1Tag.getList("channels", Tag.TAG_COMPOUND);
        CompoundTag first = channels.getCompound(0);
        first.putInt("received_from", 0b111);
        channels.set(0, first);

        CatalogFluidPipeRuntime survivor = fresh(d);
        saveCounter(survivor, 5_000_000_000L);
        survivor.load(v1Tag.copy(), regs());
        assertEquals(0L, survivor.progressReading().value(), "v1 load resets counter");
        CompoundTag upgraded = survivor.save(regs());

        CompoundTag expected = v1Tag.copy();
        expected.putInt("schema", 2);
        expected.putLong("transferred_amount", 0L);
        assertEquals(expected, upgraded, "upgrade preserves tanks/masks/epoch");
    }

    // ------------------------------------------------------------------
    // Invalid version2 and atomic rejection
    // ------------------------------------------------------------------

    @Test
    void invalidLoadsRejectAtomicallyOnSameSurvivor() {
        TransportCatalogEntry d = def(26125);
        CatalogFluidPipeRuntime survivor = fillAllChannels(d, "survivor", 130);
        saveCounter(survivor, 7_000_000_000L);
        CompoundTag withEpoch = survivor.save(regs());
        withEpoch.putLong("last_flow_game_time", 5000L);
        survivor.load(withEpoch, regs());
        CompoundTag baseline = survivor.save(regs());

        CompoundTag missing = baseline.copy();
        missing.remove("transferred_amount");
        assertThrows(IllegalArgumentException.class, () -> survivor.load(missing, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after missing");

        CompoundTag wrongInt = baseline.copy();
        wrongInt.putInt("transferred_amount", 5);
        assertThrows(IllegalArgumentException.class, () -> survivor.load(wrongInt, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after wrong type");

        CompoundTag wrongString = baseline.copy();
        wrongString.putString("transferred_amount", "5");
        assertThrows(IllegalArgumentException.class, () -> survivor.load(wrongString, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after wrong string");

        CompoundTag negative = baseline.copy();
        negative.putLong("transferred_amount", -1L);
        assertThrows(IllegalArgumentException.class, () -> survivor.load(negative, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after negative");

        CompoundTag schema99 = baseline.copy();
        schema99.putInt("schema", 99);
        assertThrows(IllegalArgumentException.class, () -> survivor.load(schema99, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after unknown schema");

        CompoundTag badTank = baseline.copy();
        badTank.putLong("transferred_amount", 42L);
        badTank.putLong("last_flow_game_time", 4242L);
        ListTag chans1 = badTank.getList("channels", Tag.TAG_COMPOUND);
        CompoundTag last1 = chans1.getCompound(chans1.size() - 1);
        last1.remove("tank");
        chans1.set(chans1.size() - 1, last1);
        assertThrows(IllegalArgumentException.class, () -> survivor.load(badTank, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after bad tank");

        CompoundTag badMask = baseline.copy();
        badMask.putLong("transferred_amount", 43L);
        badMask.putLong("last_flow_game_time", 4343L);
        ListTag chans2 = badMask.getList("channels", Tag.TAG_COMPOUND);
        CompoundTag last2 = chans2.getCompound(chans2.size() - 1);
        last2.putInt("received_from", 999);
        chans2.set(chans2.size() - 1, last2);
        assertThrows(IllegalArgumentException.class, () -> survivor.load(badMask, regs()));
        assertEquals(baseline, survivor.save(regs()), "atomic after bad mask");
    }

}

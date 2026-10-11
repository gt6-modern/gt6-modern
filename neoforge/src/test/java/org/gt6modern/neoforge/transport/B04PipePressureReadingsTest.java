// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Real-catalog pressure reading tests for {@link CatalogFluidPipeRuntime} and
 * its public host hook {@link CatalogTransportBlockEntity#pressureReading()}.
 */
class B04PipePressureReadingsTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final int SINGLE_ID = 26604;   // 1 channel, cap 24B
    private static final int QUAD_ID = 26605;     // 4 channels, cap 6B each
    private static final int NONUPLE_ID = 26606;  // 9 channels, cap 2B each

    private static CatalogFluidPipeRuntime runtime(int id) {
        return new CatalogFluidPipeRuntime(
                CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow(),
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}),
                () -> {},
                () -> false);
    }

    private static FluidStack fluid(Fluid which, String name, int n) {
        FluidStack stack = new FluidStack(which, n);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static List<TransportCatalogEntry> fluidPipes() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE);
    }

    private static CatalogTransportBlockEntity hostEntity(int legacyId) {
        CatalogTransportBlock block = Gt6Blocks.catalogTransportBlocks().values().stream()
                .map(supplier -> (CatalogTransportBlock) supplier.get())
                .filter(b -> b.definition().kind() == TransportKind.FLUID_PIPE)
                .filter(b -> b.definition().legacyId() == legacyId)
                .findFirst().orElseThrow();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static void fillAllChannels(CatalogFluidPipeRuntime rt, int perChannel) {
        IFluidHandler handler = rt.fluidHandler(null);
        int channels = rt.definition().channelCount();
        for (int i = 0; i < channels; i++) {
            Fluid which = (i % 2 == 0) ? Fluids.WATER : Fluids.LAVA;
            assertEquals(perChannel, handler.fill(
                    fluid(which, "ch" + i, perChannel), IFluidHandler.FluidAction.EXECUTE),
                    "fill ch" + i);
        }
    }

    private static void assertAllChannelIdentities(CatalogFluidPipeRuntime rt, int perChannel) {
        IFluidHandler handler = rt.fluidHandler(null);
        int channels = rt.definition().channelCount();
        for (int i = 0; i < channels; i++) {
            Fluid which = (i % 2 == 0) ? Fluids.WATER : Fluids.LAVA;
            FluidStack inTank = handler.getFluidInTank(i);
            assertEquals(perChannel, inTank.getAmount(), "amount ch" + i);
            assertTrue(FluidStack.isSameFluidSameComponents(
                    fluid(which, "ch" + i, perChannel), inTank), "fluid ch" + i);
            assertEquals("ch" + i,
                    inTank.get(DataComponents.CUSTOM_NAME).getString(), "name ch" + i);
        }
    }

    // ------------------------------------------------------------------
    // 1/4/9 channels: fill 600 each, sum n*600, /1000 and /1000000 crossings.
    // ------------------------------------------------------------------

    @Test
    void singleFourNineChannelSumAndScalingCrossings() {
        // 1 channel: 600 water, crossing below /1000.
        CatalogFluidPipeRuntime single = runtime(SINGLE_ID);
        assertEquals(1, single.definition().channelCount());
        assertEquals(24_000_000_000L, single.definition().capacity());
        assertEquals(0L, single.pressureReading().value());
        fillAllChannels(single, 600);
        assertAllChannelIdentities(single, 600);
        SensorReading s = single.pressureReading();
        assertEquals(600L, s.value());
        assertEquals(600L / 1000L, s.value() / 1000L);
        assertEquals(600L / 1_000_000L, s.value() / 1_000_000L);
        assertEquals(24_000_000_000L, s.max());

        // 4 channels: water "a" 600 on ch0, lava "b" 600 on ch1 -> /1000 crossing.
        CatalogFluidPipeRuntime quad = runtime(QUAD_ID);
        assertEquals(4, quad.definition().channelCount());
        assertEquals(6_000_000_000L, quad.definition().capacity());
        IFluidHandler qh = quad.fluidHandler(null);
        assertEquals(600, qh.fill(fluid(Fluids.WATER, "a", 600), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(600, qh.fill(fluid(Fluids.LAVA, "b", 600), IFluidHandler.FluidAction.EXECUTE));
        SensorReading quadCrossed = quad.pressureReading();
        assertEquals(1200L, quadCrossed.value());
        assertEquals(1L, quadCrossed.value() / 1000L);
        assertEquals(24_000_000_000L, quadCrossed.max());
        assertTrue(FluidStack.isSameFluidSameComponents(
                fluid(Fluids.WATER, "a", 600), qh.getFluidInTank(0)));
        assertTrue(FluidStack.isSameFluidSameComponents(
                fluid(Fluids.LAVA, "b", 600), qh.getFluidInTank(1)));

        // 9 channels: 600 each -> 5400 raw, assert n*600 exactly.
        CatalogFluidPipeRuntime nine = runtime(NONUPLE_ID);
        assertEquals(9, nine.definition().channelCount());
        assertEquals(2_000_000_000L, nine.definition().capacity());
        fillAllChannels(nine, 600);
        assertAllChannelIdentities(nine, 600);
        SensorReading n = nine.pressureReading();
        assertEquals(9 * 600L, n.value());
        assertEquals(18_000_000_000L, n.max());
    }

    @Test
    void millionBoundaryCrossingAcrossTwoChannels() {
        CatalogFluidPipeRuntime quadro = runtime(QUAD_ID);
        IFluidHandler qh = quadro.fluidHandler(null);
        assertEquals(600_000, qh.fill(fluid(Fluids.WATER, "a", 600_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(600_000, qh.fill(fluid(Fluids.LAVA, "b", 600_000), IFluidHandler.FluidAction.EXECUTE));
        SensorReading qr = quadro.pressureReading();
        assertEquals(1_200_000L, qr.value());
        assertEquals(1L, qr.value() / 1_000_000L);
        assertEquals(1L, qr.value() / 1000L / 1000L);
        assertEquals(24_000_000_000L, qr.max());

        CatalogFluidPipeRuntime nine = runtime(NONUPLE_ID);
        IFluidHandler nh = nine.fluidHandler(null);
        assertEquals(600_000, nh.fill(fluid(Fluids.WATER, "a", 600_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(600_000, nh.fill(fluid(Fluids.LAVA, "b", 600_000), IFluidHandler.FluidAction.EXECUTE));
        SensorReading nr = nine.pressureReading();
        assertEquals(1_200_000L, nr.value());
        assertEquals(1L, nr.value() / 1_000_000L);
        assertEquals(18_000_000_000L, nr.max());
    }

    // ------------------------------------------------------------------
    // Catalog-wide maxima consistency for all 280 fluid-pipe entries.
    // ------------------------------------------------------------------

    @Test
    void everyFluidPipeEntryMaxMatchesRuntimeMultiplyingExactly() {
        List<TransportCatalogEntry> entries = fluidPipes();
        assertEquals(280, entries.size());

        long maxAggregate = 0L;
        for (TransportCatalogEntry entry : entries) {
            assertTrue(entry.capacity() > 0L, "capacity positive " + entry.legacyId());
            int channels = entry.channelCount();
            assertTrue(channels == 1 || channels == 4 || channels == 9,
                    "channel count " + channels + " for " + entry.legacyId());

            CatalogFluidPipeRuntime rt = runtime(entry.legacyId());
            assertEquals(channels, rt.definition().channelCount());
            long expectedMax = Math.multiplyExact(entry.capacity(), (long) channels);
            SensorReading reading = rt.pressureReading();
            assertEquals(0L, reading.value());
            assertEquals(expectedMax, reading.max());
            maxAggregate = Math.max(maxAggregate, expectedMax);
        }
        assertEquals(24_000_000_000L, maxAggregate);
    }

    // ------------------------------------------------------------------
    // High-capacity > Integer.MAX_VALUE: raw reads exceed clamped handler.
    // ------------------------------------------------------------------

    @Test
    void highCapacityRawExactDrainConservedAndSimulateNoMutation() {
        CatalogFluidPipeRuntime rt = runtime(SINGLE_ID);
        IFluidHandler handler = rt.fluidHandler(null);

        long total = 0L;
        // Fill the real 24B capacity in int batch sizes, checking raw after each step.
        while (total < 24_000_000_000L) {
            int batch = (int) Math.min(Integer.MAX_VALUE, 24_000_000_000L - total);
            assertEquals(batch, handler.fill(
                    fluid(Fluids.WATER, "long", batch),
                    IFluidHandler.FluidAction.EXECUTE),
                    "fill batch at total " + total);
            total += batch;
            assertEquals(total, rt.pressureReading().value(), "raw after fill total " + total);
        }
        assertEquals(24_000_000_000L, total);

        SensorReading full = rt.pressureReading();
        assertEquals(24_000_000_000L, full.value());
        assertEquals(24_000_000_000L, full.max());
        assertTrue(full.value() > Integer.MAX_VALUE);
        // Handler view is clamped to int.
        assertEquals(Integer.MAX_VALUE, handler.getFluidInTank(0).getAmount());

        // Simulate fill and drain must not mutate raw reading or persisted state.
        CompoundTag beforeSimulate = rt.save(REGISTRIES);
        assertEquals(0, handler.fill(fluid(Fluids.WATER, "long", 1000), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(24_000_000_000L, rt.pressureReading().value());
        assertEquals(beforeSimulate, rt.save(REGISTRIES));

        long simulated = handler.drain(1000, IFluidHandler.FluidAction.SIMULATE).getAmount();
        assertEquals(1000L, simulated);
        assertEquals(24_000_000_000L, rt.pressureReading().value());
        assertEquals(beforeSimulate, rt.save(REGISTRIES));

        // Drain conservation: exact drains return to zero.
        long drained = 0L;
        while (drained < total) {
            int batch = (int) Math.min(Integer.MAX_VALUE, total - drained);
            FluidStack out = handler.drain(batch, IFluidHandler.FluidAction.EXECUTE);
            assertEquals(batch, out.getAmount(), "drain batch at drained " + drained);
            drained += out.getAmount();
            assertEquals(total - drained, rt.pressureReading().value(), "raw after drain " + drained);
        }
        assertEquals(24_000_000_000L, drained);
        assertEquals(0L, rt.pressureReading().value());
    }

    // ------------------------------------------------------------------
    // Public host hook on real registered blocks.
    // ------------------------------------------------------------------

    @Test
    void hostPressureReadingPresentForFluidAndEmptyForNonFluid() {
        CatalogTransportBlockEntity fluid = hostEntity(SINGLE_ID);
        CatalogFluidPipeRuntime fluidRuntime = fluid.fluidPipeRuntime();
        fluidRuntime.fluidHandler(Direction.NORTH).fill(
                fluid(Fluids.LAVA, "host", 500), IFluidHandler.FluidAction.EXECUTE);

        Optional<SensorReading> present = fluid.pressureReading();
        assertTrue(present.isPresent());
        assertEquals(500L, present.orElseThrow().value());
        assertEquals(fluidRuntime.pressureReading().max(), present.orElseThrow().max());

        CatalogTransportBlock nonFluidBlock = Gt6Blocks.catalogTransportBlocks().values().stream()
                .map(supplier -> (CatalogTransportBlock) supplier.get())
                .filter(b -> b.definition().kind() != TransportKind.FLUID_PIPE)
                .findFirst().orElseThrow();
        CatalogTransportBlockEntity nonFluid =
                new CatalogTransportBlockEntity(BlockPos.ZERO, nonFluidBlock.defaultBlockState());
        assertFalse(nonFluid.pressureReading().isPresent());
    }

    // ------------------------------------------------------------------
    // Save/load determinism, no-mutation callback, mask/clock explicit.
    // ------------------------------------------------------------------

    @Test
    void repeatedReadingStableAcrossSaveLoadWithNonzeroReceivedFrom() {
        CatalogFluidPipeRuntime seed = runtime(QUAD_ID);

        // Fill 600 via NORTH side -> received_from nonzero, then seed clock.
        assertEquals(600, seed.fluidHandler(Direction.NORTH).fill(
                fluid(Fluids.WATER, "n", 600), IFluidHandler.FluidAction.EXECUTE));
        CompoundTag saved = seed.save(REGISTRIES);
        saved.putLong("last_flow_game_time", 12345L);

        AtomicInteger availabilityCalls = new AtomicInteger();
        AtomicInteger changedCalls = new AtomicInteger();
        CatalogFluidPipeRuntime fresh = new CatalogFluidPipeRuntime(
                CompleteTransportCatalog.loadDefault().byLegacyId(QUAD_ID).orElseThrow(),
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}),
                () -> changedCalls.incrementAndGet(),
                () -> {
                    availabilityCalls.incrementAndGet();
                    return false;
                });
        fresh.load(saved, REGISTRIES);

        ListTag channels = saved.getList("channels", 10);
        assertEquals(1 << Direction.NORTH.get3DDataValue(),
                channels.getCompound(0).getInt("received_from"));
        assertEquals(12345L, saved.getLong("last_flow_game_time"));

        // Reset counters before reads and save a baseline to compare against.
        availabilityCalls.set(0);
        changedCalls.set(0);
        CompoundTag baseline = fresh.save(REGISTRIES);
        SensorReading first = fresh.pressureReading();
        for (int i = 0; i < 20; i++) {
            assertEquals(first, fresh.pressureReading());
        }
        CompoundTag afterReads = fresh.save(REGISTRIES);
        assertEquals(baseline, afterReads);
        assertEquals(0, availabilityCalls.get(), "reads must not call availability gate");
        assertEquals(0, changedCalls.get(), "reads must not mutate state");

        ListTag afterChannels = afterReads.getList("channels", 10);
        assertEquals(channels.getCompound(0).getInt("received_from"),
                afterChannels.getCompound(0).getInt("received_from"));
        assertEquals(12345L, afterReads.getLong("last_flow_game_time"));
        assertEquals(600L, fresh.pressureReading().value());

        // Fill/drain conservation on the restored runtime.
        long before = fresh.pressureReading().value();
        long drained = fresh.fluidHandler(Direction.NORTH)
                .drain(fluid(Fluids.WATER, "n", 600), IFluidHandler.FluidAction.EXECUTE)
                .getAmount();
        assertEquals(600L, drained);
        assertEquals(before - 600L, fresh.pressureReading().value());
        assertEquals(0L, fresh.pressureReading().value());
    }

    // ------------------------------------------------------------------
    // Actual fixture: shutter/cover-controller blocked transfer still visible.
    // ------------------------------------------------------------------

    @Test
    void blockedTransferStillReportsPressure() {
        SideAttachmentComponent attachments =
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        CatalogFluidPipeRuntime rt = new CatalogFluidPipeRuntime(
                CompleteTransportCatalog.loadDefault().byLegacyId(QUAD_ID).orElseThrow(),
                attachments,
                () -> {},
                () -> false);

        // Fill 100 through NORTH BEFORE installing shutter/controller.
        assertEquals(100, rt.fluidHandler(Direction.NORTH).fill(
                fluid(Fluids.WATER, "alpha", 100), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(100L, rt.pressureReading().value());

        attachments.install(AttachmentSide.SOUTH,
                Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        attachments.install(AttachmentSide.NORTH,
                Gt6Attachments.SHUTTER.defaultAttachment());
        attachments.refreshHostState(side -> 0);

        // Blocked face refuses further fill and drain.
        assertEquals(0, rt.fluidHandler(Direction.NORTH).fill(
                fluid(Fluids.WATER, "beta", 50), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, rt.fluidHandler(Direction.NORTH).drain(
                fluid(Fluids.WATER, "alpha", 50), IFluidHandler.FluidAction.EXECUTE).getAmount());

        // Raw pressure reading is still visible while blocked.
        SensorReading visible = rt.pressureReading();
        assertEquals(100L, visible.value());
        assertEquals(24_000_000_000L, visible.max());
    }
}

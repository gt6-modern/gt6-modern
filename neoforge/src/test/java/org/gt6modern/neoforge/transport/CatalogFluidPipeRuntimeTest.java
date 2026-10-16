// SPDX-License-Identifier: AGPL-3.0-or-later

package org.gt6modern.neoforge.transport;

import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogFluidPipeRuntimeTest {

    private static CatalogFluidPipeRuntime runtime(int id) {
        return new CatalogFluidPipeRuntime(
                CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow(),
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}),
                () -> {},
                () -> false);
    }

    private static FluidStack water(String name, int n) {
        FluidStack stack = new FluidStack(Fluids.WATER, n);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    @Test
    void pumpRollbackReturnsOnlyTheMatchingOriginalChannel() {
        CatalogFluidPipeRuntime runtime = runtime(26125);
        runtime.fluidHandler(Direction.NORTH).fill(water("a", 900), IFluidHandler.FluidAction.EXECUTE);
        runtime.fluidHandler(Direction.NORTH).fill(water("b", 900), IFluidHandler.FluidAction.EXECUTE);
        try (var source = runtime.pumpSource(Direction.SOUTH, () -> true)) {
            assertEquals(900, source.drain(water("b", 900), IFluidHandler.FluidAction.EXECUTE).getAmount());
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> source.restoreExactly(water("a", 1)));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> source.restoreExactly(water("b", 901)));
            assertTrue(runtime.channel(1).getFluidInTank(0).isEmpty());
            source.restoreExactly(water("b", 900));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> source.restoreExactly(water("b", 1)));
        }
        assertEquals(900, runtime.channel(0).storedAmount());
        assertEquals(900, runtime.channel(1).storedAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water("b", 1), runtime.channel(1).getFluidInTank(0)));
    }

    @Test
    void pumpSessionRejectsClosedOrReplacedOwnership() {
        CatalogFluidPipeRuntime runtime = runtime(26125);
        runtime.fluidHandler(Direction.NORTH).fill(water("a", 250), IFluidHandler.FluidAction.EXECUTE);
        java.util.concurrent.atomic.AtomicBoolean current = new java.util.concurrent.atomic.AtomicBoolean(true);
        var source = runtime.pumpSource(Direction.SOUTH, current::get);
        source.drain(water("a", 250), IFluidHandler.FluidAction.EXECUTE);
        current.set(false);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
            () -> source.restoreExactly(water("a", 250)));
        source.close();
        current.set(true);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
            () -> source.drain(water("a", 1), IFluidHandler.FluidAction.EXECUTE));
    }

    @Test
    void quadrupleFillAndDrainNamedChannel() {
        CatalogFluidPipeRuntime runtime = runtime(26125);

        assertTrue(runtime.fluidHandler(Direction.NORTH).fill(water("a", 900), IFluidHandler.FluidAction.EXECUTE) > 0);
        assertTrue(runtime.fluidHandler(Direction.NORTH).fill(water("b", 900), IFluidHandler.FluidAction.EXECUTE) > 0);
        assertTrue(runtime.fluidHandler(Direction.NORTH).fill(water("c", 900), IFluidHandler.FluidAction.EXECUTE) > 0);
        assertTrue(runtime.fluidHandler(Direction.NORTH).fill(water("d", 900), IFluidHandler.FluidAction.EXECUTE) > 0);

        assertEquals(0, runtime.fluidHandler(Direction.NORTH).fill(water("e", 900), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, runtime.fluidHandler(Direction.NORTH).fill(water("a", 900), IFluidHandler.FluidAction.EXECUTE));

        FluidStack drained = runtime.fluidHandler(Direction.NORTH).drain(water("b", 900), IFluidHandler.FluidAction.EXECUTE);
        assertTrue(FluidStack.isSameFluidSameComponents(water("b", 900), drained));
        assertEquals(900, drained.getAmount());

        assertEquals(0, runtime.channel(1).getFluidInTank(0).getAmount());
        assertEquals(900, runtime.channel(0).getFluidInTank(0).getAmount());
        assertEquals(900, runtime.channel(2).getFluidInTank(0).getAmount());
        assertEquals(900, runtime.channel(3).getFluidInTank(0).getAmount());
    }

    @Test
    void bronzeControllerDistributeToNamedChannel() {
        ComponentFluidPipeTank source = new ComponentFluidPipeTank(900, () -> {}, s -> true);
        source.fill(water("beta", 900), IFluidHandler.FluidAction.EXECUTE);

        CatalogFluidPipeRuntime target = runtime(26125);
        target.fluidHandler(Direction.NORTH).fill(water("alpha", 500), IFluidHandler.FluidAction.EXECUTE);

        Direction targetSide = Direction.WEST;

        int moved = FluidPipeTransferController.distribute(
                source,
                900,
                450,
                List.of(new FluidPipeTransferEndpoint(true, target.fluidHandler(targetSide))));

        assertEquals(450, moved);
        assertEquals(450, source.getFluidInTank(0).getAmount());
        assertEquals(500, target.channel(0).getFluidInTank(0).getAmount());
        assertEquals(450, target.channel(1).getFluidInTank(0).getAmount());
assertTrue(FluidStack.isSameFluidSameComponents(water("alpha", 500), target.channel(0).getFluidInTank(0)));
assertTrue(FluidStack.isSameFluidSameComponents(water("beta", 450), target.channel(1).getFluidInTank(0)));
    }
    @Test
    void longCapacityRoundTrip() {
        org.gt6modern.core.transport.TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault()
                .entries(org.gt6modern.core.transport.TransportKind.FLUID_PIPE)
                .stream()
                .max(java.util.Comparator.comparingLong(
                        org.gt6modern.core.transport.TransportCatalogEntry::capacity))
                .orElseThrow();
        assertEquals(24_000_000_000L, entry.capacity());

        CatalogFluidPipeRuntime rt = runtime(entry.legacyId());
        net.minecraft.core.RegistryAccess provider =
                net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                        net.minecraft.core.registries.BuiltInRegistries.REGISTRY);

        IFluidHandler handler = rt.fluidHandler(null);
        assertEquals(Integer.MAX_VALUE, handler.fill(water("long", Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(Integer.MAX_VALUE, handler.fill(water("long", Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(Integer.MAX_VALUE, handler.fill(water("long", Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE));

        net.minecraft.nbt.CompoundTag saved = rt.save(provider);
        CatalogFluidPipeRuntime fresh = runtime(entry.legacyId());
        fresh.load(saved, provider);

        assertEquals(3L * Integer.MAX_VALUE, fresh.storedAmount(0));
        assertEquals("long", fresh.fluidHandler(null).getFluidInTank(0)
                .get(DataComponents.CUSTOM_NAME).getString());

        assertEquals(Integer.MAX_VALUE, fresh.fluidHandler(null).drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(Integer.MAX_VALUE, fresh.fluidHandler(null).drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(Integer.MAX_VALUE, fresh.fluidHandler(null).drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(0, fresh.channel(0).getFluidInTank(0).getAmount());
    }

    @Test
    void nineChannelFillAndOverflowAndCopiesImmutable() {
        CatalogFluidPipeRuntime rt = runtime(26126);
        IFluidHandler handler = rt.fluidHandler(null);

        for (int i = 0; i < 9; i++) {
            assertEquals(300, handler.fill(water(String.valueOf(i), 300), IFluidHandler.FluidAction.EXECUTE));
        }
        assertEquals(9, handler.getTanks());
        for (int i = 0; i < 9; i++) {
            assertEquals(300, rt.storedAmount(i));
            assertEquals(String.valueOf(i), handler.getFluidInTank(i).get(DataComponents.CUSTOM_NAME).getString());
        }

        assertEquals(0, handler.fill(water("extra", 300), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, handler.fill(water("0", 300), IFluidHandler.FluidAction.EXECUTE));

        FluidStack copy = handler.getFluidInTank(0);
        copy.set(DataComponents.CUSTOM_NAME, Component.literal("mutated"));
        assertEquals("0", handler.getFluidInTank(0).get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(300, rt.storedAmount(0));
    }

    @Test
    void strictLoadAndSimulationKeepOriginal() {
        CatalogFluidPipeRuntime rt = runtime(26125);
        rt.fluidHandler(Direction.NORTH).fill(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        assertEquals(100, rt.storedAmount(0));

        net.minecraft.core.RegistryAccess provider =
                net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                        net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        net.minecraft.nbt.CompoundTag original = rt.save(provider);

        assertEquals(1 << Direction.NORTH.get3DDataValue(), original.getList("channels", 10).getCompound(0).getInt("received_from"));

        java.util.List<net.minecraft.nbt.CompoundTag> copies = new java.util.ArrayList<>();

        net.minecraft.nbt.CompoundTag badschema99 = original.copy();
        badschema99.putInt("schema", 99);
        copies.add(badschema99);

        net.minecraft.nbt.CompoundTag badlegacy99999 = original.copy();
        badlegacy99999.putInt("legacy_id", 99999);
        copies.add(badlegacy99999);

        net.minecraft.nbt.CompoundTag emptychannelsnewListTag = original.copy();
        emptychannelsnewListTag.put("channels", new net.minecraft.nbt.ListTag());
        copies.add(emptychannelsnewListTag);

        net.minecraft.nbt.CompoundTag lastchannelreceivedfrom64 = original.copy();
        net.minecraft.nbt.ListTag lastList = lastchannelreceivedfrom64.getList("channels", 10);
        lastList.getCompound(lastList.size() - 1).putInt("received_from", 64);
        copies.add(lastchannelreceivedfrom64);

        net.minecraft.nbt.CompoundTag lastchanneltankschema99 = original.copy();
        net.minecraft.nbt.ListTag tankList = lastchanneltankschema99.getList("channels", 10);
        tankList.getCompound(tankList.size() - 1)
                .getCompound("tank")
                .putInt("schema_version", 99);
        copies.add(lastchanneltankschema99);

        for (net.minecraft.nbt.CompoundTag copy : copies) {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> rt.load(copy, provider));
            assertEquals(original, rt.save(provider));
        }

        rt.fluidHandler(Direction.SOUTH).fill(water("beta", 50), IFluidHandler.FluidAction.SIMULATE);
        rt.fluidHandler(Direction.SOUTH).drain(water("alpha", 10), IFluidHandler.FluidAction.SIMULATE);
        assertEquals(original, rt.save(provider));

        CatalogFluidPipeRuntime fresh = runtime(26125);
        fresh.load(original, provider);
        assertEquals(original, fresh.save(provider));
    }

    @Test
    void stoppedAndUnavailableHandlersReject() {
        java.util.concurrent.atomic.AtomicBoolean unavailable = new java.util.concurrent.atomic.AtomicBoolean(false);
        org.gt6modern.neoforge.attachment.SideAttachmentComponent a =
                new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                        org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        CatalogFluidPipeRuntime r = new CatalogFluidPipeRuntime(
                CompleteTransportCatalog.loadDefault().byLegacyId(26125).orElseThrow(),
                a,
                () -> {},
                unavailable::get);

        r.fluidHandler(Direction.NORTH).fill(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        net.minecraft.core.RegistryAccess provider =
                net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                        net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        net.minecraft.nbt.CompoundTag baseline = r.save(provider);

        unavailable.set(true);
        assertEquals(0, r.fluidHandler(Direction.NORTH).fill(water("beta", 50), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, r.fluidHandler(Direction.NORTH).drain(water("alpha", 50), IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(baseline, r.save(provider));

        unavailable.set(false);
        a.install(org.gt6modern.core.attachment.AttachmentSide.SOUTH, org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        a.install(org.gt6modern.core.attachment.AttachmentSide.NORTH, org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
        a.refreshHostState(side -> 0);

        assertEquals(0, r.fluidHandler(Direction.NORTH).fill(water("beta", 50), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, r.fluidHandler(Direction.NORTH).drain(water("alpha", 50), IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(baseline, r.save(provider));

        a.refreshHostState(side -> 15);
        FluidStack drained = r.fluidHandler(Direction.NORTH)
                .drain(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        assertTrue(FluidStack.isSameFluidSameComponents(water("alpha", 100), drained));
        assertEquals(100, drained.getAmount());
    }


    @Test
    void bronzeControllerUsesMatchingChannelPressureBeforeEmptyChannel() {
        CatalogFluidPipeRuntime target = runtime(26125);
        target.fluidHandler(Direction.NORTH).fill(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        target.fluidHandler(Direction.NORTH).fill(water("beta", 100), IFluidHandler.FluidAction.EXECUTE);

        FluidStack drained = target.fluidHandler(Direction.NORTH)
                .drain(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        assertTrue(FluidStack.isSameFluidSameComponents(water("alpha", 100), drained));
        assertEquals(100, drained.getAmount());

        ComponentFluidPipeTank source = new ComponentFluidPipeTank(900, () -> {}, s -> true);
        source.fill(water("beta", 600), IFluidHandler.FluidAction.EXECUTE);

        Direction targetSide = Direction.WEST;

        int moved = FluidPipeTransferController.distribute(
                source,
                900,
                450,
                List.of(new FluidPipeTransferEndpoint(true, target.fluidHandler(targetSide))));
        assertEquals(250, moved);
        assertEquals(350, source.getFluidInTank(0).getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water("beta", 350), source.getFluidInTank(0)));

        assertEquals(0, target.channel(0).getFluidInTank(0).getAmount());
        assertEquals(350, target.channel(1).getFluidInTank(0).getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water("beta", 350), target.channel(1).getFluidInTank(0)));

        int total = source.getFluidInTank(0).getAmount()
                + target.channel(0).getFluidInTank(0).getAmount()
                + target.channel(1).getFluidInTank(0).getAmount();
        assertEquals(700, total);

        int movedAgain = FluidPipeTransferController.distribute(
                source,
                900,
                450,
                List.of(new FluidPipeTransferEndpoint(true, target.fluidHandler(targetSide))));
        assertEquals(0, movedAgain);
        assertEquals(350, source.getFluidInTank(0).getAmount());
        assertEquals(0, target.channel(0).getFluidInTank(0).getAmount());
        assertEquals(350, target.channel(1).getFluidInTank(0).getAmount());
        assertEquals(700, source.getFluidInTank(0).getAmount()
                + target.channel(0).getFluidInTank(0).getAmount()
                + target.channel(1).getFluidInTank(0).getAmount());
    }
}

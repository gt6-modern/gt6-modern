// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import java.util.List;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.core.transport.TransportFamilyId;
import org.gt6modern.core.transport.TransportType;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.AttachmentResourceIds;
import org.junit.jupiter.api.Test;

class BronzeFluidPipeBlockEntityTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test
    void pumpHistoricalOutwardStateNormalizesOnRealPipeReload() {
        BronzeFluidPipeBlockEntity original = pipe(BlockPos.ZERO);
        var id = org.gt6modern.core.attachment.AttachmentId.parse("gt6modern:cover_pump_12020");
        var behavior = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(id);
        original.attachments().install(AttachmentSide.NORTH, behavior.defaultAttachment());
        assertTrue(behavior.outward(original.attachments().attachment(AttachmentSide.NORTH).orElseThrow()));
        BronzeFluidPipeBlockEntity restored = pipe(BlockPos.ZERO);
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        restored.loadAdditional(saved, REGISTRIES);
        assertFalse(behavior.outward(restored.attachments().attachment(AttachmentSide.NORTH).orElseThrow()));
        assertTrue(restored.attachments().accessPolicy(AttachmentSide.NORTH).allowsFluidFill());
        assertFalse(restored.attachments().accessPolicy(AttachmentSide.NORTH).allowsFluidDrain());
    }

    @Test
    void exposesTheStableBronzeFluidPipeType() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);

        assertEquals(StarterTransportTypes.BRONZE_FLUID_PIPE, pipe.transportType());
    }

    @Test
    void connectsReciprocallyToItsFamilyOnEveryPhysicalSide() {
        BronzeFluidPipeBlockEntity first = pipe(BlockPos.ZERO);
        BronzeFluidPipeBlockEntity second = pipe(BlockPos.ZERO.east());

        for (Direction side : Direction.values()) {
            assertTrue(first.canConnectTransport(side, second));
            assertTrue(second.canConnectTransport(side.getOpposite(), first));
        }
    }

    @Test
    void rejectsAnotherTransportFamilyAndUntypedHosts() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        TypedTransportNodeHost otherFamily = () -> new TransportType(
            new NamespacedId("gt6modern", "test_other_transport"),
            new TransportFamilyId(new NamespacedId("gt6modern", "test_other_family")),
            StarterMaterials.BRONZE_ID
        );
        TransportNodeHost untyped = (side, neighbor) -> true;

        assertFalse(pipe.canConnectTransport(Direction.NORTH, otherFamily));
        assertFalse(pipe.canConnectTransport(Direction.NORTH, untyped));
    }

    @Test
    void tankCapacitySimulationAndSaveReloadPreserveExactFluid() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        IFluidHandler north = pipe.fluidHandler(Direction.NORTH);
        FluidStack offered = new FluidStack(Gt6Fluids.STEAM.get(), 1_000);

        assertEquals(900, north.fill(offered, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(north.getFluidInTank(0).isEmpty());
        assertEquals(900, north.fill(offered, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(900, north.getFluidInTank(0).getAmount());

        CompoundTag saved = pipe.savePipeData();
        BronzeFluidPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(saved);
        assertEquals(900, restored.fluidHandler(null).getFluidInTank(0).getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(
            north.getFluidInTank(0),
            restored.fluidHandler(null).getFluidInTank(0)
        ));
    }

    @Test
    void midRouteSaveReloadOfRealPipesConservesThePayloadExactly() {
        int offeredMb = BronzeFluidPipeBlockEntity.CAPACITY_MB;
        FluidStack payload = new FluidStack(Gt6Fluids.STEAM.get(), offeredMb);
        BronzeFluidPipeBlockEntity source = pipe(BlockPos.ZERO);
        BronzeFluidPipeBlockEntity middle = pipe(BlockPos.ZERO.east());
        BronzeFluidPipeBlockEntity last = pipe(BlockPos.ZERO.east(2));
        FluidTank destination = new FluidTank(offeredMb);

        assertEquals(
            offeredMb,
            source.fluidHandler(Direction.NORTH).fill(payload, IFluidHandler.FluidAction.EXECUTE)
        );

        // Two real distribution rounds, downstream first: the payload is spread
        // over the route and none of it has reached the destination yet.
        int deliveredByController = 0;
        for (int round = 0; round < 2; round++) {
            deliveredByController += transfer(last, destination, false);
            transfer(middle, last.fluidHandler(Direction.NORTH), true);
            transfer(source, middle.fluidHandler(Direction.NORTH), true);
            assertEquals(
                offeredMb,
                routeMb(source, middle, last) + destination.getFluidAmount()
            );
        }
        assertEquals(0, destination.getFluidAmount(), "the save must happen mid-route");
        assertTrue(
            amountMb(source) > 0 && amountMb(middle) > 0 && amountMb(last) > 0,
            "the payload must be genuinely spread over the route"
        );

        // "Save" the whole route through the real codec, then reload it into
        // fresh entities, exactly as a chunk reload would.
        CompoundTag savedSource = source.savePipeData();
        CompoundTag savedMiddle = middle.savePipeData();
        CompoundTag savedLast = last.savePipeData();
        BronzeFluidPipeBlockEntity reloadedSource = pipe(BlockPos.ZERO);
        BronzeFluidPipeBlockEntity reloadedMiddle = pipe(BlockPos.ZERO.east());
        BronzeFluidPipeBlockEntity reloadedLast = pipe(BlockPos.ZERO.east(2));
        reloadedSource.loadPipeData(savedSource);
        reloadedMiddle.loadPipeData(savedMiddle);
        reloadedLast.loadPipeData(savedLast);

        // Boundary conservation, read from the reloaded entities only.
        assertEquals(
            offeredMb,
            routeMb(reloadedSource, reloadedMiddle, reloadedLast),
            "the reload copied or lost payload units"
        );
        assertEquals(amountMb(source), amountMb(reloadedSource));
        assertEquals(amountMb(middle), amountMb(reloadedMiddle));
        assertEquals(amountMb(last), amountMb(reloadedLast));
        assertTrue(FluidStack.isSameFluidSameComponents(
            source.fluidHandler(Direction.NORTH).getFluidInTank(0),
            reloadedSource.fluidHandler(Direction.NORTH).getFluidInTank(0)
        ));
        // pre-delivered plus post-reload in-route is exactly the offered payload.
        assertEquals(
            offeredMb,
            destination.getFluidAmount() + routeMb(reloadedSource, reloadedMiddle, reloadedLast)
        );

        // Resume the same payload along the same route on the far side.
        source = reloadedSource;
        middle = reloadedMiddle;
        last = reloadedLast;
        int rounds = 0;
        int moved = 1;
        while (moved > 0) {
            assertTrue(rounds < 1_000, "the payload never reached a quiescent state");
            int toDestination = transfer(last, destination, false);
            int intoLast = transfer(middle, last.fluidHandler(Direction.NORTH), true);
            int intoMiddle = transfer(source, middle.fluidHandler(Direction.NORTH), true);
            deliveredByController += toDestination;
            moved = toDestination + intoLast + intoMiddle;
            assertEquals(
                offeredMb,
                routeMb(source, middle, last) + destination.getFluidAmount(),
                "conservation broke after the reload"
            );
            assertTrue(destination.getFluidAmount() <= offeredMb, "destination exceeded the payload");
            rounds++;
        }

        // Nothing lost, nothing duplicated: the destination's own reading holds
        // the whole payload, the route is empty, and that reading agrees with the
        // amount the controller reported delivering.
        assertEquals(offeredMb, destination.getFluidAmount());
        assertEquals(0, routeMb(source, middle, last));
        assertEquals(destination.getFluidAmount(), deliveredByController);
    }

    @Test
    void malformedOrFuturePipeStateFailsClosed() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        CompoundTag future = pipe.savePipeData();
        future.putInt("schema_version", 3);
        assertThrows(IllegalArgumentException.class, () -> pipe.loadPipeData(future));

        CompoundTag incomplete = new CompoundTag();
        incomplete.putInt("schema_version", 1);
        assertThrows(IllegalArgumentException.class, () -> pipe.loadPipeData(incomplete));
    }

    @Test
    void attachmentStatePersistsWhileUpdateTagContainsOnlyVisualProjection() {
        BronzeFluidPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.attachments().install(
            AttachmentSide.EAST,
            Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
        );
        original.attachments().interact(
            AttachmentSide.EAST,
            AttachmentInteraction.use(12, 1, false)
        );

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        BronzeFluidPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadAdditional(saved, REGISTRIES);

        var attachment = restored.attachments().attachment(AttachmentSide.EAST).orElseThrow();
        assertEquals(1, Gt6Attachments.REDSTONE_EMITTER.weakSignal(attachment));
        String visual = original.getUpdateTag(REGISTRIES).toString();
        assertTrue(visual.contains("signal"));
        assertFalse(visual.contains("strong"));
        assertFalse(visual.contains("configuration"));

        BronzeFluidPipeBlockEntity clientMirror = pipe(BlockPos.ZERO);
        clientMirror.loadAdditional(original.getUpdateTag(REGISTRIES), REGISTRIES);
        assertEquals(
            "1",
            clientMirror.attachments().receivedVisuals().attachments()
                .get(AttachmentSide.EAST).fields().require("signal")
        );
    }

    @Test
    void fluidFilterAppliesWhitelistAndBlacklistPerFluidIdentity() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.FLUID_FILTER.defaultAttachment()
        );
        FluidStack steam = new FluidStack(Gt6Fluids.STEAM.get(), 100);
        FluidStack distilled = new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 100);
        pipe.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.configure(
                AttachmentResourceIds.fluid(steam),
                0,
                0,
                false
            )
        );

        IFluidHandler north = pipe.fluidHandler(Direction.NORTH);
        assertEquals(0, north.fill(distilled, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(100, north.fill(steam, IFluidHandler.FluidAction.EXECUTE));
        pipe.attachments().install(
            AttachmentSide.SOUTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment()
        );
        assertTrue(pipe.attachments().refreshHostState(side -> 0));
        assertTrue(north.drain(steam, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertTrue(pipe.attachments().refreshHostState(side -> 15));
        assertEquals(100, north.drain(steam, IFluidHandler.FluidAction.SIMULATE).getAmount());
        pipe.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(0, 0, false)
        );
        assertTrue(north.drain(steam, IFluidHandler.FluidAction.EXECUTE).isEmpty());
    }

    @Test
    void controllerAndShutterGateTopologyAndFluidWithoutLoss() {
        BronzeFluidPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment()
        );
        pipe.attachments().install(
            AttachmentSide.EAST,
            Gt6Attachments.SHUTTER.defaultAttachment()
        );
        IFluidHandler east = pipe.fluidHandler(Direction.EAST);
        FluidStack offered = new FluidStack(Gt6Fluids.STEAM.get(), 600);

        assertTrue(pipe.attachments().refreshHostState(side -> 0));
        assertEquals(0, east.fill(offered, IFluidHandler.FluidAction.EXECUTE));
        assertTrue(east.getFluidInTank(0).isEmpty());
        assertFalse(pipe.canConnectTransport(Direction.EAST, pipe(BlockPos.ZERO.east())));

        assertTrue(pipe.attachments().refreshHostState(side -> 15));
        assertEquals(600, east.fill(offered, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(600, east.getFluidInTank(0).getAmount());
        assertTrue(pipe.canConnectTransport(Direction.EAST, pipe(BlockPos.ZERO.east())));

        pipe.attachments().interact(
            AttachmentSide.EAST,
            AttachmentInteraction.use(0, 0, false)
        );
        assertTrue(east.drain(600, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(600, east.getFluidInTank(0).getAmount());
    }

    @Test
    void legacySchemaOneMigratesIntoFreshBronzeEntity() {
        org.gt6modern.neoforge.fluid.VersionedFluidTank legacy =
            new org.gt6modern.neoforge.fluid.VersionedFluidTank(900, () -> {});
        legacy.fill(new FluidStack(Gt6Fluids.STEAM.get(), 450), IFluidHandler.FluidAction.EXECUTE);
    
        CompoundTag data = new CompoundTag();
        data.putInt("schema_version", 1);
        data.put("tank", legacy.save());
    
        BronzeFluidPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(data);
    
        FluidStack restoredSteam = restored.fluidHandler(null).getFluidInTank(0);
        assertEquals(450, restoredSteam.getAmount());
        assertEquals(Gt6Fluids.STEAM.get(), restoredSteam.getFluid());
        assertEquals(
            new FluidStack(Gt6Fluids.STEAM.get(), 450).getComponents(),
            restoredSteam.getComponents()
        );
        assertEquals(2, restored.savePipeData().getInt("schema_version"));
    
        org.gt6modern.neoforge.fluid.VersionedFluidTank emptyLegacy =
            new org.gt6modern.neoforge.fluid.VersionedFluidTank(900, () -> {});
    
        CompoundTag emptyData = new CompoundTag();
        emptyData.putInt("schema_version", 1);
        emptyData.put("tank", emptyLegacy.save());
    
        BronzeFluidPipeBlockEntity emptyRestored = pipe(BlockPos.ZERO);
        emptyRestored.loadPipeData(emptyData);
    
        assertTrue(emptyRestored.fluidHandler(null).getFluidInTank(0).isEmpty());
    }

    private static BronzeFluidPipeBlockEntity pipe(BlockPos pos) {
        return new BronzeFluidPipeBlockEntity(
            BlockEntityType.FURNACE,
            pos,
            Blocks.FURNACE.defaultBlockState()
        );
    }

    /** One real per-pipe distribution step, the same call the pipe tick makes. */
    private static int transfer(
        BronzeFluidPipeBlockEntity from,
        IFluidHandler to,
        boolean toIsPipe
    ) {
        return FluidPipeTransferController.distribute(
            from.fluidHandler(Direction.NORTH),
            BronzeFluidPipeBlockEntity.CAPACITY_MB,
            BronzeFluidPipeBlockEntity.PER_CONNECTION_LIMIT_MB,
            List.of(new FluidPipeTransferEndpoint(toIsPipe, to))
        );
    }

    private static int amountMb(BronzeFluidPipeBlockEntity pipe) {
        return pipe.fluidHandler(Direction.NORTH).getFluidInTank(0).getAmount();
    }

    private static int routeMb(BronzeFluidPipeBlockEntity... pipes) {
        int total = 0;
        for (BronzeFluidPipeBlockEntity pipe : pipes) {
            total = Math.addExact(total, amountMb(pipe));
        }
        return total;
    }

    @Test void craftingOldRecordAndOtherCoverSurviveTwoFreshOwnersWithContents() {
        var original = pipe(BlockPos.ZERO);
        var crafting = new org.gt6modern.core.attachment.SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
        assertEquals(777, original.fluidHandler(null).fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 777), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
        original.attachments().install(AttachmentSide.NORTH, crafting);
        original.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var expected = original.attachments().savePersistent();
        var saved = new CompoundTag(); original.saveAdditional(saved, REGISTRIES);
        for (int generation = 0; generation < 2; generation++) {
            var fresh = pipe(BlockPos.ZERO); fresh.loadAdditional(saved, REGISTRIES);
            assertEquals(expected, fresh.attachments().savePersistent());
            assertEquals(777, fresh.fluidHandler(null).getFluidInTank(0).getAmount());
            var next = new CompoundTag(); fresh.saveAdditional(next, REGISTRIES); saved = next;
        }
    }

}


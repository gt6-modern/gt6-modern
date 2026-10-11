// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.TicketType;
import java.util.Comparator;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import static org.gt6modern.neoforge.machine.B04PortalCrossWorldGameTests.require;
import static org.gt6modern.neoforge.machine.B04PortalCrossWorldGameTests.readNodeId;
import static org.gt6modern.neoforge.machine.B04PortalCrossWorldGameTests.taggedIron;
import static org.gt6modern.neoforge.machine.B04PortalCrossWorldGameTests.requireChest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * B04 portal lifecycle regression holder: pending disconnect must override a
 * staged sample on the receiver's next commit tick.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PortalLifecycleGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_portal_lifecycle";
    private static final int TIMEOUT_TICKS = 900;

    /** Isolated base >512 away from the cross-world fixture. */
    private static final int BASE_X = 1_105_000;
    private static final int BASE_Z = 1_100_000;

    private static final int PHASE_WAITING = 0;
    private static final int PHASE_ARMED = 1;
    private static final int PHASE_REMOVED = 2;

    private B04PortalLifecycleGameTests() {
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalDisconnectOverridesPendingSampleOnNextReceiverTick(GameTestHelper helper) {
        B04PortalCrossWorldGameTests.PairFixture fixture =
                B04PortalCrossWorldGameTests.PairFixture.allocate(BASE_X, BASE_Z);
        fixture.setup(helper, "rw_relay");

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;

        BlockPos srcRedstone = aPos.relative(Direction.EAST);
        BlockPos srcChest = aPos.relative(Direction.NORTH);
        BlockPos receiverLamp = bPos.relative(Direction.WEST);

        fixture.place(overworld, srcRedstone, Blocks.REDSTONE_BLOCK.defaultBlockState());
        fixture.place(overworld, srcChest, Blocks.CHEST.defaultBlockState());
        fixture.place(nether, receiverLamp, Blocks.REDSTONE_LAMP.defaultBlockState());

        ChestBlockEntity chest = B04PortalCrossWorldGameTests.requireChest(overworld, srcChest);
        ItemStack full = new ItemStack(Items.IRON_INGOT, 64);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, full.copy());
        }
        chest.setChanged();

        int[] phase = {PHASE_WAITING};
        long[] pendingBefore = {0L};
        long[] currentBefore = {0L};
        boolean[] sourceRemoved = {false};
        boolean[] receiverVerified = {false};
        RuntimeException[] callbackRuntimeFailure = {null};
        Error[] callbackErrorFailure = {null};
        Consumer<LevelTickEvent.Post>[] observerRef = newConsumerRef();
        boolean[] registered = {false};

        Runnable unregister = () -> {
            Consumer<LevelTickEvent.Post> current = observerRef[0];
            if (current != null && registered[0]) {
                NeoForge.EVENT_BUS.unregister(current);
                registered[0] = false;
            }
            observerRef[0] = null;
        };

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                unregister.run();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                unregister.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                    GameTestRunner runner) {
                unregister.run();
            }
        });

        Consumer<LevelTickEvent.Post> observer = event -> {
            Level level = event.getLevel();
            if (fixture.closed) {
                return;
            }
            try {
                MachineBlockEntity bBe = fixture.bBe();
                if (bBe == null || bBe.portal() == null) {
                    return;
                }
                if (phase[0] == PHASE_ARMED && level == overworld) {
                    int curRed = bBe.portal().redstoneOutput(Direction.EAST.ordinal());
                    int curComp = bBe.portal().comparatorOutput();
                    int stagedEast = B04PortalCrossWorldGameTests.readStagedRedstone(
                            bBe.portal(), Direction.EAST);
                    int stagedNorth = B04PortalCrossWorldGameTests.readStagedComparator(
                            bBe.portal(), Direction.NORTH);
                    if (curRed > 0 && curComp > 0 && stagedEast > 0 && stagedNorth > 0) {
                        pendingBefore[0] = pack(stagedEast, stagedNorth);
                        currentBefore[0] = pack(curRed, curComp);
                        boolean removed = overworld.removeBlock(aPos, false);
                        B04PortalCrossWorldGameTests.require(removed,
                                "source portal block not removed in observer");
                        sourceRemoved[0] = true;
                        int afterRed = bBe.portal().redstoneOutput(Direction.EAST.ordinal());
                        int afterComp = bBe.portal().comparatorOutput();
                        System.out.println("[B04-RS] removal: stagedEast=" + stagedEast
                                + " stagedNorth=" + stagedNorth
                                + " currentRed=" + curRed + " currentComp=" + curComp);
                        System.out.println("[B04-RS] removal after: stagedEast="
                                + B04PortalCrossWorldGameTests.readStagedRedstone(
                                        bBe.portal(), Direction.EAST)
                                + " stagedNorth="
                                + B04PortalCrossWorldGameTests.readStagedComparator(
                                        bBe.portal(), Direction.NORTH)
                                + " currentRed=" + afterRed + " currentComp=" + afterComp);
                        B04PortalCrossWorldGameTests.require(afterRed == curRed,
                                "receiver redstone changed immediately: " + afterRed
                                        + " != " + curRed);
                        B04PortalCrossWorldGameTests.require(afterComp == curComp,
                                "receiver comparator changed immediately: " + afterComp
                                        + " != " + curComp);
                        phase[0] = PHASE_REMOVED;
                    }
                } else if (phase[0] == PHASE_REMOVED && level == nether) {
                    int redOut = bBe.portal().redstoneOutput(Direction.EAST.ordinal());
                    int compMax = bBe.portal().comparatorOutput();
                    int compNorth = B04PortalCrossWorldGameTests.readCommittedComparator(
                            bBe.portal(), Direction.NORTH);
                    BlockState bState = nether.getBlockState(bPos);
                    int weak = bState.getSignal(nether, bPos, Direction.EAST);
                    int analog = bState.getAnalogOutputSignal(nether, bPos);
                    System.out.println("[B04-RS] first receiver Post after removal:"
                            + " redOut=" + redOut + " compMax=" + compMax
                            + " compNorth=" + compNorth + " weak=" + weak
                            + " analog=" + analog
                            + " pendingBefore=" + pendingBefore[0]
                            + " currentBefore=" + currentBefore[0]);
                    B04PortalCrossWorldGameTests.require(redOut == 0,
                            "receiver redstone still " + redOut + " after removal");
                    B04PortalCrossWorldGameTests.require(compMax == 0,
                            "receiver comparator max still " + compMax + " after removal");
                    B04PortalCrossWorldGameTests.require(compNorth == 0,
                            "receiver NORTH comparator still " + compNorth + " after removal");
                    B04PortalCrossWorldGameTests.require(weak == 0,
                            "receiver block weak signal still " + weak);
                    B04PortalCrossWorldGameTests.require(analog == 0,
                            "receiver block analog signal still " + analog);
                    receiverVerified[0] = true;
                    unregister.run();
                }
            } catch (RuntimeException t) {
                callbackRuntimeFailure[0] = t;
                unregister.run();
            } catch (Error t) {
                callbackErrorFailure[0] = t;
                unregister.run();
            }
        };
        observerRef[0] = observer;
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                LevelTickEvent.Post.class, observer);
        registered[0] = true;

        boolean[] lampLitSeen = {false};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    BlockState lampState = nether.getBlockState(receiverLamp);
                    boolean lampLit = lampState.hasProperty(BlockStateProperties.LIT)
                            && lampState.getValue(RedstoneLampBlock.LIT);
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    B04PortalCrossWorldGameTests.require(aBe != null && bBe != null,
                            "portal BEs missing");
                    long aOwn = B04PortalCrossWorldGameTests.readNodeId(aBe.portal());
                    long bOwn = B04PortalCrossWorldGameTests.readNodeId(bBe.portal());
                    B04PortalCrossWorldGameTests.require(aOwn > 0 && bOwn > 0 && aOwn != bOwn,
                            "not naturally paired a=" + aOwn + " b=" + bOwn);
                    B04PortalCrossWorldGameTests.require(aBe.portal().targetNodeId() == bOwn,
                            "A target not B");
                    B04PortalCrossWorldGameTests.require(bBe.portal().targetNodeId() == aOwn,
                            "B target not A");
                    B04PortalCrossWorldGameTests.require(lampLit, "positive control: lamp not lit");
                    B04PortalCrossWorldGameTests.require(
                            bBe.portal().redstoneOutput(Direction.EAST.ordinal()) > 0,
                            "positive control: B redstone not nonzero");
                    B04PortalCrossWorldGameTests.require(bBe.portal().comparatorOutput() > 0,
                            "positive control: B comparator not nonzero");
                    lampLitSeen[0] = true;
                })
                .thenExecute(() -> {
                    B04PortalCrossWorldGameTests.require(lampLitSeen[0],
                            "positive control not established");
                    System.out.println("[B04-RS] positive control established, arming removal");
                    phase[0] = PHASE_ARMED;
                })
                .thenWaitUntil(() -> {
                    B04PortalCrossWorldGameTests.require(
                            callbackRuntimeFailure[0] != null || callbackErrorFailure[0] != null
                                    || receiverVerified[0],
                            "awaiting removal/verification");
                })
                .thenExecute(() -> {
                    Throwable callbackFailure = callbackRuntimeFailure[0] != null
                            ? callbackRuntimeFailure[0]
                            : callbackErrorFailure[0];
                    if (callbackFailure != null) {
                        net.minecraft.gametest.framework.GameTestAssertException wrapped =
                                new net.minecraft.gametest.framework.GameTestAssertException(
                                        "tick observer callback failed: " + callbackFailure);
                        wrapped.initCause(callbackFailure);
                        throw wrapped;
                    }
                    B04PortalCrossWorldGameTests.require(sourceRemoved[0],
                            "observer never removed source after arming");
                    B04PortalCrossWorldGameTests.require(receiverVerified[0],
                            "receiver not verified zero after removal");
                })
                .thenWaitUntil(() -> {
                    BlockState lampState = nether.getBlockState(receiverLamp);
                    boolean lampLit = lampState.hasProperty(BlockStateProperties.LIT)
                            && lampState.getValue(RedstoneLampBlock.LIT);
                    B04PortalCrossWorldGameTests.require(!lampLit,
                            "lamp still lit after disconnect overrides pending sample"
                                    + " pendingBefore=" + pendingBefore[0]
                                    + " currentBefore=" + currentBefore[0]);
                })
                .thenSucceed();
    }

    private static long pack(int hi, int lo) {
        return ((long) hi << 32) | (lo & 0xffffffffL);
    }

    @SuppressWarnings("unchecked")
    private static Consumer<LevelTickEvent.Post>[] newConsumerRef() {
        return (Consumer<LevelTickEvent.Post>[]) new Consumer[1];
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalProgressSensorControlsShutterAcrossWorldsTwice(GameTestHelper helper) {
        B04PortalCrossWorldGameTests.PairFixture fixture =
                B04PortalCrossWorldGameTests.PairFixture.allocate(1_140_000, 1_140_000);
        fixture.setup(helper, "portal_control");

        net.minecraft.server.level.ServerLevel ow = fixture.overworld;
        net.minecraft.server.level.ServerLevel nether = fixture.nether;
        net.minecraft.core.BlockPos aPos = fixture.aPos;
        net.minecraft.core.BlockPos bPos = fixture.bPos;

        net.minecraft.core.BlockPos sensorPos =
                aPos.relative(net.minecraft.core.Direction.EAST);
        net.minecraft.core.BlockPos sourcePos =
                sensorPos.relative(net.minecraft.core.Direction.NORTH);
        net.minecraft.core.BlockPos receiverPos =
                bPos.relative(net.minecraft.core.Direction.WEST);

        net.minecraft.world.level.block.state.BlockState sensorState =
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/sensor/31018"))
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING,
                                net.minecraft.core.Direction.SOUTH);
        net.minecraft.world.level.block.state.BlockState massState =
                BuiltInRegistries.BLOCK.get(
                                ResourceLocation.parse("gt6modern:machine/storage_item/6996"))
                        .defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING,
                                net.minecraft.core.Direction.SOUTH);

        final long initialATicks = fixture.aBe().observedServerTicks();
        final long initialBTicks = fixture.bBe().observedServerTicks();
        final long initialOWTime = ow.getGameTime();
        final long initialNetherTime = nether.getGameTime();

        fixture.place(ow, sensorPos, sensorState);
        fixture.place(ow, sourcePos, massState);
        fixture.place(nether, receiverPos, massState);

        org.gt6modern.neoforge.machine.MachineBlockEntity sensor =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) ow.getBlockEntity(sensorPos);
        org.gt6modern.neoforge.machine.MachineBlockEntity source =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) ow.getBlockEntity(sourcePos);
        org.gt6modern.neoforge.machine.MachineBlockEntity receiver =
                (org.gt6modern.neoforge.machine.MachineBlockEntity) nether.getBlockEntity(receiverPos);
        B04PortalCrossWorldGameTests.require(sensor != null && source != null && receiver != null,
                "machine block entities must exist");

        sensor.setSensorFacings(net.minecraft.core.Direction.SOUTH,
                net.minecraft.core.Direction.NORTH);
        {
            org.gt6modern.core.machine.sensor.SensorState st = sensor.sensorState();
            while (st.mode() != org.gt6modern.core.machine.sensor.SensorMode.GREATER) {
                st.cycleMode();
            }
            st.setSetPoint(0);
            st.setAveragingLength(1);
        }
        sensor.sensorPanelChanged(false);

        org.gt6modern.neoforge.machine.CatalogMassStorageRuntime sourceStore =
                source.massStorage();
        org.gt6modern.neoforge.machine.CatalogMassStorageRuntime receiverStore =
                receiver.massStorage();
        B04PortalCrossWorldGameTests.require(sourceStore != null && receiverStore != null,
                "mass storage runtimes must exist");

        final int sourceCapacity = sourceStore.capacity();
        B04PortalCrossWorldGameTests.require(sourceCapacity > 0,
                "source capacity must be positive");
        B04PortalCrossWorldGameTests.require(sourceStore.wholeCount() == 0
                        && sourceStore.partialUnits() == 0,
                "source must start empty");
        B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 0
                        && receiverStore.partialUnits() == 0,
                "receiver must start empty");

        java.util.function.IntFunction<net.minecraft.world.item.ItemStack> copper = n ->
                org.gt6modern.neoforge.item.MaterialFormStacks.create(
                        org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "ingot", n);

        final org.gt6modern.core.attachment.AttachmentId controllerId =
                org.gt6modern.neoforge.attachment.Gt6Attachments.CATALOG
                        .byItem(org.gt6modern.core.registry.NamespacedId.parse(
                                "gt6modern:standalone_multi_item_technological_1025"))
                        .orElseThrow().id();
        final org.gt6modern.core.attachment.AttachmentId shutterId =
                org.gt6modern.neoforge.attachment.Gt6Attachments.CATALOG
                        .byItem(org.gt6modern.core.registry.NamespacedId.parse(
                                "gt6modern:standalone_multi_item_technological_1026"))
                        .orElseThrow().id();

        // Real player-installed controller (EAST) and shutter (UP).
        installCover(fixture.bPlayer, nether, receiverPos,
                net.minecraft.core.Direction.EAST, 1025);
        installCover(fixture.bPlayer, nether, receiverPos,
                net.minecraft.core.Direction.UP, 1026);

        // held UP handler is captured once and never replaced.
        final net.neoforged.neoforge.items.IItemHandler[] heldUp = {null};

        // final receiver cumulative count after cycle N is 2 + 2*cycleIndex.
        java.util.function.IntConsumer assertChain = (expected) -> {
            int wantWhole = expected; // source reading/state
            org.gt6modern.core.machine.sensor.SensorReading reading =
                    sensor.sensorReading().orElseThrow(
                            () -> new GameTestAssertException("sensor reading absent"));
            B04PortalCrossWorldGameTests.require(reading.value() == wantWhole
                            && reading.max() == sourceCapacity,
                    "sensor reading expected " + wantWhole + "/" + sourceCapacity
                            + " but was " + reading.value() + "/" + reading.max());
            org.gt6modern.core.machine.sensor.SensorState st = sensor.sensorState();
            B04PortalCrossWorldGameTests.require(st.currentValue() == wantWhole
                            && st.currentMax() == sourceCapacity,
                    "sensor state expected " + wantWhole + "/" + sourceCapacity
                            + " but was " + st.currentValue() + "/" + st.currentMax());

            int owSignal = ow.getBlockState(sensorPos)
                    .getSignal(ow, sensorPos, net.minecraft.core.Direction.EAST);
            B04PortalCrossWorldGameTests.require(owSignal == (wantWhole > 0 ? 15 : 0),
                    "OW sensor physical WEST expected " + (wantWhole > 0 ? 15 : 0)
                            + " but was " + owSignal);

            int bPortal = fixture.bBe().portal().redstoneOutput(
                    net.minecraft.core.Direction.EAST.ordinal());
            B04PortalCrossWorldGameTests.require(bPortal == (wantWhole > 0 ? 15 : 0),
                    "B portal EAST signal expected " + (wantWhole > 0 ? 15 : 0)
                            + " but was " + bPortal);

            int bSignal = nether.getBlockState(bPos)
                    .getSignal(nether, bPos, net.minecraft.core.Direction.EAST);
            B04PortalCrossWorldGameTests.require(bSignal == (wantWhole > 0 ? 15 : 0),
                    "B physical WEST expected " + (wantWhole > 0 ? 15 : 0)
                            + " but was " + bSignal);

            boolean stopped = receiver.attachments().hostState().stopped();
            B04PortalCrossWorldGameTests.require(stopped == (wantWhole == 0),
                    "receiver stopped expected " + (wantWhole == 0) + " but was " + stopped);

            org.gt6modern.core.attachment.AttachmentId eastId = receiver.attachments()
                    .attachment(org.gt6modern.core.attachment.AttachmentSide.EAST)
                    .orElseThrow(() -> new GameTestAssertException("EAST controller attachment must persist"))
                    .id();
            org.gt6modern.core.attachment.AttachmentId upId = receiver.attachments()
                    .attachment(org.gt6modern.core.attachment.AttachmentSide.UP)
                    .orElseThrow(() -> new GameTestAssertException("UP shutter attachment must persist"))
                    .id();
            B04PortalCrossWorldGameTests.require(eastId.equals(controllerId),
                    "EAST controller attachment must persist, was " + eastId);
            B04PortalCrossWorldGameTests.require(upId.equals(shutterId),
                    "UP shutter attachment must persist, was " + upId);

            net.neoforged.neoforge.items.IItemHandler up =
                    receiver.itemHandler(net.minecraft.core.Direction.UP);
            if (wantWhole == 0) {
                B04PortalCrossWorldGameTests.require(up == null,
                        "UP item handler must be null while stopped");
            } else {
                B04PortalCrossWorldGameTests.require(up != null,
                        "UP item handler must exist while running");
            }
        };

        net.minecraft.gametest.framework.GameTestSequence seq = helper.startSequence();

        // Phase 0: natural registration + empty baseline.
        seq.thenWaitUntil(() -> {
            var aBe = fixture.aBe();
            var bBe = fixture.bBe();
            B04PortalCrossWorldGameTests.require(aBe != null && bBe != null,
                    "portal BEs must exist");
            long aOwn = B04PortalCrossWorldGameTests.readNodeId(aBe.portal());
            long bOwn = B04PortalCrossWorldGameTests.readNodeId(bBe.portal());
            B04PortalCrossWorldGameTests.require(aOwn > 0 && bOwn > 0 && aOwn != bOwn,
                    "portals must be naturally registered");
            B04PortalCrossWorldGameTests.require(
                    aBe.portal().targetNodeId() == bOwn
                            && bBe.portal().targetNodeId() == aOwn,
                    "portals must target each other");
            B04PortalCrossWorldGameTests.require(aBe.portal().isRegistered()
                            && bBe.portal().isRegistered(),
                    "portals must be registered");
        });
        seq.thenWaitUntil(() -> assertChain.accept(0));

        // Phase 1: source insert 3 -> drive receiver, capture held UP view.
        seq.thenExecute(() -> {
            net.neoforged.neoforge.items.IItemHandler src =
                    source.itemHandler(net.minecraft.core.Direction.UP);
            B04PortalCrossWorldGameTests.require(src != null, "source UP handler must exist");
            net.minecraft.world.item.ItemStack remain = src.insertItem(0, copper.apply(3), false);
            B04PortalCrossWorldGameTests.require(remain.isEmpty(),
                    "source insert of 3 must fully forward");
        });
        seq.thenWaitUntil(() -> {
            assertChain.accept(3);
            B04PortalCrossWorldGameTests.require(sourceStore.wholeCount() == 3,
                    "source whole must be 3 but was " + sourceStore.wholeCount());
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 0,
                    "receiver whole must remain 0 before explicit insert but was "
                            + receiverStore.wholeCount());
        });
        seq.thenExecute(() -> {
            net.neoforged.neoforge.items.IItemHandler up =
                    receiver.itemHandler(net.minecraft.core.Direction.UP);
            B04PortalCrossWorldGameTests.require(up != null, "UP handler must exist at 15");
            heldUp[0] = up;
            net.minecraft.world.item.ItemStack in = up.getStackInSlot(0);
            B04PortalCrossWorldGameTests.require(in.isEmpty(),
                    "UP insert slot must be empty, had " + in);
            net.minecraft.world.item.ItemStack ex = up.getStackInSlot(1);
            B04PortalCrossWorldGameTests.require(ex.isEmpty(),
                    "UP extract slot must be empty before explicit insert, had " + ex);
            net.minecraft.world.item.ItemStack sim = up.insertItem(0, copper.apply(2), true);
            B04PortalCrossWorldGameTests.require(sim.isEmpty(),
                    "UP simulate insert must be accepted, got " + sim);
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 0,
                    "UP simulate must not mutate, was " + receiverStore.wholeCount());
            net.minecraft.world.item.ItemStack real = up.insertItem(0, copper.apply(2), false);
            B04PortalCrossWorldGameTests.require(real.isEmpty(),
                    "UP execute insert must be accepted, got " + real);
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 2,
                    "receiver whole must be 2 after explicit insert but was "
                            + receiverStore.wholeCount());
            B04PortalCrossWorldGameTests.require(receiverStore.partialUnits() == 0,
                    "receiver partial must be 0 but was " + receiverStore.partialUnits());
            net.minecraft.world.item.ItemStack ex2 = up.extractItem(1, 2, true);
            B04PortalCrossWorldGameTests.require(!ex2.isEmpty() && ex2.getCount() == 2
                            && net.minecraft.world.item.ItemStack.matches(ex2, copper.apply(2)),
                    "UP extract slot must hold 2 canonical copper, had " + ex2);
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 2,
                    "receiver whole must stay 2 after extract sim but was "
                            + receiverStore.wholeCount());
        });

        // Two natural stop/resume cycles.
        for (int cycle = 0; cycle < 2; cycle++) {
            final int before = 2 + cycle * 2;
            final int tag = cycle + 1;

            // Stop: extract exactly 3 from source slot1.
            seq.thenExecute(() -> {
                net.neoforged.neoforge.items.IItemHandler src =
                        source.itemHandler(net.minecraft.core.Direction.UP);
                B04PortalCrossWorldGameTests.require(src != null,
                        "source UP handler must exist (stop " + tag + ")");
                net.minecraft.world.item.ItemStack ex = src.extractItem(1, 3, false);
                B04PortalCrossWorldGameTests.require(!ex.isEmpty() && ex.getCount() == 3
                                && net.minecraft.world.item.ItemStack.matches(ex, copper.apply(3)),
                        "stop " + tag + ": source extract must yield 3 canonical copper, got " + ex);
                B04PortalCrossWorldGameTests.require(sourceStore.wholeCount() == 0,
                        "stop " + tag + ": source whole must be 0 but was "
                                + sourceStore.wholeCount());
            });
            seq.thenWaitUntil(() -> assertChain.accept(0));

            // Held-view rejection while stopped.
            seq.thenExecute(() -> {
                B04PortalCrossWorldGameTests.require(receiver.itemHandler(
                                net.minecraft.core.Direction.UP) == null,
                        "stop " + tag + ": UP handler must be null");
                net.minecraft.world.item.ItemStack in = copper.apply(2);
                net.minecraft.world.item.ItemStack simRemain =
                        heldUp[0].insertItem(0, in.copy(), true);
                B04PortalCrossWorldGameTests.require(
                        net.minecraft.world.item.ItemStack.matches(simRemain, in),
                        "stop " + tag + ": held simulate insert must return unchanged, got "
                                + simRemain);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "stop " + tag + ": held simulate must not mutate, was "
                                + receiverStore.wholeCount());
                net.minecraft.world.item.ItemStack simEx = heldUp[0].extractItem(1, 2, true);
                B04PortalCrossWorldGameTests.require(simEx.isEmpty(),
                        "stop " + tag + ": held simulate extract must be empty, got " + simEx);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "stop " + tag + ": held simulate extract must not mutate, was "
                                + receiverStore.wholeCount());
                net.minecraft.world.item.ItemStack remain =
                        heldUp[0].insertItem(0, in.copy(), false);
                B04PortalCrossWorldGameTests.require(
                        net.minecraft.world.item.ItemStack.matches(remain, in),
                        "stop " + tag + ": held insert must return unchanged, got " + remain);
                net.minecraft.world.item.ItemStack ex = heldUp[0].extractItem(1, 2, false);
                B04PortalCrossWorldGameTests.require(ex.isEmpty(),
                        "stop " + tag + ": held extract must be empty, got " + ex);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "stop " + tag + ": receiver whole must stay " + before + " but was "
                                + receiverStore.wholeCount());
            });
            seq.thenIdle(3);
            seq.thenExecute(() -> {
                assertChain.accept(0);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "stop " + tag + " idle: receiver whole must stay " + before
                                + " but was " + receiverStore.wholeCount());
            });

            // Resume: insert 3 into source -> running.
            seq.thenExecute(() -> {
                net.neoforged.neoforge.items.IItemHandler src =
                        source.itemHandler(net.minecraft.core.Direction.UP);
                B04PortalCrossWorldGameTests.require(src != null,
                        "source UP handler must exist (resume " + tag + ")");
                net.minecraft.world.item.ItemStack remain =
                        src.insertItem(0, copper.apply(3), false);
                B04PortalCrossWorldGameTests.require(remain.isEmpty(),
                        "resume " + tag + ": source insert of 3 must fully forward");
            });
            seq.thenWaitUntil(() -> {
                assertChain.accept(3);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "resume " + tag + ": receiver whole must stay " + before + " but was "
                                + receiverStore.wholeCount());
            });

            // Simulate + execute 2 through held UP handler.
            seq.thenExecute(() -> {
                net.neoforged.neoforge.items.IItemHandler freshUp =
                        receiver.itemHandler(net.minecraft.core.Direction.UP);
                B04PortalCrossWorldGameTests.require(freshUp != null,
                        "resume " + tag + ": fresh UP handler must be non-null");
                net.minecraft.world.item.ItemStack accept = copper.apply(2);
                net.minecraft.world.item.ItemStack simRemain =
                        freshUp.insertItem(0, accept.copy(), true);
                B04PortalCrossWorldGameTests.require(simRemain.isEmpty(),
                        "resume " + tag + ": fresh simulate insert must be accepted, got "
                                + simRemain);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "resume " + tag + ": fresh simulate must not mutate, was "
                                + receiverStore.wholeCount());
                net.minecraft.world.item.ItemStack heldSimRemain =
                        heldUp[0].insertItem(0, accept.copy(), true);
                B04PortalCrossWorldGameTests.require(heldSimRemain.isEmpty(),
                        "resume " + tag + ": held simulate insert must be accepted, got "
                                + heldSimRemain);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before,
                        "resume " + tag + ": held simulate must not mutate, was "
                                + receiverStore.wholeCount());
                net.minecraft.world.item.ItemStack realRemain =
                        heldUp[0].insertItem(0, accept, false);
                B04PortalCrossWorldGameTests.require(realRemain.isEmpty(),
                        "resume " + tag + ": execute insert must be accepted, got " + realRemain);
                B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == before + 2,
                        "resume " + tag + ": receiver whole after execute must be "
                                + (before + 2) + " but was " + receiverStore.wholeCount());
            });
        }

        // Final checks.
        seq.thenExecute(() -> {
            assertChain.accept(3);
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 6,
                    "final receiver whole must be 6 but was " + receiverStore.wholeCount());
            B04PortalCrossWorldGameTests.require(receiverStore.partialUnits() == 0,
                    "final receiver partial must be 0 but was " + receiverStore.partialUnits());
            B04PortalCrossWorldGameTests.require(sourceStore.wholeCount() == 3,
                    "final source whole must be 3 but was " + sourceStore.wholeCount());
            net.minecraft.world.item.ItemStack sim = heldUp[0].extractItem(1, 6, true);
            B04PortalCrossWorldGameTests.require(!sim.isEmpty() && sim.getCount() == 6
                            && net.minecraft.world.item.ItemStack.matches(sim, copper.apply(6)),
                    "final simulate extract must yield 6 canonical copper, got " + sim);
            B04PortalCrossWorldGameTests.require(receiverStore.wholeCount() == 6,
                    "final receiver whole must stay 6 but was " + receiverStore.wholeCount());
            long finalATicks =
                    ((org.gt6modern.neoforge.machine.MachineBlockEntity) fixture.aBe())
                            .observedServerTicks();
            long finalBTicks =
                    ((org.gt6modern.neoforge.machine.MachineBlockEntity) fixture.bBe())
                            .observedServerTicks();
            long finalOWTime = ow.getGameTime();
            long finalNetherTime = nether.getGameTime();
            B04PortalCrossWorldGameTests.require(finalATicks - initialATicks > 0,
                    "A observedServerTicks must advance, was " + finalATicks);
            B04PortalCrossWorldGameTests.require(finalBTicks - initialBTicks > 0,
                    "B observedServerTicks must advance, was " + finalBTicks);
            B04PortalCrossWorldGameTests.require(finalOWTime - initialOWTime > 0,
                    "OW gameTime must advance, was " + finalOWTime);
            B04PortalCrossWorldGameTests.require(finalNetherTime - initialNetherTime > 0,
                    "Nether gameTime must advance, was " + finalNetherTime);
            System.out.println("[B04-CTRL] FINAL source=" + sourceStore.wholeCount()
                    + "/" + sourceCapacity
                    + " receiverWhole=" + receiverStore.wholeCount()
                    + " receiverPartial=" + receiverStore.partialUnits()
                    + " OWobservedServerTicks=" + sensor.observedServerTicks()
                    + " gameTime=" + ow.getGameTime()
                    + " dATicks=" + (finalATicks - initialATicks)
                    + " dBTicks=" + (finalBTicks - initialBTicks)
                    + " dOWTime=" + (finalOWTime - initialOWTime)
                    + " dNetherTime=" + (finalNetherTime - initialNetherTime));
        });
        seq.thenSucceed();
    }

    /** Real player install of the given cover suffix on the given face. Asserts exactly one consumed. */
    private static void installCover(
            net.neoforged.neoforge.common.util.FakePlayer player,
            net.minecraft.server.level.ServerLevel level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.core.Direction face, int suffix) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                "gt6modern:standalone_multi_item_technological_" + suffix));
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            throw new GameTestAssertException("missing catalog item " + suffix);
        }
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item, 2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        double hx = pos.getX() + 0.5 + face.getStepX() * 0.5;
        double hy = pos.getY() + 0.5 + face.getStepY() * 0.5;
        double hz = pos.getZ() + 0.5 + face.getStepZ() * 0.5;
        player.setPos(hx, hy, hz);
        net.minecraft.world.phys.BlockHitResult hit =
                new net.minecraft.world.phys.BlockHitResult(
                        new net.minecraft.world.phys.Vec3(hx, hy, hz), face, pos, false);
        net.minecraft.world.InteractionResult result = player.gameMode.useItemOn(
                player, level, player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND),
                net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        if (result == net.minecraft.world.InteractionResult.FAIL) {
            throw new GameTestAssertException("cover " + suffix + " install failed");
        }
        if (stack.getCount() != 1) {
            throw new GameTestAssertException(
                    "cover " + suffix + " install must consume exactly one, now " + stack.getCount());
        }
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                net.minecraft.world.item.ItemStack.EMPTY);
    }

    /** Source chunk unload: held views are permanently closed, never restored. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void portalSourceChunkReloadRejectsOldViews(GameTestHelper helper) {
        chunkReloadRun(helper, true);
    }

    /** Partner chunk unload: held views must dynamically restore to fresh resources. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void portalPartnerChunkReloadRestoresThreeMedia(GameTestHelper helper) {
        chunkReloadRun(helper, false);
    }

    private static void chunkReloadRun(GameTestHelper helper, boolean sourceUnload) {
        int baseX = sourceUnload ? 1_170_000 : 1_180_000;
        int baseZ = baseX;
        B04PortalCrossWorldGameTests.PairFixture fixture =
                B04PortalCrossWorldGameTests.PairFixture.allocate(baseX, baseZ);
        fixture.setup(helper, sourceUnload ? "chunkreload_src" : "chunkreload_partner");

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;

        // PairFixture already placed & activated A portal, B portal, B.SOUTH chest.
        BlockPos bDrumPos = bPos.relative(Direction.WEST);
        BlockPos bBatteryPos = bPos.relative(Direction.EAST);

        MachineCatalogEntry drumEntry =
                MachineCatalog.loadDefault().getByLegacyId(32067).getFirst();
        require(drumEntry != null, "drum catalog entry 32067 missing");
        ResourceLocation drumId = ResourceLocation.parse(drumEntry.id().toString());
        var drumHolder = Gt6Blocks.machineBlocks().get(drumId);
        require(drumHolder != null, "drum block missing for " + drumId);
        var drumBlock = drumHolder.get();

        ResourceLocation batteryId = ResourceLocation.parse("gt6modern:machine/battery_box/14000");
        var batteryHolder = Gt6Blocks.machineBlocks().get(batteryId);
        require(batteryHolder != null, "battery block missing for " + batteryId);
        var batteryBlock = batteryHolder.get();

        fixture.place(nether, bDrumPos, drumBlock.defaultBlockState());
        fixture.place(nether, bBatteryPos, batteryBlock.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        require(nether.getBlockState(bBatteryPos.relative(Direction.EAST)).isAir(),
                "B battery front must be air");
        require(new net.minecraft.world.level.ChunkPos(bDrumPos)
                        .equals(new net.minecraft.world.level.ChunkPos(bPos)),
                "drum outside B chunk");
        require(new net.minecraft.world.level.ChunkPos(bBatteryPos)
                        .equals(new net.minecraft.world.level.ChunkPos(bPos)),
                "battery outside B chunk");

        var drumBe = nether.getBlockEntity(bDrumPos);
        require(drumBe instanceof CatalogFluidStorageBlockEntity, "drum BE type");
        final CatalogFluidStorageBlockEntity drum = (CatalogFluidStorageBlockEntity) drumBe;
        var batteryBe = nether.getBlockEntity(bBatteryPos);
        require(batteryBe instanceof PassiveBatteryBlockEntity, "battery BE type");
        final PassiveBatteryBlockEntity battery = (PassiveBatteryBlockEntity) batteryBe;
        final ChestBlockEntity chest =
                B04PortalCrossWorldGameTests.requireChest(nether, fixture.bChestPos);

        // Install & configure the real A.NORTH item cover exactly once.
        chunkReloadInstallCover(fixture);

        final MachineBlockEntity aOriginal = fixture.aBe();
        final MachineBlockEntity bOriginal = fixture.bBe();
        require(aOriginal != null && bOriginal != null, "original portal BEs missing");

        final LevelChunk aChunkOriginal =
                overworld.getChunkSource().getChunkNow(new net.minecraft.world.level.ChunkPos(aPos).x,
                        new net.minecraft.world.level.ChunkPos(aPos).z);
        final LevelChunk bChunkOriginal =
                nether.getChunkSource().getChunkNow(new net.minecraft.world.level.ChunkPos(bPos).x,
                        new net.minecraft.world.level.ChunkPos(bPos).z);
        require(aChunkOriginal != null && bChunkOriginal != null, "original chunks missing");

        // Snapshot portal save + attachment persistent tags AFTER configure.
        final CompoundTag aPortalSave = aOriginal.portal().save();
        final CompoundTag bPortalSave = bOriginal.portal().save();
        final CompoundTag aAttachSave = aOriginal.attachments().savePersistent();
        final CompoundTag bAttachSave = bOriginal.attachments().savePersistent();
        require(aPortalSave.getInt("schema_version") == 1
                        && aPortalSave.getBoolean("active"), "A portal schema/active mismatch");
        require(bPortalSave.getInt("schema_version") == 1
                        && bPortalSave.getBoolean("active"), "B portal schema/active mismatch");

        final net.minecraft.world.level.ChunkPos missingChunk =
                new net.minecraft.world.level.ChunkPos(sourceUnload ? aPos : bPos);
        final net.minecraft.world.level.ChunkPos otherChunk =
                new net.minecraft.world.level.ChunkPos(sourceUnload ? bPos : aPos);
        final ServerLevel missingLevel = sourceUnload ? overworld : nether;
        final ServerLevel otherLevel = sourceUnload ? nether : overworld;

        final MachineBlockEntity[] freshA = {aOriginal};
        final MachineBlockEntity[] freshB = {bOriginal};
        final ChestBlockEntity[] freshChest = {chest};
        final CatalogFluidStorageBlockEntity[] freshDrum = {drum};
        final PassiveBatteryBlockEntity[] freshBattery = {battery};
        final PortalReloadViews[] heldViews = {null};
        final PortalReloadSnapshot[] snapshot = {null};
        final long[] gameTimeBefore = {0L};
        final long[] otherGameTimeBefore = {0L};
        final long[] otherObservedBefore = {0L};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    require(fixture.aBe() == aOriginal, "fixture A BE identity changed");
                    require(fixture.bBe() == bOriginal, "fixture B BE identity changed");
                    chunkReloadRequirePair(aOriginal, bOriginal);
                })
                .thenExecute(() -> {
                    MachineBlockEntity a = fixture.aBe();
                    MachineBlockEntity b = fixture.bBe();
                    freshA[0] = a;
                    freshB[0] = b;

                    heldViews[0] = chunkReloadViews(overworld, aPos);
                    chunkReloadSeed(heldViews[0], freshChest[0], freshDrum[0], freshBattery[0]);
                    snapshot[0] = PortalReloadSnapshot.capture(
                            freshChest[0], freshDrum[0], freshBattery[0]);

                    missingLevel.getChunkSource().save(true);
                    fixture.releaseOwnedChunk(missingLevel);
                })
                .thenWaitUntil(() -> {
                    require(missingLevel.getChunkSource().getChunkNow(
                                    missingChunk.x, missingChunk.z) == null,
                            "missing chunk still loaded");
                    require((sourceUnload ? freshA[0] : freshB[0]).isRemoved(),
                            "old selected portal not removed");
                    if (!sourceUnload) {
                        require(freshChest[0].isRemoved(), "old B chest not removed");
                        require(freshDrum[0].isRemoved(), "old B drum not removed");
                        require(freshBattery[0].isRemoved(), "old B battery not removed");
                    }
                    LevelChunk liveOtherChunk = otherLevel.getChunkSource().getChunkNow(
                            otherChunk.x, otherChunk.z);
                    require(liveOtherChunk == (sourceUnload ? bChunkOriginal : aChunkOriginal),
                            "other chunk identity changed unexpectedly");
                    require(liveOtherChunk.getBlockEntities().get(sourceUnload ? bPos : aPos)
                                    == (sourceUnload ? bOriginal : aOriginal),
                            "other portal BE identity changed unexpectedly");
                    require(!(sourceUnload ? bOriginal : aOriginal).isRemoved(),
                            "other portal BE removed unexpectedly");
                })
                .thenExecute(() -> {
                    gameTimeBefore[0] = missingLevel.getGameTime();
                    otherGameTimeBefore[0] = otherLevel.getGameTime();
                    MachineBlockEntity liveOther = sourceUnload ? freshB[0] : freshA[0];
                    otherObservedBefore[0] = liveOther.observedServerTicks();
                })
                .thenExecuteFor(45, () -> {
                    require(missingLevel.getChunkSource().getChunkNow(
                                    missingChunk.x, missingChunk.z) == null,
                            "missing chunk loaded during window");
                    require(!missingLevel.getForcedChunks().contains(missingChunk.toLong()),
                            "missing chunk still forced");
                    B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(
                            missingLevel, missingChunk);

                    MachineBlockEntity liveOther = sourceUnload ? freshB[0] : freshA[0];
                    require(liveOther == (sourceUnload ? bOriginal : aOriginal),
                            "other portal identity changed");
                    require(!liveOther.isRemoved(), "other portal removed");

                    LevelChunk liveOtherChunk = otherLevel.getChunkSource()
                            .getChunkNow(otherChunk.x, otherChunk.z);
                    require(liveOtherChunk != null, "other live chunk missing");
                    require(liveOtherChunk == (sourceUnload ? bChunkOriginal : aChunkOriginal),
                            "other live chunk identity changed");
                    require(liveOtherChunk.getBlockEntities().get(sourceUnload ? bPos : aPos) == liveOther,
                            "other live chunk missing live portal");
                    if (sourceUnload) {
                        require(liveOtherChunk.getBlockEntities().get(fixture.bChestPos) == chest,
                                "other live chunk chest mismatch");
                        require(liveOtherChunk.getBlockEntities().get(bDrumPos) == drum,
                                "other live chunk drum mismatch");
                        require(liveOtherChunk.getBlockEntities().get(bBatteryPos) == battery,
                                "other live chunk battery mismatch");
                        require(!chest.isRemoved(), "other chest removed");
                        require(!drum.isRemoved(), "other drum removed");
                        require(!battery.isRemoved(), "other battery removed");
                    }

                    chunkReloadAssertClosed(heldViews[0]);
                    snapshot[0].check(freshChest[0], freshDrum[0], freshBattery[0]);
                    require(missingLevel.getChunkSource().getChunkNow(
                                    missingChunk.x, missingChunk.z) == null,
                            "missing chunk forced during window");
                    B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(
                            missingLevel, missingChunk);
                })
                .thenExecute(() -> {
                    require(missingLevel.getGameTime() - gameTimeBefore[0] >= 45L,
                            "missing level game time did not advance");
                    require(otherLevel.getGameTime() - otherGameTimeBefore[0] >= 45L,
                            "other level game time did not advance");
                    MachineBlockEntity liveOther = sourceUnload ? freshB[0] : freshA[0];
                    require(liveOther.observedServerTicks() - otherObservedBefore[0] >= 45L,
                            "observedServerTicks did not advance");

                    LevelChunk rebuilt = fixture.reacquireOwnedChunk(missingLevel);
                    require(rebuilt != null, "reacquire returned null");
                    require(rebuilt != (sourceUnload ? aChunkOriginal : bChunkOriginal),
                            "rebuilt chunk not fresh instance");

                    BlockPos rebuiltPos = sourceUnload ? aPos : bPos;
                    var rebuiltBe = rebuilt.getBlockEntities().get(rebuiltPos);
                    require(rebuiltBe instanceof MachineBlockEntity, "rebuilt BE type");
                    MachineBlockEntity newBe = (MachineBlockEntity) rebuiltBe;
                    require(newBe != (sourceUnload ? aOriginal : bOriginal),
                            "rebuilt BE same identity");
                    require(!newBe.isRemoved(), "rebuilt BE removed");
                    if (sourceUnload) {
                        freshA[0] = newBe;
                    } else {
                        freshB[0] = newBe;
                    }

                    if (!sourceUnload) {
                        var nChest = rebuilt.getBlockEntities().get(fixture.bChestPos);
                        require(nChest instanceof ChestBlockEntity, "rebuilt chest type");
                        freshChest[0] = (ChestBlockEntity) nChest;
                        require(freshChest[0] != chest, "rebuilt chest not fresh");
                        require(!freshChest[0].isRemoved(), "rebuilt chest removed");
                        var nDrum = rebuilt.getBlockEntities().get(bDrumPos);
                        require(nDrum instanceof CatalogFluidStorageBlockEntity, "rebuilt drum type");
                        freshDrum[0] = (CatalogFluidStorageBlockEntity) nDrum;
                        require(freshDrum[0] != drum, "rebuilt drum not fresh");
                        require(!freshDrum[0].isRemoved(), "rebuilt drum removed");
                        var nBatt = rebuilt.getBlockEntities().get(bBatteryPos);
                        require(nBatt instanceof PassiveBatteryBlockEntity, "rebuilt battery type");
                        freshBattery[0] = (PassiveBatteryBlockEntity) nBatt;
                        require(freshBattery[0] != battery, "rebuilt battery not fresh");
                        require(!freshBattery[0].isRemoved(), "rebuilt battery removed");
                    }

                    // Portal save tags + attachment tags preserved exactly.
                    require(freshA[0].portal().save().equals(aPortalSave),
                            "A portal save not preserved");
                    require(freshB[0].portal().save().equals(bPortalSave),
                            "B portal save not preserved");
                    require(freshA[0].attachments().savePersistent().equals(aAttachSave),
                            "A attachment tags not preserved");
                    require(freshB[0].attachments().savePersistent().equals(bAttachSave),
                            "B attachment tags not preserved");

                    snapshot[0].check(freshChest[0], freshDrum[0], freshBattery[0]);

                    if (sourceUnload) {
                        chunkReloadAssertClosed(heldViews[0]);
                    }
                })
                .thenWaitUntil(() -> {
                    chunkReloadRequirePair(freshA[0], freshB[0]);
                })
                .thenExecute(() -> {
                    long freshAId = readNodeId(freshA[0].portal());
                    long freshBId = readNodeId(freshB[0].portal());
                    long oldSelfId = sourceUnload
                            ? readNodeId(aOriginal.portal()) : readNodeId(bOriginal.portal());
                    long otherId = sourceUnload
                            ? readNodeId(bOriginal.portal()) : readNodeId(aOriginal.portal());
                    long freshSelfId = sourceUnload ? freshAId : freshBId;
                    require(freshSelfId != oldSelfId, "rebuilt node id not fresh");
                    long otherNow = sourceUnload ? freshBId : freshAId;
                    require(otherNow == otherId, "non-reloaded node id changed");
                })
                .thenExecute(() -> {
                    if (sourceUnload) {
                        chunkReloadAssertClosed(heldViews[0]);
                        snapshot[0].check(freshChest[0], freshDrum[0], freshBattery[0]);

                        PortalReloadViews fresh = chunkReloadViews(overworld, aPos);
                        require(fresh.items() != heldViews[0].items(), "fresh items views not distinct");
                        require(fresh.fluids() != heldViews[0].fluids(), "fresh fluids views not distinct");
                        require(fresh.energy() != heldViews[0].energy(), "fresh energy views not distinct");
                        chunkReloadExerciseRestored(
                                fresh, freshChest[0], freshDrum[0], freshBattery[0]);
                        PortalReloadSnapshot after = PortalReloadSnapshot.capture(
                                freshChest[0], freshDrum[0], freshBattery[0]);
                        chunkReloadAssertClosed(heldViews[0]);
                        after.check(freshChest[0], freshDrum[0], freshBattery[0]);
                    } else {
                        chunkReloadExerciseRestored(
                                heldViews[0], freshChest[0], freshDrum[0], freshBattery[0]);
                        snapshot[0].check(chest, drum, battery);
                    }

                    MachineBlockEntity liveOther = sourceUnload ? freshB[0] : freshA[0];
                    require(liveOther == (sourceUnload ? bOriginal : aOriginal),
                            "live other BE changed at end");
                })
                .thenSucceed();
    }

    private record PortalReloadViews(IItemHandler items, IFluidHandler fluids, Gt6EnergyHandler energy) {}

    private static PortalReloadViews chunkReloadViews(ServerLevel level, BlockPos pos) {
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.EAST);
        Gt6EnergyHandler energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.WEST);
        require(items != null, "items capability missing");
        require(fluids != null, "fluids capability missing");
        require(energy != null, "energy capability missing");
        return new PortalReloadViews(items, fluids, energy);
    }

    private static void chunkReloadRequirePair(MachineBlockEntity a, MachineBlockEntity b) {
        require(a != null, "a is null");
        require(b != null, "b is null");
        require(!a.isRemoved(), "a is removed");
        require(!b.isRemoved(), "b is removed");
        var ra = a.portal();
        var rb = b.portal();
        require(ra != null, "ra is null");
        require(rb != null, "rb is null");
        require(ra.active(), "ra not active");
        require(rb.active(), "rb not active");
        require(ra.isRegistered(), "ra not registered");
        require(rb.isRegistered(), "rb not registered");
        long ida = readNodeId(ra);
        long idb = readNodeId(rb);
        require(ida > 0, "ida not positive");
        require(idb > 0, "idb not positive");
        require(ida != idb, "ida equals idb");
        require(ra.targetNodeId() == idb, "ra target mismatch");
        require(rb.targetNodeId() == ida, "rb target mismatch");
    }

    private static FluidStack chunkReloadWater() {
        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        CompoundTag tag = new CompoundTag();
        tag.putString("b04", "chunkreload");
        water.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return water;
    }

    private static void chunkReloadAssertClosed(PortalReloadViews held) {
        IItemHandler items = held.items();
        require(items.getSlots() == 0, "items slots not 0");
        require(items.getStackInSlot(0).isEmpty(), "items slot 0 not empty");
        require(items.getSlotLimit(0) == 0, "items slot limit not 0");
        require(!items.isItemValid(0, taggedIron()), "items slot 0 valid");
        for (boolean simulate : new boolean[] {true, false}) {
            require(ItemStack.matches(taggedIron(), items.insertItem(0, taggedIron(), simulate)), "items insert changed stack");
            require(items.extractItem(0, 1, simulate).isEmpty(), "items extract not empty");
        }

        IFluidHandler fluids = held.fluids();
        require(fluids.getTanks() == 0, "fluids tanks not 0");
        require(fluids.getFluidInTank(0).isEmpty(), "fluids tank 0 not empty");
        require(fluids.getTankCapacity(0) == 0, "fluids tank capacity not 0");
        require(!fluids.isFluidValid(0, chunkReloadWater()), "fluids tank 0 valid");
        for (IFluidHandler.FluidAction action : new IFluidHandler.FluidAction[] {IFluidHandler.FluidAction.SIMULATE, IFluidHandler.FluidAction.EXECUTE}) {
            require(fluids.fill(chunkReloadWater(), action) == 0, "fluids fill not 0");
            require(fluids.drain(chunkReloadWater(), action).isEmpty(), "fluids drain stack not empty");
            require(fluids.drain(1000, action).isEmpty(), "fluids drain amount not empty");
        }

        Gt6EnergyHandler energy = held.energy();
        require(energy.energyType().equals(StarterEnergyTypes.ELECTRICITY), "energy type mismatch");
        require(!energy.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY), "energy accepts electricity");
        for (boolean simulate : new boolean[] {true, false}) {
            EnergyReception reception = energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), simulate);
            require(reception.acceptedPackets() == 0, "reception accepted packets not 0");
            require(reception.storedUnits() == 0, "reception stored units not 0");
            require(!reception.overcharged(), "reception overcharged");
        }
    }

    private record PortalReloadSnapshot(ItemStack[] slots, FluidStack fluid, long energy) {
        private static PortalReloadSnapshot capture(ChestBlockEntity chest, CatalogFluidStorageBlockEntity drum, PassiveBatteryBlockEntity battery) {
            ItemStack[] slots = new ItemStack[chest.getContainerSize()];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = chest.getItem(i).copy();
            }
            FluidStack fluid = drum.fluidHandler(Direction.UP).getFluidInTank(0).copy();
            long energy = battery.energyStored();
            return new PortalReloadSnapshot(slots, fluid, energy);
        }

        private void check(ChestBlockEntity chest, CatalogFluidStorageBlockEntity drum, PassiveBatteryBlockEntity battery) {
            require(chest.getContainerSize() == this.slots.length, "container size mismatch");
            for (int i = 0; i < this.slots.length; i++) {
                require(ItemStack.matches(this.slots[i], chest.getItem(i)), "slot " + i + " mismatch");
            }
            FluidStack current = drum.fluidHandler(Direction.UP).getFluidInTank(0);
            require(current.getFluid() == this.fluid.getFluid(), "fluid type mismatch");
            require(current.getAmount() == this.fluid.getAmount(), "fluid amount mismatch");
            require(current.getComponentsPatch().equals(this.fluid.getComponentsPatch()), "fluid components mismatch");
            require(battery.energyStored() == this.energy, "energy mismatch");
        }
    }

    private static void chunkReloadInstallCover(B04PortalCrossWorldGameTests.PairFixture fixture) {
        var aPlayer = fixture.aPlayer;
        net.minecraft.server.level.ServerLevel level = fixture.overworld;
        net.minecraft.core.BlockPos pos = fixture.aPos;
        aPlayer.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

        ItemStack cover = new ItemStack(Gt6Items.ITEM_FILTER_COVER.get());
        aPlayer.setItemInHand(InteractionHand.MAIN_HAND, cover);
        InteractionResult installResult = aPlayer.gameMode.useItemOn(aPlayer, level, cover,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        require(installResult.consumesAction(), "cover install should consume action, got " + installResult);
        require(cover.isEmpty(), "cover stack must be consumed, count=" + cover.getCount());
        require(fixture.aBe().attachments().attachment(AttachmentSide.NORTH).orElseThrow()
                .id().equals(ItemFilterCoverBehavior.ID),
            "north attachment must be item filter cover");

        ItemStack iron = new ItemStack(Items.IRON_INGOT, 1);
        aPlayer.setItemInHand(InteractionHand.MAIN_HAND, iron);
        InteractionResult configureResult = aPlayer.gameMode.useItemOn(aPlayer, level, iron,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        require(configureResult.consumesAction(),
            "cover configure should consume action, got " + configureResult);

        aPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void chunkReloadSeed(PortalReloadViews views,
            net.minecraft.world.level.block.entity.ChestBlockEntity chest,
            CatalogFluidStorageBlockEntity drum,
            PassiveBatteryBlockEntity battery) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            require(chest.getItem(i).isEmpty(), "initial item slot " + i + " must be empty");
        }
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty(),
            "initial fluid tank 0 must be empty");
        require(battery.energyStored() == 0, "initial battery must be empty");
        require(views.energy().energyType() != null, "energy handler must expose a type");
        PortalReloadSnapshot baseline = PortalReloadSnapshot.capture(chest, drum, battery);

        ItemStack taggedIron = taggedIron();
        ItemStack ironRemainder = views.items().insertItem(0, taggedIron.copy(), true);
        require(ironRemainder.isEmpty(),
            "sim insert of tagged iron must be fully accepted, remainder=" + ironRemainder);
        int filledSim = views.fluids().fill(chunkReloadWater(),
            IFluidHandler.FluidAction.SIMULATE);
        require(filledSim == 1000, "sim fill must accept 1000, got " + filledSim);
        org.gt6modern.core.energy.EnergyReception simReception = views.energy().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), true);
        require(simReception.acceptedPackets() == 2,
            "sim energy acceptedPackets must be 2, got " + simReception.acceptedPackets());
        require(simReception.storedUnits() == 0,
            "sim energy storedUnits must be 0, got " + simReception.storedUnits());
        require(!simReception.overcharged(), "sim energy must not overcharge");
        baseline.check(chest, drum, battery);

        ItemStack execRemainder = views.items().insertItem(0, taggedIron.copy(), false);
        require(execRemainder.isEmpty(),
            "exec insert of tagged iron must be fully accepted, remainder=" + execRemainder);
        int filledExec = views.fluids().fill(chunkReloadWater(),
            IFluidHandler.FluidAction.EXECUTE);
        require(filledExec == 1000, "exec fill must accept 1000, got " + filledExec);
        org.gt6modern.core.energy.EnergyReception execReception = views.energy().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), false);
        require(execReception.acceptedPackets() == 2,
            "exec energy acceptedPackets must be 2, got " + execReception.acceptedPackets());
        require(execReception.storedUnits() == 16,
            "exec energy storedUnits must be 16, got " + execReception.storedUnits());
        require(!execReception.overcharged(), "exec energy must not overcharge");

        require(ItemStack.matches(taggedIron, chest.getItem(0)),
            "chest slot0 must hold tagged iron");
        for (int i = 1; i < chest.getContainerSize(); i++) {
            require(chest.getItem(i).isEmpty(), "chest slot " + i + " must remain empty");
        }
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).getFluid() == chunkReloadWater().getFluid(),
            "drum fluid type must match");
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 1000,
            "drum fluid amount must be 1000, got "
                + drum.fluidHandler(Direction.UP).getFluidInTank(0).getAmount());
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).getComponentsPatch()
                .equals(chunkReloadWater().getComponentsPatch()),
            "drum fluid components must match exactly");
        require(battery.energyStored() == 16, "battery stored must be 16, got " + battery.energyStored());

        PortalReloadSnapshot beforeGold = PortalReloadSnapshot.capture(chest, drum, battery);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT, 5);
        require(!views.items().isItemValid(0, gold), "gold must not be valid");
        ItemStack goldSim = views.items().insertItem(0, gold.copy(), true);
        require(ItemStack.matches(gold, goldSim), "sim insert of gold must be rejected unchanged");
        ItemStack goldExec = views.items().insertItem(0, gold.copy(), false);
        require(ItemStack.matches(gold, goldExec), "exec insert of gold must be rejected unchanged");
        beforeGold.check(chest, drum, battery);
    }

    private static void chunkReloadExerciseRestored(PortalReloadViews views, ChestBlockEntity chest, CatalogFluidStorageBlockEntity drum, PassiveBatteryBlockEntity battery) {
        PortalReloadSnapshot before = PortalReloadSnapshot.capture(chest, drum, battery);
        require(before.energy() == 16, "seed energy must be 16");

        ItemStack seed = chest.getItem(0);
        require(seed.getCount() == 5, "seed slot0 count must be 5");
        require(ItemStack.matches(seed, taggedIron()), "seed slot0 must match taggedIron");
        for (int i = 1; i < chest.getContainerSize(); i++) {
            require(chest.getItem(i).isEmpty(), "seed slot " + i + " must be empty");
        }

        FluidStack seedFluid = before.fluid();
        FluidStack expectedWater = chunkReloadWater();
        require(seedFluid.getFluid() == expectedWater.getFluid(), "seed fluid type must be water");
        require(seedFluid.getAmount() == 1000, "seed fluid amount must be 1000");
        require(seedFluid.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "seed fluid components must match");

        // held view read-back
        require(views.items().getSlots() == chest.getContainerSize(), "view slots must equal chest size");
        ItemStack viewedSeed = views.items().getStackInSlot(0);
        require(viewedSeed.getCount() == 5, "viewed slot0 count must be 5");
        require(ItemStack.matches(viewedSeed, taggedIron()), "viewed slot0 must match taggedIron");
        require(views.items().getSlotLimit(0) >= 10, "viewed slot0 limit must be >= 10");
        require(views.items().isItemValid(0, taggedIron()), "viewed slot0 must accept taggedIron");

        require(views.fluids().getTanks() == 1, "view fluid tanks must be 1");
        FluidStack viewedFluid = views.fluids().getFluidInTank(0);
        require(viewedFluid.getFluid() == expectedWater.getFluid(), "view fluid type must be water");
        require(viewedFluid.getAmount() == 1000, "view fluid amount must be 1000");
        require(viewedFluid.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "view fluid components must match");
        require(views.fluids().getTankCapacity(0) >= 2000, "view fluid capacity must be >= 2000");
        require(views.fluids().isFluidValid(0, chunkReloadWater()), "view fluid must accept water");
        require(views.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY), "view energy type must be ELECTRICITY");
        require(views.energy().acceptsEnergyType(StarterEnergyTypes.ELECTRICITY), "view energy must accept ELECTRICITY");

        ItemStack gold = new ItemStack(Items.GOLD_INGOT, 5);

        require(!views.items().isItemValid(0, gold), "viewed slot0 must reject gold");

        // SIM/EXEC insert must leave remainder unchanged
        ItemStack simRemainder = views.items().insertItem(0, gold.copy(), true);
        require(ItemStack.matches(simRemainder, gold), "SIM insert remainder unchanged");
        ItemStack execRemainder = views.items().insertItem(0, gold.copy(), false);
        require(ItemStack.matches(execRemainder, gold), "EXEC insert remainder unchanged");

        before.check(chest, drum, battery);

        // positive SIM item insert
        ItemStack iron5 = taggedIron().copy();
        ItemStack simInsertRemainder = views.items().insertItem(0, iron5.copy(), true);
        require(simInsertRemainder.isEmpty(), "SIM insert iron5 remainder must be empty");

        ItemStack simExtract = views.items().extractItem(0, 5, true);
        require(simExtract.getCount() == 5, "SIM extract count must be 5");
        require(ItemStack.matches(simExtract, taggedIron()), "SIM extract must match taggedIron");

        // positive SIM fluid fill
        int simFilled = views.fluids().fill(chunkReloadWater(), IFluidHandler.FluidAction.SIMULATE);
        require(simFilled == 1000, "SIM fill must return 1000");

        FluidStack typedRequest = chunkReloadWater();
        FluidStack typedDrainSim = views.fluids().drain(typedRequest, IFluidHandler.FluidAction.SIMULATE);
        require(typedDrainSim.getAmount() == 1000, "typed SIM drain amount must be 1000");
        require(typedDrainSim.getFluid() == expectedWater.getFluid(), "typed SIM drain type must be water");
        require(typedDrainSim.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "typed SIM drain components must match");

        FluidStack untypedDrainSim = views.fluids().drain(1000, IFluidHandler.FluidAction.SIMULATE);
        require(untypedDrainSim.getAmount() == 1000, "untyped SIM drain amount must be 1000");
        require(untypedDrainSim.getFluid() == expectedWater.getFluid(), "untyped SIM drain type must be water");
        require(untypedDrainSim.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "untyped SIM drain components must match");

        EnergyReception simReception = views.energy().receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), true);
        require(simReception.acceptedPackets() == 2, "SIM energy acceptedPackets must be 2");
        require(simReception.storedUnits() == 16, "SIM energy storedUnits must stay 16");
        require(!simReception.overcharged(), "SIM energy must not be overcharged");

        before.check(chest, drum, battery);

        // EXEC item insert
        ItemStack execInsertRemainder = views.items().insertItem(0, taggedIron().copy(), false);
        require(execInsertRemainder.isEmpty(), "EXEC insert iron5 remainder must be empty");
        ItemStack afterExecInsert = chest.getItem(0);
        require(ItemStack.matches(afterExecInsert, taggedIron().copyWithCount(10)), "EXEC insert slot0 must be taggedIron10");
        for (int i = 1; i < chest.getContainerSize(); i++) {
            require(before.slots()[i].isEmpty() && chest.getItem(i).isEmpty(), "EXEC insert slot " + i + " must stay empty");
        }

        ItemStack execExtract = views.items().extractItem(0, 5, false);
        require(execExtract.getCount() == 5, "EXEC extract count must be 5");
        require(ItemStack.matches(execExtract, taggedIron()), "EXEC extract must match taggedIron");
        require(ItemStack.matches(chest.getItem(0), taggedIron()), "chest slot0 must return to taggedIron5");

        // EXEC fluid fill
        int execFilled = views.fluids().fill(chunkReloadWater(), IFluidHandler.FluidAction.EXECUTE);
        require(execFilled == 1000, "EXEC fill must return 1000");

        FluidStack realAfterFill = drum.fluidHandler(Direction.UP).getFluidInTank(0);
        require(realAfterFill.getFluid() == expectedWater.getFluid(), "drum fluid type must be water");
        require(realAfterFill.getAmount() == 2000, "drum fluid amount must be 2000");
        require(realAfterFill.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "drum fluid components must match");

        FluidStack typedExecRequest = chunkReloadWater();
        typedExecRequest.setAmount(500);
        FluidStack typedExecDrain = views.fluids().drain(typedExecRequest, IFluidHandler.FluidAction.EXECUTE);
        require(typedExecDrain.getAmount() == 500, "typed EXEC drain amount must be 500");
        require(typedExecDrain.getFluid() == expectedWater.getFluid(), "typed EXEC drain type must be water");
        require(typedExecDrain.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "typed EXEC drain components must match");
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 1500, "drum amount after typed drain must be 1500");

        FluidStack untypedExecDrain = views.fluids().drain(500, IFluidHandler.FluidAction.EXECUTE);
        require(untypedExecDrain.getAmount() == 500, "untyped EXEC drain amount must be 500");
        require(untypedExecDrain.getFluid() == expectedWater.getFluid(), "untyped EXEC drain type must be water");
        require(untypedExecDrain.getComponentsPatch().equals(expectedWater.getComponentsPatch()), "untyped EXEC drain components must match");
        require(drum.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 1000, "drum amount after untyped drain must be 1000");

        before.check(chest, drum, battery);

        // EXEC energy receive
        EnergyReception execReception = views.energy().receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), false);
        require(execReception.acceptedPackets() == 2, "EXEC energy acceptedPackets must be 2");
        require(execReception.storedUnits() == 32, "EXEC energy storedUnits must be 32");
        require(!execReception.overcharged(), "EXEC energy must not be overcharged");
        require(battery.energyStored() == 32, "battery energyStored must be 32");
        require(battery.energyStored() == 16 + execReception.acceptedPackets() * 8, "battery energyStored must be 16 + acceptedPackets*8");

        PortalReloadSnapshot expectedSnapshot = new PortalReloadSnapshot(before.slots(), before.fluid(), 32);
        expectedSnapshot.check(chest, drum, battery);
    }

    /**
     * Query-only remote endpoint availability: B portal is deliberately FULL but not
     * block-ticking, so its general redstone/cover tick cannot load the neighbour chest
     * chunk. The held source view must keep observing the remote endpoint as absent
     * until the chest chunk is explicitly reacquired.
     */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalHeldViewRejectsNonFullRemoteEndpointWithoutForceLoading(GameTestHelper helper) {
        ServerLevel[] netherRef = {null};
        ChunkPos[] ticketChunkRef = {null};
        boolean[] ticketAdded = {false};
        TicketType<ChunkPos> ticketType = TicketType.create("b04_held_view_boundary",
                Comparator.comparingLong(ChunkPos::toLong));
        B04ForwardedProgressSensorLifecycleGameTests.registerCleanup(helper, () -> {
            ServerLevel nether = netherRef[0];
            ChunkPos ticketChunk = ticketChunkRef[0];
            if (ticketAdded[0] && nether != null && ticketChunk != null) {
                nether.getChunkSource().removeRegionTicket(ticketType, ticketChunk, 0, ticketChunk);
                ticketAdded[0] = false;
            }
        });

        B04PortalCrossWorldGameTests.PairFixture fixture =
                B04PortalCrossWorldGameTests.PairFixture.allocate(1_200_000, 1_200_000);
        fixture.setupBoundary(helper, "b04_held_view_no_load");

        ServerLevel ow = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos chestPos = fixture.bChestPos;
        netherRef[0] = nether;

        ChunkPos aChunk = new ChunkPos(aPos);
        ChunkPos bChunk = new ChunkPos(bPos);
        ChunkPos chestChunk = new ChunkPos(chestPos);

        require(aChunk.z == bChunk.z, "A/B must share z chunk");
        require(bPos.getZ() == bChunk.getMinBlockZ() + 15, "B not at z=15");
        require(chestChunk.x == bChunk.x && chestChunk.z == bChunk.z + 1,
                "chest not in next z chunk");

        MachineBlockEntity originalA = fixture.aBe();
        MachineBlockEntity originalB = fixture.bBe();
        require(originalA != null, "A BE missing");
        require(originalB != null, "B BE missing");

        ChestBlockEntity originalChest = requireChest(nether, chestPos);
        ItemStack expected = taggedIron();
        require(expected.getCount() == 5, "sample not 5");

        int[] invalidation = {0};
        BlockCapabilityCache<IItemHandler, Direction>[] cacheRef = endpointBoundaryCacheRef();
        IItemHandler[] heldRef = {null};
        long[] aOwn = {-1};
        long[] bOwn = {-1};
        ItemStack[] snapshot = new ItemStack[27];
        long[] aTicksStart = {-1};
        long[] bTicksStart = {-1};
        long[] owTimeStart = {-1};
        long[] netherTimeStart = {-1};
        int[] probeCount = {0};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "A identity changed while pairing");
                    require(bBe == originalB, "B identity changed while pairing");
                    require(aBe.portal() != null && bBe.portal() != null,
                            "portal runtime missing while pairing");
                    require(aBe.portal().active() && bBe.portal().active(),
                            "portals not active while pairing");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered while pairing");
                    long a = readNodeId(aBe.portal());
                    long b = readNodeId(bBe.portal());
                    require(a > 0 && b > 0 && a != b,
                            "own node ids not positive/distinct a=" + a + " b=" + b);
                    require(aBe.portal().targetNodeId() == b,
                            "A target " + aBe.portal().targetNodeId() + " != B own " + b);
                    require(bBe.portal().targetNodeId() == a,
                            "B target " + bBe.portal().targetNodeId() + " != A own " + a);
                    require(aBe.observedServerTicks() > 0, "A not ticking naturally");
                    require(bBe.observedServerTicks() > 0, "B not ticking naturally");
                    aOwn[0] = a;
                    bOwn[0] = b;
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "A identity changed before cache");
                    require(bBe == originalB, "B identity changed before cache");
                    require(readNodeId(aBe.portal()) == aOwn[0], "A own id changed before cache");
                    require(readNodeId(bBe.portal()) == bOwn[0], "B own id changed before cache");
                    require(aBe.portal().targetNodeId() == bOwn[0], "A target changed before cache");
                    require(bBe.portal().targetNodeId() == aOwn[0], "B target changed before cache");

                    cacheRef[0] = BlockCapabilityCache.create(
                            Capabilities.ItemHandler.BLOCK,
                            ow,
                            aPos,
                            Direction.NORTH,
                            () -> !fixture.closed && !originalA.isRemoved(),
                            () -> invalidation[0]++);

                    IItemHandler h = cacheRef[0].getCapability();
                    require(h != null, "source handler not resolved at A NORTH");
                    heldRef[0] = h;

                    ChestBlockEntity chest = requireChest(nether, chestPos);
                    require(chest == originalChest, "chest identity changed before positive");
                    require(chest.getContainerSize() == 27,
                            "chest slots " + chest.getContainerSize());
                    for (int i = 0; i < 27; i++) {
                        require(chest.getItem(i).isEmpty(), "chest slot " + i + " not empty");
                    }

                    require(h.getSlots() == 27, "held slots " + h.getSlots());

                    ItemStack simInsert = expected.copy();
                    ItemStack simRemainder = h.insertItem(0, simInsert, true);
                    require(simRemainder.isEmpty(),
                            "SIM insert rejected remainder=" + simRemainder.getCount());
                    require(ItemStack.isSameItemSameComponents(simInsert, expected)
                            && simInsert.getCount() == 5,
                            "probe simInsert object mutated: " + simInsert);
                    for (int i = 0; i < 27; i++) {
                        require(chest.getItem(i).isEmpty(),
                                "SIM insert mutated slot " + i + "=" + chest.getItem(i));
                    }

                    ItemStack execInsert = expected.copy();
                    ItemStack execRemainder = h.insertItem(0, execInsert, false);
                    require(execRemainder.isEmpty(),
                            "EXEC insert rejected remainder=" + execRemainder.getCount());
                    require(ItemStack.isSameItemSameComponents(execInsert, expected)
                            && execInsert.getCount() == 5,
                            "probe execInsert object mutated: " + execInsert);
                    require(ItemStack.matches(expected, chest.getItem(0)),
                            "slot0 mismatch after EXEC insert: " + chest.getItem(0));
                    for (int i = 1; i < 27; i++) {
                        require(chest.getItem(i).isEmpty(),
                                "slot " + i + " not empty after EXEC insert: " + chest.getItem(i));
                    }

                    for (int i = 0; i < 27; i++) {
                        snapshot[i] = chest.getItem(i).copy();
                    }
                    require(snapshot[0].getCount() == 5,
                            "snapshot slot0 count " + snapshot[0].getCount());

                    ItemStack simExtract = h.extractItem(0, 5, true);
                    require(ItemStack.isSameItemSameComponents(simExtract, expected)
                            && simExtract.getCount() == 5,
                            "SIM extract wrong: " + simExtract);
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], chest.getItem(i)),
                                "SIM extract mutated slot " + i + "=" + chest.getItem(i));
                    }
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "A identity changed before ticket");
                    require(bBe == originalB, "B identity changed before ticket");
                    require(readNodeId(aBe.portal()) == aOwn[0], "A own id changed before ticket");
                    require(readNodeId(bBe.portal()) == bOwn[0], "B own id changed before ticket");
                    require(aBe.portal().targetNodeId() == bOwn[0], "A target changed before ticket");
                    require(bBe.portal().targetNodeId() == aOwn[0], "B target changed before ticket");

                    ticketChunkRef[0] = bChunk;
                    nether.getChunkSource().addRegionTicket(ticketType, bChunk, 0, bChunk);
                    ticketAdded[0] = true;
                    fixture.releaseOwnedChunk(nether, bChunk);
                    fixture.releaseOwnedChunk(nether, chestChunk);
                })
                .thenWaitUntil(() -> {
                    LevelChunk bNow = nether.getChunkSource().getChunkNow(bChunk.x, bChunk.z);
                    require(bNow != null, "B not loaded after release");
                    require(bNow.getBlockEntities().get(bPos) == originalB,
                            "B block entity changed after release");
                    require(!nether.shouldTickBlocksAt(bChunk.toLong()),
                            "B unexpectedly block-ticking");
                    require(nether.getChunkSource().getChunkNow(chestChunk.x, chestChunk.z) == null,
                            "chest chunk unexpectedly loaded");
                    require(!nether.getForcedChunks().contains(chestChunk.toLong()),
                            "chest chunk unexpectedly forced");
                    B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(nether, chestChunk);
                })
                .thenExecute(() -> {
                    LevelChunk aNow = ow.getChunkSource().getChunkNow(aChunk.x, aChunk.z);
                    LevelChunk bNow = nether.getChunkSource().getChunkNow(bChunk.x, bChunk.z);
                    require(aNow != null, "A not loaded at window start");
                    require(bNow != null, "B not loaded at window start");
                    require(aNow.getBlockEntities().get(aPos) == originalA,
                            "A identity changed at window start");
                    require(bNow.getBlockEntities().get(bPos) == originalB,
                            "B identity changed at window start");
                    require(ow.shouldTickBlocksAt(aChunk.toLong()), "A not ticking at window start");
                    require(ow.getForcedChunks().contains(aChunk.toLong()),
                            "A not forced at window start");
                    require(!nether.shouldTickBlocksAt(bChunk.toLong()),
                            "B ticking at window start");
                    require(!nether.getForcedChunks().contains(bChunk.toLong()),
                            "B forced at window start");
                    require(nether.getChunkSource().getChunkNow(chestChunk.x, chestChunk.z) == null,
                            "chest chunk loaded at window start");
                    require(readNodeId(originalA.portal()) == aOwn[0],
                            "A own id changed at window start");
                    require(readNodeId(originalB.portal()) == bOwn[0],
                            "B own id changed at window start");
                    require(originalA.portal().targetNodeId() == bOwn[0],
                            "A target changed at window start");
                    require(originalB.portal().targetNodeId() == aOwn[0],
                            "B target changed at window start");

                    aTicksStart[0] = originalA.observedServerTicks();
                    bTicksStart[0] = originalB.observedServerTicks();
                    owTimeStart[0] = ow.getGameTime();
                    netherTimeStart[0] = nether.getGameTime();
                })
                .thenExecuteFor(45, () -> {
                    probeCount[0]++;
                    endpointBoundaryAssertWindowState(ow, nether, aChunk, bChunk, chestChunk, aPos,
                            bPos, originalA, originalB, aOwn[0], bOwn[0], bTicksStart[0],
                            "window");

                    IItemHandler held = heldRef[0];
                    require(held != null, "held view lost in window");
                    assertEndpointHeldViewRejects(held, expected, "window");

                    IItemHandler requery = cacheRef[0].getCapability();
                    if (requery != null) {
                        assertEndpointHeldViewRejects(requery, expected, "requery");
                    }

                    ChestBlockEntity chest = originalChest;
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], chest.getItem(i)),
                                "old chest slot " + i + " mutated in window: " + chest.getItem(i));
                    }

                    endpointBoundaryAssertWindowState(ow, nether, aChunk, bChunk, chestChunk, aPos,
                            bPos, originalA, originalB, aOwn[0], bOwn[0], bTicksStart[0],
                            "window-post");
                })
                .thenExecute(() -> {
                    require(probeCount[0] >= 45, "probe count too low " + probeCount[0]);
                    endpointBoundaryAssertWindowState(ow, nether, aChunk, bChunk, chestChunk, aPos,
                            bPos, originalA, originalB, aOwn[0], bOwn[0], bTicksStart[0],
                            "after-window");

                    require(originalA.observedServerTicks() - aTicksStart[0] >= 45,
                            "A tick delta too few: "
                                    + (originalA.observedServerTicks() - aTicksStart[0]));
                    require(ow.getGameTime() - owTimeStart[0] >= 45,
                            "OW game time delta too few: " + (ow.getGameTime() - owTimeStart[0]));
                    require(nether.getGameTime() - netherTimeStart[0] >= 45,
                            "Nether game time delta too few: "
                                    + (nether.getGameTime() - netherTimeStart[0]));
                    require(originalB.observedServerTicks() == bTicksStart[0],
                            "B tick delta nonzero: "
                                    + (originalB.observedServerTicks() - bTicksStart[0]));

                    ChestBlockEntity chest = originalChest;
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], chest.getItem(i)),
                                "old chest slot " + i + " mutated after window: "
                                        + chest.getItem(i));
                    }
                })
                .thenExecute(() -> {
                    endpointBoundaryAssertWindowState(ow, nether, aChunk, bChunk, chestChunk, aPos,
                            bPos, originalA, originalB, aOwn[0], bOwn[0], bTicksStart[0],
                            "pre-recovery");

                    LevelChunk recovered = fixture.reacquireOwnedChunk(nether, chestChunk);
                    require(recovered != null, "recovered chunk null");
                    ChestBlockEntity currentChest = requireChest(nether, chestPos);
                    require(recovered.getBlockEntities().get(chestPos) == currentChest,
                            "recovered chest not in recovered chunk");
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], currentChest.getItem(i)),
                                "current chest slot " + i + " not snapshot before recovery: "
                                        + currentChest.getItem(i));
                    }

                    IItemHandler held = heldRef[0];
                    require(held != null, "held view lost before recovery");
                    require(held.getSlots() == 27, "held slots before recovery " + held.getSlots());
                    require(ItemStack.matches(expected, held.getStackInSlot(0)),
                            "held slot0 not expected5 before recovery: " + held.getStackInSlot(0));
                    require(held.getSlotLimit(0) > 0, "held slotlimit not valid before recovery");
                    require(held.isItemValid(0, expected), "held item not valid before recovery");

                    ItemStack simInsert = expected.copy();
                    ItemStack simRemainder = held.insertItem(0, simInsert, true);
                    require(simRemainder.isEmpty(),
                            "recovery SIM insert rejected remainder=" + simRemainder.getCount());
                    require(ItemStack.isSameItemSameComponents(simInsert, expected)
                            && simInsert.getCount() == 5,
                            "recovery simInsert object mutated: " + simInsert);
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], currentChest.getItem(i)),
                                "recovery SIM insert mutated slot " + i + ": "
                                        + currentChest.getItem(i));
                    }

                    ItemStack simExtract = held.extractItem(0, 5, true);
                    require(ItemStack.isSameItemSameComponents(simExtract, expected)
                            && simExtract.getCount() == 5,
                            "recovery SIM extract wrong: " + simExtract);
                    for (int i = 0; i < 27; i++) {
                        require(ItemStack.matches(snapshot[i], currentChest.getItem(i)),
                                "recovery SIM extract mutated slot " + i + ": "
                                        + currentChest.getItem(i));
                    }

                    ItemStack execInsert = expected.copy();
                    ItemStack execRemainder = held.insertItem(0, execInsert, false);
                    require(execRemainder.isEmpty(),
                            "recovery EXEC insert rejected remainder=" + execRemainder.getCount());
                    require(ItemStack.isSameItemSameComponents(execInsert, expected)
                            && execInsert.getCount() == 5,
                            "recovery execInsert object mutated: " + execInsert);
                    ItemStack expected10 = expected.copyWithCount(10);
                    require(ItemStack.matches(expected10, currentChest.getItem(0)),
                            "recovery EXEC insert slot0 not 10: " + currentChest.getItem(0));
                    for (int i = 1; i < 27; i++) {
                        require(currentChest.getItem(i).isEmpty(),
                                "recovery EXEC insert mutated slot " + i);
                    }

                    ItemStack execExtract = held.extractItem(0, 10, false);
                    require(ItemStack.matches(expected10, execExtract),
                            "recovery EXEC extract wrong: " + execExtract);
                    for (int i = 0; i < 27; i++) {
                        require(currentChest.getItem(i).isEmpty(),
                                "recovery EXEC extract left slot " + i + ": "
                                        + currentChest.getItem(i));
                    }

                    BlockCapabilityCache<IItemHandler, Direction> freshCache =
                            BlockCapabilityCache.create(
                                    Capabilities.ItemHandler.BLOCK,
                                    ow,
                                    aPos,
                                    Direction.NORTH,
                                    () -> !fixture.closed && !originalA.isRemoved(),
                                    () -> invalidation[0]++);
                    IItemHandler fresh = freshCache.getCapability();
                    require(fresh != null, "fresh source handler not resolved");
                    require(fresh.getSlots() == 27, "fresh slots " + fresh.getSlots());
                    require(currentChest.getItem(0).isEmpty(),
                            "chest slot0 not empty at recovery end");
                })
                .thenSucceed();
    }

    private static void endpointBoundaryAssertWindowState(ServerLevel ow, ServerLevel nether,
            ChunkPos aChunk, ChunkPos bChunk, ChunkPos chestChunk, BlockPos aPos, BlockPos bPos,
            MachineBlockEntity originalA, MachineBlockEntity originalB, long aOwn, long bOwn,
            long bTicksStart, String where) {
        LevelChunk aNow = ow.getChunkSource().getChunkNow(aChunk.x, aChunk.z);
        LevelChunk bNow = nether.getChunkSource().getChunkNow(bChunk.x, bChunk.z);
        require(aNow != null, where + ": A not loaded");
        require(bNow != null, where + ": B not FULL");
        require(aNow.getBlockEntities().get(aPos) == originalA, where + ": A identity changed");
        require(bNow.getBlockEntities().get(bPos) == originalB, where + ": B identity changed");
        require(!originalA.isRemoved(), where + ": A removed");
        require(!originalB.isRemoved(), where + ": B removed");
        require(originalA.portal() != null && originalB.portal() != null,
                where + ": portal runtime missing");
        require(originalA.portal().active() && originalB.portal().active(),
                where + ": portals not active");
        require(originalA.portal().isRegistered() && originalB.portal().isRegistered(),
                where + ": portals not registered");
        require(readNodeId(originalA.portal()) == aOwn, where + ": A own id changed");
        require(readNodeId(originalB.portal()) == bOwn, where + ": B own id changed");
        require(originalA.portal().targetNodeId() == bOwn, where + ": A target changed");
        require(originalB.portal().targetNodeId() == aOwn, where + ": B target changed");
        require(ow.shouldTickBlocksAt(aChunk.toLong()), where + ": A not ticking");
        require(ow.getForcedChunks().contains(aChunk.toLong()), where + ": A not forced");
        require(!nether.shouldTickBlocksAt(bChunk.toLong()), where + ": B ticking");
        require(!nether.getForcedChunks().contains(bChunk.toLong()), where + ": B forced");
        require(nether.getChunkSource().getChunkNow(chestChunk.x, chestChunk.z) == null,
                where + ": chest chunk loaded");
        require(!nether.getForcedChunks().contains(chestChunk.toLong()),
                where + ": chest chunk forced");
        B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(nether, chestChunk);
        require(originalB.observedServerTicks() == bTicksStart,
                where + ": B ticked while not block-ticking");
    }

    private static void assertEndpointHeldViewRejects(IItemHandler held, ItemStack sample,
            String where) {
        require(held.getSlots() == 0, where + " slots " + held.getSlots());
        require(held.getStackInSlot(0).isEmpty(), where + " slot0 not empty");
        require(held.getSlotLimit(0) == 0, where + " slotlimit " + held.getSlotLimit(0));
        require(!held.isItemValid(0, sample), where + " item must be invalid");

        ItemStack simInsert = sample.copy();
        ItemStack simRemainder = held.insertItem(0, simInsert, true);
        require(ItemStack.isSameItemSameComponents(simRemainder, sample)
                && simRemainder.getCount() == 5, where + " sim remainder wrong: " + simRemainder);
        require(ItemStack.isSameItemSameComponents(simInsert, sample)
                && simInsert.getCount() == 5, where + " simInsert object mutated: " + simInsert);

        ItemStack execInsert = sample.copy();
        ItemStack execRemainder = held.insertItem(0, execInsert, false);
        require(ItemStack.isSameItemSameComponents(execRemainder, sample)
                && execRemainder.getCount() == 5, where + " exec remainder wrong: " + execRemainder);
        require(ItemStack.isSameItemSameComponents(execInsert, sample)
                && execInsert.getCount() == 5, where + " execInsert object mutated: " + execInsert);

        ItemStack simExtract = held.extractItem(0, 5, true);
        require(simExtract.isEmpty(), where + " sim extract not empty: " + simExtract);
        ItemStack execExtract = held.extractItem(0, 5, false);
        require(execExtract.isEmpty(), where + " exec extract not empty: " + execExtract);
    }

    @SuppressWarnings("unchecked")
    private static BlockCapabilityCache<IItemHandler, Direction>[] endpointBoundaryCacheRef() {
        return (BlockCapabilityCache<IItemHandler, Direction>[]) new BlockCapabilityCache[1];
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.control.MachineControlPort;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import org.gt6modern.core.attachment.*;
import org.gt6modern.neoforge.attachment.*;

/** Authored only; requires integrated typed-control overlay and native acceptance. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04UniversalDetectorGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_universal_detectors";

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void runningCoversUseActualLockerAllFacesAndBridgeDefaults(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255);
            relay.extender().setFront(Direction.NORTH);
            var entry = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(e)
                    .map(v -> v.locker()).orElse(false)).findFirst().orElseThrow();
            var locker = f.machine(f.center.north(), entry.legacyId());
            locker.locker().setItem(0, new ItemStack(Items.DIAMOND_BOOTS));
            for (String name : new String[]{"Possible", "Passively", "Actively", "Successfully"}) {
                var catalog = behavior("CoverDetectorRunning" + name);
                for (Direction face : Direction.values()) {
                    var side = AttachmentDirections.attachmentSide(face);
                    relay.attachments().install(side, catalog.defaultAttachment());
                    UniversalDetectorCovers.post(relay);
                    require(signal(f, relay, face, false) == 15, "running detector did not use unsided locker");
                    require(signal(f, relay, face, true) == 0, "weak detector became strong");
                    relay.attachments().configureLockerRunningDetector(side, "cutter");
                    require(signal(f, relay, face, true) == 15, "strong bit ignored");
                    relay.attachments().configureLockerRunningDetector(side, "screwdriver");
                    require(signal(f, relay, face, false) == 0, "inversion applied twice");
                    locker.locker().clearContent();
                    require(signal(f, relay, face, true) == 15, "valid zero did not invert");
                    locker.locker().setItem(0, new ItemStack(Items.DIAMOND_BOOTS));
                    relay.attachments().remove(side);
                    require(signal(f, relay, face, false) == 0, "removed cover still emits");
                }
            }
            f.clear(f.center);
            var bridge = f.machine(f.center, 30755);
            var catalog = behavior("CoverDetectorRunningActively");
            bridge.attachments().install(AttachmentSide.SOUTH, catalog.defaultAttachment());
            UniversalDetectorCovers.post(bridge);
            require(signal(f, bridge, Direction.SOUTH, false) == 0, "bridge invented unsided running target");
            bridge.attachments().configureLockerRunningDetector(AttachmentSide.SOUTH, "screwdriver");
            require(signal(f, bridge, Direction.SOUTH, false) == 15, "bridge false default not inverted");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void progressCoversUsePhysicalFaceAllPairsAndBridgeOpposite(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255);
            for (Direction face : Direction.values()) {
                var mass = f.mass(f.center.relative(face), 1);
                int extra = Math.toIntExact(mass.massStorage().capacity() * (1 + face.get3DDataValue()) / 7 - 1);
                require(mass.massStorage().insert(new ItemStack(Items.STONE, extra), false).isEmpty(), "progress fixture rejected ratio");
            }
            var catalog = behavior("CoverScaleProgress");
            for (Direction face : Direction.values()) relay.attachments().install(
                AttachmentDirections.attachmentSide(face), catalog.defaultAttachment());
            for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
                relay.extender().setFront(front); relay.extender().setSecond(second);
                UniversalDetectorCovers.post(relay);
                for (Direction face : Direction.values()) {
                    var leaf = (MachineBlockEntity) f.level.getBlockEntity(f.center.relative(face == front ? second : front));
                    int expected = CatalogAttachmentRuntime.proportionalSignal(leaf.massStorage().wholeCount(), leaf.massStorage().capacity(), false);
                    require(signal(f, relay, face, false) == expected, "wrong cover physical-side progress");
                }
            }
            f.clear(f.center); var bridge = f.machine(f.center, 30755);
            for (Direction face : Direction.values()) {
                bridge.attachments().install(AttachmentDirections.attachmentSide(face), catalog.defaultAttachment());
                var leaf = (MachineBlockEntity) f.level.getBlockEntity(f.center.relative(face.getOpposite()));
                require(signal(f, bridge, face, false) == CatalogAttachmentRuntime.proportionalSignal(
                    leaf.massStorage().wholeCount(), leaf.massStorage().capacity(), false), "bridge did not cross opposite side");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void freshOutputRejectsStaleAndBlockedHostsAndRemovedLeaves(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            f.mass(f.center.north(), 64);
            var catalog = behavior("CoverScaleProgress");
            var attachment = catalog.defaultAttachment();
            relay.attachments().install(AttachmentSide.SOUTH, attachment);
            UniversalDetectorCovers.post(relay);
            require(signal(f, relay, Direction.SOUTH, false) > 0, "missing initial progress");
            var leaf = (MachineBlockEntity) f.level.getBlockEntity(f.center.north());
            leaf.onChunkUnloaded();
            require(signal(f, relay, Direction.SOUTH, false) == 0, "unloaded leaf reused raw output");
            leaf.clearRemoved();
            require(signal(f, relay, Direction.SOUTH, false) > 0, "reloaded leaf did not restore output");
            f.clear(f.center.north());
            require(signal(f, relay, Direction.SOUTH, false) == 0, "removed leaf reused persisted raw output");
            var inverted = attachment.withConfiguration(attachment.configuration().with("inverted", "1"));
            relay.attachments().remove(AttachmentSide.SOUTH);
            relay.attachments().install(AttachmentSide.SOUTH, inverted);
            require(signal(f, relay, Direction.SOUTH, false) == 15, "missing leaf zero must invert");
            var old = relay; relay = f.reload(relay);
            require(UniversalDetectorCovers.signal(old, Direction.SOUTH, catalog, inverted, false) == 0, "stale host emitted");
            var valid = relay.saveWithFullMetadata(f.level.registryAccess());
            var invalid = valid.copy(); invalid.getCompound("gt6modern_machine").putString("schema_version", "1");
            relay.loadWithComponents(invalid, f.level.registryAccess());
            require(signal(f, relay, Direction.SOUTH, false) == 0, "blocked owner inverted into live signal");
            relay.loadWithComponents(valid, f.level.registryAccess());
            require(signal(f, relay, Direction.SOUTH, false) == 15, "valid replacement failed to restore zero inversion");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void stableReloadedStrongProgressNotifiesConductorOnRemoval(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        var closed = new java.util.concurrent.atomic.AtomicBoolean();
        Runnable close = () -> { if (closed.compareAndSet(false, true)) f.close(); };
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) { }
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo, net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
        });
        MachineBlockEntity[] owner = new MachineBlockEntity[1];
        helper.startSequence().thenExecute(() -> {
            owner[0] = f.machine(f.center, 30255); owner[0].extender().setFront(Direction.NORTH);
            f.mass(f.center.north(), 64);
            f.set(f.center.east(), Blocks.STONE.defaultBlockState());
            f.set(f.center.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
            var cover = behavior("CoverScaleProgress").defaultAttachment();
            owner[0].attachments().install(AttachmentSide.EAST, cover.withState(cover.state().with("mode", "1")));
            UniversalDetectorCovers.post(owner[0]);
        }).thenIdle(3).thenExecute(() -> {
            require(f.level.getBlockState(f.center.east(2)).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "conductor did not light lamp");
            owner[0] = f.reload(owner[0]);
            // Remove before any post changes raw value: retained face tracking must cover this edge.
            owner[0].attachments().remove(AttachmentSide.EAST);
        }).thenIdle(6).thenExecute(() -> {
            require(!f.level.getBlockState(f.center.east(2)).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "cover removal left conductor consumer lit");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void universalDetectorsUsePaidPlayerToolsAndRejectBareRemoval(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var actor = B04ChestLockerGameTests.player(f.level, f.center);
            try {
                for (int id : new int[]{30255, 30755}) {
                    var relay = f.machine(f.center, id);
                    for (String name : new String[]{"CoverScaleProgress", "CoverDetectorRunningPossible",
                            "CoverDetectorRunningActively", "CoverDetectorRunningPassively", "CoverDetectorRunningSuccessfully"}) {
                        var catalog = behavior(name);
                        var coverItem = B04ChestLockerGameTests.item(catalog.definition().itemId().orElseThrow().toString());
                        actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, coverItem);
                        actor.getAbilities().mayBuild = false;
                        B04ChestLockerGameTests.click(actor, f.center, Direction.EAST);
                        require(relay.attachments().attachment(AttachmentSide.EAST).isEmpty()
                            && actor.getMainHandItem().getCount() == 1, "denied placement mutated cover/payment");
                        actor.getAbilities().mayBuild = true;
                        B04ChestLockerGameTests.click(actor, f.center, Direction.EAST);
                        require(relay.attachments().attachment(AttachmentSide.EAST).isPresent()
                            && actor.getMainHandItem().isEmpty(), "survival placement did not consume exactly one cover");
                        actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        actor.setShiftKeyDown(true);
                        B04ChestLockerGameTests.click(actor, f.center, Direction.EAST);
                        require(relay.attachments().attachment(AttachmentSide.EAST).isPresent(), "bare shift removed paid detector");
                        actor.setShiftKeyDown(false);
                        String[] roles = {"wirecutter", "screwdriver", "magnifying_glass", "crowbar"};
                        String[] actions = {"cutter", "screwdriver", "magnifyingglass", "crowbar"};
                        long[] work = {1000, 1000, 1, 10000};
                        for (int i = 0; i < roles.length; i++) {
                            actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, B04ChestLockerGameTests.tool(roles[i]));
                            var before = actor.getMainHandItem().copy();
                            B04ChestLockerGameTests.click(actor, f.center, Direction.EAST);
                            B04ChestLockerGameTests.assertWork(before, actor.getMainHandItem(), actions[i], work[i]);
                            var installed = relay.attachments().attachment(AttachmentSide.EAST).orElse(null);
                            if (i < 3) {
                                require(installed != null && catalog.strong(installed), "paid cutter failed");
                                require(catalog.inverted(installed) == (i >= 1), "paid inversion/magnifier changed wrong state");
                            } else require(installed == null, "paid crowbar did not remove detector");
                        }
                    }
                    f.clear(f.center);
                }
            } finally { B04ChestLockerGameTests.close(actor); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void runningDetectorOverridesNativeRelayAndPowersRealConductor(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        var closed = new java.util.concurrent.atomic.AtomicBoolean();
        Runnable close = () -> { if (closed.compareAndSet(false, true)) f.close(); };
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) { }
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo, net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) { close.run(); }
        });
        MachineBlockEntity[] owner = new MachineBlockEntity[1];
        helper.startSequence().thenExecute(() -> {
            owner[0] = f.machine(f.center, 30255);
            owner[0].extender().setFront(Direction.NORTH);
            f.set(f.center.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            f.set(f.center.east(), Blocks.STONE.defaultBlockState());
            f.set(f.center.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
            var catalog = behavior("CoverDetectorRunningSuccessfully");
            owner[0].attachments().install(AttachmentSide.EAST, catalog.defaultAttachment());
            owner[0].attachments().configureLockerRunningDetector(AttachmentSide.EAST, "cutter");
            UniversalDetectorCovers.post(owner[0]);
            owner[0].extender().tickSignals();
            require(owner[0].extender().weakSignal(Direction.WEST) == 15, "native relay fixture is not powered");
            require(signal(f, owner[0], Direction.EAST, false) == 0, "valid detector zero leaked native weak signal");
            require(signal(f, owner[0], Direction.EAST, true) == 0, "false detector supplied strong signal");
        }).thenIdle(3).thenExecute(() -> {
            require(!f.level.getBlockState(f.center.east(2)).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "zero detector powered conductor lamp");
            owner[0].attachments().configureLockerRunningDetector(AttachmentSide.EAST, "screwdriver");
            UniversalDetectorCovers.post(owner[0]);
            require(signal(f, owner[0], Direction.EAST, false) == 15, "inverted running detector weak output bypassed");
            require(signal(f, owner[0], Direction.EAST, true) == 15, "inverted running detector strong output bypassed");
        }).thenIdle(3).thenExecute(() -> {
            require(f.level.getBlockState(f.center.east(2)).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "running detector did not power real conductor lamp");
            owner[0].attachments().configureLockerRunningDetector(AttachmentSide.EAST, "screwdriver");
            UniversalDetectorCovers.post(owner[0]);
        }).thenIdle(6).thenExecute(() -> {
            require(!f.level.getBlockState(f.center.east(2)).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "zero transition left conductor lamp lit");
            require(signal(f, owner[0], Direction.EAST, false) == 0, "zero transition exposed native weak signal");
            owner[0].attachments().remove(AttachmentSide.EAST);
            require(signal(f, owner[0], Direction.EAST, false) == 15, "cover removal did not restore native relay");
            require(signal(f, owner[0], Direction.EAST, true) == 0, "cover removal retained detector strong signal");
        }).thenSucceed();
    }

    private static CatalogAttachmentBehavior behavior(String name) {
        return new CatalogAttachmentBehavior(CompleteAttachmentCatalog.loadDefault().entries().stream()
            .filter(e -> e.legacyClass().equals(name)).findFirst().orElseThrow());
    }
    private static int signal(Fixture f, MachineBlockEntity host, Direction face, boolean strong) {
        BlockState state = f.level.getBlockState(host.getBlockPos());
        return strong ? state.getDirectSignal(f.level, host.getBlockPos(), face.getOpposite())
            : state.getSignal(f.level, host.getBlockPos(), face.getOpposite());
    }
    private static final class Fixture implements AutoCloseable {
        final ServerLevel level; final BlockPos center; final List<BlockPos> owned = new ArrayList<>();
        Fixture(GameTestHelper helper) { level = helper.getLevel(); center = helper.absolutePos(new BlockPos(3, 3, 3)); }
        void set(BlockPos pos, BlockState state) {
            if (!owned.contains(pos)) { require(level.getBlockState(pos).isAir(), "fixture collision " + pos); owned.add(pos.immutable()); }
            level.setBlockAndUpdate(pos, state);
        }
        MachineBlockEntity machine(BlockPos pos, int id) {
            var entry = MachineCatalog.loadDefault().getByLegacyId(id).getFirst();
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
            set(pos, block.defaultBlockState());
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) return machine;
            throw new GameTestAssertException("real machine unavailable " + id);
        }
        MachineBlockEntity mass(BlockPos pos, int count) {
            int id = MachineCatalog.loadDefault().entries().stream()
                .filter(entry -> entry.legacyClass().equals("MultiTileEntityMassStorageStandard"))
                .findFirst().orElseThrow().legacyId();
            var host = machine(pos, id);
            require(host.massStorage().insert(new ItemStack(Items.STONE, count), false).isEmpty(), "mass fixture rejected items");
            return host;
        }
        MachineControlPort port(MachineBlockEntity host, Direction side) {
            var port = level.getCapability(Gt6ControlCapabilities.CONTROL, host.getBlockPos(), side);
            require(port != null, "registered control capability missing"); return port;
        }
        MachineBlockEntity reload(MachineBlockEntity host) {
            var copy = BlockEntity.loadStatic(host.getBlockPos(), host.getBlockState(), host.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            require(copy instanceof MachineBlockEntity, "native BE reload failed");
            level.removeBlockEntity(host.getBlockPos()); level.setBlockEntity(copy); return (MachineBlockEntity) copy;
        }
        void clear(BlockPos pos) { level.removeBlock(pos, false); }
        @Override public void close() { for (int i = owned.size() - 1; i >= 0; i--) clear(owned.get(i)); }
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}

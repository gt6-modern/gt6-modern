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

/** Authored native fixtures, not a runtime pass. No mock players or synthetic machine-state booleans. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04UniversalControlGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_universal_control";

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sixFrontsUnsidedControlsNeverUseCapabilityAccess(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255);
            for (Direction front : Direction.values()) {
                relay.extender().setFront(front);
                relay.extender().setSecond(front); // Equal facings are legal, not silently repaired.
                var leaf = f.machine(f.center.relative(front), 20021);
                for (Direction access : Direction.values()) {
                    var port = f.port(relay, access);
                    require(port.supports(MachineControlPort.Feature.ON_OFF), "missing real processing port");
                    require(!port.setOn(false) && !leaf.basicProcessing().machineOn(), "OFF return is resulting state");
                    require(port.setOn(true) && leaf.basicProcessing().machineOn(), "wrong unsided route");
                    require(!port.runningSuccessfully() && !port.supports(MachineControlPort.Feature.RUNNING), "invented processing telemetry");
                    require(port.setMode(7) == 0, "recipe selector exposed as machine mode");
                }
                f.clear(leaf.getBlockPos());
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bridgeUnsidedAlwaysFalseZeroButProgressCrossesOpposite(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var bridge = f.machine(f.center, 30755);
            for (Direction access : Direction.values()) {
                var machine = f.machine(f.center.relative(access), 20021);
                var port = f.port(bridge, access);
                require(!port.on() && !port.setOn(false) && machine.basicProcessing().machineOn(), "bridge chose an invented unsided side");
                require(!port.runningPossible() && !port.runningPassively() && !port.runningActively()
                    && !port.runningSuccessfully() && port.mode() == 0 && port.setMode(15) == 0, "bridge unsided defaults");
                f.clear(machine.getBlockPos());
                var pos = f.center.relative(access.getOpposite());
                var mass = f.mass(pos, 40 + access.get3DDataValue());
                var target = UniversalControlPorts.target(bridge, access);
                require(target != null && target.pos().equals(pos) && target.face() == access, "wrong target face");
                require(port.progress().equals(new SensorReading(40 + access.get3DDataValue(), mass.massStorage().capacity())), "wrong opposite progress");
                require(f.port(bridge, null).progress().equals(SensorReading.ZERO), "bridge null progress selected a side");
                f.clear(pos);
            }
            var cellPos = f.center.south();
            var cellBlock = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32611")).get();
            f.set(cellPos, cellBlock.defaultBlockState());
            require(f.level.getBlockEntity(cellPos) instanceof CatalogFluidStorageBlockEntity, "real Cell fixture missing");
            var cellPort = f.port(bridge, Direction.NORTH);
            require(!cellPort.supports(MachineControlPort.Feature.PROGRESS)
                && cellPort.progress().equals(SensorReading.ZERO), "Cell falsely advertised raw progress");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void progressAllPairsSwappedEqualAndImmutableSnapshot(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255);
            for (Direction side : Direction.values()) f.mass(f.center.relative(side), 10 + side.get3DDataValue());
            for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
                relay.extender().setFront(front); relay.extender().setSecond(second);
                for (Direction access : Direction.values()) {
                    Direction outbound = access == front ? second : front;
                    var target = UniversalControlPorts.target(relay, access);
                    require(target != null && target.face() == outbound.getOpposite(), "leaf receives opposite face");
                    var port = f.port(relay, access);
                    require(port.progress().value() == 10 + outbound.get3DDataValue(), "progress used wrong facing");
                }
                require(f.port(relay, null).progress().value() == 10 + front.get3DDataValue(), "undefined extender progress does not use front");
            }
            relay.extender().setFront(Direction.NORTH);
            var port = f.port(relay, null); var old = port.progress();
            ((MachineBlockEntity) f.level.getBlockEntity(f.center.north())).massStorage().insert(new ItemStack(Items.STONE, 1), false);
            require(old.value() == 12 && port.progress().value() == 13, "progress result aliases live source");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void realLockerRunningAndOpaqueRecovery(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            var locker = f.machine(f.center.north(), 7300); var port = f.port(relay, null);
            require(port.supports(MachineControlPort.Feature.RUNNING) && !port.runningPossible(), "empty locker state");
            locker.locker().setItem(0, new ItemStack(Items.STONE));
            require(port.runningPossible() && port.runningPassively() && port.runningActively() && port.runningSuccessfully(), "real inventory telemetry missing");
            var valid = locker.saveWithFullMetadata(f.level.registryAccess());
            var unknown = valid.copy(); unknown.getCompound("gt6modern_machine").putInt("schema_version", 999);
            locker.loadWithComponents(unknown, f.level.registryAccess());
            require(!port.runningActively() && !port.supports(MachineControlPort.Feature.RUNNING), "quarantined locker still reports running");
            locker.loadWithComponents(valid, f.level.registryAccess());
            require(port.runningActively(), "supported locker recovery failed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void usbModeIsRealPersistedLeafAndBridgeCannotMutateIt(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            for (int id : new int[] {19000, 19001}) {
                var usb = f.machine(f.center.north(), id); var port = f.port(relay, Direction.SOUTH);
                require(port.supports(MachineControlPort.Feature.MODE), "USB mode capability missing");
                require(port.setMode(13) == 13 && usb.usbSwitch().mode() == 13, "mode did not reach real leaf");
                var saved = usb.saveWithFullMetadata(f.level.registryAccess());
                require(port.setMode(13) == 13 && saved.equals(usb.saveWithFullMetadata(f.level.registryAccess())), "same mode changed persisted state");
                usb = f.reload(usb);
                require(port.mode() == 13, "reloaded mode lost or stale target retained");
                require(port.setMode(16) == 13 && port.setMode(-1) == 13, "invalid mode accepted");
                var opaque = saved.copy(); opaque.getCompound("gt6modern_machine").putInt("schema_version", 999);
                usb.loadWithComponents(opaque, f.level.registryAccess());
                require(port.mode() == 0 && port.setMode(2) == 0, "opaque USB mutated");
                f.clear(usb.getBlockPos());
            }
            f.clear(relay.getBlockPos());
            var bridge = f.machine(f.center, 30755); var usb = f.machine(f.center.north(), 19000);
            usb.usbSwitch().setMode(9);
            require(f.port(bridge, Direction.SOUTH).setMode(4) == 0 && usb.usbSwitch().mode() == 9, "bridge changed USB");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void manualStopPersistsAndRelayNeverGeneratesEnergy(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            var ordinary = f.machine(f.center.north(), 20021);
            var port = f.port(relay, null);
            require(!port.setOn(false) && !ordinary.basicProcessing().machineOn(), "OFF command failed");
            var stopped = f.reload(ordinary);
            relay.refreshMachineControl();
            require(!stopped.basicProcessing().machineOn() && !port.on(), "manual stop reset without controller");
            var before = relay.energyState();
            MachineBlockEntity.serverTick(f.level, relay.getBlockPos(), relay.getBlockState(), relay);
            require(before.equals(relay.energyState()) && relay.lastEmittedUnits() == 0, "passive relay generated energy");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void noChainsCyclesStaleOwnerOrUnloadedOwnerCommands(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            var port = f.port(relay, null);
            var next = f.machine(f.center.north(), 30255); next.extender().setFront(Direction.SOUTH);
            require(!port.setOn(true) && port.progress().equals(SensorReading.ZERO), "cycle was traversed");
            f.clear(next.getBlockPos());
            var leaf = f.machine(f.center.north(), 20021);
            leaf.onChunkUnloaded(); require(!port.setOn(false) && leaf.basicProcessing().machineOn(), "unloaded leaf mutated");
            f.clear(leaf.getBlockPos()); leaf = f.machine(f.center.north(), 20021);
            var replacement = f.reload(relay);
            require(!port.setOn(false) && leaf.basicProcessing().machineOn(), "stale host port mutated leaf");
            var live = f.port(replacement, null); require(!live.setOn(false) && !leaf.basicProcessing().machineOn(), "new host failed");
            leaf.setMachineOn(true); replacement.onChunkUnloaded();
            require(!live.setOn(false) && leaf.basicProcessing().machineOn(), "unloaded host mutated leaf");
            var detached = new MachineBlockEntity(replacement.getBlockPos(), replacement.getBlockState());
            require(UniversalControlPorts.port(detached, null) == null, "detached/non-server host exposed authority");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void opaqueRelayOriginalEnvelopeSurvivesAndRecovers(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            var leaf = f.machine(f.center.north(), 20021); var port = f.port(relay, null);
            var valid = relay.saveWithFullMetadata(f.level.registryAccess());
            for (int kind = 0; kind < 13; kind++) {
                var bad = valid.copy(); var owner = bad.getCompound("gt6modern_machine");
                if (kind == 0) owner.putInt("schema_version", 999);
                if (kind == 1) owner.getCompound("extender").putString("front", "missing");
                if (kind == 2) owner.getCompound("extender").putInt("unknown", 7);
                if (kind >= 3) {
                    int coercedVersion = 1 + (kind - 3) % 2;
                    // Every non-int numeric tag can be coerced by getInt; none is a valid outer schema.
                    switch ((kind - 3) / 2) {
                        case 0 -> owner.putByte("schema_version", (byte) coercedVersion);
                        case 1 -> owner.putShort("schema_version", (short) coercedVersion);
                        case 2 -> owner.putLong("schema_version", coercedVersion);
                        case 3 -> owner.putFloat("schema_version", coercedVersion + 0.5F);
                        case 4 -> owner.putDouble("schema_version", coercedVersion + 0.5D);
                        default -> throw new AssertionError("unexpected fixture");
                    }
                }
                var expectedOriginal = owner.copy();
                relay.loadWithComponents(bad, f.level.registryAccess());
                owner.putString("mutated_after_load", "must_not_alias");
                require(!port.setOn(false) && leaf.basicProcessing().machineOn(), "unreadable relay issued command");
                require(expectedOriginal.equals(relay.saveWithFullMetadata(f.level.registryAccess()).getCompound("gt6modern_universal_control_recovery").get("original")), "original envelope normalized or aliased");
                relay.extender().setSecond(Direction.UP);
                var savedRecovery = relay.saveWithFullMetadata(f.level.registryAccess());
                require(savedRecovery.getCompound("gt6modern_machine").getCompound("extender").getString("second").equals("up"), "recovery discarded ordinary facing save");
                savedRecovery.getCompound("gt6modern_universal_control_recovery").getCompound("original").putInt("mutated_copy", 1);
                require(expectedOriginal.equals(relay.saveWithFullMetadata(f.level.registryAccess()).getCompound("gt6modern_universal_control_recovery").get("original")), "save result aliases retained data");
                relay = f.reload(relay); require(UniversalControlPorts.port(relay, null) == null, "reload unblocked opaque owner");
                relay.loadWithComponents(valid, f.level.registryAccess()); port = f.port(relay, null);
                require(port.on(), "valid replacement did not recover");
                require(!relay.saveWithFullMetadata(f.level.registryAccess()).contains("gt6modern_universal_control_recovery"), "valid replacement retained recovery marker");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void forwardedModeNotifiesRealCableInventoryOnce(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var relay = f.machine(f.center, 30255); relay.extender().setFront(Direction.NORTH);
            var usb = f.machine(f.center.north(), 19000);
            var chestPos = usb.getBlockPos().east();
            f.set(chestPos, Blocks.CHEST.defaultBlockState());
            var chest = new CountingChest(chestPos, Blocks.CHEST.defaultBlockState()); f.level.setBlockEntity(chest);
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_32011"));
            var cable = new ItemStack(item); var cableTag = new net.minecraft.nbt.CompoundTag();
            cableTag.putByte(UsbMedia.DIRECTION, (byte) Direction.WEST.get3DDataValue());
            cable.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(cableTag));
            chest.setItem(0, cable); chest.setItem(1, cable.copy()); chest.changes = 0;
            var port = f.port(relay, null);
            require(port.setMode(7) == 7 && chest.changes == 1, "forwarded command did not notify once");
            require(port.setMode(7) == 7 && chest.changes == 1, "unchanged command notified again");
        }
        helper.succeed();
    }
    private static final class CountingChest extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        int changes;
        CountingChest(BlockPos pos, BlockState state) { super(pos, state); }
        @Override public void setChanged() { changes++; super.setChanged(); }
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

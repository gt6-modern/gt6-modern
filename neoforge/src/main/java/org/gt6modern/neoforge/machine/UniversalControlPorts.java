// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import org.gt6modern.core.machine.control.MachineControlPort;
import org.gt6modern.core.machine.control.UniversalControlRouting;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;

/** Fresh one-hop control routes. Never retain a leaf, force a chunk, or recurse through relays. */
public final class UniversalControlPorts {
    private static final MachineControlPort UNSUPPORTED = new MachineControlPort() {};
    private UniversalControlPorts() {}

    public static boolean universal(MachineBlockEntity host) {
        return host != null && host.extender() != null && host.extender().supportsControl();
    }

    public static MachineControlPort port(MachineBlockEntity host, Direction access) {
        if (host == null || !host.controlAccessAllowed()) return null;
        if (universal(host)) return new Relay(host, access);
        return leaf(host);
    }

    /** Do not use recipeSelector, visual ACTIVE, or generic inventory size as control semantics. */
    private static MachineControlPort leaf(MachineBlockEntity host) {
        if (host == null || !host.controlAccessAllowed() || host.extender() != null) return null;
        if (host.usbSwitch() != null) return host.usbSwitch().live() ? new UsbMode(host) : null;
        if (host.isMaterialLocker()) return new LockerRunning(host);
        if (host.entry().family() == org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING
                && host.supportsMachineControl() && host.basicProcessing() != null) return new ProcessingOnOff(host);
        return null;
    }

    static ExtenderTargetResolver.Target target(MachineBlockEntity host, Direction access) {
        if (!universal(host) || !host.controlAccessAllowed()) return null;
        var runtime = host.extender();
        int outbound = UniversalControlRouting.outbound(runtime.isBridge(), runtime.front().get3DDataValue(),
            runtime.second().get3DDataValue(), access == null ? UniversalControlRouting.UNDEFINED : access.get3DDataValue());
        return outbound == UniversalControlRouting.UNDEFINED ? null
            : ExtenderTargetResolver.resolve(host, Direction.from3DDataValue(outbound));
    }

    /** Unlike Progressmeter sensors, raw ITileEntityProgress does not include vanilla spawners. */
    private static boolean supportsProgressSource(net.minecraft.world.level.block.entity.BlockEntity source) {
        if (source == null || source.isRemoved()) return false;
        if (source instanceof MachineBlockEntity machine) return machine.massStorage() != null;
        if (source instanceof CatalogFluidStorageBlockEntity storage) return storage.supportsControlProgress();
        if (source instanceof BronzeDrumBlockEntity || source instanceof BatteryBoxBlockEntity) return true;
        if (source instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity transport) {
            return transport.redstoneRuntime() != null || transport.energyRuntime() != null
                || transport.definition().kind() == org.gt6modern.core.transport.TransportKind.ITEM_PIPE
                || transport.definition().kind() == org.gt6modern.core.transport.TransportKind.FLUID_PIPE;
        }
        return false;
    }

    private record Relay(MachineBlockEntity host, Direction access) implements MachineControlPort {
        private MachineControlPort control() {
            // All legacy running/on-off/mode methods are UNSIDED, even on a sided capability.
            var target = target(host, null);
            if (target == null || !(target.blockEntity() instanceof MachineBlockEntity machine)) return UNSUPPORTED;
            MachineControlPort leaf = leaf(machine);
            return leaf == null ? UNSUPPORTED : leaf;
        }
        @Override public boolean supports(Feature feature) {
            if (feature == Feature.PROGRESS) return progressTarget() != null;
            return control().supports(feature);
        }
        @Override public boolean runningPossible() { return control().runningPossible(); }
        @Override public boolean runningPassively() { return control().runningPassively(); }
        @Override public boolean runningActively() { return control().runningActively(); }
        @Override public boolean runningSuccessfully() { return control().runningSuccessfully(); }
        @Override public boolean on() { return control().on(); }
        @Override public boolean setOn(boolean on) { return control().setOn(on); }
        @Override public int mode() { return control().mode(); }
        @Override public int setMode(int mode) { return control().setMode(mode); }
        private ExtenderTargetResolver.Target progressTarget() {
            var target = target(host, access);
            if (target == null || !supportsProgressSource(target.blockEntity())) return null;
            if (target.blockEntity() instanceof MachineBlockEntity machine && !machine.controlAccessAllowed()) return null;
            return target;
        }
        @Override public SensorReading progress() {
            var target = progressTarget();
            // The raw-control whitelist admits only always-representable leaves.
            // Do not turn future processor overflow into a fabricated ZERO sample.
            return target == null ? SensorReading.ZERO
                : SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER,
                    target.blockEntity()).orElseThrow();
        }
    }

    private record ProcessingOnOff(MachineBlockEntity host) implements MachineControlPort {
        private boolean live() { return host.controlAccessAllowed() && host.basicProcessing() != null; }
        @Override public boolean supports(Feature feature) { return feature == Feature.ON_OFF && live(); }
        @Override public boolean on() { return live() && host.basicProcessing().machineOn(); }
        @Override public boolean setOn(boolean on) {
            if (!live()) return false;
            host.setMachineOn(on);
            return host.basicProcessing().machineOn();
        }
    }

    private record UsbMode(MachineBlockEntity host) implements MachineControlPort {
        private boolean live() { return host.controlAccessAllowed() && host.usbSwitch().live(); }
        @Override public boolean supports(Feature feature) { return feature == Feature.MODE && live(); }
        @Override public int mode() { return live() ? host.usbSwitch().mode() : 0; }
        @Override public int setMode(int mode) { return live() ? host.usbSwitch().setMode(mode) : 0; }
    }

    private record LockerRunning(MachineBlockEntity host) implements MachineControlPort {
        private boolean live() { return host.controlAccessAllowed(); }
        @Override public boolean supports(Feature feature) { return feature == Feature.RUNNING && live(); }
        @Override public boolean runningPossible() { return live() && host.lockerRunningPossible(); }
        @Override public boolean runningPassively() { return live() && host.lockerRunningPassively(); }
        @Override public boolean runningActively() { return live() && host.lockerRunningActively(); }
        @Override public boolean runningSuccessfully() { return live() && host.lockerRunningSuccessfully(); }
    }
}

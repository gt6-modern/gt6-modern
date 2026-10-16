// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import org.gt6modern.core.attachment.*;
import org.gt6modern.core.machine.control.MachineControlPort;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;

/** Only the four running detectors and progress scale, using the bounded control API. */
public final class UniversalDetectorCovers {
    private UniversalDetectorCovers() {}

    public static boolean supported(CatalogAttachmentBehavior catalog) {
        return SideAttachmentComponent.isLockerRunningDetector(catalog.definition()) || catalog.isProgressScale();
    }

    public static SideAttachment sample(CatalogAttachmentBehavior catalog, SideAttachment installed,
            MachineControlPort port) {
        if (!supported(catalog)) return installed;
        SensorReading progress = port == null || !catalog.isProgressScale() ? SensorReading.ZERO : port.progress();
        long maximum = Math.max(0, progress.max());
        long value = Math.clamp(progress.value(), 0, maximum);
        var metrics = new AttachmentMetrics(0, 0, value, maximum, false, 0, 0,
            port != null && port.runningPossible(), port != null && port.runningActively(),
            port != null && port.runningPassively(), port != null && port.runningSuccessfully(),
            false, catalog.mode(installed), 0, false, false);
        // Store raw condition. Output applies inversion once, including legitimate zero.
        return catalog.applyEvaluation(installed, CatalogAttachmentRuntime.evaluate(
            catalog.definition(), metrics, false, catalog.outward(installed)));
    }

    public static int signal(MachineBlockEntity host, Direction coverSide,
            CatalogAttachmentBehavior catalog, SideAttachment installed, boolean strong) {
        MachineControlPort port = UniversalControlPorts.port(host, coverSide);
        // Invalid owner must not resurrect persisted/inverted output. Missing leaf is valid zero.
        if (port == null) return 0;
        SideAttachment current = sample(catalog, installed, port);
        return strong ? catalog.progressScaleStrongSignal(current) : catalog.progressScaleWeakSignal(current);
    }

    public static void post(MachineBlockEntity host) {
        if (!UniversalControlPorts.universal(host) || !host.controlAccessAllowed()) return;
        host.attachments().refreshUniversalDetectors(side -> UniversalControlPorts.port(host,
            org.gt6modern.neoforge.attachment.AttachmentDirections.direction(side)));
    }
}

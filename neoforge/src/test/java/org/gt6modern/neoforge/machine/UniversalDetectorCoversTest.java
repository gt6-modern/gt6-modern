// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.attachment.*;
import org.gt6modern.core.machine.control.MachineControlPort;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

class UniversalDetectorCoversTest {
    private static CatalogAttachmentBehavior behavior(String name) {
        return new CatalogAttachmentBehavior(CompleteAttachmentCatalog.loadDefault().entries().stream()
            .filter(e -> e.legacyClass().equals(name)).findFirst().orElseThrow());
    }
    @Test void fourIndependentConditionsAreRawAndInvertedExactlyOnce() {
        String[] names = {"Possible", "Actively", "Passively", "Successfully"};
        for (int mask = 0; mask < 16; mask++) {
            final int flags = mask;
            MachineControlPort port = new MachineControlPort() {
                public boolean runningPossible() { return (flags & 1) != 0; }
                public boolean runningActively() { return (flags & 2) != 0; }
                public boolean runningPassively() { return (flags & 4) != 0; }
                public boolean runningSuccessfully() { return (flags & 8) != 0; }
            };
            for (int i = 0; i < names.length; i++) for (int inverted = 0; inverted < 2; inverted++) {
                var b = behavior("CoverDetectorRunning" + names[i]);
                var cover = b.defaultAttachment();
                cover = cover.withConfiguration(cover.configuration().with("inverted", "" + inverted));
                cover = cover.withState(cover.state().with("mode", "1"));
                var result = UniversalDetectorCovers.sample(b, cover, port);
                int raw = (mask & (1 << i)) != 0 ? 15 : 0;
                assertEquals("" + raw, result.state().require("signal"));
                assertEquals(inverted == 0 ? raw : 15 - raw, b.progressScaleStrongSignal(result));
            }
        }
    }
    @Test void progressBoundariesAndEmptyInversionUseExistingSourceFormula() {
        var b = behavior("CoverScaleProgress");
        for (long value : new long[]{0, 1, 7, 99, 100, 101, Long.MAX_VALUE}) {
            var port = new MachineControlPort() { public SensorReading progress() { return new SensorReading(value, 100); } };
            var result = UniversalDetectorCovers.sample(b, b.defaultAttachment(), port);
            assertEquals(CatalogAttachmentRuntime.proportionalSignal(value, 100, false), b.progressScaleWeakSignal(result));
        }
        var cover = b.defaultAttachment();
        cover = cover.withConfiguration(cover.configuration().with("inverted", "1"));
        assertEquals(15, b.progressScaleWeakSignal(UniversalDetectorCovers.sample(b, cover, null)));
    }
    @Test void postCommitsOneNotificationAndStablePostNoneWithoutActivatingOtherCatalog() {
        var registry = new AttachmentRegistry();
        var running = behavior("CoverDetectorRunningActively");
        var scale = behavior("CoverScaleProgress");
        registry.register(running); registry.register(scale);
        var changes = new AtomicInteger();
        var component = new SideAttachmentComponent(registry, changes::incrementAndGet);
        component.install(AttachmentSide.UP, running.defaultAttachment());
        component.install(AttachmentSide.DOWN, scale.defaultAttachment());
        changes.set(0);
        MachineControlPort port = new MachineControlPort() {
            public boolean runningActively() { return true; }
            public SensorReading progress() { return new SensorReading(50, 100); }
        };
        component.refreshUniversalDetectors(side -> port);
        assertEquals(1, changes.get());
        component.refreshUniversalDetectors(side -> port);
        assertEquals(1, changes.get());
        assertFalse(UniversalDetectorCovers.supported(behavior("CoverConveyor")));
    }
}

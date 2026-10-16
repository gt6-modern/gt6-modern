// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.core.attachment.SelectorAttachmentLogic;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Source selector events only. Existing interaction handlers retain reach/protection/tool authority. */
public final class UniversalControlCoverHooks {
    private UniversalControlCoverHooks() {}
    public static void event(MachineBlockEntity host, SelectorAttachmentLogic.Event event) {
        if (!UniversalControlPorts.universal(host) || !host.controlAccessAllowed()) return;
        var signals = CatalogTransportBlockEntity.loadedSignalView(host.getLevel());
        host.attachments().selectorEvent(event, host, side -> {
            var face = AttachmentDirections.direction(side);
            return signals.getSignal(host.getBlockPos().relative(face), face);
        });
    }
}

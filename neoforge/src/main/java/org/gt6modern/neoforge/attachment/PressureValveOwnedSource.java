// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import org.gt6modern.neoforge.machine.FluidTapTransactionalSource;

/** Exact single owned channel; integer API snapshots are not fullness evidence. */
public interface PressureValveOwnedSource extends FluidTapTransactionalSource {
    long storedAmount();
    long capacity();
}

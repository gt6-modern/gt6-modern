// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/**
 * Typed access to catalog machines from GameTests.
 *
 * <p>Issue #569: a bare {@code (MachineBlockEntity) helper.getBlockEntity(pos)} throws
 * {@link ClassCastException} inside the server tick loop, which aborts the whole
 * {@code runGameTest} round and leaves no {@code GAME TESTS COMPLETE} summary. Since the
 * dedicated block-entity expansion (liquid motor, battery box, gearbox, turbine, ...) some
 * catalog rows are no longer carried by the generic shell, so "catalog machine means
 * MachineBlockEntity" no longer holds for every row.</p>
 *
 * <p>This helper fails the individual test with the position and the actual class instead,
 * so one mismatch costs one test rather than the entire round, and the failure names what
 * was found at that position.</p>
 */
public final class MachineBlockEntities {
    private MachineBlockEntities() {}

    /** The generic catalog machine at {@code pos}, or a test failure naming what is there. */
    public static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos) {
        var found = helper.getBlockEntity(pos);
        if (found instanceof MachineBlockEntity machine) {
            return machine;
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException(
            "expected a generic MachineBlockEntity at " + pos + " but found "
                + (found == null ? "nothing" : found.getClass().getName())
                + "; dedicated block entities (issue #569) are not carried by the generic shell"
        );
    }
}
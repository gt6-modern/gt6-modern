// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The distinct modern equivalent of legacy {@code capnozzleFill}. It is not a
 * {@link FluidFunnelTransactionalTarget}: hosts may expose different attachment policy.
 */
public interface FluidCapNozzleTransactionalTarget extends AutoCloseable {
    int capnozzleFill(FluidStack stack, boolean simulate);

    /** Commits every mutation since this session's opening snapshot; this marker must not throw. */
    void commit();

    /** Restores the exact opening snapshot; repeated calls must be safe. */
    void rollbackExactly();

    /** An uncommitted session always rolls back, including mutate-then-throw hosts. */
    @Override default void close() { rollbackExactly(); }
}

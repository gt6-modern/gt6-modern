// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.function.IntUnaryOperator;

/** One unharvested regeneration episode; elapsed loaded ticks survive a modern save. */
public record TreeProductCycle(int elapsed, boolean available) {
    public TreeProductCycle {
        if (elapsed < 0 || elapsed >= 600) throw new IllegalArgumentException("tree cycle elapsed");
    }
    public TreeProductCycle advance(TreeProductRules.Type type, int leaves, IntUnaryOperator random) {
        if (available) return new TreeProductCycle((elapsed + 1) % 600, true);
        if (elapsed < 599) return new TreeProductCycle(elapsed + 1, false);
        return new TreeProductCycle(0, leaves > type.minimumLeaves()
            && random.applyAsInt(type.denominator()) < leaves - type.minimumLeaves());
    }
    public TreeProductCycle harvest() {
        return available ? new TreeProductCycle(elapsed, false) : this;
    }
}

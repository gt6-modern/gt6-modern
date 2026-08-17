// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.material.MaterialId;

/** Allocation-free callback for one ordered large-vein block-placement attempt. */
@FunctionalInterface
public interface OreVeinBlockConsumer {
    void accept(int x, int y, int z, MaterialId material);
}

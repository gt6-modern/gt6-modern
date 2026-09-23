// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.List;
import java.util.Objects;

/**
 * Result of one formation/structure check.
 *
 * <p>Legacy anchor: {@code checkStructure2} returns a bare boolean and folds
 * per-cell failures into chat/builder-wand side effects. The port keeps the
 * per-cell evidence ({@link Deficiency}) so the platform layer can surface
 * diagnostics (magnifying glass, tooltips, game tests) without re-scanning.</p>
 */
public record MultiblockFormationResult(boolean formed, List<Deficiency> deficiencies) {

    /** A single cell that does not match its spec. */
    public record Deficiency(MultiblockPartSpec spec, Material actual) {
        public Deficiency {
            Objects.requireNonNull(spec, "spec");
            Objects.requireNonNull(actual, "actual");
        }
    }

    /**
     * What the probed cell actually contains, as classified by the platform
     * probe. Core cannot inspect a world, so the runtime maps raw blocks to
     * this closed set.
     */
    public enum Material {
        AIR,
        MATCHING_PART,
        OTHER_BLOCK
    }

    public MultiblockFormationResult {
        deficiencies = List.copyOf(deficiencies);
    }

    public static MultiblockFormationResult ok() {
        return new MultiblockFormationResult(true, List.of());
    }

    public static MultiblockFormationResult failure(List<Deficiency> deficiencies) {
        return new MultiblockFormationResult(false, deficiencies);
    }
}

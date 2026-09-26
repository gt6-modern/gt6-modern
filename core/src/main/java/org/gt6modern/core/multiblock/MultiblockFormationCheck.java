// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure formation/structure check over a {@link MultiblockStructureDefinition}.
 *
 * <p>The world-dependent cell classification is supplied by the caller via
 * {@link Probe}; core evaluates the spec logic. Cell classes come from the
 * platform layer, which owns block/level access.</p>
 */
public final class MultiblockFormationCheck {

    /** Functional probe: classify one definition-space cell. */
    @FunctionalInterface
    public interface Probe {
        MultiblockFormationResult.Material at(int dx, int dy, int dz, MultiblockPartSpec spec);
    }

    private MultiblockFormationCheck() {
    }

    public static MultiblockFormationResult evaluate(MultiblockStructureDefinition definition, Probe probe) {
        List<MultiblockFormationResult.Deficiency> failures = new ArrayList<>();
        for (MultiblockPartSpec spec : definition.parts()) {
            MultiblockFormationResult.Material actual = probe.at(spec.dx(), spec.dy(), spec.dz(), spec);
            boolean ok = switch (spec.kind()) {
                case CONTROLLER -> actual == MultiblockFormationResult.Material.MATCHING_PART
                        || actual == MultiblockFormationResult.Material.OTHER_BLOCK;
                case AIR -> actual == MultiblockFormationResult.Material.AIR;
                case MACHINE_PART -> actual == MultiblockFormationResult.Material.MATCHING_PART;
            };
            if (!ok) {
                failures.add(new MultiblockFormationResult.Deficiency(spec, actual));
            }
        }
        return failures.isEmpty() ? MultiblockFormationResult.ok()
                : MultiblockFormationResult.failure(failures);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Set;

/**
 * Table of legacy-id groups that single out specialized machine families
 * inside the machine catalog (ISSUE-180: the semantic moved out of the
 * platform registration class into core, where MachineFamily already lives).
 *
 * <p>Each group answers one question: does this catalog entry belong to the
 * named legacy sub-family? The platform layer binds each matching group to a
 * dedicated block/item type.</p>
 */
public enum MachineLegacyIdGroup {
    MEASURING_POT(MachineFamily.FLUID_TANK, Set.of(32738, 32743, 32744, 32077)),
    BAROMETER_GAS_CYLINDER(MachineFamily.FLUID_TANK, Set.of(32055, 32056, 32057, 32078)),
    PORCELAIN_CUP(MachineFamily.FLUID_TANK, Set.of(32739)),
    CERAMIC_JUG(MachineFamily.FLUID_TANK, Set.of(32740)),
    THERMOS(MachineFamily.FLUID_TANK, Set.of(32737)),
    BRONZE_DRUM(MachineFamily.FLUID_TANK, Set.of(32102, 32064, 32716)),
    ROTATIONAL_PUMP(MachineFamily.FLUID_PUMP, Set.of(16001, 16002, 16003, 16004)),
    HAND_CRANK(MachineFamily.PLACEABLE, Set.of(32111)),
    FLUID_TAP(MachineFamily.PLACEABLE, Set.of(32080, 32728, 32729, 32730, 32731, 32732)),
    FLUID_NOZZLE(MachineFamily.PLACEABLE, Set.of(32079, 32746, 32747, 32748, 32749, 32750)),
    FLUID_FUNNEL(MachineFamily.PLACEABLE, Set.of(32081, 32723, 32724, 32725, 32726, 32727)),
    FLUID_CAP_NOZZLE(MachineFamily.PLACEABLE, Set.of(32058, 32059, 32060, 32061, 32062, 32082));

    private final MachineFamily family;
    private final Set<Integer> legacyIds;

    MachineLegacyIdGroup(MachineFamily family, Set<Integer> legacyIds) {
        this.family = family;
        this.legacyIds = Set.copyOf(legacyIds);
    }

    public MachineFamily family() {
        return family;
    }

    public Set<Integer> legacyIds() {
        return legacyIds;
    }

    public boolean matches(MachineCatalogEntry entry) {
        return entry.family() == family && legacyIds.contains(entry.legacyId());
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;

import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;

/**
 * Maps catalog machines to their multiblock structure definition.
 *
 * <p>Legacy anchor: every {@code MultiTileEntity*MultiBlock*} class hard-codes
 * its {@code checkStructure2} shape. The port maps by legacy machine id, so
 * catalog rows keep being the single source of machine identity.</p>
 *
 * <p>Current coverage: legacy 17000 Coke Oven (3x3x3 hollow of fire bricks).
 * Further structures are added per E09 slice.</p>
 */
public final class MultiblockMachineStructures {

    /** legacy id of the Coke Oven controller ({@code machine/multiblock_processor/17000}). */
    public static final int COKE_OVEN_LEGACY_ID = 17000;
    /** legacy id of the Bedrock Mining Drill controller (P12-G03 S4 gap 5). */
    public static final int BEDROCK_DRILL_LEGACY_ID =
        StarterMultiblockStructures.BEDROCK_DRILL_CONTROLLER_LEGACY_ID;

    private MultiblockMachineStructures() {
    }

    public static Optional<MultiblockStructureDefinition> forEntry(MachineCatalogEntry entry) {
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.legacyId() == COKE_OVEN_LEGACY_ID) {
            return Optional.of(StarterMultiblockStructures.cokeOven());
        }
        if (entry.legacyId() == BEDROCK_DRILL_LEGACY_ID) {
            return Optional.of(StarterMultiblockStructures.bedrockDrill());
        }
        return Optional.empty();
    }
}

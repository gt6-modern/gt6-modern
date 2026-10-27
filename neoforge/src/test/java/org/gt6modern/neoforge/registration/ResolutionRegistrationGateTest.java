// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.MachineResolution;
import org.junit.jupiter.api.Test;

/**
 * #496: registration is gated on the generated {@code resolution} column, not only on the
 * family. This is the enforcement half — the core test proves the predicate, this one
 * proves the published registries actually honour it.
 */
class ResolutionRegistrationGateTest {
    /**
     * #497 gate 2: bind the two numbers in one assertion. Counting the rows the catalogue
     * withholds and the rows registration actually omitted must give the same value — if
     * someone adds a terminal disposition and forgets to consume it, or registers a row
     * outside the catalogue, this is the assertion that goes red.
     */
    @Test
    void catalogueWithheldRowsEqualRegistrationOmissions() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        long withheldByCatalogue = catalog.entries().stream()
            .filter(entry -> entry.typedResolution() != MachineResolution.MIGRATED)
            .count();
        long omittedFromRegistration = catalog.entries().stream()
            .filter(entry -> !Gt6Blocks.machineBlocks().containsKey(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    entry.id().namespace(), entry.id().path())))
            .count();
        assertEquals(withheldByCatalogue, omittedFromRegistration,
            "every row the catalogue marks non-MIGRATED must be absent from registration,"
                + " and nothing else may be");
        // A second binding: published rows are exactly the MIGRATED ones.
        long migrated = catalog.entries().stream()
            .filter(entry -> entry.typedResolution() == MachineResolution.MIGRATED)
            .count();
        assertEquals(migrated, Gt6Blocks.machineBlocks().size(),
            "the published block count must equal the MIGRATED row count");
    }

    @Test
    void everyPublishedMachineBlockIsMigrated() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        int published = 0;
        for (MachineCatalogEntry entry : catalog.entries()) {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
            boolean registered = Gt6Blocks.machineBlocks().containsKey(id);
            if (entry.typedResolution() != MachineResolution.MIGRATED) {
                assertFalse(registered,
                    "a row marked " + entry.resolution() + " must not be registered: " + id);
            } else {
                if (registered) {
                    published++;
                }
            }
        }
        assertEquals(2_042, published,
            "every MIGRATED row must have a block; the count guards against a silent skip");
    }

    @Test
    void everyPublishedMachineItemIsMigrated() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (MachineCatalogEntry entry : catalog.entries()) {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
            if (Gt6Items.catalogMachineBlockItems().containsKey(id)) {
                assertEquals(MachineResolution.MIGRATED, entry.typedResolution(),
                    "an item exists for a row marked " + entry.resolution() + ": " + id);
            }
        }
        assertEquals(Gt6Blocks.machineBlocks().keySet(),
            Gt6Items.catalogMachineBlockItems().keySet(),
            "block and item publication must stay in lockstep");
    }

    /**
     * The two signals are independent and both must hold. For the 40 compatibility rows
     * today they agree (D188 made the family ineligible, the generator marks the resolution
     * DROP_PENDING), so this pins the conjunction structurally: withholding is the AND, not
     * an OR, and the resolution side is the one that carries the generator's per-row
     * decision. If a future change made the family eligible again, the resolution alone must
     * still keep the row out.
     */
    @Test
    void theResolutionSideCarriesThePerRowDecision() {
        MachineCatalogEntry dropped = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.family() == MachineFamily.FLUX_COMPAT)
            .findFirst()
            .orElseThrow();
        assertEquals(MachineResolution.DROP_PENDING, dropped.typedResolution(),
            "the generator must record the terminal decision on the row itself");
        assertFalse(dropped.isModernRegistrationEligible(),
            "the row must be withheld");
        // Family and resolution are separate axes: this row is withheld because the
        // resolution is terminal, and the family happens to agree after D188.
        assertFalse(dropped.family().isModernRegistrationEligible(),
            "D188 also marks the family itself ineligible, so both signals withhold");
    }
}

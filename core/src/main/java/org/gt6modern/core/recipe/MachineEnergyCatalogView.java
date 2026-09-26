// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;

/**
 * Read-only view of the machine-catalog rows a recipe energy binding may join
 * against (issue #296).
 *
 * <p>Declaring this view in {@code recipe} lets {@link RecipeEnergyBinding}
 * consume machine-catalog rows without importing the {@code machine} package:
 * {@code MachineCatalog} implements it on the single allowed
 * machine&rarr;recipe dependency edge.</p>
 */
public interface MachineEnergyCatalogView {
    /** All catalog rows, in the catalog's stable order. */
    List<? extends EnergyRow> entries();

    /** The two row facts the energy binding joins on. */
    interface EnergyRow {
        String recipeMapId();

        String energyAccepted();
    }
}

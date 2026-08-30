// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.EndMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-END (D122; renumbers the void predeclared D103) small-ore catalog: the End ({@code GEN_END})
 * membership of the legacy {@code WorldgenOresSmall} registrations,
 * Loader_Worldgen.java L836-L845 — nine definitions in legacy line order.
 *
 * <p>Amounts are the legacy constructor values verbatim. Registration
 * order is the legacy line order and is behavior-relevant: all entries
 * consume one shared roll stream per chunk in this order. Y bands are
 * verbatim: unlike the D092 Overworld remap ({@code y - 64}), the legacy
 * and modern End share the same 0..255 body (1.7.10 End and 1.21.1 End
 * generate the same central-island heights), so no remap applies (D122,
 * the D099 Nether-verbatim precedent).</p>
 *
 * <p>Each entry's membership in the remaining legacy dimension lists
 * (Asteroids/Alfheim/Aether/Mars/Planets/Erebus/Betweenlands/Nether for
 * coltan; Asteroids/Alfheim/Aether for the platinum group; Asteroids/
 * Mars/Planets for naquadah/trinium) stays PHASE_13_COMPAT per the
 * t127g-deferred-adjudication ledger; this catalog carries only the
 * vanilla-End slice, mirroring the per-dimension catalog split of the
 * Overworld batches.</p>
 */
public final class EndSmallOres {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:end_small_ores"
    );
    private static final WorldgenPlacementScope END =
        WorldgenPlacementScope.dimensions(Set.of(
            NamespacedId.parse("minecraft:the_end")
        ));

    private static final SmallOreCatalog CATALOG = new SmallOreCatalog(List.of(
        // Loader_Worldgen.java L836 ore.small.coltan (1, 250, 4).
        smallOre("coltan", 1, 250, 4, LargeVeinMaterials.COLTAN.id()),
        // L837 ore.small.platinum (20, 40, 6).
        smallOre("platinum", 20, 40, 6, MaterialId.gt6Modern("platinum")),
        // L838 ore.small.iridium (20, 40, 6).
        smallOre("iridium", 20, 40, 6, MaterialId.gt6Modern("iridium")),
        // L839 ore.small.sperrylite (20, 40, 4).
        smallOre("sperrylite", 20, 40, 4, LargeVeinMaterials.SPERRYLITE.id()),
        // L840 ore.small.cooperite (20, 40, 4).
        smallOre("cooperite", 20, 40, 4, LargeVeinMaterials.COOPERITE.id()),
        // L841 ore.small.naquadah (10, 80, 6).
        smallOre("naquadah", 10, 80, 6, EndMaterials.NAQUADAH.id()),
        // L842 ore.small.trinium (10, 80, 12).
        smallOre("trinium", 10, 80, 12, EndMaterials.TRINIUM.id()),
        // L844 ore.small.endium (10, 80, 32).
        smallOre("endium", 10, 80, 32, EndMaterials.ENDIUM.id()),
        // L845 ore.small.sugilite (10, 80, 16).
        smallOre("sugilite", 10, 80, 16, EndMaterials.SUGILITE.id())
    ));

    private EndSmallOres() {
    }

    public static SmallOreCatalog catalog() {
        return CATALOG;
    }

    private static SmallOreDefinition smallOre(
        String path,
        int minimumYInclusive,
        int maximumYExclusive,
        int amount,
        MaterialId primary
    ) {
        return new SmallOreDefinition(
            NamespacedId.parse("gt6modern:small/" + path),
            true,
            minimumYInclusive,
            maximumYExclusive,
            amount,
            primary,
            END
        );
    }
}

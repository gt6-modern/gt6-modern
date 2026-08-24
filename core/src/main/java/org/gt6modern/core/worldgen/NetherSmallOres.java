// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.SmallOreMaterials;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-I1 (D099): the three clean-install, pure-Nether
 * {@code WorldgenOresSmall} registrations from Loader_Worldgen.java L849-L851.
 *
 * <p>The legacy registration order is behavior-relevant because all entries
 * consume one shared chunk roll stream. Unlike the D092 Overworld slice, the
 * Y bands remain verbatim: both legacy and modern Nether terrain occupy the
 * same 0..127 body inside the build envelope, while the host adapter rejects
 * air above that body.</p>
 */
public final class NetherSmallOres {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:nether_small_ores"
    );
    private static final WorldgenPlacementScope NETHER =
        WorldgenPlacementScope.dimensions(Set.of(
            NamespacedId.parse("minecraft:the_nether")
        ));

    private static final SmallOreCatalog CATALOG = new SmallOreCatalog(List.of(
        // Loader_Worldgen.java L849.
        smallOre("niter", 10, 120, 32, MaterialId.gt6Modern("niter")),
        // Loader_Worldgen.java L850.
        smallOre("efrine", 90, 120, 8, SmallOreMaterials.EFRINE.id()),
        // Loader_Worldgen.java L851.
        smallOre("cinnabar", 5, 250, 16, MaterialId.gt6Modern("cinnabar"))
    ));

    private NetherSmallOres() {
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
            NETHER
        );
    }
}

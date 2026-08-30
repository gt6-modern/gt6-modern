// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.BedrockOreMaterials;
import org.gt6modern.core.material.EndMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-END (D122; renumbers the void predeclared D103) large-vein catalog: the End ({@code ORE_END})
 * membership of the legacy {@code WorldgenOresLarge} registrations,
 * Loader_Worldgen.java L904-L919 — five veins in legacy line order.
 *
 * <p>Weight/density/size and the four role materials (top, bottom,
 * between, spread) are the legacy constructor values verbatim. Heights
 * are verbatim (D122, the D099 Nether-verbatim precedent): the legacy and
 * modern End share the same 0..255 island body, so the D088/D089
 * Overworld signed-Y remap does not apply.</p>
 *
 * <p>ore.large.platinum / molybdenum already exist Overworld-scoped in
 * {@link StarterOverworldOreVeins} (D089); their End membership rides this
 * catalog. ore.large.cassiterite (L906) was not part of any earlier
 * dimension batch — the full definition migrates here End-scoped, with its
 * Overworld/other-dimension membership still deferred to the W-A balance
 * ruling. The remaining ORE_END members' other-dimension lists
 * (Mars/Planets/Asteroids) stay PHASE_13_COMPAT per the
 * t127g-deferred-adjudication ledger.</p>
 */
public final class EndLargeOreVeins {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:end_large_veins"
    );
    static final int GRID_SPACING_CHUNKS = 3;
    private static final WorldgenPlacementScope END =
        WorldgenPlacementScope.dimensions(Set.of(
            NamespacedId.parse("minecraft:the_end")
        ));

    private static final OreVeinCatalog CATALOG = new OreVeinCatalog(List.of(
        // Loader_Worldgen.java L904 ore.large.platinum
        // (40, 50, 5, 3, 16, Cooperite, Pd, Sperrylite, Ir).
        legacyVein(
            "platinum", 40, 50, 5, 3, 16,
            MaterialId.gt6Modern("cooperite"),
            MaterialId.gt6Modern("palladium"),
            MaterialId.gt6Modern("sperrylite"),
            MaterialId.gt6Modern("iridium")
        ),
        // L905 ore.large.molybdenum
        // (20, 50, 5, 3, 16, Wulfenite, Molybdenite, Mo, Powellite).
        legacyVein(
            "molybdenum", 20, 50, 5, 3, 16,
            MaterialId.gt6Modern("wulfenite"),
            MaterialId.gt6Modern("molybdenite"),
            MaterialId.gt6Modern("molybdenum"),
            MaterialId.gt6Modern("powellite")
        ),
        // L906 ore.large.cassiterite
        // (40, 90, 170, 5, 24, Stannite, Kesterite, Huebnerite, Cassiterite).
        legacyVein(
            "cassiterite", 40, 90, 170, 5, 24,
            StoneLayerOreMaterials.STANNITE.id(),
            StoneLayerOreMaterials.KESTERITE.id(),
            BedrockOreMaterials.HUEBNERITE.id(),
            BedrockOreMaterials.CASSITERITE.id()
        ),
        // L918 ore.large.naquadah (10, 60, 10, 4, 32, Nq x4).
        legacyVein(
            "naquadah", 10, 60, 10, 4, 32,
            EndMaterials.NAQUADAH.id(),
            EndMaterials.NAQUADAH.id(),
            EndMaterials.NAQUADAH.id(),
            EndMaterials.NAQUADAH.id()
        ),
        // L919 ore.large.trinium (10, 90, 100, 1, 12, Ke x4).
        legacyVein(
            "trinium", 10, 90, 100, 1, 12,
            EndMaterials.TRINIUM.id(),
            EndMaterials.TRINIUM.id(),
            EndMaterials.TRINIUM.id(),
            EndMaterials.TRINIUM.id()
        )
    ));

    private EndLargeOreVeins() {
    }

    public static OreVeinCatalog catalog() {
        return CATALOG;
    }

    public static int gridSpacingChunks() {
        return GRID_SPACING_CHUNKS;
    }

    private static OreVeinDefinition legacyVein(
        String path,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        MaterialId top,
        MaterialId bottom,
        MaterialId between,
        MaterialId spread
    ) {
        return new OreVeinDefinition(
            OreVeinId.gt6Modern("end/" + path),
            true,
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            weight,
            density,
            size,
            16,
            false,
            OreVeinMaterials.of(top, bottom, between, spread),
            END
        );
    }
}

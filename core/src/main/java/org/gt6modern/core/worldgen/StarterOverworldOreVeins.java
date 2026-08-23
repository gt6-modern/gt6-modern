// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;

/** First playable Overworld catalog, constrained to the currently migrated metals. */
public final class StarterOverworldOreVeins {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:starter_overworld"
    );
    public static final int GRID_SPACING_CHUNKS = 3;
    private static final WorldgenPlacementScope OVERWORLD =
        WorldgenPlacementScope.dimensions(Set.of(NamespacedId.parse("minecraft:overworld")));
    private static final OreVeinCatalog CATALOG = new OreVeinCatalog(List.of(
        starterVein("copper", -48, -16, 80, 4, 24, StarterMaterials.COPPER_ID),
        starterVein("gold", -40, -8, 5, 3, 16, StarterMaterials.GOLD_ID),
        starterVein("iron", -32, 16, 120, 4, 24, StarterMaterials.IRON_ID),
        starterVein("tin", -8, 64, 170, 5, 24, StarterMaterials.TIN_ID),
        // T127G W-A1 large-vein slice (D088). Legacy Loader_Worldgen.java:
        // L886 ore.large.lignite  (T, T, 50, 130, 160, 8, 32,
        //     Lignite, Lignite, Lignite, Coal)
        // L887 ore.large.coal     (T, T, 50,  80,  80, 6, 32,
        //     Coal, Coal, Coal, Lignite)
        // L890 ore.large.bauxite  (T, T, 50,  90,  80, 4, 24,
        //     OREMATS.Bauxite x3, OREMATS.Ilmenite)
        // Weight/density/size are the legacy values verbatim; heights are per-vein
        // 1.21.1 signed-Y remaps (all shallow-band, at or above the deepslate
        // boundary) recorded in D088. Roles keep the legacy top/bottom/between/
        // spread assignment; unlike the four metal surrogates above, these carry
        // the real legacy role materials.
        legacyVein(
            "lignite", 0, 96, 160, 8, 32,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.LIGNITE_ID,
            CoalFamilyMaterials.COAL_ID
        ),
        legacyVein(
            "coal", 0, 48, 80, 6, 32,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.COAL_ID,
            CoalFamilyMaterials.LIGNITE_ID
        ),
        legacyVein(
            "bauxite", 0, 64, 80, 4, 24,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.BAUXITE_ID,
            ChemistryMaterials.ILMENITE_ID
        ),
        // T127G task 4 W-A2/W-A3 large-vein balance (D089). Legacy
        // Loader_Worldgen.java L888-L916, constructor order MinY, MaxY, Weight,
        // Density, Size followed by the four role materials (top, bottom,
        // between, spread). Weight/density/size are the legacy values verbatim;
        // heights are per-vein 1.21.1 signed-Y remaps recorded in D089
        // (base g(minY) with g(5)=-60, g(10)=-48, g(20)=-40, g(30)=-24,
        // g(40)=-8, g(50)=0, g(70)=24; width ceil(1.6*(maxY-minY)); top capped
        // at 96 - the lignite/cassiterite mountain ceilings of D088/T103).
        // L888 ore.large.apatite (40, 60, 60, 3, 16,
        //     Apatite, Apatite, PhosphorusBlue, PO4)
        legacyVein(
            "apatite", -8, 24, 60, 3, 16,
            MaterialId.gt6Modern("apatite"),
            MaterialId.gt6Modern("apatite"),
            MaterialId.gt6Modern("blue_phosphorus"),
            MaterialId.gt6Modern("phosphate")
        ),
        // L889 ore.large.lapis (20, 50, 40, 5, 16,
        //     Lazurite, Sodalite, Lapis, Azurite)
        legacyVein(
            "lapis", -40, 8, 40, 5, 16,
            MaterialId.gt6Modern("lazurite"),
            MaterialId.gt6Modern("sodalite"),
            MaterialId.gt6Modern("lapis"),
            MaterialId.gt6Modern("azurite")
        ),
        // L891 ore.large.iodinesalt (50, 60, 30, 3, 24,
        //     KIO3, NaCl, OREMATS.Borax, OREMATS.Zeolite)
        legacyVein(
            "iodinesalt", 0, 16, 30, 3, 24,
            MaterialId.gt6Modern("iodine_salt"),
            MaterialId.gt6Modern("salt"),
            MaterialId.gt6Modern("borax"),
            MaterialId.gt6Modern("zeolite")
        ),
        // L892 ore.large.rocksalt (50, 60, 30, 3, 24,
        //     KCl, OREMATS.Coltan, OREMATS.Lepidolite, OREMATS.Spodumene)
        legacyVein(
            "rocksalt", 0, 16, 30, 3, 24,
            MaterialId.gt6Modern("sylvite"),
            MaterialId.gt6Modern("coltan"),
            MaterialId.gt6Modern("lepidolite"),
            MaterialId.gt6Modern("spodumene")
        ),
        // L893 ore.large.asbestos (10, 40, 30, 3, 16,
        //     OREMATS.Chromite, Talc, Gypsum, Asbestos)
        legacyVein(
            "asbestos", -48, 0, 30, 3, 16,
            MaterialId.gt6Modern("chromite"),
            MaterialId.gt6Modern("talc"),
            MaterialId.gt6Modern("gypsum"),
            MaterialId.gt6Modern("asbestos")
        ),
        // L894 ore.large.sapphire (10, 40, 30, 3, 16,
        //     BlueSapphire, OrangeSapphire, YellowSapphire, Ruby)
        legacyVein(
            "sapphire", -48, 0, 30, 3, 16,
            MaterialId.gt6Modern("blue_sapphire"),
            MaterialId.gt6Modern("orange_sapphire"),
            MaterialId.gt6Modern("yellow_sapphire"),
            MaterialId.gt6Modern("ruby")
        ),
        // L895 ore.large.sapphire2 (10, 40, 30, 3, 16,
        //     GreenSapphire, Ruby, BlueSapphire, PurpleSapphire)
        legacyVein(
            "sapphire2", -48, 0, 30, 3, 16,
            MaterialId.gt6Modern("green_sapphire"),
            MaterialId.gt6Modern("ruby"),
            MaterialId.gt6Modern("blue_sapphire"),
            MaterialId.gt6Modern("purple_sapphire")
        ),
        // L896 ore.large.garnet (10, 40, 60, 3, 16,
        //     Almandine, Pyrope, Andradite, Uvarovite)
        legacyVein(
            "garnet", -48, 0, 60, 3, 16,
            MaterialId.gt6Modern("almandine"),
            MaterialId.gt6Modern("pyrope"),
            MaterialId.gt6Modern("andradite"),
            MaterialId.gt6Modern("uvarovite")
        ),
        // L897 ore.large.pitchblende (10, 40, 40, 3, 16,
        //     OREMATS.Pitchblende x2, OREMATS.Uraninite x2)
        legacyVein(
            "pitchblende", -48, 0, 40, 3, 16,
            MaterialId.gt6Modern("pitchblende"),
            MaterialId.gt6Modern("pitchblende"),
            MaterialId.gt6Modern("uraninite"),
            MaterialId.gt6Modern("uraninite")
        ),
        // L898 ore.large.monazite (20, 40, 30, 3, 16,
        //     OREMATS.Bastnasite x2, Monazite, Nd)
        legacyVein(
            "monazite", -40, -8, 30, 3, 16,
            MaterialId.gt6Modern("bastnasite"),
            MaterialId.gt6Modern("bastnasite"),
            MaterialId.gt6Modern("monazite"),
            MaterialId.gt6Modern("neodymium")
        ),
        // L899 ore.large.diamond (5, 20, 40, 2, 16,
        //     Graphite x2, Diamond, Graphite)
        legacyVein(
            "diamond", -60, -36, 40, 2, 16,
            MaterialId.gt6Modern("graphite"),
            MaterialId.gt6Modern("graphite"),
            MaterialId.gt6Modern("diamond"),
            MaterialId.gt6Modern("graphite")
        ),
        // L900 ore.large.galena (30, 60, 40, 5, 16,
        //     OREMATS.Galena x2, Ag, Pb)
        legacyVein(
            "galena", -24, 24, 40, 5, 16,
            MaterialId.gt6Modern("galena"),
            MaterialId.gt6Modern("galena"),
            MaterialId.gt6Modern("silver"),
            MaterialId.gt6Modern("lead")
        ),
        // L901 ore.large.quartz (40, 80, 60, 3, 16,
        //     MilkyQuartz, OREMATS.Barite, CertusQuartz x2)
        legacyVein(
            "quartz", -8, 56, 60, 3, 16,
            MaterialId.gt6Modern("milky_quartz"),
            MaterialId.gt6Modern("barite"),
            MaterialId.gt6Modern("certus_quartz"),
            MaterialId.gt6Modern("certus_quartz")
        ),
        // L902 ore.large.peridot (10, 40, 60, 3, 16,
        //     OREMATS.Kyanite, MgCO3, Peridot, OREMATS.Glauconite)
        legacyVein(
            "peridot", -48, 0, 60, 3, 16,
            MaterialId.gt6Modern("kyanite"),
            MaterialId.gt6Modern("magnesium_carbonate"),
            MaterialId.gt6Modern("peridot"),
            MaterialId.gt6Modern("glauconite")
        ),
        // L904 ore.large.platinum (40, 50, 5, 3, 16,
        //     OREMATS.Cooperite, Pd, OREMATS.Sperrylite, Ir)
        legacyVein(
            "platinum", -8, 8, 5, 3, 16,
            MaterialId.gt6Modern("cooperite"),
            MaterialId.gt6Modern("palladium"),
            MaterialId.gt6Modern("sperrylite"),
            MaterialId.gt6Modern("iridium")
        ),
        // L905 ore.large.molybdenum (20, 50, 5, 3, 16,
        //     OREMATS.Wulfenite, OREMATS.Molybdenite, Mo, OREMATS.Powellite)
        legacyVein(
            "molybdenum", -40, 8, 5, 3, 16,
            MaterialId.gt6Modern("wulfenite"),
            MaterialId.gt6Modern("molybdenite"),
            MaterialId.gt6Modern("molybdenum"),
            MaterialId.gt6Modern("powellite")
        ),
        // L907 ore.large.tungstate (20, 50, 10, 3, 16,
        //     OREMATS.Scheelite, OREMATS.Russellite, OREMATS.Tungstate,
        //     OREMATS.Pinalite)
        legacyVein(
            "tungstate", -40, 8, 10, 3, 16,
            MaterialId.gt6Modern("scheelite"),
            MaterialId.gt6Modern("russellite"),
            MaterialId.gt6Modern("tungstate"),
            MaterialId.gt6Modern("pinalite")
        ),
        // L908 ore.large.manganese (20, 30, 20, 3, 16,
        //     Grossular, Spessartine, MnO2, OREMATS.Coltan)
        legacyVein(
            "manganese", -40, -24, 20, 3, 16,
            MaterialId.gt6Modern("grossular"),
            MaterialId.gt6Modern("spessartine"),
            MaterialId.gt6Modern("pyrolusite"),
            MaterialId.gt6Modern("coltan")
        ),
        // L909 ore.large.beryllium (5, 30, 15, 3, 16,
        //     Aquamarine, Maxixe, Emerald, Th)
        legacyVein(
            "beryllium", -60, -20, 15, 3, 16,
            MaterialId.gt6Modern("aquamarine"),
            MaterialId.gt6Modern("maxixe"),
            MaterialId.gt6Modern("emerald"),
            MaterialId.gt6Modern("thorium")
        ),
        // L910 ore.large.beryllium2 (5, 30, 15, 3, 16,
        //     Bixbite, Goshenite, Heliodor, Morganite)
        legacyVein(
            "beryllium2", -60, -20, 15, 3, 16,
            MaterialId.gt6Modern("bixbite"),
            MaterialId.gt6Modern("goshenite"),
            MaterialId.gt6Modern("heliodor"),
            MaterialId.gt6Modern("morganite")
        ),
        // L911 ore.large.titanium (10, 40, 40, 3, 16,
        //     TiO2 x2, Zircon, OREMATS.Ilmenite)
        legacyVein(
            "titanium", -48, 0, 40, 3, 16,
            MaterialId.gt6Modern("rutile"),
            MaterialId.gt6Modern("rutile"),
            MaterialId.gt6Modern("zircon"),
            ChemistryMaterials.ILMENITE_ID
        ),
        // L912 ore.large.nickel (10, 40, 40, 3, 16,
        //     OREMATS.Garnierite, Ni, OREMATS.Cobaltite, OREMATS.Pentlandite)
        legacyVein(
            "nickel", -48, 0, 40, 3, 16,
            MaterialId.gt6Modern("garnierite"),
            MaterialId.gt6Modern("nickel"),
            MaterialId.gt6Modern("cobaltite"),
            MaterialId.gt6Modern("pentlandite")
        ),
        // L913 ore.large.redstone (10, 40, 60, 3, 24,
        //     Redstone x2, Ruby, OREMATS.Cinnabar)
        legacyVein(
            "redstone", -48, 0, 60, 3, 24,
            MaterialId.gt6Modern("redstone"),
            MaterialId.gt6Modern("redstone"),
            MaterialId.gt6Modern("ruby"),
            MaterialId.gt6Modern("cinnabar")
        ),
        // L914 ore.large.tetrahedrite (70, 120, 150, 4, 24,
        //     OREMATS.Tetrahedrite x2, Cu, OREMATS.Stibnite)
        legacyVein(
            "tetrahedrite", 24, 96, 150, 4, 24,
            MaterialId.gt6Modern("tetrahedrite"),
            MaterialId.gt6Modern("tetrahedrite"),
            StarterMaterials.COPPER_ID,
            MaterialId.gt6Modern("stibnite")
        )
    ));

    private StarterOverworldOreVeins() {
    }

    public static OreVeinCatalog catalog() {
        return CATALOG;
    }

    private static OreVeinDefinition starterVein(
        String path,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size,
        MaterialId material
    ) {
        return legacyVein(
            path,
            minimumBaseY,
            maximumLayerYExclusive,
            weight,
            density,
            size,
            material,
            material,
            material,
            material
        );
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
            OreVeinId.gt6Modern("starter/" + path),
            true,
            new OreVeinHeightRange(minimumBaseY, maximumLayerYExclusive),
            weight,
            density,
            size,
            16,
            false,
            OreVeinMaterials.of(top, bottom, between, spread),
            OVERWORLD
        );
    }
}

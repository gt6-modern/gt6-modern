// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;

/**
 * T127G task 8 (D094): the migrated {@code StoneLayerOres} assignment
 * tables of the legacy stone-layer pass.
 *
 * <p>Slice: the 42-site DEEPSLATE special-layer table
 * (Loader_Worldgen.java L61-L104) — 36 unconditional sites migrated, the 6
 * mod-gated sites (Salt L98, Nikolite L99, Draconium L100, HexoriumBlack
 * L102, HexoriumWhite L103, DeepIron L104... precisely L98-L103 plus the
 * HEX/MET slots) are absent in a clean install exactly as in legacy — plus
 * the layer-interface conversion ores ({@code StoneLayer.MAP} via
 * {@code bothsides}/{@code topbottom}, L481-L571) restricted to the 11
 * site lines whose both rock endpoints are among the 8 layers migrated by
 * task 7. The 156 inline in-layer sites (L104-L480) and the remaining
 * interface pairs attach to not-yet-migrated rock layers and stay deferred
 * to the next layer batches.</p>
 *
 * <p>Legacy placed interface/inline ores through the layer's ore block for
 * the ore material; the explicit mod-block constructor targets
 * (MD.EtFu deepslate ores, BoP/TC/AM2 ores) are all {@code ST.valid ==
 * false} in a clean install, so {@code mBlock == null} and the material
 * path is the only surviving semantics — exactly what this table stores.
 * Y bands carry the D092 remap {@code y' = y - 64}, bottom clamped at
 * -60; chances are stored as the legacy {@code U/n} divisor and re-derived
 * by {@link StoneLayerOreSite#chanceOf(int)}.</p>
 */
public final class StoneLayerOreTables {
    private StoneLayerOreTables() {
    }

    /** The D092 remap of a legacy lower band bound. */
    static int remapMin(int legacyY) {
        return Math.max(legacyY - 64, -60);
    }

    /** The D092 remap of a legacy upper band bound. */
    static int remapMax(int legacyY) {
        return legacyY - 64;
    }

    /**
     * The DEEPSLATE special-layer ore table (Loader_Worldgen.java L62-L97,
     * 36 unconditional sites in legacy order; every site passes
     * {@code aGenerateIndicators = F}).
     */
    public static final List<StoneLayerOreSite> DEEPSLATE_SITES = List.of(
        // L62: Emerald, F, U64, 0, 32 (EtFu deepslate_emerald_ore, MOUNTAINS)
        site("emerald", 64, 0, 32, StoneLayerBiomeGroup.MOUNTAINS),
        // L63: Diamond, F, U64, 0, 12 (JUNGLE, VOLCANIC)
        site("diamond", 64, 0, 12, StoneLayerBiomeGroup.JUNGLE, StoneLayerBiomeGroup.VOLCANIC),
        // L64: Lapis, F, U12, 16, 24 (FROZEN, TAIGA)
        site("lapis", 12, 16, 24, StoneLayerBiomeGroup.FROZEN, StoneLayerBiomeGroup.TAIGA),
        // L65: Amethyst, F, U64, 0, 32 (FROZEN)
        site("amethyst", 64, 0, 32, StoneLayerBiomeGroup.FROZEN),
        // L66: Ruby, F, U64, 0, 32 (DESERT)
        site("ruby", 64, 0, 32, StoneLayerBiomeGroup.DESERT),
        // L67: Peridot, F, U64, 0, 32 (PLAINS)
        site("peridot", 64, 0, 32, StoneLayerBiomeGroup.PLAINS),
        // L68: Topaz, F, U64, 0, 32 (JUNGLE)
        site("topaz", 64, 0, 32, StoneLayerBiomeGroup.JUNGLE),
        // L69: Tanzanite, F, U64, 0, 32 (TAIGA)
        site("tanzanite", 64, 0, 32, StoneLayerBiomeGroup.TAIGA),
        // L70: OREMATS.Malachite, F, U64, 0, 32 (SWAMP)
        site("malachite", 64, 0, 32, StoneLayerBiomeGroup.SWAMP),
        // L71: BlueSapphire, F, U64, 0, 32 (OCEAN_BEACH)
        site("blue_sapphire", 64, 0, 32, StoneLayerBiomeGroup.OCEAN_BEACH),
        // L72: Amber, F, U32, 16, 24 (FOREST)
        site("amber", 32, 16, 24, StoneLayerBiomeGroup.FOREST),
        // L73: Amber, F, U32, 16, 24 (OCEAN_BEACH)
        site("amber", 32, 16, 24, StoneLayerBiomeGroup.OCEAN_BEACH),
        // L74: BlueTopaz, F, U64, 0, 32 (DARK_FOREST)
        site("blue_topaz", 64, 0, 32, StoneLayerBiomeGroup.DARK_FOREST),
        // L75: Redstone, F, U16, 0, 20 (no biome set)
        site("redstone", 16, 0, 20),
        // L76: OREMATS.Cinnabar, F, U64, 0, 20 (MESA, TAIGA, VOLCANIC, MAGICAL)
        site("cinnabar", 64, 0, 20,
            StoneLayerBiomeGroup.MESA, StoneLayerBiomeGroup.TAIGA,
            StoneLayerBiomeGroup.VOLCANIC, StoneLayerBiomeGroup.MAGICAL),
        // L77: OREMATS.Cooperite, F, U64, 0, 12 (VOLCANIC)
        site("cooperite", 64, 0, 12, StoneLayerBiomeGroup.VOLCANIC),
        // L78: Mithril, F, U64, 0, 12 (MAGICAL)
        site("mithril", 64, 0, 12, StoneLayerBiomeGroup.MAGICAL),
        // L79: OREMATS.Uraninite, F, U64, 0, 12 (JUNGLE, RADIOACTIVE)
        site("uraninite", 64, 0, 12, StoneLayerBiomeGroup.JUNGLE, StoneLayerBiomeGroup.RADIOACTIVE),
        // L80: Th, F, U64, 10, 20 (JUNGLE, RADIOACTIVE)
        site("thorium", 64, 10, 20, StoneLayerBiomeGroup.JUNGLE, StoneLayerBiomeGroup.RADIOACTIVE),
        // L81: OREMATS.Scheelite, F, U64, 0, 12 (FROZEN)
        site("scheelite", 64, 0, 12, StoneLayerBiomeGroup.FROZEN),
        // L82: TiO2, F, U64, 0, 12 (DESERT)
        site("rutile", 64, 0, 12, StoneLayerBiomeGroup.DESERT),
        // L83: Au, F, U32, 0, 16 (MESA)
        site("gold", 32, 0, 16, StoneLayerBiomeGroup.MESA),
        // L84: OREMATS.Bauxite, F, U32, 16, 32 (PLAINS)
        site("bauxite", 32, 16, 32, StoneLayerBiomeGroup.PLAINS),
        // L85: MgCO3, F, U32, 10, 20 (DESERT, VOLCANIC)
        site("magnesium_carbonate", 32, 10, 20,
            StoneLayerBiomeGroup.DESERT, StoneLayerBiomeGroup.VOLCANIC),
        // L86: OREMATS.Borax, F, U32, 10, 20 (OCEAN, RIVER_LAKE)
        site("borax", 32, 10, 20, StoneLayerBiomeGroup.OCEAN, StoneLayerBiomeGroup.RIVER_LAKE),
        // L87: OREMATS.Galena, F, U32, 0, 16 (MOUNTAINS)
        site("galena", 32, 0, 16, StoneLayerBiomeGroup.MOUNTAINS),
        // L88: Pb, F, U16, 0, 32 (MOUNTAINS, WOODS)
        site("lead", 16, 0, 32, StoneLayerBiomeGroup.MOUNTAINS, StoneLayerBiomeGroup.WOODS),
        // L89: Cu, F, U16, 0, 32 (DESERT, SAVANNA)
        site("copper", 16, 0, 32, StoneLayerBiomeGroup.DESERT, StoneLayerBiomeGroup.SAVANNA),
        // L90: OREMATS.Cassiterite, F, U16, 0, 32 (FROZEN, JUNGLE)
        site("cassiterite", 16, 0, 32, StoneLayerBiomeGroup.FROZEN, StoneLayerBiomeGroup.JUNGLE),
        // L91: OREMATS.Sphalerite, F, U16, 0, 32 (SAVANNA, SWAMP)
        site("sphalerite", 16, 0, 32, StoneLayerBiomeGroup.SAVANNA, StoneLayerBiomeGroup.SWAMP),
        // L92: OREMATS.BrownLimonite, F, U16, 0, 32 (SHROOM)
        site("brown_limonite", 16, 0, 32, StoneLayerBiomeGroup.SHROOM),
        // L93: OREMATS.YellowLimonite, F, U16, 0, 32 (SWAMP)
        site("yellow_limonite", 16, 0, 32, StoneLayerBiomeGroup.SWAMP),
        // L94: Fe2O3, F, U16, 0, 32 (WOODS)
        site("hematite", 16, 0, 32, StoneLayerBiomeGroup.WOODS),
        // L95: OREMATS.Garnierite, F, U16, 0, 32 (SHROOM)
        site("garnierite", 16, 0, 32, StoneLayerBiomeGroup.SHROOM),
        // L96: OREMATS.Pentlandite, F, U16, 0, 32 (SWAMP)
        site("pentlandite", 16, 0, 32, StoneLayerBiomeGroup.SWAMP),
        // L97: Coal, F, U16, 0, 32 (PLAINS, SHROOM)
        site("coal", 16, 0, 32, StoneLayerBiomeGroup.PLAINS, StoneLayerBiomeGroup.SHROOM)
    );

    /**
     * One directed interface-map entry of the legacy
     * {@code StoneLayer.MAP} ({@code topbottom(aTop, aBottom, ores)},
     * StoneLayer.java L147-155).
     */
    public record InterfaceEntry(
        MaterialId topMaterial,
        MaterialId bottomMaterial,
        List<StoneLayerOreSite> sites
    ) {
        public InterfaceEntry {
            java.util.Objects.requireNonNull(topMaterial, "topMaterial");
            java.util.Objects.requireNonNull(bottomMaterial, "bottomMaterial");
            sites = List.copyOf(sites);
        }
    }

    /**
     * The layer-interface conversion-ore entries whose both endpoints are
     * migrated rock layers (legacy L496-L571 subset; {@code bothsides}
     * contributes both directions, StoneLayer.java L144-146). Definition
     * order = legacy registration order (first-match-wins at lookup is
     * per-pair unique, but order is kept for auditability).
     */
    public static final List<InterfaceEntry> INTERFACE_ENTRIES = List.of(
        // L502 bothsides(Limestone, Basalt): Ilmenite U8 0-32; TiO2 U12 0-32
        interfaceEntry("limestone", "basalt",
            interfaceSite("ilmenite", 8, 0, 32),
            site("rutile", 12, 0, 32)),
        interfaceEntry("basalt", "limestone",
            interfaceSite("ilmenite", 8, 0, 32),
            site("rutile", 12, 0, 32)),
        // L555 bothsides(GraniteBlack, Marble): Lapis U8; Sodalite U16;
        // Lazurite U16; Pyrite U16, all 0-48
        interfaceEntry("granite_black", "marble",
            interfaceSite("lapis", 8, 0, 48),
            site("sodalite", 16, 0, 48),
            site("lazurite", 16, 0, 48),
            site("pyrite", 16, 0, 48)),
        interfaceEntry("marble", "granite_black",
            interfaceSite("lapis", 8, 0, 48),
            site("sodalite", 16, 0, 48),
            site("lazurite", 16, 0, 48),
            site("pyrite", 16, 0, 48)),
        // L561 topbottom(GraniteBlack, Basalt): Diamond U64 0-32;
        // DiamondPink U32 0-32 (JUNGLE); Graphite U8 0-32
        interfaceEntry("granite_black", "basalt",
            interfaceSite("diamond", 64, 0, 32),
            site("pink_diamond", 32, 0, 32, StoneLayerBiomeGroup.JUNGLE),
            site("graphite", 8, 0, 32)),
        // L566 bothsides(GraniteBlack, Granite): Zircon U24 0-32
        interfaceEntry("granite_black", "granite",
            interfaceSite("zircon", 24, 0, 32)),
        interfaceEntry("granite", "granite_black",
            interfaceSite("zircon", 24, 0, 32)),
        // L569 bothsides(GraniteBlack, GraniteRed): Zircon U24 0-32
        interfaceEntry("granite_black", "granite_red",
            interfaceSite("zircon", 24, 0, 32)),
        interfaceEntry("granite_red", "granite_black",
            interfaceSite("zircon", 24, 0, 32))
    );

    /**
     * Legacy {@code StoneLayer.get(top, bottom)} (StoneLayer.java L160-171):
     * the entry list for one directed pair, empty when the pair is absent.
     */
    public static List<StoneLayerOreSite> interfaceSites(MaterialId top, MaterialId bottom) {
        for (InterfaceEntry entry : INTERFACE_ENTRIES) {
            if (entry.topMaterial().equals(top) && entry.bottomMaterial().equals(bottom)) {
                return entry.sites();
            }
        }
        return List.of();
    }

    /**
     * Deepslate-table site: every migrated DEEPSLATE site passes
     * {@code aGenerateIndicators = F} explicitly (Loader_Worldgen.java
     * L62-L97).
     */
    private static StoneLayerOreSite site(
        String materialPath,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        StoneLayerBiomeGroup... biomes
    ) {
        return site(materialPath, chanceDivisor, legacyMinY, legacyMaxY, false, biomes);
    }

    /**
     * Interface-map site: the legacy 4/5-arg constructors delegate with
     * {@code aGenerateIndicators = T} (StoneLayerOres.java L50-52), which
     * only matters for the deferred indicator rocks — carried as data.
     */
    private static StoneLayerOreSite interfaceSite(
        String materialPath,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        StoneLayerBiomeGroup... biomes
    ) {
        return site(materialPath, chanceDivisor, legacyMinY, legacyMaxY, true, biomes);
    }

    private static StoneLayerOreSite site(
        String materialPath,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        boolean generateIndicators,
        StoneLayerBiomeGroup... biomes
    ) {
        return new StoneLayerOreSite(
            MaterialId.gt6Modern(materialPath),
            chanceDivisor,
            remapMin(legacyMinY),
            remapMax(legacyMaxY),
            Set.copyOf(java.util.Arrays.asList(biomes)),
            generateIndicators
        );
    }

    private static InterfaceEntry interfaceEntry(
        String topPath,
        String bottomPath,
        StoneLayerOreSite... sites
    ) {
        return new InterfaceEntry(
            MaterialId.gt6Modern(topPath),
            MaterialId.gt6Modern(bottomPath),
            List.of(sites)
        );
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.FluoriteMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 7 (D093) + task 9 (D096): the migrated Overworld slice of the
 * legacy stone-layer list ({@code Loader_Worldgen.java} L110-L475,
 * {@code StoneLayer.LAYERS.add}).
 *
 * <p>Order = a three-slice concatenation with per-family legacy order kept
 * inside each slice (the noise index mapping is order-semantic; absolute
 * list parity stays deferred to the complete list, D093/D096(a) - e.g.
 * basalt_hbm is legacy position 7 but sits after the 8 task-7 entries
 * here). Task 7 contributed the initial 8-family body slice (L231 Basalt,
 * L259 Andesite, L278 Marble, L297 Limestone, L342 GraniteBlack, L357
 * GraniteRed, L367's Granite fallback, L384 Diorite). The Granite remainder
 * audit corrects L367 to its actual sulfur semantic entry rather than
 * retaining a second plain-Granite row. Task 9 (D096) appends the
 * next auditable slice: 19 further entries of the same 8 already-registered
 * rock families - every legacy entry whose fallback host is a registered
 * family AND whose inline {@code StoneLayerOres} table survives in a clean
 * install (fix-round I-2: including L299, whose only site defers with its
 * unregistered Bone material - the entry still migrates for its frequency
 * share). Legacy mod-hosted entries fall back to the GT block when the
 * host mod is absent but keep their ore table, so their tables are
 * clean-install-live; sites whose ore material is not yet registered are
 * not carried (recorded in D096 as deferred sites). Selection rationale:
 * material-ready first - each entry below needs at most the five new
 * primaries registered by this batch's {@code StoneLayerOreMaterials}
 * extension.</p>
 *
 * <p>Because legacy frequency is entry share, appending entries changes the
 * modern slice's distribution toward legacy's within these families (41
 * entries now, legacy 123 - absolute parity stays deferred to the complete
 * list, D093). D118 adds the two runtime-ready mNoDeep entries after the
 * 27-entry D096 slice. The L270-L295 remainder then adds the six
 * current-main-ready clean-install Marble fallback shares: Talc L273 and the
 * five bare Marble optional-host entries L279-L283. Chalk L275-L276 and the
 * Dioptase L286 inline site remain material-deferred. The Diorite remainder restores the L385 Mineralogy-hosted entry as its own frequency share: when Mineralogy is absent, the legacy constructor falls back to the registered GT Diorite block. Other layer tails remain deferred.</p>
 * clean-install Basalt fallback shares from L232-L236 in exact legacy order.
 * Bare entries whose GT6 fallback host is unregistered are still deferred,
 * 27-entry D096 slice. The T127G Andesite remainder audit restores L260 as
 * its own clean-install fallback share; its optional PFAA host adapter stays
 * 27-entry D096 slice. The L297-L336 Limestone remainder then restores the
 * four material-ready clean-install fallback shares at L303-L306; the
 * deferred to the complete list, D093). The Granite remainder audit corrects
 * clean-install-ready fallback shares at L343 and L358. Other bare mod-host
 *
 * <p>Inline ore tables are verbatim: chance divisor (U/n), legacy Y band,
 * biome groups; the D092 remap {@code y' = y - 64} (bottom clamp -60) is
 * applied at construction exactly like the task 8 tables. The granite
 * sulfur/nitrate/lignite {@code setNoDeep()} entries (L367/L369/L371) place
 * their Granite host as the stratum while carrying a distinct material
 * identity. This slice activates only the runtime-material-ready sulfur and
 * lignite entries; KNO3 remains deferred because it is not registered. Their
 * legacy mNoDeep window substitution is owned by
 * {@link StoneLayerNoDeepSubstitution}.</p>
 */
public final class OverworldStoneLayers {
    private static final List<StoneLayerDefinition> LAYERS = appendBasalticRemainder(List.of(
        // --- task 7 (D093) first slice, legacy first-appearance order ---
        layer("basalt"),
        layer("andesite"),
        layer("marble"),
        layer("limestone"),
        // L342 PFAA strongStone host -> GraniteBlack fallback.
        layer("granite_black"),
        // L343 UB igneousStone 9 host -> GraniteBlack fallback. The optional
        // host binding stays Phase 13; its clean-install list share is live.
        entry("granite_black_igneous_9", "granite_black"),
        // L357 UB igneousStone 8 host -> GraniteRed fallback.
        layer("granite_red"),
        // L358 MIN granite host -> GraniteRed fallback. The optional host
        // binding stays Phase 13; its clean-install list share is live.
        entry("granite_red_min_granite", "granite_red"),
        // There is no plain Granite registration in the pinned source. The
        // old task-7 placeholder duplicated L367; granite_sulfur below is its
        // sole semantic/noDeep representation.
        layer("diorite"),
        // L385 Mineralogy diorite host -> Diorite fallback in a clean install.
        entry("diorite_mineralogy", "diorite"),
        // --- task 9 (D096) inline-ore slice, legacy list order ---
        // L237 Basalt (HBM tile.basalt_smooth host -> Basalt fallback):
        entry("basalt_hbm", "basalt",
            // L238 Asbestos U16 16-48 (explicit block target, clean
            // install -> material path, D095(a) precedent)
            site("asbestos", 16, 16, 48),
            // L239 FluoriteWhite U16 0-48 (canonical modern identity is
            // white_fluorite; material/runtime carriers are now registered)
            site(FluoriteMaterials.WHITE.id(), 16, 0, 48),
            // L240 S U8 0-32 (explicit block target -> material path)
            site("sulfur", 8, 0, 32)),
        // L242 Basalt (UB igneousStone 5+8 host -> Basalt fallback):
        entry("basalt_igneous_5", "basalt",
            // L243 Bastnasite U24 24-32
            site("bastnasite", 24, 24, 32),
            // L244 Monazite U32 24-32
            site("monazite", 32, 24, 32),
            // L245 MnO2 U8 16-48
            site("pyrolusite", 8, 16, 48)),
        // L247 Basalt own bare entry with ores:
        entry("basalt_primary", "basalt",
            // L248 Peridot U32 0-32
            site("peridot", 32, 0, 32),
            // L249 Uvarovite U32 8-40
            site("uvarovite", 32, 8, 40),
            // L250 Grossular U32 16-48
            site("grossular", 32, 16, 48),
            // L251 Chromite U8 32-64
            site("chromite", 8, 32, 64)),
        // L260 Andesite (PFAA strongStone 0 host -> Andesite fallback).
        // The optional PFAA host/cobble adapter remains deferred, but legacy
        // StoneLayer L85-L93 gives this registration its own clean-install
        // Andesite frequency share.
        entry(
            AndesiteStoneLayerRemainderCatalog.migratedThisBatch().modernLayerId(),
            AndesiteStoneLayerRemainderCatalog.migratedThisBatch().semanticMaterial()
        ),
        // L261 Andesite (UB igneousStone 3+8 host -> Andesite fallback):
        // L262 Bromargyrite U8 0-32: material not registered -> the only
        // site is deferred (D096); the entry still migrates for its
        // frequency share.
        entry("andesite_igneous_3", "andesite"),
        // L264 Andesite own bare entry with ores:
        entry("andesite_primary", "andesite",
            // L265 Au U12 0-32
            site("gold", 12, 0, 32),
            // L266 Au U8 33-64 MESA
            site("gold", 8, 33, 64, StoneLayerBiomeGroup.MESA)),
        // L284 Marble (UB metamorphicStone 2+8 host -> Marble fallback):
        entry("marble_ub", "marble",
            // L285 Cassiterite U16 20-80
            site("cassiterite", 16, 20, 80)),
            // L286 Dioptase U64 24-48 MOUNTAINS: material not registered
            // -> site deferred (D096).
        // L288 Marble own bare entry with ores:
        entry("marble_primary", "marble",
            // L289 Cassiterite U16 20-80
            site("cassiterite", 16, 20, 80),
            // L290 Stannite U16 38-82
            site("stannite", 16, 38, 82),
            // L291 Kesterite U16 38-82
            site("kesterite", 16, 38, 82),
            // L292 Sphalerite U8 10-30
            site("sphalerite", 8, 10, 30),
            // L293 Chalcopyrite U8 0-20
            site("chalcopyrite", 8, 0, 20),
            // L294 Pyrite U12 0-30
            site("pyrite", 12, 0, 30)),
        // L299 Limestone (UB sedimentaryStone 5+8 host -> Limestone
        // fallback) [fix-round I-2: initially missed by the task-9 slice;
        // controller ruling (a) migrates it for its frequency share].
        // Legacy material is MT.Dolomite (not registered) - the entry
        // carries the limestone family identity of its fallback block;
        // interface pairs keyed on Dolomite stay deferred with the
        // material batch. L300 Bone U8 30-60: material not registered ->
        // the only site is deferred (D096; andesite_igeous_3 precedent).
        entry("limestone_sedimentary_5", "limestone"),
        // L303-L306 Limestone optional-mod hosts. In a clean install each
        // invalid foreign block falls back to BlocksGT.Limestone; Limestone
        // and both modern host variants are already registered. Preserve the
        // four frequency shares in exact legacy order without inventing any
        // foreign-mod block identity.
        entry("limestone_pfaa_medium_0", "limestone"),
        entry("limestone_min", "limestone"),
        entry("limestone_eb_3", "limestone"),
        entry("limestone_bop_rocks", "limestone"),
        // L307 Limestone (CHSL limestone host -> Limestone fallback):
        entry("limestone_chsl", "limestone",
            // L308 NaCl U8 40-80 (dual-block target; clean install ->
            // material path, D095(a) precedent)
            site("salt", 8, 40, 80)),
        // L310 Limestone (UB sedimentaryStone 0+8 host -> Limestone
        // fallback):
        entry("limestone_sedimentary_0", "limestone",
            // L311 Stibnite U24 10-30
            site("stibnite", 24, 10, 30),
            // L312 Galena U8 30-120
            site("galena", 8, 30, 120),
            // L313 Pb U16 50-70
            site("lead", 16, 50, 70)),
        // L315 Limestone own bare entry with ores:
        entry("limestone_primary", "limestone",
            // L316 Pyrite U16 0-30
            site("pyrite", 16, 0, 30),
            // L317 Arsenopyrite U16 0-20
            site("arsenopyrite", 16, 0, 20),
            // L318 Galena U8 5-25
            site("galena", 8, 5, 25),
            // L319 Galena U8 80-120
            site("galena", 8, 80, 120),
            // L320 Wulfenite U32 30-45
            site("wulfenite", 32, 30, 45),
            // L321 Powellite U32 35-50
            site("powellite", 32, 35, 50),
            // L322 Molybdenite U128 30-50
            site("molybdenite", 128, 30, 50),
            // L323 Tetrahedrite U8 40-80
            site("tetrahedrite", 8, 40, 80),
            // L324 Cu U16 40-80
            site("copper", 16, 40, 80)),
        // L326 Limestone own bare entry with ores:
        entry("limestone_tungsten", "limestone",
            // L327 Scheelite U64 0-16
            site("scheelite", 64, 0, 16),
            // L328 Wolframite U64 0-16
            site("wolframite", 64, 0, 16),
            // L329 Ferberite U64 0-16
            site("ferberite", 64, 0, 16),
            // L330 Huebnerite U64 0-16
            site("huebnerite", 64, 0, 16),
            // L331 Tungstate U64 0-16
            site("tungstate", 64, 0, 16),
            // L332 YellowLimonite U8 16-48
            site("yellow_limonite", 8, 16, 48),
            // L333 BrownLimonite U8 32-64
            site("brown_limonite", 8, 32, 64),
            // L334 Malachite U12 16-64
            site("malachite", 12, 16, 64),
            // L335 Azurite U24 16-64
            site("azurite", 24, 16, 64)),
        // L344 GraniteBlack own bare entry with ores:
        entry("granite_black_primary", "granite_black",
            // L345 Cooperite U32 0-16
            site("cooperite", 32, 0, 16),
            // L346 Sperrylite U32 0-16
            site("sperrylite", 32, 0, 16),
            // L347 Ir U64 0-8
            site("iridium", 64, 0, 8),
            // L348 Emerald U64 24-48 MOUNTAINS
            site("emerald", 64, 24, 48, StoneLayerBiomeGroup.MOUNTAINS),
            // L349 Aquamarine U64 8-32 OCEAN_BEACH
            site("aquamarine", 64, 8, 32, StoneLayerBiomeGroup.OCEAN_BEACH),
            // L350 Morganite U64 24-48 JUNGLE
            site("morganite", 64, 24, 48, StoneLayerBiomeGroup.JUNGLE),
            // L351 Heliodor U64 24-48 DESERT
            site("heliodor", 64, 24, 48, StoneLayerBiomeGroup.DESERT),
            // L352 Goshenite U64 24-48 FROZEN
            site("goshenite", 64, 24, 48, StoneLayerBiomeGroup.FROZEN),
            // L353 Bixbite U64 24-48 SAVANNA
            site("bixbite", 64, 24, 48, StoneLayerBiomeGroup.SAVANNA),
            // L354 Maxixe U64 24-48 TAIGA
            site("maxixe", 64, 24, 48, StoneLayerBiomeGroup.TAIGA)),
        // L359 GraniteRed own bare entry with ores:
        entry("granite_red_primary", "granite_red",
            // L360 Pitchblende U32 0-18
            site("pitchblende", 32, 0, 18),
            // L361 Uraninite U32 0-16
            site("uraninite", 32, 0, 16),
            // L362 Tantalite U64 30-40 (MD.HBM gate is inverted in legacy:
            // the site exists exactly when HBM is NOT loaded)
            site("tantalite", 64, 30, 40),
            // L363 Columbite U64 30-40 (inverted HBM gate -> present)
            site("columbite", 64, 30, 40),
            // L364 Coltan U16 20-50 (inverted HBM gate -> present)
            site("coltan", 16, 20, 50)),
        // L367 Granite host, sulfur identity, explicit MIN sulfur_ore target;
        // setNoDeep. The target is intentionally not a stone-layer block.
        noDeepEntry("granite_sulfur", "sulfur", "granite"),
        // L369 KNO3 nitrate setNoDeep remains deferred: material not registered.
        // L371 Granite fallback host, Lignite identity, UB sedimentaryStone
        // host variant 4+8; setNoDeep. The fallback is Granite in a clean install.
        noDeepEntry("granite_lignite", "lignite", "granite"),
        // L373 Granite own bare entry with ores:
        entry("granite_topaz", "granite",
            // L374 BlueTopaz U64 8-32 OCEAN_BEACH
            site("blue_topaz", 64, 8, 32, StoneLayerBiomeGroup.OCEAN_BEACH),
            // L375 Topaz U64 24-48 FROZEN
            site("topaz", 64, 24, 48, StoneLayerBiomeGroup.FROZEN)),
        // L377 Granite own bare entry with ores:
        entry("granite_apatite", "granite",
            // L378 Apatite U8 32-64
            site("apatite", 8, 32, 64),
            // L379 PO4 U24 36-60
            site("phosphate", 24, 36, 60)),
            // L380 Phosphorite U24 40-56: material not registered ->
            // site deferred (D096).
            // L381 PhosphorusRed U24 44-52: material not registered ->
            // site deferred (D096).
        // L386 Diorite own bare entry (no ores):
        entry("diorite_primary", "diorite"),
        // L387 Diorite own bare entry with ores:
        entry("diorite_sapphire", "diorite",
            // L388 Sapphire U64 24-48 FROZEN
            site("sapphire", 64, 24, 48, StoneLayerBiomeGroup.FROZEN),
            // L389 GreenSapphire U64 24-48 JUNGLE
            site("green_sapphire", 64, 24, 48, StoneLayerBiomeGroup.JUNGLE),
            // L390 YellowSapphire U64 24-48 MOUNTAINS
            site("yellow_sapphire", 64, 24, 48, StoneLayerBiomeGroup.MOUNTAINS),
            // L391 OrangeSapphire U64 24-48 SAVANNA
            site("orange_sapphire", 64, 24, 48, StoneLayerBiomeGroup.SAVANNA),
            // L392 BlueSapphire U64 8-32 OCEAN_BEACH
            site("blue_sapphire", 64, 8, 32, StoneLayerBiomeGroup.OCEAN_BEACH),
            // L393 PurpleSapphire U64 24-48 TAIGA
            site("purple_sapphire", 64, 24, 48, StoneLayerBiomeGroup.TAIGA),
            // L394 Ruby U64 24-48 DESERT
            site("ruby", 64, 24, 48, StoneLayerBiomeGroup.DESERT)),
        // L396 Diorite own bare entry with ores:
        entry("diorite_nickel", "diorite",
            // L397 Garnierite U8 16-48
            site("garnierite", 8, 16, 48),
            // L398 Pentlandite U8 24-56
            site("pentlandite", 8, 24, 56),
            // L399 Cobaltite U8 32-64
            site("cobaltite", 8, 32, 64),
            // L400 Craponite U64 24-48 JUNGLE
            site("craponite", 64, 24, 48, StoneLayerBiomeGroup.JUNGLE),
            // L401 Amethyst U64 24-48 TAIGA
            site("amethyst", 64, 24, 48, StoneLayerBiomeGroup.TAIGA)),
            // L402 Alexandrite U64 24-48 JUNGLE (inverted HBM gate ->
            // clean-install present): material not registered -> site
            // deferred (D096).
        // --- T127G-SL-REM-CHALKY L270-L295 ready remainder ---
        // L273 Talc on the clean-install BlocksGT.Marble fallback. The
        // distinct semantic material is required by interface lookup; UB's
        // metamorphicStone/cobble host stays optional-compat scope.
        entry("marble_talc", "talc", "marble"),
        // L275-L276 Chalk entries: runtime material absent -> deferred.
        // L278 CHSL Marble is the first-slice "marble" entry above.
        // L279-L283 bare optional hosts collapse to BlocksGT.Marble in a
        // clean install and each retains one ordered-list frequency share.
        entry("marble_rc", "marble"),
        entry("marble_pr_exploration", "marble"),
        entry("marble_bp", "marble"),
        entry("marble_eb", "marble"),
        entry("marble_pfaa", "marble")
    ));

    private OverworldStoneLayers() {
    }

    /** The ordered layer list; index positions are the noise-index targets. */
    public static List<StoneLayerDefinition> layers() {
        return LAYERS;
    }

    private static List<StoneLayerDefinition> appendBasalticRemainder(
        List<StoneLayerDefinition> priorSlices
    ) {
        List<StoneLayerDefinition> layers = new ArrayList<>(priorSlices);
        layers.addAll(BasalticStoneLayerRemainderCatalog.readyLayerDefinitions());
        return List.copyOf(layers);
    }

    static StoneLayerDefinition layer(String materialPath) {
        return new StoneLayerDefinition(
            materialPath,
            MaterialId.gt6Modern(materialPath),
            NamespacedId.parse("gt6modern:" + materialPath),
            NamespacedId.parse("gt6modern:deepslate_" + materialPath)
        );
    }

    static StoneLayerDefinition entry(
        String layerId,
        String materialPath,
        StoneLayerOreSite... inlineSites
    ) {
        return entry(layerId, materialPath, materialPath, false, inlineSites);
    }

    static StoneLayerDefinition entry(
        String layerId,
        String materialPath,
        String hostMaterialPath,
        StoneLayerOreSite... inlineSites
    ) {
        return entry(layerId, materialPath, hostMaterialPath, false, inlineSites);
    }

    static StoneLayerDefinition noDeepEntry(
        String layerId,
        String materialPath,
        String hostMaterialPath
    ) {
        return entry(layerId, materialPath, hostMaterialPath, true);
    }

    private static StoneLayerDefinition entry(
        String layerId,
        String materialPath,
        String hostMaterialPath,
        boolean noDeep,
        StoneLayerOreSite... inlineSites
    ) {
        return new StoneLayerDefinition(
            layerId,
            MaterialId.gt6Modern(materialPath),
            NamespacedId.parse("gt6modern:" + hostMaterialPath),
            NamespacedId.parse("gt6modern:deepslate_" + hostMaterialPath),
            List.of(inlineSites),
            noDeep,
            true
        );
    }

    /** Legacy 4-arg inline-site constructor (generateIndicators = T). */
    private static StoneLayerOreSite site(
        String materialPath,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        StoneLayerBiomeGroup... biomes
    ) {
        return site(
            MaterialId.gt6Modern(materialPath),
            chanceDivisor,
            legacyMinY,
            legacyMaxY,
            biomes
        );
    }

    private static StoneLayerOreSite site(
        MaterialId material,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        StoneLayerBiomeGroup... biomes
    ) {
        return new StoneLayerOreSite(
            material,
            chanceDivisor,
            StoneLayerOreTables.remapMin(legacyMinY),
            StoneLayerOreTables.remapMax(legacyMaxY),
            Set.copyOf(java.util.Arrays.asList(biomes)),
            true
        );
    }

    static {
        Set<String> ids = new HashSet<>();
        for (StoneLayerDefinition definition : LAYERS) {
            if (!ids.add(definition.layerId())) {
                throw new IllegalStateException(
                    "Duplicate stone layer id: " + definition.layerId()
                );
            }
        }
    }
}

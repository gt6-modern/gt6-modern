// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;

import static org.gt6modern.neoforge.data.StarterMaterialTerms.englishMaterialName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.reviewedChineseMaterialName;
import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;

/**
 * B10 (#393 phase 1): machine variant names, legacy material symbol tables and machine family
 * names, split out of StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterMachineNameTranslations {
    private StarterMachineNameTranslations() {
    }

    /** Legacy {@code CS.VN} voltage-tier display codes (pinned CS.java L154). */
    static final String[] LEGACY_VOLTAGE_NAMES = {
        "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM",
        "UV", "PUV1", "PUV2", "PUV3", "PUV4", "PUV5", "XV", "XV"
    };

    /**
     * Legacy any-alias materials (pinned {@code gregapi/data/ANY.java}): symbol
     * groups without a T120 identity that still carry their own display name
     * ({@code Quartz = any("Quartz") ... setLocal("Quartz")}, L72/L131).
     */
    static final Map<String, String[]> LEGACY_ANY_ALIAS_NAMES = Map.of(
        "ANY.Quartz", new String[] {"Quartz", "石英"},
        "ANY.W", new String[] {"Tungsten", "钨"},
        "ANY.Steel", new String[] {"Steel", "钢"},
        "ANY.Wood", new String[] {"Wood", "木"},
        "ANY.Stone", new String[] {"Stone", "石"},
        "ANY.Iron", new String[] {"Iron", "铁"}
    );

    /**
     * P12-H05 S2: legacy {@code MT.}/{@code ANY.} material symbol -> modern material
     * path, resolved from the T120 identity catalog ({@code migration/generated/
     * material-catalog.json} {@code legacySymbol}/{@code modernId} pairs). Used to
     * replay machine names whose parameter material arrives as a legacy symbol.
     */
    static final Map<String, String> LEGACY_MACHINE_MATERIAL_SYMBOLS = Map.ofEntries(
        Map.entry("Ad", "adamantium"),
        Map.entry("Al", "aluminium"),
        Map.entry("Am", "americium"),
        Map.entry("Am_241", "americium_241"),
        Map.entry("AnnealedCopper", "annealed_copper"),
        Map.entry("ArsenicBronze", "arsenic_bronze"),
        Map.entry("ArsenicCopper", "arsenic_copper"),
        Map.entry("Au", "gold"),
        Map.entry("Be", "beryllium"),
        Map.entry("Bedrock_HSLA_Alloy", "bedrock_hsla_alloy"),
        Map.entry("Bi", "bismuth"),
        Map.entry("Black", "black"),
        Map.entry("BlackSteel", "black_steel"),
        Map.entry("BlueSteel", "blue_steel"),
        Map.entry("Blutonium", "blutonium"),
        Map.entry("Brass", "brass"),
        Map.entry("Brick", "clay_brick"),
        Map.entry("Bronze", "bronze"),
        Map.entry("Brown", "brown"),
        Map.entry("C", "carbon"),
        Map.entry("Cd_In_Ag_Alloy", "cd_in_ag_alloy"),
        Map.entry("Ceramic", "ceramic"),
        Map.entry("Co_60", "cobalt_60"),
        Map.entry("Cr", "chromium"),
        Map.entry("Cyanite", "cyanite"),
        Map.entry("DarkIron", "dark_iron"),
        Map.entry("Desh", "desh"),
        Map.entry("DeshAlloy", "workers_alloy"),
        Map.entry("Draconium", "draconium"),
        Map.entry("DraconiumAwakened", "draconium_awakened"),
        Map.entry("Dreamwood", "dreamwood"),
        Map.entry("DuraniumAlloy", "duranium"),
        Map.entry("Efrine", "efrine"),
        Map.entry("Electrum", "electrum"),
        Map.entry("Enderium", "enderium"),
        Map.entry("EnderiumBase", "enderium_base"),
        Map.entry("ElvenElementium", "elven_elementium"),
        Map.entry("EnergiumCyan", "energium_cyan"),
        Map.entry("EnergiumRed", "energium_red"),
        Map.entry("FierySteel", "fiery_steel"),
        Map.entry("GaiaSpirit", "gaia_spirit"),
        Map.entry("Graphene", "graphene"),
        Map.entry("Graphite", "graphite"),
        Map.entry("Greatwood", "greatwood"),
        Map.entry("Green", "green"),
        Map.entry("HSLA", "hsla_steel"),
        Map.entry("Infinity", "infinity"),
        Map.entry("Invar", "invar"),
        Map.entry("Ir", "iridium"),
        Map.entry("Iritanium", "titanium_iridium"),
        Map.entry("Iron", "iron"),
        Map.entry("IronWood", "ironwood"),
        Map.entry("Ke", "trinium"),
        Map.entry("Knightmetal", "knightmetal"),
        Map.entry("Leather", "leather"),
        Map.entry("Li", "lithium"),
        Map.entry("Livingwood", "livingwood"),
        Map.entry("Ludicrite", "ludicrite"),
        Map.entry("Lumium", "lumium"),
        Map.entry("Magnalium", "magnalium"),
        Map.entry("Manasteel", "manasteel"),
        Map.entry("MeteoricIron", "meteoric_iron"),
        Map.entry("MeteoricSteel", "meteoric_steel"),
        Map.entry("Mo", "molybdenum"),
        Map.entry("Nb", "niobium"),
        Map.entry("NetherBrick", "nether_brick"),
        Map.entry("Netherite", "netherite"),
        Map.entry("Nichrome", "nichrome"),
        Map.entry("NiobiumTitanium", "niobium_titanium"),
        Map.entry("Nq", "naquadah"),
        Map.entry("Nq_522", "naquadria"),
        Map.entry("Nq_528", "naquadah_enriched"),
        Map.entry("Octine", "octine"),
        Map.entry("Orange", "orange"),
        Map.entry("Os", "osmium_elemental"),
        Map.entry("Osmiridium", "osmiridium"),
        Map.entry("Pb", "lead"),
        Map.entry("Pd", "palladium"),
        Map.entry("Plastic", "plastic"),
        Map.entry("Porcelain", "porcelain"),
        Map.entry("Pt", "platinum"),
        Map.entry("Pu", "plutonium"),
        Map.entry("Pu_239", "plutonium_239"),
        Map.entry("Pu_241", "plutonium_241"),
        Map.entry("Pu_243", "plutonium_243"),
        Map.entry("Purple", "purple"),
        Map.entry("Quartz", "undefined"),
        Map.entry("Red", "red"),
        Map.entry("RedAlloy", "red_alloy"),
        Map.entry("RedSteel", "red_steel"),
        Map.entry("STONES.Basalt", "basalt"),
        Map.entry("STONES.Betweenstone", "betweenstone"),
        Map.entry("STONES.Blackstone", "blackstone"),
        Map.entry("STONES.GraniteBlack", "granite_black"),
        Map.entry("STONES.GraniteRed", "granite_red"),
        Map.entry("STONES.Holystone", "holystone"),
        Map.entry("STONES.Livingrock", "livingrock"),
        Map.entry("STONES.Umber", "umber"),
        Map.entry("Shimmerwood", "shimmerwood"),
        Map.entry("SiC", "carborundum"),
        Map.entry("Signalum", "signalum"),
        Map.entry("Silverwood", "silverwood"),
        Map.entry("Skyroot", "skyroot"),
        Map.entry("Sn", "tin"),
        Map.entry("StainlessSteel", "stainless_steel"),
        Map.entry("Steel", "steel"),
        Map.entry("SteelGalvanized", "steel_galvanized"),
        Map.entry("Steeleaf", "steeleaf"),
        Map.entry("Stone", "stone"),
        Map.entry("Syrmorite", "syrmorite"),
        Map.entry("T", "tritium"),
        Map.entry("Ta", "tantalum"),
        Map.entry("Ta4HfC5", "tantalum_hafnium_carbide"),
        Map.entry("Terrasteel", "terrasteel"),
        Map.entry("Th", "thorium"),
        Map.entry("Thaumium", "thaumium"),
        Map.entry("Ti", "titanium"),
        Map.entry("TinAlloy", "tin_alloy"),
        Map.entry("TitaniumGold", "titanium_gold"),
        Map.entry("Trinaquadalloy", "trinaquadalloy"),
        Map.entry("Trinitanium", "trinitanium"),
        Map.entry("TungstenAlloy", "hsla_tungsten_alloy"),
        Map.entry("TungstenCarbide", "tungsten_carbide"),
        Map.entry("TungstenSteel", "tungstensteel"),
        Map.entry("U_233", "uranium_233"),
        Map.entry("U_235", "uranium_235"),
        Map.entry("U_238", "uranium"),
        Map.entry("Ultimet", "ultimet"),
        Map.entry("V", "vanadium"),
        Map.entry("VanadiumSteel", "vanadium_steel"),
        Map.entry("VoidMetal", "void_metal"),
        Map.entry("W", "tungsten"),
        Map.entry("WOODS.Rainbowood", "rainbowood"),
        Map.entry("Wax", "wax"),
        Map.entry("WaxAmnesic", "wax_amnesic"),
        Map.entry("WaxBee", "wax_bee"),
        Map.entry("WaxMagic", "wax_magic"),
        Map.entry("WaxParaffin", "wax_paraffin"),
        Map.entry("WaxPlant", "wax_plant"),
        Map.entry("WaxRefractory", "wax_refractory"),
        Map.entry("WaxSoulful", "wax_soulful"),
        Map.entry("Weedwood", "weedwood"),
        Map.entry("White", "white"),
        Map.entry("Wood", "wood"),
        Map.entry("WoodTreated", "wood_treated"),
        Map.entry("Yellorium", "yellorium"),
        Map.entry("Yellow", "yellow"),
        Map.entry("Zr", "zirconium")
    );

    /**
     * Pinned {@code MT.java} tier arrays ({@code DATA.Heat_T}, L-theory order,
     * 0-based). Resolves parameterized machines whose expression indexes one of
     * the legacy tier groups while the display name splices {@code aMat}.
     */
    static final Map<String, String[]> MT_DATA_TIER_MATERIALS = Map.of(
        "Heat_T", new String[] {
            "ANY.Stone", "ANY.Steel", "Invar", "Ti", "TungstenCarbide",
            "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W",
            "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W"},
        "Kinetic_T", new String[] {
            "ANY.Wood", "Bronze", "ANY.Steel", "Ti", "TungstenSteel", "Ir",
            "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os"},
        "Electric_T", new String[] {
            "TinAlloy", "SteelGalvanized", "Al", "StainlessSteel", "Cr", "Ti",
            "Ir", "Os", "Trinitanium", "Trinaquadalloy", "Neutronium",
            "Neutronium", "Neutronium", "Neutronium", "Neutronium", "Neutronium"},
        "Flux_T", new String[] {
            "Sn", "Pb", "Invar", "Electrum", "EnderiumBase", "Enderium",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide"}
    );

    /**
     * Catalog rows whose expression was flattened by T127E datagen but whose
     * pinned {@code Loader_MultiTileEntities} definition assigns {@code aMat =
     * ANY.Quartz} right before the {@code aRegistry.add} call (smelting-crucible
     * stone-family special cases; keyed by catalog id path).
     */
    static final Map<String, String> LEGACY_MACHINE_MATERIAL_OVERRIDES = Map.of(
        "machine/tool_machine/1018", "ANY.Quartz",
        "machine/tool_machine/1718", "ANY.Quartz",
        "machine/tool_machine/1068", "ANY.Quartz",
        "machine/tool_machine/1768", "ANY.Quartz",
        "machine/placeable/1868", "ANY.Quartz"
    );

    /**
     * Machine ids whose pinned definition parametrizes {@code aMat} through an
     * unresolved caller loop ({@code metalset(...)} products outside the migrated
     * Chest/Locker/Safe/furniture families and the scaffold loops). The generated catalog row
     * carries no material identity, so a per-variant name is unreplayable and
     * the entry keeps the family + legacy-id placeholder from getName().
     */
    static final java.util.Set<String> UNTRACKED_MATERIAL_MACHINE_IDS = java.util.Set.of(
        "machine/storage_item/7500184",
        "machine/placeable/8400192",
        "machine/tool_machine/5000181",
        "machine/tool_machine/5500182"
    );

    /**
     * Translation key of one catalog machine variant, resolved by MachineBlockItem.
     *
     * <p>Path separators stay dot-normalized so the key spelling published by the
     * P12-H05-S2 baseline {@code a8ed51b55}
     * ({@code machine.gt6modern.variant.machine.energy_converter.1512}) keeps resolving;
     * only the legacy id suffix changes between variants.
     */
    public static String machineVariantTranslationKey(MachineCatalogEntry entry) {
        return "machine.gt6modern.variant." + entry.id().path().replace('/', '.');
    }

    /**
     * Data-driven variant-key decision shared by datagen and item naming: false for the
     * special-case entries that keep a bootstrap or family placeholder name.
     *
     * <p>Deliberately independent of the loaded language table. A dedicated server or a
     * receiver without the mod's resources must select the same key, so translation and
     * fallback stay with the receiving client.
     */
    public static boolean hasMachineVariantKey(MachineCatalogEntry entry) {
        return !isSpecialCasedMachineName(entry);
    }

    /** Emits one reviewed name per replayable catalog machine variant. */
    static void addMachineVariantTranslations(
        Map<String, String> translations, String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!hasMachineVariantKey(entry)) {
                continue;
            }
            translations.put(
                machineVariantTranslationKey(entry),
                replayParameterizedMachineName(entry, chinese)
            );
        }
    }

    /** Material symbol carried inside one legacy name token, or null for {@code aMat}. */
    static String materialSymbolFromToken(String token) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
            .compile("((?:MT|ANY)\\.[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*)\\s*\\.getLocal")
            .matcher(token);
        return matcher.find() ? matcher.group(1) : null;
    }

    static String legacySymbolToPath(String symbol) {
        String path = LEGACY_MACHINE_MATERIAL_SYMBOLS.get(symbol);
        if (path == null && symbol.indexOf('.') >= 0) {
            path = LEGACY_MACHINE_MATERIAL_SYMBOLS.get(
                symbol.substring(symbol.lastIndexOf('.') + 1)
            );
        }
        if (path == null) {
            throw new IllegalStateException(
                "Unresolved legacy machine material symbol: " + symbol
            );
        }
        return path;
    }

    /**
     * Resolves the material a machine name splices at {@code getLocal()}/
     * {@code mNameLocal}. Resolution order: the symbol embedded in the name token
     * itself (Steam Turbine rows), the per-entry T127E override, the row's modern
     * material id, the pinned {@code MT.DATA} tier array indexed by the row
     * expression, and finally the row expression symbol. Fail-closed.
     */
    static String[] resolveMachineMaterialNames(
        String tokenSymbol, MachineCatalogEntry entry
    ) {
        if (tokenSymbol != null && LEGACY_ANY_ALIAS_NAMES.containsKey(tokenSymbol)) {
            return LEGACY_ANY_ALIAS_NAMES.get(tokenSymbol);
        }
        String path = null;
        if (tokenSymbol != null) {
            path = legacySymbolToPath(tokenSymbol);
        } else {
            String override = LEGACY_MACHINE_MATERIAL_OVERRIDES.get(entry.id().path());
            if (override != null) {
                path = LEGACY_ANY_ALIAS_NAMES.containsKey(override)
                    ? null : legacySymbolToPath(override);
                if (path == null) {
                    return LEGACY_ANY_ALIAS_NAMES.get(override);
                }
            }
            if (path == null && !entry.materialId().isEmpty()) {
                path = entry.materialId().substring(entry.materialId().indexOf(':') + 1);
            }
            if (path == null && entry.materialExpression().startsWith("MT.DATA.")) {
                java.util.regex.Matcher tier = java.util.regex.Pattern
                    .compile("MT\\.DATA\\.(\\w+)\\[(\\d+)\\]")
                    .matcher(entry.materialExpression());
                if (!tier.matches()) {
                    throw new IllegalStateException(
                        "Parameterized machine template cannot be replayed: "
                            + entry.materialExpression() + " (" + entry.id() + ")"
                    );
                }
                String[] tiers = MT_DATA_TIER_MATERIALS.get(tier.group(1));
                if (tiers == null) {
                    throw new IllegalStateException(
                        "Unknown legacy MT.DATA tier array: " + tier.group(1)
                            + " (" + entry.id() + ")"
                    );
                }
                int index = Integer.parseInt(tier.group(2));
                if (index < 0 || index >= tiers.length) {
                    throw new IllegalStateException(
                        "Legacy MT.DATA index out of range: " + entry.materialExpression()
                            + " (" + entry.id() + ")"
                    );
                }
                String symbol = tiers[index];
                if (LEGACY_ANY_ALIAS_NAMES.containsKey(symbol)) {
                    return LEGACY_ANY_ALIAS_NAMES.get(symbol);
                }
                path = legacySymbolToPath(symbol);
            }
            if (path == null && entry.materialExpression().startsWith("ANY.")) {
                String[] alias = LEGACY_ANY_ALIAS_NAMES.get(entry.materialExpression());
                if (alias != null) {
                    return alias;
                }
                path = legacySymbolToPath(
                    entry.materialExpression().substring("ANY.".length())
                );
            }
            if (path == null && entry.materialExpression().startsWith("MT.")) {
                path = legacySymbolToPath(
                    entry.materialExpression().substring("MT.".length())
                );
            }
        }
        if (path == null) {
            throw new IllegalStateException(
                "Machine name references a material without a resolved material id: "
                    + entry.id() + " -> " + entry.localisedName()
            );
        }
        return new String[] {
            machineMaterialDisplayName(path),
            reviewedChineseMaterialName(path)
        };
    }

    /** Legacy {@code getLocal()} display name; reviewed aliases win over T120 identity. */
    static String machineMaterialDisplayName(String materialPath) {
        String local = MACHINE_MATERIAL_LOCAL_NAMES.get(materialPath);
        return local != null ? local : englishMaterialName(materialPath);
    }

    static String replayParameterizedMachineName(MachineCatalogEntry entry, boolean chinese) {
        var nativeWood = org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry);
        if (nativeWood.isPresent()) {
            var wood = nativeWood.orElseThrow();
            String name = switch (wood) {
                case RUBBERWOOD -> chinese ? "橡胶木" : "Rubberwood";
                case MAPLE -> chinese ? "枫木" : "Maple";
                case WILLOW -> chinese ? "柳木" : "Willow";
                case BLUE_MAHOE -> chinese ? "蓝槿木" : "Blue Mahoe";
                case HAZEL -> chinese ? "榛木" : "Hazel";
                case CINNAMON -> chinese ? "桂皮木" : "Cinnamon";
                case COCONUT -> chinese ? "椰木" : "Coconut";
                case RAINBOWOOD -> chinese ? "虹木" : "Rainbowood";
                case COMPRESSED_WOOD -> chinese ? "压缩木" : "Compressed Wood";
                case WOOD -> chinese ? "木制" : "Wood";
                case TREATED -> chinese ? "处理木" : "Treated";
                case CRATE -> chinese ? "板条箱木" : "Crate-Wood";
                case DEAD -> chinese ? "枯木" : "Dead";
                case ROTTEN -> chinese ? "腐朽木" : "Rotten";
                case MOSSY -> chinese ? "生苔木" : "Mossy";
                case FROZEN -> chinese ? "冻结木" : "Frozen";
                case BLUE_SPRUCE -> chinese ? "蓝云杉木" : "Blue Spruce";
            };
            return name + (wood.bookshelf(entry) ? (chinese ? "书架" : " Bookshelf") : (chinese ? "瓶架" : " Bottle Crate"));
        }
        var bookshelf = org.gt6modern.core.machine.BookshelfVariant.forEntry(entry);
        if (bookshelf.isPresent()) {
            return switch (bookshelf.get()) {
                case OAK -> chinese ? "橡木书架" : "Oak Bookshelf";
                case SPRUCE -> chinese ? "云杉木书架" : "Spruce Bookshelf";
                case BIRCH -> chinese ? "白桦木书架" : "Birch Bookshelf";
                case JUNGLE -> chinese ? "丛林木书架" : "Jungle Bookshelf";
                case ACACIA -> chinese ? "金合欢木书架" : "Acacia Bookshelf";
                case DARK_OAK -> chinese ? "深色橡木书架" : "Dark Oak Bookshelf";
            };
        }
        var bottleWood = org.gt6modern.core.machine.BottleCrateState.variant(entry);
        if (bottleWood.isPresent()) {
            int index = bottleWood.get().index();
            String[] en = {"Oak", "Spruce", "Birch", "Jungle", "Acacia", "Dark Oak"};
            String[] zh = {"橡木", "云杉木", "白桦木", "丛林木", "金合欢木", "深色橡木"};
            return chinese ? zh[index] + "瓶架" : en[index] + " Bottle Crate";
        }
        StringBuilder english = new StringBuilder();
        StringBuilder simplified = new StringBuilder();
        java.util.regex.Matcher voltage = java.util.regex.Pattern.compile("VN\\[(\\d+)\\]").matcher("");
        for (String rawToken : entry.localisedName().split("\\+")) {
            String token = rawToken.trim();
            if (voltage.reset(token).matches()) {
                int index = Integer.parseInt(voltage.group(1));
                if (index < 0 || index >= LEGACY_VOLTAGE_NAMES.length) {
                    throw new IllegalStateException(
                        "Unknown legacy voltage index in machine name: " + token
                            + " (" + entry.id() + ")"
                    );
                }
                String code = LEGACY_VOLTAGE_NAMES[index];
                english.append(code);
                simplified.append(code);
            } else if (token.contains("getLocal()") || token.contains("mNameLocal")) {
                String[] names = resolveMachineMaterialNames(
                    materialSymbolFromToken(token), entry
                );
                english.append(names[0]);
                simplified.append(names[1]);
            } else {
                String literal = token.replace("\"", "");
                english.append(literal);
                simplified.append(chinese ? chineseMachineNamePiece(literal, entry) : literal);
            }
        }
        return chinese ? simplified.toString() : english.toString();
    }

    /**
     * Strict zh lookup for one replayed literal: first the expression-fragment
     * pieces, then the reviewed full-name catalog (literal-only machine rows).
     * Every replayed literal must have a reviewed entry; datagen fails closed.
     */
    static String chineseMachineNamePiece(
        String literal, MachineCatalogEntry entry
    ) {
        String piece = ZH_CN_MACHINE_NAME_PIECES.get(literal);
        if (piece == null) {
            piece = ZH_CN_MACHINE_VARIANT_NAMES.get(literal);
        }
        if (piece == null) {
            throw new IllegalStateException(
                "Missing zh_cn machine name piece review entry: \"" + literal
                    + "\" (" + entry.id() + ")"
            );
        }
        return piece;
    }

    /**
     * Legacy {@code OreDictMaterial.getLocal()} display names for every material
     * referenced by machine names, from the pinned MT.java {@code setLocal} calls
     * and factory display names (migration/generated/material-catalog.json).
     * Distinct from {@code englishMaterialName} wherever legacy setLocal diverges
     * from the ore-dictionary identity (e.g. "Red Granite" vs "GraniteRed").
     */
    static final Map<String, String> MACHINE_MATERIAL_LOCAL_NAMES = Map.ofEntries(
        Map.entry("adamantium", "Adamantium"),
        Map.entry("aluminium", "Aluminium"),
        Map.entry("arsenic_bronze", "Arsenic Bronze"),
        Map.entry("arsenic_copper", "Arsenic Copper"),
        Map.entry("basalt", "Basalt"),
        Map.entry("bedrock_hsla_alloy", "Bedrock-HSLA-Alloy"),
        Map.entry("betweenstone", "Betweenstone"),
        Map.entry("bismuth", "Bismuth"),
        Map.entry("black", "Black"),
        Map.entry("black_steel", "Black Steel"),
        Map.entry("blackstone", "Blackstone"),
        Map.entry("blue_steel", "Blue Steel"),
        Map.entry("brass", "Brass"),
        Map.entry("bronze", "Bronze"),
        Map.entry("carbon", "Carbon"),
        Map.entry("ceramic", "Ceramic"),
        Map.entry("chromium", "Chromium"),
        Map.entry("compat/neutronium", "Neutronium"),
        Map.entry("dark_iron", "Dark Iron"),
        Map.entry("desh", "Desh"),
        Map.entry("draconium", "Draconium"),
        Map.entry("draconium_awakened", "Awakened Draconium"),
        Map.entry("duranium", "Duranium Alloy"),
        Map.entry("efrine", "Efrine"),
        Map.entry("elven_elementium", "Elementium"),
        Map.entry("electrum", "Electrum"),
        Map.entry("enderium", "Enderium"),
        Map.entry("enderium_base", "Enderium Base"),
        Map.entry("fiery_steel", "Fiery Steel"),
        Map.entry("gaia_spirit", "Gaia Spirit"),
        Map.entry("gold", "Gold"),
        Map.entry("granite_black", "Black Granite"),
        Map.entry("granite_red", "Red Granite"),
        Map.entry("holystone", "Holystone"),
        Map.entry("hsla_steel", "HSLA-Steel"),
        Map.entry("hsla_tungsten_alloy", "Tungsten Alloy"),
        Map.entry("infinity", "Infinity"),
        Map.entry("invar", "Invar"),
        Map.entry("iridium", "Iridium"),
        Map.entry("ironwood", "Ironwood"),
        Map.entry("knightmetal", "Knightmetal"),
        Map.entry("lead", "Lead"),
        Map.entry("livingrock", "Livingrock"),
        Map.entry("lumium", "Lumium"),
        Map.entry("manasteel", "Manasteel"),
        Map.entry("meteoric_iron", "Meteoric Iron"),
        Map.entry("meteoric_steel", "Meteoric Steel"),
        Map.entry("molybdenum", "Molybdenum"),
        Map.entry("nether_brick", "Nether Brick"),
        Map.entry("netherite", "Netherite"),
        Map.entry("niobium", "Niobium"),
        Map.entry("niobium_titanium", "Niobium Titanium"),
        Map.entry("octine", "Octine"),
        Map.entry("osmium_elemental", "Osmium"),
        Map.entry("palladium", "Palladium"),
        Map.entry("plastic", "Plastic"),
        Map.entry("red_alloy", "Red Alloy"),
        Map.entry("red_steel", "Red Steel"),
        Map.entry("signalum", "Signalum"),
        Map.entry("stainless_steel", "Stainless Steel"),
        Map.entry("steel", "Steel"),
        Map.entry("steel_galvanized", "Galvanized Steel"),
        Map.entry("stone", "Stone"),
        Map.entry("syrmorite", "Syrmorite"),
        Map.entry("tantalum", "Tantalum"),
        Map.entry("tantalum_hafnium_carbide", "Tantalum Hafnium Carbide"),
        Map.entry("terrasteel", "Terrasteel"),
        Map.entry("thaumium", "Thaumium"),
        Map.entry("tin", "Tin"),
        Map.entry("tin_alloy", "Tin Alloy"),
        Map.entry("titanium", "Titanium"),
        Map.entry("titanium_gold", "Titanium-Gold"),
        Map.entry("titanium_iridium", "Iritanium"),
        Map.entry("trinaquadalloy", "Trinaquadalloy"),
        Map.entry("trinitanium", "Trinitanium"),
        Map.entry("trinium", "Trinium"),
        Map.entry("tungsten", "Tungsten"),
        Map.entry("tungsten_carbide", "Tungsten Carbide"),
        Map.entry("tungstensteel", "Tungstensteel"),
        Map.entry("ultimet", "Ultimet"),
        Map.entry("umber", "Umberstone"),
        Map.entry("vanadium", "Vanadium"),
        Map.entry("vanadium_steel", "Vanadiumsteel"),
        Map.entry("void_metal", "Void Metal"),
        Map.entry("wax", "Wax"),
        Map.entry("wax_amnesic", "Amnesic Wax"),
        Map.entry("wax_bee", "Bees Wax"),
        Map.entry("wax_magic", "Magic Wax"),
        Map.entry("wax_paraffin", "Paraffin Wax"),
        Map.entry("wax_plant", "Plant Wax"),
        Map.entry("wax_refractory", "Refractory Wax"),
        Map.entry("wax_soulful", "Soulful Wax"),
        Map.entry("workers_alloy", "Workers Alloy"),
        Map.entry("wood", "Wood")
    );

    static String machineMaterialEnglishName(String materialPath) {
        String local = MACHINE_MATERIAL_LOCAL_NAMES.get(materialPath);
        if (local == null) {
            throw new IllegalArgumentException(
                "Missing legacy local name for machine material: " + materialPath
            );
        }
        return local;
    }

    /**
     * Entries that resolve a dedicated bootstrap key in getName() instead of a
     * variant key (the dedicated solid-bronze burning box and bronze boiler and
     * the four legacy tree-product machines), the four legacy loop templates
     * whose name parameter is an unresolved tier index ({@code MT.DATA.Electric_T[i]}
     * with a literal {@code i} or {@code VN[i]}), and the unrolled chest and
     * crafting-table loops whose row carries no material identity at all
     * (see UNTRACKED_MATERIAL_MACHINE_IDS). Keyed by catalog id path; the legacyId
     * column of the catalog records the legacy render id, not the registry id.
     */
    static boolean isSpecialCasedMachineName(MachineCatalogEntry entry) {
        String path = entry.id().path();
        if (path.equals("machine/burning_box_generator/1102")
                || path.equals("machine/boiler_tank/1202")
                || path.equals("machine/placeable/32736")
                || path.equals("machine/placeable/32760")
                || path.equals("machine/placeable/32761")
                || path.equals("machine/placeable/32762")) {
            return true;
        }
        if (path.equals("machine/battery_box/10080939")
                || path.equals("machine/battery_box/10090940")
                || path.equals("machine/crystal_charger/101301015")
                || path.equals("machine/crystal_charger/101401016")) {
            return true;
        }
        return UNTRACKED_MATERIAL_MACHINE_IDS.contains(path);
    }

    static String chineseMachineVariantName(String english) {
        String chinese = ZH_CN_MACHINE_VARIANT_NAMES.get(english);
        if (chinese == null) {
            throw new IllegalStateException(
                "Missing zh_cn machine variant name review entry: " + english
            );
        }
        return chinese;
    }

    /**
     * P12-H05 S2: reviewed Simplified Chinese pieces for replaying legacy machine
     * name concatenations. Keys are the exact literal fragments of the legacy
     * {@code Loader_MultiTileEntities} display-name expressions (quote marks and
     * code-alignment padding removed, inner spacing preserved); the material and
     * voltage tokens splice between them. Every piece is fail-closed in datagen.
     */
    static final Map<String, String> ZH_CN_MACHINE_NAME_PIECES = Map.ofEntries(
        Map.entry(" Chest", "箱子"),
        Map.entry(" Hopper", "漏斗"),
        Map.entry(" Queue Hopper", "队列漏斗"),
        Map.entry(" reinforced wooden Chest", "强化木箱"),
        Map.entry("Locker (", "装备柜（"),
        Map.entry("Bookshelf (", "书架（"),
        Map.entry("Bottlecrate (", "瓶架（"),
        // B04 Loader_MultiTileEntities L134: source Mechanical + material + Safe.
        Map.entry("Mechanical ", "机械"),
        Map.entry("Key Locked ", "钥匙锁"),
        Map.entry(" Safe", "保险箱"),
        Map.entry(" Anvil", "砧"),
        Map.entry(" Axle", "轴"),
        Map.entry(" Cable", "线缆"),
        Map.entry(" Gearbox", "齿轮箱"),
        Map.entry(" Rotation Engine", "旋转引擎"),
        Map.entry(" Transformer Gearbox", "变压器齿轮箱"),
        Map.entry(" Wire", "线"),
        Map.entry(" Wirelamp", "丝灯"),
        Map.entry("-", "-"),
        Map.entry(")", "）"),
        // Heads: "<machine> (" opens the material parenthesizer.
        Map.entry("Alkaline Battery (", "碱性电池（"),
        Map.entry("Autocrafter (", "自动合成机（"),
        Map.entry("Automatic Hammer (", "自动锤（"),
        Map.entry("Automatic Igniter (", "自动点火器（"),
        Map.entry("Basin (", "盆（"),
        Map.entry("1", "1"),
        Map.entry("2", "2"),
        Map.entry("3", "3"),
        Map.entry("4", "4"),
        Map.entry("5", "5"),
        Map.entry("6", "6"),
        Map.entry("7", "7"),
        Map.entry("8", "8"),
        Map.entry("9", "9"),
        Map.entry("Battery Box (", "电池箱（"),
        Map.entry("Crystal Charger (T", "水晶充电器（T"),
        Map.entry("Large Battery Box (", "大型电池箱（"),
        Map.entry("Large Crystal Charger (T", "大型水晶充电器（T"),
        Map.entry("Boxinator (", "装箱机（"),
        Map.entry("Buildcraft Assembly Laser (", "BuildCraft 组装激光器（"),
        Map.entry("Bumblelyzer (", "蜂类分析仪（"),
        Map.entry("Burner Mixer (", "燃烧混合机（"),
        Map.entry("Burning Box (Gas, ", "燃气燃烧箱（"),
        Map.entry("Burning Box (Liquid, ", "液体燃烧箱（"),
        Map.entry("Burning Box (Solid, ", "固体燃烧箱（"),
        Map.entry("Buzzsaw (", "电锯（"),
        Map.entry("Canning Machine (", "装罐机（"),
        Map.entry("Capsule-Cell-Container (", "胶囊电池容器（"),
        Map.entry("Catalytic Cracker (", "催化裂化机（"),
        Map.entry("Centrifuge (", "离心机（"),
        Map.entry("Cluster Mill (", "多辊轧机（"),
        Map.entry("Compressor (", "压缩机（"),
        Map.entry("Crucible Crossing (", "十字坩埚架（"),
        Map.entry("Crucible Faucet (", "坩埚龙头（"),
        Map.entry("Crusher (", "破碎机（"),
        Map.entry("Crystallisation Crucible (", "结晶坩埚（"),
        Map.entry("Dense Burning Box (Gas, ", "致密燃气燃烧箱（"),
        Map.entry("Dense Burning Box (Liquid, ", "致密液体燃烧箱（"),
        Map.entry("Dense Burning Box (Solid, ", "致密固体燃烧箱（"),
        Map.entry("Dense Fluidized Bed Burning Box (", "致密流化床燃烧箱（"),
        Map.entry("Dense Heat Exchanger (", "致密热交换机（"),
        Map.entry("Diesel Engine (", "柴油机（"),
        Map.entry("Distillery (", "蒸馏机（"),
        Map.entry("Dryer (", "干燥机（"),
        Map.entry("Electric CO2 Laser (", "电动 CO2 激光器（"),
        Map.entry("Electric Dynamo (", "电动发电机（"),
        Map.entry("Electric Engine (", "电动引擎（"),
        Map.entry("Electric Heater (", "电热器（"),
        Map.entry("Electric Loom (", "电动织机（"),
        Map.entry("Electric Mixer (", "电动搅拌机（"),
        Map.entry("Electric Motor (", "电动机（"),
        Map.entry("Electric Sifter (", "电动筛选机（"),
        Map.entry("Electrolyzer (", "电解机（"),
        Map.entry("Electromagnet (", "电磁铁（"),
        Map.entry("Extruder (", "挤出机（"),
        Map.entry("Fluidized Bed Burning Box (", "流化床燃烧箱（"),
        Map.entry("Flux Dynamo (", "通量发电机（"),
        Map.entry("Flux Engine (", "通量引擎（"),
        Map.entry("Flux Heater (", "通量加热器（"),
        Map.entry("Flux Laser (", "通量激光器（"),
        Map.entry("Flux Magnet (", "通量磁体（"),
        Map.entry("Flux Motor (", "通量电动机（"),
        Map.entry("Heat Exchanger (", "热交换机（"),
        Map.entry("Injector (", "注入机（"),
        Map.entry("Laminator (", "层压机（"),
        Map.entry("Laser Absorber (", "激光吸收器（"),
        Map.entry("Lathe (", "车床（"),
        Map.entry("Lead-Acid Battery (", "铅酸电池（"),
        Map.entry("Lightning Processor (", "闪电处理器（"),
        Map.entry("Lithium-Cobalt Battery (", "锂钴电池（"),
        Map.entry("Lithium-Manganese Battery (", "锂锰电池（"),
        Map.entry("Compartment Drawer (", "分区抽屉（"),
        Map.entry("Mass Storage (", "海量存储（"),
        Map.entry("Logistics Mass Storage (", "物流海量存储（"),
        Map.entry("Long Distance Transformer Endpoint (", "远距离变压器端点（"),
        Map.entry("Loom (", "织机（"),
        Map.entry("Low Heat Extruder (", "低温挤出机（"),
        Map.entry("Magnetic Separator (", "磁选机（"),
        Map.entry("Mixer (", "搅拌机（"),
        Map.entry("Mold (", "模具（"),
        Map.entry("Nanoscale Fabricator (", "纳米制造机（"),
        Map.entry("Nickel-Cadmium Battery (", "镍镉电池（"),
        Map.entry("Oven (", "烤炉（"),
        Map.entry("Plantalyzer (", "植物分析仪（"),
        Map.entry("Polarizer (", "极化机（"),
        Map.entry("Press (", "压机（"),
        Map.entry("Pressure Washer (", "高压清洗机（"),
        Map.entry("Printer (", "打印机（"),
        Map.entry("Roasting Oven (", "焙烧炉（"),
        Map.entry("Roll Bender (", "辊弯机（"),
        Map.entry("Roll Former (", "辊压成型机（"),
        Map.entry("Rolling Mill (", "轧机（"),
        Map.entry("Rotational Pump (", "旋转泵（"),
        Map.entry("Sanding Machine (", "打磨机（"),
        Map.entry("Scanner (Visuals, ", "扫描仪（视觉，"),
        Map.entry("Shredder (", "撕碎机（"),
        Map.entry("Sifter (", "筛选机（"),
        Map.entry("Slicer (", "切片机（"),
        Map.entry("Sluice (", "洗矿槽（"),
        Map.entry("Smelter (", "冶炼炉（"),
        Map.entry("Smelting Crucible (", "熔炼坩埚（"),
        Map.entry("Squeezer (", "挤压机（"),
        Map.entry("Steam Boiler Tank (", "蒸汽锅炉罐（"),
        Map.entry("Steam Cracker (", "蒸汽裂化机（"),
        Map.entry("Steam Engine (", "蒸汽引擎（"),
        Map.entry("Steam Turbine (", "汽轮机（"),
        Map.entry("Strong Steam Boiler Tank (", "强力蒸汽锅炉罐（"),
        Map.entry("Strong Steam Engine (", "强力蒸汽引擎（"),
        Map.entry("Thermoelectric Cooler (", "温差冷却器（"),
        Map.entry("Thermofluxic Cooler (", "热通量冷却器（"),
        Map.entry("Transformer (", "变压器（"),
        Map.entry("Unboxinator (", "拆箱机（"),
        Map.entry("Wiremill (", "拉丝机（"),
        // Prefixes that carry the material before a trailing noun piece.
        Map.entry("Custom ", "定制"),
        Map.entry("Huge ", "巨型"),
        Map.entry("Large ", "大型"),
        Map.entry("Medium ", "中型"),
        Map.entry("Small ", "小型")
    );

    /**
     * Reviewed zh_cn machine display names keyed by the exact legacy English catalog
     * name. Material terms reuse the reviewed {@code ZH_CN_MATERIAL_NAMES} vocabulary.
     */
    static final Map<String, String> ZH_CN_MACHINE_VARIANT_NAMES = Map.<String, String>ofEntries(
        // Walls and dense walls.
        Map.entry("Wood Wall", "木墙"),
        Map.entry("Bronze Wall", "青铜墙"),
        Map.entry("Lead Wall", "铅墙"),
        Map.entry("Steel Wall", "钢墙"),
        Map.entry("Stainless Steel Wall", "不锈钢墙"),
        Map.entry("Galvanized Steel Wall", "镀锌钢墙"),
        Map.entry("Titanium Wall", "钛墙"),
        Map.entry("Tungsten Wall", "钨墙"),
        Map.entry("Tungstensteel Wall", "钨钢墙"),
        Map.entry("Invar Wall", "因瓦合金墙"),
        Map.entry("Adamantium Wall", "亚德曼金属墙"),
        Map.entry("Tantalum Hafnium Carbide Wall", "钽铪碳化物墙"),
        Map.entry("Dense Bronze Wall", "致密青铜墙"),
        Map.entry("Dense Lead Wall", "致密铅墙"),
        Map.entry("Dense Steel Wall", "致密钢墙"),
        Map.entry("Dense Stainless Steel Wall", "致密不锈钢墙"),
        Map.entry("Dense Galvanized Steel Wall", "致密镀锌钢墙"),
        Map.entry("Dense Titanium Wall", "致密钛墙"),
        Map.entry("Dense Tungsten Wall", "致密钨墙"),
        Map.entry("Dense Tungstensteel Wall", "致密钨钢墙"),
        Map.entry("Dense Invar Wall", "致密因瓦合金墙"),
        Map.entry("Dense Adamantium Wall", "致密亚德曼金属墙"),
        Map.entry("Dense Tantalum Hafnium Carbide Wall", "致密钽铪碳化物墙"),
        // Drums.
        Map.entry("Bronze Drum", "青铜鼓"),
        Map.entry("Stainless Steel Drum", "不锈钢鼓"),
        Map.entry("Invar Drum", "因瓦合金鼓"),
        Map.entry("Titanium Drum", "钛鼓"),
        Map.entry("Tungsten Drum", "钨鼓"),
        Map.entry("Tungstensteel Drum", "钨钢鼓"),
        Map.entry("Tungsten Alloy Drum", "HSLA钨合金鼓"),
        Map.entry("Adamantium Drum", "亚德曼金属鼓"),
        Map.entry("Thaumium Drum", "神秘锭鼓"),
        Map.entry("Manasteel Drum", "魔钢鼓"),
        Map.entry("Voidmetal Drum", "虚空金属鼓"),
        Map.entry("Draconium Drum", "龙锭鼓"),
        Map.entry("Awakened Draconium Drum", "觉醒龙锭鼓"),
        Map.entry("Infinity Drum", "无限鼓"),
        Map.entry("Gaia Drum", "盖亚鼓"),
        Map.entry("Desh Drum", "德什鼓"),
        Map.entry("Efrine Drum", "艾弗林鼓"),
        Map.entry("Syrmorite Drum", "瑟莫矿鼓"),
        // Tank main valves.
        Map.entry("Wood Tank Main Valve", "木制储罐主阀"),
        Map.entry("Small Invar Tank Main Valve", "小型因瓦合金储罐主阀"),
        Map.entry("Small Stainless Steel Tank Main Valve", "小型不锈钢储罐主阀"),
        Map.entry("Small Titanium Tank Main Valve", "小型钛储罐主阀"),
        Map.entry("Small Tungsten Tank Main Valve", "小型钨储罐主阀"),
        Map.entry("Small Tungstensteel Tank Main Valve", "小型钨钢储罐主阀"),
        Map.entry("Small Adamantium Tank Main Valve", "小型亚德曼金属储罐主阀"),
        Map.entry("Large Invar Tank Main Valve", "大型因瓦合金储罐主阀"),
        Map.entry("Large Stainless Steel Tank Main Valve", "大型不锈钢储罐主阀"),
        Map.entry("Large Titanium Tank Main Valve", "大型钛储罐主阀"),
        Map.entry("Large Tungsten Tank Main Valve", "大型钨储罐主阀"),
        Map.entry("Large Tungstensteel Tank Main Valve", "大型钨钢储罐主阀"),
        Map.entry("Large Adamantium Tank Main Valve", "大型亚德曼金属储罐主阀"),
        Map.entry("Small Dense Invar Tank Main Valve", "小型致密因瓦合金储罐主阀"),
        Map.entry("Small Dense Stainless Steel Tank Main Valve", "小型致密不锈钢储罐主阀"),
        Map.entry("Small Dense Titanium Tank Main Valve", "小型致密钛储罐主阀"),
        Map.entry("Small Dense Tungsten Tank Main Valve", "小型致密钨储罐主阀"),
        Map.entry("Small Dense Tungstensteel Tank Main Valve", "小型致密钨钢储罐主阀"),
        Map.entry("Small Dense Adamantium Tank Main Valve", "小型致密亚德曼金属储罐主阀"),
        Map.entry("Large Dense Invar Tank Main Valve", "大型致密因瓦合金储罐主阀"),
        Map.entry("Large Dense Stainless Steel Tank Main Valve", "大型致密不锈钢储罐主阀"),
        Map.entry("Large Dense Titanium Tank Main Valve", "大型致密钛储罐主阀"),
        Map.entry("Large Dense Tungsten Tank Main Valve", "大型致密钨储罐主阀"),
        Map.entry("Large Dense Tungstensteel Tank Main Valve", "大型致密钨钢储罐主阀"),
        Map.entry("Large Dense Adamantium Tank Main Valve", "大型致密亚德曼金属储罐主阀"),
        // Boilers, dynamos and turbine housings.
        Map.entry("Invar Boiler Main Barometer", "因瓦合金锅炉主气压计"),
        Map.entry("Stainless Steel Boiler Main Barometer", "不锈钢锅炉主气压计"),
        Map.entry("Titanium Boiler Main Barometer", "钛锅炉主气压计"),
        Map.entry("Tungstensteel Boiler Main Barometer", "钨钢锅炉主气压计"),
        Map.entry("Adamantium Boiler Main Barometer", "亚德曼金属锅炉主气压计"),
        Map.entry("Stainless Steel Dynamo Main Housing", "不锈钢发电机主机壳"),
        Map.entry("Titanium Dynamo Main Housing", "钛发电机主机壳"),
        Map.entry("Tungstensteel Dynamo Main Housing", "钨钢发电机主机壳"),
        Map.entry("Adamantium Dynamo Main Housing", "亚德曼金属发电机主机壳"),
        Map.entry("Graphene Gas Turbine Main Housing", "石墨烯燃气轮机主机壳"),
        Map.entry("Magnalium Gas Turbine Main Housing", "铝镁合金燃气轮机主机壳"),
        Map.entry("Trinitanium Gas Turbine Main Housing", "特里尼坦燃气轮机主机壳"),
        Map.entry("Vibramantium Gas Turbine Main Housing", "振德曼金属燃气轮机主机壳"),
        Map.entry("Graphene Steam Turbine Main Housing", "石墨烯汽轮机主机壳"),
        Map.entry("Magnalium Steam Turbine Main Housing", "铝镁合金汽轮机主机壳"),
        Map.entry("Trinitanium Steam Turbine Main Housing", "特里尼坦汽轮机主机壳"),
        Map.entry("Vibramantium Steam Turbine Main Housing", "振德曼金属汽轮机主机壳"),
        // Nozzles, funnels, taps, measuring pots, gas cylinders.
        Map.entry("Adamantium Nozzle", "亚德曼金属喷嘴"),
        Map.entry("Stainless Nozzle", "不锈钢喷嘴"),
        Map.entry("Steel Nozzle", "钢喷嘴"),
        Map.entry("Tungsten Nozzle", "钨喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Nozzle", "钽铪碳化物喷嘴"),
        Map.entry("Plastic Nozzle", "塑料喷嘴"),
        Map.entry("Adamantium Cap Nozzle", "亚德曼金属顶盖喷嘴"),
        Map.entry("Stainless Cap Nozzle", "不锈钢顶盖喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Cap Nozzle", "钽铪碳化物顶盖喷嘴"),
        Map.entry("Plastic Cap Nozzle", "塑料顶盖喷嘴"),
        Map.entry("Ceramic Funnel", "陶瓷漏斗"),
        Map.entry("Plastic Funnel", "塑料漏斗"),
        Map.entry("Adamantium Funnel", "亚德曼金属漏斗"),
        Map.entry("Stainless Funnel", "不锈钢漏斗"),
        Map.entry("Tungsten Funnel", "钨漏斗"),
        Map.entry("Tantalum Hafnium Carbide Funnel", "钽铪碳化物漏斗"),
        Map.entry("Ceramic Tap", "陶瓷龙头"),
        Map.entry("Plastic Tap", "塑料龙头"),
        Map.entry("Stainless Tap", "不锈钢龙头"),
        Map.entry("Adamantium Tap", "亚德曼金属龙头"),
        Map.entry("Tungsten Tap", "钨龙头"),
        Map.entry("Tantalum Hafnium Carbide Tap", "钽铪碳化物龙头"),
        Map.entry("Ceramic Measuring Pot", "陶瓷量杯"),
        Map.entry("Stainless Measuring Pot", "不锈钢量杯"),
        Map.entry("Tungsten Measuring Pot", "钨量杯"),
        Map.entry("Tantalum Hafnium Carbide Measuring Pot", "钽铪碳化物量杯"),
        Map.entry("Steel Barometer Gas Cylinder", "钢气压计气瓶"),
        Map.entry("Stainless Barometer Gas Cylinder", "不锈钢气压计气瓶"),
        Map.entry("Tungsten Barometer Gas Cylinder", "钨气压计气瓶"),
        Map.entry("Tantalum Hafnium Carbide Barometer Gas Cylinder", "钽铪碳化物气压计气瓶"),
        // Reactor rods.
        Map.entry("Empty Reactor Rod", "空反应堆棒"),
        Map.entry("Neutron Moderator Rod", "中子慢化棒"),
        Map.entry("Neutron Reflector Rod", "中子反射棒"),
        Map.entry("Neutron Absorber Rod", "中子吸收棒"),
        Map.entry("Lithium Breeder Rod", "锂增殖棒"),
        Map.entry("Tritium Enriched Rod", "氚浓缩棒"),
        Map.entry("Thorium-232 Fuel Rod", "钍-232 燃料棒"),
        Map.entry("Thorium-232 Breeder Rod", "钍-232 增殖棒"),
        Map.entry("Uranium-233 Fuel Rod", "铀-233 燃料棒"),
        Map.entry("Uranium-233 Enriched Rod", "铀-233 浓缩棒"),
        Map.entry("Uranium-235 Fuel Rod", "铀-235 燃料棒"),
        Map.entry("Uranium-238 Fuel Rod", "铀-238 燃料棒"),
        Map.entry("Uranium-238 Breeder Rod", "铀-238 增殖棒"),
        Map.entry("Plutonium-239 Fuel Rod", "钚-239 燃料棒"),
        Map.entry("Plutonium-239 Enriched Rod", "钚-239 浓缩棒"),
        Map.entry("Plutonium-241 Fuel Rod", "钚-241 燃料棒"),
        Map.entry("Plutonium-243 Fuel Rod", "钚-243 燃料棒"),
        Map.entry("Plutonium-244 Fuel Rod", "钚-244 燃料棒"),
        Map.entry("Americium-241 Fuel Rod", "镅-241 燃料棒"),
        Map.entry("Americium-245 Fuel Rod", "镅-245 燃料棒"),
        Map.entry("Depleted Thorium-232 Fuel Rod", "乏钍-232 燃料棒"),
        Map.entry("Depleted Uranium-233 Fuel Rod", "乏铀-233 燃料棒"),
        Map.entry("Depleted Uranium-235 Fuel Rod", "乏铀-235 燃料棒"),
        Map.entry("Depleted Uranium-238 Fuel Rod", "乏铀-238 燃料棒"),
        Map.entry("Depleted Plutonium-239 Fuel Rod", "乏钚-239 燃料棒"),
        Map.entry("Depleted Plutonium-241 Fuel Rod", "乏钚-241 燃料棒"),
        Map.entry("Depleted Plutonium-243 Fuel Rod", "乏钚-243 燃料棒"),
        Map.entry("Depleted Plutonium-244 Fuel Rod", "乏钚-244 燃料棒"),
        Map.entry("Depleted Americium-241 Fuel Rod", "乏镅-241 燃料棒"),
        Map.entry("Depleted Americium-245 Fuel Rod", "乏镅-245 燃料棒"),
        Map.entry("Yellorium Fuel Rod", "黄铀燃料棒"),
        Map.entry("Depleted Yellorium Fuel Rod", "乏黄铀燃料棒"),
        Map.entry("Blutonium Fuel Rod", "蓝钚燃料棒"),
        Map.entry("Depleted Blutonium Fuel Rod", "乏蓝钚燃料棒"),
        Map.entry("Cyanite Fuel Rod", "青晶石燃料棒"),
        Map.entry("Depleted Cyanite Fuel Rod", "乏青晶石燃料棒"),
        Map.entry("Ludicrite Fuel Rod", "卢迪矿燃料棒"),
        Map.entry("Depleted Ludicrite Fuel Rod", "乏卢迪矿燃料棒"),
        Map.entry("Naquadah Breeder Rod", "那夸达增殖棒"),
        Map.entry("Enriched Naquadah Fuel Rod", "浓缩那夸达燃料棒"),
        Map.entry("Depleted Enriched Naquadah Fuel Rod", "乏浓缩那夸达燃料棒"),
        Map.entry("Enriched Naquadah Enriched Rod", "浓缩那夸达浓缩棒"),
        Map.entry("Naquadria Fuel Rod", "那夸德里亚燃料棒"),
        Map.entry("Depleted Naquadria Fuel Rod", "乏那夸德里亚燃料棒"),
        // Tiered machines.
        Map.entry("Freezer (T1)", "冷冻机 (T1)"),
        Map.entry("Freezer (T2)", "冷冻机 (T2)"),
        Map.entry("Freezer (T3)", "冷冻机 (T3)"),
        Map.entry("Freezer (T4)", "冷冻机 (T4)"),
        Map.entry("Freezer (T5)", "冷冻机 (T5)"),
        Map.entry("Cryo Mixer (T1)", "低温混合机 (T1)"),
        Map.entry("Cryo Mixer (T2)", "低温混合机 (T2)"),
        Map.entry("Cryo Mixer (T3)", "低温混合机 (T3)"),
        Map.entry("Cryo Mixer (T4)", "低温混合机 (T4)"),
        Map.entry("Cryo Mixer (T5)", "低温混合机 (T5)"),
        Map.entry("Laser Engraver (T1)", "激光雕刻机 (T1)"),
        Map.entry("Laser Engraver (T2)", "激光雕刻机 (T2)"),
        Map.entry("Laser Engraver (T3)", "激光雕刻机 (T3)"),
        Map.entry("Laser Engraver (T4)", "激光雕刻机 (T4)"),
        Map.entry("Laser Engraver (T5)", "激光雕刻机 (T5)"),
        Map.entry("Laser Welder (T1)", "激光焊接机 (T1)"),
        Map.entry("Laser Welder (T2)", "激光焊接机 (T2)"),
        Map.entry("Laser Welder (T3)", "激光焊接机 (T3)"),
        Map.entry("Laser Welder (T4)", "激光焊接机 (T4)"),
        Map.entry("Laser Welder (T5)", "激光焊接机 (T5)"),
        Map.entry("Matter Fabricator (T1)", "物质制造机 (T1)"),
        Map.entry("Matter Fabricator (T2)", "物质制造机 (T2)"),
        Map.entry("Matter Fabricator (T3)", "物质制造机 (T3)"),
        Map.entry("Matter Fabricator (T4)", "物质制造机 (T4)"),
        Map.entry("Matter Fabricator (T5)", "物质制造机 (T5)"),
        Map.entry("Matter Replicator (T1)", "物质复制机 (T1)"),
        Map.entry("Matter Replicator (T2)", "物质复制机 (T2)"),
        Map.entry("Matter Replicator (T3)", "物质复制机 (T3)"),
        Map.entry("Matter Replicator (T4)", "物质复制机 (T4)"),
        Map.entry("Matter Replicator (T5)", "物质复制机 (T5)"),
        Map.entry("Quantum Energizer (T1)", "量子充能器 (T1)"),
        Map.entry("Quantum Energizer (T2)", "量子充能器 (T2)"),
        Map.entry("Quantum Energizer (T3)", "量子充能器 (T3)"),
        Map.entry("Quantum Energizer (T4)", "量子充能器 (T4)"),
        Map.entry("Quantum Energizer (T5)", "量子充能器 (T5)"),
        Map.entry("Molecular Scanner (T3)", "分子扫描仪 (T3)"),
        // Energium crystals and power cells.
        Map.entry("Red Energium Crystal (T0)", "红色能量水晶 (T0)"),
        Map.entry("Red Energium Crystal (T1)", "红色能量水晶 (T1)"),
        Map.entry("Red Energium Crystal (T2)", "红色能量水晶 (T2)"),
        Map.entry("Red Energium Crystal (T3)", "红色能量水晶 (T3)"),
        Map.entry("Red Energium Crystal (T4)", "红色能量水晶 (T4)"),
        Map.entry("Red Energium Crystal (T5)", "红色能量水晶 (T5)"),
        Map.entry("Cyan Energium Crystal (T0)", "青色能量水晶 (T0)"),
        Map.entry("Cyan Energium Crystal (T1)", "青色能量水晶 (T1)"),
        Map.entry("Cyan Energium Crystal (T2)", "青色能量水晶 (T2)"),
        Map.entry("Cyan Energium Crystal (T3)", "青色能量水晶 (T3)"),
        Map.entry("Cyan Energium Crystal (T4)", "青色能量水晶 (T4)"),
        Map.entry("Cyan Energium Crystal (T5)", "青色能量水晶 (T5)"),
        Map.entry("Power Cell (Empty)", "电力电池（空）"),
        Map.entry("Power Cell (Hydrogen)", "电力电池（氢）"),
        Map.entry("Aneutronic Fusion Power Cell (Empty)", "无中子聚变电力电池（空）"),
        Map.entry("Aneutronic Fusion Power Cell (Helium-3)", "无中子聚变电力电池（氦-3）"),
        Map.entry("Zero-Point-Module (ZPM)", "零点模块（ZPM）"),
        Map.entry("ZPM Decharger (Electric)", "ZPM 放电器（电力）"),
        Map.entry("ZPM Decharger (Quantum)", "ZPM 放电器（量子）"),
        Map.entry("Von da Graagg Generator", "冯·达·格拉格发电机"),
        // Large multiblocks.
        Map.entry("Large Crusher", "大型破碎机"),
        Map.entry("Large Shredder", "大型撕碎机"),
        Map.entry("Large Squeezer", "大型挤压机"),
        Map.entry("Large Sluice", "大型洗矿槽"),
        Map.entry("Large Autoclave", "大型高压釜"),
        Map.entry("Large Bathing Vat", "大型浴槽"),
        Map.entry("Large Batch Mixer", "大型间歇混合机"),
        Map.entry("Large Coagulator Array", "大型凝聚器阵列"),
        Map.entry("Large Centrifuge", "大型离心机"),
        Map.entry("Large Fermenter", "大型发酵机"),
        Map.entry("Large Heat Exchanger", "大型热交换机"),
        Map.entry("Large Electrolyzer", "大型电解机"),
        Map.entry("Large Electric Oven", "大型电烤箱"),
        Map.entry("Large Matter Fabricator", "大型物质制造机"),
        Map.entry("Large Copper Coil", "大型铜线圈"),
        Map.entry("Large Iridium Coil", "大型铱线圈"),
        Map.entry("Large Nichrome Coil", "大型镍铬合金线圈"),
        Map.entry("Large Niobium-Titanium Coil", "大型铌钛合金线圈"),
        Map.entry("Large Osmium Coil", "大型元素锇线圈"),
        Map.entry("Large Carborundum Coil", "大型金刚砂线圈"),
        Map.entry("Large Steel Crucible", "大型钢坩埚"),
        Map.entry("Large Invar Crucible", "大型因瓦合金坩埚"),
        Map.entry("Large Stainless Steel Crucible", "大型不锈钢坩埚"),
        Map.entry("Large Titanium Crucible", "大型钛坩埚"),
        Map.entry("Large Tungsten Crucible", "大型钨坩埚"),
        Map.entry("Large Tungstensteel Crucible", "大型钨钢坩埚"),
        Map.entry("Large Adamantium Crucible", "大型亚德曼金属坩埚"),
        Map.entry("Large Tantalum Hafnium Carbide Crucible", "大型钽铪碳化物坩埚"),
        Map.entry("Implosion Compressor", "内爆压缩机"),
        Map.entry("Fusion Reactor", "聚变反应堆"),
        Map.entry("Nuclear Reactor Core (1x1)", "核反应堆堆芯（1×1）"),
        Map.entry("Nuclear Reactor Core (2x2)", "核反应堆堆芯（2×2）"),
        Map.entry("Distillation Tower", "蒸馏塔"),
        Map.entry("Distillation Tower Part", "蒸馏塔部件"),
        Map.entry("Cryo Distillation Tower", "低温蒸馏塔"),
        Map.entry("Lightning Rod", "避雷针"),
        Map.entry("Lightning Rod Electric Output", "避雷针电力输出"),
        // Barrels.
        Map.entry("Wooden Barrel", "木桶"),
        Map.entry("Wooden Barrel (Cheap)", "简陋木桶"),
        Map.entry("Wooden Item Barrel", "木制物品桶"),
        Map.entry("Wooden Item Barrel (Cheap)", "简陋木制物品桶"),
        Map.entry("Greatwood Barrel", "伟木桶"),
        Map.entry("Greatwood Item Barrel", "伟木物品桶"),
        Map.entry("Silverwood Barrel", "银叶木桶"),
        Map.entry("Silverwood Item Barrel", "银叶木物品桶"),
        Map.entry("Livingwood Barrel", "活木桶"),
        Map.entry("Livingwood Item Barrel", "活木物品桶"),
        Map.entry("Dreamwood Barrel", "梦境木桶"),
        Map.entry("Dreamwood Item Barrel", "梦境木物品桶"),
        Map.entry("Ironwood Barrel", "铁木桶"),
        Map.entry("Ironwood Item Barrel", "铁木物品桶"),
        Map.entry("Shimmerwood Barrel", "微光木桶"),
        Map.entry("Shimmerwood Item Barrel", "微光木物品桶"),
        Map.entry("Weedwood Barrel", "杂草木桶"),
        Map.entry("Weedwood Item Barrel", "杂草木物品桶"),
        Map.entry("Skyroot Barrel", "天根木桶"),
        Map.entry("Skyroot Item Barrel", "天根木物品桶"),
        Map.entry("Rainbowood Barrel", "虹木桶"),
        // Bathing, kitchen and workshop machines.
        Map.entry("Autoclave", "高压釜"),
        Map.entry("Bath", "浴槽"),
        Map.entry("Bathing Pot", "浴锅"),
        Map.entry("Bathing Pot Table", "浴锅台"),
        Map.entry("Wooden Bathing Pot", "木制浴锅"),
        Map.entry("Wooden Bathing Pot Table", "木制浴锅台"),
        Map.entry("Coke Oven", "焦炉"),
        Map.entry("Fire Bricks", "耐火砖"),
        Map.entry("Brick Burning Box (Solid)", "砖砌固体燃烧箱"),
        Map.entry("Juicer", "榨汁机"),
        Map.entry("Fermenter", "发酵机"),
        Map.entry("Melter", "熔化炉"),
        Map.entry("Grindstone", "磨石"),
        Map.entry("Mortar", "研钵"),
        Map.entry("Sifting Table", "筛选台"),
        Map.entry("Coagulator", "凝聚器"),
        Map.entry("Generifier", "泛化器"),
        Map.entry("Ceramic Jug", "陶瓷壶"),
        Map.entry("Porcelain Cup", "瓷杯"),
        Map.entry("Ceramic Bowl", "陶瓷碗"),
        Map.entry("Ceramic Bowl Table", "陶瓷碗台"),
        Map.entry("Thermos Can", "保温罐"),
        // Filters and logistics.
        Map.entry("Filter (Items)", "过滤器（物品）"),
        Map.entry("Filter (Fluids)", "过滤器（流体）"),
        Map.entry("Filter (Items & Fluids)", "过滤器（物品与流体）"),
        Map.entry("Filter (Ore-Dictionary Prefixes)", "过滤器（矿辞前缀）"),
        Map.entry("Logistics Core", "物流核心"),
        Map.entry("Logistics Tank", "物流储罐"),
        Map.entry("Logistics Wire", "物流线缆"),
        Map.entry("Inventory Bridge", "物品栏桥"),
        Map.entry("Inventory Extender", "物品栏扩展器"),
        Map.entry("Tank Bridge", "储罐桥"),
        Map.entry("Tank Extender", "储罐扩展器"),
        Map.entry("Inventory and Tank Bridge", "物品栏与储罐桥"),
        Map.entry("Inventory and Tank Extender", "物品栏与储罐扩展器"),
        Map.entry("Universal Bridge", "通用桥"),
        Map.entry("Universal Extender", "通用扩展器"),
        Map.entry("HDD Switch", "HDD 开关"),
        Map.entry("USB Switch", "USB 开关"),
        Map.entry("Storage Inserter", "存储插入器"),
        Map.entry("Ender Garbage Bin", "末影垃圾桶"),
        Map.entry("Ender Garbage Dump", "末影垃圾场"),
        // Wooden transmission family.
        Map.entry("Hand Crank", "手摇曲柄"),
        Map.entry("Huge Wooden Axle", "巨型木轴"),
        Map.entry("Large Wooden Axle", "大型木轴"),
        Map.entry("Medium Wooden Axle", "中型木轴"),
        Map.entry("Small Wooden Axle", "小型木轴"),
        Map.entry("Wooden Rotation Engine", "木制旋转引擎"),
        Map.entry("Wooden Transformer Gearbox", "木制变压器齿轮箱"),
        Map.entry("Custom Wooden Gearbox", "定制木制齿轮箱"),
        // World content and placeables.
        Map.entry("Fluid Spring", "流体泉"),
        Map.entry("Berry Bush", "浆果丛"),
        Map.entry("Universal Plant Pot", "通用花盆"),
        Map.entry("Tapped Maple", "已开孔枫树"),
        Map.entry("Tapped Rainbowood", "已开孔虹木"),
        Map.entry("Bumble Hive", "大黄蜂巢"),
        Map.entry("Bumbliary", "大黄蜂蜂屋"),
        Map.entry("Advanced Bumbliary", "高级大黄蜂蜂屋"),
        // Miniature portals.
        Map.entry("Miniature Aether Portal", "微型天境传送门"),
        Map.entry("Miniature Alfheim Portal", "微型阿尔夫海姆传送门"),
        Map.entry("Miniature Aqua Cavern Dimension Portal", "微型水之洞窟维度传送门"),
        Map.entry("Miniature Atum Portal", "微型阿图姆传送门"),
        Map.entry("Miniature Betweenlands Portal", "微型隙间之地传送门"),
        Map.entry("Miniature Candy Portal", "微型糖果传送门"),
        Map.entry("Miniature Caveland Dimension Portal", "微型洞穴大陆维度传送门"),
        Map.entry("Miniature Cavenia Dimension Portal", "微型卡维尼亚维度传送门"),
        Map.entry("Miniature Cavern Dimension Portal", "微型洞窟维度传送门"),
        Map.entry("Miniature Caveworld Dimension Portal", "微型洞穴世界维度传送门"),
        Map.entry("Miniature Deep Dark Portal", "微型深暗之域传送门"),
        Map.entry("Miniature End Portal", "微型末地传送门"),
        Map.entry("Miniature Enviromine Portal", "微型环境矿穴传送门"),
        Map.entry("Miniature Erebus Portal", "微型冥府传送门"),
        Map.entry("Miniature Last Millenium Portal", "微型最后的千年传送门"),
        Map.entry("Miniature Mining Dimension Portal", "微型采矿维度传送门"),
        Map.entry("Miniature Nether Portal", "微型下界传送门"),
        Map.entry("Miniature Tropics Portal", "微型热带传送门"),
        Map.entry("Miniature Twilight Portal", "微型暮色传送门"),
        // Sensors.
        Map.entry("Progress Sensor", "进度传感器"),
        Map.entry("Tachometer Sensor", "转速计传感器"),
        Map.entry("Thermometer Sensor", "温度计传感器"),
        Map.entry("Chronometer Sensor", "计时器传感器"),
        Map.entry("Geiger Counter Sensor", "盖革计数器传感器"),
        Map.entry("Electrometer Sensor", "电量计传感器"),
        Map.entry("Luminometer Sensor", "光度计传感器"),
        Map.entry("Laser-O-Meter Sensor", "激光计量传感器"),
        Map.entry("Bucket-O-Meter Sensor", "桶计量传感器"),
        Map.entry("Kilo-Bucket-O-Meter Sensor", "千桶计量传感器"),
        Map.entry("Gibbl-O-Meter Sensor", "Gibbl 计量传感器"),
        Map.entry("Kilo-Gibbl-O-Meter Sensor", "千Gibbl 计量传感器"),
        Map.entry("Item-O-Meter Sensor", "物品计量传感器"),
        Map.entry("Fluid-O-Meter Sensor", "流体计量传感器"),
        Map.entry("Stack-O-Meter Sensor", "组计量传感器"),
        Map.entry("Player Counter Sensor", "玩家计数传感器"),
        Map.entry("TPS Sensor", "TPS 传感器"),
        Map.entry("Light Weight-O-Meter Sensor", "轻量计量传感器"),
        Map.entry("Medium Weight-O-Meter Sensor", "中量计量传感器"),
        Map.entry("Heavy Weight-O-Meter Sensor", "重量计量传感器"),
        Map.entry("Super Heavy Weight-O-Meter Sensor", "超重量计量传感器"),
        // Material items, placeables and misc.
        Map.entry("Plastic Canister", "塑料罐"),
        Map.entry("Plastic Storage Box (128)", "塑料储物箱 (128)"),
        Map.entry("Plastic Storage Box (256)", "塑料储物箱 (256)"),
        Map.entry("Plastic Storage Box (512)", "塑料储物箱 (512)"),
        Map.entry("Plastic Storage Box (1024)", "塑料储物箱 (1024)"),
        Map.entry("Mossy Stone Chest", "苔石箱"),
        Map.entry("C-Foam Block", "C 泡沫块"),
        Map.entry("C-Foam Panel", "C 泡沫板"),
        Map.entry("Concrete Panel", "混凝土板"),
        Map.entry("Asphalt Panel", "沥青板"),
        Map.entry("Wooden Panel", "木质板"),
        Map.entry("Wooden Bookshelf", "木书架"),
        Map.entry("Wooden Bottlecrate", "木制瓶架"),
        Map.entry("Greg o'Lantern", "Greg 南瓜灯"),
        Map.entry("Dynamite", "炸药"),
        Map.entry("Strong Dynamite", "强力炸药"),
        Map.entry("Boomstick", "爆破棍"),
        Map.entry("Sandwich", "三明治"),
        Map.entry("Scrap", "碎料"),
        Map.entry("Coin", "硬币"),
        Map.entry("Coinage Mold", "铸币模具"),
        Map.entry("Rope", "绳索"),
        Map.entry("Silk Rope", "丝绳"),
        Map.entry("Steel Rope", "钢丝绳"),
        Map.entry("Vine Rope", "藤绳"),
        Map.entry("Grass Rope", "草绳"),
        Map.entry("Plastic Rope", "塑料绳"),
        Map.entry("Plates", "板材"),
        Map.entry("Ingots", "锭"),
        Map.entry("Gem Plates", "宝石板材"),
        Map.entry("Loot Crate", "战利品箱"),
        Map.entry("Supporter Certificate", "支持者证书"),
        Map.entry("Long Distance Fluid Pipeline Endpoint", "长距离流体管道端点"),
        Map.entry("Long Distance Item Pipeline Endpoint", "长距离物品管道端点"),
        Map.entry("Laser Fiber Wire", "激光光纤线缆"),
        Map.entry("Heat Transmitter", "传热器"),
        Map.entry("Ventilation Unit", "通风装置"),
        Map.entry("Shredder Blades", "撕碎机刀片"),
        Map.entry("Crusher Wheels", "破碎机滚轮"),
        Map.entry("Centrifuge Part", "离心机部件"),
        Map.entry("Sluice Part", "洗矿槽部件"),
        Map.entry("Electrolyzer Part", "电解机部件"),
        Map.entry("Magic Field Absorber", "魔力场吸收器"),
        Map.entry("Bedrock Mining Drill Controller", "基岩采矿钻控制器"),
        Map.entry("Bedrock Mining Drill Head", "基岩采矿钻头"),
        Map.entry("Solar Panel (Germanium)", "太阳能板（锗）"),
        Map.entry("Solar Panel (Silicon)", "太阳能板（硅）"),
        Map.entry("Rock", "岩石"),
        Map.entry("Stick", "木棍"),
        Map.entry("Advanced Button", "高级按钮"),
        Map.entry("Cobalt-60 Fuel Rod", "钴-60 燃料棒"),
        Map.entry("Depleted Cobalt-60 Fuel Rod", "乏钴-60 燃料棒"),
        Map.entry("Control Quadcore Processor Unit", "控制型四核处理器单元"),
        Map.entry("Conversion Quadcore Processor Unit", "转换型四核处理器单元"),
        Map.entry("Logic Quadcore Processor Unit", "逻辑型四核处理器单元"),
        Map.entry("Storage Quadcore Processor Unit", "存储型四核处理器单元"),
        Map.entry("Versatile Quadcore Processor Unit", "通用型四核处理器单元"),
        Map.entry("Dust Funnel", "粉尘漏斗"),
        Map.entry("Netherite Drum", "下界合金鼓"),
        Map.entry("Steel Cap Nozzle", "钢顶盖喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Drum", "钽铪碳化物鼓"),
        Map.entry("Tungsten Cap Nozzle", "钨顶盖喷嘴")
    );

    static void addMachineTranslations(Map<String, String> translations, String locale) {
        translations.put(
            "itemGroup.gt6modern",
            locale.equals(ZH_CN) ? "GT6 现代机械" : "GT6 Modern"
        );
        for (MachineFamily family : MachineFamily.values()) {
            String key = "machine.gt6modern." + family.name().toLowerCase(java.util.Locale.ROOT);
            translations.put(key, machineFamilyName(family, locale) + " %1$s");
        }
    }

    static String machineFamilyName(MachineFamily family, String locale) {
        String english = switch (family) {
            case BASIC_PROCESSING -> "Basic Processing Machine";
            case BOILER_TANK -> "Boiler Tank";
            case STEAM_ENGINE -> "Steam Engine";
            case BURNING_BOX_GENERATOR -> "Burning Box Generator";
            case ENERGY_CONVERTER -> "Energy Converter";
            case BATTERY_BOX -> "Battery Box";
            case CRYSTAL_CHARGER -> "Crystal Charger";
            case LASER_CHAIN -> "Laser Chain";
            case GEAR_BOX -> "Gear Box";
            case MULTIBLOCK_ENERGY -> "Multiblock Energy";
            case MULTIBLOCK_PROCESSOR -> "Multiblock Processor";
            case MULTIBLOCK_STORAGE -> "Multiblock Storage";
            case MULTIBLOCK_PART -> "Multiblock Part";
            case NUCLEAR_REACTOR -> "Nuclear Reactor";
            case SENSOR -> "Sensor";
            case PORTAL -> "Portal";
            case COMPUTER -> "Computer";
            case AUTOTOOL -> "Auto Tool";
            case TOOL_MACHINE -> "Tool Machine";
            case FLUID_PUMP -> "Fluid Pump";
            case STORAGE_ITEM -> "Storage Item";
            case FLUID_TANK -> "Fluid Tank";
            case PLACEABLE -> "Placeable Machine";
            case FLUX_COMPAT -> "Flux Compat Machine";
            case BUILDCRAFT_COMPAT -> "BuildCraft Compat Machine";
            case TRANSPORT -> "Transport Machine";
        };
        if (locale.equals(ZH_CN)) {
            return switch (family) {
                case BASIC_PROCESSING -> "基础加工机";
                case BOILER_TANK -> "锅炉罐";
                case STEAM_ENGINE -> "蒸汽引擎";
                case BURNING_BOX_GENERATOR -> "燃烧箱发电机";
                case ENERGY_CONVERTER -> "能量转换器";
                case BATTERY_BOX -> "电池箱";
                case CRYSTAL_CHARGER -> "水晶充电器";
                case LASER_CHAIN -> "激光链";
                case GEAR_BOX -> "齿轮箱";
                case MULTIBLOCK_ENERGY -> "多方块能量";
                case MULTIBLOCK_PROCESSOR -> "多方块处理器";
                case MULTIBLOCK_STORAGE -> "多方块存储";
                case MULTIBLOCK_PART -> "多方块部件";
                case NUCLEAR_REACTOR -> "核反应堆";
                case SENSOR -> "传感器";
                case PORTAL -> "传送门";
                case COMPUTER -> "计算机";
                case AUTOTOOL -> "自动工具";
                case TOOL_MACHINE -> "工具机";
                case FLUID_PUMP -> "流体泵";
                case STORAGE_ITEM -> "存储物品";
                case FLUID_TANK -> "流体罐";
                case PLACEABLE -> "可放置机器";
                case FLUX_COMPAT -> "Flux 兼容机器";
                case BUILDCRAFT_COMPAT -> "BuildCraft 兼容机器";
                case TRANSPORT -> "运输机械";
            };
        }
        return english;
    }
}

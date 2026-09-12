// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Declarative source templates for F04-owned native crafting and furnace recipes. */
public final class VanillaNativeRecipeDefinitions {
    public static final NamespacedId SELECTOR_TAG_ITEM = NamespacedId.parse("gt6modern:selector_tag");
    public static final NamespacedId SELECTOR_CONFIGURATION = NamespacedId.parse("gt6modern:selector_configuration");
    public static final String VANILLA_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Vanilla.java";
    public static final String OTHER_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String SELECTOR_SOURCE =
        "src/main/java/gregapi/item/ItemIntegratedCircuit.java";
    public static final String LEGACY_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";

    public enum Kind { SHAPED, SMELTING }

    public sealed interface RemovalSlot permits EmptySlot, ItemSlot, StateItemSlot, FormSlot, GroupFormSlot, RemovedRecipeResultSlot, DeprecatedLegacyIdentity {}
    public record EmptySlot() implements RemovalSlot {}
    public record ItemSlot(NamespacedId itemId) implements RemovalSlot {
        public ItemSlot { java.util.Objects.requireNonNull(itemId); }
    }
    public record StateItemSlot(NamespacedId itemId, Map<String,String> blockState) implements RemovalSlot {
        public StateItemSlot { java.util.Objects.requireNonNull(itemId); blockState=Map.copyOf(blockState); }
    }
    public record FormSlot(String form, MaterialId material) implements RemovalSlot {
        public FormSlot {
            if (form == null || form.isBlank() || material == null) {
                throw new IllegalArgumentException("Empty form selector");
            }
        }
    }
    /** A typed output expanded once for every member of the named legacy material group. */
    public record GroupFormSlot(String form, String materialGroup) implements RemovalSlot {
        public GroupFormSlot {
            if (form == null || form.isBlank() || materialGroup == null || materialGroup.isBlank()) {
                throw new IllegalArgumentException("Empty group form selector");
            }
        }
    }
    /** Result returned by removing the exact pre-existing recipe grid; absent means this rule is skipped. */
    public record RemovedRecipeResultSlot(List<RemovalSlot> probeGrid) implements RemovalSlot {
        public RemovedRecipeResultSlot { probeGrid=List.copyOf(probeGrid); if(probeGrid.size()!=9) throw new IllegalArgumentException("Probe result needs a 3x3 grid"); }
    }
    /** A source identity removed from modern Minecraft; retained for denominator/source audit only. */
    public record DeprecatedLegacyIdentity(String sourceIdentity) implements RemovalSlot, CraftingSelector {}
    public record RemovalRule(String legacySource, int sourceLine, List<RemovalSlot> grid, String condition) {
        public RemovalRule {
            if (sourceLine < 1 || grid.size() != 9 || condition == null || condition.isBlank()) throw new IllegalArgumentException("Removal needs a 3x3 grid");
            grid = List.copyOf(grid);
        }
        public String sourceEntryKey() {
            return "source/" + legacySource + "#L" + sourceLine + "#CR.remove@" + LEGACY_COMMIT;
        }
    }
    public record OutputRemovalRule(int sourceLine, RemovalSlot output, String condition) {}
    public sealed interface CraftingSelector permits CraftItem, CraftForm, CraftGroupForm, CraftTag, CraftTool, CraftAlternatives, ExternalCraftSelector, DeprecatedLegacyIdentity, AnySelectorConfiguration {}
    public record CraftItem(NamespacedId id) implements CraftingSelector {}
    public record CraftForm(String form, MaterialId material) implements CraftingSelector {}
    public record CraftGroupForm(String form, String materialGroup) implements CraftingSelector {}
    public record CraftTag(String tag) implements CraftingSelector {}
    public record CraftTool(String role) implements CraftingSelector {}
    public record CraftAlternatives(List<CraftingSelector> choices) implements CraftingSelector {
        public CraftAlternatives { choices=List.copyOf(choices); if(choices.isEmpty()) throw new IllegalArgumentException("Empty alternatives"); }
    }
    public record ExternalCraftSelector(String sourceIdentity, List<String> sourceMods) implements CraftingSelector {
        public ExternalCraftSelector { sourceMods=List.copyOf(sourceMods); }
    }
    /** Adapter-facing semantics of the legacy CR flag word; never inferred by the platform layer. */
    public record CraftingPolicy(boolean removeOtherShaped, boolean reversible,
            boolean noCollisionCheck, boolean onlyIfOtherRecipes, boolean onlyIfResult) {}
    public record CraftingRule(int sourceLine, boolean shapeless, RemovalSlot result, long resultCount,
            List<String> pattern, Map<Character,CraftingSelector> keys, List<CraftingSelector> ingredients,
            boolean mirrored, CraftingPolicy policy, String condition) {
        public CraftingRule {
            pattern=List.copyOf(pattern); keys=Map.copyOf(keys); ingredients=List.copyOf(ingredients);
            if (sourceLine < 1 || resultCount < 1 || policy == null || condition == null || condition.isBlank())
                throw new IllegalArgumentException("Invalid crafting rule");
        }
    }
    /** Static source result: legacy ST.make creates a fresh stack and does not copy arbitrary input NBT. */
    public record SelectorResult(NamespacedId itemId, NamespacedId componentKey, int configuration,
            boolean preserveInputComponents) {
        public SelectorResult {
            if(configuration<0||configuration>24) throw new IllegalArgumentException("Selector configuration out of range");
        }
    }
    /** Exact selector item with any configuration; unrelated components do not affect ingredient matching. */
    public record AnySelectorConfiguration(NamespacedId itemId, NamespacedId ignoredComponentKey) implements CraftingSelector {}
    public record SelectorCraftingRule(int sourceLine, boolean shapeless, SelectorResult result,
            List<String> pattern, Map<Character,CraftingSelector> keys, List<CraftingSelector> ingredients,
            CraftingPolicy policy) {
        public SelectorCraftingRule { pattern=List.copyOf(pattern); keys=Map.copyOf(keys); ingredients=List.copyOf(ingredients); }
    }
    public enum FurnaceAction { ADD, REMOVE }
    public record FurnaceEditRule(int sourceLine, FurnaceAction action, RemovalSlot input,
            RemovalSlot output, List<String> tagInputs, boolean experience, boolean food, boolean hidden) {
        public FurnaceEditRule { tagInputs = List.copyOf(tagInputs); }
    }

    private static final EmptySlot E = new EmptySlot();
    private static RemovalSlot dust(String material) { return new FormSlot("dust", material(material)); }
    private static RemovalSlot ingot(String material) { return new FormSlot("ingot", material(material)); }
    private static RemovalSlot item(String id) { return new ItemSlot(NamespacedId.parse(id)); }
    private static MaterialId material(String name) {
        String symbol = switch (name) {
            case "sulfur" -> "MT.S"; case "potassium_nitrate" -> "MT.KNO3";
            case "coal" -> "MT.Coal"; case "charcoal" -> "MT.Charcoal";
            case "iron" -> "MT.Fe"; case "aluminium" -> "MT.Al"; case "steel" -> "MT.Steel";
            case "tungsten" -> "MT.W"; case "copper" -> "MT.Cu"; case "tin" -> "MT.Sn";
            case "zinc" -> "MT.Zn"; case "nickel" -> "MT.Ni"; case "redstone" -> "MT.Redstone";
            case "manganese" -> "MT.Mn"; case "bronze" -> "MT.Bronze"; case "gold" -> "MT.Au";
            case "silver" -> "MT.Ag"; case "infuscolium" -> "MT.Infuscolium";
            case "deep_iron" -> "MT.DeepIron"; case "shadow_iron" -> "MT.ShadowIron";
            case "lemurite" -> "MT.Lemurite"; case "alduorite" -> "MT.Alduorite";
            case "ceruclase" -> "MT.Ceruclase"; case "mithril" -> "MT.Mithril";
            case "rubracium" -> "MT.Rubracium"; case "platinum" -> "MT.Pt";
            case "orichalcum" -> "MT.Orichalcum"; case "eximite" -> "MT.Eximite";
            case "meutoite" -> "MT.Meutoite"; case "adamantine" -> "MT.Adamantine";
            case "atl" -> "MT.Atl"; case "prometheum" -> "MT.Prometheum";
            case "kalendrite" -> "MT.Kalendrite"; case "clay" -> "MT.Clay";
            case "potassium_feldspar" -> "MT.PotassiumFeldspar";
            case "silicon_dioxide" -> "MT.SiO2"; case "nikolite" -> "MT.Nikolite";
            case "hydrated_coal" -> "MT.HydratedCoal"; case "netherrack" -> "MT.Netherrack";
            case "nether_brick" -> "MT.NetherBrick"; case "alumina" -> "MT.Al2O3";
            case "paper" -> "MT.Paper"; case "rubber" -> "MT.Rubber";
            case "stone" -> "MT.Stone"; case "endstone" -> "MT.Endstone";
            case "iron_magnetic" -> "MT.IronMagnetic";
            case "obsidian" -> "MT.Obsidian"; case "ender_eye" -> "MT.EnderEye";
            case "netherized_diamond" -> "MT.NetherizedDiamond";
            case "coal_coke" -> "MT.CoalCoke"; case "lignite" -> "MT.Lignite";
            case "lignite_coke" -> "MT.LigniteCoke"; case "petroleum_coke" -> "MT.PetCoke";
            case "anthracite" -> "MT.Anthracite"; case "prismane" -> "MT.Prismane";
            case "lonsdaleite" -> "MT.Lonsdaleite";
            case "glass" -> "MT.Glass"; case "gunpowder" -> "MT.Gunpowder";
            case "empty" -> "MT.Empty"; case "steeleaf" -> "MT.Steeleaf";
            case "fireleaf" -> "MT.Fireleaf"; case "flint" -> "MT.Flint";
            case "alumite" -> "MT.Alumite"; case "aluminium_alloy" -> "MT.AluminiumAlloy";
            case "invar" -> "MT.Invar"; case "titanium" -> "MT.Ti"; case "thaumium" -> "MT.Thaumium";
            case "void_metal" -> "MT.VoidMetal"; case "hsla" -> "MT.HSLA"; case "ironwood" -> "MT.IronWood";
            case "magnalium" -> "MT.Magnalium"; case "ultimet" -> "MT.Ultimet"; case "manasteel" -> "MT.Manasteel";
            case "terrasteel" -> "MT.Terrasteel"; case "elvorium" -> "MT.Elvorium"; case "mauftrium" -> "MT.Mauftrium";
            case "duranium" -> "MT.DuraniumAlloy"; case "tritanium" -> "MT.TritaniumAlloy"; case "syrmorite" -> "MT.Syrmorite";
            case "petrified_wood" -> "MT.PetrifiedWood";
            case "white" -> "MT.White"; case "orange" -> "MT.Orange"; case "magenta" -> "MT.Magenta";
            case "light_blue" -> "MT.LightBlue"; case "yellow" -> "MT.Yellow"; case "lime" -> "MT.Lime";
            case "pink" -> "MT.Pink"; case "gray" -> "MT.Gray"; case "light_gray" -> "MT.LightGray";
            case "cyan" -> "MT.Cyan"; case "purple" -> "MT.Purple"; case "blue" -> "MT.Blue";
            case "brown" -> "MT.Brown"; case "green" -> "MT.Green"; case "red" -> "MT.Red"; case "black" -> "MT.Black";
            default -> throw new IllegalArgumentException("Unknown legacy material " + name);
        };
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }
    private static RemovalRule removal(int line, RemovalSlot... slots) {
        var grid = new java.util.ArrayList<RemovalSlot>(java.util.Collections.nCopies(9, E));
        for (int i = 0; i < slots.length; i++) grid.set(i, slots[i]);
        return new RemovalRule(OTHER_SOURCE, line, grid, "always");
    }

    private static final List<RemovalRule> OTHER_REMOVALS = otherRemovals();
    private static final List<FurnaceEditRule> OTHER_FURNACE_EDITS = List.of(
        new FurnaceEditRule(170,FurnaceAction.ADD,dust("hydrated_coal"),dust("coal"),List.of(),false,false,false),
        new FurnaceEditRule(171,FurnaceAction.ADD,new FormSlot("rock_gt",material("netherrack")),new FormSlot("rock_gt",material("nether_brick")),List.of(),false,false,true),
        new FurnaceEditRule(175,FurnaceAction.REMOVE,E,E,List.of("itemRubber","crushedDraconium","gemHexorium","ingotIron","oreCoal","oreIron","oreHematite","oreMagnetite","oreBogIron","oreBrownLimonite","oreYellowLimonite","oreSiderite","oreTaconite","oreGold","oreRedstone","oreLapis","oreDiamond","oreEmerald","oreRutile","oreTitanium","oreTungsten","oreSulfur","oreSaltpeter","oreNiter","oreNitre"),false,false,false),
        new FurnaceEditRule(178,FurnaceAction.ADD,E,ingot("alumina"),List.of("oreBauxite","oreRawBauxite","oreAluminium","oreRawAluminium"),true,false,true),
        new FurnaceEditRule(181,FurnaceAction.REMOVE,E,E,List.of("itemResin"),false,false,false));

    private static final List<RemovalRule> VANILLA_GRID_REMOVALS = defineVanillaGridRemovals();
    private static final List<OutputRemovalRule> VANILLA_OUTPUT_REMOVALS = List.of(
        new OutputRemovalRule(368,new FormSlot("plate_double",material("paper")),"always"),
        new OutputRemovalRule(469,item("minecraft:arrow"),"always"),
        new OutputRemovalRule(470,item("minecraft:cookie"),"always"),
        new OutputRemovalRule(471,item("minecraft:golden_apple"),"normal-apple"),
        new OutputRemovalRule(472,item("minecraft:enchanted_golden_apple"),"enchanted-apple"),
        new OutputRemovalRule(473,item("minecraft:golden_carrot"),"always"));
    private static final List<CraftingRule> VANILLA_CRAFTING_RULES = defineVanillaCraftingRules();
    private static final List<Integer> DEFAULT_DISABLED_CRAFTING_SOURCE_LINES = List.of(81,86,96,101,116);
    private static final List<CraftingRule> VANILLA_MOSS_CRAFTING_RULES = defineVanillaMossCraftingRules();
    private static final List<CraftingRule> OTHER_CRAFTING_RULES = defineOtherCraftingRules();
    private static final List<SelectorCraftingRule> SELECTOR_CRAFTING_RULES = defineSelectorCraftingRules();
    private static final List<FurnaceEditRule> VANILLA_FURNACE_EDITS = List.of(
        new FurnaceEditRule(962,FurnaceAction.ADD,item("minecraft:sticky_piston"),item("minecraft:piston"),List.of(),false,false,false),
        new FurnaceEditRule(963,FurnaceAction.ADD,item("minecraft:glass_bottle"),item("minecraft:glass_pane"),List.of(),false,false,false));

    private static List<CraftingRule> defineOtherCraftingRules() {
        var r=new java.util.ArrayList<CraftingRule>();
        var petrifiedRock=form("rock_gt","petrified_wood");
        r.add(shape(398,new FormSlot("stick",material("petrified_wood")),9,List.of("X","X"),Map.of('X',petrifiedRock),false,"catalog:MT.PetrifiedWood/rock_gt+stick"));
        r.add(shape(399,new FormSlot("plate",material("petrified_wood")),9,List.of("XX","XX"),Map.of('X',petrifiedRock),false,"catalog:MT.PetrifiedWood/rock_gt+plate"));
        r.add(shape(400,item("minecraft:petrified_oak_slab"),9,List.of("XX"),Map.of('X',petrifiedRock),false,"catalog:MT.PetrifiedWood/rock_gt"));
        r.add(shape(401,new FormSlot("plate_tiny",material("paper")),9,List.of("b "," X"),Map.of('b',tool("craftingToolBlade"),'X',ci("minecraft:paper")),false,"LoaderItemData:L510:OD.paperEmpty;legacy-plate-unification-target"));
        r.add(shape(402,new FormSlot("plate_tiny",material("paper")),9,List.of("q "," X"),Map.of('q',tool("craftingToolScissors"),'X',ci("minecraft:paper")),false,"LoaderItemData:L510:OD.paperEmpty;legacy-plate-unification-target"));
        r.add(shape(404,new GroupFormSlot("ring","Wax"),1,List.of("k","X"),Map.of('k',tool("craftingToolKnife"),'X',group("plate","Wax")),false,"expand:ANY.Wax"));
        r.add(shape(405,new GroupFormSlot("casing_small","Wax"),1,List.of("X","k"),Map.of('k',tool("craftingToolKnife"),'X',group("plate","Wax")),false,"expand:ANY.Wax"));
        r.add(shape(408,new GroupFormSlot("ring","Rubber"),1,List.of("k","X"),Map.of('k',tool("craftingToolKnife"),'X',group("plate","Rubber")),false,"expand:ANY.Rubber"));
        r.add(shape(409,new GroupFormSlot("casing_small","Rubber"),1,List.of("X","k"),Map.of('k',tool("craftingToolKnife"),'X',group("plate","Rubber")),false,"expand:ANY.Rubber"));
        r.add(shape(411,new FormSlot("gear_gt",material("stone")),1,List.of("SPS","PfP","SPS"),Map.of('S',ci("minecraft:stone_button"),'P',ci("minecraft:stone"),'f',tool("craftingToolFile")),false,"external-buttonStone-members-absent"));
        r.add(shape(412,new FormSlot("gear_gt",material("stone")),1,List.of("SPS","PfP","SPS"),Map.of('S',form("rock_gt","stone"),'P',ci("minecraft:stone"),'f',tool("craftingToolFile")),false,"always"));
        r.add(shape(413,new FormSlot("gear_gt",material("stone")),1,List.of("SPS","PfP","SPS"),Map.of('S',form("stick","stone"),'P',ci("minecraft:stone"),'f',tool("craftingToolFile")),false,"always"));
        r.add(shape(414,new FormSlot("gear_gt_small",material("stone")),1,List.of("P "," f"),Map.of('P',ci("minecraft:stone"),'f',tool("craftingToolFile")),false,"always"));
        r.add(shape(417,new GroupFormSlot("gear_gt_small","valid,!coated,!wood,self-target,stone"),1,List.of("P "," f"),Map.of('P',group("plate","valid,!coated,!wood,self-target,stone"),'f',tool("craftingToolFile")),false,"expand:material-map:stone;only-if-result;no-collision-check"));
        r.add(shape(417,new GroupFormSlot("gear_gt_small","valid,!coated,!wood,self-target,!stone"),1,List.of("P "," h"),Map.of('P',group("plate","valid,!coated,!wood,self-target,!stone"),'h',tool("craftingToolHardHammer")),false,"expand:material-map:nonstone;only-if-result;no-collision-check"));
        return List.copyOf(r);
    }

    private static List<CraftingRule> defineVanillaMossCraftingRules() {
        var r=new java.util.ArrayList<CraftingRule>();
        String[][] rows={{"578","cobblestone","mossy_cobblestone"},
            {"579","stone_bricks","mossy_stone_bricks"},
            {"580","cracked_stone_bricks","mossy_stone_bricks"}};
        for(var row:rows) {
            int line=Integer.parseInt(row[0]); var clean=ci("minecraft:"+row[1]); var mossy=item("minecraft:"+row[2]);
            r.add(shapeless(line,mossy,1,List.of(clean,new ExternalCraftSelector("OD.itemMoss",List.of("MD.CHSL","MD.ERE","MD.BTL","MD.BoP","MD.TF"))),"external:LoaderItemData:L567-L574;no-collision-check"));
            r.add(shapeless(line,mossy,1,List.of(clean,ci("minecraft:vine")),"no-collision-check"));
        }
        return List.copyOf(r);
    }

    private static List<SelectorCraftingRule> defineSelectorCraftingRules() {
        var rules=new java.util.ArrayList<SelectorCraftingRule>();
        var freshZero=new SelectorResult(SELECTOR_TAG_ITEM,SELECTOR_CONFIGURATION,0,false);
        rules.add(new SelectorCraftingRule(58,false,freshZero,List.of("GhG","SSS","GwG"),
            Map.of('G',group("gear_gt_small","Iron"),'S',group("stick","Iron"),'h',tool("craftingToolHardHammer"),'w',tool("craftingToolWrench")),List.of(),
            new CraftingPolicy(false,false,true,false,false)));
        var any=new AnySelectorConfiguration(SELECTOR_TAG_ITEM,SELECTOR_CONFIGURATION);
        rules.add(new SelectorCraftingRule(59,true,freshZero,List.of(),Map.of(),List.of(any),
            new CraftingPolicy(false,false,false,false,false)));
        List<List<String>> patterns=List.of(
            List.of("d "," P"),List.of("d ","P "),List.of(" d","P "),List.of("Pd","  "),
            List.of("P "," d"),List.of("P ","d "),List.of(" P","d "),List.of("dP","  "),
            List.of("P d","   ","   "),List.of("P  ","  d","   "),List.of("P  ","   ","  d"),List.of("P  ","   "," d "),
            List.of("  P","   ","  d"),List.of("  P","   "," d "),List.of("  P","   ","d  "),List.of("  P","d  ","   "),
            List.of("   ","   ","d P"),List.of("   ","d  ","  P"),List.of("d  ","   ","  P"),List.of(" d ","   ","  P"),
            List.of("d  ","   ","P  "),List.of(" d ","   ","P  "),List.of("  d","   ","P  "),List.of("   ","  d","P  "));
        for(int configuration=1;configuration<=24;configuration++) {
            int sourceLine=configuration<=8?60+configuration:61+configuration;
            rules.add(new SelectorCraftingRule(sourceLine,false,
                new SelectorResult(SELECTOR_TAG_ITEM,SELECTOR_CONFIGURATION,configuration,false),patterns.get(configuration-1),
                Map.of('P',any,'d',tool("craftingToolScrewdriver")),List.of(),new CraftingPolicy(false,false,false,false,false)));
        }
        return List.copyOf(rules);
    }

    private static List<CraftingRule> defineVanillaCraftingRules() {
        var r=new java.util.ArrayList<CraftingRule>();
        r.add(shape(70,item("minecraft:enchanting_table"),1,List.of(" B ","DOD","OOO"),Map.of('B',ci("minecraft:book"),'O',ci("minecraft:obsidian"),'D',group("gem","Diamond")),false,"config:not-disabled:enchantmenttable;Thaumcraft-absent-book-fallback;no-collision-check"));
        r.add(shape(76,item("minecraft:ender_chest"),1,List.of("OOO","OEO","OOO"),Map.of('O',ci("minecraft:obsidian"),'E',ci("minecraft:ender_eye")),false,"config:not-disabled:enderchest;no-collision-check"));
        r.add(shape(79,item("minecraft:bucket"),1,List.of("XhX"," Y "),Map.of('X',group("plate_curved","Fe"),'Y',group("plate","Fe"),'h',tool("craftingToolHardHammer")),false,"delete-other-shaped"));
        r.add(shape(84,item("minecraft:anvil"),1,List.of("BBB"," Ih","III"),Map.of('B',group("block_ingot","Fe"),'I',group("ingot","Fe"),'h',tool("craftingToolHardHammer")),false,"config:Iron.Anvil;delete-other-shaped"));
        var ironIngot=item("minecraft:iron_ingot");
        r.add(shape(91,new RemovedRecipeResultSlot(removal(90,ironIngot,ironIngot).grid()),1,List.of("XXh"),Map.of('X',group("plate","Fe"),'h',tool("craftingToolHardHammer")),false,"config:Iron.PressurePlate;probe-remove-two-iron-ingots;only-if-result;delete-other-shaped"));
        r.add(shape(94,item("minecraft:compass"),1,List.of("sSR","CIC","dPh"),Map.of('s',tool("craftingToolSaw"),'d',tool("craftingToolScrewdriver"),'h',tool("craftingToolHardHammer"),'P',group("plate","Fe"),'R',form("gem","redstone"),'C',group("plate_curved","Fe"),'I',group("stick","Fe"),'S',form("stick","iron_magnetic")),false,"config:Iron.Compass;only-if-other-recipes;delete-other-shaped"));
        r.add(shape(99,item("minecraft:iron_door"),1,List.of("XX ","XXh","XX "),Map.of('X',group("plate","Fe"),'h',tool("craftingToolHardHammer")),false,"config:Iron.Door;only-if-other-recipes;delete-other-shaped"));
        r.add(shape(105,new RemovedRecipeResultSlot(removal(104,ironIngot,E,ironIngot,ironIngot,E,ironIngot,ironIngot,ironIngot,ironIngot).grid()),1,List.of("X X","XhX","XXX"),Map.of('X',group("plate","Fe"),'h',tool("craftingToolHardHammer")),false,"config:Iron.Cauldron;probe-remove-vanilla-grid;only-if-result;delete-other-shaped"));
        r.add(shape(108,new RemovedRecipeResultSlot(removal(107,ironIngot,E,ironIngot,ironIngot,item("minecraft:chest"),ironIngot,E,ironIngot,E).grid()),1,List.of("XwX","XCX"," X "),Map.of('X',group("plate","Iron"),'w',tool("craftingToolWrench"),'C',tag("c:chests/wooden")),false,"config:Iron.Hopper;probe-remove-vanilla-grid;only-if-result;delete-other-shaped"));
        r.add(shape(111,item("minecraft:iron_bars"),8,List.of(" w ","XXX","XXX"),Map.of('w',tool("craftingToolWrench"),'X',group("stick","Fe")),false,"always"));
        r.add(shape(114,item("minecraft:clock"),1,List.of("sGr","CQC","dPR"),Map.of('s',tool("craftingToolSaw"),'r',tool("craftingToolSoftHammer"),'d',tool("craftingToolScrewdriver"),'P',form("plate","gold"),'R',ci("minecraft:redstone"),'C',form("plate_curved","gold"),'Q',tag("c:gems/quartz"),'G',form("gear_gt_small","gold")),false,"config:Gold.Clock;only-if-other-recipes;delete-other-shaped"));
        var goldIngot=item("minecraft:gold_ingot");
        r.add(shape(120,new RemovedRecipeResultSlot(removal(119,goldIngot,goldIngot).grid()),1,List.of("XXh"),Map.of('X',form("plate","gold"),'h',tool("craftingToolHardHammer")),false,"config:Gold.PressurePlate;probe-remove-two-gold-ingots;only-if-result;delete-other-shaped"));
        var rubberIngot=ingot("rubber");
        r.add(shape(124,new RemovedRecipeResultSlot(removal(123,rubberIngot,rubberIngot,rubberIngot,rubberIngot,rubberIngot,rubberIngot).grid()),1,List.of("XXX","XXX"),Map.of('X',group("plate","Rubber")),false,"config:Rubber.Sheet;probe-remove-six-rubber-ingots;only-if-result;delete-other-shaped"));
        r.add(shape(127,item("minecraft:oak_pressure_plate"),1,List.of("PP"),Map.of('P',tag("minecraft:planks")),false,"always"));
        r.add(shape(128,item("minecraft:stone_button"),2,List.of("S","S"),Map.of('S',ci("minecraft:stone")),false,"always"));
        r.add(shape(129,item("minecraft:stone_button"),2,List.of("S","S"),Map.of('S',tag("gt6modern:forms/stone")),false,"always"));
        r.add(shape(130,item("minecraft:stone_pressure_plate"),1,List.of("SS"),Map.of('S',ci("minecraft:stone")),false,"always"));
        r.add(shape(131,item("minecraft:stone_pressure_plate"),1,List.of("SS"),Map.of('S',tag("gt6modern:forms/stone")),false,"always"));
        r.add(shapeless(133,new FormSlot("stick",material("iron_magnetic")),1,List.of(group("stick","Fe"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone")),"always"));
        r.add(shapeless(134,new FormSlot("stick_long",material("iron_magnetic")),1,List.of(group("stick_long","Fe"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone"),ci("minecraft:redstone")),"always"));
        r.add(shape(136,item("minecraft:bone_meal"),1,List.of("h","X"),Map.of('h',tool("craftingToolHardHammer"),'X',ci("minecraft:bone")),false,"always"));
        r.add(shape(137,item("minecraft:bone_meal"),2,List.of("h","X"),Map.of('h',tool("craftingToolHardHammer"),'X',new ExternalCraftSelector("IL.WiMo_Thick_Bone",List.of("MD.WiMo"))),false,"external:LoaderItemList:L1267;absent-unless-MD.WiMo"));
        r.add(shape(143,item("minecraft:quartz_block"),1,List.of("XX","XX"),Map.of('X',ci("minecraft:quartz")),false,"always"));
        r.add(shape(144,item("minecraft:quartz_stairs"),1,List.of("  X"," XX","XXX"),Map.of('X',ci("minecraft:quartz")),true,"always"));
        r.add(shape(145,item("minecraft:quartz_slab"),1,List.of("XX"),Map.of('X',ci("minecraft:quartz")),false,"always"));
        r.add(shape(149,item("minecraft:glowstone"),1,List.of("XX","XX"),Map.of('X',ci("minecraft:glowstone_dust")),false,"always"));
        r.add(shape(155,item("minecraft:netherrack"),1,List.of("XX","XX"),Map.of('X',form("rock_gt","netherrack")),false,"always"));
        r.add(shape(156,item("minecraft:end_stone"),1,List.of("XX","XX"),Map.of('X',form("rock_gt","endstone")),false,"always"));
        r.add(shape(157,item("minecraft:cobblestone"),1,List.of("XX","XX"),Map.of('X',form("rock_gt","stone")),false,"always"));
        r.add(shape(158,item("minecraft:cobblestone_stairs"),1,List.of(" X","XX"),Map.of('X',form("rock_gt","stone")),true,"always"));
        r.add(shape(159,item("minecraft:cobblestone_slab"),1,List.of("  ","XX"),Map.of('X',form("rock_gt","stone")),false,"always"));
        r.add(shape(160,item("minecraft:cobblestone_stairs"),4,List.of(" X","XX"),Map.of('X',ci("minecraft:cobblestone")),true,"always"));
        r.add(shape(161,item("minecraft:cobblestone_slab"),4,List.of("  ","XX"),Map.of('X',ci("minecraft:cobblestone")),false,"always"));
        r.add(shape(164,item("minecraft:gravel"),1,List.of("h","X"),Map.of('h',tool("craftingToolHardHammer"),'X',ci("minecraft:cobblestone")),false,"always"));
        r.add(shape(165,item("minecraft:cobblestone"),1,List.of("h","X"),Map.of('h',tool("craftingToolHardHammer"),'X',ci("minecraft:stone")),false,"always"));
        r.add(shape(166,item("minecraft:cracked_stone_bricks"),1,List.of("h","X"),Map.of('h',tool("craftingToolHardHammer"),'X',ci("minecraft:stone_bricks")),false,"always"));
        r.add(shape(167,item("minecraft:chiseled_stone_bricks"),1,List.of("f","X"),Map.of('f',tool("craftingToolFile"),'X',new DeprecatedLegacyIdentity("Blocks.double_stone_slab:8")),false,"deprecated-legacy-carrier:double_stone_slab_meta8_input"));
        r.add(shape(170,new DeprecatedLegacyIdentity("Blocks.double_stone_slab:0"),1,List.of("B","B"),Map.of('B',ci("minecraft:smooth_stone_slab")),false,"deprecated-legacy-carrier:double_stone_slab_meta0_result"));
        r.add(shape(171,item("minecraft:cobblestone"),1,List.of("B","B"),Map.of('B',ci("minecraft:cobblestone_slab")),false,"always"));
        r.add(shape(172,item("minecraft:bricks"),1,List.of("B","B"),Map.of('B',ci("minecraft:brick_slab")),false,"always"));
        r.add(shape(173,item("minecraft:stone_bricks"),1,List.of("B","B"),Map.of('B',ci("minecraft:stone_brick_slab")),false,"always"));
        r.add(shape(174,item("minecraft:nether_bricks"),1,List.of("B","B"),Map.of('B',ci("minecraft:nether_brick_slab")),false,"always"));
        r.add(shape(175,item("minecraft:quartz_block"),1,List.of("B","B"),Map.of('B',ci("minecraft:quartz_slab")),false,"always"));
        r.add(shape(176,new DeprecatedLegacyIdentity("Blocks.double_stone_slab:8"),1,List.of("B","B"),Map.of('B',new DeprecatedLegacyIdentity("Blocks.stone_slab:8")),false,"deprecated-legacy-carrier:double_stone_slab_meta8_identity;stone_slab_meta8_identity"));
        String[] woods={"oak","spruce","birch","jungle","acacia","dark_oak"};
        for(int x=0;x<woods.length;x++) r.add(shape(177+x,item("minecraft:"+woods[x]+"_planks"),1,List.of("B","B"),Map.of('B',ci("minecraft:"+woods[x]+"_slab")),false,"always"));
        r.add(shape(183,new DeprecatedLegacyIdentity("Blocks.planks:6"),1,List.of("B","B"),Map.of('B',new DeprecatedLegacyIdentity("Blocks.wooden_slab:6")),false,"deprecated-legacy-carrier:planks_meta6;wooden_slab_meta6"));
        r.add(shape(184,new DeprecatedLegacyIdentity("Blocks.planks:7"),1,List.of("B","B"),Map.of('B',new DeprecatedLegacyIdentity("Blocks.wooden_slab:7")),false,"deprecated-legacy-carrier:planks_meta7;wooden_slab_meta7"));
        r.add(shape(187,item("minecraft:brick_slab"),1,List.of("BB"),Map.of('B',ci("minecraft:brick")),false,"always"));
        r.add(shapeless(188,new DeprecatedLegacyIdentity("Blocks.double_stone_slab:8"),1,List.of(new DeprecatedLegacyIdentity("Blocks.double_stone_slab:0")),"deprecated-legacy-carrier:double_stone_slab_meta0_to_meta8"));
        r.add(shapeless(189,new DeprecatedLegacyIdentity("Blocks.double_stone_slab:0"),1,List.of(new DeprecatedLegacyIdentity("Blocks.double_stone_slab:8")),"deprecated-legacy-carrier:double_stone_slab_meta8_to_meta0"));
        r.add(shape(342,item("minecraft:charcoal"),1,List.of("  "," X"),Map.of('X',form("ingot","charcoal")),false,"always"));
        r.add(shape(343,new FormSlot("ingot",material("charcoal")),1,List.of("  "," X"),Map.of('X',ci("minecraft:charcoal")),false,"always"));
        r.add(shape(348,item("minecraft:coal"),1,List.of("  "," X"),Map.of('X',form("ingot","coal")),false,"always"));
        r.add(shape(349,new FormSlot("ingot",material("coal")),1,List.of("  "," X"),Map.of('X',ci("minecraft:coal")),false,"always"));
        String[] coalInterchange = {"coal_coke", "lignite", "lignite_coke", "petroleum_coke",
            "anthracite", "prismane", "lonsdaleite"};
        for (String coal : coalInterchange) {
            r.add(shape(355,new FormSlot("gem",material(coal)),1,List.of("  "," X"),Map.of('X',form("ingot",coal)),false,"expand:source-coal-interchange"));
            r.add(shape(356,new FormSlot("ingot",material(coal)),1,List.of("  "," X"),Map.of('X',form("gem",coal)),false,"expand:source-coal-interchange"));
        }
        r.add(shape(362,new FormSlot("gem",material("netherized_diamond")),1,List.of("  "," X"),Map.of('X',form("ingot","netherized_diamond")),false,"always"));
        r.add(shape(363,new FormSlot("ingot",material("netherized_diamond")),1,List.of("  "," X"),Map.of('X',form("gem","netherized_diamond")),false,"always"));
        for(int count=1;count<=4;count++) {
            var in=new java.util.ArrayList<CraftingSelector>();
            for(int x=0;x<count*2;x++) in.add(ci("minecraft:paper"));
            in.add(new ExternalCraftSelector("OD.itemGlue",List.of("TConstruct")));
            r.add(shapeless(368+count,new FormSlot("plate_double",material("paper")),count,in,"external:TConstruct:itemGlue"));
        }
        String[] armor={"leather_helmet","leather_chestplate","leather_leggings","leather_boots"}; int[] leather={1,2,2,1};
        for(int x=0;x<4;x++) r.add(shape(374+x,item("minecraft:leather"),leather[x],List.of("Ak"),Map.of('A',ci("minecraft:"+armor[x]),'k',tool("craftingToolKnife")),false,"wildcard-damage"));
        r.add(shape(378,item("minecraft:leather"),1,List.of("Ak"),Map.of('A',new ExternalCraftSelector("OD.craftingFur",List.of("MoCreatures","WildMobs","TwilightForest")),'k',tool("craftingToolKnife")),false,"external:craftingFur-source-members"));
        r.add(shape(380,item("minecraft:lead"),1,List.of(" SS"," GS","S  "),Map.of('S',tag("c:strings"),'G',new ExternalCraftSelector("OD.itemTar",List.of("HBM"))),true,"external:HBM:itemTar"));
        r.add(shape(381,item("minecraft:lead"),1,List.of(" SS"," GS","S  "),Map.of('S',tag("c:strings"),'G',new ExternalCraftSelector("OD.itemGlue",List.of("TConstruct"))),true,"external:TConstruct:itemGlue"));
        r.add(shape(382,item("minecraft:lead"),1,List.of(" SS"," GS","S  "),Map.of('S',tag("c:strings"),'G',tag("c:slime_balls")),true,"always"));
        r.add(shape(384,item("minecraft:lever"),1,List.of("W","S"),Map.of('W',tag("c:rods/wooden"),'S',ci("minecraft:cobblestone")),false,"delete-other-shaped"));
        r.add(shape(385,item("minecraft:lever"),1,List.of("W","S"),Map.of('W',tag("c:rods/wooden"),'S',group("plate","Stone")),false,"delete-other-shaped"));
        r.add(shape(386,item("minecraft:lever"),1,List.of("W","S"),Map.of('W',tag("c:rods/wooden"),'S',group("rock_gt","Stone")),false,"delete-other-shaped"));
        r.add(shape(387,item("minecraft:redstone_torch"),1,List.of("D","W"),Map.of('W',tag("c:rods/wooden"),'D',tag("c:dusts/redstone")),false,"delete-other-shaped"));
        r.add(shape(388,item("minecraft:redstone_torch"),1,List.of("D","D","W"),Map.of('W',tag("c:rods/wooden"),'D',form("gem_flawed","redstone")),false,"always"));
        r.add(shape(389,item("minecraft:redstone_torch"),2,List.of("D","W","W"),Map.of('W',tag("c:rods/wooden"),'D',form("gem_flawless","redstone")),false,"always"));
        r.add(shape(390,item("minecraft:repeater"),1,List.of("D D","WDW","SSS"),Map.of('W',tag("c:rods/wooden"),'D',tag("c:dusts/redstone"),'S',ci("minecraft:stone")),false,"delete-other-shaped"));
        r.add(shape(391,item("minecraft:repeater"),1,List.of("D D","WDW","SSS"),Map.of('W',tag("c:rods/wooden"),'D',tag("c:dusts/redstone"),'S',group("plate","Stone")),false,"always"));
        for(int line=392;line<=393;line++) r.add(shape(line,item("minecraft:repeater"),1,List.of("TDT","SSS"),Map.of('T',ci("minecraft:redstone_torch"),'D',tag("c:dusts/redstone"),'S',line==392?ci("minecraft:stone"):group("plate","Stone")),false,"always"));
        for(int line=394;line<=395;line++) r.add(shape(line,item("minecraft:comparator"),1,List.of(" T ","TQT","SSS"),Map.of('T',ci("minecraft:redstone_torch"),'Q',tag("c:gems/quartz"),'S',line==394?ci("minecraft:stone"):group("plate","Stone")),false,line==394?"delete-other-shaped":"always"));
        r.add(shape(396,item("minecraft:daylight_detector"),1,List.of("GGG","QQQ","PPP"),Map.of('P',tag("minecraft:wooden_slabs"),'Q',tag("c:gems/quartz"),'G',ci("minecraft:glass_pane")),false,"always"));
        r.add(shape(397,item("minecraft:piston"),1,List.of("WWW","CBC","CRC"),Map.of('W',tag("minecraft:planks"),'C',tag("c:cobblestones"),'B',pistonIngotSelector(),'R',ci("minecraft:redstone")),false,"delete-other-shaped;source-reregistration-set"));
        r.add(shape(398,item("minecraft:sticky_piston"),1,List.of("G","P"),Map.of('G',tag("c:slime_balls"),'P',ci("minecraft:piston")),false,"delete-other-shaped;external-glue-resin-members-absent"));
        r.add(shape(399,item("minecraft:bow"),1,List.of(" WS","WkS"," WS"),Map.of('S',tag("c:strings"),'W',tag("c:rods/wooden"),'k',tool("craftingToolKnife")),true,"always"));
        r.add(shape(400,item("minecraft:dropper"),1,List.of("CCC","C C","CRC"),Map.of('C',tag("c:cobblestones"),'R',ci("minecraft:redstone")),false,"delete-other-shaped"));
        r.add(shape(401,item("minecraft:dispenser"),1,List.of("CCC","CBC","CRC"),Map.of('C',tag("c:cobblestones"),'R',ci("minecraft:redstone"),'B',ci("minecraft:bow")),false,"delete-other-shaped"));
        r.add(shape(402,item("minecraft:dispenser"),1,List.of(" WS","WDS"," WS"),Map.of('S',tag("c:strings"),'W',tag("c:rods/wooden"),'D',ci("minecraft:dropper")),true,"always"));
        r.add(shape(403,item("minecraft:dispenser"),1,List.of("B","D"),Map.of('B',ci("minecraft:bow"),'D',ci("minecraft:dropper")),false,"always"));
        r.add(shape(404,item("minecraft:note_block"),1,List.of("WWW","WRW","WWW"),Map.of('W',tag("minecraft:planks"),'R',ci("minecraft:redstone")),false,"delete-other-shaped"));
        r.add(shape(405,item("minecraft:redstone_lamp"),1,List.of(" R ","RGR"," R "),Map.of('G',ci("minecraft:glowstone"),'R',ci("minecraft:redstone")),false,"delete-other-shaped"));
        r.add(shape(406,item("minecraft:name_tag"),1,List.of(" S","Pq"),Map.of('S',tag("c:strings"),'P',ci("minecraft:paper"),'q',tool("craftingToolScissors")),true,"always"));
        r.add(shape(408,item("minecraft:tnt"),1,List.of("GSG","SGS","GSG"),Map.of('G',ci("minecraft:gunpowder"),'S',group("dust","SiO2")),false,"always"));
        r.add(shape(409,item("minecraft:tnt"),9,List.of("GSG","SGS","GSG"),Map.of('G',form("block_dust","gunpowder"),'S',group("block_dust","SiO2")),false,"always"));
        r.add(shape(411,item("minecraft:minecart"),1,List.of(" h ","PwP","WPW"),Map.of('h',tool("craftingToolHardHammer"),'w',tool("craftingToolWrench"),'P',group("plate","Iron"),'W',group("minecart_wheels","Iron")),false,"delete-other-shaped"));
        r.add(shape(413,item("minecraft:chest_minecart"),1,List.of("X","C"),Map.of('X',ci("minecraft:chest"),'C',ci("minecraft:minecart")),false,"delete-other-shaped;reversible"));
        r.add(shape(414,item("minecraft:furnace_minecart"),1,List.of("X","C"),Map.of('X',ci("minecraft:furnace"),'C',ci("minecraft:minecart")),false,"delete-other-shaped;reversible;external-furnace-members-absent"));
        r.add(shape(415,item("minecraft:hopper_minecart"),1,List.of("X","C"),Map.of('X',ci("minecraft:hopper"),'C',ci("minecraft:minecart")),false,"delete-other-shaped;reversible"));
        r.add(shape(416,item("minecraft:tnt_minecart"),1,List.of("X","C"),Map.of('X',ci("minecraft:tnt"),'C',ci("minecraft:minecart")),false,"delete-other-shaped;reversible"));
        r.add(shape(461,item("minecraft:chainmail_helmet"),1,List.of("RRR","RhR"),Map.of('R',group("ring","Steel"),'h',tool("craftingToolHardHammer")),false,"delete-other-shaped;reversible"));
        r.add(shape(462,item("minecraft:chainmail_chestplate"),1,List.of("RhR","RRR","RRR"),Map.of('R',group("ring","Steel"),'h',tool("craftingToolHardHammer")),false,"delete-other-shaped;reversible"));
        r.add(shape(463,item("minecraft:chainmail_leggings"),1,List.of("RRR","RhR","R R"),Map.of('R',group("ring","Steel"),'h',tool("craftingToolHardHammer")),false,"delete-other-shaped;reversible"));
        r.add(shape(464,item("minecraft:chainmail_boots"),1,List.of("R R","RhR"),Map.of('R',group("ring","Steel"),'h',tool("craftingToolHardHammer")),false,"delete-other-shaped;reversible"));
        String[] colors={"white","orange","magenta","light_blue","yellow","lime","pink","gray","light_gray","cyan","purple","blue","brown","green","red","black"};
        for(int x=1;x<16;x++) r.add(shapeless(467,item("minecraft:"+colors[x]+"_wool"),1,List.of(ci("minecraft:white_wool"),tag("c:dyes/"+colors[x])),"expand:15-nonwhite-dyes"));
        r.add(shapeless(479,new FormSlot("arrow_gt_wood",material("empty")),1,List.of(ci("minecraft:arrow")),"no-collision-check"));
        r.add(shape(486,item("minecraft:white_stained_glass"),8,List.of("GGG","GDG","GGG"),Map.of('G',ci("minecraft:glass"),'D',tag("c:dyes/white")),false,"always"));
        r.add(shape(487,item("minecraft:glistering_melon_slice"),1,List.of("GGG","GMG","GGG"),Map.of('M',tag("c:crops/melon"),'G',tag("c:nuggets/gold")),false,"delete-other-shaped"));
        String[][] mixes={{"red","blue","purple"},{"green","blue","cyan"},{"red","white","pink"},{"green","white","lime"},{"blue","white","light_blue"},{"purple","pink","magenta"},{"red","yellow","orange"},{"black","white","gray"},{"gray","white","light_gray"}};
        for(int x=0;x<mixes.length;x++) r.add(shapeless(502+x,item("minecraft:"+mixes[x][2]+"_dye"),2,List.of(tag("c:dyes/"+mixes[x][0]),tag("c:dyes/"+mixes[x][1])),"always"));
        r.add(shapeless(511,item("minecraft:light_gray_dye"),3,List.of(tag("c:dyes/black"),tag("c:dyes/white"),tag("c:dyes/white")),"always"));
        r.add(shapeless(512,item("minecraft:magenta_dye"),3,List.of(tag("c:dyes/blue"),tag("c:dyes/red"),tag("c:dyes/pink")),"always"));
        r.add(shapeless(513,item("minecraft:magenta_dye"),4,List.of(tag("c:dyes/blue"),tag("c:dyes/red"),tag("c:dyes/red"),tag("c:dyes/white")),"always"));
        r.add(shape(515,new FormSlot("tool_head_arrow",material("steeleaf")),8,List.of("X "," x"),Map.of('X',form("ingot","steeleaf"),'x',tool("craftingToolWireCutter")),false,"always"));
        r.add(shape(516,new FormSlot("tool_head_arrow",material("fireleaf")),8,List.of("X "," x"),Map.of('X',form("ingot","fireleaf"),'x',tool("craftingToolWireCutter")),false,"always"));
        r.add(shape(518,new FormSlot("tool_head_arrow",material("flint")),6,List.of("fX"),Map.of('X',ci("minecraft:flint"),'f',tool("craftingToolFile")),false,"always"));
        r.add(shape(519,new FormSlot("tool_head_arrow",material("flint")),4,List.of("RX"),Map.of('X',ci("minecraft:flint"),'R',tag("c:rocks")),false,"always"));
        String[][] recovery={{"oak_button","1"},{"oak_pressure_plate","2"},{"oak_sign","2"},{"oak_door","2"},{"oak_fence_gate","2"},{"oak_trapdoor","3"},{"red_bed","3"},{"crafting_table","4"},{"oak_boat","5"},{"bookshelf","6"},{"chest","8"},{"trapped_chest","8"},{"note_block","8"},{"jukebox","8"}};
        for(int x=0;x<recovery.length;x++) r.add(shapeless(623+x,new StateItemSlot(NamespacedId.parse("gt6modern:planks"),Map.of("variant","9")),Integer.parseInt(recovery[x][1]),List.of(tool("craftingToolSaw"),ci("minecraft:"+recovery[x][0])),"no-collision-check;Loader_Woods:L74"));
        r.add(shapeless(703,new GroupFormSlot("dust_tiny","Blaze"),2,List.of(group("stick","Blaze")),"expand:ANY.Blaze"));
        r.add(shapeless(704,new GroupFormSlot("dust_tiny","Blaze"),4,List.of(group("stick_long","Blaze")),"expand:ANY.Blaze"));
        String[] dyeMaterials={"white","orange","magenta","light_blue","yellow","lime","pink","gray","light_gray","cyan","purple","blue","brown","green","red","black"};
        for(int x=0;x<16;x++) r.add(shape(720,item("minecraft:"+colors[x]+"_wool"),1,List.of("XX","XX"),Map.of('X',form("plant_gt_fiber",dyeMaterials[x])),false,"expand:16-dye-materials;catalog:plant_gt_fiber"));
        return List.copyOf(r);
    }
    private static CraftingSelector ci(String id){return new CraftItem(NamespacedId.parse(id));}
    private static CraftingSelector form(String f,String m){return new CraftForm(f,material(m));}
    private static CraftingSelector group(String f,String g){return new CraftGroupForm(f,g);}
    private static CraftingSelector tag(String t){return new CraftTag(t);}
    private static CraftingSelector tool(String t){return new CraftTool(t);}
    private static CraftingSelector pistonIngotSelector() {
        // LoaderOreDictReRegistrations L659-661 contributes ingotAnyIron, ingotAnySteel and
        // ingotAnyBronze. Those are ANY.Fe, ANY._Steel and ANY._Bronze respectively; the
        // similarly named ANY.Iron/ANY.Steel groups have broader Iron-or-Steel semantics.
        return new CraftAlternatives(List.of(group("ingot","Fe"),group("ingot","_Steel"),group("ingot","_Bronze"),
            form("ingot","alumite"),form("ingot","aluminium"),form("ingot","aluminium_alloy"),form("ingot","nickel"),
            form("ingot","invar"),form("ingot","titanium"),form("ingot","tungsten"),form("ingot","thaumium"),
            form("ingot","void_metal"),form("ingot","hsla"),form("ingot","ironwood"),form("ingot","magnalium"),
            form("ingot","ultimet"),form("ingot","manasteel"),form("ingot","terrasteel"),form("ingot","elvorium"),
            form("ingot","mauftrium"),form("ingot","duranium"),form("ingot","tritanium"),form("ingot","syrmorite")));
    }
    private static CraftingRule shape(int l,RemovalSlot out,long n,List<String> p,Map<Character,CraftingSelector> k,boolean mir,String c){return new CraftingRule(l,false,out,n,p,k,List.of(),mir,policy(c),c);}
    private static CraftingRule shapeless(int l,RemovalSlot out,long n,List<CraftingSelector> in,String c){return new CraftingRule(l,true,out,n,List.of(),Map.of(),in,false,policy(c),c);}
    private static CraftingPolicy policy(String condition) {
        return new CraftingPolicy(condition.contains("delete-other-shaped"),condition.contains("reversible"),
            condition.contains("no-collision-check"),condition.contains("only-if-other-recipes"),
            condition.contains("only-if-result"));
    }

    private static List<RemovalRule> defineVanillaGridRemovals() {
        var r=new java.util.ArrayList<RemovalRule>(); var fe=item("minecraft:iron_ingot");
        r.add(vrem(90,"config:Iron.PressurePlate",fe,fe));
        r.add(vrem(104,"config:Iron.Cauldron",fe,E,fe,fe,E,fe,fe,fe,fe));
        r.add(vrem(107,"config:Iron.Hopper",fe,E,fe,fe,item("minecraft:chest"),fe,E,fe,E));
        r.add(vrem(110,"config:Iron.Bars",fe,fe,fe,fe,fe,fe));
        var au=item("minecraft:gold_ingot"); r.add(vrem(119,"config:Gold.PressurePlate",au,au));
        var rubber=ingot("rubber"); r.add(vrem(123,"config:Rubber.Sheet",rubber,rubber,rubber,rubber,rubber,rubber));
        var q=item("minecraft:quartz"); r.add(vrem(142,"always",q,q,E,q,q));
        var glow=item("minecraft:glowstone_dust"); r.add(vrem(148,"always",glow,glow,E,glow,glow));
        String[][] dyes={{"red","blue"},{"green","blue"},{"purple","pink"},{"red","yellow"},{"red","white"},{"green","white"},{"blue","white"},{"gray","white"},{"black","white"}};
        for(int x=0;x<dyes.length;x++) r.add(vrem(489+x,"always",item("minecraft:"+dyes[x][0]+"_dye"),item("minecraft:"+dyes[x][1]+"_dye")));
        r.add(vrem(498,"always",item("minecraft:black_dye"),item("minecraft:black_dye"),item("minecraft:white_dye")));
        r.add(vrem(499,"always",item("minecraft:red_dye"),item("minecraft:blue_dye"),item("minecraft:pink_dye")));
        r.add(vrem(500,"always",item("minecraft:red_dye"),item("minecraft:red_dye"),item("minecraft:blue_dye"),item("minecraft:white_dye")));
        return List.copyOf(r);
    }
    private static RemovalRule vrem(int line,String condition,RemovalSlot...slots){var x=removal(line,slots);return new RemovalRule(VANILLA_SOURCE,line,x.grid(),condition);}

    private static List<RemovalRule> otherRemovals() {
        var s = dust("sulfur"); var kno3 = dust("potassium_nitrate");
        var coal = item("minecraft:coal"); var charcoal = item("minecraft:charcoal");
        var result = new java.util.ArrayList<RemovalRule>();
        result.add(removal(354, s,s,s,s,coal,s,s,s,s));
        result.add(removal(355, s,s,s,s,charcoal,s,s,s,s));
        result.add(removal(356, kno3,kno3,s,charcoal));
        result.add(removal(357, s,kno3,coal));
        result.add(removal(358, s,kno3,charcoal));
        result.add(removal(359, kno3,s,kno3,kno3,charcoal,kno3,kno3,kno3,kno3));
        result.add(removal(360, kno3,kno3,kno3,kno3,charcoal,kno3,kno3,kno3,kno3));
        result.add(removal(361, kno3,kno3,s,dust("coal")));
        result.add(removal(362, item("minecraft:quartz"), coal));
        result.add(removal(363, item("minecraft:quartz"), charcoal));
        var iron = item("minecraft:iron_ingot");
        result.add(removal(364, E,coal,E,coal,iron,coal,E,coal,E));
        result.add(removal(365, E,E,E,E,iron,E,E,iron,E));
        var aluminium = ingot("aluminium");
        result.add(removal(366, E,E,E,E,aluminium,E,E,aluminium,E));
        var steel = ingot("steel");
        result.add(removal(367, E,E,E,E,steel,E,E,steel,E));
        var tungsten = ingot("tungsten");
        result.add(removal(368, tungsten,tungsten,tungsten,tungsten,tungsten,tungsten,tungsten,tungsten,tungsten));
        var copperIngot = ingot("copper"); var tinIngot = ingot("tin");
        result.add(removal(369, copperIngot,copperIngot,copperIngot,tinIngot));
        var copper = dust("copper"); var tin = dust("tin");
        result.add(removal(370, copper,copper,copper,tin));
        result.add(removal(371, copper,tin,copper,tin,copper,tin,copper,tin,copper));
        result.add(removal(372, copper,copper,copper,dust("zinc")));
        var nickel = dust("nickel");
        result.add(removal(373, copper,nickel));
        result.add(removal(374, dust("iron"),dust("iron"),nickel));
        result.add(pair(375,"copper","tin"));
        result.add(pair(376,"copper","zinc"));
        result.add(pair(377,"copper","redstone"));
        result.add(pair(378,"iron","coal"));
        result.add(pair(379,"iron","charcoal"));
        result.add(pair(380,"iron","manganese"));
        result.add(pair(381,"iron","bronze"));
        result.add(pair(382,"gold","bronze"));
        result.add(pair(383,"gold","silver"));
        result.add(pair(384,"gold","iron"));
        result.add(pair(385,"infuscolium","deep_iron"));
        result.add(pair(386,"shadow_iron","lemurite"));
        result.add(pair(387,"alduorite","ceruclase"));
        result.add(pair(388,"mithril","rubracium"));
        result.add(pair(389,"platinum","orichalcum"));
        result.add(pair(390,"eximite","meutoite"));
        result.add(pair(391,"adamantine","atl"));
        result.add(pair(392,"prometheum","kalendrite"));
        var clay = dust("clay");
        result.add(removal(393, clay,clay,dust("potassium_feldspar"),dust("silicon_dioxide")));
        result.add(pair(394,"redstone","nikolite"));
        return List.copyOf(result);
    }

    private static RemovalRule pair(int line, String first, String second) {
        return removal(line, dust(first), dust(second));
    }

    public record Rule(String legacySource, int sourceLine, Kind kind, String result,
                       long resultCount, List<String> pattern, Map<Character, String> keys,
                       String expansion, Set<String> flags) {
        public Rule {
            if (sourceLine < 1 || result == null || result.isBlank() || resultCount < 1) {
                throw new IllegalArgumentException("Invalid native source rule");
            }
            pattern = List.copyOf(pattern);
            keys = Map.copyOf(keys);
            flags = Set.copyOf(flags);
        }

        public String sourceEntryKey() {
            String symbol = kind == Kind.SHAPED ? "CR.shaped" : "RM.add_smelting";
            return "source/" + legacySource + "#L" + sourceLine + "#" + symbol + "@" + LEGACY_COMMIT;
        }
    }

    /** Exact lexical ownership inventory; semantic recipe declarations are expanded from this set. */
    public record SourceCall(int sourceLine, String legacySymbol) {}

    private static final List<SourceCall> VANILLA_SOURCE_CALLS = List.of(
        calls("CR.remove", 90,104,107,110,119,123,142,148),
        calls("CR.shaped", 70,76,79,81,84,86,91,94,96,99,101,105,108,111,114,116,120,124,
            127,128,129,130,131,136,137,143,144,145,149,155,156,157,158,159,160,161,164,165,
            166,167,170,171,172,173,174,175,176,177,178,179,180,181,182,183,184,187),
        calls("CR.shapeless", 133,134,188,189),
        calls("CR.delate", 368,469,470,471,472,473),
        calls("CR.shapeless", 369,370,371,372),
        calls("CR.remove", 489,490,491,492,493,494,495,496,497,498,499,500),
        calls("CR.shaped", 342,343,348,349,355,356,362,363,374,375,376,377,378,380,381,382,
            384,385,386,387,388,389,390,391,392,393,394,395,396,397,398,399,400,401,402,403,
            404,405,406,408,409,411,413,414,415,416,461,462,463,464,486,487,515,516,
            518,519,720),
        calls("CR.shapeless", 467,479,502,503,504,505,506,507,508,509,510,511,512,513,623,
            624,625,626,627,628,629,630,631,632,633,634,635,636,703,704),
        calls("RM.growmoss", 580),
        calls("RM.add_smelting", 962,963)
    ).stream().flatMap(List::stream)
        .sorted(java.util.Comparator.comparingInt(SourceCall::sourceLine)).toList();

    private static final List<SourceCall> OTHER_SOURCE_CALLS = List.of(
        calls("RM.add_smelting", 170,171,178),
        calls("RM.rem_smelting", 175,181),
        calls("CR.remove", 354,355,356,357,358,359,360,361,362,363,364,365,366,367,368,369,
            370,371,372,373,374,375,376,377,378,379,380,381,382,383,384,385,386,387,388,389,
            390,391,392,393,394),
        calls("CR.shaped", 398,399,400,401,402,404,405,408,409,411,412,413,414,417)
    ).stream().flatMap(List::stream)
        .sorted(java.util.Comparator.comparingInt(SourceCall::sourceLine)).toList();

    private static final Set<String> DEF = Set.of("default");
    private static final List<Rule> OTHER_NATIVE = List.of(
        shaped(398, "form:stick:petrified_wood", 9, List.of("X", "X"),
            Map.of('X', "form:rock:petrified_wood"), "fixed", DEF),
        shaped(399, "form:plate:petrified_wood", 9, List.of("XX", "XX"),
            Map.of('X', "form:rock:petrified_wood"), "fixed", DEF),
        shaped(400, "minecraft:petrified_oak_slab", 9, List.of("XX"),
            Map.of('X', "form:rock:petrified_wood"), "fixed", DEF),
        shaped(401, "form:plate_tiny:paper", 9, List.of("b ", " X"),
            Map.of('b', "tool:craftingToolBlade", 'X', "item:minecraft:paper"), "fixed", DEF),
        shaped(402, "form:plate_tiny:paper", 9, List.of("q ", " X"),
            Map.of('q', "tool:craftingToolScissors", 'X', "item:minecraft:paper"), "fixed", DEF),
        shaped(404, "form:ring:$material", 1, List.of("k", "X"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Wax", DEF),
        shaped(405, "form:casing_small:$material", 1, List.of("X", "k"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Wax", DEF),
        shaped(408, "form:ring:$material", 1, List.of("k", "X"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Rubber", DEF),
        shaped(409, "form:casing_small:$material", 1, List.of("X", "k"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Rubber", DEF),
        shaped(411, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "tag:buttonStone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed", DEF),
        shaped(412, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "form:rock:stone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed", DEF),
        shaped(413, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "form:stick:stone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed", DEF),
        shaped(414, "form:gear_small:stone", 1, List.of("P ", " f"),
            Map.of('P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed", DEF),
        shaped(417, "form:gear_small:$material", 1, List.of("P ", "$stone? f: h"),
            Map.of('P', "form:plate:$material", 'f', "tool:craftingToolFile", 'h', "tool:craftingToolHardHammer"),
            "materials:valid,!coated,!wood,self-target;only-if-result,no-collision-check",
            Set.of("default", "only-if-result", "no-collision-check"))
    );

    private static final List<Rule> FURNACE = List.of(
        smelting(962, "item:minecraft:sticky_piston", "item:minecraft:piston"),
        smelting(963, "item:minecraft:glass_bottle", "item:minecraft:glass_pane")
    );

    private VanillaNativeRecipeDefinitions() {}

    public static List<Rule> otherNativeTemplates() { return OTHER_NATIVE; }
    public static List<Rule> vanillaFurnaceRules() { return FURNACE; }
    public static List<SourceCall> vanillaSourceCalls() { return VANILLA_SOURCE_CALLS; }
    public static List<SourceCall> otherSourceCalls() { return OTHER_SOURCE_CALLS; }
    public static List<RemovalRule> otherRemovalRules() { return OTHER_REMOVALS; }
    public static List<FurnaceEditRule> otherFurnaceEdits() { return OTHER_FURNACE_EDITS; }
    public static List<RemovalRule> vanillaGridRemovals() { return VANILLA_GRID_REMOVALS; }
    public static List<OutputRemovalRule> vanillaOutputRemovals() { return VANILLA_OUTPUT_REMOVALS; }
    public static List<CraftingRule> vanillaCraftingRules() { return VANILLA_CRAFTING_RULES; }
    public static List<Integer> defaultDisabledCraftingSourceLines() { return DEFAULT_DISABLED_CRAFTING_SOURCE_LINES; }
    public static List<CraftingRule> vanillaMossCraftingRules() { return VANILLA_MOSS_CRAFTING_RULES; }
    public static List<CraftingRule> otherCraftingRules() { return OTHER_CRAFTING_RULES; }
    public static List<SelectorCraftingRule> selectorCraftingRules() { return SELECTOR_CRAFTING_RULES; }
    public static List<FurnaceEditRule> vanillaFurnaceEdits() { return VANILLA_FURNACE_EDITS; }

    private static List<SourceCall> calls(String symbol, int... lines) {
        return java.util.Arrays.stream(lines).mapToObj(line -> new SourceCall(line, symbol)).toList();
    }

    private static Rule shaped(int line, String result, long count, List<String> pattern,
            Map<Character, String> keys, String expansion, Set<String> flags) {
        return new Rule(OTHER_SOURCE, line, Kind.SHAPED, result, count, pattern, keys, expansion, flags);
    }

    private static Rule smelting(int line, String input, String result) {
        return new Rule(VANILLA_SOURCE, line, Kind.SMELTING, result, 1, List.of(), Map.of('I', input),
            "fixed", Set.of("wildcard-input", "no-xp", "not-food", "not-hidden"));
    }
}

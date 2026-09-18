// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.Test;

class VanillaNativeRecipeDefinitionsTest {
    @Test
    void vanillaInventoryIsCompleteDisjointAndOrdered() {
        var calls = VanillaNativeRecipeDefinitions.vanillaSourceCalls();
        assertEquals(180, calls.size());
        assertEquals(calls.size(), calls.stream().map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine)
            .distinct().count());
        assertEquals(calls.stream().map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine).sorted().toList(),
            calls.stream().map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine).toList());
        assertEquals(List.of(962, 963), calls.stream().filter(call -> call.legacySymbol().equals("RM.add_smelting"))
            .map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine).toList());
        assertEquals(List.of(), calls.stream().map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine)
            .filter(Set.of(475, 476, 477, 478, 481, 482, 483, 484)::contains).toList());
        assertEquals(List.of(580),calls.stream().filter(x->x.legacySymbol().equals("RM.growmoss"))
            .map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine).toList());
    }

    @Test
    void otherNativeTemplatesRetainAllFourteenSourceCalls() {
        var rules = VanillaNativeRecipeDefinitions.otherNativeTemplates();
        assertEquals(List.of(398, 399, 400, 401, 402, 404, 405, 408, 409, 411, 412, 413, 414, 417),
            rules.stream().map(VanillaNativeRecipeDefinitions.Rule::sourceLine).toList());
        assertEquals(14, rules.size());
    }

    @Test
    void otherInventoryIncludesTheFortyOneNativeRemovalsAndFourteenCraftingCalls() {
        var calls = VanillaNativeRecipeDefinitions.otherSourceCalls();
        assertEquals(60, calls.size());
        assertEquals(3, calls.stream().filter(call -> call.legacySymbol().equals("RM.add_smelting")).count());
        assertEquals(2, calls.stream().filter(call -> call.legacySymbol().equals("RM.rem_smelting")).count());
        assertEquals(41, calls.stream().filter(call -> call.legacySymbol().equals("CR.remove")).count());
        assertEquals(14, calls.stream().filter(call -> call.legacySymbol().equals("CR.shaped")).count());
        assertEquals(List.of(170, 417), List.of(calls.getFirst().sourceLine(), calls.getLast().sourceLine()));
    }

    @Test
    void otherRemovalRulesExpandEveryReusedVariableIntoItsActualGrid() {
        var expected = new LinkedHashMap<Integer, List<VanillaNativeRecipeDefinitions.RemovalSlot>>();
        var s=d("MT.S"); var k=d("MT.KNO3"); var coal=i("minecraft:coal"); var charcoal=i("minecraft:charcoal");
        expected.put(354,g(s,s,s,s,coal,s,s,s,s)); expected.put(355,g(s,s,s,s,charcoal,s,s,s,s));
        expected.put(356,g(k,k,s,charcoal)); expected.put(357,g(s,k,coal)); expected.put(358,g(s,k,charcoal));
        expected.put(359,g(k,s,k,k,charcoal,k,k,k,k)); expected.put(360,g(k,k,k,k,charcoal,k,k,k,k));
        expected.put(361,g(k,k,s,d("MT.Coal"))); expected.put(362,g(i("minecraft:quartz"),coal));
        expected.put(363,g(i("minecraft:quartz"),charcoal));
        var iron=i("minecraft:iron_ingot"); expected.put(364,g(e(),coal,e(),coal,iron,coal,e(),coal,e()));
        expected.put(365,g(e(),e(),e(),e(),iron,e(),e(),iron,e()));
        var al=n("MT.Al"); expected.put(366,g(e(),e(),e(),e(),al,e(),e(),al,e()));
        var steel=n("MT.Steel"); expected.put(367,g(e(),e(),e(),e(),steel,e(),e(),steel,e()));
        var w=n("MT.W"); expected.put(368,g(w,w,w,w,w,w,w,w,w));
        var cuI=n("MT.Cu"); var snI=n("MT.Sn"); expected.put(369,g(cuI,cuI,cuI,snI));
        var cu=d("MT.Cu"); var sn=d("MT.Sn"); expected.put(370,g(cu,cu,cu,sn));
        expected.put(371,g(cu,sn,cu,sn,cu,sn,cu,sn,cu)); expected.put(372,g(cu,cu,cu,d("MT.Zn")));
        var ni=d("MT.Ni"); expected.put(373,g(cu,ni)); expected.put(374,g(d("MT.Fe"),d("MT.Fe"),ni));
        String[][] pairs={{"MT.Cu","MT.Sn"},{"MT.Cu","MT.Zn"},{"MT.Cu","MT.Redstone"},
            {"MT.Fe","MT.Coal"},{"MT.Fe","MT.Charcoal"},{"MT.Fe","MT.Mn"},{"MT.Fe","MT.Bronze"},
            {"MT.Au","MT.Bronze"},{"MT.Au","MT.Ag"},{"MT.Au","MT.Fe"},
            {"MT.Infuscolium","MT.DeepIron"},{"MT.ShadowIron","MT.Lemurite"},
            {"MT.Alduorite","MT.Ceruclase"},{"MT.Mithril","MT.Rubracium"},{"MT.Pt","MT.Orichalcum"},
            {"MT.Eximite","MT.Meutoite"},{"MT.Adamantine","MT.Atl"},{"MT.Prometheum","MT.Kalendrite"}};
        for(int x=0;x<pairs.length;x++) expected.put(375+x,g(d(pairs[x][0]),d(pairs[x][1])));
        var clay=d("MT.Clay"); expected.put(393,g(clay,clay,d("MT.PotassiumFeldspar"),d("MT.SiO2")));
        expected.put(394,g(d("MT.Redstone"),d("MT.Nikolite")));
        assertEquals(expected.keySet().stream().toList(),
            VanillaNativeRecipeDefinitions.otherRemovalRules().stream().map(VanillaNativeRecipeDefinitions.RemovalRule::sourceLine).toList());
        for (var rule : VanillaNativeRecipeDefinitions.otherRemovalRules()) assertEquals(expected.get(rule.sourceLine()),rule.grid());
    }

    @Test
    void otherFurnaceEditsRetainSelectorsTagsOutputsAndFlags() {
        var rules=VanillaNativeRecipeDefinitions.otherFurnaceEdits();
        assertEquals(List.of(170,171,175,178,181),rules.stream().map(VanillaNativeRecipeDefinitions.FurnaceEditRule::sourceLine).toList());
        assertEquals(VanillaNativeRecipeDefinitions.FurnaceAction.ADD,rules.get(0).action());
        assertEquals(d("MT.HydratedCoal"),rules.get(0).input()); assertEquals(d("MT.Coal"),rules.get(0).output());
        assertEquals(f("rock_gt","MT.Netherrack"),rules.get(1).input()); assertEquals(f("rock_gt","MT.NetherBrick"),rules.get(1).output());
        assertEquals(25,rules.get(2).tagInputs().size()); assertEquals("itemRubber",rules.get(2).tagInputs().getFirst()); assertEquals("oreNitre",rules.get(2).tagInputs().getLast());
        assertEquals(List.of("oreBauxite","oreRawBauxite","oreAluminium","oreRawAluminium"),rules.get(3).tagInputs());
        assertEquals(n("MT.Al2O3"),rules.get(3).output()); assertEquals(List.of("itemResin"),rules.get(4).tagInputs());
    }

    @Test
    void vanillaRemovalDefinitionsRetainAllExactGridsTargetsAndConditions() {
        var grids=VanillaNativeRecipeDefinitions.vanillaGridRemovals();
        assertEquals(List.of(90,104,107,110,119,123,142,148,489,490,491,492,493,494,495,496,497,498,499,500),
            grids.stream().map(VanillaNativeRecipeDefinitions.RemovalRule::sourceLine).toList());
        assertEquals("config:Iron.Cauldron",grids.get(1).condition());
        assertEquals(g(i("minecraft:iron_ingot"),e(),i("minecraft:iron_ingot"),i("minecraft:iron_ingot"),e(),i("minecraft:iron_ingot"),i("minecraft:iron_ingot"),i("minecraft:iron_ingot"),i("minecraft:iron_ingot")),grids.get(1).grid());
        assertEquals(g(i("minecraft:red_dye"),i("minecraft:red_dye"),i("minecraft:blue_dye"),i("minecraft:white_dye")),grids.getLast().grid());
        var outputs=VanillaNativeRecipeDefinitions.vanillaOutputRemovals();
        assertEquals(List.of(368,469,470,471,472,473),outputs.stream().map(VanillaNativeRecipeDefinitions.OutputRemovalRule::sourceLine).toList());
        assertEquals(f("plate_double","MT.Paper"),outputs.getFirst().output());
        assertEquals(i("minecraft:enchanted_golden_apple"),outputs.get(4).output());
    }

    @Test
    void vanillaStoneQuartzAndMagneticCraftingRulesAreTypedAndSourceOrdered() {
        var rules=VanillaNativeRecipeDefinitions.vanillaCraftingRules();
        var sourceLines=rules.stream().map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).toList();
        var nonCoalInterchange=sourceLines.stream().filter(line->line!=355&&line!=356).toList();
        assertEquals(nonCoalInterchange.stream().sorted().toList(),nonCoalInterchange);
        assertEquals(List.of(355,356,355,356,355,356,355,356,355,356,355,356,355,356),
            sourceLines.stream().filter(line->line==355||line==356).toList());
        assertEquals(187,sourceLines.size());
        assertEquals(List.of(81,86,96,101,116),VanillaNativeRecipeDefinitions.defaultDisabledCraftingSourceLines());
        assertTrue(sourceLines.stream().noneMatch(VanillaNativeRecipeDefinitions.defaultDisabledCraftingSourceLines()::contains));
        assertTrue(sourceLines.containsAll(List.of(70,124,127,189,342,372,374,416)));
        assertEquals(9,rules.stream().filter(VanillaNativeRecipeDefinitions.CraftingRule::mirrored).count());
        var magnetic=rules.stream().filter(rule->rule.sourceLine()==134).findFirst().orElseThrow();
        assertEquals(9,magnetic.ingredients().size());
        assertEquals(f("stick_long","MT.IronMagnetic"),magnetic.result());
        var quartzStairs=rules.stream().filter(rule->rule.sourceLine()==144).findFirst().orElseThrow();
        assertEquals(List.of("  X"," XX","XXX"),quartzStairs.pattern());
        assertEquals(1,quartzStairs.resultCount());
        var thickBone=rules.stream().filter(rule->rule.sourceLine()==137).findFirst().orElseThrow();
        assertEquals("external:LoaderItemList:L1267;absent-unless-MD.WiMo",thickBone.condition());
        assertEquals("deprecated-legacy-carrier:double_stone_slab_meta8_input",rules.stream().filter(x->x.sourceLine()==167).findFirst().orElseThrow().condition());
        assertEquals(new VanillaNativeRecipeDefinitions.DeprecatedLegacyIdentity("Blocks.planks:7"),rules.stream().filter(x->x.sourceLine()==184).findFirst().orElseThrow().result());
        var wool=rules.stream().filter(x->x.sourceLine()==720).toList();
        assertEquals(16,wool.size());
        assertEquals(i("minecraft:white_wool"),wool.getFirst().result());
        assertEquals(new VanillaNativeRecipeDefinitions.CraftForm("plant_gt_fiber",MaterialCatalog.loadDefault().resolveLegacySymbol("MT.White").orElseThrow().id()),wool.getFirst().keys().get('X'));
        assertEquals(i("minecraft:black_wool"),wool.getLast().result());
        assertEquals(new VanillaNativeRecipeDefinitions.CraftForm("plant_gt_fiber",MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Black").orElseThrow().id()),wool.getLast().keys().get('X'));
    }

    @Test
    void everyVanillaCraftingSourceCallHasTypedSemantics() {
        var expected=VanillaNativeRecipeDefinitions.vanillaSourceCalls().stream()
            .filter(x->x.legacySymbol().equals("CR.shaped")||x.legacySymbol().equals("CR.shapeless"))
            .filter(x->!VanillaNativeRecipeDefinitions.defaultDisabledCraftingSourceLines().contains(x.sourceLine()))
            .map(VanillaNativeRecipeDefinitions.SourceCall::sourceLine).toList();
        var actual=VanillaNativeRecipeDefinitions.vanillaCraftingRules().stream()
            .map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).distinct().toList();
        assertEquals(expected,actual);
    }

    @Test
    void pistonIngotAlternativesUseTheExactLegacyAnyGroups() {
        var piston = VanillaNativeRecipeDefinitions.vanillaCraftingRules().stream()
            .filter(rule -> rule.sourceLine() == 397).findFirst().orElseThrow();
        var alternatives = (VanillaNativeRecipeDefinitions.CraftAlternatives) piston.keys().get('B');
        assertEquals(List.of("Fe", "_Steel", "_Bronze"), alternatives.choices().stream()
            .limit(3).map(VanillaNativeRecipeDefinitions.CraftGroupForm.class::cast)
            .map(VanillaNativeRecipeDefinitions.CraftGroupForm::materialGroup).toList());
    }

    @Test
    void otherCraftingAndVanillaFurnaceCallsHaveTypedConsumerDefinitions() {
        var crafting=VanillaNativeRecipeDefinitions.otherCraftingRules();
        assertEquals(List.of(398,399,400,401,402,404,405,408,409,411,412,413,414,417),
            crafting.stream().map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).distinct().toList());
        assertEquals(15,crafting.size());
        assertEquals(new VanillaNativeRecipeDefinitions.GroupFormSlot("ring","Wax"),crafting.get(5).result());
        assertEquals(new VanillaNativeRecipeDefinitions.CraftTool("craftingToolKnife"),crafting.get(5).keys().get('k'));
        var furnace=VanillaNativeRecipeDefinitions.vanillaFurnaceEdits();
        assertEquals(List.of(962,963),furnace.stream().map(VanillaNativeRecipeDefinitions.FurnaceEditRule::sourceLine).toList());
        assertEquals(i("minecraft:sticky_piston"),furnace.getFirst().input());
        assertEquals(i("minecraft:piston"),furnace.getFirst().output());
        assertEquals(i("minecraft:glass_bottle"),furnace.getLast().input());
        assertEquals(i("minecraft:glass_pane"),furnace.getLast().output());
    }

    @Test
    void everyFixedFormUsesACanonicalCatalogPathAndPoliciesAreAdapterReady() {
        var catalog=CompleteContentCatalog.loadDefault();
        var rules=new java.util.ArrayList<VanillaNativeRecipeDefinitions.CraftingRule>();
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.otherCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaMossCraftingRules());
        for(var rule:rules) {
            assertCatalogForm(catalog,rule.result());
            rule.keys().values().forEach(x->assertCatalogForm(catalog,x));
            rule.ingredients().forEach(x->assertCatalogForm(catalog,x));
        }
        VanillaNativeRecipeDefinitions.otherFurnaceEdits().forEach(x->{assertCatalogForm(catalog,x.input());assertCatalogForm(catalog,x.output());});
        VanillaNativeRecipeDefinitions.vanillaFurnaceEdits().forEach(x->{assertCatalogForm(catalog,x.input());assertCatalogForm(catalog,x.output());});
        assertTrue(VanillaNativeRecipeDefinitions.vanillaCraftingRules().stream().filter(x->Set.of(413,414,415,416,461,462,463,464).contains(x.sourceLine())).allMatch(x->x.policy().reversible()));
        assertTrue(rules.stream().filter(x->Set.of(70,76,479,623,624,625,626,627,628,629,630,631,632,633,634,635,636).contains(x.sourceLine())).allMatch(x->x.policy().noCollisionCheck()));
        assertTrue(rules.stream().filter(x->x.sourceLine()==417).allMatch(x->x.policy().onlyIfResult()&&x.policy().noCollisionCheck()));
    }

    @Test
    void mossHelpersExposeBothNativeShapelessBranchesWithoutOwningPressureWash() {
        var rules=VanillaNativeRecipeDefinitions.vanillaMossCraftingRules();
        assertEquals(List.of(578,578,579,579,580,580),rules.stream().map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).toList());
        assertEquals(List.of(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:cobblestone")),new VanillaNativeRecipeDefinitions.ExternalCraftSelector("OD.itemMoss",List.of("MD.CHSL","MD.ERE","MD.BTL","MD.BoP","MD.TF"))),rules.get(0).ingredients());
        assertEquals(List.of(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:cobblestone")),new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:vine"))),rules.get(1).ingredients());
        assertEquals(i("minecraft:mossy_stone_bricks"),rules.getLast().result());
        assertTrue(rules.stream().allMatch(x->x.policy().noCollisionCheck()));
    }

    @Test
    void sourceRegisteredVanillaAndWoodCarriersAreConcrete() {
        var rules=VanillaNativeRecipeDefinitions.vanillaCraftingRules();
        assertEquals(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:redstone_torch")),rules.stream().filter(x->x.sourceLine()==392).findFirst().orElseThrow().keys().get('T'));
        assertEquals(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:paper")),rules.stream().filter(x->x.sourceLine()==406).findFirst().orElseThrow().keys().get('P'));
        assertEquals(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:furnace")),rules.stream().filter(x->x.sourceLine()==414).findFirst().orElseThrow().keys().get('X'));
        assertTrue(rules.stream().filter(x->x.sourceLine()==397).findFirst().orElseThrow().keys().get('B') instanceof VanillaNativeRecipeDefinitions.CraftAlternatives);
        assertEquals(new VanillaNativeRecipeDefinitions.StateItemSlot(NamespacedId.parse("gt6modern:planks"),Map.of("variant","9")),rules.stream().filter(x->x.sourceLine()==623).findFirst().orElseThrow().result());
        assertEquals(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:stone_button")),VanillaNativeRecipeDefinitions.otherCraftingRules().stream().filter(x->x.sourceLine()==411).findFirst().orElseThrow().keys().get('S'));
        assertEquals(new VanillaNativeRecipeDefinitions.ExternalCraftSelector("IL.WiMo_Thick_Bone",List.of("MD.WiMo")),rules.stream().filter(x->x.sourceLine()==137).findFirst().orElseThrow().keys().get('X'));
        assertTrue(VanillaNativeRecipeDefinitions.otherCraftingRules().stream().filter(x->x.sourceLine()==401||x.sourceLine()==402)
            .allMatch(x->x.keys().get('X').equals(new VanillaNativeRecipeDefinitions.CraftItem(NamespacedId.parse("minecraft:paper")))));
    }

    @Test
    void selectorTagRulesPreserveAllTwentySixSourceLayoutsAndFreshResultSemantics() {
        var rules=VanillaNativeRecipeDefinitions.selectorCraftingRules();
        assertEquals(26,rules.size());
        assertEquals(List.of(58,59,61,62,63,64,65,66,67,68,70,71,72,73,74,75,76,77,78,79,80,81,82,83,84,85),
            rules.stream().map(VanillaNativeRecipeDefinitions.SelectorCraftingRule::sourceLine).toList());
        assertEquals(List.of("GhG","SSS","GwG"),rules.getFirst().pattern());
        assertTrue(rules.getFirst().policy().noCollisionCheck());
        assertTrue(rules.get(1).shapeless());
        assertEquals(List.of(new VanillaNativeRecipeDefinitions.AnySelectorConfiguration(
            VanillaNativeRecipeDefinitions.SELECTOR_TAG_ITEM,VanillaNativeRecipeDefinitions.SELECTOR_CONFIGURATION)),rules.get(1).ingredients());
        assertEquals(List.of("d "," P"),rules.get(2).pattern());
        assertEquals(List.of("   ","  d","P  "),rules.getLast().pattern());
        assertEquals(java.util.stream.IntStream.rangeClosed(0,24).boxed().toList(),
            java.util.stream.Stream.concat(java.util.stream.Stream.of(rules.getFirst()),rules.stream().skip(2))
                .map(x->x.result().configuration()).toList());
        assertTrue(rules.stream().allMatch(x->!x.result().preserveInputComponents()));
        assertTrue(rules.stream().skip(2).allMatch(x->x.keys().get('d').equals(new VanillaNativeRecipeDefinitions.CraftTool("craftingToolScrewdriver"))));
    }

    @Test
    void dynamicProbeAndDeprecatedLegacyCarriersAreExplicit() {
        var rules=VanillaNativeRecipeDefinitions.vanillaCraftingRules();
        assertEquals(List.of(91,105,108,120,124),rules.stream()
            .filter(x->x.result() instanceof VanillaNativeRecipeDefinitions.RemovedRecipeResultSlot)
            .map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).toList());
        var rubberProbe=(VanillaNativeRecipeDefinitions.RemovedRecipeResultSlot)rules.stream().filter(x->x.sourceLine()==124).findFirst().orElseThrow().result();
        assertEquals(6,rubberProbe.probeGrid().stream().filter(x->x instanceof VanillaNativeRecipeDefinitions.FormSlot).count());
        assertTrue(rules.stream().filter(x->List.of(91,105,108,120,124).contains(x.sourceLine()))
            .allMatch(x->x.policy().onlyIfResult()));
        assertTrue(rules.stream().filter(x->List.of(167,170,176,183,184,188,189).contains(x.sourceLine()))
            .allMatch(x->x.condition().startsWith("deprecated-legacy-carrier:")));
    }

    private static void assertCatalogForm(CompleteContentCatalog catalog,Object selector) {
        if(selector instanceof VanillaNativeRecipeDefinitions.FormSlot x) {
            assertTrue(catalog.form(x.form()).isPresent(),x.form());
            assertTrue(CatalogRecipeFormResolver.resolve(x.material(),x.form(),1).isPresent(),x.material()+"/"+x.form());
        }
        if(selector instanceof VanillaNativeRecipeDefinitions.GroupFormSlot x) assertTrue(catalog.form(x.form()).isPresent(),x.form());
        if(selector instanceof VanillaNativeRecipeDefinitions.CraftForm x) {
            assertTrue(catalog.form(x.form()).isPresent(),x.form());
            assertTrue(CatalogRecipeFormResolver.resolve(x.material(),x.form(),1).isPresent(),x.material()+"/"+x.form());
        }
        if(selector instanceof VanillaNativeRecipeDefinitions.CraftGroupForm x) assertTrue(catalog.form(x.form()).isPresent(),x.form());
        if(selector instanceof VanillaNativeRecipeDefinitions.CraftAlternatives x) x.choices().forEach(y->assertCatalogForm(catalog,y));
        if(selector instanceof VanillaNativeRecipeDefinitions.RemovedRecipeResultSlot x) x.probeGrid().forEach(y->assertCatalogForm(catalog,y));
    }

    private static VanillaNativeRecipeDefinitions.RemovalSlot e(){return new VanillaNativeRecipeDefinitions.EmptySlot();}
    private static VanillaNativeRecipeDefinitions.RemovalSlot i(String id){return new VanillaNativeRecipeDefinitions.ItemSlot(NamespacedId.parse(id));}
    private static VanillaNativeRecipeDefinitions.RemovalSlot d(String symbol){return f("dust",symbol);}
    private static VanillaNativeRecipeDefinitions.RemovalSlot n(String symbol){return f("ingot",symbol);}
    private static VanillaNativeRecipeDefinitions.RemovalSlot f(String form,String symbol){return new VanillaNativeRecipeDefinitions.FormSlot(form,MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id());}
    private static List<VanillaNativeRecipeDefinitions.RemovalSlot> g(VanillaNativeRecipeDefinitions.RemovalSlot... slots){var r=new java.util.ArrayList<VanillaNativeRecipeDefinitions.RemovalSlot>(java.util.Collections.nCopies(9,e()));for(int x=0;x<slots.length;x++)r.set(x,slots[x]);return List.copyOf(r);}

    @Test
    void petrifiedPaperAndStoneTemplatesRetainExactGridsAndCounts() {
        var rules = VanillaNativeRecipeDefinitions.otherNativeTemplates();
        assertRule(rules, 398, "form:stick:petrified_wood", 9, List.of("X", "X"),
            Map.of('X', "form:rock:petrified_wood"), "fixed");
        assertRule(rules, 399, "form:plate:petrified_wood", 9, List.of("XX", "XX"),
            Map.of('X', "form:rock:petrified_wood"), "fixed");
        assertRule(rules, 400, "minecraft:petrified_oak_slab", 9, List.of("XX"),
            Map.of('X', "form:rock:petrified_wood"), "fixed");
        assertRule(rules, 401, "form:plate_tiny:paper", 9, List.of("b ", " X"),
            Map.of('b', "tool:craftingToolBlade", 'X', "item:minecraft:paper"), "fixed");
        assertRule(rules, 402, "form:plate_tiny:paper", 9, List.of("q ", " X"),
            Map.of('q', "tool:craftingToolScissors", 'X', "item:minecraft:paper"), "fixed");
        assertRule(rules, 411, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "tag:buttonStone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed");
        assertRule(rules, 412, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "form:rock:stone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed");
        assertRule(rules, 413, "form:gear:stone", 1, List.of("SPS", "PfP", "SPS"),
            Map.of('S', "form:stick:stone", 'P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed");
        assertRule(rules, 414, "form:gear_small:stone", 1, List.of("P ", " f"),
            Map.of('P', "item:minecraft:stone", 'f', "tool:craftingToolFile"), "fixed");
    }

    @Test
    void materialLoopsKeepTheirSourcePredicatesAndToolPlacement() {
        var rules = VanillaNativeRecipeDefinitions.otherNativeTemplates();
        assertRule(rules, 404, "form:ring:$material", 1, List.of("k", "X"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Wax");
        assertRule(rules, 405, "form:casing_small:$material", 1, List.of("X", "k"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Wax");
        assertRule(rules, 408, "form:ring:$material", 1, List.of("k", "X"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Rubber");
        assertRule(rules, 409, "form:casing_small:$material", 1, List.of("X", "k"),
            Map.of('k', "tool:craftingToolKnife", 'X', "form:plate:$material"), "group:Rubber");
        assertRule(rules, 417, "form:gear_small:$material", 1,
            List.of("P ", "$stone? f: h"),
            Map.of('P', "form:plate:$material", 'f', "tool:craftingToolFile", 'h', "tool:craftingToolHardHammer"),
            "materials:valid,!coated,!wood,self-target;only-if-result,no-collision-check");
    }

    @Test
    void furnaceNativeRulesKeepWildcardInputsAndNoExperienceOrFoodFlags() {
        var rules = VanillaNativeRecipeDefinitions.vanillaFurnaceRules();
        assertEquals(List.of(962, 963), rules.stream().map(VanillaNativeRecipeDefinitions.Rule::sourceLine).toList());
        assertEquals(Set.of("wildcard-input", "no-xp", "not-food", "not-hidden"), rules.get(0).flags());
        assertEquals("item:minecraft:sticky_piston", rules.get(0).keys().get('I'));
        assertEquals("item:minecraft:piston", rules.get(0).result());
        assertEquals("item:minecraft:glass_bottle", rules.get(1).keys().get('I'));
        assertEquals("item:minecraft:glass_pane", rules.get(1).result());
    }

    private static void assertRule(List<VanillaNativeRecipeDefinitions.Rule> rules, int line,
            String result, long count, List<String> pattern, Map<Character, String> keys, String expansion) {
        var rule = rules.stream().filter(candidate -> candidate.sourceLine() == line).findFirst().orElseThrow();
        assertEquals(result, rule.result());
        assertEquals(count, rule.resultCount());
        assertEquals(pattern, rule.pattern());
        assertEquals(keys, rule.keys());
        assertEquals(expansion, rule.expansion());
    }
}

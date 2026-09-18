// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;

/** All42 Bath source calls in Handlers661-728; ten Mana calls remain conditional on their real fluid. */
public final class MaterialBathRuleDefinitions {
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<MaterialTransformationRuleDefinitions.SourceRule> RULES = definitions();
    private MaterialBathRuleDefinitions() {}
    public static List<MaterialTransformationRuleDefinitions.SourceRule> all() { return RULES; }

    private static List<MaterialTransformationRuleDefinitions.SourceRule> definitions() {
        var result = new ArrayList<MaterialTransformationRuleDefinitions.SourceRule>();
        var oils = List.of("seedoil", "linoil", "hempoil", "nutoil", "oliveoil", "sunfloweroil", "creosote");
        for (var wood : RuleMaterialProfiles.members("WoodUntreated")) {
            for (int oil = 0; oil < oils.size(); oil++) {
                add(result, 661 + oil, wood.materialId(), "MT.WoodTreated", fixed(oils.get(oil), 100));
            }
            add(result, 668, wood.materialId(), "MT.WoodPolished", fixed("fishoil", 1000));
            add(result, 669, wood.materialId(), "MT.WoodPolished", fixed("whaleoil", 500));
        }
        if (FLUIDS.resolveLegacyName("mana").isPresent()) {
            for (var material : RuleMaterialProfiles.members("Fe")) {
                add(result, 680, material.materialId(), "MT.Thaumium", fixed("mana", 250));
            }
            for (var material : RuleMaterialProfiles.members("Steel")) {
                add(result, 682, material.materialId(), "MT.Manasteel", fixed("mana", 125));
            }
            var inputs = List.of("MT.Ag", "MT.Brass", "MT.Au", "MT.Pt", "MT.Sb", "MT.MilkyQuartz", "MT.NetherQuartz", "MT.VoidQuartz");
            var outputs = List.of("MT.AstralSilver", "MT.Orichalcum", "MT.Midasium", "MT.Mithril", "MT.Ardite",
                "MT.NetherQuartz", "MT.CertusQuartz", "MT.CertusQuartz");
            long[] costs = {125, 125, 125, 125, 50, 1, 1, 1};
            for (int index = 0; index < inputs.size(); index++) {
                add(result, 683 + index, id(inputs.get(index)), outputs.get(index), fixed("mana", costs[index]));
            }
        }
        add(result, 692, id("MT.Pb"), "MT.Au", moltenFraction("molten.midasium", 8));
        add(result, 694, id("MT.WOODS.Oak"), "MT.Skyroot", fixed("holywater", 50));
        add(result, 695, id("MT.Amber"), "MT.AmberGolden", fixed("holywater", 250));
        add(result, 696, id("MT.Tanzanite"), "MT.Zanite", fixed("holywater", 250));
        var fieryInputs = List.of("MT.Steeleaf", "MT.MeteoricSteel", "MT.MeteoricBlackSteel", "MT.MeteoricBlueSteel",
            "MT.MeteoricRedSteel", "MT.DamascusSteel");
        var fieryOutputs = List.of("MT.Fireleaf", "MT.MeteoflameSteel", "MT.MeteoflameBlackSteel", "MT.MeteoflameBlueSteel",
            "MT.MeteoflameRedSteel", "MT.FlamascusSteel");
        for (int index = 0; index < fieryInputs.size(); index++) {
            fiery(result, 698 + index * 2, id(fieryInputs.get(index)), fieryOutputs.get(index));
        }
        for (var material : RuleMaterialProfiles.members("Fe")) {
            add(result, 715, material.materialId(), "MT.GildedIron", moltenFraction("molten.gold", 9));
            if (!material.materialId().equals(id("MT.MeteoricSteel"))) fiery(result, 717, material.materialId(), "MT.FierySteel");
        }
        for (var material : RuleMaterialProfiles.members("Steel")) {
            add(result, 722, material.materialId(), "MT.SteelGalvanized", moltenFraction("molten.zinc", 9));
            if (!material.materialId().equals(id("MT.MeteoricSteel"))) fiery(result, 724, material.materialId(), "MT.FierySteel");
        }
        for (var material : RuleMaterialProfiles.members("Diamond")) {
            add(result, 728, material.materialId(), "MT.NetherizedDiamond", moltenFraction("molten.netherite", 4));
        }
        return List.copyOf(result);
    }

    private static void fiery(List<MaterialTransformationRuleDefinitions.SourceRule> result, int line, MaterialId input, String output) {
        // Source FL.make(L): literal144, independent of bottle volume or material fluid metadata.
        add(result, line, input, output, fixed("fieryblood", 144));
        add(result, line + 1, input, output, fixed("fierytears", 144));
    }
    private static MaterialId id(String sourceSymbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(sourceSymbol).orElseThrow().id();
    }
    private static Optional<FluidVolume> fixed(String legacyName, long amount) {
        return FLUIDS.resolveLegacyName(legacyName).map(fluid -> new FluidVolume(fluid.id(), amount));
    }
    private static Optional<FluidVolume> moltenFraction(String legacyName, int denominator) {
        return FLUIDS.resolveLegacyName(legacyName).map(fluid -> new FluidVolume(fluid.id(),
            // FL.Molten.make(material, U/n, T) scales the legacy material-fluid unit L=144;
            // the modern bucket volume stored by the fluid catalog is not this recipe unit.
            RecipeRuleArithmetic.materialInputFluid(144,
                new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE / denominator))));
    }
    private static void add(List<MaterialTransformationRuleDefinitions.SourceRule> result, int line, MaterialId input,
                            String output, Optional<FluidVolume> fluid) {
        if (fluid.isEmpty()) return; // Absent real source fluid does not create a fake fluid or recipe.
        var template = new MaterialRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line + "/" + input.value().path()),
            RecipeMapId.gt6Modern("bath"), input, id(output), List.of(), List.of(fluid.orElseThrow()), List.of(), 144,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), MaterialTransformationRuleDefinitions::allowedPrefix);
        result.add(new MaterialTransformationRuleDefinitions.SourceRule(line, "RM.Bath.add", template));
    }
}


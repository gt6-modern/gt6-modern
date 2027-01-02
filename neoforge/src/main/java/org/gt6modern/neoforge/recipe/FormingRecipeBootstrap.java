// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherEarlyMachineRuleDefinitions;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.gt6modern.core.recipe.rule.B02BasicCircuitRecipes;
import org.gt6modern.core.recipe.rule.B02MagneticSeparatorRecipes;
import org.gt6modern.core.recipe.rule.B03PortablePowerCellRecipes;
import org.gt6modern.core.recipe.rule.OtherEarlyResidualRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherExplosivePressRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherImplosionRuleDefinitions;
import org.gt6modern.core.machine.OtherLateSpecialtyRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherMassfabRuleDefinitions;
import org.gt6modern.core.machine.OtherMidBathRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherMiscMixerRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherNanofabRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherReplicatorRuleDefinitions;
import org.gt6modern.core.recipe.rule.VanillaExplosivePressRuleDefinitions;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodBeamProcessingRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodLogProcessingRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodPlankProcessingRuleDefinitions;

/**
 * Publishes the immutable forming domain and the reviewed F04 executable-catalog domains through
 * the shared consumer. The nonstandard Fusion domain is intentionally not published here: it has
 * no ordinary machine-driven consumer yet (see {@code core/rule/OtherFusionProcessingRecipesTest}
 * for its startup-energy profile semantics).
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class FormingRecipeBootstrap {
    private FormingRecipeBootstrap() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UniversalProcessingRecipeManager.registerDomain("forming", FormingRuleCatalog::all);
            UniversalProcessingRecipeManager.registerDomain("f04_vanilla_fixed_machine",
                VanillaFixedMachineRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_coke_oven_additional",
                OtherCokeOvenRuleDefinitions::additional24);
            UniversalProcessingRecipeManager.registerDomain("f04_wood_log", WoodLogProcessingRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_wood_beam", WoodBeamProcessingRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_wood_plank", WoodPlankProcessingRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_early_machine", OtherEarlyMachineRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("b02_advanced_manufacturing", B02AdvancedManufacturingRecipes::all);
            UniversalProcessingRecipeManager.registerDomain("b02_basic_circuit", B02BasicCircuitRecipes::all);
            UniversalProcessingRecipeManager.registerDomain("f04_early_residual", OtherEarlyResidualRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_mid_bath", OtherMidBathRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_late_specialty", OtherLateSpecialtyRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_explosive_press", OtherExplosivePressRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_implosion", OtherImplosionRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_massfab", OtherMassfabRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_misc_mixer", OtherMiscMixerRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_nanofab", OtherNanofabRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_replicator", OtherReplicatorRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("f04_vanilla_explosive_press",
                VanillaExplosivePressRuleDefinitions::all);
            UniversalProcessingRecipeManager.registerDomain("b02_magnetic_separator", B02MagneticSeparatorRecipes::all);
            UniversalProcessingRecipeManager.registerDomain("b03_portable_power_cell",
                B03PortablePowerCellRecipes::all);
        });
    }
}


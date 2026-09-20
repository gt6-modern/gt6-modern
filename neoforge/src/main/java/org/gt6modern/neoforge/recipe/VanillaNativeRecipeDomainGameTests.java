// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftAlternatives;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftingRule;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.DeprecatedLegacyIdentity;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.ExternalCraftSelector;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.GroupFormSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.RemovedRecipeResultSlot;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Actual registry-backed census for the finite F04 native selector bridge. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class VanillaNativeRecipeDomainGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void everyOwnedStaticCraftingIdentityResolvesWithoutAbortingItsFamily(GameTestHelper helper) {
        var failures = new ArrayList<String>();
        var rules = new ArrayList<CraftingRule>();
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaMossCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.otherCraftingRules());
        for (CraftingRule rule : rules) audit(rule, failures);
        require(failures.isEmpty(), "Unresolved owned native identities: " + String.join(", ", failures));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void groupIngredientAcceptsAMemberAndRejectsSameItemWithForeignMaterial(GameTestHelper helper) {
        var selector = new VanillaNativeRecipeDefinitions.CraftGroupForm("plate", "Fe");
        var ingredient = VanillaNativeSelectorAdapter.ingredient(selector).orElseThrow()
            .ingredient().orElseThrow();
        var iron = MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "plate", 1);
        var gold = MaterialFormStacks.create(MaterialId.gt6Modern("gold"), "plate", 1);
        require(ingredient.test(iron), "Fe plate group rejected its iron member");
        require(!ingredient.test(gold), "Fe plate group accepted same shared item with gold material_id");
        require(VanillaNativeSelectorAdapter.ingredient(selector, MaterialId.gt6Modern("water")).isEmpty(),
            "A bound material without the required form must skip instead of constructing or throwing");
        var stone = VanillaNativeSelectorAdapter.materialProfiles(
            "valid,!coated,!wood,self-target,stone");
        var nonStone = VanillaNativeSelectorAdapter.materialProfiles(
            "valid,!coated,!wood,self-target,!stone");
        require(!stone.isEmpty(), "Source stone material predicate resolved no profiles");
        require(!nonStone.isEmpty(), "Source non-stone material predicate resolved no profiles");
        for (var profile : stone) require(sourceGearMaterial(profile, true),
            "Stone source predicate admitted " + profile.materialId());
        for (var profile : nonStone) require(sourceGearMaterial(profile, false),
            "Non-stone source predicate admitted " + profile.materialId());
        helper.succeed();
    }

    private static boolean sourceGearMaterial(
        org.gt6modern.core.recipe.rule.RuleMaterialProfile profile, boolean stone
    ) {
        return !profile.hasProperty("INVALID_MATERIAL")
            && !profile.hasProperty("COATED")
            && !profile.hasProperty("WOOD")
            && profile.hasProperty("STONE") == stone;
    }

    @GameTest(template = TEMPLATE)
    public void publishesProbeReplacementsAndKeepsBufferedSameOutputVariants(GameTestHelper helper) {
        var paths = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
            .map(holder -> holder.id())
            .filter(id -> id.getNamespace().equals("gt6modern") && id.getPath().startsWith("native/"))
            .map(id -> id.getPath()).toList();
        for (int line : List.of(91, 105, 108, 120)) {
            require(hasSourceLine(paths, "vanilla", line),
                "Existing vanilla probe result must publish replacement source line " + line);
        }
        for (int line : List.of(384, 385, 386)) {
            require(hasSourceLine(paths, "vanilla", line),
                "Buffered same-output recipe was deleted inside its own domain at source line " + line);
        }
        for (int line : VanillaNativeRecipeDefinitions.defaultDisabledCraftingSourceLines()) {
            require(!hasSourceLine(paths, "vanilla", line),
                "Default-disabled mutually exclusive source branch was published at line " + line);
        }
        helper.succeed();
    }

    private static void audit(CraftingRule rule, List<String> failures) {
        if (rule.result() instanceof DeprecatedLegacyIdentity || allSelectorsConditional(rule)) return;
        List<MaterialId> materials = VanillaNativeSelectorAdapter.outputMaterials(rule.result());
        if (rule.sourceLine() == 417 && rule.result() instanceof GroupFormSlot) {
            require(!materials.isEmpty(), "Source 417 must retain its output material census");
            materials = materials.stream().filter(material ->
                org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
                    .supports(material, "plate")).toList();
            if (materials.isEmpty()) return;
        }
        if (rule.result() instanceof GroupFormSlot && materials.isEmpty()) {
            failures.add(rule.sourceLine() + ":output-group");
            return;
        }
        if (materials.isEmpty()) materials = java.util.Collections.singletonList(null);
        for (MaterialId material : materials) {
            for (var entry : rule.keys().entrySet()) {
                if (conditional(entry.getValue())) continue;
                if (VanillaNativeSelectorAdapter.ingredient(entry.getValue(), material).isEmpty()) {
                    failures.add(rule.sourceLine() + ":key-" + entry.getKey());
                }
            }
            for (int index = 0; index < rule.ingredients().size(); index++) {
                var selector = rule.ingredients().get(index);
                if (!conditional(selector)
                    && VanillaNativeSelectorAdapter.ingredient(selector, material).isEmpty()) {
                    failures.add(rule.sourceLine() + ":ingredient-" + index);
                }
            }
            if (rule.result() instanceof RemovedRecipeResultSlot removed) {
                for (int index = 0; index < removed.probeGrid().size(); index++) {
                    var slot = removed.probeGrid().get(index);
                    if (!(slot instanceof VanillaNativeRecipeDefinitions.EmptySlot)
                        && VanillaNativeSelectorAdapter.removalStack(slot).isEmpty()) {
                        failures.add(rule.sourceLine() + ":probe-" + index);
                    }
                }
            } else if (VanillaNativeSelectorAdapter.output(rule.result(), rule.resultCount(), material).isEmpty()) {
                failures.add(rule.sourceLine() + ":output");
            }
        }
    }

    private static boolean allSelectorsConditional(CraftingRule rule) {
        return rule.keys().values().stream().anyMatch(VanillaNativeRecipeDomainGameTests::conditional)
            || rule.ingredients().stream().anyMatch(VanillaNativeRecipeDomainGameTests::conditional);
    }

    private static boolean conditional(VanillaNativeRecipeDefinitions.CraftingSelector selector) {
        if (selector instanceof ExternalCraftSelector || selector instanceof DeprecatedLegacyIdentity) return true;
        if (selector instanceof CraftAlternatives alternatives) {
            return alternatives.choices().stream().allMatch(VanillaNativeRecipeDomainGameTests::conditional);
        }
        return false;
    }

    private static boolean hasSourceLine(List<String> paths, String family, int line) {
        String prefix = "native/" + family + "/" + line + "/";
        return paths.stream().anyMatch(path -> path.startsWith(prefix));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

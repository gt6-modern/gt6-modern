// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.neoforge.recipe.OreDictionaryProcessingDomain;

/**
 * Clean-install source-availability regression around the optional legacy rubber-tree-sap
 * callback: pinned {@code Loader_Recipes_OreDict.java:176} registers the
 * {@code gt6modern:rubber_log} squeezer callback of line 177 only when
 * {@code FL.Resin_Rubber.exists()} (pinned {@code gregapi/data/FL.java}:246,
 * {@code fluidrubbertreesap}). The current PR208 fluid catalog decodes no
 * {@code fluidrubbertreesap} or {@code resin_rubber} entry, so the legacy availability
 * guard is legitimately unmet and the optional route must stay unpublished. This is not a
 * claim that the rubber-resin byproduct was fixed; the optional external fluid adapter
 * remains deferred to compat work.
 *
 * <p>Uses the real fluid catalog and the real publication domain with the real registries,
 * without injecting a resolver.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryRubberResinGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String RUBBER_LOG = "gt6modern:rubber_log";
    private static final List<String> LEGACY_RESIN_RUBBER_FLUIDS =
        List.of("fluidrubbertreesap", "resin_rubber");

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void cleanInstallLeavesOptionalResinRubberCallbackUnpublished(GameTestHelper helper) {
        var catalog = CompleteFluidCatalog.loadDefault();
        for (String legacy : LEGACY_RESIN_RUBBER_FLUIDS) {
            if (catalog.resolveLegacyName(legacy).isPresent()
                    || catalog.get(FluidId.gt6Modern(legacy)).isPresent()) {
                throw new GameTestAssertException(
                    "clean-install fluid catalog unexpectedly resolves " + legacy);
            }
        }
        var recipes = OreDictionaryProcessingDomain.prepare(helper.getLevel().registryAccess());
        boolean published = recipes.stream()
            .filter(recipe -> recipe.id().value().path().startsWith("oredict/wood/177/"))
            .anyMatch(recipe -> !recipe.itemInputs().isEmpty()
                && recipe.itemInputs().getFirst().selector()
                    instanceof RecipeItemSelector.Item item
                && item.itemId().toString().equals(RUBBER_LOG));
        if (published) {
            throw new GameTestAssertException(
                "source177 rubber_log route published although legacy FL.Resin_Rubber "
                    + "does not exist");
        }
        helper.succeed();
    }
}

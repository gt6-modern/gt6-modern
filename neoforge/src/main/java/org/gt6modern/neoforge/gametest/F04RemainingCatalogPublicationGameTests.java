// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherEarlyMachineRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherEarlyResidualRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherExplosivePressRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherFusionProcessingRecipes;
import org.gt6modern.core.recipe.rule.OtherImplosionRuleDefinitions;
import org.gt6modern.core.machine.OtherLateSpecialtyRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherMassfabRuleDefinitions;
import org.gt6modern.core.machine.OtherMidBathRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherMiscMixerRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherNanofabRuleDefinitions;
import org.gt6modern.core.recipe.rule.OtherReplicatorRuleDefinitions;
import org.gt6modern.core.recipe.rule.VanillaExplosivePressRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodBeamProcessingRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodLogProcessingRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodPlankProcessingRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.slf4j.Logger;

/**
 * Regression for the remaining F04 executable-catalog publication obligation: every
 * supported core definition family other than the already-published forming and
 * vanilla-fixed-machine domains must be reachable through the live
 * {@link UniversalProcessingRecipeManager#index} built by the running server.
 *
 * <p>Coke uses {@link OtherCokeOvenRuleDefinitions#additional24()} so already reviewed
 * generated rows cannot create a false pass; wood beam fireproofing lives in the forming
 * domain and its dedicated class, so only the remaining wood beam routes are asserted.
 * Identity is exact recipe-ID equality: an unrelated same-shape recipe never satisfies a
 * family, and one matched family never proves the others.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class F04RemainingCatalogPublicationGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final Logger LOGGER = LogUtils.getLogger();

    private record Family(String name, Supplier<List<UniversalProcessingRecipe>> source) {
    }

    private static final List<Family> FAMILIES = List.of(
        new Family("coke.additional24", OtherCokeOvenRuleDefinitions::additional24),
        new Family("wood_log", WoodLogProcessingRuleDefinitions::all),
        new Family("wood_beam", WoodBeamProcessingRuleDefinitions::all),
        new Family("wood_plank", WoodPlankProcessingRuleDefinitions::all),
        new Family("early_machine", OtherEarlyMachineRuleDefinitions::all),
        new Family("early_residual", OtherEarlyResidualRuleDefinitions::all),
        new Family("mid_bath", OtherMidBathRuleDefinitions::all),
        new Family("late_specialty", OtherLateSpecialtyRuleDefinitions::all),
        new Family("explosive_press", OtherExplosivePressRuleDefinitions::all),
        new Family("implosion", OtherImplosionRuleDefinitions::all),
        new Family("massfab", OtherMassfabRuleDefinitions::all),
        new Family("misc_mixer", OtherMiscMixerRuleDefinitions::all),
        new Family("nanofab", OtherNanofabRuleDefinitions::all),
        new Family("replicator", OtherReplicatorRuleDefinitions::all),
        new Family("vanilla_explosive_press", VanillaExplosivePressRuleDefinitions::all));

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void productionIndexExposesEveryRemainingExecutableCatalogFamily(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        UniversalRecipeIndex index = UniversalProcessingRecipeManager.instance().index(registries);
        var adapter = new ItemStackRecipeAdapter();

        var outcomes = new ArrayList<String>();
        var failedLabels = new ArrayList<String>();
        for (Family family : FAMILIES) {
            var expected = family.source().get();
            if (expected.isEmpty()) {
                outcomes.add(family.name() + ": EMPTY (unexpected core definition family)");
                failedLabels.add(family.name());
                continue;
            }

            // Select the first recipe whose inputs fully materialize from real registries; no index probes here.
            UniversalProcessingRecipe chosen = null;
            List<RecipeItemStack> chosenItems = null;
            var gaps = new ArrayList<String>();
            for (UniversalProcessingRecipe recipe : expected) {
                var items = new ArrayList<RecipeItemStack>();
                String gap = null;
                for (RecipeIngredient ingredient : recipe.itemInputs()) {
                    var probe = probeIngredient(ingredient, registries, adapter);
                    if (probe.gap() != null) {
                        gap = probe.gap();
                        break;
                    }
                    items.add(probe.candidate());
                }
                if (gap != null) {
                    if (gaps.size() < 3) gaps.add(gap);
                    continue;
                }
                chosen = recipe;
                chosenItems = items;
                break;
            }
            if (chosen == null) {
                outcomes.add(family.name() + ": MATERIALIZATION-GAP gaps=" + gaps);
                failedLabels.add(family.name());
                continue;
            }

            // One exact-ID lookup per family.
            var found = index.findMachineDriven(chosen.recipeMapId(), chosen.selector(), chosenItems,
                chosen.fluidInputs(), Long.MAX_VALUE);
            if (found.isEmpty()) {
                outcomes.add(family.name() + ": MISSING expected=" + chosen.id());
                failedLabels.add(family.name());
            } else if (found.get().recipe().id().equals(chosen.id())) {
                outcomes.add(family.name() + ": MATCH id=" + chosen.id());
            } else {
                outcomes.add(family.name() + ": SHADOWED expected=" + chosen.id()
                    + " found=" + found.get().recipe().id());
                failedLabels.add(family.name());
            }
        }
        if (!failedLabels.isEmpty()) {
            LOGGER.info("F04 ordinary catalog publication outcomes:\n{}", String.join("\n", outcomes));
            require(false, "F04 ordinary families not published: " + String.join(", ", failedLabels));
        }
        helper.succeed();
    }

    /**
     * Fusion is intentionally nonstandard (startup-energy semantics) and has no ordinary
     * machine-driven consumer; it must remain excluded from the ordinary index rather than count
     * as positive publication. Profile semantics are covered by the core test.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void fusionFamilyRemainsNonstandardAndExcludedFromOrdinaryIndex(GameTestHelper helper) {
        var fusion = OtherFusionProcessingRecipes.all();
        require(fusion.size() == 18, "OtherFusionProcessingRecipes.all() expected 18, got " + fusion.size());
        var first = fusion.get(0);
        require(!first.energyProfile().isStandard()
            && first.energyProfile().specialValueIsStartupEnergy(),
            "fusion recipe unexpectedly standard or without startup-energy semantics");
        UniversalRecipeIndex index = UniversalProcessingRecipeManager.instance().index(
            helper.getLevel().registryAccess());
        var found = index.findMachineDriven(first.recipeMapId(), first.selector(), List.of(),
            first.fluidInputs(), Long.MAX_VALUE);
        require(found.isEmpty() || !found.get().recipe().id().equals(first.id()),
            "ordinary machine-driven index unexpectedly accepts nonstandard fusion recipe " + first.id());
        helper.succeed();
    }

    /** A single materialized candidate stack, or a gap reason when the selector cannot be materialized. */
    private record Probe(RecipeItemStack candidate, String gap) {
    }

    private static Probe probeIngredient(RecipeIngredient ingredient, HolderLookup.Provider registries,
            ItemStackRecipeAdapter adapter) {
        long count = Math.max(1, ingredient.itemCount());
        var selector = ingredient.selector();
        if (selector instanceof RecipeItemSelector.Item item) {
            return probeItem(item.itemId(), item.components(), item.legacyNbt(), count, registries, adapter);
        }
        if (selector instanceof RecipeItemSelector.Tag tag) {
            var ids = tagItemIds(tag.tagId());
            if (ids.isEmpty()) {
                return new Probe(null, "tag " + tag.tagId() + " has no registered items");
            }
            for (NamespacedId id : ids) {
                var probe = probeItem(id, tag.components(), tag.legacyNbt(), count, registries, adapter);
                if (probe.gap() == null) return probe;
            }
            return new Probe(null, "tag " + tag.tagId() + " items failed materialization");
        }
        if (selector instanceof RecipeItemSelector.CatalogMaterial material) {
            var components = new TreeMap<NamespacedId, String>();
            components.put(NamespacedId.parse("gt6modern:material_id"), "\"" + material.materialId() + "\"");
            return probeItem(MaterialFormKeys.formItemId(material.formPath()),
                components, Optional.empty(), count, registries, adapter);
        }
        if (selector instanceof RecipeItemSelector.EmptySlot) {
            return new Probe(RecipeItemStack.emptySlot(), null);
        }
        return new Probe(null, "unsupported selector " + selector.getClass().getSimpleName()
            + " (no registry material-form builder available)");
    }

    /**
     * Materialize one real registry item into a core stack through the production adapter, so
     * actual item identity, tags and components are honored rather than invented. Required
     * selector components are applied via the adapter's own output conversion.
     */
    private static Probe probeItem(NamespacedId id, Map<NamespacedId, String> components,
            Optional<String> legacyNbt, long count, HolderLookup.Provider registries,
            ItemStackRecipeAdapter adapter) {
        var key = ResourceLocation.parse(id.toString());
        if (!BuiltInRegistries.ITEM.containsKey(key)) {
            return new Probe(null, "unavailable registry item " + id);
        }
        Item item = BuiltInRegistries.ITEM.get(key);
        ItemStack stack;
        if (components.isEmpty() && legacyNbt.isEmpty()) {
            stack = new ItemStack(item, Math.toIntExact(Math.min(count, Integer.MAX_VALUE)));
        } else {
            var added = new TreeMap<NamespacedId, String>(components);
            legacyNbt.ifPresent(nbt -> added.put(NamespacedId.parse("minecraft:custom_data"), nbt));
            var core = new RecipeItemStack(id, count, Set.of(), Map.of(),
                new RecipeComponentPatch(added, Set.of()), Optional.empty());
            try {
                stack = adapter.toMinecraftOutput(core, registries);
            } catch (RuntimeException ex) {
                return new Probe(null, "could not materialize components for " + id);
            }
        }
        var core = adapter.toRecipeInput(stack, registries);
        if (core.isEmpty()) {
            return new Probe(null, "empty stack after conversion for " + id);
        }
        return new Probe(core.get(), null);
    }

    /** Actual item ids registered under a tag in the running server's item registry. */
    private static List<NamespacedId> tagItemIds(NamespacedId tagId) {
        var tag = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM,
            ResourceLocation.parse(tagId.toString())));
        if (tag.isEmpty()) return List.of();
        var ids = new ArrayList<NamespacedId>();
        tag.get().stream().forEach(holder -> {
            var key = BuiltInRegistries.ITEM.getKey(holder.value());
            if (key != null) ids.add(NamespacedId.parse(key.toString()));
        });
        return ids;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.HolderLookup;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.FluidProcessingRecipe;

public final class UniversalProcessingRecipeManager {
    private static final Map<String, Supplier<? extends Collection<UniversalProcessingRecipe>>> DOMAINS = new TreeMap<>();
    private static final UniversalProcessingRecipeManager INSTANCE = new UniversalProcessingRecipeManager();
    private final ProcessingRecipeManager materialRecipes;
    private final FluidProcessingRecipeManager fluidRecipes;
    private volatile List<UniversalProcessingRecipe> recipes = List.of();
    private Cache cached;
    public static UniversalProcessingRecipeManager instance() { return INSTANCE; }
    public UniversalProcessingRecipeManager() {
        this(ProcessingRecipeManager.instance(), FluidProcessingRecipeManager.instance());
        recipes = List.copyOf(org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes.all());
    }
    public UniversalProcessingRecipeManager(ProcessingRecipeManager materialRecipes,
            FluidProcessingRecipeManager fluidRecipes) {
        this.materialRecipes = java.util.Objects.requireNonNull(materialRecipes);
        this.fluidRecipes = java.util.Objects.requireNonNull(fluidRecipes);
    }
    synchronized void replace(Collection<UniversalProcessingRecipe> recipes) {
        var replacement = List.copyOf(recipes);
        new UniversalRecipeIndex(replacement);
        if (cached != null) {
            replace(replacement, cached.registries());
            return;
        }
        this.recipes = replacement;
    }
    synchronized void replace(Collection<UniversalProcessingRecipe> recipes, HolderLookup.Provider registries) {
        var replacement = List.copyOf(recipes);
        var materials = materialRecipes.recipes();
        var fluids = fluidRecipes.recipes();
        var domains = domainSnapshots();
        var index = build(registries, replacement, materials, fluids, domains);
        this.recipes = replacement;
        cached = new Cache(registries, replacement, materials, fluids, domains, index);
    }
    synchronized void replaceAll(ProcessingRecipeManager.State materials,
            FluidProcessingRecipeManager.State fluids, Collection<UniversalProcessingRecipe> universal,
            HolderLookup.Provider registries) {
        var replacement=List.copyOf(universal);
        var domains=domainSnapshots();
        var index=build(registries,replacement,materials.recipes(),fluids.recipes(),domains);
        // Every decoder, adapter and index constructor has succeeded before the first visible mutation.
        synchronized (ProcessingRecipePublication.LOCK) {
            materialRecipes.publish(materials);
            fluidRecipes.publish(fluids);
            recipes=replacement;
            cached=new Cache(registries,replacement,materials.recipes(),fluids.recipes(),domains,index);
        }
    }
    public static synchronized void registerDomain(String domainId,
            Supplier<? extends Collection<UniversalProcessingRecipe>> recipes) {
        java.util.Objects.requireNonNull(recipes);
        if (domainId == null || domainId.isBlank()) throw new IllegalArgumentException("Empty recipe domain");
        if (DOMAINS.containsKey(domainId)) throw new IllegalArgumentException("Duplicate recipe domain: " + domainId);
        DOMAINS.put(domainId, recipes);
    }
    private static List<Collection<UniversalProcessingRecipe>> domainSnapshots() {
        var snapshots = new ArrayList<Collection<UniversalProcessingRecipe>>();
        synchronized (UniversalProcessingRecipeManager.class) {
            for (var domain : DOMAINS.values()) snapshots.add(java.util.Objects.requireNonNull(domain.get()));
        }
        return List.copyOf(snapshots);
    }
    public synchronized UniversalRecipeIndex index(HolderLookup.Provider registries) {
        synchronized (ProcessingRecipePublication.LOCK) {
        var materials = materialRecipes.recipes();
        var fluids = fluidRecipes.recipes();
        var domains = domainSnapshots();
        if (cached != null && cached.registries() == registries && cached.universal() == recipes
                && cached.materials() == materials && cached.fluids() == fluids && sameSnapshots(cached.domains(), domains)) {
            return cached.index();
        }
        var index = build(registries, recipes, materials, fluids, domains);
        cached = new Cache(registries, recipes, materials, fluids, domains, index);
        return index;
        }
    }
    private static boolean sameSnapshots(List<Collection<UniversalProcessingRecipe>> first,
            List<Collection<UniversalProcessingRecipe>> second) {
        if (first.size() != second.size()) return false;
        for (int index = 0; index < first.size(); index++) if (first.get(index) != second.get(index)) return false;
        return true;
    }
    private static UniversalRecipeIndex build(HolderLookup.Provider registries,
            List<UniversalProcessingRecipe> universal, List<ProcessingRecipe> materials,
            List<FluidProcessingRecipe> fluids, List<Collection<UniversalProcessingRecipe>> domains) {
        var combined = new ArrayList<UniversalProcessingRecipe>();
        for (var recipe : universal) combined.add(normalize(recipe, registries));
        for (var domain : domains) for (var recipe : domain) combined.add(normalize(recipe, registries));
        var adapter = new ItemStackRecipeAdapter();
        for (var legacy : materials) {
            var inputs = legacy.itemInputs().stream().map(input -> new RecipeIngredient(
                new RecipeItemSelector.Material(input.variant()), input.itemCount())).toList();
            var outputs = legacy.outputs().stream().map(output -> adapter.toRecipeInput(
                adapter.toMinecraftOutput(output), registries).orElseThrow()).toList();
            combined.add(new UniversalProcessingRecipe(legacy.id(), legacy.recipeMapId(), inputs,
                outputs, legacy.outputChances(), legacy.fluidInputs(), legacy.fluidOutputs(),
                legacy.durationTicks(), legacy.energy(), legacy.specialValue(), legacy.flags()));
        }
        for (var legacy : fluids) {
            combined.add(new UniversalProcessingRecipe(legacy.id(), legacy.recipeMapId(), List.of(),
                List.of(), List.of(), legacy.fluidInputs(), legacy.fluidOutputs(),
                legacy.durationTicks(), legacy.requiredEnergy(), 0,
                org.gt6modern.core.recipe.RecipeFlags.LEGACY_DEFAULTS, legacy.selector()));
        }
        return new UniversalRecipeIndex(combined);
    }
    private static UniversalProcessingRecipe normalize(UniversalProcessingRecipe recipe,
            HolderLookup.Provider registries) {
        return UniversalProcessingRecipeJson.decode(
            net.minecraft.resources.ResourceLocation.parse(recipe.id().toString()),
            UniversalProcessingRecipeJson.encode(recipe, registries), registries);
    }
    /** Validate an off-side domain before its owner publishes a new immutable supplier snapshot. */
    public static List<UniversalProcessingRecipe> validateDomain(
            Collection<UniversalProcessingRecipe> recipes, HolderLookup.Provider registries) {
        var normalized = recipes.stream().map(recipe -> normalize(recipe, registries)).toList();
        new UniversalRecipeIndex(normalized);
        return normalized;
    }
    public synchronized List<UniversalProcessingRecipe> validateDomain(String domainId,
            Collection<UniversalProcessingRecipe> recipes, HolderLookup.Provider registries) {
        var normalized = validateDomain(recipes, registries);
        var domains = new ArrayList<Collection<UniversalProcessingRecipe>>();
        synchronized (UniversalProcessingRecipeManager.class) {
            if (!DOMAINS.containsKey(domainId)) throw new IllegalArgumentException("Unknown recipe domain: " + domainId);
            for (var entry : DOMAINS.entrySet()) {
                domains.add(entry.getKey().equals(domainId) ? normalized : java.util.Objects.requireNonNull(entry.getValue().get()));
            }
        }
        // The owning server-thread reload callback publishes its supplier snapshot only after this succeeds.
        build(registries, this.recipes, materialRecipes.recipes(), fluidRecipes.recipes(), List.copyOf(domains));
        return normalized;
    }
    private record Cache(HolderLookup.Provider registries, List<UniversalProcessingRecipe> universal,
            List<ProcessingRecipe> materials, List<FluidProcessingRecipe> fluids,
            List<Collection<UniversalProcessingRecipe>> domains, UniversalRecipeIndex index) {}
}

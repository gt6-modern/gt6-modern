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
    private static final Map<String, java.util.function.Function<HolderLookup.Provider,
        ? extends Collection<UniversalProcessingRecipe>>> TAG_PRODUCERS = new TreeMap<>();
    private static volatile Map<String,List<UniversalProcessingRecipe>> tagSnapshots = Map.of();
    private static final UniversalProcessingRecipeManager INSTANCE = new UniversalProcessingRecipeManager();
    private final ProcessingRecipeManager materialRecipes;
    private final FluidProcessingRecipeManager fluidRecipes;
    private volatile List<UniversalProcessingRecipe> recipes = List.of();
    private Cache cached;
    public static UniversalProcessingRecipeManager instance() { return INSTANCE; }
    /** Register a prepare-only source domain; publication belongs to the shared tags-ready transaction. */
    public static synchronized void registerReloadingDomain(String domainId,
            java.util.function.Function<HolderLookup.Provider, ? extends Collection<UniversalProcessingRecipe>> prepare) {
        java.util.Objects.requireNonNull(prepare,"prepare");
        if(domainId==null||domainId.isBlank()) throw new IllegalArgumentException("Empty recipe domain");
        if(DOMAINS.containsKey(domainId)) throw new IllegalArgumentException("Duplicate recipe domain: "+domainId);
        TAG_PRODUCERS.put(domainId,prepare);
        DOMAINS.put(domainId,()->tagSnapshots.getOrDefault(domainId,List.of()));
    }
    /** Prepare every registered tag domain and publish their validated generation together. */
    public synchronized void refreshTagDomains(HolderLookup.Provider registries) {
        java.util.Objects.requireNonNull(registries,"registries");
        Map<String,java.util.function.Function<HolderLookup.Provider,
            ? extends Collection<UniversalProcessingRecipe>>> producers;
        synchronized(UniversalProcessingRecipeManager.class) { producers=new TreeMap<>(TAG_PRODUCERS); }
        var replacements=new TreeMap<String,Collection<UniversalProcessingRecipe>>();
        // No supplier may publish its result: a later producer can still fail.
        for(var entry:producers.entrySet()) replacements.put(entry.getKey(),
            List.copyOf(java.util.Objects.requireNonNull(entry.getValue().apply(registries))));
        replaceReloadingDomains(replacements,registries);
    }
    /** Explicit source-domain refresh uses the same atomic managed-snapshot publication path. */
    public synchronized void replaceReloadingDomains(
            Map<String, ? extends Collection<UniversalProcessingRecipe>> replacements, HolderLookup.Provider registries) {
        java.util.Objects.requireNonNull(replacements,"replacements");
        java.util.Objects.requireNonNull(registries,"registries");
        var normalized=new TreeMap<String,List<UniversalProcessingRecipe>>();
        for(var entry:replacements.entrySet()) normalized.put(entry.getKey(),validateDomain(entry.getValue(),registries));
        // Keep the same lock order as index(): instance -> publication -> domain registry.
        synchronized(ProcessingRecipePublication.LOCK) {
            synchronized(UniversalProcessingRecipeManager.class) {
                for(String id:normalized.keySet()) if(!TAG_PRODUCERS.containsKey(id))
                    throw new IllegalArgumentException("Unknown managed recipe domain: "+id);
                var proposed=new TreeMap<>(tagSnapshots);
                proposed.putAll(normalized);
                var domains=new ArrayList<Collection<UniversalProcessingRecipe>>();
                for(var entry:DOMAINS.entrySet()) domains.add(TAG_PRODUCERS.containsKey(entry.getKey())
                    ? proposed.getOrDefault(entry.getKey(),List.of())
                    : java.util.Objects.requireNonNull(entry.getValue().get()));
                var materials=materialRecipes.recipes();
                var fluids=fluidRecipes.recipes();
                var frozenDomains=List.copyOf(domains);
                var index=build(registries,recipes,materials,fluids,frozenDomains);
                tagSnapshots=Map.copyOf(proposed);
                cached=new Cache(registries,recipes,materials,fluids,frozenDomains,index);
            }
        }
    }

    /**
     * Validate a complete prospective managed-domain replacement without publishing it.
     * Native recipe edits use this before their own commit; the two managers remain
     * deliberately separate transactions.
     */
    public synchronized Map<String, List<UniversalProcessingRecipe>> validateReloadingDomains(
            Map<String, ? extends Collection<UniversalProcessingRecipe>> replacements,
            HolderLookup.Provider registries) {
        java.util.Objects.requireNonNull(replacements, "replacements");
        java.util.Objects.requireNonNull(registries, "registries");
        var normalized = new TreeMap<String, List<UniversalProcessingRecipe>>();
        for (var entry : replacements.entrySet()) {
            normalized.put(entry.getKey(), validateDomain(entry.getValue(), registries));
        }
        synchronized (ProcessingRecipePublication.LOCK) {
            synchronized (UniversalProcessingRecipeManager.class) {
                for (String id : normalized.keySet()) {
                    if (!TAG_PRODUCERS.containsKey(id)) {
                        throw new IllegalArgumentException(
                            "Unknown managed recipe domain: " + id);
                    }
                }
                var proposed = new TreeMap<>(tagSnapshots);
                proposed.putAll(normalized);
                var domains = new ArrayList<Collection<UniversalProcessingRecipe>>();
                for (var entry : DOMAINS.entrySet()) {
                    domains.add(TAG_PRODUCERS.containsKey(entry.getKey())
                        ? proposed.getOrDefault(entry.getKey(), List.of())
                        : java.util.Objects.requireNonNull(entry.getValue().get()));
                }
                build(registries, recipes, materialRecipes.recipes(), fluidRecipes.recipes(),
                    List.copyOf(domains));
            }
        }
        return java.util.Collections.unmodifiableMap(normalized);
    }
    public UniversalProcessingRecipeManager() {
        this(ProcessingRecipeManager.instance(), FluidProcessingRecipeManager.instance());
        recipes = List.copyOf(org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes.all());
    }
    public UniversalProcessingRecipeManager(ProcessingRecipeManager materialRecipes,
            FluidProcessingRecipeManager fluidRecipes) {
        this.materialRecipes = java.util.Objects.requireNonNull(materialRecipes);
        this.fluidRecipes = java.util.Objects.requireNonNull(fluidRecipes);
    }
    public synchronized List<UniversalProcessingRecipe> recipes() { return recipes; }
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
    /**
     * G08 review: production lookup path for the dynamic Bumblelyzer map
     * (legacy RecipeMapBumblelyzer.findRecipe). Data-driven index lookups
     * cannot express per-component bee analysis, so the ItemStack-level
     * adapter is reachable through the manager like every other map.
     */
    public java.util.Optional<org.gt6modern.neoforge.recipe.bumble.BumblelyzerRecipeAdapter.StackAnalysis>
            findBumblelyzer(net.minecraft.world.item.ItemStack stack) {
        return BUMBLELYZER_ADAPTER.analyze(stack);
    }

    /** Stateless adapter; one static instance keeps the hot lookup allocation-free. */
    private static final org.gt6modern.neoforge.recipe.bumble.BumblelyzerRecipeAdapter BUMBLELYZER_ADAPTER =
            new org.gt6modern.neoforge.recipe.bumble.BumblelyzerRecipeAdapter();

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
        var context = UniversalProcessingRecipeJson.context(registries);
        var combined = new ArrayList<UniversalProcessingRecipe>();
        for (var recipe : universal) combined.add(normalizeShared(recipe, context));
        for (var domain : domains) for (var recipe : domain)
            combined.add(normalizeShared(recipe, context));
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
            // Codex review on PR #258 (2026-09-27, #1): BasicProcessingMachineRuntime consults
            // this universal index before the fluid index, so the projection must not drop a
            // fluid row's reviewed item byproducts (batch-009 drying/centrifuge sluice juice).
            // Convert them exactly like the material branch above; fluid rows carry no item inputs.
            var itemOutputs = legacy.itemOutputs().stream().map(output -> adapter.toRecipeInput(
                adapter.toMinecraftOutput(output), registries).orElseThrow()).toList();
            combined.add(new UniversalProcessingRecipe(legacy.id(), legacy.recipeMapId(), List.of(),
                itemOutputs, legacy.itemOutputChances(), legacy.fluidInputs(), legacy.fluidOutputs(),
                legacy.durationTicks(), legacy.requiredEnergy(), 0,
                org.gt6modern.core.recipe.RecipeFlags.LEGACY_DEFAULTS, legacy.selector()));
        }
        return new UniversalRecipeIndex(combined);
    }
    private static UniversalProcessingRecipe normalizeShared(UniversalProcessingRecipe recipe,
            UniversalProcessingRecipeJson.Context context) {
        var normalized = UniversalProcessingRecipeJson.decode(
            net.minecraft.resources.ResourceLocation.parse(recipe.id().toString()),
            UniversalProcessingRecipeJson.encode(recipe, context), context, recipe);
        if (normalized.equals(recipe)) return recipe;
        return new UniversalProcessingRecipe(
            normalized.id().equals(recipe.id()) ? recipe.id() : normalized.id(),
            normalized.recipeMapId().equals(recipe.recipeMapId())
                ? recipe.recipeMapId() : normalized.recipeMapId(),
            shareEqualElements(recipe.itemInputs(), normalized.itemInputs()),
            shareEqualElements(recipe.itemOutputs(), normalized.itemOutputs()),
            normalized.outputChances().equals(recipe.outputChances())
                ? recipe.outputChances() : normalized.outputChances(),
            shareEqualElements(recipe.fluidInputs(), normalized.fluidInputs()),
            shareEqualElements(recipe.fluidOutputs(), normalized.fluidOutputs()),
            normalized.durationTicks(),
            normalized.energy().equals(recipe.energy()) ? recipe.energy() : normalized.energy(),
            normalized.specialValue(),
            normalized.flags().equals(recipe.flags()) ? recipe.flags() : normalized.flags(),
            normalized.selector(),
            normalized.energyProfile().equals(recipe.energyProfile())
                ? recipe.energyProfile() : normalized.energyProfile());
    }
    private static <T> List<T> shareEqualElements(List<T> original, List<T> normalized) {
        if (normalized.equals(original)) return original;
        var shared = new ArrayList<T>(normalized.size());
        for (int index = 0; index < normalized.size(); index++) {
            var value = normalized.get(index);
            shared.add(index < original.size() && value.equals(original.get(index))
                ? original.get(index) : value);
        }
        return List.copyOf(shared);
    }
    /** Validate an off-side domain before its owner publishes a new immutable supplier snapshot. */
    public static List<UniversalProcessingRecipe> validateDomain(
            Collection<UniversalProcessingRecipe> recipes, HolderLookup.Provider registries) {
        var context = UniversalProcessingRecipeJson.context(registries);
        var normalized = recipes.stream().map(recipe -> normalizeShared(recipe, context)).toList();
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

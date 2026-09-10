// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.resources.ResourceLocation;
import com.mojang.serialization.JsonOps;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Atomic edits to one native manager. Lifecycle registration is deliberately separate. */
public final class NativeRecipeEdits {
    private record Domain(String id, int sourceOrder, Supplier<List<Operation>> operations) {}
    private static final Map<String, Domain> DOMAINS = new LinkedHashMap<>();
    private NativeRecipeEdits() {}

    @FunctionalInterface
    public interface Operation {
        void apply(Editor editor);
    }

    public static synchronized void registerDomain(String domainId, int sourceOrder, Supplier<List<Operation>> operations) {
        if (domainId == null || domainId.isBlank()) throw new IllegalArgumentException("Empty native recipe domain");
        var domain = new Domain(domainId, sourceOrder, Objects.requireNonNull(operations));
        if (DOMAINS.putIfAbsent(domainId, domain) != null) throw new IllegalStateException("Duplicate native recipe domain " + domainId);
    }

    static void applyRegisteredDomains(RecipeManager manager, ServerLevel level) {
        List<Domain> domains;
        synchronized (NativeRecipeEdits.class) {
            domains = DOMAINS.values().stream().sorted(java.util.Comparator.comparingInt(Domain::sourceOrder)
                .thenComparing(Domain::id)).toList();
        }
        var operations = new java.util.ArrayList<Operation>();
        for (var domain : domains) operations.addAll(List.copyOf(domain.operations().get()));
        apply(manager, level, operations);
    }

    public static void apply(RecipeManager manager, ServerLevel level, List<Operation> operations) {
        var editor = new Editor(level, manager.getRecipes());
        for (var operation : List.copyOf(operations)) operation.apply(editor);

        var stagedDomains = editor.stagedReloadingDomains();
        var universal = UniversalProcessingRecipeManager.instance();
        var validatedDomains = stagedDomains.isEmpty() ? Map.<String,
            List<UniversalProcessingRecipe>>of()
            : universal.validateReloadingDomains(stagedDomains, level.registryAccess());

        // Every native operation and every staged-domain validation has succeeded before
        // either manager changes. The two replace calls are intentionally separate
        // transactions; a processing publication failure cannot roll back RecipeManager.
        manager.replaceRecipes(List.copyOf(editor.recipes.values()));
        if (!validatedDomains.isEmpty()) {
            universal.replaceReloadingDomains(validatedDomains, level.registryAccess());
        }
    }

    public static final class Editor {
        private final ServerLevel level;
        private final LinkedHashMap<ResourceLocation, RecipeHolder<?>> recipes = new LinkedHashMap<>();
        private final TreeMap<String, List<UniversalProcessingRecipe>> reloadingDomains =
            new TreeMap<>();

        private Editor(ServerLevel level, Collection<RecipeHolder<?>> original) {
            this.level = Objects.requireNonNull(level);
            for (var holder : original) recipes.put(holder.id(), holder);
        }

        /** Stage one immutable replacement for a managed universal domain in this generation. */
        public void stageReloadingDomain(String domainId,
                Collection<UniversalProcessingRecipe> replacement) {
            if (domainId == null || domainId.isBlank()) {
                throw new IllegalArgumentException("Empty managed recipe domain");
            }
            var frozen = List.copyOf(Objects.requireNonNull(replacement));
            if (reloadingDomains.putIfAbsent(domainId, frozen) != null) {
                throw new IllegalStateException(
                    "Managed recipe domain staged twice: " + domainId);
            }
        }

        private Map<String, List<UniversalProcessingRecipe>> stagedReloadingDomains() {
            return java.util.Collections.unmodifiableMap(reloadingDomains);
        }

        HolderLookup.Provider registryAccess() {
            return level.registryAccess();
        }

        public Optional<ItemStack> smeltingResult(ItemStack input) {
            var recipeInput = new SingleRecipeInput(input);
            for (var holder : recipes.values()) {
                if (holder.value().getType() == RecipeType.SMELTING
                    && holder.value() instanceof AbstractCookingRecipe cooking
                    && cooking.matches(recipeInput, level)) {
                    return Optional.of(cooking.assemble(recipeInput, level.registryAccess()));
                }
            }
            return Optional.empty();
        }

        /** RM.rem_smelting source helper; a precise modern identity is supplied by the source domain. */
        public boolean removeSmelting(ItemStack sourceInput, Ingredient exactIdentity) {
            if (sourceInput.isEmpty()) return false;
            Objects.requireNonNull(exactIdentity);
            var pyrotheum = org.gt6modern.core.material.MaterialId.gt6Modern("pyrotheum");
            if (org.gt6modern.core.content.CompleteContentCatalog.loadDefault().supports(pyrotheum, "dust")) {
                var pyro = org.gt6modern.neoforge.item.MaterialFormStacks.create(pyrotheum, "dust", 1);
                if (!pyro.isEmpty()) {
                    var grid = new java.util.ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
                    grid.set(0, sourceInput.copy());
                    grid.set(1, pyro);
                    removeCrafting(CraftingInput.of(3, 3, grid));
                }
            }
            // RM824-874's Et Futurum smoker/blast branch is conditional on that external mod;
            // it does not authorize deleting modern vanilla cooking types in its absence.
            return removeCooking(RecipeType.SMELTING, exactIdentity) != 0;
        }

        /** Two-stack RM.rem_smelting source helper; implementation follows its focused behavior RED. */
        public boolean removeSmelting(ItemStack sourceInput, Ingredient exactIdentity, ItemStack exactOutput) {
            if (sourceInput.isEmpty() || exactOutput.isEmpty()) return false;
            Objects.requireNonNull(exactIdentity);
            int changed = 0;
            var recipeInput = new SingleRecipeInput(sourceInput);
            var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            for (var holder : List.copyOf(recipes.values())) {
                if (holder.value().getType() != RecipeType.SMELTING
                    || !(holder.value() instanceof AbstractCookingRecipe cooking)
                    || !cooking.matches(recipeInput, level)
                    || !exactIdentity.test(sourceInput)) {
                    continue;
                }
                var output = cooking.assemble(recipeInput, level.registryAccess());
                // Legacy ST.equal(..., T) compares output item identity while ignoring stack size and NBT.
                if (!sameLegacyOutputIdentity(output, exactOutput)) continue;
                var previous = cooking.getIngredients().getFirst();
                var difference = DifferenceIngredient.of(previous, exactIdentity);
                var json = Recipe.CODEC.encodeStart(ops, cooking).getOrThrow().getAsJsonObject();
                if (!json.has("ingredient")) throw new IllegalStateException("Cooking serializer has no editable ingredient: " + holder.id());
                json.add("ingredient", Ingredient.CODEC.encodeStart(ops, difference).getOrThrow());
                var replacement = Recipe.CODEC.parse(ops, json).getOrThrow();
                recipes.put(holder.id(), new RecipeHolder<>(holder.id(), replacement));
                changed++;
            }
            return changed != 0;
        }

        private static boolean sameLegacyOutputIdentity(ItemStack actual, ItemStack expected) {
            if (!ItemStack.isSameItem(actual, expected)) return false;
            // material_id is the modern replacement for legacy damage/meta on shared form items;
            // ordinary vanilla stacks have neither value and retain ST.equal(..., T) wildcard behavior.
            var materialComponent = org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get();
            if (!Objects.equals(actual.get(materialComponent), expected.get(materialComponent))) return false;
            // BLOCK_STATE carries the legacy metadata identity for the finite stateful carriers.
            // Other arbitrary data components remain outside ST.equal(..., T) identity.
            var blockState = net.minecraft.core.component.DataComponents.BLOCK_STATE;
            return Objects.equals(actual.get(blockState), expected.get(blockState));
        }

        public int removeCooking(RecipeType<?> type, Ingredient exactInput) {
            Objects.requireNonNull(exactInput);
            int changed = 0;
            var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            for (var holder : List.copyOf(recipes.values())) {
                if (holder.value().getType() != type || !(holder.value() instanceof AbstractCookingRecipe cooking)) continue;
                var previous = cooking.getIngredients().getFirst();
                // A component-aware excluded ingredient carries its own representative stacks.
                if (java.util.Arrays.stream(exactInput.getItems()).noneMatch(previous::test)) continue;
                var difference = DifferenceIngredient.of(previous, exactInput);
                // Round-trip through the actual serializer, preserving its other fields and subtype.
                var json = Recipe.CODEC.encodeStart(ops, cooking).getOrThrow().getAsJsonObject();
                if (!json.has("ingredient")) throw new IllegalStateException("Cooking serializer has no editable ingredient: " + holder.id());
                json.add("ingredient", Ingredient.CODEC.encodeStart(ops, difference).getOrThrow());
                var replacement = Recipe.CODEC.parse(ops, json).getOrThrow();
                recipes.put(holder.id(), new RecipeHolder<>(holder.id(), replacement));
                changed++;
            }
            return changed;
        }

        /** Observe the first actual crafting result without changing the staged recipe set. */
        public Optional<ItemStack> craftingResult(CraftingInput fullGrid) {
            Objects.requireNonNull(fullGrid);
            for (var holder : recipes.values()) {
                if (!(holder.value() instanceof CraftingRecipe crafting) || !crafting.matches(fullGrid, level)) {
                    continue;
                }
                var result = crafting.assemble(fullGrid, level.registryAccess());
                if (!result.isEmpty()) return Optional.of(result.copy());
            }
            return Optional.empty();
        }

        public int removeCrafting(CraftingInput fullGrid) {
            int changed = 0;
            for (var holder : List.copyOf(recipes.values())) {
                if (holder.value() instanceof CraftingRecipe crafting && crafting.matches(fullGrid, level)
                    && !crafting.assemble(fullGrid, level.registryAccess()).isEmpty()) {
                    recipes.remove(holder.id());
                    changed++;
                }
            }
            return changed;
        }

        /** CR.delate source helper: remove native crafting holders by legacy output identity. */
        public int removeCraftingOutput(ItemStack exactOutput) {
            return removeCraftingOutput(exactOutput, false);
        }

        public boolean hasCraftingOutput(ItemStack exactOutput) {
            if (exactOutput.isEmpty()) return false;
            for (var holder : recipes.values()) {
                if (holder.value() instanceof CraftingRecipe crafting
                    && sameLegacyOutputIdentity(crafting.getResultItem(level.registryAccess()), exactOutput)) {
                    return true;
                }
            }
            return false;
        }

        /** CR.DEF_DEL_OTHER_SHAPED_RECIPES source helper; shapeless holders remain available. */
        public int removeCraftingOutput(ItemStack exactOutput, boolean shapedOnly) {
            if (exactOutput.isEmpty()) return 0;
            int changed = 0;
            for (var holder : List.copyOf(recipes.values())) {
                if (!(holder.value() instanceof CraftingRecipe crafting)) continue;
                if (shapedOnly && !(crafting instanceof net.minecraft.world.item.crafting.ShapedRecipe)
                    && !(crafting instanceof SourceCraftingRecipe)) continue;
                ItemStack output = crafting.getResultItem(level.registryAccess());
                if (!sameLegacyOutputIdentity(output, exactOutput)) continue;
                recipes.remove(holder.id());
                changed++;
            }
            return changed;
        }

        public void put(RecipeHolder<?> recipe) {
            Objects.requireNonNull(recipe);
            recipes.put(recipe.id(), recipe);
        }
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;

/** Source slot plan for RecipeMapHandlerCrushing; registration and runtime lowering stay with the caller. */
public final class CrushingRecipeRule {
    private static final long WHOLE = org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE;
    private static final Set<String> HEXORIUM_HOSTS = Set.of(
        "oreNetherrack", "oreNether", "oreBasalt", "oreKomatiite", "oreDeepslate");

    private CrushingRecipeRule() {}

    public record Data(Optional<FormCatalogEntry> prefix, Optional<MaterialId> material) {}
    public record Input(RecipeItemStack actual, RecipeItemSelector.Item matchingIdentity,
                        Optional<Data> data, boolean prefixBlock, boolean pfaaSands) {}
    public record MaterialFacts(RuleMaterialProfile profile, int legacyNumericId,
                                long effectiveOreMultiplier, long effectiveOreProcessingMultiplier,
                                int effectiveToolQuality, List<MaterialId> materialByproducts) {
        public MaterialFacts {
            Objects.requireNonNull(profile, "profile");
            materialByproducts = List.copyOf(materialByproducts);
        }
    }
    public record SpecialMaterials(Set<MaterialId> hexoriumBlackWhite,
                                   Set<MaterialId> hexoriumRedGreenBlue,
                                   MaterialId mercury, MaterialId cinnabar, MaterialId redstone) {
        public SpecialMaterials {
            hexoriumBlackWhite = Set.copyOf(hexoriumBlackWhite);
            hexoriumRedGreenBlue = Set.copyOf(hexoriumRedGreenBlue);
            Objects.requireNonNull(mercury, "mercury");
            Objects.requireNonNull(cinnabar, "cinnabar");
            Objects.requireNonNull(redstone, "redstone");
        }
    }
    public record OutputSlot(Optional<RecipeItemStack> stack, int chance) {
        public OutputSlot { Objects.requireNonNull(stack, "stack"); }
    }
    public record Candidate(RecipeMapId map, RecipeIngredient input, List<OutputSlot> outputSlots,
                            long durationTicks, EnergyRequirement energy, RecipeFlags flags) {
        public Candidate {
            outputSlots = List.copyOf(outputSlots);
            if (durationTicks <= 0) throw new IllegalArgumentException("Crushing duration must be positive");
        }
    }
    public record ReverseInputs(Optional<Input> oreBlock, Optional<Input> brokenOreBlock,
                                Optional<Input> rawOre, Optional<Input> rawBlock) {}
    public interface ReverseResolver {
        List<MaterialId> targetedCrushing(MaterialId outputMaterial);
        boolean rawOreGenerating(MaterialId outputMaterial);
        ReverseInputs inputs(MaterialId sourceMaterial);
    }
    public record Context(RecipeMapId map, EnergyTypeId energyType, int outputItemSlots,
                          Function<MaterialId, MaterialFacts> materials,
                          Function<String, List<RuleMaterialTarget>> prefixByproducts,
                          RecipeMaterialOutputs.FormResolver forms,
                          SpecialMaterials special, ReverseResolver reverse) {}

    public static Optional<Candidate> using(Input input, Context context) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(context, "context");
        if (input.data().isEmpty()) return Optional.empty();
        Data data = input.data().orElseThrow();
        if (data.prefix().isEmpty() || data.material().isEmpty()) return Optional.empty();
        FormCatalogEntry prefix = data.prefix().orElseThrow();
        MaterialId sourceMaterial = data.material().orElseThrow();
        MaterialFacts source = context.materials().apply(sourceMaterial);
        if (prefix.legacyId().equals("oreBedrock")
                || !prefix.legacyTags().contains("ORE")
                || prefix.legacyTags().contains("DUST_ORE")
                || prefix.legacyTags().contains("IS_CONTAINER")
                || source.profile().hasProperty("ANTIMATTER")
                || input.pfaaSands()) {
            return Optional.empty();
        }

        long multiplier = source.effectiveOreProcessingMultiplier();
        if (HEXORIUM_HOSTS.contains(prefix.legacyId())) {
            if (context.special().hexoriumBlackWhite().contains(sourceMaterial)) {
                multiplier *= source.effectiveOreMultiplier() + 1;
            } else if (context.special().hexoriumRedGreenBlue().contains(sourceMaterial)) {
                multiplier *= source.effectiveOreMultiplier() - 1;
            } else {
                multiplier *= source.effectiveOreMultiplier();
            }
        } else if (prefix.legacyId().equals("blockRaw")) {
            multiplier *= source.effectiveOreMultiplier() * 2;
        } else {
            multiplier *= source.effectiveOreMultiplier();
        }

        MaterialId target = source.profile().crushing().materialId();
        long targetAmount = source.profile().crushing().amount().units();
        int quality = Math.max(1, source.effectiveToolQuality() + 1);
        if (prefix.legacyId().equals("orePoor")) {
            long count = bindStack(units(targetAmount, multiplier * 3, false));
            var output = context.forms().resolve(target, "crushed_tiny", count)
                .or(() -> context.forms().resolve(target, "dust_tiny", count));
            if (output.isEmpty()) return Optional.empty();
            int duration = 16 * Math.toIntExact(output.orElseThrow().itemCount()) * quality;
            return Optional.of(candidate(input, context,
                List.of(new OutputSlot(output, 10000)), Math.max(1, duration)));
        }
        if (Set.of("oreSmall", "oreRich", "oreNormal").contains(prefix.legacyId())) {
            return Optional.empty();
        }

        long count = bindStack(units(targetAmount, multiplier, false));
        Optional<RecipeItemStack> primary = context.forms().resolve(target, "crushed", count)
            .or(() -> context.forms().resolve(target, "dust", count))
            .or(() -> context.forms().resolve(target, "gem", count));
        if (primary.isEmpty()) return Optional.empty();

        int capacity = context.outputItemSlots();
        var outputs = new ArrayList<Optional<RecipeItemStack>>(
            Collections.nCopies(capacity, Optional.empty()));
        int[] chances = new int[capacity];
        outputs.set(0, primary);
        int i = 1;
        chances[i] = 10000;
        outputs.set(i++, primary);
        int duration = 128 * Math.toIntExact(primary.orElseThrow().itemCount()) * quality;
        if (prefix.legacyId().equals("blockRaw")) {
            for (int copy = 0; copy < 7; copy++) {
                chances[i] = 10000;
                outputs.set(i++, primary);
            }
            duration *= 9;
            duration /= 2;
        }
        if (prefix.legacyTags().contains("DENSE_ORE")) {
            for (int copy = 0; copy < 2; copy++) {
                chances[i] = 10000;
                outputs.set(i++, primary);
            }
            duration *= 2;
        }

        int cinnabarChance = 0;
        if (source.profile().hasProperty("PULVERIZING_CINNABAR")) cinnabarChance += 2500;
        if (source.materialByproducts().contains(context.special().mercury())) cinnabarChance += 1000;
        if (source.materialByproducts().contains(context.special().cinnabar())) cinnabarChance += 500;
        if (source.materialByproducts().contains(context.special().redstone())) cinnabarChance += 500;
        chances[i] += cinnabarChance;
        if (chances[i] > 0) {
            long cinnabarCount = prefix.legacyId().equals("blockRaw") ? 9
                : prefix.legacyTags().contains("DENSE_ORE") ? 2 : 1;
            outputs.set(i++, context.forms().resolve(
                context.special().cinnabar(), "gem", cinnabarCount));
        }

        for (RuleMaterialTarget byproduct :
                List.copyOf(context.prefixByproducts().apply(prefix.path()))) {
            MaterialFacts byproductFacts = context.materials().apply(byproduct.materialId());
            int byproductQuality = Math.max(1, byproductFacts.effectiveToolQuality() + 1);
            duration += units(byproduct.amount().units(), 64L * byproductQuality, true);
            if (i >= capacity) continue;
            var crushing = byproductFacts.profile().crushing();
            long dustUnits = materialUnits(byproduct.amount().units(),
                crushing.amount().units());
            var dust = RecipeMaterialOutputs.dust(crushing.materialId(),
                new org.gt6modern.core.material.MaterialAmount(dustUnits), context.forms());
            if (dust.isPresent()) {
                chances[i] = 10000;
                outputs.set(i++, dust);
            }
        }

        int last = outputs.size();
        while (last > 0 && outputs.get(last - 1).isEmpty()) last--;
        var slots = new ArrayList<OutputSlot>(last);
        for (int slot = 0; slot < last; slot++) {
            slots.add(new OutputSlot(outputs.get(slot), chances[slot] <= 0 ? 10000 : chances[slot]));
        }
        return Optional.of(candidate(input, context, slots, Math.max(1, duration)));
    }
    public static boolean addRecipesUsing(Input input, Context context, Predicate<Candidate> registrar) {
        return using(input, context).map(registrar::test).orElse(false);
    }
    public static boolean containsInput(Input input, Context context, Predicate<Candidate> registrar) {
        if (input.data().isPresent() && input.prefixBlock()
                && input.data().orElseThrow().prefix().isPresent()) {
            var tags = input.data().orElseThrow().prefix().orElseThrow().legacyTags();
            if (tags.contains("STANDARD_ORE") || tags.contains("DENSE_ORE")) return true;
        }
        return addRecipesUsing(input, context, registrar);
    }
    public static boolean addRecipesProducing(Data output, Context context, Predicate<Candidate> registrar) {
        Objects.requireNonNull(output, "output");
        if (output.prefix().isEmpty() || output.material().isEmpty()) return false;
        String prefix = output.prefix().orElseThrow().legacyId();
        if (!Set.of("crushed", "dust", "gem").contains(prefix)) return false;
        MaterialId target = output.material().orElseThrow();
        boolean accepted = false;
        for (MaterialId source : List.copyOf(context.reverse().targetedCrushing(target))) {
            MaterialFacts facts = context.materials().apply(source);
            if (facts.legacyNumericId() <= 0
                    || !facts.profile().crushing().materialId().equals(target)
                    || !context.reverse().rawOreGenerating(target)) {
                continue;
            }
            ReverseInputs inputs = context.reverse().inputs(source);
            for (Optional<Input> candidate : List.of(inputs.oreBlock(), inputs.brokenOreBlock(),
                    inputs.rawOre(), inputs.rawBlock())) {
                if (candidate.isPresent()
                        && addRecipesUsing(candidate.orElseThrow(), context, registrar)) {
                    accepted = true;
                }
            }
        }
        return accepted;
    }

    private static Candidate candidate(Input input, Context context,
            List<OutputSlot> outputs, long duration) {
        var ingredient = new RecipeIngredient(input.matchingIdentity(), 1);
        var flags = new RecipeFlags(false, input.matchingIdentity().legacyNbt().isEmpty(), true);
        return new Candidate(context.map(), ingredient, outputs, duration,
            new EnergyRequirement(context.energyType(), 16), flags);
    }

    private static long bindStack(long value) {
        return Math.max(1, Math.min(64, value));
    }

    private static long units(long amount, long multiplier, boolean roundUp) {
        BigInteger numerator = BigInteger.valueOf(amount).multiply(BigInteger.valueOf(multiplier));
        BigInteger[] division = numerator.divideAndRemainder(BigInteger.valueOf(WHOLE));
        BigInteger value = division[0];
        if (roundUp && division[1].signum() != 0) value = value.add(BigInteger.ONE);
        if (value.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) return Long.MAX_VALUE;
        if (value.compareTo(BigInteger.valueOf(Long.MIN_VALUE)) < 0) return Long.MIN_VALUE;
        return value.longValue();
    }

    private static long materialUnits(long amount, long targetAmount) {
        BigInteger value = BigInteger.valueOf(amount).multiply(BigInteger.valueOf(targetAmount))
            .divide(BigInteger.valueOf(WHOLE));
        if (value.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) return Long.MAX_VALUE;
        return value.longValue();
    }
}

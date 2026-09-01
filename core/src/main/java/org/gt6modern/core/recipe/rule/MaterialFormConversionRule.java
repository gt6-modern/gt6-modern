// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;

/**
 * Declarative prefix x material-set crafting rule.
 *
 * <p>The legacy {@code AdvancedCrafting1ToY}/{@code AdvancedCraftingXToY}
 * recipes select a material at match time and only produce an output when both
 * prefixes are registered for that material. The modern catalog expresses the
 * same material set as the intersection of the input and output form variants.
 */
public record MaterialFormConversionRule(
    String id,
    String legacySourcePath,
    int legacySourceLine,
    LegacyShape legacyShape,
    PrefixPlan prefixPlan,
    MaterialSetPolicy materialSetPolicy,
    boolean autoCraftable
) {
    public MaterialFormConversionRule {
        id = requireText(id, "id");
        legacySourcePath = requireText(legacySourcePath, "legacySourcePath");
        if (legacySourceLine <= 0) {
            throw new IllegalArgumentException("legacySourceLine must be positive");
        }
        Objects.requireNonNull(legacyShape, "legacyShape");
        Objects.requireNonNull(prefixPlan, "prefixPlan");
        Objects.requireNonNull(materialSetPolicy, "materialSetPolicy");
    }

    public List<PrefixConversion> resolvePrefixConversions(CompleteContentCatalog catalog) {
        Objects.requireNonNull(catalog, "catalog");
        List<PrefixConversion> conversions = prefixPlan.resolve(catalog).stream()
            .sorted(Comparator.comparing(PrefixConversion::inputForm)
                .thenComparingInt(PrefixConversion::inputCount)
                .thenComparing(PrefixConversion::outputForm)
                .thenComparingInt(PrefixConversion::outputCount))
            .toList();
        if (conversions.isEmpty()) {
            throw new IllegalStateException("Rule resolves no prefix conversions: " + id);
        }
        if (new LinkedHashSet<>(conversions).size() != conversions.size()) {
            throw new IllegalStateException("Rule resolves duplicate prefix conversions: " + id);
        }
        conversions.forEach(conversion -> {
            if (catalog.form(conversion.inputForm()).filter(form -> form.active()).isEmpty()) {
                throw new IllegalStateException("Rule references inactive input form: " + conversion.inputForm());
            }
            if (catalog.form(conversion.outputForm()).filter(form -> form.active()).isEmpty()) {
                throw new IllegalStateException("Rule references inactive output form: " + conversion.outputForm());
            }
        });
        return conversions;
    }

    public List<ExpandedConversion> expand(CompleteContentCatalog catalog) {
        List<ExpandedConversion> expanded = new ArrayList<>();
        for (PrefixConversion conversion : resolvePrefixConversions(catalog)) {
            for (var material : catalog.variants().entrySet()) {
                if (materialSetPolicy.includes(material.getValue(), conversion)) {
                    expanded.add(new ExpandedConversion(
                        id,
                        legacySourceLine,
                        material.getKey(),
                        conversion.inputForm(),
                        conversion.inputCount(),
                        conversion.outputForm(),
                        conversion.outputCount()
                    ));
                }
            }
        }
        return expanded.stream().sorted(Comparator
            .comparing(ExpandedConversion::inputForm)
            .thenComparing(ExpandedConversion::outputForm)
            .thenComparing(ExpandedConversion::materialId)
            .thenComparingInt(ExpandedConversion::inputCount)
            .thenComparingInt(ExpandedConversion::outputCount)).toList();
    }

    public enum LegacyShape {
        ADVANCED_CRAFTING_1_TO_Y,
        ADVANCED_CRAFTING_X_TO_Y
    }

    /** The legacy hasOutputFor check: both prefixes must exist for one material. */
    public enum MaterialSetPolicy {
        REGISTERED_INPUT_AND_OUTPUT;

        boolean includes(Set<String> forms, PrefixConversion conversion) {
            return forms.contains(conversion.inputForm()) && forms.contains(conversion.outputForm());
        }
    }

    public sealed interface PrefixPlan permits Direct, TaggedInputs, DivisiblePrefixFamily {
        List<PrefixConversion> resolve(CompleteContentCatalog catalog);
    }

    public record Direct(PrefixConversion conversion) implements PrefixPlan {
        public Direct {
            Objects.requireNonNull(conversion, "conversion");
        }

        @Override
        public List<PrefixConversion> resolve(CompleteContentCatalog catalog) {
            return List.of(conversion);
        }
    }

    /** Expands a legacy {@code OreDictPrefix.VALUES} tag scan. */
    public record TaggedInputs(
        String requiredTag,
        Set<String> excludedForms,
        int inputCount,
        String outputForm,
        int outputCount
    ) implements PrefixPlan {
        public TaggedInputs {
            requiredTag = requireText(requiredTag, "requiredTag");
            excludedForms = Set.copyOf(Objects.requireNonNull(excludedForms, "excludedForms"));
            validateCount(inputCount, "inputCount");
            outputForm = requireText(outputForm, "outputForm");
            validateCount(outputCount, "outputCount");
        }

        @Override
        public List<PrefixConversion> resolve(CompleteContentCatalog catalog) {
            return catalog.activeForms().stream()
                .filter(form -> form.legacyTags().contains(requiredTag))
                .filter(form -> !excludedForms.contains(form.path()))
                .map(form -> new PrefixConversion(
                    form.path(), inputCount, outputForm, outputCount
                ))
                .sorted(Comparator.comparing(PrefixConversion::inputForm))
                .toList();
        }
    }

    /** Expands the pinned {@code wireGt[0..15]} divisibility loop. */
    public record DivisiblePrefixFamily(
        String formPrefix,
        int firstIndex,
        int lastIndex,
        Direction direction,
        int maximumRatio
    ) implements PrefixPlan {
        public DivisiblePrefixFamily {
            formPrefix = requireText(formPrefix, "formPrefix");
            if (firstIndex < 1 || lastIndex < firstIndex) {
                throw new IllegalArgumentException("Invalid divisible-prefix bounds");
            }
            Objects.requireNonNull(direction, "direction");
            if (maximumRatio < 2) {
                throw new IllegalArgumentException("maximumRatio must be at least two");
            }
        }

        @Override
        public List<PrefixConversion> resolve(CompleteContentCatalog catalog) {
            List<PrefixConversion> result = new ArrayList<>();
            for (int big = firstIndex; big <= lastIndex; big++) {
                for (int small = firstIndex; small < big; small++) {
                    if (big % small != 0) {
                        continue;
                    }
                    int ratio = big / small;
                    if (ratio > maximumRatio) {
                        continue;
                    }
                    String smallForm = formPrefix + String.format(Locale.ROOT, "%02d", small);
                    String bigForm = formPrefix + String.format(Locale.ROOT, "%02d", big);
                    result.add(direction == Direction.PACK
                        ? new PrefixConversion(smallForm, ratio, bigForm, 1)
                        : new PrefixConversion(bigForm, 1, smallForm, ratio));
                }
            }
            return List.copyOf(result);
        }

        public enum Direction {
            PACK,
            UNPACK
        }
    }

    public record PrefixConversion(
        String inputForm,
        int inputCount,
        String outputForm,
        int outputCount
    ) {
        public PrefixConversion {
            inputForm = requireText(inputForm, "inputForm");
            validateCount(inputCount, "inputCount");
            outputForm = requireText(outputForm, "outputForm");
            validateCount(outputCount, "outputCount");
        }
    }

    public record ExpandedConversion(
        String ruleId,
        int sourceLine,
        MaterialId materialId,
        String inputForm,
        int inputCount,
        String outputForm,
        int outputCount
    ) {
        public ExpandedConversion {
            ruleId = requireText(ruleId, "ruleId");
            if (sourceLine <= 0) {
                throw new IllegalArgumentException("sourceLine must be positive");
            }
            Objects.requireNonNull(materialId, "materialId");
            inputForm = requireText(inputForm, "inputForm");
            validateCount(inputCount, "inputCount");
            outputForm = requireText(outputForm, "outputForm");
            validateCount(outputCount, "outputCount");
        }
    }

    private static void validateCount(int value, String field) {
        if (value < 1 || value > 64) {
            throw new IllegalArgumentException(field + " must be in [1,64]");
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

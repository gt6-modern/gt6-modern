// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

/** Source alloy configurations consumed by the material-unit smeltery. */
public final class AlloyRuleCatalog {
    public static final String SOURCE = "src/main/java/gregapi/data/MT.java";
    public static final String LEGACY_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    public static final String RESOURCE = "/org/gt6modern/core/recipe/rule/generated/alloy-rules.tsv";

    private AlloyRuleCatalog() {
    }

    public record SourceRule(Rule rule, int sourceLine) {}

    private static final class Holder {
        private static final List<SourceRule> ENTRIES = load();
        private static final List<Rule> RULES = ENTRIES.stream().map(SourceRule::rule).toList();
    }

    public static List<Rule> all() {
        return Holder.RULES;
    }

    public static List<SourceRule> sourceRules() {
        return Holder.ENTRIES;
    }

    private static List<SourceRule> load() {
        var input = AlloyRuleCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing source-projected alloy rules: " + RESOURCE);
        List<SourceRule> result = new ArrayList<>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported alloy source schema");
            }
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.isBlank()) continue;
                String[] fields = row.split("\t", -1);
                if (fields.length != 4) throw new IllegalStateException("Malformed alloy source row");
                List<Component> components = new ArrayList<>();
                for (String expression : fields[3].split(";")) {
                    int separator = expression.indexOf('=');
                    if (separator < 1) throw new IllegalStateException("Malformed alloy component");
                    components.add(new Component(MaterialId.parse(expression.substring(0, separator)),
                        new MaterialAmount(Long.parseLong(expression.substring(separator + 1)))));
                }
                result.add(new SourceRule(new Rule(MaterialId.parse(fields[0]), components,
                    Long.parseLong(fields[1])), Integer.parseInt(fields[2])));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read alloy source catalog", exception);
        }
        if (result.isEmpty()) throw new IllegalStateException("Empty source-projected alloy catalog");
        return List.copyOf(result);
    }

    /** Undivided source amount: consumers must not mistake this for an item count. */
    public record Component(MaterialId materialId, MaterialAmount amount) {
        public Component {
            Objects.requireNonNull(materialId, "materialId");
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** Candidate ordering is supplied by the ordered source catalog, not a set. */
    public record Rule(MaterialId product, List<Component> undividedComponents, long commonDivider) {
        public Rule {
            Objects.requireNonNull(product, "product");
            undividedComponents = List.copyOf(undividedComponents);
            if (undividedComponents.isEmpty() || commonDivider <= 0) {
                throw new IllegalArgumentException("Alloy requires components and a positive divider");
            }
        }
    }
}


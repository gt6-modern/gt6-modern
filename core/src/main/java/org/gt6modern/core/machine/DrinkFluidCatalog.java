// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;

/** Runtime drink rules projected only from registered source fluid aliases. */
public final class DrinkFluidCatalog {
    private final java.util.Map<FluidId, DrinkFluidDefinition> rules;
    private DrinkFluidCatalog(java.util.Map<FluidId, DrinkFluidDefinition> rules) { this.rules = java.util.Map.copyOf(rules); }
    public static DrinkFluidCatalog loadDefault() { return Holder.INSTANCE; }
    public List<DrinkFluidDefinition> entries() {
        return rules.values().stream().sorted(java.util.Comparator.comparing(DrinkFluidDefinition::fluidId)).toList();
    }
    public Optional<DrinkFluidDefinition> find(FluidId fluid) { return Optional.ofNullable(rules.get(fluid)); }
    private static final class Holder { private static final DrinkFluidCatalog INSTANCE = load(); }
    private static DrinkFluidCatalog load() {
        var input = DrinkFluidCatalog.class.getResourceAsStream("/org/gt6modern/core/machine/generated/drink-fluid-catalog.tsv");
        if (input == null) throw new IllegalStateException("Missing generated drink fluid catalog");
        var rules = new java.util.LinkedHashMap<FluidId, DrinkFluidDefinition>();
        try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) throw new IllegalStateException("Unsupported drink catalog schema");
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] f = line.split("\t", -1);
                if (f.length != 17) throw new IllegalStateException("Invalid drink catalog row");
                String[] values = f[3].split(",", -1);
                if (values.length != 6) throw new IllegalStateException("Invalid drink tracker row");
                var trackers = new FoodTrackerState.Values(Integer.parseInt(values[0]), Integer.parseInt(values[1]),
                    Integer.parseInt(values[2]), Integer.parseInt(values[3]), Integer.parseInt(values[4]), Integer.parseInt(values[5]));
                var effects = new java.util.ArrayList<DrinkFluidDefinition.Effect>();
                if (!f[8].isEmpty()) for (String encoded : f[8].split(";")) {
                    String[] e = encoded.split(",", -1);
                    if (e.length != 4) throw new IllegalStateException("Invalid drink effect row");
                    effects.add(new DrinkFluidDefinition.Effect(e[0], Integer.parseInt(e[1]), Integer.parseInt(e[2]), Integer.parseInt(e[3])));
                }
                var rule = new DrinkFluidDefinition(FluidId.parse(f[0]), Integer.parseInt(f[1]), Float.parseFloat(f[2]), trackers,
                    bool(f[4]), bool(f[5]), bool(f[6]), bool(f[7]), effects, bool(f[9]), bool(f[10]), bool(f[11]),
                    Integer.parseInt(f[12]), Float.parseFloat(f[13]), Float.parseFloat(f[14]), Float.parseFloat(f[15]), Integer.parseInt(f[16]));
                if (rules.putIfAbsent(rule.fluidId(), rule) != null) throw new IllegalStateException("Duplicate drink fluid " + rule.fluidId());
            }
        } catch (java.io.IOException exception) { throw new IllegalStateException("Cannot read drink catalog", exception); }
        return new DrinkFluidCatalog(rules);
    }
    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalStateException("Invalid drink boolean");
        };
    }
}

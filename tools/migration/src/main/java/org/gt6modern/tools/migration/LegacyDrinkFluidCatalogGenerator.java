// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.nio.file.Path;
import java.util.Map;
import java.nio.file.Files;
import java.io.IOException;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.gt6modern.core.fluid.CompleteFluidCatalog;

/** Deterministic E07 drink-only generated resource and source/compatibility audit. */
public final class LegacyDrinkFluidCatalogGenerator {
    private LegacyDrinkFluidCatalogGenerator() { }
    private static final String RESOURCE = "core/src/main/resources/org/gt6modern/core/machine/generated/drink-fluid-catalog.tsv";
    private static final String AUDIT = "migration/generated/drink-fluid-source-audit.tsv";
    public static void main(String[] args) throws IOException {
        if (args.length != 3 || !args[1].equals("--repo-root")
            || !args[0].equals("generate") && !args[0].equals("verify")) {
            throw new IllegalArgumentException("Expected generate|verify --repo-root PATH");
        }
        Path root = Path.of(args[2]).toAbsolutePath().normalize();
        int written = 0;
        for (var entry : generate(root).entrySet()) {
            Path target = root.resolve(entry.getKey());
            boolean matches = Files.isRegularFile(target) && Files.readString(target).equals(entry.getValue());
            if (args[0].equals("verify")) {
                if (!matches) throw new IllegalStateException("Stale drink artifact: " + entry.getKey());
            } else if (!matches) {
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue());
                written++;
            }
        }
        System.out.println("Drink fluid catalog " + args[0] + "; written: " + written);
    }
    static Map<String, String> generate(Path root) {
        final String source;
        try { source = Files.readString(root.resolve("legacy-reference/src/main/java/gregtech/loaders/a/Loader_Fluids.java")); }
        catch (IOException exception) { throw new IllegalStateException("Cannot read pinned drink source", exception); }
        var catalog = CompleteFluidCatalog.loadDefault();
        var resolved = new TreeMap<String, String>();
        var audit = new StringBuilder("source_line\tlegacy_fluid\truntime_fluid\tclassification\tmetadata\n");
        for (var drink : LegacyDrinkFluidParser.parse(source)) {
            String id = catalog.resolveLegacyName(drink.legacyFluid()).map(entry -> entry.id().toString()).orElse(null);
            // Existing D072 is an explicit vanilla identity projection, never a fabricated owned water fluid.
            if (id == null && drink.legacyFluid().equals("water")) id = "minecraft:water";
            String metadata = metadata(drink);
            audit.append(drink.sourceLine()).append('\t').append(drink.legacyFluid()).append('\t')
                .append(id == null ? "" : id).append('\t').append(id == null ? "PHASE_13_COMPAT" : "RUNTIME")
                .append('\t').append(metadata.replace('\t', '|')).append('\n');
            if (id != null) {
                String row = metadata + "\t" + drink.sourceLine();
                String previous = resolved.putIfAbsent(id, row);
                if (previous != null && !previous.substring(0, previous.lastIndexOf('\t')).equals(metadata)) {
                    throw new IllegalStateException("Conflicting drink aliases for " + id + " at source " + drink.sourceLine());
                }
            }
        }
        var resource = new StringBuilder("schemaVersion\t1\n");
        resolved.forEach((id, row) -> resource.append(id).append('\t').append(row).append('\n'));
        return Map.of(RESOURCE, resource.toString(), AUDIT, audit.toString());
    }
    private static String metadata(LegacyDrinkFluidParser.Drink d) {
        String trackers = d.trackers().stream().map(Object::toString).collect(Collectors.joining(","));
        String effects = d.effects().stream().map(e -> e.legacyId() + "," + e.durationTicks() + "," + e.amplifier() + "," + e.chancePercent())
            .collect(Collectors.joining(";"));
        return String.join("\t", Integer.toString(d.nutrition()), Float.toString(d.saturation()), trackers,
            Boolean.toString(d.eating()), Boolean.toString(d.alwaysDrinkable()), Boolean.toString(d.invisibleParticles()),
            Boolean.toString(d.rotten()), effects, Boolean.toString(d.milk()), Boolean.toString(d.extinguish()),
            Boolean.toString(d.explosive()), Integer.toString(d.rebreathe()), Float.toString(d.hydration()),
            Float.toString(d.temperatureKelvin()), Float.toString(d.temperatureEffect()));
    }
}

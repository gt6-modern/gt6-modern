// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import org.gt6modern.core.catalog.TsvCatalogLoader;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.MaterialId;

/** Complete reviewed T127B identity and valid material/form-variant catalog. */
public final class CompleteContentCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/content/generated/form-item-block-catalog.tsv";
    private static final String LIST_SEPARATOR = "\u001f";

    private final List<FormCatalogEntry> forms;
    private final Map<String, FormCatalogEntry> formsByPath;
    private final Map<MaterialId, Set<String>> formPathsByMaterial;
    private final List<StandaloneItemCatalogEntry> standaloneItems;
    private final List<StandaloneBlockCatalogEntry> standaloneBlocks;
    private final long variantCount;

    public CompleteContentCatalog(
        List<FormCatalogEntry> forms,
        Map<MaterialId, Set<String>> formPathsByMaterial,
        List<StandaloneItemCatalogEntry> standaloneItems,
        List<StandaloneBlockCatalogEntry> standaloneBlocks
    ) {
        LinkedHashMap<String, FormCatalogEntry> indexedForms = new LinkedHashMap<>();
        forms.stream().sorted(java.util.Comparator.comparing(FormCatalogEntry::path)).forEach(form -> {
            if (indexedForms.putIfAbsent(form.path(), form) != null) {
                throw new IllegalArgumentException("Duplicate form path: " + form.path());
            }
        });
        LinkedHashMap<MaterialId, Set<String>> variants = new LinkedHashMap<>();
        long count = 0;
        for (Map.Entry<MaterialId, Set<String>> entry : formPathsByMaterial.entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList()) {
            TreeSet<String> paths = new TreeSet<>(entry.getValue());
            paths.forEach(path -> {
                FormCatalogEntry form = indexedForms.get(path);
                if (form == null || !form.active()) {
                    throw new IllegalArgumentException("Variant references inactive/unknown form: " + path);
                }
            });
            variants.put(entry.getKey(), Collections.unmodifiableSet(paths));
            count += paths.size();
        }
        this.forms = List.copyOf(indexedForms.values());
        this.formsByPath = Collections.unmodifiableMap(indexedForms);
        this.formPathsByMaterial = Collections.unmodifiableMap(variants);
        this.standaloneItems = uniqueItems(standaloneItems);
        this.standaloneBlocks = uniqueBlocks(standaloneBlocks);
        this.variantCount = count;
    }

    /** Memoized default catalog: the 78k-variant TSV is parsed once, not once per static initializer. */
    private static final class DefaultHolder {
        static final CompleteContentCatalog INSTANCE = parseDefault();
    }

    public static CompleteContentCatalog loadDefault() {
        return DefaultHolder.INSTANCE;
    }

    private static CompleteContentCatalog parseDefault() {
        InputStream input = CompleteContentCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing generated content catalog: " + RESOURCE);
        return parse(input);
    }

    static CompleteContentCatalog parse(InputStream input) {
        List<FormCatalogEntry> forms = new ArrayList<>();
        Map<MaterialId, Set<String>> variants = new LinkedHashMap<>();
        List<StandaloneItemCatalogEntry> items = new ArrayList<>();
        List<StandaloneBlockCatalogEntry> blocks = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            int schemaVersion;
            if ("schemaVersion\t1".equals(header)) {
                schemaVersion = 1;
            } else if ("schemaVersion\t2".equals(header)) {
                schemaVersion = 2;
            } else {
                throw new IllegalStateException("Unsupported generated content catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                String type = fields[0];
                boolean schema2Form = schemaVersion == 2 && "FORM".equals(type);
                int expectedFields = schema2Form ? 14 : 13;
                if (fields.length != expectedFields) throw new IllegalStateException("Malformed content catalog row");
                int valueCount = fields.length - 1;
                String[] values = new String[valueCount];
                for (int index = 0; index < values.length; index++) values[index] = decode(fields[index + 1]);
                switch (type) {
                    case "FORM" -> forms.add(new FormCatalogEntry(
                        values[0], values[1], Boolean.parseBoolean(values[2]), values[3],
                        values[4], values[5], values[6], values[7], Integer.parseInt(values[8]),
                        ContentKind.valueOf(values[9]), splitSet(values[10]), values[11],
                        schema2Form ? values[12] : ""
                    ));
                    case "VARIANTS" -> {
                        MaterialId materialId = MaterialId.parse(values[0]);
                        Set<String> paths = splitSet(values[1]);
                        if (paths.size() != Integer.parseInt(values[2])) {
                            throw new IllegalStateException("Variant row count mismatch: " + materialId);
                        }
                        if (variants.putIfAbsent(materialId, paths) != null) {
                            throw new IllegalStateException("Duplicate material variant row: " + materialId);
                        }
                    }
                    case "ITEM" -> items.add(new StandaloneItemCatalogEntry(
                        values[0], values[1], values[2], values[3], values[4], values[5],
                        values[6], Integer.parseInt(values[7]), values[8], values[9],
                        Integer.parseInt(values[10]), values[11]
                    ));
                    case "BLOCK" -> blocks.add(new StandaloneBlockCatalogEntry(
                        values[0], values[1], values[2], values[3], values[4], values[5],
                        values[6], values[7], values[8], Integer.parseInt(values[9]), values[10]
                    ));
                    default -> throw new IllegalStateException("Unknown content catalog row: " + type);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read generated content catalog", exception);
        }
        return new CompleteContentCatalog(forms, variants, items, blocks);
    }
    public List<FormCatalogEntry> forms() { return forms; }
    public List<FormCatalogEntry> activeForms() { return forms.stream().filter(FormCatalogEntry::active).toList(); }
    public Optional<FormCatalogEntry> form(String path) { return Optional.ofNullable(formsByPath.get(path)); }
    public Map<MaterialId, Set<String>> variants() { return formPathsByMaterial; }
    public Set<String> formPaths(MaterialId materialId) {
        return formPathsByMaterial.getOrDefault(Objects.requireNonNull(materialId, "materialId"), Set.of());
    }
    public boolean supports(MaterialId materialId, String formPath) {
        return formPaths(materialId).contains(Objects.requireNonNull(formPath, "formPath"));
    }
    public long variantCount() { return variantCount; }
    public List<StandaloneItemCatalogEntry> standaloneItems() { return standaloneItems; }
    public List<StandaloneBlockCatalogEntry> standaloneBlocks() { return standaloneBlocks; }

    private static List<StandaloneItemCatalogEntry> uniqueItems(List<StandaloneItemCatalogEntry> values) {
        return TsvCatalogLoader.uniqueSorted(
            values, StandaloneItemCatalogEntry::registryPath, "Duplicate item ID: "
        );
    }

    private static List<StandaloneBlockCatalogEntry> uniqueBlocks(List<StandaloneBlockCatalogEntry> values) {
        return TsvCatalogLoader.uniqueSorted(
            values, StandaloneBlockCatalogEntry::registryPath, "Duplicate block ID: "
        );
    }

    private static String decode(String value) {
        return TsvCatalogLoader.decode(value);
    }

    private static Set<String> splitSet(String value) {
        return value.isEmpty() ? Set.of() : Set.of(value.split(LIST_SEPARATOR, -1));
    }
}

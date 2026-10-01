// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormRegistry;

/**
 * Single authority for translating between the two form vocabularies this
 * codebase still speaks: the runtime form registry names dust sizes with a
 * {@code small_dust}/{@code tiny_dust} prefix (StarterMaterialForms), while the
 * generated content catalog TSV names them with a {@code dust_small}/
 * {@code dust_tiny} suffix. Issue #311's sibling finding (#312) showed that a
 * rule resolving {@code small_dust} directly against the catalog — without the
 * one internal alias table this class replaces — got a silent
 * {@code supports() == false} and the whole recipe was dropped with no
 * exception and no log.
 *
 * <p>Every catalog lookup driven by a registry-side form path must go through
 * {@link #catalogPath(String)}. Long term the vocabularies should converge on
 * one naming so this class can be deleted; until then any new divergent pair
 * must be added here, and {@link #requireCatalogCoversRegistryForms} fails
 * fast at startup when the alias table no longer covers the registry.</p>
 */
public final class CatalogFormVocabulary {
    /** Registry-side form path -> content-catalog TSV path. Identity for unaliased paths. */
    private static final Map<String, String> REGISTRY_TO_CATALOG = Map.of(
        "small_dust", "dust_small",
        "tiny_dust", "dust_tiny");

    private CatalogFormVocabulary() {}

    /** Maps a registry-side form path to the content-catalog TSV path that names its items. */
    public static String catalogPath(String registryFormPath) {
        return REGISTRY_TO_CATALOG.getOrDefault(registryFormPath, registryFormPath);
    }

    /**
     * Startup cross-check (issue #312): every form the registry declares must,
     * after alias translation, exist in the content catalog's form vocabulary.
     * A missing entry means every recipe resolving that form is silently
     * dropped, so this must fail fast instead.
     */
    public static void requireCatalogCoversRegistryForms(
        MaterialFormRegistry forms, CompleteContentCatalog content) {
        List<String> missing = new ArrayList<>();
        for (MaterialForm form : forms.values()) {
            String registryPath = form.id().value().path();
            String catalogPath = catalogPath(registryPath);
            if (content.form(catalogPath).isEmpty()) {
                missing.add(registryPath + " (catalog path '" + catalogPath + "' absent)");
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                "Content catalog form vocabulary diverges from the form registry; "
                    + "recipes resolving these forms would be silently dropped: " + missing);
        }
    }
}

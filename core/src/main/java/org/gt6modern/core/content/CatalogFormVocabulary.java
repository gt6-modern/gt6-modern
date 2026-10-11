// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.Objects;
import org.gt6modern.core.form.MaterialFormRegistry;

/**
 * Sole authority translating between the two dust dialect spellings used across
 * the codebase ({@code small_dust}/{@code dust_small} and
 * {@code tiny_dust}/{@code dust_tiny}). All other form paths pass through
 * unchanged, in both directions. Restores the #335 catalogPath API.
 *
 * <p>These constants and the switches below are the registry-dialect to catalog
 * alias table for form paths. Like every other resource path, the catalog side
 * must be lowercase {@code snake_case} and must name a form that really exists
 * in {@code form-item-block-catalog.tsv} (the form vocabulary authority): an
 * alias pointing at an absent catalog form resolves to nothing for callers that
 * do not validate it. {@link #requireCatalogCoversRegistryForms} is the startup
 * check that turns that silent miss into a failure on the registration path;
 * every other consumer of {@link #catalogPath} must be assumed unchecked. See
 * AGENTS.md "Resource paths and form names".
 */
public final class CatalogFormVocabulary {
    public static final String SMALL_DUST = "small_dust";
    public static final String DUST_SMALL = "dust_small";
    public static final String TINY_DUST = "tiny_dust";
    public static final String DUST_TINY = "dust_tiny";

    private CatalogFormVocabulary() {}

    /**
     * Translate any known dialect spelling to the canonical catalog path.
     *
     * <p>Every value a case returns must EXIST in the catalog form vocabulary; a target
     * with no catalog row makes the mapping silently miss (see #365). Verified by
     * {@link #requireCatalogCoversRegistryForms} and its tests.
     */
    public static String catalogPath(String formPath) {
        Objects.requireNonNull(formPath, "formPath");
        return switch (formPath) {
            case SMALL_DUST -> DUST_SMALL;
            case TINY_DUST -> DUST_TINY;
            default -> formPath;
        };
    }

    /** Translate a canonical catalog path back to the registry dialect spelling. */
    public static String registryPath(String catalogFormPath) {
        Objects.requireNonNull(catalogFormPath, "catalogFormPath");
        return switch (catalogFormPath) {
            case DUST_SMALL -> SMALL_DUST;
            case DUST_TINY -> TINY_DUST;
            default -> catalogFormPath;
        };
    }

    /**
     * Verify that every form declared by the registry resolves to an existing
     * catalog form after dialect translation, naming each failing form.
     */
    public static void requireCatalogCoversRegistryForms(
            MaterialFormRegistry forms, CompleteContentCatalog content) {
        Objects.requireNonNull(forms, "forms");
        Objects.requireNonNull(content, "content");
        for (var form : forms.values()) {
            String declared = form.id().value().path();
            String catalogForm = catalogPath(declared);
            if (content.form(catalogForm).isEmpty()) {
                throw new IllegalStateException(
                    "Content catalog lacks declared form: " + declared + " (catalog: " + catalogForm + ")");
            }
        }
    }
}

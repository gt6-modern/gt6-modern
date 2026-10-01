// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.Test;

/**
 * Issue #312: the registry speaks the small_dust/tiny_dust dialect while the
 * generated catalog TSV speaks dust_small/dust_tiny. The alias translation is
 * centralized in {@link CatalogFormVocabulary} and every direct catalog
 * lookup goes through it; the startup cross-check fails fast instead of
 * letting recipes drop silently.
 */
class CatalogFormVocabularyTest {
    @Test
    void registryDialectTranslatesToCatalogDialectAndPassesEverythingElseThrough() {
        assertEquals("dust_small", CatalogFormVocabulary.catalogPath("small_dust"));
        assertEquals("dust_tiny", CatalogFormVocabulary.catalogPath("tiny_dust"));
        assertEquals("dust", CatalogFormVocabulary.catalogPath("dust"));
        assertEquals("plate", CatalogFormVocabulary.catalogPath("plate"));
    }

    @Test
    void startupCheckPassesForTheShippedRegistryAndCatalog() {
        // The fail-fast guard itself: every registry form, after alias
        // translation, must exist in the shipped catalog vocabulary.
        CatalogFormVocabulary.requireCatalogCoversRegistryForms(
            StarterMaterialForms.createRegistry(), CompleteContentCatalog.loadDefault());
    }

    @Test
    void startupCheckFailsFastWhenCatalogMissesARegistryForm() {
        var forms = StarterMaterialForms.createRegistry();
        forms.register(new MaterialForm(
            MaterialFormId.gt6Modern("small_plate"), Set.of(MaterialTags.DUST_FORMS)));
        var failure = assertThrows(IllegalStateException.class, () ->
            CatalogFormVocabulary.requireCatalogCoversRegistryForms(
                forms, CompleteContentCatalog.loadDefault()));
        assertTrue(failure.getMessage().contains("small_plate"),
            () -> "expected the divergent form to be named: " + failure.getMessage());
    }

    @Test
    void resolverAcceptsRegistryDialectForDustSizes() {
        // Repair evidence: before the alias was centralized, a rule passing the
        // registry-side "small_dust" hit supports()==false and resolve()
        // returned empty, silently dropping the whole recipe (#312).
        var candidate = CompleteContentCatalog.loadDefault().variants().entrySet().stream()
            .filter(entry -> entry.getValue().contains("dust_small"))
            .map(Map.Entry::getKey)
            .findFirst().orElseThrow(() -> new AssertionError(
                "fixture assumption broken: no catalog material supports dust_small"));
        Optional<RecipeItemStack> resolved =
            CatalogRecipeFormResolver.resolve(candidate, "small_dust", 4);
        assertTrue(resolved.isPresent(),
            () -> "small_dust must resolve via the alias for " + candidate);
        assertTrue(resolved.orElseThrow().itemId().toString().contains("dust_small"),
            () -> "resolved item must be the catalog dialect item: " + resolved);
    }

    @Test
    void catalogMaterialSelectorAcceptsRegistryDialect() {
        var candidate = CompleteContentCatalog.loadDefault().variants().entrySet().stream()
            .filter(entry -> entry.getValue().contains("dust_tiny"))
            .map(Map.Entry::getKey)
            .findFirst().orElseThrow(() -> new AssertionError(
                "fixture assumption broken: no catalog material supports dust_tiny"));
        var selector = new RecipeItemSelector.CatalogMaterial(candidate, "tiny_dust");
        assertEquals(candidate, selector.materialId());
        assertEquals("tiny_dust", selector.formPath());
    }
}

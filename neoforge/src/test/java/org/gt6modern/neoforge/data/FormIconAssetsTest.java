// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 B2-A (T-H02-10) locks: the form-icon rule set covers every ITEM-kind
 * content-catalog form, generated form models carry no vanilla placeholder
 * texture, and the project-original shape textures exist and match the
 * deterministic drawer byte for byte.
 */
class FormIconAssetsTest {
    private static final Path GENERATED_ITEM_MODELS =
        repositoryRoot().resolve("neoforge/src/generated/resources/assets/gt6modern/models/item");
    private static final Path GENERATED_SHAPE_TEXTURES = repositoryRoot()
        .resolve("neoforge/src/main/resources/assets/gt6modern/textures/item/form_shape");

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root");
    }

    private static List<FormCatalogEntry> itemForms() {
        return CompleteContentCatalog.loadDefault().activeForms().stream()
            .filter(form -> form.kind() == ContentKind.ITEM)
            .toList();
    }

    @Test
    void everyItemFormIsOwnedByTheRuleSet() {
        List<FormCatalogEntry> forms = itemForms();
        assertFalse(forms.isEmpty(), "content catalog lost its ITEM-kind forms");
        for (FormCatalogEntry form : forms) {
            assertTrue(FormIconRules.ownsForm(form.kind()), form.path());
            if (FormIconRules.hasTemplateTexture(form.path())) {
                assertTrue(StarterMaterialTextureCatalog.isStaticFormTextureName(form.path()));
            } else {
                String shape = FormIconRules.shapeFor(form.path());
                assertTrue(FormIconAssetsProvider.usedShapes().contains(shape),
                    "unmapped shape for form " + form.path());
            }
        }
    }

    @Test
    void generatedFormModelsUseNoVanillaPlaceholder() throws Exception {
        List<FormCatalogEntry> forms = itemForms();
        for (FormCatalogEntry form : forms) {
            Path model = GENERATED_ITEM_MODELS.resolve(form.registryPath() + ".json");
            assertTrue(Files.exists(model), "missing generated model for " + form.path());
            String json = Files.readString(model);
            if (FormIconRules.hasTemplateTexture(form.path())) {
                assertTrue(json.contains("item/material/metallic/" + form.path()),
                    "template reuse lost for " + form.path());
            } else {
                assertTrue(json.contains("item/form_shape/"),
                    "shape texture lost for " + form.path());
                assertFalse(json.contains("minecraft:item/iron_ingot"),
                    "vanilla placeholder survived for " + form.path());
            }
        }
    }

    @Test
    void shapeTexturesExistAndAreByteDeterministic() throws Exception {
        Set<String> shapes = new HashSet<>(FormIconAssetsProvider.usedShapes());
        assertFalse(shapes.isEmpty(), "no generated shape required by the catalog");
        for (String shape : shapes) {
            Path png = GENERATED_SHAPE_TEXTURES.resolve(shape + ".png");
            assertTrue(Files.exists(png), "missing shape texture " + shape);
            byte[] onDisk = Files.readAllBytes(png);
            byte[] redrawn = FormIconAssetsProvider.FormIconShapeArt.draw(shape);
            assertEquals(onDisk.length, redrawn.length, "size drift for " + shape);
            assertTrue(java.util.Arrays.equals(onDisk, redrawn),
                "byte drift for shape " + shape);
        }
    }
}

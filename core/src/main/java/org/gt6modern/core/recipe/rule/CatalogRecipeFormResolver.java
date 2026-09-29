// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** Actual catalog form descriptors, including source-owned native electric-wire targets. */
public final class CatalogRecipeFormResolver {
    private CatalogRecipeFormResolver() {}

    /** Input-only bridge for starter material forms that are not content-catalog outputs. */
    public static Optional<RecipeItemSelector> resolveInputSelector(
            MaterialId material, String modernFormPath, long count) {
        java.util.Objects.requireNonNull(material);
        java.util.Objects.requireNonNull(modernFormPath);
        if (count <= 0) throw new IllegalArgumentException("Nonpositive catalog form count");
        var starterMaterial = Catalogs.STARTER_MATERIALS.get(material);
        var starterForm = Catalogs.STARTER_FORMS.get(MaterialFormId.gt6Modern(modernFormPath));
        Optional<RecipeItemSelector> starterSelector = starterMaterial.flatMap(actualMaterial ->
            starterForm.filter(form -> form.supports(actualMaterial))
                .<RecipeItemSelector>map(form -> new RecipeItemSelector.Material(
                    new MaterialFormVariant(actualMaterial, form)
                ))
        );
        if (starterSelector.isPresent()) return starterSelector;
        return resolve(material, modernFormPath, count).map(stack ->
            new RecipeItemSelector.Item(stack.itemId(), stack.components()));
    }

    public static Optional<RecipeItemStack> resolve(MaterialId material, String modernFormPath, long count) {
        java.util.Objects.requireNonNull(material);
        java.util.Objects.requireNonNull(modernFormPath);
        if(count<=0) throw new IllegalArgumentException("Nonpositive catalog form count");
        // LoaderUnificationTargets1303/1304: these two Glass prefixes target the native pane.
        if(material.equals(MaterialId.gt6Modern("glass"))
                && (modernFormPath.equals("plate")||modernFormPath.equals("plate_gem")))
            return Optional.of(new RecipeItemStack(NamespacedId.parse("minecraft:glass_pane"),count,
                Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        // MultiTileEntityWireElectric72+: native transport registration is the preferred OP target.
        var wire=Catalogs.TRANSPORT.find(TransportKind.ELECTRIC_WIRE,material,modernFormPath);
        if(wire.isPresent()) return Optional.of(new RecipeItemStack(wire.orElseThrow().id(),count,
            Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        // Issue #312: the catalog TSV speaks the dust_small/dust_tiny dialect, while
        // rule definitions may pass the registry-side small_dust/tiny_dust.
        String contentPath=org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(modernFormPath);
        if(!Catalogs.CONTENT.supports(material,contentPath)) return Optional.empty();
        var components=Map.of(MaterialFormKeys.materialIdComponent(),MaterialFormKeys.quotedMaterialId(material));
        return Optional.of(new RecipeItemStack(MaterialFormKeys.formItemId(contentPath),count,
            Set.of(),components,new RecipeComponentPatch(components,Set.of()),Optional.empty()));
    }
    private static final class Catalogs {
        private static final CompleteContentCatalog CONTENT=CompleteContentCatalog.loadDefault();
        private static final CompleteTransportCatalog TRANSPORT=CompleteTransportCatalog.loadDefault();
        private static final org.gt6modern.core.material.MaterialRegistry STARTER_MATERIALS =
            StarterMaterials.createRegistry();
        private static final org.gt6modern.core.form.MaterialFormRegistry STARTER_FORMS =
            StarterMaterialForms.createRegistry();
    }
}

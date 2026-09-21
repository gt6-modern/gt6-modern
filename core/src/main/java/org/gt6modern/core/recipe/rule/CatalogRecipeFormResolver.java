// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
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

    /**
     * Canonical-instance pool for the mandatory modern material-identity component maps.
     * Rule-catalog expansion resolves the same material millions of times; sharing one
     * immutable map per distinct material keeps {@code equals}/{@code hashCode} semantics
     * unchanged while removing redundant copies. The pool is keyed by value equality and
     * bounded by the number of distinct materials (a few hundred), so it retains almost
     * nothing beyond the snapshot itself; whole stacks are deliberately NOT pooled here
     * because expansion resolves many more combinations than survive into any snapshot,
     * and pooling those would retain more than it saves.
     */
    private static final java.util.concurrent.ConcurrentHashMap<Map<NamespacedId, String>, Map<NamespacedId, String>>
        CANONICAL_COMPONENTS = new java.util.concurrent.ConcurrentHashMap<>();

    private static Map<NamespacedId, String> materialComponents(MaterialId material) {
        var candidate = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        Map<NamespacedId, String> existing = CANONICAL_COMPONENTS.putIfAbsent(candidate, candidate);
        return existing == null ? candidate : existing;
    }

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
        if(!Catalogs.CONTENT.supports(material,modernFormPath)) return Optional.empty();
        var components=materialComponents(material);
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_"+modernFormPath),count,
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

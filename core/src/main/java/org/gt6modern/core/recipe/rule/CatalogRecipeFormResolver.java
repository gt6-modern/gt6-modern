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
        MaterialId catalogMaterial = org.gt6modern.core.content.CatalogMaterialBindings.catalogId(material);
        String catalogForm = org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(modernFormPath);
        MaterialId registryMaterial = org.gt6modern.core.content.CatalogMaterialBindings
            .registryLookupId(catalogMaterial, Catalogs.STARTER_MATERIALS);
        String registryForm = org.gt6modern.core.content.CatalogFormVocabulary.registryPath(catalogForm);
        var starterMaterial = Catalogs.STARTER_MATERIALS.get(registryMaterial);
        var starterForm = Catalogs.STARTER_FORMS.get(MaterialFormId.gt6Modern(registryForm));
        Optional<RecipeItemSelector> starterSelector = starterMaterial.flatMap(actualMaterial ->
            starterForm.filter(form -> form.supports(actualMaterial))
                .<RecipeItemSelector>map(form -> new RecipeItemSelector.Material(
                    new MaterialFormVariant(actualMaterial, form)
                ))
        );
        if (starterSelector.isPresent()) return starterSelector;
        return resolve(catalogMaterial, catalogForm, count).map(stack ->
            new RecipeItemSelector.Item(stack.itemId(), stack.components()));
    }

    public static Optional<RecipeItemStack> resolve(MaterialId material, String modernFormPath, long count) {
        java.util.Objects.requireNonNull(material);
        java.util.Objects.requireNonNull(modernFormPath);
        if(count<=0) throw new IllegalArgumentException("Nonpositive catalog form count");
        MaterialId catalogMaterial = org.gt6modern.core.content.CatalogMaterialBindings.catalogId(material);
        String catalogForm = org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(modernFormPath);
        Optional<NamespacedId> provider =
            org.gt6modern.core.content.CatalogMaterialBindings.vanillaItem(catalogMaterial, catalogForm);
        if (provider.isPresent()) return Optional.of(new RecipeItemStack(provider.orElseThrow(), count,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()));
        // LoaderUnificationTargets1303/1304: these two Glass prefixes target the native pane.
        if(catalogMaterial.equals(MaterialId.gt6Modern("glass"))
                && (catalogForm.equals("plate")||catalogForm.equals("plate_gem")))
            return Optional.of(new RecipeItemStack(NamespacedId.parse("minecraft:glass_pane"),count,
                Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        // MultiTileEntityWireElectric72+: native transport registration is the preferred OP target.
        var wire=Catalogs.TRANSPORT.find(TransportKind.ELECTRIC_WIRE,catalogMaterial,catalogForm);
        if(wire.isPresent()) return Optional.of(new RecipeItemStack(wire.orElseThrow().id(),count,
            Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        // Pinned MultiTileEntityPipeFluid.java: addFluidPipes L92-98 defines the seven native OP targets.
        // Loader_MultiTileEntities.java L1846-1885 calls that factory for the catalog materials.
        String pipeVariant=switch(catalogForm) {
            case "pipe_tiny" -> "tiny";
            case "pipe_small" -> "small";
            case "pipe_medium" -> "medium";
            case "pipe_large" -> "large";
            case "pipe_huge" -> "huge";
            case "pipe_quadruple" -> "quadruple";
            case "pipe_nonuple" -> "nonuple";
            default -> null;
        };
        if(pipeVariant!=null) {
            var pipe=Catalogs.TRANSPORT.find(TransportKind.FLUID_PIPE,catalogMaterial,pipeVariant);
            if(pipe.isPresent()) return Optional.of(new RecipeItemStack(pipe.orElseThrow().id(),count,
                Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        }
        if(!Catalogs.CONTENT.supports(catalogMaterial,catalogForm)) return Optional.empty();
        var components=Map.of(MaterialFormKeys.materialIdComponent(),MaterialFormKeys.quotedMaterialId(catalogMaterial));
        return Optional.of(new RecipeItemStack(MaterialFormKeys.formItemId(catalogForm),count,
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

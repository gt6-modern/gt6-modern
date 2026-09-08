// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** Actual catalog form descriptors, including source-owned native electric-wire targets. */
public final class CatalogRecipeFormResolver {
    private CatalogRecipeFormResolver() {}
    public static Optional<RecipeItemStack> resolve(MaterialId material, String modernFormPath, long count) {
        java.util.Objects.requireNonNull(material);
        java.util.Objects.requireNonNull(modernFormPath);
        if(count<=0) throw new IllegalArgumentException("Nonpositive catalog form count");
        // MultiTileEntityWireElectric72+: native transport registration is the preferred OP target.
        var wire=Catalogs.TRANSPORT.find(TransportKind.ELECTRIC_WIRE,material,modernFormPath);
        if(wire.isPresent()) return Optional.of(new RecipeItemStack(wire.orElseThrow().id(),count,
            Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty()));
        if(!Catalogs.CONTENT.supports(material,modernFormPath)) return Optional.empty();
        var components=Map.of(NamespacedId.parse("gt6modern:material_id"),"\""+material+"\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_"+modernFormPath),count,
            Set.of(),components,new RecipeComponentPatch(components,Set.of()),Optional.empty()));
    }
    private static final class Catalogs {
        private static final CompleteContentCatalog CONTENT=CompleteContentCatalog.loadDefault();
        private static final CompleteTransportCatalog TRANSPORT=CompleteTransportCatalog.loadDefault();
    }
}

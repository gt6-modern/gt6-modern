// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.content.CompleteContentCatalog;

/** Tags every T127B material-form and standalone block by semantic family. */
public final class CatalogBlockTagsProvider extends TagsProvider<Block> {
    public CatalogBlockTagsProvider(
        PackOutput output,
        CompletableFuture<HolderLookup.Provider> lookupProvider,
        ExistingFileHelper existingFileHelper
    ) {
        super(output, Registries.BLOCK, lookupProvider, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookupProvider) {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        catalog.activeForms().stream()
            .filter(form -> form.kind() == org.gt6modern.core.content.ContentKind.BLOCK)
            .forEach(form -> add("forms/" + form.path(), form.registryPath()));
        catalog.standaloneBlocks().forEach(entry -> add(
            "blocks/" + entry.family().toLowerCase(java.util.Locale.ROOT),
            entry.registryPath()
        ));
    }

    private void add(String tagPath, String blockPath) {
        tag(TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, tagPath)
        )).add(ResourceKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, blockPath)
        ));
    }
}

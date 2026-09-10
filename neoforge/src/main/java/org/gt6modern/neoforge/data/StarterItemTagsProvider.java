// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.tag.MaterialFormItemTag;
import org.gt6modern.neoforge.tag.MaterialFormTagNames;
import org.gt6modern.neoforge.tag.StarterMaterialFormTags;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Generates common Item tags for each approved starter material/form identity. */
public final class StarterItemTagsProvider extends TagsProvider<Item> {
    public StarterItemTagsProvider(
        PackOutput output,
        CompletableFuture<HolderLookup.Provider> lookupProvider,
        ExistingFileHelper existingFileHelper
    ) {
        super(output, Registries.ITEM, lookupProvider, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookupProvider) {
        for (var binding : org.gt6modern.core.food.FoodItemTagBindings.all()) {
            tag(net.minecraft.tags.TagKey.create(Registries.ITEM,
                net.minecraft.resources.ResourceLocation.parse(binding.tag().toString())))
                .add(ResourceKey.create(Registries.ITEM,
                    net.minecraft.resources.ResourceLocation.parse(binding.item().toString())));
        }
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        catalog.activeForms().forEach(form -> {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, form.registryPath()
            );
            tag(net.minecraft.tags.TagKey.create(
                Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "forms/" + form.path()
                )
            )).add(ResourceKey.create(Registries.ITEM, id));
        });
        catalog.standaloneItems().forEach(entry -> addCatalogTag(
            entry.commonTag(), entry.registryPath()
        ));
        catalog.standaloneBlocks().forEach(entry -> addCatalogTag(
            entry.commonTag(), entry.registryPath()
        ));
        // P12-G06 natural tree/bush products; F05 consumes these legacy crop bindings.
        addCatalogTag("gt6modern:legacy_oredict/crop_hazelnut", "standalone_multi_item_food_260");
        addCatalogTag("gt6modern:legacy_oredict/crop_cinnamon", "standalone_multi_item_food_280");
        addCatalogTag("gt6modern:legacy_oredict/crop_coconut", "standalone_multi_item_food_290");
        for (var berry : org.gt6modern.core.worldgen.BushBerryCatalog.ENTRIES) {
            if (!berry.cropTag().isEmpty()) {
                addCatalogTag("gt6modern:legacy_oredict/" + berry.cropTag(),
                    berry.itemId().substring("gt6modern:".length()));
            }
        }
        for (MaterialFormItemTag entry : StarterMaterialFormTags.entries()) {
            tag(entry.tag()).add(
                ResourceKey.create(Registries.ITEM, entry.registration().itemId())
            );
        }
        var ironIngotTag = StarterMaterialFormTags.entries().stream()
            .filter(entry -> entry.registration().variant().materialId()
                .equals(StarterMaterials.IRON_ID)
                && entry.registration().variant().formId()
                    .equals(StarterMaterialForms.INGOT.id()))
            .findFirst().orElseThrow(() ->
                new IllegalStateException("Missing starter iron ingot tag"));
        // LoaderUnificationTargets.java L1299: vanilla iron is the reviewed
        // OP.ingot + MT.Fe unification target.
        tag(ironIngotTag.tag()).add(ResourceKey.create(
            Registries.ITEM, ResourceLocation.withDefaultNamespace("iron_ingot")));
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            tag(MaterialFormTagNames.itemTag(new MaterialFormVariant(
                family.material(),
                StarterMaterialForms.ORE
            ))).add(ResourceKey.create(Registries.ITEM, family.deepslateId()));
            for (var id : family.sedimentOreIds()) {
                tag(MaterialFormTagNames.itemTag(new MaterialFormVariant(
                    family.material(), StarterMaterialForms.ORE)))
                    .add(ResourceKey.create(Registries.ITEM, id));
            }
            // T127G-W-I2 (D100): the netherrack normal-ore carriers join the
            // same material's ore tag.
            if (family.hasNetherrackOre()) {
                tag(MaterialFormTagNames.itemTag(new MaterialFormVariant(
                    family.material(),
                    StarterMaterialForms.ORE
                ))).add(ResourceKey.create(Registries.ITEM, family.netherrackOreId()));
            }
            // T127G task 6 (D092): the legacy oreSmall prefix maps to the
            // c:small_ores/<material> family in deterministic declared-host order.
            if (!family.smallOreIds().isEmpty()) {
                var smallOreTag = net.minecraft.tags.TagKey.create(
                    Registries.ITEM,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "c", "small_ores/" + family.material().id().value().path()
                    )
                );
                var appender = tag(smallOreTag);
                for (var id : family.smallOreIds()) {
                    appender.add(ResourceKey.create(Registries.ITEM, id));
                }
            }
        }
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            var tagId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "c", (entry.small() ? "small_ores/" : "ores/") + entry.material().value().path());
            var itemId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
            tag(net.minecraft.tags.TagKey.create(Registries.ITEM, tagId))
                .add(ResourceKey.create(Registries.ITEM, itemId));
        }
    }

    private void addCatalogTag(String encodedTag, String itemPath) {
        int separator = encodedTag.indexOf(':');
        var tagId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            encodedTag.substring(0, separator), encodedTag.substring(separator + 1)
        );
        tag(net.minecraft.tags.TagKey.create(Registries.ITEM, tagId)).add(
            ResourceKey.create(
                Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, itemPath
                )
            )
        );
    }
}

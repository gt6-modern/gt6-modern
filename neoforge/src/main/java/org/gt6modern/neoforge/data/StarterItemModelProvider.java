// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.fluid.CompleteFluidCatalog;

/** Generates non-material inventory models; T110 owns material-form models. */
public final class StarterItemModelProvider extends ItemModelProvider {
    public StarterItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        // P12-H02 B2-A (T-H02-10): ITEM-kind form icons moved to
        // FormIconAssetsProvider (project-original shape + tint rule).
        catalog.activeForms().stream()
            .filter(form -> form.kind() != ContentKind.BLOCK)
            .filter(form -> form.kind() != ContentKind.ITEM)
            .forEach(form -> withExistingParent(form.registryPath(), mcLoc("item/generated"))
                .texture("layer0", formTexture(form.kind())));
        // P12-H02 B2-B (T-H02-11): fixed fluid containers and fluid buckets
        // moved to FluidContainerIconProvider (shape template x content tint).
        var fluidCatalog = CompleteFluidCatalog.loadDefault();
        catalog.standaloneItems().stream()
            .filter(entry -> fluidCatalog
                .fixedContainer(org.gt6modern.core.registry.NamespacedId.parse(
                    "gt6modern:" + entry.registryPath()
                ))
                .isEmpty())
            .forEach(entry -> withExistingParent(
                entry.registryPath(), mcLoc("item/generated")
            ).texture("layer0", standaloneTexture(entry.family(), entry.legacyIdentity())));
        Gt6Blocks.catalogTransportBlocks().keySet().forEach(id -> withExistingParent(
            "item/" + id.getPath(), modLoc("block/" + id.getPath())
        ));
        withExistingParent(
            Gt6Items.REDSTONE_EMITTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/redstone_emitter"));

        // G03: Prospector tool placeholder icon (vanilla texture; the legacy
        // Prospector's Hammer art needs a provenance pass).
        withExistingParent(
            Gt6Items.PROSPECTOR_ID.getPath(),
            mcLoc("item/handheld")
        ).texture("layer0", mcLoc("item/iron_pickaxe"));
        // P12-G08 S2: bumblebee caste placeholder icons (legacy per-variant art is
        // an asset provenance follow-up; vanilla honeycomb placeholder for now).
        // G08 review: the dead-bee caste and the 20 comb products need item
        // models too (vanilla placeholder art, same provenance policy).
        for (String caste : new String[] {"bumble_drone", "bumble_princess",
                "bumble_queen", "bumble_dead"}) {
            withExistingParent(caste, mcLoc("item/generated"))
                .texture("layer0", mcLoc("item/honeycomb"));
        }

        for (org.gt6modern.core.bee.BumbleComb comb : org.gt6modern.core.bee.BumbleComb.ALL) {
            withExistingParent("comb_" + comb.id(), mcLoc("item/generated"))
                .texture("layer0", mcLoc("item/honeycomb"));
        }
        withExistingParent(
            Gt6Items.PROSPECTOR_ID.getPath(),
            mcLoc("item/handheld")
        ).texture("layer0", mcLoc("item/iron_pickaxe"));

        withExistingParent(Gt6Items.SELECTOR_TAG_ID.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/comparator"));

        withExistingParent(
            Gt6Items.ITEM_FILTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/item_filter"));
        withExistingParent(
            Gt6Items.FLUID_FILTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/fluid_filter"));
        withExistingParent(
            Gt6Items.COVER_CONTROLLER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/cover_controller"));
        withExistingParent(
            Gt6Items.SHUTTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/shutter"));
    }

    private ResourceLocation formTexture(ContentKind kind) {
        return switch (kind) {
            case ARMOR -> mcLoc("item/iron_chestplate");
            case TOOL -> mcLoc("item/iron_pickaxe");
            case ITEM -> mcLoc("item/iron_ingot");
            case BLOCK -> throw new IllegalArgumentException("Block form model is blockstate-owned");
        };
    }

    private ResourceLocation standaloneTexture(String family, String legacyIdentity) {
        return switch (family) {
            case "BOOK" -> mcLoc("item/book");
            case "BOTTLE" -> mcLoc("item/glass_bottle");
            case "CAN" -> mcLoc("item/bucket");
            case "FOOD" -> mcLoc("item/bread");
            case "ARMOR" -> legacyIdentity.endsWith(".head") ? mcLoc("item/leather_helmet")
                : legacyIdentity.endsWith(".chest") ? mcLoc("item/leather_chestplate")
                : legacyIdentity.endsWith(".legs") ? mcLoc("item/leather_leggings")
                : mcLoc("item/leather_boots");
            case "RANDOM_TOOL", "TOOL" -> mcLoc("item/iron_pickaxe");
            default -> mcLoc("item/iron_nugget");
        };
    }

    private void bucketModel(ResourceLocation id) {
        withExistingParent(id.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/bucket"));
    }
}

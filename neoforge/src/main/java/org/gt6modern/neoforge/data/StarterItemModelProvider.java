// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;

/** Generates non-material inventory models; T110 owns material-form models. */
public final class StarterItemModelProvider extends ItemModelProvider {
    public StarterItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        catalog.activeForms().stream()
            .filter(form -> form.kind() != ContentKind.BLOCK)
            .forEach(form -> withExistingParent(form.registryPath(), mcLoc("item/generated"))
                .texture("layer0", formTexture(form.kind())));
        catalog.standaloneItems().forEach(entry -> withExistingParent(
            entry.registryPath(), mcLoc("item/generated")
        ).texture("layer0", standaloneTexture(entry.family(), entry.legacyIdentity())));
        withExistingParent(Gt6Items.STEAM_BUCKET_ID.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/bucket"));
        bucketModel(Gt6Items.DISTILLED_WATER_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_COPPER_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_TIN_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_BRONZE_BUCKET_ID);
        withExistingParent(
            Gt6Items.REDSTONE_EMITTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/redstone_emitter"));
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

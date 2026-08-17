// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Generates non-material inventory models; T110 owns material-form models. */
public final class StarterItemModelProvider extends ItemModelProvider {
    public StarterItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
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

    private void bucketModel(ResourceLocation id) {
        withExistingParent(id.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/bucket"));
    }

}

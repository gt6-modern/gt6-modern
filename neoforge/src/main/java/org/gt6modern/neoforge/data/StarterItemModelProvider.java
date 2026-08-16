// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;

/** Generates inventory models for non-block starter material forms. */
public final class StarterItemModelProvider extends ItemModelProvider {
    public StarterItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            if (Gt6Blocks.oreBlocks().containsKey(registration.itemId())) {
                continue;
            }
            withExistingParent(registration.itemId().getPath(), mcLoc("item/generated"))
                .texture("layer0", vanillaPlaceholderTexture(registration));
        }
        withExistingParent(Gt6Items.STEAM_BUCKET_ID.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/bucket"));
        bucketModel(Gt6Items.DISTILLED_WATER_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_COPPER_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_TIN_BUCKET_ID);
        bucketModel(Gt6Items.MOLTEN_BRONZE_BUCKET_ID);
    }

    private void bucketModel(ResourceLocation id) {
        withExistingParent(id.getPath(), mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/bucket"));
    }

    private ResourceLocation vanillaPlaceholderTexture(MaterialFormRegistration registration) {
        String form = registration.variant().form().id().value().path();
        return switch (form) {
            case "crushed" -> mcLoc("item/raw_iron");
            case "dust" -> mcLoc("item/gunpowder");
            case "small_dust", "tiny_dust" -> mcLoc("item/sugar");
            case "ingot" -> mcLoc("item/iron_ingot");
            case "nugget" -> mcLoc("item/iron_nugget");
            default -> throw new IllegalArgumentException(
                "Missing starter item placeholder texture for form: " + form
            );
        };
    }
}

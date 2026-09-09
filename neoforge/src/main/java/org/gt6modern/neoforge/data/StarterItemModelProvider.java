// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.Gt6Blocks;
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
            .forEach(form -> withExistingParent(form.registryPath(), mcLoc(
                MaterialFormVisuals.volume(form, false) ? "block/block" : "item/generated"))
                .customLoader(MaterialFormModelBuilder::new).form(form.path(), false));
        catalog.standaloneItems().forEach(entry -> {
            if (entry.legacyIdentity().startsWith("ToolsGT.")) {
                withExistingParent(entry.registryPath(), mcLoc("item/handheld"))
                    .customLoader(StandaloneToolModelBuilder::new)
                    .tool(entry.registryPath().substring("standalone_tool_".length()));
            } else if (entry.legacyIdentity().matches("MultiItemRandomTools:1100[0-4]")) {
                var baseTexture = standaloneTexture(entry.family(), entry.legacyIdentity());
                var base = withExistingParent(entry.registryPath(), mcLoc("item/generated"))
                    .texture("layer0", baseTexture).texture("layer1", modLoc("item/legacy/tool/iconsets/compass_n"));
                String[] directions = {"n", "nne", "ne", "nee", "e", "see", "se", "sse",
                    "s", "ssw", "sw", "sww", "w", "nww", "nw", "nnw"};
                for (int frame = 0; frame < directions.length; frame++) {
                    var model = withExistingParent(entry.registryPath() + "_frame_" + frame, mcLoc("item/generated"))
                        .texture("layer0", baseTexture)
                        .texture("layer1", modLoc("item/legacy/tool/iconsets/compass_" + directions[frame]));
                    base.override().predicate(modLoc("compass_frame"), frame / 16.0F).model(model).end();
                }
            } else {
                withExistingParent(entry.registryPath(), mcLoc("item/generated"))
                    .texture("layer0", standaloneTexture(entry.family(), entry.legacyIdentity()));
            }
        });
        Gt6Blocks.catalogTransportBlocks().keySet().forEach(id -> withExistingParent(
            "item/" + id.getPath(), modLoc("block/" + id.getPath())
        ));
        Gt6Items.fluidBuckets().keySet().forEach(this::bucketModel);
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
        var exactMetaTexture = StandaloneMetaItemTextures.base(legacyIdentity);
        if (exactMetaTexture.isPresent()) return exactMetaTexture.orElseThrow();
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
        String fluidPath = id.getPath().substring(
            0,
            id.getPath().length() - "_bucket".length()
        );
        withExistingParent(
            id.getPath(),
            ResourceLocation.fromNamespaceAndPath("neoforge", "item/bucket")
        ).customLoader(DynamicFluidContainerModelBuilder::begin)
            .fluid(Gt6Fluids.source(FluidId.gt6Modern(fluidPath)).get());
    }

}

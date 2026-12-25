// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.concurrent.CompletableFuture;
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
    private final PackOutput packOutput;
    private final ExistingFileHelper files;

    public StarterItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
        this.packOutput = output;
        this.files = existingFileHelper;
    }

    @Override
    public CompletableFuture<?> run(net.minecraft.data.CachedOutput cache) {
        // B01: bake the two Prospector tinted layers before model validation
        // so withExistingParent().texture(...) resolves them via trackGenerated.
        try {
            B01VisualTextures.tint(
                packOutput, cache,
                "/assets/gt6modern/textures/"
                    + MaterialFamilyTextures.itemPath("wood", "stick") + ".png",
                "item/b01/prospector_handle",
                0x643200
            );
            B01VisualTextures.tint(
                packOutput, cache,
                "/assets/gt6modern/textures/"
                    + MaterialFamilyTextures.itemPath("metallic", "toolheadhammer") + ".png",
                "item/b01/prospector_head",
                0xC8C8C8
            );
        } catch (java.io.IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
        files.trackGenerated(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "item/b01/prospector_handle"
            ),
            net.minecraft.server.packs.PackType.CLIENT_RESOURCES, ".png", "textures"
        );
        files.trackGenerated(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "item/b01/prospector_head"
            ),
            net.minecraft.server.packs.PackType.CLIENT_RESOURCES, ".png", "textures"
        );
        return super.run(cache);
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
        // #566: transport item models are emitted by TransportShellAssetsProvider, pointing at the
        // shared centre shell for their diameter instead of a per-id full cube.
        withExistingParent(
            Gt6Items.REDSTONE_EMITTER_COVER_ID.getPath(),
            mcLoc("item/generated")
        ).texture("layer0", modLoc("item/legacy/cover/redstone_emitter"));

        // B01: single handheld model, 4 layers:
        //   0 = baked tinted wood handle (643200)
        //   1 = existing licensed CC0 wood/stick overlay (assets pinned)
        //   2 = baked tinted iron hammerhead (C8C8C8)
        //   3 = existing licensed CC0 metallic hammer overlay (assets pinned)
        withExistingParent(
            Gt6Items.PROSPECTOR_ID.getPath(),
            mcLoc("item/handheld")
        )
            .texture("layer0", modLoc("item/b01/prospector_handle"))
            .texture("layer1", modLoc(MaterialFamilyTextures.itemPath("wood", "stick_overlay")))
            .texture("layer2", modLoc("item/b01/prospector_head"))
            .texture("layer3", modLoc(
                MaterialFamilyTextures.itemPath("metallic", "toolheadhammer_overlay")));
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

        // B10 / #416 follow-up: B09's five KEYS_CHEAP dungeon keys and three standalone
        // arrows were registered without any item model, so the real client logged
        // "Unable to load model" for all eight (found by qa/run-visual-qa.sh on 2025-12-25).
        // The keys use the exact legacy randomtools icons imported through PXL; the wooden
        // and plastic arrows use the already-imported material_family mask + overlay pair
        // for their shaft type. The potion arrow has no standalone item icon in legacy (legacy
        // tipped arrows were per-material metadata) and keeps the vanilla spectral-arrow icon
        // as a declared placeholder until a dedicated potion-overlay asset is approved.
        for (var entry : org.gt6modern.neoforge.item.DungeonKeyItems.ALL.entrySet()) {
            String id = entry.getValue().getId().getPath();
            withExistingParent(id, mcLoc("item/generated"))
                .texture("layer0", modLoc("item/dungeon/" + id));
        }
        withExistingParent(org.gt6modern.neoforge.item.Gt6ArrowItems.WOODEN_ARROW.getId().getPath(),
                mcLoc("item/generated"))
            .texture("layer0", modLoc(MaterialFamilyTextures.itemPath("brick", "arrowgtwood")))
            .texture("layer1", modLoc(MaterialFamilyTextures.itemPath("brick", "arrowgtwood_overlay")));
        withExistingParent(org.gt6modern.neoforge.item.Gt6ArrowItems.PLASTIC_ARROW.getId().getPath(),
                mcLoc("item/generated"))
            .texture("layer0", modLoc(MaterialFamilyTextures.itemPath("brick", "arrowgtplastic")))
            .texture("layer1", modLoc(MaterialFamilyTextures.itemPath("brick", "arrowgtplastic_overlay")));
        withExistingParent(org.gt6modern.neoforge.item.Gt6ArrowItems.POTION_ARROW.getId().getPath(),
                mcLoc("item/generated"))
            .texture("layer0", mcLoc("item/spectral_arrow"));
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
        if (legacyIdentity.equals("MultiItemTechnological:1001")) {
            return modLoc("item/legacy/standalone/gt.multiitem.technological/1001");
        }
        if (legacyIdentity.equals("MultiItemTechnological:1020")) {
            return modLoc("item/legacy/standalone/gt.multiitem.technological/1020");
        }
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

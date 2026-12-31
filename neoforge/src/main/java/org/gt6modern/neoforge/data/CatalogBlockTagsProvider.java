// SPDX-License-Identifier: AGPL-3.0-or-later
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
        for (var wood : org.gt6modern.core.machine.BookshelfVariant.values()) {
            tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE).add(ResourceKey.create(
                Registries.BLOCK, ResourceLocation.parse(wood.id().toString())));
        }
        for (var wood : org.gt6modern.core.machine.BottleCrateState.WOODS) {
            tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE).add(ResourceKey.create(
                Registries.BLOCK, ResourceLocation.parse(wood.machineId())));
        }
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) {
            for (boolean shelf : new boolean[]{true, false}) {
                tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE).add(ResourceKey.create(
                    Registries.BLOCK, ResourceLocation.parse(wood.id(shelf).toString())));
            }
        }
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            if (!variant.bookshelf()) tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE).add(ResourceKey.create(
                Registries.BLOCK, ResourceLocation.parse(variant.entry().id().toString())));
        }
        for (var variant : org.gt6modern.core.machine.MaterialChestLockerVariant.all()) {
            // L132 explicitly uses harvest level zero, independent of material tool quality.
            if (variant.chest()) tag(variant.woodChest() ? net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE
                : net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE).add(ResourceKey.create(
                Registries.BLOCK, ResourceLocation.parse(variant.entry().id().toString())));
        }
        // aUtilWood: axe effectiveness, with redstoneLight hand-harvest semantics (no tier gate).
        for (var variant : org.gt6modern.core.machine.ItemBarrelBoxVariant.values()) {
            tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE).add(ResourceKey.create(
                Registries.BLOCK, ResourceLocation.parse(variant.id().toString())));
        }
        catalog.activeForms().stream()
            .filter(form -> form.kind() == org.gt6modern.core.content.ContentKind.BLOCK)
            .forEach(form -> add("forms/" + form.path(), form.registryPath()));
        catalog.standaloneBlocks().forEach(entry -> add(
            "blocks/" + entry.family().toLowerCase(java.util.Locale.ROOT),
            entry.registryPath()
        ));
        // T127G task 7 (D093): the stone-layer family joins the vanilla
        // stone/deepslate ore-replaceable hosts (the semantic bridge that
        // lets the later GT ore features place inside replaced GT stone,
        // mirroring the legacy "layers first" ordering) and is pickaxe
        // mineable at stone tool tier.
        org.gt6modern.neoforge.registration.Gt6Blocks.stoneLayerBlocks()
            .forEach((id, block) -> {
                net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> oreReplaceable =
                    id.getPath().startsWith("deepslate_")
                        ? net.minecraft.tags.BlockTags.DEEPSLATE_ORE_REPLACEABLES
                        : net.minecraft.tags.BlockTags.STONE_ORE_REPLACEABLES;
                if (!id.getPath().startsWith("cobble_") && !id.getPath().startsWith("mossy_")) {
                    tag(oreReplaceable).add(ResourceKey.create(Registries.BLOCK, id));
                }
                tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                    .add(ResourceKey.create(Registries.BLOCK, id));
                tag(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL)
                    .add(ResourceKey.create(Registries.BLOCK, id));
            });
        org.gt6modern.neoforge.registration.Gt6Blocks.stoneLayerOreBlocks()
            .forEach((id, block) -> tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ResourceKey.create(Registries.BLOCK, id)));
        // T127G-W-F2b (D105): legacy BlockDiggable uses the shovel tool family.
        org.gt6modern.neoforge.registration.Gt6Blocks.coloredClayPitBlocks()
            .forEach((id, block) -> tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL)
                .add(ResourceKey.create(Registries.BLOCK, id)));
        org.gt6modern.neoforge.registration.Gt6Blocks.netherCrystalBlocks()
            .forEach((id, block) -> tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ResourceKey.create(Registries.BLOCK, id)));
        // Loader_Ores.java L44-L45 marks both floor carriers dragon/wither
        // proof; the modern pair also inherits vanilla bedrock's feature guard.
        org.gt6modern.neoforge.registration.Gt6Blocks.bedrockOreFloorBlocks()
            .forEach((id, block) -> {
                ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
                tag(net.minecraft.tags.BlockTags.DRAGON_IMMUNE).add(key);
                tag(net.minecraft.tags.BlockTags.WITHER_IMMUNE).add(key);
                tag(net.minecraft.tags.BlockTags.FEATURES_CANNOT_REPLACE).add(key);
            });
        // MultiTileEntityBumbleHive.java:91 (canEntityDestroy): the hive refuses only the
        // ender dragon; the modern carrier is the vanilla dragon-immune block tag.
        tag(net.minecraft.tags.BlockTags.DRAGON_IMMUNE).add(ResourceKey.create(Registries.BLOCK,
            org.gt6modern.neoforge.registration.Gt6Blocks.BUMBLE_HIVE_ID));
        // Loader_Ores L71-L74: gravel/sand small ores use shovels; exact
        // netherrack/endstone small ores use pickaxes. Harvest level is zero,
        // so no needs_*_tool tier tag is added.
        org.gt6modern.neoforge.registration.StarterOreBlockFamilies.entries()
            .forEach(family -> {
                for (var id : family.sedimentOreIds()) {
                    tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL).add(
                        ResourceKey.create(Registries.BLOCK, id));
                }
                if (family.hasGravelSmallOre()) {
                    tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL).add(
                        ResourceKey.create(Registries.BLOCK, family.gravelSmallId())
                    );
                }
                if (family.hasSandSmallOre()) {
                    tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL).add(
                        ResourceKey.create(Registries.BLOCK, family.sandSmallId())
                    );
                }
                if (family.hasNetherrackSmallOre()) {
                    tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE).add(
                        ResourceKey.create(Registries.BLOCK, family.netherrackSmallId())
                    );
                }
                if (family.hasEndStoneSmallOre()) {
                    tag(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE).add(
                        ResourceKey.create(Registries.BLOCK, family.endStoneSmallId())
                    );
                }
            });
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

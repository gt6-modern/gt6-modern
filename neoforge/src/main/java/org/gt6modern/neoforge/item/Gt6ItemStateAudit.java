// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime-enforced item-state ownership inventory for the current content slice. */
public final class Gt6ItemStateAudit {
    private static final String MATERIAL_RATIONALE =
        "Material and form are registry identity; stack count is vanilla state.";
    private static final String MACHINE_RATIONALE =
        "Placed inventory, processing, tanks and energy remain BlockEntity-owned.";
    private static final String BUCKET_RATIONALE =
        "A full bucket's fluid and amount are represented by vanilla item identity.";
    private static final String TRANSPORT_RATIONALE =
        "Placed topology and future contents remain BlockEntity-owned.";
    private static final String ATTACHMENT_RATIONALE =
        "Configuration and signal state begin only after placement on a BlockEntity side.";
    private static final String CATALOG_FORM_RATIONALE =
        "The registry owns form identity; a persistent namespaced Data Component owns material identity.";
    private static final String CATALOG_STANDALONE_RATIONALE =
        "Standalone identity is the registry key; only the declared vanilla component family may vary.";
    private static final String CATALOG_BLOCK_RATIONALE =
        "Standalone BlockItems are stateless; placed behavior belongs to the block or its future subsystem owner.";
    private static final String BUMBLE_RATIONALE =
        "Species, scan state and genes are namespaced Data Components on the ItemStack.";
    private static final String TAPE_RATIONALE =
        "The six legacy tape ids carry their tier capacity and remaining uses in the tape_remaining Data Component.";
    private static final String SELECTOR_RATIONALE =
        "The registry owns Selector Tag identity; selector_configuration owns its legacy 0..24 setting.";
    private static final List<ItemStateDeclaration> DECLARATIONS = buildDeclarations();

    private Gt6ItemStateAudit() {
    }

    public static List<ItemStateDeclaration> declarations() {
        return DECLARATIONS;
    }

    public static void validateRuntime() {
        Set<ResourceLocation> runtimeItems = new TreeSet<>();
        BuiltInRegistries.ITEM.keySet().stream()
            .filter(id -> id.getNamespace().equals(Gt6ModernCore.MOD_ID))
            .forEach(runtimeItems::add);
        Set<ResourceLocation> declaredItems = new TreeSet<>();
        DECLARATIONS.forEach(declaration -> declaredItems.add(declaration.itemId()));
        if (!runtimeItems.equals(declaredItems)) {
            throw new IllegalStateException(
                "GT6 Modern item-state audit is incomplete; runtime=" + runtimeItems
                    + ", declared=" + declaredItems
            );
        }

        boolean itemOwnedStateDeclared = DECLARATIONS.stream()
            .anyMatch(declaration -> declaration.ownership().customDataComponentRequired());
        boolean customComponentRegistered = BuiltInRegistries.DATA_COMPONENT_TYPE.keySet().stream()
            .anyMatch(id -> id.getNamespace().equals(Gt6ModernCore.MOD_ID));
        if (itemOwnedStateDeclared != customComponentRegistered) {
            throw new IllegalStateException(
                "GT6 Modern Data Component registrations do not match item ownership declarations"
            );
        }
    }

    private static List<ItemStateDeclaration> buildDeclarations() {
        List<ItemStateDeclaration> declarations = new ArrayList<>();
        Gt6Items.LONG_DISTANCE_FLUID_SEGMENT_ITEMS.keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(id, ItemStateOwnership.STATELESS_TRANSPORT_BLOCK, TRANSPORT_RATIONALE)
        ));
        Gt6Items.materialFormItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_MATERIAL_FORM,
                MATERIAL_RATIONALE
            )
        ));
        Gt6Items.catalogFormItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.MATERIAL_COMPONENT,
                CATALOG_FORM_RATIONALE
            )
        ));
        java.util.Map<String, ItemStateOwnership> catalogOwnership = java.util.Map.of(
            "VANILLA_DURABILITY", ItemStateOwnership.VANILLA_DURABILITY,
            "VANILLA_BOOK_COMPONENT", ItemStateOwnership.VANILLA_BOOK_COMPONENT,
            "VANILLA_CONTAINER_COMPONENT", ItemStateOwnership.VANILLA_CONTAINER_COMPONENT,
            "STATELESS_STANDALONE", ItemStateOwnership.STATELESS_STANDALONE
        );
        org.gt6modern.core.content.CompleteContentCatalog.loadDefault().standaloneItems()
            .forEach(entry -> {
                net.minecraft.resources.ResourceLocation standaloneId =
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        Gt6ModernCore.MOD_ID, entry.registryPath());
                // B04 S1: the six tape ids carry item-owned remaining uses in
                // the tape_remaining Data Component, not registry identity alone.
                if (org.gt6modern.neoforge.item.DuctTapeStateAdapter.matchesExactProfile(standaloneId)) {
                    declarations.add(new ItemStateDeclaration(
                        standaloneId,
                        ItemStateOwnership.ITEM_OWNED,
                        TAPE_RATIONALE
                    ));
                } else {
                    declarations.add(new ItemStateDeclaration(
                        standaloneId,
                        java.util.Objects.requireNonNull(
                            catalogOwnership.get(entry.stateOwnership()),
                            "Unknown catalog item ownership: " + entry.stateOwnership()
                        ),
                        CATALOG_STANDALONE_RATIONALE
                    ));
                }
            });
        Gt6Items.catalogBlockItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_BLOCK,
                CATALOG_BLOCK_RATIONALE
            )
        ));
        Gt6Items.catalogTransportItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_TRANSPORT_BLOCK,
                TRANSPORT_RATIONALE
            )
        ));
        Gt6Items.catalogMachineBlockItems().keySet().forEach(id -> {
            boolean bottleCrate = org.gt6modern.core.machine.BottleCrateState.WOODS.stream()
                .anyMatch(wood -> wood.machineId().equals(id.toString()))
                || org.gt6modern.core.machine.MachineCatalog.loadDefault().get(
                    org.gt6modern.core.registry.NamespacedId.parse(id.toString()))
                    .flatMap(org.gt6modern.core.machine.MaterialStorageVariant::forEntry)
                    .filter(variant -> !variant.bookshelf()).isPresent()
                || java.util.Arrays.stream(org.gt6modern.core.machine.NativeWoodStorageVariant.values())
                    .anyMatch(wood -> wood.bottleCrateId().toString().equals(id.toString()));
            declarations.add(new ItemStateDeclaration(id,
                bottleCrate ? ItemStateOwnership.VANILLA_CUSTOM_DATA : ItemStateOwnership.STATELESS_MACHINE_BLOCK,
                bottleCrate ? "Bottle Crate inventory belongs to its versioned namespaced vanilla CustomData carrier; nonempty crates are single items."
                    : MACHINE_RATIONALE));
        });
        Gt6Items.oreBlockItems().keySet().stream()
            .filter(id -> !Gt6Items.materialFormItems().containsKey(id))
            .forEach(id -> declarations.add(new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_MATERIAL_FORM,
                MATERIAL_RATIONALE
            )));
        // T127G task 7 (D093): stone-layer BlockItems are stateless
        // material-derived blocks (same ownership class as the ore family).
        Gt6Items.stoneLayerBlockItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_MATERIAL_FORM,
                MATERIAL_RATIONALE
            )
        ));
        // G06 keeps the two harvested plant identities in vanilla CustomData.
        // Other decoration BlockItems still carry no instance-owned identity.
        Gt6Items.decorBlockItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                id.getPath().equals("bush") || id.getPath().equals("glowtus")
                    ? ItemStateOwnership.VANILLA_CUSTOM_DATA : ItemStateOwnership.STATELESS_BLOCK,
                id.getPath().equals("bush") || id.getPath().equals("glowtus")
                    ? "Harvested plant identity belongs to the ItemStack's namespaced vanilla CustomData."
                    : CATALOG_BLOCK_RATIONALE
            )
        ));
        Gt6Items.coloredClayPitBlockItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(
                id,
                ItemStateOwnership.STATELESS_BLOCK,
                CATALOG_BLOCK_RATIONALE
            )
        ));
        Gt6Items.netherCrystalBlockItems().keySet().forEach(id -> declarations.add(
            new ItemStateDeclaration(id, ItemStateOwnership.STATELESS_BLOCK, CATALOG_BLOCK_RATIONALE)
        ));
        declarations.add(new ItemStateDeclaration(
            org.gt6modern.neoforge.registration.BasaltBrickContent.ID,
            ItemStateOwnership.STATELESS_BLOCK,
            "Source basalt BRICK3 is carried by its independent registry ID; it has no per-item state."
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.KINETIC_CRUSHER_ID,
            ItemStateOwnership.STATELESS_MACHINE_BLOCK,
            MACHINE_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.BRONZE_STEAM_ENGINE_ID,
            ItemStateOwnership.STATELESS_MACHINE_BLOCK,
            MACHINE_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.BRONZE_FLUID_PIPE_ID,
            ItemStateOwnership.STATELESS_TRANSPORT_BLOCK,
            TRANSPORT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.BRASS_ITEM_PIPE_ID,
            ItemStateOwnership.STATELESS_TRANSPORT_BLOCK,
            TRANSPORT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.REDSTONE_EMITTER_COVER_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            ATTACHMENT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.SELECTOR_TAG_ID,
            ItemStateOwnership.ITEM_OWNED,
            SELECTOR_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.ITEM_FILTER_COVER_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            ATTACHMENT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.FLUID_FILTER_COVER_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            ATTACHMENT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.COVER_CONTROLLER_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            ATTACHMENT_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            Gt6Items.SHUTTER_COVER_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            ATTACHMENT_RATIONALE
        ));
        // G03: the Prospector carries only vanilla durability state; probing
        // is a stateless server-side action.
        declarations.add(new ItemStateDeclaration(
            Gt6Items.PROSPECTOR_ID,
            ItemStateOwnership.VANILLA_DURABILITY,
            "The Prospector's durability bar is vanilla item durability; probing is stateless."
        ));
        for (ResourceLocation bucketId : Gt6Items.fluidBuckets().keySet()) {
            declarations.add(new ItemStateDeclaration(
                bucketId,
                ItemStateOwnership.VANILLA_FLUID_CONTAINER,
                BUCKET_RATIONALE
            ));
        }
        // P12-G08 S2: bumblebee caste items carry species/scanned/genes components.
        org.gt6modern.neoforge.registration.Gt6BumbleItems.bumbleItems().keySet().forEach(id ->
            declarations.add(new ItemStateDeclaration(
                id,
                ItemStateOwnership.ITEM_OWNED,
                BUMBLE_RATIONALE
            )));
        // P12-G08 S3: the hive BlockItem is stateless; placed behavior is the BE's.
        declarations.add(new ItemStateDeclaration(
            org.gt6modern.neoforge.registration.Gt6BumbleItems.HIVE_ID,
            ItemStateOwnership.STATELESS_ATTACHMENT,
            CATALOG_BLOCK_RATIONALE
        ));
        // P12-G08 S4: the two Bumbliary machine BlockItems are stateless; all machine
        // state is BlockEntity-owned (the legacy machine consumes no energy).
        declarations.add(new ItemStateDeclaration(
            org.gt6modern.neoforge.registration.Gt6BumbleItems.BUMBLIARY_ID,
            ItemStateOwnership.STATELESS_MACHINE_BLOCK,
            MACHINE_RATIONALE
        ));
        declarations.add(new ItemStateDeclaration(
            org.gt6modern.neoforge.registration.Gt6BumbleItems.BUMBLIARY_ADVANCED_ID,
            ItemStateOwnership.STATELESS_MACHINE_BLOCK,
            MACHINE_RATIONALE
        ));
        // P12-G08 S2: the five Bumblelyzer voltage-tier BlockItems are stateless; all
        // machine state (slots, tank, energy buffer, job) is BlockEntity-owned.
        for (ResourceLocation analyzerId : org.gt6modern.neoforge.registration.Gt6Blocks.BUMBLELYZER_IDS) {
            declarations.add(new ItemStateDeclaration(
                analyzerId,
                ItemStateOwnership.STATELESS_MACHINE_BLOCK,
                MACHINE_RATIONALE
            ));
        }
        // P12-G08 S4: comb products are stateless standalone items.
        for (org.gt6modern.core.bee.BumbleComb comb : org.gt6modern.core.bee.BumbleComb.ALL) {
            declarations.add(new ItemStateDeclaration(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "comb_" + comb.id()),
                ItemStateOwnership.STATELESS_STANDALONE,
                CATALOG_STANDALONE_RATIONALE
            ));
        }
        // P12-G08 S4: the dungeon loot chest BlockItem is stateless; the carried
        // loot table and seed live on the BlockEntity (GAP-7 replacement half).
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.DUNGEON_CHEST_ID,
            ItemStateOwnership.STATELESS_BLOCK,
            CATALOG_BLOCK_RATIONALE
        ));
        // P12-G08 S6: the three GT arrow items are stateless standalone items;
        // the projectile payload stack lives on the arrow entity (GAP-3).
        for (org.gt6modern.core.registry.NamespacedId arrowId
            : org.gt6modern.neoforge.item.Gt6ArrowItems.ALL.keySet()) {
            declarations.add(new ItemStateDeclaration(
                ResourceLocation.fromNamespaceAndPath(arrowId.namespace(), arrowId.path()),
                ItemStateOwnership.STATELESS_STANDALONE,
                CATALOG_STANDALONE_RATIONALE
            ));
        }
        // P12-G08 S7: the five dungeon keys carry their binding id in the
        // namespaced gt.key custom data; a blank key has none until it first
        // binds (GAP-11 lock half, D-5).
        for (String material : org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan.KEY_MATERIALS) {
            declarations.add(new ItemStateDeclaration(
                ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "dungeon_key_" + material),
                ItemStateOwnership.ITEM_OWNED,
                "The binding key id lives in the item's namespaced gt.key custom data."
            ));
        }
        // P12-G08 S7: the dungeon safe BlockItem is stateless; the gt.key
        // binding is BlockEntity state placed up front by worldgen.
        declarations.add(new ItemStateDeclaration(
            Gt6Blocks.DUNGEON_SAFE_ID,
            ItemStateOwnership.STATELESS_BLOCK,
            CATALOG_BLOCK_RATIONALE
        ));
        declarations.sort(java.util.Comparator.comparing(ItemStateDeclaration::itemId));
        Set<ResourceLocation> unique = new TreeSet<>();
        for (ItemStateDeclaration declaration : declarations) {
            if (!unique.add(declaration.itemId())) {
                throw new IllegalStateException(
                    "Duplicate item-state declaration: " + declaration.itemId()
                );
            }
        }
        return List.copyOf(declarations);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.junit.jupiter.api.Test;

class Gt6ItemStateAuditTest {
    @Test
    void bushAndGlowtusDeclareTheirRealVanillaItemData() {
        for (String path : new String[] {"bush", "glowtus"}) {
            var id = net.minecraft.resources.ResourceLocation.parse("gt6modern:" + path);
            var declaration = Gt6ItemStateAudit.declarations().stream()
                .filter(candidate -> candidate.itemId().equals(id)).findFirst().orElseThrow();
            assertEquals("VANILLA_CUSTOM_DATA", declaration.ownership().name(), path);
            assertFalse(declaration.ownership().customDataComponentRequired(), path);
        }
    }

    @Test
    void everyCurrentItemHasAnExplicitStateOwner() {
        Gt6ItemStateAudit.validateRuntime();
        // D100 (W-I2): 6,159 + 30 forms + 84 carriers - 5 normal-stone IDs
        // shared by both sets = 6,268. D105 adds four colored clay blocks;
        // D101 (W-I3a) adds red clay.
        // Jade/Onyx add 18 form-owned items plus 15 non-overlapping alternate
        // ore BlockItems, all stateless material identities.
        // Tiger-eye-B raises the gem-slice lock to 6_654; T127G-MC-TREE-GROWTH
        // adds nine dedicated sapling items (+9).
        // P12-F02 makes dust_div72 available for all 326 component-backed
        // material profiles and adds the direct Cinnabar gem output; every
        // added item remains stateless.
        // P12-E07 adds four stateless long-distance fluid-pipeline segment items;
        // after the P12-G02 rebase the declaration count is locked against the
        // live registry instead of a stale hard-coded total.
        var registered = net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet().stream()
            .filter(id -> id.getNamespace().equals("gt6modern")).collect(Collectors.toSet());
        var declared = Gt6ItemStateAudit.declarations().stream().map(ItemStateDeclaration::itemId)
            .collect(Collectors.toSet());
        var onlyRuntime = new java.util.TreeSet<>(registered); onlyRuntime.removeAll(declared);
        var onlyDeclared = new java.util.TreeSet<>(declared); onlyDeclared.removeAll(registered);
        assertEquals(registered, declared, "onlyRuntime=" + onlyRuntime + " onlyDeclared=" + onlyDeclared);
        assertEquals(declared.size(), Gt6ItemStateAudit.declarations().size(), "No duplicate state ownership");

        assertTrue(Gt6ItemStateAudit.declarations().stream().anyMatch(
            declaration -> declaration.ownership().customDataComponentRequired()
        ));

        Map<ItemStateOwnership, Long> counts = Gt6ItemStateAudit.declarations().stream()
            .collect(Collectors.groupingBy(
                ItemStateDeclaration::ownership,
                Collectors.counting()
            ));
        // 1,135 = 1,100 + 35 task-9 items (5 materials x 6 forms + 5
        // deepslate ore block items).
        var expectedMaterialItems = new java.util.TreeSet<>(Gt6Items.materialFormItems().keySet());
        expectedMaterialItems.addAll(Gt6Items.oreBlockItems().keySet());
        expectedMaterialItems.addAll(Gt6Items.stoneLayerBlockItems().keySet());
        assertEquals(expectedMaterialItems, Gt6ItemStateAudit.declarations().stream()
            .filter(entry -> entry.ownership() == ItemStateOwnership.STATELESS_MATERIAL_FORM)
            .map(ItemStateDeclaration::itemId).collect(Collectors.toSet()));

        // G08 S4: +2 Bumbliary machine BlockItems; G08 S2: +5 Bumblelyzer tiers.
        // B04:118 material storage additions; all66 wood/material crates own CustomData.
        // Preserve the existing classification: +118 Drawer/Standard and +118 Hopper/Queue identities.
        // Registration/declaration set equality above remains authoritative.
        // D188: 40 external-mod compatibility rows are not registered machine BlockItems.
        // #485 / #456: 63 rows whose identity a dedicated registration owns (12 transport, 48 gear_box axles, 3 bee).
        assertEquals(1_356 + 36 + 2 + 5 + 5 + 5 - 6 + 59 + 59 + 118 - 60 + 118 + 16 + 59 + 118 + 118 - 40 - 63, counts.get(ItemStateOwnership.STATELESS_MACHINE_BLOCK));
        assertEquals(681, counts.get(ItemStateOwnership.VANILLA_FLUID_CONTAINER));
        assertEquals(1_102, counts.get(ItemStateOwnership.STATELESS_TRANSPORT_BLOCK));
        // G08 S3: +1 bumble hive BlockItem.
        assertEquals(5 + 1, counts.get(ItemStateOwnership.STATELESS_ATTACHMENT));
        assertEquals(326, counts.get(ItemStateOwnership.MATERIAL_COMPONENT));
        // G03: +1 Prospector item (vanilla durability). Main additionally reclassified
        // eight random-tool carriers as stateless (503 - 8 + 1). The six
        // duct-tape full/used registry items are now ITEM_OWNED, so subtract
        // them here as well (503 - 8 + 1 - 6).
        assertEquals(503 - 8 + 1 - 6, counts.get(ItemStateOwnership.VANILLA_DURABILITY));
        var ductTapeIds = new java.util.TreeSet<net.minecraft.resources.ResourceLocation>();
        for (String path : new String[] {
            "standalone_multi_item_random_tools_12000",
            "standalone_multi_item_random_tools_12001",
            "standalone_multi_item_random_tools_12002",
            "standalone_multi_item_random_tools_12003",
            "standalone_multi_item_random_tools_12008",
            "standalone_multi_item_random_tools_12009"
        }) {
            ductTapeIds.add(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", path));
        }
        var itemOwnedIds = Gt6ItemStateAudit.declarations().stream()
            .filter(declaration -> declaration.ownership() == ItemStateOwnership.ITEM_OWNED)
            .map(ItemStateDeclaration::itemId)
            .collect(java.util.stream.Collectors.toSet());
        assertTrue(itemOwnedIds.containsAll(ductTapeIds), "missing ITEM_OWNED duct tape ids");
        assertEquals(31, counts.get(ItemStateOwnership.VANILLA_BOOK_COMPONENT));
        assertEquals(275, counts.get(ItemStateOwnership.VANILLA_CONTAINER_COMPONENT));
        // G08 S4: +20 comb products; G08 S6: +3 GT arrow items.
        assertEquals(588 + 8 + 20 + 3, counts.get(ItemStateOwnership.STATELESS_STANDALONE));
        // Four wood slabs plus the six reviewed world-material slabs are
        // catalog BlockItems. Basalt bricks use their independent BlockItem.
        // G08 S4: +1 dungeon-chest BlockItem. G08 S7: +1 dungeon-safe BlockItem.
        assertEquals(146 + 9 - 2 + NetherCrystalCatalog.MATERIAL_IDS.size() + 4 + 6 + 1 + 1 + 1,
            counts.get(ItemStateOwnership.STATELESS_BLOCK));
        assertEquals(2 + 6 + 60 + 17, Gt6ItemStateAudit.declarations().stream()
            .filter(declaration -> declaration.ownership().name().equals("VANILLA_CUSTOM_DATA")).count());
        for (var wood : org.gt6modern.core.machine.BottleCrateState.WOODS) {
            var declaration = Gt6ItemStateAudit.declarations().stream()
                .filter(candidate -> candidate.itemId().toString().equals(wood.machineId())).findFirst().orElseThrow();
            assertEquals(ItemStateOwnership.VANILLA_CUSTOM_DATA, declaration.ownership(), wood.name());
        }
        for (int suffix : new int[] {0, 1, 2, 3, 4, 6000, 6001, 6002}) {
            var id = net.minecraft.resources.ResourceLocation.parse(
                "gt6modern:standalone_multi_item_random_tools_" + suffix
            );
            var declaration = Gt6ItemStateAudit.declarations().stream()
                .filter(candidate -> candidate.itemId().equals(id))
                .findFirst()
                .orElseThrow();
            assertEquals(ItemStateOwnership.STATELESS_STANDALONE,
                declaration.ownership(), id.toString());
        }
        for (String path : new String[] {
            "planks_slab", "planks_fireproof_slab",
            "planks2_slab", "planks2_fireproof_slab"
        }) {
            var id = net.minecraft.resources.ResourceLocation.parse("gt6modern:" + path);
            var declaration = Gt6ItemStateAudit.declarations().stream()
                .filter(candidate -> candidate.itemId().equals(id))
                .findFirst()
                .orElseThrow();
            assertEquals(ItemStateOwnership.STATELESS_BLOCK,
                declaration.ownership(), id.toString());
        }
    }

    @Test
    void machineBlockItemsDoNotCarryPlacedMachineState() {
        ItemStack crusher = new ItemStack(Gt6Items.KINETIC_CRUSHER.get());
        ItemStack engine = new ItemStack(Gt6Items.BRONZE_STEAM_ENGINE.get());
        ItemStack pipe = new ItemStack(Gt6Items.BRONZE_FLUID_PIPE.get());
        ItemStack itemPipe = new ItemStack(Gt6Items.BRASS_ITEM_PIPE.get());
        ItemStack cover = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        ItemStack itemFilter = new ItemStack(Gt6Items.ITEM_FILTER_COVER.get());
        ItemStack fluidFilter = new ItemStack(Gt6Items.FLUID_FILTER_COVER.get());
        ItemStack controller = new ItemStack(Gt6Items.COVER_CONTROLLER.get());
        ItemStack shutter = new ItemStack(Gt6Items.SHUTTER_COVER.get());

        assertTrue(crusher.getComponentsPatch().isEmpty());
        assertTrue(engine.getComponentsPatch().isEmpty());
        assertTrue(pipe.getComponentsPatch().isEmpty());
        assertTrue(itemPipe.getComponentsPatch().isEmpty());
        assertTrue(cover.getComponentsPatch().isEmpty());
        assertTrue(itemFilter.getComponentsPatch().isEmpty());
        assertTrue(fluidFilter.getComponentsPatch().isEmpty());
        assertTrue(controller.getComponentsPatch().isEmpty());
        assertTrue(shutter.getComponentsPatch().isEmpty());
    }
    @Test void allSixtyMaterialCratesOwnTheirVanillaPortablePayload() {
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            var declared = Gt6ItemStateAudit.declarations().stream().filter(d -> d.itemId().toString().equals(variant.entry().id().toString())).findFirst().orElseThrow();
            assertEquals(variant.bookshelf() ? ItemStateOwnership.STATELESS_MACHINE_BLOCK : ItemStateOwnership.VANILLA_CUSTOM_DATA, declared.ownership());
        }
    }

    @Test void seventeenNativeCratesOwnPortableDataAndSeventeenShelvesRemainStatelessItems() {
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) for (boolean shelf : new boolean[]{true, false}) {
            var declared = Gt6ItemStateAudit.declarations().stream()
                .filter(d -> d.itemId().toString().equals(wood.id(shelf).toString())).findFirst().orElseThrow();
            assertEquals(shelf ? ItemStateOwnership.STATELESS_MACHINE_BLOCK : ItemStateOwnership.VANILLA_CUSTOM_DATA, declared.ownership());
        }
    }

}

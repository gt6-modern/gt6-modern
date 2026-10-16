// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Every C ingredient is an actual prior CraftingMenu result, never a supplied machine shell. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04DrawerMassAcquisitionGameTests {
    private B04DrawerMassAcquisitionGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_drawer_mass_acquisition")
    public static void b04DrawerMassAll120SourceCraftAndPlace(GameTestHelper helper) {
        runCrafts(helper, variants(), false, 0, "b04DrawerMassAll120SourceCraftAndPlace");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_drawer_mass_acquisition")
    public static void b04DrawerMassWrongMaterialAndToolRemainders(GameTestHelper helper) {
        runCrafts(helper, representatives().stream().map(e -> MaterialDrawerMassVariant.forEntry(e).orElseThrow()).toList(), true, 0, "b04DrawerMassWrongMaterialAndToolRemainders");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_drawer_mass_acquisition")
    public static void b04DrawerMassAnyWTungstenInputs(GameTestHelper helper) {
        // Each ingredient independently accepts the W family. The chest stays the fixed aID26 output.
        runCrafts(helper, variants().stream().filter(v -> v.entry().materialExpression().equals("ANY.W")).toList(), true, 3, "b04DrawerMassAnyWTungstenInputs");
    }

    private static void runCrafts(GameTestHelper helper, List<MaterialDrawerMassVariant> variants, boolean negatives, int alternatives, String method) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldFloor = level.getBlockState(target.below());
        var actor = player(level, table); int products = 0, chests = 0;
        try {
            if (!negatives) require(variants.size() == 120, "full acquisition requires exactly120 source products");
            for (var variant : variants) for (int alternative = 0; alternative < Math.max(1, alternatives); alternative++) {
                actor.getInventory().clearContent(); level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                int chestCount = variant.drawer() ? 4 : 2;
                var craftedChests = new java.util.ArrayList<ItemStack>();
                for (int i = 0; i < chestCount; i++) {
                    craftedChests.add(craftChest(actor, table, variant, alternative)); chests++;
                }
                ItemStack result = craftStorage(actor, table, variant, craftedChests, alternative, negatives);
                clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setYRot((products % 4) * 90);
                actor.setXRot(variant.drawer() ? products % 6 == 4 ? 90 : products % 6 == 5 ? -90 : 0 : 0);
                require(result.getMaxStackSize() == variant.maxItemStack(), "source empty shell limit " + variant.entry().id());
                actor.setItemInHand(InteractionHand.MAIN_HAND, result);
                require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted BlockItem did not place/consume " + variant.entry().id());
                require(level.getBlockEntity(target) instanceof MachineBlockEntity, "crafted host absent " + variant.entry().id());
                var host = (MachineBlockEntity) level.getBlockEntity(target);
                require(host.entry().id().equals(variant.entry().id()) && host.entry().materialId().equals(variant.materialId().toString()), "crafted identity/material drift " + variant.entry().id());
                require(variant.drawer() ? host.drawer() != null && host.drawer().getContainerSize() == 144 : host.massStorage() != null && host.massStorage().capacity() == 1_000_000, "crafted runtime absent " + variant.entry().id());
                if (variant.drawer() && Math.abs(actor.getXRot()) == 90) require(host.facing() == (actor.getXRot() > 0 ? Direction.UP : Direction.DOWN), "vertical crafted Drawer placement " + variant.entry().id());
                clear(level, target); products++;
            }
            require(products == variants.size() * Math.max(1, alternatives), "product craft accounting");
            com.mojang.logging.LogUtils.getLogger().info("B04_DRAWER_MASS_ACQUISITION products={} actualChestCrafts={} actualCraftingMenu=true actualBlockItem=true negativeCases={} anyWAlternatives={}", products, chests, negatives, alternatives);
            passed(B04DrawerMassAcquisitionGameTests.class, method);
            helper.succeed();
        } finally {
            close(actor); clear(level, target); level.setBlockAndUpdate(target, oldTarget);
            level.setBlockAndUpdate(target.below(), oldFloor); level.setBlockAndUpdate(table, oldTable);
        }
    }

    private static CraftingMenu open(ServerPlayer actor, BlockPos table) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(click(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu, "actual survival crafting table did not open");
        return (CraftingMenu) actor.containerMenu;
    }
    private static ItemStack component(MaterialDrawerMassVariant variant, String form, int cell, int alternative) {
        var material = variant.materialId();
        if (alternative == 1 || alternative == 2 && cell % 3 == 0) material = MaterialId.gt6Modern("tungsten_sintered");
        return MaterialFormStacks.create(material, form, 1);
    }
    private static void recipe(ServerPlayer actor, String id, List<String> pattern, int line) {
        var holder = actor.serverLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/" + id)).orElseThrow();
        require(holder.value() instanceof SourceCraftingRecipe, "not source_crafting " + id);
        var source = (SourceCraftingRecipe) holder.value();
        require(source.pattern().equals(pattern) && !source.mirrored(), "source shape/mirroring " + id);
        require(source.source().get("legacyLines").equals(Integer.toString(line))
            && source.source().get("sourceEntryKey").equals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L" + line + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1"), "canonical source provenance " + id);
    }
    private static ItemStack craftChest(ServerPlayer actor, BlockPos table, MaterialDrawerMassVariant variant, int alternative) {
        var menu = open(actor, table); String material = variant.materialId().value().path();
        recipe(actor, "material_chest/" + material, List.of("sPw", "RSR", "PPP"), 132);
        for (var cell : Map.of(2, "plate", 4, "ring", 5, "stick", 6, "ring", 7, "plate", 8, "plate", 9, "plate").entrySet())
            menu.getSlot(cell.getKey()).set(component(variant, cell.getValue(), cell.getKey(), alternative));
        Map<Integer, ItemStack> tools = Map.of(1, tool("saw"), 3, tool("wrench")); tools.forEach((slot, stack) -> menu.getSlot(slot).set(stack.copy()));
        return take(actor, menu, variant.metalChestId().toString(), tools, Map.of(1, 100L, 3, 800L));
    }
    private static ItemStack craftStorage(ServerPlayer actor, BlockPos table, MaterialDrawerMassVariant variant, List<ItemStack> chests, int alternative, boolean negatives) {
        var menu = open(actor, table); boolean drawer = variant.drawer(); var id = variant.entry().id().toString();
        recipe(actor, (drawer ? "material_drawer/" : "standard_mass_storage/") + variant.materialId().value().path(),
            drawer ? List.of("CTC", "TdT", "CTC") : List.of("TCT", "wMd", "TCT"), drawer ? 140 : 141);
        int[] chestSlots = drawer ? new int[] {1, 3, 7, 9} : new int[] {2, 8};
        for (int i = 0; i < chestSlots.length; i++) menu.getSlot(chestSlots[i]).set(chests.get(i));
        int[] screws = drawer ? new int[] {2, 4, 6, 8} : new int[] {1, 3, 7, 9};
        for (int slot : screws) menu.getSlot(slot).set(component(variant, "screw", slot, alternative));
        if (!drawer) menu.getSlot(5).set(component(variant, "casing_machine", 5, alternative));
        Map<Integer, ItemStack> tools = new LinkedHashMap<>(); tools.put(drawer ? 5 : 6, tool("screwdriver")); if (!drawer) tools.put(4, tool("wrench"));
        tools.forEach((slot, stack) -> menu.getSlot(slot).set(stack.copy()));
        require(menu.getSlot(0).getItem().is(item(id).getItem()), "actual source result absent " + id + " Wmode=" + alternative);
        if (negatives) {
            int chestSlot = chestSlots[0]; var ownChest = menu.getSlot(chestSlot).getItem().copy();
            for (var wrong : List.of(new ItemStack(Items.CHEST), new ItemStack(Items.TRAPPED_CHEST),
                item(B04ChestLockerGameTests.entry(true, variant.materialId().value().path().equals("lead") ? "gold" : "lead").id().toString()),
                item("gt6modern:machine/storage_item/500178"))) {
                menu.getSlot(chestSlot).set(wrong); require(menu.getSlot(0).getItem().isEmpty(), "foreign/arbitrary chest accepted " + id);
            }
            menu.getSlot(chestSlot).set(ownChest);
            int screwSlot = screws[0]; var screw = menu.getSlot(screwSlot).getItem().copy();
            menu.getSlot(screwSlot).set(MaterialFormStacks.create(MaterialId.gt6Modern(variant.materialId().value().path().equals("lead") ? "gold" : "lead"), "screw", 1));
            require(menu.getSlot(0).getItem().isEmpty(), "wrong screw material accepted " + id);
            menu.getSlot(screwSlot).set(component(variant, "stick", screwSlot, alternative)); require(menu.getSlot(0).getItem().isEmpty(), "wrong form accepted " + id); menu.getSlot(screwSlot).set(screw);
            if (!drawer) {
                var casing = menu.getSlot(5).getItem().copy(); menu.getSlot(5).set(MaterialFormStacks.create(MaterialId.gt6Modern(variant.materialId().value().path().equals("lead") ? "gold" : "lead"), "casing_machine", 1));
                require(menu.getSlot(0).getItem().isEmpty(), "wrong casing accepted " + id); menu.getSlot(5).set(casing);
            }
            for (var cell : tools.entrySet()) {
                menu.getSlot(cell.getKey()).set(ItemStack.EMPTY); require(menu.getSlot(0).getItem().isEmpty(), "missing tool accepted " + id);
                menu.getSlot(cell.getKey()).set(tool("saw")); require(menu.getSlot(0).getItem().isEmpty(), "wrong tool accepted " + id); menu.getSlot(cell.getKey()).set(cell.getValue().copy());
            }
            if (!drawer) {
                menu.getSlot(4).set(tools.get(6).copy()); menu.getSlot(6).set(tools.get(4).copy());
                require(menu.getSlot(0).getItem().isEmpty(), "mirrored Standard accepted " + id);
                menu.getSlot(4).set(tools.get(4).copy()); menu.getSlot(6).set(tools.get(6).copy());
            }
        }
        return take(actor, menu, id, tools, drawer ? Map.of(5, 400L) : Map.of(4, 800L, 6, 400L));
    }
    private static ItemStack take(ServerPlayer actor, CraftingMenu menu, String id, Map<Integer, ItemStack> tools, Map<Integer, Long> wear) {
        require(menu.getSlot(0).getItem().is(item(id).getItem()) && menu.getSlot(0).getItem().getCount() == 1, "source result count/identity " + id);
        menu.clicked(0, 0, ClickType.PICKUP, actor); var output = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
        require(output.is(item(id).getItem()) && output.getCount() == 1, "survival result take " + id);
        for (int slot = 1; slot <= 9; slot++) {
            var remaining = menu.getSlot(slot).getItem();
            if (tools.containsKey(slot)) {
                var expected = tools.get(slot).copy(); ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(expected).orElseThrow().use(wear.get(slot), true).orElseThrow());
                require(ItemStack.matches(expected, remaining), "tool wear/components/remaining at " + slot + " " + id); menu.getSlot(slot).set(ItemStack.EMPTY);
            } else require(remaining.isEmpty(), "ingredient not consumed exactly once at " + slot + " " + id);
        }
        actor.closeContainer(); return output;
    }
}

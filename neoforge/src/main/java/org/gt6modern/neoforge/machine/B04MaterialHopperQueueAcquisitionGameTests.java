// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MaterialHopperQueueGameTests.*;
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
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Every C ingredient is an actual prior CraftingMenu result, never a supplied machine shell. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MaterialHopperQueueAcquisitionGameTests {
    private B04MaterialHopperQueueAcquisitionGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_material_hopper_queue_acquisition")
    public static void b04MaterialHopperQueueAll120CraftAndPlace(GameTestHelper helper) {
        runCrafts(helper, variants(), false, 0, "b04MaterialHopperQueueAll120CraftAndPlace");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_hopper_queue_acquisition")
    public static void b04MaterialHopperQueueWrongMaterialToolsAndChestInputs(GameTestHelper helper) {
        runCrafts(helper, representatives(), true, 0, "b04MaterialHopperQueueWrongMaterialToolsAndChestInputs");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_hopper_queue_acquisition")
    public static void b04MaterialHopperQueueAnyWTungstenAlternatives(GameTestHelper helper) {
        // Each form ingredient independently accepts W or sintered W; output stays aID26.
        runCrafts(helper, variants().stream().filter(v -> v.entry().materialExpression().equals("ANY.W")).toList(), true, 3, "b04MaterialHopperQueueAnyWTungstenAlternatives");
    }

    private static void runCrafts(GameTestHelper helper, List<MaterialHopperVariant> variants, boolean negatives, int alternatives, String method) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldFloor = level.getBlockState(target.below());
        var actor = player(level, table); int products = 0, chests = 0;
        try {
            if (!negatives) require(variants.size() == 120, "full acquisition requires exactly120 source products");
            for (var variant : variants) for (int alternative = 0; alternative < Math.max(1, alternatives); alternative++) {
                actor.getInventory().clearContent(); level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                int chestCount = variant.queue() ? 2 : 1;
                var craftedChests = new java.util.ArrayList<ItemStack>();
                for (int i = 0; i < chestCount; i++) {
                    craftedChests.add(craftChest(actor, table, products % 2 == 1)); chests++;
                }
                ItemStack result = craftStorage(actor, table, variant, craftedChests, alternative, negatives);
                clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setYRot((products % 4) * 90);
                actor.setXRot(0);
                require(result.getMaxStackSize() == variant.maxItemStack(), "source empty shell limit " + variant.entry().id());
                actor.setItemInHand(InteractionHand.MAIN_HAND, result);
                require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted BlockItem did not place/consume " + variant.entry().id());
                require(level.getBlockEntity(target) instanceof MachineBlockEntity, "crafted host absent " + variant.entry().id());
                var host = (MachineBlockEntity) level.getBlockEntity(target);
                require(host.entry().id().equals(variant.entry().id()) && host.entry().materialId().equals(variant.materialId().toString()), "crafted identity/material drift " + variant.entry().id());
                require(host.hopper() != null && host.hopper().getContainerSize() == variant.slots(), "crafted runtime slots absent " + variant.entry().id());
                require(host.facing() == Direction.DOWN, "inverse UP placement must face DOWN " + variant.entry().id());
                clear(level, target); products++;
            }
            require(products == variants.size() * Math.max(1, alternatives), "product craft accounting");
            com.mojang.logging.LogUtils.getLogger().info("B04_MATERIAL_HOPPER_QUEUE_ACQUISITION products={} actualChestCrafts={} actualCraftingMenu=true actualBlockItem=true negativeCases={} anyWAlternatives={}", products, chests, negatives, alternatives);
            passed(B04MaterialHopperQueueAcquisitionGameTests.class, method);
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
    private static ItemStack component(MaterialHopperVariant variant, String form, int cell, int alternative) {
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
    private static ItemStack craftChest(ServerPlayer actor, BlockPos table, boolean trapped) {
        var menu = open(actor, table);
        for (int slot = 1; slot <= 9; slot++) if (slot != 5) menu.getSlot(slot).set(new ItemStack(Items.OAK_PLANKS));
        ItemStack chest = take(actor, menu, "minecraft:chest", Map.of(), Map.of());
        if (!trapped) return chest;
        menu = open(actor, table); menu.getSlot(1).set(chest); menu.getSlot(2).set(new ItemStack(Items.TRIPWIRE_HOOK));
        return take(actor, menu, "minecraft:trapped_chest", Map.of(), Map.of());
    }
    private static ItemStack craftStorage(ServerPlayer actor, BlockPos table, MaterialHopperVariant variant, List<ItemStack> chests, int alternative, boolean negatives) {
        var menu = open(actor, table); boolean queue = variant.queue(); var id = variant.entry().id().toString();
        recipe(actor, (queue ? "queue_hopper/" : "material_hopper/") + variant.materialId().value().path(),
            queue ? List.of("PCP", "XCX", "wXh") : List.of("PwP", "XCX", " Xh"), queue ? 146 : 145);
        menu.getSlot(5).set(chests.get(0)); if (queue) menu.getSlot(2).set(chests.get(1));
        for (int slot : new int[] {1, 3}) menu.getSlot(slot).set(component(variant, "plate", slot, alternative));
        for (int slot : new int[] {4, 6, 8}) menu.getSlot(slot).set(component(variant, "plate_curved", slot, alternative));
        Map<Integer, ItemStack> tools = Map.of(queue ? 7 : 2, tool("wrench"), 9, tool("hardhammer"));
        tools.forEach((slot, stack) -> menu.getSlot(slot).set(stack.copy()));
        require(menu.getSlot(0).getItem().is(item(id).getItem()), "actual source result absent " + id + " Wmode=" + alternative);
        if (negatives) {
            var chest = menu.getSlot(5).getItem().copy();
            for (var wrong : List.of(new ItemStack(Items.ENDER_CHEST), new ItemStack(Items.BARREL), item("gt6modern:machine/storage_item/0177"))) {
                menu.getSlot(5).set(wrong); require(menu.getSlot(0).getItem().isEmpty(), "arbitrary chest provider accepted " + id);
            }
            menu.getSlot(5).set(chest);
            for (int cell : new int[] {1, 4}) {
                var saved = menu.getSlot(cell).getItem().copy();
                var wrong = MaterialId.gt6Modern(variant.materialId().value().path().equals("lead") ? "gold" : "lead");
                menu.getSlot(cell).set(MaterialFormStacks.create(wrong, cell == 1 ? "plate" : "plate_curved", 1));
                require(menu.getSlot(0).getItem().isEmpty(), "wrong material accepted " + id);
                var bare = new ItemStack(saved.getItem()); menu.getSlot(cell).set(bare);
                require(menu.getSlot(0).getItem().isEmpty(), "form missing material component accepted " + id);
                menu.getSlot(cell).set(component(variant, "stick", cell, alternative));
                require(menu.getSlot(0).getItem().isEmpty(), "wrong form accepted " + id); menu.getSlot(cell).set(saved);
            }
            for (var cell : tools.entrySet()) {
                menu.getSlot(cell.getKey()).set(ItemStack.EMPTY); require(menu.getSlot(0).getItem().isEmpty(), "missing tool accepted " + id);
                menu.getSlot(cell.getKey()).set(tool("saw")); require(menu.getSlot(0).getItem().isEmpty(), "wrong tool accepted " + id);
                var empty = cell.getValue().copy(); var old = ToolItemStateAdapter.read(empty).orElseThrow();
                ToolItemStateAdapter.write(empty, new org.gt6modern.core.machine.tool.ToolItemState(1, old.primaryMaterialId(), old.secondaryMaterialId(), 1, 1, 0, 0, 0, "default"));
                menu.getSlot(cell.getKey()).set(empty); require(menu.getSlot(0).getItem().isEmpty(), "exhausted tool accepted " + id);
                menu.getSlot(cell.getKey()).set(cell.getValue().copy());
            }
        }
        return take(actor, menu, id, tools, Map.of(queue ? 7 : 2, 800L, 9, 400L));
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

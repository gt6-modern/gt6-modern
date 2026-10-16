// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ReinforcedWoodChestGameTests.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Registered input supply is a fixture; every output is actually taken, consumed and placed in survival. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ReinforcedWoodChestAcquisitionGameTests {
    private B04ReinforcedWoodChestAcquisitionGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_reinforced_wood_chest_acquisition")
    public static void allSixtyReinforcedWoodChestRecipesCraftThroughSurvivalMenuAndPlaceWithExactToolRemainders(GameTestHelper helper) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldFloor = level.getBlockState(target.below());
        var actor = player(level, table); int crafts = 0;
        try {
            require(entries().size() == 60, "missing source material outputs");
            for (var entry : entries()) {
                // ANY.W must allow all-normal, all-sintered and independently mixed forms.
                int alternatives = entry.materialId().equals("gt6modern:tungsten") ? 3 : 1;
                for (var chestInput : List.of(Items.CHEST, Items.TRAPPED_CHEST)) {
                    for (int alternative = 0; alternative < alternatives; alternative++) {
                        actor.getInventory().clearContent(); actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        require(click(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu, "actual survival CraftingMenu missing");
                        var menu = (CraftingMenu) actor.containerMenu;
                        String recipeId = "gt6modern:b04/reinforced_wood_chest/" + MaterialId.parse(entry.materialId()).value().path();
                        var holder = level.getRecipeManager().byKey(ResourceLocation.parse(recipeId)).orElseThrow();
                        require(holder.value() instanceof SourceCraftingRecipe, "missing source recipe " + recipeId);
                        var recipe = (SourceCraftingRecipe) holder.value();
                        require(recipe.pattern().equals(List.of("sSw", "RCR", "SSS")) && !recipe.mirrored(), "source shape/mirror drift");
                        Map<Integer, String> forms = Map.of(2, "stick", 4, "ring", 6, "ring", 7, "stick", 8, "stick", 9, "stick");
                        for (var cell : forms.entrySet()) {
                            String material = entry.materialId();
                            if (alternative == 1 || alternative == 2 && cell.getKey() % 2 == 0) material = "gt6modern:tungsten_sintered";
                            menu.getSlot(cell.getKey()).set(MaterialFormStacks.create(MaterialId.parse(material), cell.getValue(), 1));
                        }
                        ItemStack sourceChest = named(chestInput, 1, "consumed chest metadata");
                        sourceChest.set(net.minecraft.core.component.DataComponents.CONTAINER,
                            net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 17))));
                        menu.getSlot(5).set(sourceChest.copy());
                        Map<Integer, ItemStack> tools = new LinkedHashMap<>();
                        tools.put(1, tool("saw")); tools.put(3, tool("wrench"));
                        tools.forEach((slot, tool) -> menu.getSlot(slot).set(tool.copy()));
                        require(menu.getSlot(0).getItem().is(item(entry.id().toString()).getItem()), "native result absent " + recipeId + " ANY.W mode " + alternative);
                        ItemStack original = menu.getSlot(2).getItem().copy();
                        String wrongMaterial = entry.materialId().equals("gt6modern:lead") ? "steel" : "lead";
                        menu.getSlot(2).set(MaterialFormStacks.create(MaterialId.gt6Modern(wrongMaterial), forms.get(2), 1));
                        require(menu.getSlot(0).getItem().isEmpty(), "foreign material accepted " + recipeId); menu.getSlot(2).set(original);
                        for (var cell : tools.entrySet()) {
                            menu.getSlot(cell.getKey()).set(ItemStack.EMPTY);
                            require(menu.getSlot(0).getItem().isEmpty(), "missing tool accepted " + recipeId); menu.getSlot(cell.getKey()).set(cell.getValue().copy());
                        }
                        menu.getSlot(1).set(tools.get(3).copy()); menu.getSlot(3).set(tools.get(1).copy());
                        require(menu.getSlot(0).getItem().isEmpty(), "nonmirrored Chest accepted reversed tools");
                        menu.getSlot(1).set(tools.get(1).copy()); menu.getSlot(3).set(tools.get(3).copy());
    
                        for (var invalidChest : List.of(new ItemStack(Items.BARREL), new ItemStack(Items.ENDER_CHEST),
                                new ItemStack(Items.SHULKER_BOX), item(entry.id().toString()),
                                item("gt6modern:machine/storage_item/0177"))) {
                            menu.getSlot(5).set(invalidChest);
                            require(menu.getSlot(0).getItem().isEmpty(), "unregistered craftingChest alternative accepted " + invalidChest);
                        }
                        menu.getSlot(5).set(sourceChest.copy());
                        for (int materialSlot : new int[] {2, 4, 6, 7, 8, 9}) {
                            var correct = menu.getSlot(materialSlot).getItem().copy();
                            menu.getSlot(materialSlot).set(MaterialFormStacks.create(MaterialId.gt6Modern(wrongMaterial), forms.get(materialSlot), 1));
                            require(menu.getSlot(0).getItem().isEmpty(), "foreign ring/stick accepted in cell " + materialSlot);
                            menu.getSlot(materialSlot).set(correct);
                        }
                        require(menu.getSlot(0).getItem().getCount() == 1, "source output count changed");
                        menu.clicked(0, 0, ClickType.PICKUP, actor);
                        ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
                        require(result.getCount() == 1 && result.is(item(entry.id().toString()).getItem()), "actual result take failed");
                        require(!result.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                            && !result.has(net.minecraft.core.component.DataComponents.CONTAINER), "source chest metadata/inventory copied to output");
                        for (int slot = 1; slot <= 9; slot++) {
                            var remaining = menu.getSlot(slot).getItem();
                            if (tools.containsKey(slot)) {
                                ItemStack expected = tools.get(slot).copy();
                                long wear = slot == 1 ? 100 : 800;
                                ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(expected).orElseThrow().use(wear, true).orElseThrow());
                                require(ItemStack.matches(expected, remaining), "tool remainder/wear/components changed at " + slot + " " + recipeId);
                                menu.getSlot(slot).set(ItemStack.EMPTY);
                            } else require(remaining.isEmpty(), "material not consumed exactly once " + recipeId);
                        }
                        require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == 500 ? 64 : 16), "crafted stack limit wrong");
                        actor.closeContainer();
                        clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                        actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setYRot((crafts % 4) * 90); actor.setXRot(0);
                        actor.setItemInHand(InteractionHand.MAIN_HAND, result);
                        require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted reinforced Chest did not place/consume");
                        require(level.getBlockEntity(target) instanceof MachineBlockEntity, "placed result lacks BE");
                        var host = (MachineBlockEntity) level.getBlockEntity(target);
                        require(host.entry().id().equals(entry.id()), "crafted placement changed material identity");
                        var placed = host.getBlockState();
                        require(host.chest() != null && host.chest().getContainerSize() == 54 && host.chest().isEmpty(), "crafted chest inherited contents");
                        require(placed.getSoundType() == net.minecraft.world.level.block.SoundType.WOOD
                            && placed.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE) && !placed.requiresCorrectToolForDrops(), "crafted axe0/wood contract missing");
                        require(Math.abs(placed.getDestroySpeed(level, target) - Float.parseFloat(entry.hardness())) < .0001F
                            && Math.abs(placed.getBlock().getExplosionResistance() - Float.parseFloat(entry.resistance())) < .0001F, "crafted H/R wrong");
                        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, Direction.UP);
                        int last = 53;
                        ItemStack supplied = new ItemStack(Items.ENCHANTED_BOOK);
                        require(handler != null && handler.getSlots() == last + 1 && handler.insertItem(last, supplied.copy(), false).isEmpty(), "acquired runtime missing final slot");
                        require(ItemStack.matches(supplied, handler.extractItem(last, 64, false)), "acquired runtime extraction changed contents");
                        clear(level, target); crafts++;
                    }
                }
            }
            require(crafts == 124, "60 materials times two legal chest inputs plus four additional ANY.W crafts required");
            com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_ACQUISITION_VERIFIED class={} method={} products=60 crafts={} actualCraftingMenu=true actualBlockItem=true",
                B04ReinforcedWoodChestAcquisitionGameTests.class.getName(), "allSixtyReinforcedWoodChestRecipesCraftThroughSurvivalMenuAndPlaceWithExactToolRemainders", crafts);
            com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestAcquisitionGameTests.class.getName(), "allSixtyReinforcedWoodChestRecipesCraftThroughSurvivalMenuAndPlaceWithExactToolRemainders");
        helper.succeed();
        } finally {
            close(actor); clear(level, target); level.setBlockAndUpdate(target, oldTarget);
            level.setBlockAndUpdate(target.below(), oldFloor); level.setBlockAndUpdate(table, oldTable);
        }
    }

}

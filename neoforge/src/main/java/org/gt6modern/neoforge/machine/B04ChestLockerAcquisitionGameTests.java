// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ChestLockerGameTests.*;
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
public final class B04ChestLockerAcquisitionGameTests {
    private B04ChestLockerAcquisitionGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_chest_locker_acquisition")
    public static void allOneHundredTwentyChestLockerRecipesCraftThroughSurvivalMenuAndPlaceWithExactToolRemainders(GameTestHelper helper) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldFloor = level.getBlockState(target.below());
        var actor = player(level, table); int crafts = 0;
        try {
            for (boolean chest : new boolean[] {true, false}) {
                require(entries(chest).size() == 60, "missing source material outputs");
                for (var entry : entries(chest)) {
                    // ANY.W must allow all-normal, all-sintered and independently mixed forms.
                    int alternatives = entry.materialId().equals("gt6modern:tungsten") ? 3 : 1;
                    for (int alternative = 0; alternative < alternatives; alternative++) {
                        actor.getInventory().clearContent(); actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        require(click(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu, "actual survival CraftingMenu missing");
                        var menu = (CraftingMenu) actor.containerMenu;
                        String recipeId = "gt6modern:b04/" + (chest ? "material_chest/" : "material_locker/") + MaterialId.parse(entry.materialId()).value().path();
                        var holder = level.getRecipeManager().byKey(ResourceLocation.parse(recipeId)).orElseThrow();
                        require(holder.value() instanceof SourceCraftingRecipe, "missing source recipe " + recipeId);
                        var recipe = (SourceCraftingRecipe) holder.value();
                        require(recipe.pattern().equals(chest ? List.of("sPw", "RSR", "PPP") : List.of("SdS", "LCL", "TMT")) && !recipe.mirrored(), "source shape/mirror drift");
                        Map<Integer, String> forms = chest ? Map.of(2, "plate", 4, "ring", 5, "stick", 6, "ring", 7, "plate", 8, "plate", 9, "plate")
                            : Map.of(1, "stick", 3, "stick", 7, "screw", 8, "casing_machine", 9, "screw");
                        for (var cell : forms.entrySet()) {
                            String material = entry.materialId();
                            if (alternative == 1 || alternative == 2 && cell.getKey() % 2 == 0) material = "gt6modern:tungsten_sintered";
                            menu.getSlot(cell.getKey()).set(MaterialFormStacks.create(MaterialId.parse(material), cell.getValue(), 1));
                        }
                        Map<Integer, ItemStack> tools = new LinkedHashMap<>();
                        if (chest) { tools.put(1, tool("saw")); tools.put(3, tool("wrench")); }
                        else {
                            tools.put(2, tool("screwdriver"));
                            menu.getSlot(4).set(new ItemStack(Items.LEATHER)); menu.getSlot(6).set(new ItemStack(Items.LEATHER));
                            menu.getSlot(5).set(item(entry(true, MaterialId.parse(entry.materialId()).value().path()).id().toString()));
                        }
                        tools.forEach((slot, tool) -> menu.getSlot(slot).set(tool.copy()));
                        require(menu.getSlot(0).getItem().is(item(entry.id().toString()).getItem()), "native result absent " + recipeId + " ANY.W mode " + alternative);
                        ItemStack original = menu.getSlot(chest ? 2 : 1).getItem().copy();
                        String wrongMaterial = entry.materialId().equals("gt6modern:lead") ? "steel" : "lead";
                        menu.getSlot(chest ? 2 : 1).set(MaterialFormStacks.create(MaterialId.gt6Modern(wrongMaterial), forms.get(chest ? 2 : 1), 1));
                        require(menu.getSlot(0).getItem().isEmpty(), "foreign material accepted " + recipeId); menu.getSlot(chest ? 2 : 1).set(original);
                        for (var cell : tools.entrySet()) {
                            menu.getSlot(cell.getKey()).set(ItemStack.EMPTY);
                            require(menu.getSlot(0).getItem().isEmpty(), "missing tool accepted " + recipeId); menu.getSlot(cell.getKey()).set(cell.getValue().copy());
                        }
                        if (chest) {
                            menu.getSlot(1).set(tools.get(3).copy()); menu.getSlot(3).set(tools.get(1).copy());
                            require(menu.getSlot(0).getItem().isEmpty(), "nonmirrored Chest accepted reversed tools");
                            menu.getSlot(1).set(tools.get(1).copy()); menu.getSlot(3).set(tools.get(3).copy());
                        } else {
                            var canonicalChest = menu.getSlot(5).getItem().copy();
                            menu.getSlot(5).set(item(entry(true, wrongMaterial).id().toString()));
                            require(menu.getSlot(0).getItem().isEmpty(), "Locker consumed a foreign-material Chest");
                            menu.getSlot(5).set(new ItemStack(Items.CHEST));
                            require(menu.getSlot(0).getItem().isEmpty(), "Locker accepted arbitrary chest tag");
                            menu.getSlot(5).set(canonicalChest);
                            for (int leatherSlot : new int[] {4, 6}) {
                                menu.getSlot(leatherSlot).set(new ItemStack(Items.RABBIT_HIDE));
                                require(menu.getSlot(0).getItem().isEmpty(), "unsupported leather-like input accepted");
                                menu.getSlot(leatherSlot).set(new ItemStack(Items.LEATHER));
                            }
                        }
                        require(menu.getSlot(0).getItem().getCount() == 1, "source output count changed");
                        menu.clicked(0, 0, ClickType.PICKUP, actor);
                        ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
                        require(result.getCount() == 1 && result.is(item(entry.id().toString()).getItem()), "actual result take failed");
                        for (int slot = 1; slot <= 9; slot++) {
                            var remaining = menu.getSlot(slot).getItem();
                            if (tools.containsKey(slot)) {
                                ItemStack expected = tools.get(slot).copy();
                                long wear = chest ? (slot == 1 ? 100 : 800) : 400;
                                ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(expected).orElseThrow().use(wear, true).orElseThrow());
                                require(ItemStack.matches(expected, remaining), "tool remainder/wear/components changed at " + slot + " " + recipeId);
                                menu.getSlot(slot).set(ItemStack.EMPTY);
                            } else require(remaining.isEmpty(), "material not consumed exactly once " + recipeId);
                        }
                        actor.closeContainer();
                        clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                        actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setYRot((crafts % 4) * 90); actor.setXRot(chest ? 0 : crafts % 6 == 4 ? 90 : crafts % 6 == 5 ? -90 : 0);
                        actor.setItemInHand(InteractionHand.MAIN_HAND, result);
                        require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted material furniture did not place/consume");
                        require(level.getBlockEntity(target) instanceof MachineBlockEntity, "placed result lacks BE");
                        var host = (MachineBlockEntity) level.getBlockEntity(target);
                        require(host.entry().id().equals(entry.id()), "crafted placement changed material identity");
                        if (!chest && Math.abs(actor.getXRot()) == 90) require(host.facing() == (actor.getXRot() > 0 ? Direction.UP : Direction.DOWN), "actual vertical Locker BlockItem placement failed");
                        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, Direction.UP);
                        int last = chest ? 53 : 3;
                        ItemStack supplied = new ItemStack(chest ? Items.ENCHANTED_BOOK : Items.DIAMOND_HELMET);
                        require(handler != null && handler.getSlots() == last + 1 && handler.insertItem(last, supplied.copy(), false).isEmpty(), "acquired runtime missing final slot");
                        require(ItemStack.matches(supplied, handler.extractItem(last, 64, false)), "acquired runtime extraction changed contents");
                        clear(level, target); crafts++;
                    }
                }
            }
            require(crafts == 124, "all120 materials plus four additional ANY.W crafts required");
            com.mojang.logging.LogUtils.getLogger().info("B04_CHEST_LOCKER_ACQUISITION_VERIFIED class={} method={} products=120 crafts={} actualCraftingMenu=true actualBlockItem=true",
                B04ChestLockerAcquisitionGameTests.class.getName(), "allOneHundredTwentyChestLockerRecipesCraftThroughSurvivalMenuAndPlaceWithExactToolRemainders", crafts);
            helper.succeed();
        } finally {
            close(actor); clear(level, target); level.setBlockAndUpdate(target, oldTarget);
            level.setBlockAndUpdate(target.below(), oldFloor); level.setBlockAndUpdate(table, oldTable);
        }
    }

}

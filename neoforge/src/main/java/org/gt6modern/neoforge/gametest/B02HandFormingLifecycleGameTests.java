// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B02HandFormingSurvivalGameTests.*;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HandFormingLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void freshAnvilBreakReacquireAndInventoryRestoreConserveContents(GameTestHelper helper) {
        var chain = new Chain(helper);
        chain.acquire(7, 2); chain.stoneHammer(); chain.placeAnvil();
        chain.insert(chain.take(Items.IRON_INGOT, 1), .25);
        chain.insert(chain.take(Items.IRON_INGOT, 1), .75);
        var before = chain.anvilSave();
        check(before.getLong("durability") == 10000, "unused crafted anvil was already damaged");
        chain.player.setItemInHand(InteractionHand.MAIN_HAND, chain.take(Items.STONE_PICKAXE, 1));
        check(chain.player.gameMode.destroyBlock(chain.anvilPos), "manual break of fresh crafted anvil failed");
        chain.stowHand(); chain.collect(chain.anvilPos);
        check(chain.count(item(ANVIL)) == 1 && chain.count(Items.IRON_INGOT) == 2,
            "ordinary loot must return one fresh anvil and both physical input stacks");
        chain.inventoryRoundTrip();
        chain.placeAnvil();
        check(chain.anvils == 1 && chain.count(Items.STONE) == 0, "reacquired fresh anvil was replaced by a newly seeded one");
        chain.insert(chain.take(Items.IRON_INGOT, 1), .25);
        chain.insert(chain.take(Items.IRON_INGOT, 1), .75);
        check(before.equals(chain.anvilSave()), "fresh re-placement did not preserve contents and initial durability");
        long damage = chain.damage("hardhammer");
        chain.player.setItemInHand(InteractionHand.MAIN_HAND, chain.take(item("gt6modern:standalone_tool_hardhammer"), 1));
        var toolBefore = chain.player.getMainHandItem().copy();
        chain.use(chain.anvilPos, Direction.DOWN, .5);
        check(before.equals(chain.anvilSave()) && ItemStack.matches(toolBefore, chain.player.getMainHandItem()),
            "invalid bottom-face operation changed inventory or durability");
        chain.player.setGameMode(GameType.SPECTATOR);
        chain.use(chain.anvilPos, Direction.UP, .5);
        check(before.equals(chain.anvilSave()) && ItemStack.matches(toolBefore, chain.player.getMainHandItem()),
            "permission-denied anvil operation changed inventory or durability");
        chain.player.setGameMode(GameType.SURVIVAL); chain.stowHand();
        check(chain.damage("hardhammer") == damage, "rejected operations charged hammer wear");
        chain.strike("ingot_double", Direction.UP, .5, 0);
        check(chain.count(Items.IRON_INGOT) == 0 && chain.operations == 1 && chain.count(item(ANVIL)) == 0,
            "restored input did not complete exactly once or exhausted anvil was revived");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void invalidMaterialSlotPermissionAndBrokenToolCannotPayOrCraft(GameTestHelper helper) {
        var chain = new Chain(helper);
        chain.acquire(7, 0); chain.stoneHammer();
        for (int variant = 0; variant < 5; variant++) {
            var grid = anvilGrid(chain);
            if (variant == 0) {
                chain.give(grid.set(0, chain.take(Items.OAK_PLANKS, 1)));
            } else if (variant == 1) {
                grid.set(5, grid.set(3, ItemStack.EMPTY));
            } else if (variant == 2) {
                grid.set(5, chain.take(Items.OAK_PLANKS, 1));
            }
            var validTool = grid.get(3).copy();
            if (variant == 4) {
                // A deliberately invalid persisted state on a real manufactured tool, only for rejection.
                // No successful survival operation uses changed durability.
                var state = ToolItemStateAdapter.read(grid.get(3)).orElseThrow();
                ToolItemStateAdapter.write(grid.get(3), state.use(state.maximumDurability(), true).orElseThrow());
            }
            chain.menu = B02CraftingResultSelectionGameTests.open(helper, chain.player, chain.table);
            for (int slot = 0; slot < 9; slot++) chain.table.inventory().setStackInSlot(21 + slot, grid.get(slot));
            chain.menu.broadcastChanges();
            var before = chain.table.saveWithoutMetadata(helper.getLevel().registryAccess());
            var inventory = chain.player.getInventory().save(new net.minecraft.nbt.ListTag());
            if (variant == 3) chain.player.setGameMode(GameType.SPECTATOR);
            // Use the current, valid revision. A stale-request rejection is not evidence of these guards.
            int request = chain.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            check(!chain.menu.clickMenuButton(chain.player, request), "invalid request produced a source output: " + variant);
            check(chain.menu.getCarried().isEmpty() && before.equals(chain.table.saveWithoutMetadata(helper.getLevel().registryAccess()))
                && inventory.equals(chain.player.getInventory().save(new net.minecraft.nbt.ListTag())),
                "rejected request changed payment inventory: " + variant);
            chain.player.setGameMode(GameType.SURVIVAL);
            if (variant == 4) chain.table.inventory().setStackInSlot(24, validTool);
            for (int slot = 21; slot < 30; slot++) chain.give(chain.table.inventory().extractItem(slot, 64, false));
        }
        chain.newAnvil();
        check(chain.count(item(ANVIL)) == 1 && chain.damage("hardhammer") == 400 && chain.count(Items.STONE) == 0,
            "valid request after rejection must consume seven Stone and exactly400 tool wear");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void fourthPaidAnvilCraftBreaksActualStoneHammerIntoSourceScrap(GameTestHelper helper) {
        var chain = new Chain(helper);
        chain.acquire(28, 0); chain.stoneHammer();
        for (int use = 1; use <= 4; use++) {
            chain.newAnvil();
            check(chain.count(item(ANVIL)) == use, "each paid final-use craft must return exactly one anvil");
            if (use < 4) check(chain.damage("hardhammer") == use * 400, "real hammer wear sequence changed");
        }
        int scrap = chain.materialCount("scrap_gt", "stone");
        check(chain.count(item("gt6modern:standalone_tool_hardhammer")) == 0 && scrap >= 1 && scrap <= 25,
            "exact1600 final hammer use must leave only source1..25 Stone scrap, never a duplicate tool");
        check(chain.count(Items.STONE) == 0 && chain.count(Items.IRON_INGOT) == 0 && chain.anvils == 4,
            "four anvils must consume28 natural Stone without an Iron gate");
        chain.inventoryRoundTrip();
        check(chain.materialCount("scrap_gt", "stone") == scrap && chain.count(item(ANVIL)) == 4,
            "final-use output/remainder changed across actual inventory save/load");
        helper.succeed();
    }

    private static List<ItemStack> anvilGrid(Chain chain) {
        var grid = grid();
        for (int slot : new int[]{0, 1, 2, 4, 6, 7, 8}) grid.set(slot, chain.take(Items.STONE, 1));
        grid.set(3, chain.take(item("gt6modern:standalone_tool_hardhammer"), 1));
        return grid;
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real server menu and packet input for the standalone animated loot chest. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04LootChestVisualGameTests {
    private B04LootChestVisualGameTests() { }

    @GameTest(template = B04ChestLockerGameTests.TEMPLATE, timeoutTicks = 100, batch = "b04_loot_chest_visual")
    public static void standaloneLootMenusSyncAndScheduledRecheckClosesInterruptedViewers(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/32745")).get();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        B04ChestLockerGameTests.require(host != null && CatalogChestRuntime.isLootChest(host.entry())
            && !host.isMaterialChest() && MaterialChestLockerVariant.all().size() == 180, "loot identity joined material family");
        host.chest().setItem(0, new ItemStack(Items.DIAMOND, 7));
        var first = B04ChestLockerGameTests.player(level, pos);
        var second = B04ChestLockerGameTests.player(level, pos);
        var cleaned = new java.util.concurrent.atomic.AtomicBoolean();
        Runnable cleanup = () -> {
            if (cleaned.compareAndSet(false, true)) {
                B04ChestLockerGameTests.close(first); B04ChestLockerGameTests.close(second);
                B04ChestLockerGameTests.clear(level, pos);
            }
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.addNewPlayer(first); level.addNewPlayer(second);
        helper.startSequence().thenExecute(() -> {
            B04ChestLockerGameTests.require(B04ChestLockerGameTests.click(first, pos, Direction.NORTH).consumesAction()
                && first.containerMenu instanceof ChestMenu && host.materialChestOpenerCount() == 1, "first real loot menu did not open lid");
            B04ChestLockerGameTests.click(second, pos, Direction.NORTH);
            B04ChestLockerGameTests.require(second.containerMenu instanceof ChestMenu && host.materialChestOpenerCount() == 2, "second viewer missing");
            first.closeContainer();
            var packet = host.getUpdateTag(level.registryAccess());
            B04ChestLockerGameTests.require(host.materialChestOpenerCount() == 1
                && packet.getInt("gt6modern_chest_openers") == 1 && !packet.contains("catalog_chest")
                && !packet.getCompound("gt6modern_machine").contains("catalog_chest"), "compact opener packet leaked contents or lost viewer");
            second.setPos(Vec3.atCenterOf(pos).add(20, 0, 0));
        }).thenIdle(8).thenExecute(() -> {
            B04ChestLockerGameTests.require(host.materialChestOpenerCount() == 0, "scheduled loot recheck retained distant viewer");
            second.closeContainer(); first.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
            B04ChestLockerGameTests.click(first, pos, Direction.NORTH);
            B04ChestLockerGameTests.require(host.materialChestOpenerCount() == 1, "loot reopen failed");
            first.containerMenu = first.inventoryMenu;
        }).thenIdle(8).thenExecute(() -> {
            B04ChestLockerGameTests.require(host.materialChestOpenerCount() == 0
                && host.getUpdateTag(level.registryAccess()).getInt("gt6modern_chest_openers") == 0,
                "interrupted loot viewer kept lid open");
            B04ChestLockerGameTests.require(host.chest().getItem(0).getCount() == 7, "visual lifecycle changed stored items");
        }).thenSucceed();
    }
}

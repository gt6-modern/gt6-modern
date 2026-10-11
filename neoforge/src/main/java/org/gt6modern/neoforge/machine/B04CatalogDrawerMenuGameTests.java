// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogDrawerMenuGameTests {

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 200)
    public void frontQuadrantsAndSharedMenu(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/storage_item/4000185"))
                .get();
        BlockPos rel = new BlockPos(1, 2, 1);
        BlockPos abs = helper.absolutePos(rel);
        helper.setBlock(rel, block.defaultBlockState());
        helper.setBlock(rel.above(), Blocks.STONE.defaultBlockState());

        MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(abs);
        require(host != null, "host MachineBlockEntity missing at " + abs);

        for (int q = 0; q < 4; q++) {
            host.drawer().setItem(q * 36, new ItemStack(Items.DIAMOND, q + 1));
        }

        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        a.setGameMode(GameType.SURVIVAL);
        a.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        ServerPlayer b = helper.makeMockServerPlayerInLevel();
        b.setGameMode(GameType.SURVIVAL);
        b.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);

        try {
            for (int q = 0; q < 4; q++) {
                double x = (q & 1) == 0 ? 0.75 : 0.25;
                double y = (q & 2) == 0 ? 0.75 : 0.25;
                level.getBlockState(abs).useWithoutItem(level, a, new BlockHitResult(
                        new Vec3(abs.getX() + x, abs.getY() + y, abs.getZ()),
                        Direction.NORTH, abs, false));
                require(a.containerMenu instanceof ChestMenu, "q" + q + " expected ChestMenu");
                ChestMenu menu = (ChestMenu) a.containerMenu;
                require(menu.getRowCount() == 4, "q" + q + " expected 4 rows");
                require(menu.slots.size() == 72, "q" + q + " expected 72 slots");
                require(menu.getSlot(0).getItem().getCount() == q + 1,
                        "q" + q + " slot0 count " + menu.getSlot(0).getItem().getCount());
                a.closeContainer();
            }

            level.getBlockState(abs).useWithoutItem(level, a, new BlockHitResult(
                    new Vec3(abs.getX() + 0.75, abs.getY() + 0.75, abs.getZ() + 1.0),
                    Direction.SOUTH, abs, false));
            require(a.containerMenu == a.inventoryMenu, "wrong-face SOUTH opened a menu");

            for (ServerPlayer p : new ServerPlayer[]{a, b}) {
                level.getBlockState(abs).useWithoutItem(level, p, new BlockHitResult(
                        new Vec3(abs.getX() + 0.75, abs.getY() + 0.75, abs.getZ()),
                        Direction.NORTH, abs, false));
            }
            require(a.containerMenu instanceof ChestMenu, "a shared open failed");
            require(b.containerMenu instanceof ChestMenu, "b shared open failed");
            ChestMenu aMenu = (ChestMenu) a.containerMenu;
            ChestMenu bMenu = (ChestMenu) b.containerMenu;

            ItemStack movedA = aMenu.quickMoveStack(a, 0);
            require(movedA.getCount() == 1, "quickMoveStack(A) moved wrong count");
            require(host.drawer().getItem(0).isEmpty(), "drawer slot0 not emptied");
            require(bMenu.getSlot(0).getItem().isEmpty(), "bMenu slot0 not empty");

            int diamonds = 0;
            for (int i = 0; i < a.getInventory().getContainerSize(); i++) {
                ItemStack s = a.getInventory().getItem(i);
                if (s.is(Items.DIAMOND)) {
                    diamonds += s.getCount();
                }
            }
            require(diamonds == 1, "a inventory diamonds " + diamonds);

            a.closeContainer();
            b.closeContainer();
        } finally {
            level.getServer().getPlayerList().remove(a);
            level.getServer().getPlayerList().remove(b);
        }

        helper.succeed();
    }
}

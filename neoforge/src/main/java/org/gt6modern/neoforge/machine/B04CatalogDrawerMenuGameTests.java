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

    private static BlockHitResult quadrantHit(BlockPos pos, Direction facing, int quadrant) {
        double column = (quadrant & 1) == 0 ? 0.25 : 0.75;
        double row = (quadrant & 2) == 0 ? 0.25 : 0.75;
        Vec3 local = switch (facing) {
            case DOWN -> new Vec3(column, 0, 1 - row);
            case UP -> new Vec3(column, 1, row);
            case NORTH -> new Vec3(1 - column, 1 - row, 0);
            case SOUTH -> new Vec3(column, 1 - row, 1);
            case WEST -> new Vec3(0, 1 - row, column);
            case EAST -> new Vec3(1, 1 - row, 1 - column);
        };
        return new BlockHitResult(local.add(pos.getX(), pos.getY(), pos.getZ()), facing, pos, false);
    }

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
        helper.setBlock(rel, block.defaultBlockState().setValue(CatalogDrawerBlock.FACING, Direction.NORTH));
        helper.setBlock(rel.above(), Blocks.STONE.defaultBlockState());

        MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(abs);
        require(host != null, "host MachineBlockEntity missing at " + abs);

        for (int q = 0; q < 4; q++) {
            host.drawer().setItem(q * 36, new ItemStack(Items.DIAMOND, q + 1));
        }

        ServerPlayer a = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        a.setGameMode(GameType.SURVIVAL);
        a.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        ServerPlayer b = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        b.setGameMode(GameType.SURVIVAL);
        b.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);

        try {
            for (Direction facing : Direction.values()) {
                level.setBlock(abs, block.defaultBlockState().setValue(CatalogDrawerBlock.FACING, facing), 3);
                require(level.getBlockEntity(abs) == host, "rotation replaced inventory host " + facing);
                for (int q = 0; q < 4; q++) {
                    level.getBlockState(abs).useWithoutItem(level, a, quadrantHit(abs, facing, q));
                    String context = facing + "/q" + q;
                    require(a.containerMenu instanceof ChestMenu, context + " expected ChestMenu");
                    ChestMenu menu = (ChestMenu) a.containerMenu;
                    require(menu.getRowCount() == 4, context + " expected 4 rows");
                    require(menu.slots.size() == 72, context + " expected 72 slots");
                    require(menu.getSlot(0).getItem().getCount() == q + 1,
                            context + " slot0 count " + menu.getSlot(0).getItem().getCount());
                    a.closeContainer();
                }
                Vec3 center = Vec3.atCenterOf(abs).add(
                        facing.getStepX() * 0.5, facing.getStepY() * 0.5, facing.getStepZ() * 0.5);
                level.getBlockState(abs).useWithoutItem(level, a, new BlockHitResult(center, facing, abs, false));
                require(a.containerMenu instanceof ChestMenu, facing + " center expected ChestMenu");
                require(a.containerMenu.getSlot(0).getItem().getCount() == 1,
                        facing + " exact half boundary selected another quadrant");
                a.closeContainer();
                level.getBlockState(abs).useWithoutItem(level, a, quadrantHit(abs, facing.getOpposite(), 0));
                require(a.containerMenu == a.inventoryMenu, facing + " back opened a menu");
            }
            level.setBlock(abs, block.defaultBlockState().setValue(CatalogDrawerBlock.FACING, Direction.NORTH), 3);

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

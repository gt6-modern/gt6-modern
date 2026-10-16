// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogDrawerBoundaryGameTests {

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 200)
    public void dynamicSidesAndSingleRemovalDrop(GameTestHelper helper) {
        var rel = new net.minecraft.core.BlockPos(1, 2, 1);
        var abs = helper.absolutePos(rel);
        helper.setBlock(rel, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/storage_item/4000185")).defaultBlockState()
                .setValue(CatalogDrawerBlock.FACING, Direction.NORTH));

        var level = helper.getLevel();
        var host = (MachineBlockEntity) level.getBlockEntity(abs);
        require(host != null, "host be");

        for (Direction side : Direction.values()) {
            IItemHandler cap = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, side);
            require(cap != null, "cap " + side);
            require(cap.getSlots() == 144, "initial slots " + side);
        }
        IItemHandler nullSide = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, null);
        require(nullSide != null && nullSide.getSlots() == 144, "null side slots");

        IItemHandler cachedDown = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.DOWN);
        require(cachedDown != null, "cached down");

        host.drawer().setSidedAccess(true);

        require(cachedDown.getSlots() == 72, "DOWN 72");
        IItemHandler up = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.UP);
        require(up != null && up.getSlots() == 72, "UP 72");
        IItemHandler north = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.NORTH);
        require(north != null && north.getSlots() == 144, "NORTH 144");
        IItemHandler south = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.SOUTH);
        require(south != null && south.getSlots() == 144, "SOUTH 144");
        IItemHandler west = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.WEST);
        require(west != null && west.getSlots() == 72, "WEST 72");
        IItemHandler east = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.EAST);
        require(east != null && east.getSlots() == 72, "EAST 72");

        ItemStack incoming = new ItemStack(Items.DIAMOND, 5);
        incoming.set(DataComponents.CUSTOM_NAME, Component.literal("drawer-boundary"));
        ItemStack simulated = cachedDown.insertItem(0, incoming, true);
        require(simulated.isEmpty(), "simulate empty");
        require(host.drawer().getItem(72).isEmpty(), "simulate no global");
        require(incoming.getCount() == 5, "simulate no mutate");

        ItemStack executed = cachedDown.insertItem(0, incoming, false);
        require(executed.isEmpty(), "execute empty");
        require(incoming.getCount() == 5, "execute no mutate");
        ItemStack global72 = host.drawer().getItem(72);
        require(global72.getCount() == 5, "global72 count");
        require(ItemStack.isSameItemSameComponents(global72, incoming), "global72 components");

        ItemStack namedIron = new ItemStack(Items.IRON_INGOT, 3);
        namedIron.set(DataComponents.CUSTOM_NAME, Component.literal("drawer-boundary-iron"));
        IItemHandler topCap = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.UP);
        require(topCap != null, "top cap");
        ItemStack topRemainder = topCap.insertItem(0, namedIron, false);
        require(topRemainder.isEmpty(), "top remainder empty");
        ItemStack global0 = host.drawer().getItem(0);
        require(global0.getCount() == 3, "global0 count");
        require(ItemStack.isSameItemSameComponents(global0, namedIron), "global0 components");

        int analog = level.getBlockState(abs).getAnalogOutputSignal(level, abs);
        require(analog > 0, "analog output");

        level.removeBlock(abs, false);

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1));
        int namedCount = 0;
        int ironCount = 0;
        for (ItemEntity entity : drops) {
            ItemStack stack = entity.getItem();
            Component name = stack.get(DataComponents.CUSTOM_NAME);
            if (Component.literal("drawer-boundary").equals(name)) {
                namedCount += stack.getCount();
            } else if (Component.literal("drawer-boundary-iron").equals(name)) {
                ironCount += stack.getCount();
            }
        }
        require(namedCount == 5, "named drop count");
        require(ironCount == 3, "iron drop count");
        require(namedCount + ironCount == 8, "total drop conservation");

        require(host.drawer().isEmpty(), "drawer empty after removal");
        require(host.drawer().takeContentsForRemoval().isEmpty(), "takeContentsForRemoval empty");

        require(cachedDown.extractItem(0, 1, false).isEmpty(), "stale extract empty");
        require(cachedDown.insertItem(0, incoming, false).getCount() == 5, "stale insert returns 5");

        helper.succeed();
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogLockerSwapGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 200)
    public static void realArmorSlotAndTwoPlayerSwap(GameTestHelper helper) {
        Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/7300183")).get();
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel, block.defaultBlockState().setValue(CatalogLockerBlock.FACING, Direction.NORTH));
        BlockPos abs = helper.absolutePos(rel);
        var level = helper.getLevel();
        MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(abs);
        require(host != null, "host");
        require(host.locker() != null && host.locker().getContainerSize() == 4, "locker runtime");
        IItemHandler cap = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, null);
        require(cap != null, "cap");
        ItemStack wrong = cap.insertItem(3, new ItemStack(Items.DIAMOND_BOOTS), false);
        require(wrong.getCount() == 1, "wrong-slot rejected");
        require(cap.getStackInSlot(3).isEmpty(), "slot3 empty");
        ItemStack stored = new ItemStack(Items.DIAMOND_BOOTS);
        stored.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("stored-boots"));
        require(cap.insertItem(0, stored, false).isEmpty(), "s0");
        require(cap.insertItem(1, new ItemStack(Items.DIAMOND_LEGGINGS), false).isEmpty(), "s1");
        require(cap.insertItem(2, new ItemStack(Items.DIAMOND_CHESTPLATE), false).isEmpty(), "s2");
        require(cap.insertItem(3, new ItemStack(Items.DIAMOND_HELMET), false).isEmpty(), "s3");
        ServerPlayer a = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        ServerPlayer b = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        try {
            a.setGameMode(GameType.SURVIVAL);
            b.setGameMode(GameType.SURVIVAL);
            a.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 2.5);
            b.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 2.5);
            EquipmentSlot[] order = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            net.minecraft.world.item.Item[] iron = {Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.IRON_CHESTPLATE, Items.IRON_HELMET};
            net.minecraft.world.item.Item[] gold = {Items.GOLDEN_BOOTS, Items.GOLDEN_LEGGINGS, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_HELMET};
            for (int i = 0; i < 4; i++) {
                a.setItemSlot(order[i], new ItemStack(iron[i]));
                b.setItemSlot(order[i], new ItemStack(gold[i]));
            }
            BlockState state = level.getBlockState(abs);
            state.useWithoutItem(level, a, new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false));
            require(cap.getStackInSlot(0).getCount() == 1 && cap.getStackInSlot(0).is(Items.DIAMOND_BOOTS), "diamond stored kept after wrong face");
            require(a.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS), "iron a boots kept after wrong face");
            state.useWithoutItem(level, a, new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
            for (int i = 0; i < 4; i++) {
                require(a.getItemBySlot(order[i]).is(diamondItem(i)), "a diamond " + i);
                require(cap.getStackInSlot(i).is(iron[i]), "host iron " + i);
            }
            require(net.minecraft.network.chat.Component.literal("stored-boots").equals(
                    a.getItemBySlot(EquipmentSlot.FEET).get(net.minecraft.core.component.DataComponents.CUSTOM_NAME)),
                    "named stored boots on a");
            state.useWithoutItem(level, b, new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
            for (int i = 0; i < 4; i++) {
                require(b.getItemBySlot(order[i]).is(iron[i]), "b iron " + i);
                require(cap.getStackInSlot(i).is(gold[i]), "host gold " + i);
                require(a.getItemBySlot(order[i]).is(diamondItem(i)), "a still diamond " + i);
            }
            int total = 0;
            for (EquipmentSlot s : order) {
                total += a.getItemBySlot(s).getCount();
                total += b.getItemBySlot(s).getCount();
            }
            for (int i = 0; i < 4; i++) total += cap.getStackInSlot(i).getCount();
            require(total == 12, "12 items conserved");
        } finally {
            level.getServer().getPlayerList().remove(a);
            level.getServer().getPlayerList().remove(b);
        }
        helper.succeed();
    }

    private static net.minecraft.world.item.Item diamondItem(int i) {
        return switch (i) {
            case 0 -> Items.DIAMOND_BOOTS;
            case 1 -> Items.DIAMOND_LEGGINGS;
            case 2 -> Items.DIAMOND_CHESTPLATE;
            default -> Items.DIAMOND_HELMET;
        };
    }

    private static void require(boolean cond, String msg) {
        if (!cond) throw new GameTestAssertException(msg);
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Supplied canonical ingredients through a survival menu to real placed signal consumers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04UniversalExtenderCraftingGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_extender_signals")
    public void exactSourceCraftingMenuConsumesNineInputsAndPlacesBothUniversalRelays(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "universal-craft"));
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.getAbilities().mayBuild = true;
        BlockPos table = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        List<BlockPos> owned = new ArrayList<>();
        try {
            for (BlockPos p : List.of(table, pos, pos.below(), pos.east()))
                require(level.getBlockState(p).isAir(), "fixture collision " + p);
            level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState()); owned.add(table);
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState()); owned.add(pos.below());
            for (boolean bridge : new boolean[] {false, true}) {
                String name = bridge ? "universal_bridge" : "universal_extender";
                String pattern = bridge ? "SYRXMXCYG" : "XRYCMGYSX";
                int id = bridge ? 30755 : 30255;
                var holder = level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/" + name)).orElseThrow();
                require(holder.value() instanceof SourceCraftingRecipe, "official generated source recipe missing");
                player.setPos(Vec3.atCenterOf(table).add(0, 0, -1));
                var menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(level, table));
                player.containerMenu = menu;
                for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ingredient(pattern.charAt(slot)));
                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack output = menu.getCarried().copy();
                require(output.getCount() == 1 && BuiltInRegistries.ITEM.getKey(output.getItem()).toString()
                    .equals("gt6modern:machine/placeable/" + id), "survival menu produced wrong result");
                for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "unconsumed source input " + slot);
                menu.setCarried(ItemStack.EMPTY);
                player.closeContainer();
                player.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
                player.setItemInHand(InteractionHand.MAIN_HAND, output);
                var context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false));
                require(output.useOn(context).consumesAction(), "crafted block placement failed");
                owned.add(pos);
                require(player.getMainHandItem().isEmpty(), "survival placement did not consume crafted block");
                require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "crafted block lacks real runtime");
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                host.extender().setFront(Direction.EAST);
                level.setBlockAndUpdate(pos.east(), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 6));
                if (!owned.contains(pos.east())) owned.add(pos.east());
                host.extender().tickSignals();
                require(host.extender().comparatorOn(Direction.WEST) == 6, "crafted placed runtime does not consume analog source");
                level.removeBlock(pos.east(), false); level.removeBlock(pos, false);
            }
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.closeContainer(); player.getInventory().clearContent();
            for (int i = owned.size() - 1; i >= 0; i--) level.removeBlock(owned.get(i), false);
            player.discard();
        }
        helper.succeed();
    }

    private static ItemStack ingredient(char symbol) {
        return switch (symbol) {
            case 'X' -> item("gt6modern:transport/fluid_pipe/26162");
            case 'Y' -> item("gt6modern:transport/item_pipe/25202");
            case 'C' -> item("gt6modern:standalone_multi_item_technological_30303");
            default -> MaterialFormStacks.create(MaterialId.gt6Modern("stainless_steel"), switch (symbol) {
                case 'M' -> "casing_machine_quadruple"; case 'S' -> "spring";
                case 'G' -> "gear_gt"; case 'R' -> "rotor";
                default -> throw new IllegalArgumentException("Unknown source ingredient");
            }, 1);
        };
    }
    private static ItemStack item(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        require(item != Items.AIR, "unregistered source ingredient " + id); return new ItemStack(item);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

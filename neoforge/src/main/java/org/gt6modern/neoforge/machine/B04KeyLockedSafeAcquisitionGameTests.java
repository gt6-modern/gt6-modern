// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04KeyLockedSafeGameTests.*;
import net.minecraft.core.BlockPos;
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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Supplies registered component forms; every result is taken from a real survival CraftingMenu. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04KeyLockedSafeAcquisitionGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_key_locked_safe_acquisition")
    public static void sixtyMaterialRecipesCraftPlaceBindAndOpenWithoutOwner(GameTestHelper helper) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var target = table.east(2);
        var oldTable = level.getBlockState(table); var oldTarget = level.getBlockState(target); var oldBelow = level.getBlockState(target.below());
        var actor = player(level, table);
        try {
            require(entries().size() == 60, "all60 source calls required"); int index = 0;
            for (var entry : entries()) {
                actor.setShiftKeyDown(false); actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(click(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu, "native crafting menu missing");
                var menu = (CraftingMenu) actor.containerMenu;
                String material = entry.materialId();
                var holder = level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/key_locked_safe/" + MaterialId.parse(material).value().path())).orElseThrow();
                require(holder.value() instanceof SourceCraftingRecipe, "missing source recipe " + material);
                var recipe = (SourceCraftingRecipe) holder.value();
                require(recipe.pattern().equals(java.util.List.of("PGP", "OGS", "PGP")) && !recipe.mirrored(), "source pattern drift");
                String[] forms = {"plate_quintuple", "gear_gt_small", "plate_quintuple", "gear_gt", "gear_gt_small", "stick", "plate_quintuple", "gear_gt_small", "plate_quintuple"};
                for (int slot = 1; slot <= 9; slot++) menu.getSlot(slot).set(MaterialFormStacks.create(MaterialId.parse(material), forms[slot - 1], 1));
                require(menu.getSlot(0).getItem().is(item(entry.id().toString()).getItem()), "actual recipe output absent " + material);
                ItemStack saved = menu.getSlot(6).getItem().copy(); menu.getSlot(6).set(new ItemStack(Items.STICK));
                require(menu.getSlot(0).getItem().isEmpty(), "vanilla stick substituted for material stick"); menu.getSlot(6).set(saved);
                if (entry.legacyId() == 3026) {
                    for (int slot = 1; slot <= 9; slot++) menu.getSlot(slot).set(MaterialFormStacks.create(MaterialId.gt6Modern(slot % 2 == 0 ? "tungsten_sintered" : "tungsten"), forms[slot - 1], 1));
                    require(menu.getSlot(0).getItem().is(item(entry.id().toString()).getItem()), "source ANY.W rejected sintered member");
                }
                menu.clicked(0, 0, ClickType.PICKUP, actor);
                ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
                require(result.getCount() == 1 && result.is(item(entry.id().toString()).getItem()), "craft did not produce exactly one safe");
                for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "component consumed incorrectly");
                actor.closeContainer();
                clear(level, target); level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2));
                actor.setYRot((index % 4) * 90); actor.setXRot(index % 6 == 0 ? 80 : index % 6 == 1 ? -80 : 0);
                boolean sneaking = index % 2 == 0; actor.setShiftKeyDown(sneaking);
                actor.setItemInHand(InteractionHand.MAIN_HAND, result);
                require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "acquired safe placement failed");
                var host = (MachineBlockEntity) level.getBlockEntity(target);
                require(host != null && host.entry().id().equals(entry.id()), "placement lost material identity");
                require(host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened(), "placement must be unbound and closed even when sneaking");
                Direction front = host.getBlockState().getValue(KeyLockedSafeBlock.FACING);
                if (index % 6 == 0) require(front == Direction.UP, "looking down must place up front");
                if (index % 6 == 1) require(front == Direction.DOWN, "looking up must place down front");
                actor.setShiftKeyDown(false);
                unlock(actor, target, front.getOpposite(), 1401L);
                require(click(actor, target, front).consumesAction() && actor.containerMenu instanceof MechanicalSafeMenu, "acquired safe has no usable menu");
                require(host.keyLockedSafe().keyId() == 1401L && host.keyLockedSafe().opened(), "first key failed to bind");
                actor.containerMenu.setCarried(new ItemStack(Items.DIAMOND, 2));
                actor.containerMenu.clicked(14, 0, ClickType.PICKUP, actor);
                require(host.keyLockedSafe().getItem(14).getCount() == 2 && actor.containerMenu.getCarried().isEmpty(), "actual last slot not usable");
                actor.closeContainer();
                require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == 3000 ? 64 : 16), "old/new stack policy drift");
                clear(level, target); index++;
            }
            helper.succeed();
        } finally {
            close(actor); clear(level, target); level.setBlockAndUpdate(target, oldTarget);
            level.setBlockAndUpdate(target.below(), oldBelow); level.setBlockAndUpdate(table, oldTable);
        }
    }
}

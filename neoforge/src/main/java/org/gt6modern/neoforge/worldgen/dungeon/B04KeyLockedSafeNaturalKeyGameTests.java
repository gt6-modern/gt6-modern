// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import static org.gt6modern.neoforge.machine.B04KeyLockedSafeGameTests.*;
import java.util.Comparator;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.dungeon.DungeonGenerationPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonLayout;
import org.gt6modern.neoforge.item.DungeonKeyItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.KeyLockedSafeBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.MechanicalSafeMenu;

/** Consumes actual production-stocked chest keys. This does not claim a natural blank-key source. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04KeyLockedSafeNaturalKeyGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_key_locked_safe_natural_keys")
    public static void allFourProductionBarracksKeysAreTakenCraftAndBindSafesAndRemainReusable(GameTestHelper helper) {
        var level = helper.getLevel(); var chunk = new ChunkPos(57876, 57876);
        var base = new BlockPos(chunk.getMinBlockX(), 20, chunk.getMinBlockZ());
        var target = base.offset(8, 1, 8); var target2 = target.east(2); var table = base.offset(1, 1, 4);
        var ticket = TicketType.create("b04_key_locked_safe_natural_keys", Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        var actor = player(level, target); var other = player(level, target);
        try {
            var plan = DungeonGenerationPlan.build(level.getSeed(), 64, 64);
            DungeonGenerationPlan.Room barracks = null;
            for (int x = 61; x <= 67; x++) for (int z = 61; z <= 67; z++) {
                var room = plan.roomAt(x, z);
                if (room != null && room.cell() == DungeonLayout.BARRACKS) barracks = room;
            }
            require(barracks != null, "production plan must have a barracks");
            // Actual B09 production branch includes barracks placement and bindSafes stocking.
            Gt6DungeonFeature.placeRoom(level, chunk.x, chunk.z, plan, barracks);
            int[][] carriers = {{3, 1}, {3, 14}, {12, 1}, {12, 14}};
            int[] keyIndices = {0, 1, 3, 4};
            String[] materials = {"brass", "bronze", "lead", "tin"};
            var seenIds = new HashSet<Long>();
            for (int i = 0; i < carriers.length; i++) {
                var chestPos = base.offset(carriers[i][0], 1, carriers[i][1]);
                actor.setPos(Vec3.atCenterOf(chestPos).add(0, 0, 2)); actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(click(actor, chestPos, Direction.UP).consumesAction() && actor.containerMenu instanceof ChestMenu,
                    "production chest cannot be opened");
                var chestMenu = (ChestMenu) actor.containerMenu; int keySlot = -1;
                for (int slot = 0; slot < 27; slot++) if (chestMenu.getSlot(slot).getItem().getItem() instanceof DungeonKeyItem) keySlot = slot;
                require(keySlot >= 0, "production chest contains no key");
                chestMenu.clicked(keySlot, 0, ClickType.PICKUP, actor);
                ItemStack acquired = chestMenu.getCarried().copy(); chestMenu.setCarried(ItemStack.EMPTY);
                require(chestMenu.getSlot(keySlot).getItem().isEmpty(), "key was not actually removed from chest"); actor.closeContainer();
                long id = DungeonKeyItem.getKeyId(acquired);
                require(acquired.is(item("gt6modern:dungeon_key_" + materials[i]).getItem()) && acquired.getCount() == 1
                    && id == plan.keyIds()[keyIndices[i]] && id != 0 && seenIds.add(id), "production key identity mismatch");
                actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
                require(click(actor, table, Direction.UP).consumesAction() && actor.containerMenu instanceof CraftingMenu, "production crafting table absent");
                var crafting = (CraftingMenu) actor.containerMenu;
                String[] forms = {"plate_quintuple", "gear_gt_small", "plate_quintuple", "gear_gt", "gear_gt_small", "stick", "plate_quintuple", "gear_gt_small", "plate_quintuple"};
                for (int slot = 1; slot <= 9; slot++) crafting.getSlot(slot).set(MaterialFormStacks.create(MaterialId.gt6Modern("lead"), forms[slot - 1], 1));
                crafting.clicked(0, 0, ClickType.PICKUP, actor);
                ItemStack safe = crafting.getCarried().copy(); crafting.setCarried(ItemStack.EMPTY);
                require(safe.is(item(LEAD).getItem()) && safe.getCount() == 1, "source safe recipe not acquired"); actor.closeContainer();
                actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); actor.setXRot(80); actor.setItemInHand(InteractionHand.MAIN_HAND, safe);
                level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "crafted safe not placed");
                var host = (MachineBlockEntity) level.getBlockEntity(target); require(host != null && host.keyLockedSafe() != null, "crafted host absent");
                actor.setItemInHand(InteractionHand.MAIN_HAND, acquired);
                require(click(actor, target, Direction.DOWN).consumesAction() && host.keyLockedSafe().opened() && host.keyLockedSafe().keyId() == id,
                    "acquired nonzero key did not bind new safe");
                click(actor, target, Direction.EAST); require(!host.keyLockedSafe().opened(), "acquired key failed to close");
                // Transfer the actual acquired stack rather than manufacturing another key.
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); other.setItemInHand(InteractionHand.MAIN_HAND, acquired);
                click(other, target, Direction.WEST); require(host.keyLockedSafe().opened(), "shared production key failed to reopen");
                other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(click(other, target, host.getBlockState().getValue(KeyLockedSafeBlock.FACING)).consumesAction()
                    && other.containerMenu instanceof MechanicalSafeMenu, "unlocked safe denied another player"); other.closeContainer();
                var second = place(level, target2, "gt6modern:machine/storage_item/3010", Direction.NORTH);
                other.setItemInHand(InteractionHand.MAIN_HAND, acquired); click(other, target2, Direction.DOWN);
                require(second.keyLockedSafe().opened() && second.keyLockedSafe().keyId() == id
                    && DungeonKeyItem.getKeyId(acquired) == id && acquired.getCount() == 1, "production key not reusable across materials/safes");
                other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clear(level, target); clear(level, target2);
            }
            require(seenIds.size() == 4, "not all production material keys consumed"); helper.succeed();
        } finally {
            close(actor); close(other); clear(level, target); clear(level, target2);
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        }
    }
}

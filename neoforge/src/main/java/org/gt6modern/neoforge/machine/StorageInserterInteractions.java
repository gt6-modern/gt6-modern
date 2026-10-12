// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.storage.StorageInserterScan;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** One server-authoritative click; no retained inventory, scan queue, or ticking runtime. */
final class StorageInserterInteractions {
    // Legacy ALL_SIDES_HORIZONTAL is 2, 3, 4, 5, not Direction.Plane's order.
    private static final Direction[] NEIGHBORS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private StorageInserterInteractions() {
    }

    static boolean handles(MachineCatalogEntry entry) {
        return entry != null && entry.legacyId() == 32751
                && entry.legacyClass().equals("MultiTileEntityStorageInserter");
    }

    private static boolean handles(BlockState state) {
        return state.getBlock() instanceof MachineBlock block && handles(block.entry());
    }

    /** Also used before saved-cover callbacks so denied clicks cannot mutate a cover. */
    static boolean canUse(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return true;
        if (!(level instanceof ServerLevel serverLevel)
                || !(player instanceof ServerPlayer) || player instanceof FakePlayer) {
            return false;
        }
        MachineBlockEntity origin = loadedMachine(serverLevel, pos);
        return origin != null && handles(origin.entry()) && origin.canUseStorage(player);
    }

    /** Existing saved covers keep their ordinary configuration/removal priority. */
    static boolean hasCover(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level instanceof ServerLevel serverLevel
                ? loadedMachine(serverLevel, pos) : level.getBlockEntity(pos);
        return be instanceof MachineBlockEntity machine
                && machine.attachments().attachment(AttachmentDirections.attachmentSide(side)).isPresent();
    }

    static ItemInteractionResult useItemOn(ItemStack stack, BlockState state,
            Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!handles(state)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (hand != InteractionHand.MAIN_HAND || !canUse(level, pos, player)) {
            return ItemInteractionResult.SUCCESS;
        }
        // Vanilla calls useWithoutItem after this result only for the main hand.
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) insert((ServerLevel) level, pos, player, hit.getDirection());
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    static InteractionResult useWithoutItem(BlockState state, Level level,
            BlockPos pos, Player player, BlockHitResult hit) {
        if (!handles(state)) return InteractionResult.PASS;
        if (canUse(level, pos, player) && !level.isClientSide) {
            insert((ServerLevel) level, pos, player, hit.getDirection());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void insert(ServerLevel level, BlockPos pos, Player player, Direction clickedFace) {
        MachineBlockEntity origin = loadedMachine(level, pos);
        if (origin == null || !handles(origin.entry()) || !origin.canUseStorage(player)) return;
        Inventory inventory = player.getInventory();
        boolean onlyHand = !inventory.getSelected().isEmpty();
        BlockPos seed = pos.relative(clickedFace);
        List<Target> deferred = new ArrayList<>();
        BlockGetter view = CatalogTransportBlockEntity.loadedSignalView(level);
        boolean[] changed = {false};
        StorageInserterScan.scan(seed.getX(), seed.getY(), seed.getZ(), onlyHand,
                () -> inventory.getSelected().isEmpty(),
                (x, y, z) -> checkColumn(level, view, origin, player,
                        new BlockPos(x, y, z), onlyHand, deferred, changed));
        for (Target target : deferred) {
            if (onlyHand && inventory.getSelected().isEmpty()) break;
            changed[0] |= tryInsert(level, origin, player, target, onlyHand);
        }
        if (changed[0]) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
        }
    }

    private static boolean checkColumn(ServerLevel level, BlockGetter view,
            MachineBlockEntity origin, Player player, BlockPos floor, boolean onlyHand,
            List<Target> deferred, boolean[] changed) {
        if (!origin.canUseStorage(player)) return true;
        LevelChunk floorChunk = loadedChunk(level, floor);
        if (floorChunk == null || !isFloor(floorChunk.getBlockState(floor), view, floor)) return true;
        boolean stop = true;
        for (int height = 1; height <= 7; height++) {
            BlockPos column = floor.above(height);
            LevelChunk chunk = loadedChunk(level, column);
            // An unavailable column is not known air. Never ask the world to load it.
            if (chunk == null || blocksColumn(chunk.getBlockState(column), view, column)) break;
            for (Direction side : NEIGHBORS) {
                MachineBlockEntity neighbor = loadedMachine(level, column.relative(side));
                if (neighbor == null) continue;
                if (handles(neighbor.entry())) {
                    stop = false;
                } else if (neighbor.massStorage() != null
                        && neighbor.getBlockState().getValue(HorizontalDirectionalBlock.FACING)
                                == side.getOpposite()) {
                    stop = false;
                    Target target = new Target(neighbor, side.getOpposite());
                    if (neighbor.massStorage().filterStack().isEmpty()) {
                        // Preserve duplicates and encounter order from the source list.
                        deferred.add(target);
                    } else {
                        changed[0] |= tryInsert(level, origin, player, target, onlyHand);
                        if (onlyHand && player.getInventory().getSelected().isEmpty()) return false;
                    }
                }
            }
        }
        return stop;
    }

    static boolean isFloor(BlockState state, BlockGetter view, BlockPos pos) {
        return state.isFaceSturdy(view, pos, Direction.UP) || state.isSolidRender(view, pos)
                || state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock;
    }

    static boolean blocksColumn(BlockState state, BlockGetter view, BlockPos pos) {
        return !(state.getBlock() instanceof CarpetBlock)
                && (state.isSolidRender(view, pos) || !state.getCollisionShape(view, pos).isEmpty());
    }

    private record Target(MachineBlockEntity machine, Direction front) { }

    private static boolean tryInsert(ServerLevel level, MachineBlockEntity origin,
            Player player, Target target, boolean onlyHand) {
        return insertInventory(player.getInventory(), onlyHand, target.machine.massStorage(), () -> {
            // Deferred targets are identity-bound. A replacement never inherits an old offer.
            MachineBlockEntity machine = target.machine;
            if (!origin.canUseStorage(player)
                    || loadedMachine(level, machine.getBlockPos()) != machine
                    || !machine.canUseStorageInserterTarget(player)
                    || machine.getBlockState().getValue(HorizontalDirectionalBlock.FACING) != target.front) {
                return null;
            }
            // Intentional modern authority: front cover policy is part of every offer.
            return machine.itemHandler(target.front);
        });
    }

    /** Narrow inventory adapter shared by the real click and deterministic unit tests. */
    static boolean insertInventory(Inventory inventory, boolean onlyHand,
            CatalogMassStorageRuntime runtime, Supplier<IItemHandler> target) {
        boolean changed = false;
        if (!inventory.getSelected().isEmpty()) {
            changed = offerSlot(inventory, inventory.selected, target);
        }
        if (!onlyHand) {
            for (int slot = 9; slot <= 35; slot++) {
                ItemStack candidate = inventory.items.get(slot);
                if (automaticCandidate(candidate, !runtime.filterStack().isEmpty())) {
                    changed |= offerSlot(inventory, slot, target);
                }
            }
        }
        return changed;
    }

    private static boolean offerSlot(Inventory inventory, int slot, Supplier<IItemHandler> target) {
        IItemHandler handler = target.get();
        if (handler == null) return false;
        ItemStack candidate = inventory.items.get(slot);
        ItemStack remainder = handler.insertItem(0, candidate.copy(), false);
        if (remainder.getCount() >= candidate.getCount()) return false;
        inventory.items.set(slot, remainder);
        return true;
    }

    static boolean automaticCandidate(ItemStack stack, boolean hasFilter) {
        if (stack.isEmpty() || (!hasFilter && stack.getMaxStackSize() <= 1)) return false;
        if (stack.getItem() instanceof ArrowItem || stack.is(Items.FIRE_CHARGE)) return false;
        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof TorchBlock
                && !(blockItem.getBlock() instanceof RedstoneTorchBlock)) return false;
        return !(stack.getItem() instanceof MaterialFormItem form
                && form.form().legacyTags().contains("AMMO_ALIKE"));
    }

    private static LevelChunk loadedChunk(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return null;
        return HopperWorldRuntime.loadedChunk(level, pos);
    }

    private static MachineBlockEntity loadedMachine(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = loadedChunk(level, pos);
        if (chunk == null) return null;
        BlockEntity be = chunk.getBlockEntities().get(pos);
        if (!(be instanceof MachineBlockEntity machine) || be.isRemoved() || be.getLevel() != level) {
            return null;
        }
        return chunk.getBlockState(pos).getBlock() instanceof MachineBlock block
                && block.machineId() != null && block.machineId().equals(machine.entry().id())
                ? machine : null;
    }
}

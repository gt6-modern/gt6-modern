// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogItemPipeRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

import java.util.List;

public final class HopperWorldRuntime {
    private HopperWorldRuntime() {
    }

    static LevelChunk loadedChunk(ServerLevel level, BlockPos pos) {
        ServerChunkCache cache = level.getChunkSource();
        return cache.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
    }

    static boolean current(MachineBlockEntity owner, ServerLevel level) {
        if (owner == null || owner.isRemoved()) {
            return false;
        }
        if (owner.getLevel() != level) {
            return false;
        }
        BlockPos pos = owner.getBlockPos();
        LevelChunk chunk = loadedChunk(level, pos);
        if (chunk == null) {
            return false;
        }
        return chunk.getBlockEntities().get(pos) == owner;
    }

    static IItemHandler endpoint(ServerLevel level, BlockPos pos, Direction access) {
        LevelChunk chunk = loadedChunk(level, pos);
        if (chunk == null) {
            return null;
        }
        BlockState state = chunk.getBlockState(pos);
        var be = chunk.getBlockEntities().get(pos);
        if (be != null && be.isRemoved()) {
            return null;
        }
        if (state.hasBlockEntity() && be == null) {
            return null;
        }
        if (state.getBlock() instanceof BaseRailBlock) {
            AABB box = new AABB(pos);
            List<Entity> entities = level.getEntities((Entity) null, box, EntitySelector.CONTAINER_ENTITY_SELECTOR);
            if (entities.isEmpty()) {
                return null;
            }
            return new InvWrapper((Container) entities.getFirst());
        }
        if (be instanceof CatalogTransportBlockEntity transport
                && transport.definition().kind() == TransportKind.ITEM_PIPE) {
            return transport.itemHandler(access);
        }
        if (be instanceof BrassItemPipeBlockEntity brass) {
            return brass.itemHandler(access);
        }
        return CatalogItemPipeRuntime.loadedItemEndpoint(level, pos, access);
    }

    static boolean powered(ServerLevel level, BlockPos ownerPos) {
        SignalGetter view = CatalogTransportBlockEntity.loadedSignalView(level);
        for (Direction direction : Direction.values()) {
            BlockPos adjacent = ownerPos.relative(direction);
            BlockState state = view.getBlockState(adjacent);
            if (state.getBlock() instanceof BaseRailBlock) {
                continue;
            }
            if (state.hasBlockEntity() && view.getBlockEntity(adjacent) == null) {
                continue;
            }
            if (view.getSignal(adjacent, direction) > 0) {
                return true;
            }
        }
        return false;
    }

static int pickup(ServerLevel level, BlockPos above, CatalogHopperRuntime runtime,
        java.util.function.Predicate<net.minecraft.world.item.ItemStack> allowed) {
    net.minecraft.world.level.chunk.LevelChunk chunk = loadedChunk(level, above);
    if (chunk == null) {
        return 0;
    }
    if (chunk.getBlockState(above).isSolidRender(CatalogTransportBlockEntity.loadedSignalView(level), above)) {
        return 0;
    }
        return pickupEntities(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(above), entity -> entity.isAlive() && !entity.getItem().isEmpty()), runtime, allowed);
    }

    static int pickupEntities(Iterable<net.minecraft.world.entity.item.ItemEntity> entities, CatalogHopperRuntime runtime, java.util.function.Predicate<net.minecraft.world.item.ItemStack> allowed) {
        for (net.minecraft.world.entity.item.ItemEntity entity : entities) {
            if (!entity.isAlive()) {
                continue;
            }
            net.minecraft.world.item.ItemStack stack = entity.getItem();
            if (stack.isEmpty() || !allowed.test(stack)) {
                continue;
            }
            int accepted = acceptLooseStack(runtime, stack, allowed);
            if (accepted <= 0) {
                return 0;
            }
            int remainder = stack.getCount() - accepted;
            if (remainder <= 0) {
                entity.discard();
            } else {
                entity.setItem(stack.copyWithCount(remainder));
            }
            return accepted;
        }
        return 0;
}

static int acceptLooseStack(CatalogHopperRuntime runtime, net.minecraft.world.item.ItemStack stack,
        java.util.function.Predicate<net.minecraft.world.item.ItemStack> allowed) {
    if (stack.isEmpty() || !allowed.test(stack)) {
        return 0;
    }
    int size = runtime.getContainerSize();
    if (size <= 0) {
        return 0;
    }
    int slot = -1;
    if (runtime.policy().queue()) {
        int last = size - 1;
        if (runtime.getItem(last).isEmpty()) {
            slot = last;
        }
    } else {
        for (int i = size - 1; i >= 0; i--) {
            if (runtime.getItem(i).isEmpty()) {
                slot = i;
                break;
            }
        }
    }
    if (slot < 0) {
        return 0;
    }
    int count = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()));
    if (count <= 0) {
        return 0;
    }
    runtime.setItem(slot, stack.copyWithCount(count));
    return count;
}

public static final class EjectionTarget implements IItemHandler {
    private final ServerLevel level;
    private final BlockPos pos;

    public EjectionTarget(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    private boolean allowed() {
        net.minecraft.world.level.chunk.LevelChunk chunk = loadedChunk(this.level, this.pos);
        if (chunk == null) {
            return false;
        }
        net.minecraft.world.level.block.state.BlockState state = chunk.getBlockState(this.pos);
        if (state.getBlock() instanceof BaseRailBlock) {
            return false;
        }
        if (state.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock) {
            return false;
        }
        if (state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) {
            return false;
        }
        if (this.pos.getY() < this.level.getMinBuildHeight()) {
            return false;
        }
        return state.getCollisionShape(CatalogTransportBlockEntity.loadedSignalView(this.level), this.pos).isEmpty();
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override
    public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot == 0 ? 64 : 0;
    }

    @Override
    public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
        return slot == 0 && !stack.isEmpty() && this.allowed();
    }

    @Override
    public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || !this.allowed()) {
            return stack.copy();
        }
        int accepted = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()));
        if (accepted <= 0) {
            return stack.copy();
        }
        if (simulate) {
            return stack.copyWithCount(stack.getCount() - accepted);
        }
        net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
                this.level,
                this.pos.getX() + 0.5D,
                this.pos.getY() + 0.5D,
                this.pos.getZ() + 0.5D,
                stack.copyWithCount(accepted));
        entity.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (!this.level.addFreshEntity(entity)) {
            return stack.copy();
        }
        int remainder = stack.getCount() - accepted;
        return remainder <= 0
                ? net.minecraft.world.item.ItemStack.EMPTY
                : stack.copyWithCount(remainder);
    }
}
    static int tick(MachineBlockEntity owner, CatalogHopperRuntime runtime, Direction facing) {
        if (runtime == null || !(owner.getLevel() instanceof ServerLevel level) || !current(owner, level)) {
            return 0;
        }
        BlockPos ownerpos = owner.getBlockPos();
        return runtime.tick(
                powered(level, ownerpos),
                level.getGameTime() % 20L == 0L,
                () -> exchange(level, owner, ownerpos, facing, runtime));
    }

    static int exchange(ServerLevel level, MachineBlockEntity owner, BlockPos pos, Direction facing, CatalogHopperRuntime runtime) {
        var attachments = owner.attachments();
        int moved = 0;
        if (facing != Direction.UP) {
            BlockPos output = pos.relative(facing);
            IItemHandler target = endpoint(level, output, facing.getOpposite());
            if (target == null) {
                target = new EjectionTarget(level, output);
            }
            moved += HopperItemTransfer.exportTo(runtime, target, stack ->
                    attachments.accessPolicy(AttachmentDirections.attachmentSide(facing)).allowsItemExtract()
                            && attachments.allowsItemExtract(AttachmentDirections.attachmentSide(facing), stack));
        }
        BlockPos above = pos.above();
        net.minecraft.world.level.chunk.LevelChunk chunk = loadedChunk(level, above);
        if (chunk == null) {
            return moved;
        }
        net.minecraft.world.level.block.entity.BlockEntity be = chunk.getBlockEntities().get(above);
        if (be != null && be.isRemoved()) {
            return moved;
        }
        if (chunk.getBlockState(above).hasBlockEntity() && be == null) {
            return moved;
        }
        boolean anvil = be instanceof ToolAnvilBlockEntity;
        IItemHandler source = anvil ? null : endpoint(level, above, Direction.DOWN);
        if (source != null) {
            moved += HopperItemTransfer.pullFrom(source, owner.itemHandler(net.minecraft.core.Direction.UP));
        } else if (be == null || anvil) {
            moved += pickup(level, above, runtime,
        stack -> attachments.accessPolicy(org.gt6modern.core.attachment.AttachmentSide.UP).allowsItemInsert()
                && attachments.allowsItemInsert(org.gt6modern.core.attachment.AttachmentSide.UP, stack));
        }
        return moved;
    }
}

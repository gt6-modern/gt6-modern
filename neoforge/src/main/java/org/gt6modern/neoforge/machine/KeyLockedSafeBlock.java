// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** A six-facing shell for the source safe; inventory and permissions remain in the shared host. */
public final class KeyLockedSafeBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<KeyLockedSafeBlock> CODEC = simpleCodec(KeyLockedSafeBlock::new);
    private final MachineCatalogEntry entry;

    public KeyLockedSafeBlock(Properties properties) {
        super(properties.requiresCorrectToolForDrops());
        entry = null;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    public KeyLockedSafeBlock(Properties properties, MachineCatalogEntry entry) {
        super(properties.requiresCorrectToolForDrops());
        this.entry = Objects.requireNonNull(entry);
        if (!CatalogKeyLockedSafeRuntime.handles(entry)) throw new IllegalArgumentException("Not a Key Locked Safe");
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    public MachineCatalogEntry entry() { return entry; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MachineBlock.VISUAL_STATE);
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new MachineBlockEntity(pos, state, entry.id());
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || entry == null || type != Gt6BlockEntities.familyType(entry.family())) return null;
        return (tickLevel, tickPos, tickState, tickEntity) -> MachineBlockEntity.serverTick(
            tickLevel, tickPos, tickState, (MachineBlockEntity) tickEntity);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction front = player == null ? Direction.UP : player.getXRot() >= 65 ? Direction.UP
            : player.getXRot() <= -65 ? Direction.DOWN : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, front);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        MachineBlockEntity machine = host(level, pos);
        if (!level.isClientSide && machine != null) {
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ANVIL_PLACE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        MachineBlockEntity machine = host(level, pos);
        if (machine == null) return InteractionResult.PASS;
        if (!level.isClientSide && !machine.keyLockedSafe().allowInteraction(player)) return InteractionResult.FAIL;
        InteractionResult cover = SideAttachmentInteractions.useWithoutItem(level, pos, player, hit);
        if (cover != InteractionResult.PASS) return cover;
        if (hit.getDirection() != state.getValue(FACING)) return InteractionResult.PASS;
        if (!level.isClientSide) player.openMenu(machine.keyLockedSafeMenuProvider());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        MachineBlockEntity machine = host(level, pos);
        if (machine == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Source Behavior_Key is evaluated before allowInteraction, including on closed safes.
        if (stack.getItem() instanceof org.gt6modern.neoforge.item.DungeonKeyItem) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            long oldKey = machine.keyLockedSafe().keyId();
            boolean wasOpened = machine.keyLockedSafe().opened();
            if (machine.keyLockedSafe().useKey(player, stack, level.random::nextLong)) {
                if (oldKey != machine.keyLockedSafe().keyId() || wasOpened != machine.keyLockedSafe().opened()) {
                    machine.syncVisualState(level);
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LEVER_CLICK,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.25F);
                }
                return ItemInteractionResult.SUCCESS;
            }
            // An incorrect key may still open an already-open safe's ordinary front GUI.
        }
        if (!level.isClientSide && !machine.keyLockedSafe().allowInteraction(player)) return ItemInteractionResult.FAIL;
        var hitSide = AttachmentDirections.attachmentSide(hit.getDirection());
        if (machine.attachments().attachment(hitSide).isPresent()) {
            ItemInteractionResult cover = SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
            if (cover != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return cover;
        }
        if (ToolItemStateAdapter.supportsAction(stack, "wrench")) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            var paid = ToolItemStateAdapter.prepareUse(stack, "wrench", 10000, level.random);
            if (paid.isEmpty()) return ItemInteractionResult.FAIL;
            Direction front = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
                hit.getLocation().x - pos.getX(), hit.getLocation().y - pos.getY(), hit.getLocation().z - pos.getZ());
            if (front == null || front != state.getValue(FACING)
                    && !level.setBlock(pos, state.setValue(FACING, front), Block.UPDATE_ALL)) {
                return ItemInteractionResult.FAIL;
            }
            // Source checkCoverValidity ejects a cover made invalid by the new front.
            var newFront = AttachmentDirections.attachmentSide(front);
            machine.attachments().remove(newFront).ifPresent(cover -> Block.popResource(
                level, pos.relative(front), SideAttachmentInteractions.returnedCover(cover)));
            ToolItemStateAdapter.write(stack, paid.orElseThrow());
            return ItemInteractionResult.SUCCESS;
        }
        if (hit.getDirection() == state.getValue(FACING)) {
            if (!level.isClientSide) player.openMenu(machine.keyLockedSafeMenuProvider());
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return SideAttachmentInteractions.useItemOn(stack, level, pos, player, hit);
    }

    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            MachineBlockEntity machine = host(server, pos);
            if (machine == null || machine.hasUnrecoverableKeyLockedSafeCovers()
                    || !machine.keyLockedSafe().allowInteraction(player)) return 0;
        }
        return Math.max(super.getDestroyProgress(state, player, level, pos), 0.0001F);
    }
    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return entry != null && player != null && MechanicalSafeHarvest.canHarvest(
            entry, player.getMainHandItem(), state.getDestroySpeed(level, pos));
    }
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean willHarvest, FluidState fluid) {
        MachineBlockEntity machine = host(level, pos);
        if (!level.isClientSide && (machine == null || machine.hasUnrecoverableKeyLockedSafeCovers()
                || !machine.keyLockedSafe().allowInteraction(player))) return false;
        ItemStack toolStack = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        var tool = MechanicalSafeHarvest.tool(toolStack, state.getDestroySpeed(level, pos));
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide && player != null && !player.isCreative()) {
            MechanicalSafeHarvest.pay(toolStack, tool, level.random);
        }
        return removed;
    }
    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005F);
        if (!(level instanceof ServerLevel server)) return;
        var drops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)
                && !level.restoringBlockSnapshots) {
            for (ItemStack drop : Block.getDrops(state, server, pos, blockEntity, player, tool)) {
                if (drop.isEmpty()) continue;
                var entity = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                entity.setDefaultPickUpDelay();
                drops.add(entity);
            }
        }
        var event = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
            new net.neoforged.neoforge.event.level.BlockDropsEvent(server, pos, state, blockEntity, drops, player, tool));
        if (event.isCanceled()) return;
        // GT_Tool_Wrench.canCollect applies to the shell loot, not breakBlock's loose contents.
        // A depleted electric tool loses collection after its already-earned final harvest.
        boolean collect = ToolItemStateAdapter.read(player.getMainHandItem())
            .map(current -> !current.electric() || current.storedEnergy() > 0).orElse(false);
        for (var entity : event.getDrops()) {
            if (collect) player.getInventory().add(entity.getItem());
            if (!entity.getItem().isEmpty()) server.addFreshEntity(entity);
        }
        state.spawnAfterBreak(server, pos, tool, false);
        if (event.getDroppedExperience() > 0) popExperience(server, pos, event.getDroppedExperience());
    }
    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.Explosion explosion, java.util.function.BiConsumer<ItemStack, BlockPos> dropConsumer) {
        MachineBlockEntity machine = host(level, pos);
        // Vanilla emits shell loot before onBlockExploded: guard this earlier entry point
        // so retaining an unreadable record cannot create duplicate shell drops.
        if (machine != null && (machine.hasUnreadableKeyLockedSafeState()
                || machine.hasUnrecoverableKeyLockedSafeCovers())) return;
        super.onExplosionHit(state, level, pos, explosion, dropConsumer);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide) {
            MachineBlockEntity machine = host(level, pos);
            if (machine != null) {
                // Also used by vanilla explosion removal: no Inventory-base random trash step.
                for (ItemStack stack : machine.keyLockedSafe().takeContentsForRemoval()) Block.popResource(level, pos, stack);
                machine.dropKeyLockedSafeLegacyCovers(level, pos);
                SideAttachmentInteractions.dropCovers(level, pos, machine.attachments());
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return SideAttachmentInteractions.weakSignal(level, pos, direction);
    }
    @Override protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return SideAttachmentInteractions.strongSignal(level, pos, direction);
    }
    @Override protected boolean isSignalSource(BlockState state) { return entry != null; }

    private static MachineBlockEntity host(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.keyLockedSafe() != null ? machine : null;
    }
}

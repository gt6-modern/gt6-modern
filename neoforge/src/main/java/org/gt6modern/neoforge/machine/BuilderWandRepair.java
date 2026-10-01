// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MultiblockMachineStructures;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.tool.BuilderWandPlan;
import org.gt6modern.core.tool.BuilderWandPlan.BlockIdentity;
import org.gt6modern.core.tool.BuilderWandPlan.CellState;
import org.gt6modern.core.tool.BuilderWandPlan.InventorySlot;
import org.gt6modern.core.tool.BuilderWandPlan.Placement;
import org.gt6modern.core.tool.BuilderWandPlan.RequiredAirCell;

/**
 * Platform glue for the Builder's Wand inventory-funded repair
 * (P12-E09 S6).
 *
 * <p>Legacy anchor (pinned 3703e403): the inventory branch of
 * {@code ITileEntityMultiBlockController.Util.checkAndSetTarget} fills
 * replaceable (AIR) structure cells within {@code |d| < 2} of the clicked cell
 * with one exact-matching stack item each, scanning the inventory from the hot
 * end backwards; creative players do not consume items. Also ports the
 * {@code Behavior_Builderwand} identity rules: world blocks and inventory
 * stacks are matched by block + meta, with the GT
 * {@code BlockMetaType} slab/wall/stair family branch mapped onto the modern
 * catalog form family (same family base, same kind, same variant).</p>
 */
public final class BuilderWandRepair {

    private BuilderWandRepair() {
    }

    /**
     * Maps a world block state to the planner identity. The full state string
     * stands in for legacy metadata; family identity is derived from catalog
     * form registrations via the {@code ToolItemStateAdapter} form naming
     * convention (same {@code <material>_<form>} family base and form kind).
     */
    public static BlockIdentity identityOf(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof MachineBlock machineBlock && machineBlock.entry() != null) {
            // Same synthetic identity the structure spec and the inventory stack
            // use, so a held casing funds its own cells instead of never matching.
            return requiredIdentity(machineBlock.entry());
        }
        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
        String variant = state.toString();
        FormFamily family = formFamilyOf(blockId);
        if (family != null) {
            return BlockIdentity.metaType(blockId, variant, family.base(),
                family.wall(), family.slab(), family.stair());
        }
        return BlockIdentity.plain(blockId, variant);
    }

    /** Maps an item stack that places a block to the planner identity. */
    public static BlockIdentity identityOfStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return BlockIdentity.plain("minecraft:air", "");
        }
        Item item = stack.getItem();
        if (item instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            if (block instanceof MachineBlock machineBlock && machineBlock.entry() != null) {
                return requiredIdentity(machineBlock.entry());
            }
            return identityOf(itemState(blockItem, stack));
        }
        return BlockIdentity.plain(BuiltInRegistries.ITEM.getKey(item).toString(), "");
    }

    /**
     * Placement state of a block stack: the block default with the stack's
     * {@code BLOCK_STATE} component applied, so colored/variant stacks keep the
     * identity their placement actually produces (legacy stack metadata).
     */
    private static BlockState itemState(BlockItem item, ItemStack stack) {
        BlockState state = item.getBlock().defaultBlockState();
        BlockItemStateProperties properties = stack.get(DataComponents.BLOCK_STATE);
        return properties == null ? state : properties.apply(state);
    }

    private record FormFamily(String base, boolean wall, boolean slab, boolean stair) {
    }

    /**
     * Catalog form family mapping: {@code gt6modern:<material>_slab|_wall|_stair}
     * blocks/items share the {@code <material>} family base with their kind flag,
     * the modern equivalent of one legacy {@code BlockMetaType} with
     * {@code mIsSlab/mIsWall/mIsStair}.
     */
    private static FormFamily formFamilyOf(String registryId) {
        if (!registryId.startsWith("gt6modern:")) {
            return null;
        }
        String path = registryId.substring("gt6modern:".length());
        String[] kinds = {"slab", "wall", "stair"};
        for (String kind : kinds) {
            if (path.endsWith("_" + kind)) {
                return new FormFamily(
                    path.substring(0, path.length() - kind.length() - 1),
                    kind.equals("wall"), kind.equals("slab"), kind.equals("stair"));
            }
        }
        return null;
    }

    /** Summarizes the player's main inventory for the planner, in slot order. */
    public static List<InventorySlot> summarizeInventory(Player player) {
        List<InventorySlot> slots = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                slots.add(new InventorySlot(i, identityOfStack(stack), stack.getCount()));
            }
        }
        return slots;
    }

    /**
     * Vanilla placement target rule of {@code BlockPlaceContext}: a placement
     * aimed at this cell lands in the cell itself when it is replaceable, and in
     * the cell in front of the clicked face otherwise. When neither accepts a
     * block the placement fails without consuming an item.
     */
    public static boolean placementTargetReplaceable(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).canBeReplaced()
            || level.getBlockState(pos.relative(face)).canBeReplaced();
    }

    /**
     * Per-cell world summary with both legacy canPlayerEdit checks. The placement
     * target replaceability mirrors vanilla {@code BlockPlaceContext}, so the
     * planner never reserves an item for a placement that must fail.
     */
    public static CellState cellState(BlockGetter level, BlockPos pos, Direction face,
                                      Player player, ItemStack wand) {
        BlockState state = level.getBlockState(pos);
        boolean editableTarget = player.mayUseItemAt(pos, face, wand);
        boolean editableSupport = player.mayUseItemAt(pos.relative(face), face, wand);
        return new CellState(identityOf(state), placementTargetReplaceable(level, pos, face),
            editableTarget, editableSupport);
    }

    /**
     * Plans the checkAndSetTarget inventory branch for the clicked machine's
     * structure: replaceable MACHINE_PART cells of the mapped definition within
     * one block of the click are funded from the inventory. Returns an empty
     * plan when the clicked block is not a multiblock controller.
     */
    public static List<Placement> planMissingCellFills(BlockGetter level, BlockPos clicked,
                                                       Direction face, Player player, ItemStack wand) {
        BlockState state = level.getBlockState(clicked);
        if (!(state.getBlock() instanceof MachineBlock machineBlock) || machineBlock.entry() == null) {
            return List.of();
        }
        var definition = MultiblockMachineStructures.forEntry(machineBlock.entry());
        if (definition.isEmpty()) {
            return List.of();
        }
        Direction facing = state.hasProperty(HorizontalDirectionalBlock.FACING)
            ? state.getValue(HorizontalDirectionalBlock.FACING)
            : Direction.NORTH;
        List<RequiredAirCell> cells = new ArrayList<>();
        for (MultiblockPartSpec spec : definition.get().parts()) {
            if (spec.kind() != MultiblockPartSpec.Kind.MACHINE_PART) {
                continue;
            }
            BlockPos pos = MultiblockStructureRuntime.offset(clicked, facing, spec.dx(), spec.dy(), spec.dz());
            BlockState target = level.getBlockState(pos);
            if (!target.canBeReplaced()) {
                continue;
            }
            boolean editable = player.mayUseItemAt(pos, face, wand);
            cells.add(new RequiredAirCell(pos.getX(), pos.getY(), pos.getZ(),
                requiredIdentity(spec), true, editable));
        }
        return BuilderWandPlan.planAirFill(clicked.getX(), clicked.getY(), clicked.getZ(),
            cells, summarizeInventory(player));
    }

    /**
     * The required identity of a structure cell: legacy
     * {@code ST.make(registryID, 1, registryMeta)} — the casing multitile id
     * when the spec pins one, else the family marker.
     */
    public static BlockIdentity requiredIdentity(MultiblockPartSpec spec) {
        Objects.requireNonNull(spec, "spec");
        return BlockIdentity.plain(
            spec.requiredLegacyId() != null
                ? "gt6modern:legacy_id/" + spec.requiredLegacyId()
                : "gt6modern:family/" + spec.machineFamilyId(),
            "");
    }

    /** The inventory-side counterpart: what a machine stack can fill. */
    public static BlockIdentity requiredIdentity(MachineCatalogEntry entry) {
        Objects.requireNonNull(entry, "entry");
        return BlockIdentity.plain("gt6modern:legacy_id/" + entry.legacyId(), "");
    }
}

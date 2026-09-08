// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeProductRules;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Legacy LogA/B/C tool interactions, retaining species and pillar axis. */
public final class Gt6TreeLogBlock extends RotatedPillarBlock {
    public static final MapCodec<Gt6TreeLogBlock> CODEC = Codec.STRING.fieldOf("species").xmap(
        name -> (Gt6TreeLogBlock) Gt6Blocks.decorBlock(OverworldTrees.Species.valueOf(name).logBlock()),
        block -> block.species.name());
    private final OverworldTrees.Species species;

    public Gt6TreeLogBlock(BlockBehaviour.Properties properties, OverworldTrees.Species species) {
        super(properties); this.species = species;
    }
    @Override public MapCodec<? extends RotatedPillarBlock> codec() { return CODEC; }
    public static NamespacedId beamId(OverworldTrees.Species species) {
        return NamespacedId.parse("gt6modern:" + species.name().toLowerCase(Locale.ROOT) + "_beam");
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean vanillaAxe = stack.getItem() instanceof AxeItem;
        String action = vanillaAxe ? "axe" : java.util.stream.Stream.of("axe", "saw", "knife", "drill")
            .filter(candidate -> ToolItemStateAdapter.supportsAction(stack, candidate)).findFirst().orElse("");
        boolean drill = action.equals("drill");
        boolean stripping = action.equals("axe") || action.equals("saw") || action.equals("knife");
        TreeProductRules.Type hole = species == OverworldTrees.Species.MAPLE ? TreeProductRules.Type.MAPLE
            : species == OverworldTrees.Species.RAINBOWOOD ? TreeProductRules.Type.RAINBOWOOD : null;
        if (!stripping && !(drill && hole != null && state.getValue(AXIS) == Direction.Axis.Y
                && hit.getDirection().getAxis().isHorizontal())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, hit.getDirection(), stack)) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        ItemStack before = stack.copy();
        var prepared = vanillaAxe ? java.util.Optional.<org.gt6modern.core.machine.tool.ToolItemState>empty()
            : ToolItemStateAdapter.prepareUse(stack, action, action.equals("axe") ? 500 : 1000, level.random);
        if (!vanillaAxe && prepared.isEmpty()) return ItemInteractionResult.FAIL;
        BlockState replacement = stripping ? Gt6Blocks.decorBlock(beamId(species)).defaultBlockState()
            .setValue(AXIS, state.getValue(AXIS)) : TreeHoleBlock.registered(hole).defaultBlockState()
            .setValue(TreeHoleBlock.FACING, hit.getDirection());
        if (!level.getBlockState(pos).equals(state) || !ItemStack.matches(player.getItemInHand(hand), before)) return ItemInteractionResult.FAIL;
        if (!level.setBlock(pos, replacement, Block.UPDATE_ALL)) return ItemInteractionResult.FAIL;
        if (!vanillaAxe && !player.isCreative()) ToolItemStateAdapter.write(stack, prepared.orElseThrow());
        if (stripping) {
            ItemStack product = species == OverworldTrees.Species.CINNAMON
                ? new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_280")))
                : MaterialFormStacks.create(MaterialId.parse("gt6modern:bark"), "dust", 1);
            player.addItem(product);
            if (!product.isEmpty()) Block.popResource(level, pos, product);
        }
        if (vanillaAxe && !player.isCreative()) stack.hurtAndBreak(1, player,
            hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return ItemInteractionResult.CONSUME;
    }
}

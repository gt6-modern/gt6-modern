// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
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
import org.gt6modern.core.worldgen.OverworldGroundLogs;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Source Log1: worn ground logs strip away entirely, rather than becoming beams. */
public final class GroundLogBlock extends RotatedPillarBlock {
    public static final MapCodec<GroundLogBlock> CODEC = Codec.STRING.fieldOf("variant").xmap(
        name -> (GroundLogBlock) Gt6Blocks.decorBlock(OverworldGroundLogs.Variant.valueOf(name).blockId()),
        block -> block.variant.name());
    private final OverworldGroundLogs.Variant variant;
    public GroundLogBlock(BlockBehaviour.Properties properties, OverworldGroundLogs.Variant variant) { super(properties); this.variant = variant; }
    @Override public MapCodec<? extends RotatedPillarBlock> codec() { return CODEC; }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        boolean vanillaAxe = held.getItem() instanceof AxeItem;
        String action = vanillaAxe ? "axe" : java.util.stream.Stream.of("axe", "saw", "knife")
            .filter(candidate -> ToolItemStateAdapter.supportsAction(held, candidate)).findFirst().orElse("");
        if (action.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        ItemStack before = held.copy();
        var prepared = vanillaAxe ? java.util.Optional.<org.gt6modern.core.machine.tool.ToolItemState>empty()
            : ToolItemStateAdapter.prepareUse(held, action, 1000, level.random);
        if (!vanillaAxe && prepared.isEmpty()) return ItemInteractionResult.FAIL;
        ItemStack product = variant == OverworldGroundLogs.Variant.DRY
            ? new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_12201")))
            : MaterialFormStacks.create(MaterialId.parse("gt6modern:" + switch (variant) {
                case ROTTEN -> "wood_rotten"; case MOSSY -> "wood_mossy"; default -> "ice";
            }), "dust", 1);
        if (!level.getBlockState(pos).equals(state) || !ItemStack.matches(player.getItemInHand(hand), before)) return ItemInteractionResult.FAIL;
        if (!level.removeBlock(pos, false)) return ItemInteractionResult.FAIL;
        if (!vanillaAxe && !player.isCreative()) ToolItemStateAdapter.write(held, prepared.orElseThrow());
        player.addItem(product); if (!product.isEmpty()) Block.popResource(level, pos, product);
        if (vanillaAxe && !player.isCreative()) held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return ItemInteractionResult.CONSUME;
    }
}

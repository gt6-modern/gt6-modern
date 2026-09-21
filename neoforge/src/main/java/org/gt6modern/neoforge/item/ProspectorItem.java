// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.tool.ProspectorProbe;
import org.gt6modern.neoforge.registration.OreMaterialAssociations;

/**
 * The Prospector item: right-click a block to prospect it
 * (legacy-reference 3703e403, {@code GT_Tool_HardHammer.java} L134 registers
 * the {@code TOOL_prospector} behavior with 10 damage per use; the probe
 * semantics live in {@code ToolCompat.prospectOre/prospectStone}).
 *
 * <p>On an ore block it announces the ore. On a stone-like block it runs the
 * legacy front scan (lava / fluid / air pocket / material change) and the
 * seeded trace scan for nearby ores, both rendered as localized action-bar
 * messages. Obsidian and non-solid targets are ignored like legacy.</p>
 */
public class ProspectorItem extends Item {
    /** Legacy hard hammer registers the prospector with quality 0 (+4 → 4). */
    private static final int TOOL_QUALITY = 0;
    /** Legacy {@code Behavior_Tool} prospector damage per use. */
    private static final int DAMAGE_PER_USE = 10;

    public ProspectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (state.is(Blocks.OBSIDIAN) || state.getBlock() instanceof LiquidBlock
            || state.isAir() || state.getCollisionShape(level, pos).isEmpty()) {
            return InteractionResult.PASS;
        }
        java.util.Optional<MaterialId> ore =
            OreMaterialAssociations.materialFor(state.getBlock());
        if (ore.isPresent()) {
            // Legacy prospectOre: "<Ore Local Name>!"
            message(player, "item.gt6modern.prospector.found_ore",
                Component.translatable("item.gt6modern."
                    + ore.get().value().path() + "_ore"));
        } else {
            prospectStone(level, pos, state, context.getClickedFace(), player);
        }
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.0F);
        context.getItemInHand().hurtAndBreak(
            DAMAGE_PER_USE, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return InteractionResult.CONSUME;
    }

    private void prospectStone(
        Level level,
        BlockPos pos,
        BlockState state,
        net.minecraft.core.Direction face,
        Player player
    ) {
        Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        ProspectorProbe.Finding finding = ProspectorProbe.scanFront(
            TOOL_QUALITY, pos.getX(), pos.getY(), pos.getZ(),
            face.getStepX(), face.getStepY(), face.getStepZ(),
            (x, y, z) -> {
                BlockPos samplePos = new BlockPos(x, y, z);
                BlockState sample = level.getBlockState(samplePos);
                boolean lava = sample.getFluidState().is(net.minecraft.tags.FluidTags.LAVA);
                boolean fluid = !sample.getFluidState().isEmpty();
                boolean airOrNoCollide = sample.isAir()
                    || sample.getCollisionShape(level, samplePos).isEmpty();
                return new ProspectorProbe.Sample(
                    lava, fluid, airOrNoCollide, sample == state);
            });
        if (finding != ProspectorProbe.Finding.NONE) {
            message(player, "item.gt6modern.prospector."
                + switch (finding) {
                    case LAVA -> "lava";
                    case FLUID -> "fluid";
                    case AIR_POCKET -> "air_pocket";
                    case MATERIAL_CHANGING -> "material_changing";
                    case NONE -> throw new IllegalStateException();
                });
            return;
        }
        java.util.Optional<MaterialId> trace = ProspectorProbe.scanTraces(
            TOOL_QUALITY, pos.getX(), pos.getY(), pos.getZ(), face.ordinal(),
            (x, y, z) -> OreMaterialAssociations
                .materialFor(level.getBlockState(new BlockPos(x, y, z)).getBlock())
                .orElse(null));
        if (trace.isPresent()) {
            message(player, "item.gt6modern.prospector.found_traces",
                Component.translatable("item.gt6modern."
                    + trace.get().value().path() + "_ore"));
        } else {
            message(player, "item.gt6modern.prospector.no_traces");
        }
    }

    private static void message(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }
}

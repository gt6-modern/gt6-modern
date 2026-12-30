// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Server-authoritative single-connector spray; no arbitrary world foam placement. */
public final class ConstructionFoamSprayItem extends Item {
    public ConstructionFoamSprayItem(Properties properties) { super(properties); }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var level = context.getLevel(); var player = context.getPlayer(); var pos = context.getClickedPos();
        var profile = ConstructionFoamSprayState.profile(stack).orElse(null);
        if (profile == null || player == null || stack.getCount() != 1
                || profile.action() == ConstructionFoamSprayState.Action.APPLY && player.isShiftKeyDown()
                || !player.mayUseItemAt(pos, context.getClickedFace(), stack) || !level.mayInteract(player, pos))
            return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity pipe) || pipe.foam() == null)
            return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.PASS;
        if (pipe.isRemoved() || pipe.hasUnreadableRetrieverSnapshot() || pipe.hasUnreadablePressureValveState())
            return InteractionResult.FAIL;
        boolean creative = player.getAbilities().instabuild;
        ItemStack replacement = creative ? stack : ConstructionFoamSprayState.afterUse(stack);
        if (!creative && replacement.isEmpty()) return InteractionResult.FAIL;
        // Creative may use a legitimate exhausted used can, but never a corrupt charge envelope.
        if (creative && ConstructionFoamSprayState.remaining(stack) == 0
                && stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains(ConstructionFoamSprayState.KEY))
            return InteractionResult.FAIL;
        boolean changed = switch (profile.action()) {
            case APPLY -> pipe.foam().apply(profile.color(), profile.owned(), player);
            case HARDEN -> pipe.foam().dry();
            case REMOVE -> pipe.foam().remove(player);
        };
        if (!changed) return InteractionResult.FAIL;
        if (!creative) player.setItemInHand(context.getHand(), replacement);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .6F, 1.5F);
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.gt6modern.foam_spray.uses", ConstructionFoamSprayState.remaining(stack) / 10));
        tooltip.add(Component.translatable("tooltip.gt6modern.foam_spray.single"));
    }
}

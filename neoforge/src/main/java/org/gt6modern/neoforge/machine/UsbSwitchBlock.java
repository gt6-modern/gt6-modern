// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;

/** Source click-to-copy and normal physical inventory GUI, retaining cover/tool priority. */
public final class UsbSwitchBlock extends MachineBlock {
    private static final String PORTABLE = "gt6modern:usb_switch_recovery";
    public UsbSwitchBlock(Properties properties, MachineCatalogEntry entry) { super(properties, entry); }
    private UsbSwitchRuntime runtime(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity host ? host.usbSwitch() : null;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var r = runtime(level,pos); if (r == null || r.unreadable()) return InteractionResult.FAIL;
        if (!level.isClientSide && (!r.canUse(player) || !player.mayUseItemAt(pos,hit.getDirection(),ItemStack.EMPTY))) return InteractionResult.FAIL;
        var cover = SideAttachmentInteractions.useWithoutItem(level,pos,player,hit);
        if (cover != InteractionResult.PASS) return cover;
        if (!level.isClientSide) player.openMenu(new SimpleMenuProvider(
            (id, inventory, viewer) -> r.canUse(viewer) ? new UsbSwitchMenu(id, inventory, r) : null,
            Component.translatable(r.drive() ? "gui.gt6modern.hdd_switch" : "gui.gt6modern.usb_switch")));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        var r=runtime(level,pos); if(r==null || r.unreadable()) return ItemInteractionResult.FAIL;
        if(!level.isClientSide && (!r.canUse(player) || !player.mayUseItemAt(pos,hit.getDirection(),stack))) return ItemInteractionResult.FAIL;
        // Base handles actual tool/cover installation first; ordinary stick action has no wear.
        if (!UsbMedia.compatible(stack, UsbMedia.Kind.STICK,0)) return super.useItemOn(stack,state,level,pos,player,hand,hit);
        var cover = SideAttachmentInteractions.useItemOn(stack,level,pos,player,hit);
        if (cover != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) return cover;
        if (!level.isClientSide) {
            r.copyHeld(stack); // Source consumes the click and plays sound even if the selected medium refuses.
            level.playSound(null,pos,net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),net.minecraft.sounds.SoundSource.BLOCKS,1,1);
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block block,BlockPos changed,boolean moving) {
        super.neighborChanged(state,level,pos,block,changed,moving); var r=runtime(level,pos); if(r!=null) r.neighborChanged();
    }
    @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder builder) {
        List<ItemStack> drops=super.getDrops(state,builder);
        if(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineBlockEntity host
                && host.usbSwitch()!=null && host.usbSwitch().unreadable()) {
            for(ItemStack stack:drops) if(stack.is(asItem())) {
                CompoundTag data=UsbMedia.tag(stack); data.put(PORTABLE,host.usbSwitch().save(builder.getLevel().registryAccess()));
                stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
            }
        }
        return drops;
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack) {
        super.setPlacedBy(level,pos,state,placer,stack);
        if(level.isClientSide || !stack.is(asItem())) return;
        var r=runtime(level,pos); CompoundTag data=UsbMedia.tag(stack);
        if(r!=null && data.contains(PORTABLE)) { r.load(data.get(PORTABLE),level.registryAccess()); level.getBlockEntity(pos).setChanged(); }
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving) {
        if(!state.is(replacement.getBlock()) && !level.isClientSide) {
            var r=runtime(level,pos); if(r!=null) for(ItemStack stack:r.takeContentsForRemoval()) Block.popResource(level,pos,stack);
        }
        // Runtime cleared its items exactly once; base owns paid cover drops and BE removal.
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
            List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack,context,lines,flag);
        lines.add(Component.translatable("tooltip.gt6modern.usb_switch"));
    }
}

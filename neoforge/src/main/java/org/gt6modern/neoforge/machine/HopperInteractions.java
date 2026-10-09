// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;

import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.core.machine.tool.ToolItemState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class HopperInteractions {
	private HopperInteractions() {
	}

	static InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity mbe)) {
			return InteractionResult.PASS;
		}
		CatalogHopperRuntime hopper = mbe.hopper();
		if (hopper == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide) {
			return InteractionResult.SUCCESS;
		}
		if (!mbe.canUseStorage(player)) {
			return InteractionResult.PASS;
		}
		ItemStack icon = state.getBlock().asItem().getDefaultInstance();
		Component title = state.getBlock().asItem().getName(icon);
		player.openMenu(new SimpleMenuProvider(
				(id, inventory, p) -> {
					if (!mbe.canUseStorage(p)) {
						return null;
					}
					return (AbstractContainerMenu) new CatalogHopperMenu(id, inventory, hopper);
				},
				title));
		return InteractionResult.SUCCESS;
	}

    static ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        MachineBlockEntity m=level.getBlockEntity(pos) instanceof MachineBlockEntity be?be:null;
        if(m==null||m.hopper()==null)return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(stack.isEmpty()||stack!=player.getItemInHand(hand))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        String action;
        long work;
        if(ToolItemStateAdapter.supportsAction(stack,"screwdriver")){
            action="screwdriver";
            work=200L;
        }
        else if(ToolItemStateAdapter.supportsAction(stack,"monkeywrench")&&!m.hopper().policy().queue()){
            action="monkeywrench";
            work=10000L;
        }
        else if(ToolItemStateAdapter.supportsAction(stack,"softhammer")){
            action="softhammer";
            work=10000L;
        }
        else if(ToolItemStateAdapter.supportsAction(stack,"magnifyingglass")){
            action="magnifyingglass";
            work=1L;
        }
        else if(ToolItemStateAdapter.supportsAction(stack,"wrench")){
            action="wrench";
            work=10000L;
        }
        else{
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if(level.isClientSide){
            return ItemInteractionResult.SUCCESS;
        }
        if(!m.canUseStorage(player)){
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Direction target=null;
        if(action.equals("wrench")){
            target=SensorPanelInteractions.wrenchTarget(hit.getDirection(),hit.getLocation().x-pos.getX(),hit.getLocation().y-pos.getY(),hit.getLocation().z-pos.getZ());
            if(target==null){
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }
        Optional<ToolItemState> prepared=ToolItemStateAdapter.prepareUse(stack,action,work,level.random);
        if(prepared.isEmpty()){
            return ItemInteractionResult.FAIL;
        }
        switch(action){
            case "screwdriver"->m.hopper().stepMode(player.isShiftKeyDown());
            case "monkeywrench"->m.hopper().toggleExactMode();
            case "softhammer"->{
                boolean q=m.hopper().policy().queue();
                m.hopper().setMode(q?64:0);
                if(!q&&m.hopper().policy().exactMode()){
                    m.hopper().toggleExactMode();
                }
            }
            case "wrench"->{
                level.setBlock(pos,state.setValue(CatalogHopperBlock.FACING,target),3);
                m.hopper().blockUpdated();
            }
            default->{
            }
        }
        ToolItemStateAdapter.write(stack,prepared.get());
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        if(player.containerMenu!=player.inventoryMenu){
            player.inventoryMenu.broadcastChanges();
        }
        m.invalidateCapabilities();
        BlockState current = level.getBlockState(pos);
        level.sendBlockUpdated(pos,current,current,3);
        if(!action.equals("wrench")){
            player.displayClientMessage(feedback(m.hopper()),true);
        }
        return ItemInteractionResult.SUCCESS;
    }

    private static Component feedback(CatalogHopperRuntime runtime){
        int mode=runtime.getMode();
        boolean exact=runtime.policy().exactMode();
        if(runtime.policy().queue()){
            return Component.translatable("message.gt6modern.hopper.queue_limit",mode);
        }
        if(mode==0){
            return exact?Component.translatable("message.gt6modern.hopper.one_stack"):Component.translatable("message.gt6modern.hopper.up_to_64");
        }
        return exact?Component.translatable("message.gt6modern.hopper.exact_batch",mode):Component.translatable("message.gt6modern.hopper.divisible_batch",mode);
    }
}

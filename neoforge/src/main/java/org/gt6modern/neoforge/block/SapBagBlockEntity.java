// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** One resin slot and an 8000mB sap tank; collection preflights both outputs. */
public final class SapBagBlockEntity extends BlockEntity {
    private int resin;
    private FluidStack contents = FluidStack.EMPTY;
    public SapBagBlockEntity(BlockPos pos, BlockState state) { super(Gt6BlockEntities.SAP_BAG.get(), pos, state); }
    public static void serverTick(Level level, BlockPos pos, BlockState state, SapBagBlockEntity bag) {
        if (level.isClientSide) return;
        var toward = state.getValue(SapBagBlock.FACING);
        var support = pos.relative(toward);
        if (!level.hasChunkAt(support) || !(level.getBlockEntity(support) instanceof TreeHoleBlockEntity hole)
                || !hole.available(toward.getOpposite())) return;
        var solid = hole.resinItem(); var fluid = hole.resinFluid();
        if (!solid.isEmpty() && bag.resin >= solid.getMaxStackSize()) return;
        if (!fluid.isEmpty() && (bag.contents.getAmount() + fluid.getAmount() > 8000
                || !bag.contents.isEmpty() && !FluidStack.isSameFluidSameComponents(bag.contents, fluid))) return;
        if (solid.isEmpty() && fluid.isEmpty() || !hole.extract(toward.getOpposite())) return;
        if (!solid.isEmpty()) bag.resin++;
        if (!fluid.isEmpty()) bag.contents = fluid.copyWithAmount(bag.contents.getAmount() + fluid.getAmount());
        bag.changed();
    }
    public ItemStack takeResin() {
        if (resin == 0) return ItemStack.EMPTY;
        var result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_12050")), resin);
        resin = 0; changed(); return result;
    }
    public FluidStack fluid() { return contents.copy(); }
    public boolean drain(int amount) {
        if (amount <= 0 || amount > contents.getAmount()) return false;
        contents.shrink(amount); changed(); return true;
    }
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide && !isRemoved()
                && level.getBlockState(worldPosition).is(getBlockState().getBlock())) {
            var state = getBlockState(); boolean full = resin > 0 || !contents.isEmpty();
            if (state.getValue(SapBagBlock.FULL) != full) level.setBlock(worldPosition,
                state.setValue(SapBagBlock.FULL, full), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var data = new CompoundTag(); data.putInt("schema", 1); data.putInt("resin", resin);
        data.put("fluid", contents.saveOptional(registries)); tag.put("gt6modern_sap_bag", data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var data = tag.getCompound("gt6modern_sap_bag");
        if (!data.contains("schema", Tag.TAG_INT) || data.getInt("schema") != 1
                || !data.contains("resin", Tag.TAG_INT) || !data.contains("fluid", Tag.TAG_COMPOUND)) return;
        int count = data.getInt("resin"); if (count < 0 || count > 64) return;
        var encoded = data.getCompound("fluid");
        var decoded = encoded.isEmpty() ? FluidStack.EMPTY : FluidStack.parse(registries, encoded).orElse(null);
        if (decoded == null || decoded.getAmount() > 8000) return;
        if (!decoded.isEmpty()) {
            String path = BuiltInRegistries.FLUID.getKey(decoded.getFluid()).getPath();
            if (!path.equals("maplesap") && !path.equals("rainbowsap") && !path.equals("fluidrubbertreesap")) return;
        }
        resin = count; contents = decoded;
    }
}

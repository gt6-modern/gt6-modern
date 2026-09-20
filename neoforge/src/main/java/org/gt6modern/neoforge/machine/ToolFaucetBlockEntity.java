// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** A stateless routing receiver: the source and final vessel own all material. */
public final class ToolFaucetBlockEntity extends BlockEntity implements ToolMoltenReceiver {
    private boolean autoPull;
    private boolean redstoneUpdatePending;
    public ToolFaucetBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_FAUCET.get(), pos, state);
    }
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
            ToolFaucetBlockEntity faucet) {
        boolean poweredUpdate = faucet.redstoneUpdatePending && !faucet.autoPull
            && level.hasNeighborSignal(pos);
        faucet.redstoneUpdatePending = false;
        if (poweredUpdate || faucet.autoPull && level.getGameTime() % 20 == 5) faucet.transfer();
    }
    public void poweredNeighbourUpdated() {
        redstoneUpdatePending = true;
    }
    public void configure(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
        String action) {
        if (level == null || level.isClientSide) return;
        var stack = player.getItemInHand(hand);
        var prepared = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(stack, action, 10_000, level.random);
        if (prepared.isEmpty()) return;
        autoPull = action.equals("monkeywrench") && !autoPull;
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(stack, prepared.orElseThrow());
        player.getInventory().setChanged();
        setChanged();
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var data = new net.minecraft.nbt.CompoundTag();
        data.putInt("version", 1);
        data.putBoolean("auto_pull", autoPull);
        tag.put("gt6modern_faucet", data);
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var data = tag.getCompound("gt6modern_faucet");
        autoPull = data.getInt("version") == 1 && data.getBoolean("auto_pull");
    }
    public boolean transfer() {
        if (level == null || level.isClientSide) return false;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos sourcePos = worldPosition.relative(facing);
        return level.hasChunkAt(sourcePos)
            && level.getBlockEntity(sourcePos) instanceof ToolSmelteryBlockEntity source
            && source.fillMoldAtSide(this, facing.getOpposite(), facing);
    }
    boolean meltsOnRejectedOffer(MoltenMaterialState material, long temperature, Direction side) {
        if (level == null || level.isClientSide || material == null
            || side != getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) return false;
        var id = org.gt6modern.core.registry.NamespacedId.parse(
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
        var profile = org.gt6modern.core.machine.tool.ToolThermalCatalog.all().get(id);
        if (!profile.acidProof() && org.gt6modern.core.recipe.rule.RuleMaterialProfiles
            .require(material.materialId()).hasProperty("ACID")) return false;
        return temperature > profile.maximumTemperatureKelvin();
    }
    @Override public long fillMold(MoltenMaterialState material, long temperature, Direction side, boolean simulate) {
        if (level == null || level.isClientSide || material == null
            || side != getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) return 0;
        var id = org.gt6modern.core.registry.NamespacedId.parse(
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
        var profile = org.gt6modern.core.machine.tool.ToolThermalCatalog.all().get(id);
        if (!profile.acidProof() && org.gt6modern.core.recipe.rule.RuleMaterialProfiles
            .require(material.materialId()).hasProperty("ACID")) return 0;
        if (!simulate && temperature > profile.maximumTemperatureKelvin()) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,
                net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            level.setBlock(worldPosition, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 1), 3);
            // Source deliberately continues the pour after melting the faucet itself.
        }
        BlockPos target = worldPosition.below();
        if (!level.hasChunkAt(target)) return 0;
        // Intentional platform adaptation: legacy zero is the world's lower build boundary.
        // Keep the strict relation and still inspect the terminal receiver at that boundary.
        while (target.getY() > level.getMinBuildHeight()) {
            var entity = level.getBlockEntity(target);
            if (entity instanceof ToolMoldBlockEntity) break;
            var state = level.getBlockState(target);
            if (!(entity instanceof ToolFaucetBlockEntity) && !state.getCollisionShape(level, target).isEmpty()) break;
            target = target.below();
            if (!level.hasChunkAt(target)) return 0;
        }
        return level.getBlockEntity(target) instanceof ToolMoldBlockEntity mold
            ? mold.fillMold(material, temperature, Direction.UP, simulate) : 0;
    }
}

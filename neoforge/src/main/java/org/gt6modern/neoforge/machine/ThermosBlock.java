// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import com.mojang.serialization.MapCodec;import java.util.List;import net.minecraft.core.BlockPos;import net.minecraft.world.entity.LivingEntity;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.entity.BlockEntity;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.storage.loot.LootParams;import net.minecraft.world.level.storage.loot.parameters.LootContextParams;import net.minecraft.world.phys.shapes.*;import org.gt6modern.core.machine.MachineCatalogEntry;
public final class ThermosBlock extends BaseEntityBlock {
    public static final MapCodec<ThermosBlock> CODEC=simpleCodec(ThermosBlock::new);
    private static final VoxelShape SHAPE=box(4,0,4,12,16,12);
    public ThermosBlock(BlockBehaviour.Properties p){super(p);}
    public ThermosBlock(BlockBehaviour.Properties p,MachineCatalogEntry e){super(p);if(e.legacyId()!=32737)throw new IllegalArgumentException();}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ThermosBlockEntity(p,s);}
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity e,ItemStack i){if(l.getBlockEntity(p) instanceof ThermosBlockEntity t)t.loadFromItem(i);}
    @Override public ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s){ItemStack i=new ItemStack(this);if(l.getBlockEntity(p) instanceof ThermosBlockEntity t)t.writeToItem(i);return i;}
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder b){ItemStack i=new ItemStack(this);if(b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ThermosBlockEntity t)t.writeToItem(i);return List.of(i);}
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level,
        BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof ThermosBlockEntity thermos
            ? DrinkFluidConsumption.interact(thermos.fluidTapTarget(net.minecraft.core.Direction.UP), player) : net.minecraft.world.InteractionResult.PASS;
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state,
        Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
        net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        return FluidContainerToolInteraction.use(level, pos, stack, player, hand);
    }
}

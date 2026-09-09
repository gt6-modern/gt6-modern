// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Generic storage/form block whose material survives placement, saves and drops. */
public final class CatalogMaterialFormBlock extends BaseEntityBlock {
    public static final MapCodec<CatalogMaterialFormBlock> CODEC = simpleCodec(CatalogMaterialFormBlock::new);

    public CatalogMaterialFormBlock(BlockBehaviour.Properties properties) {
        // Material identity lives in BE data, not in the occlusion state cache.
        // A neighbour must remain drawable when this same block holds glass.
        super(properties.noOcclusion());
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatalogMaterialFormBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof CatalogMaterialFormBlockEntity blockEntity) {
            blockEntity.setMaterialId(stack.get(Gt6DataComponents.MATERIAL_ID.get()));
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof CatalogMaterialFormBlockEntity blockEntity
                && blockEntity.materialId() != null) {
            stack.set(Gt6DataComponents.MATERIAL_ID.get(), blockEntity.materialId());
        }
        return stack;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof CatalogMaterialFormBlockEntity materialBlock
                && materialBlock.materialId() != null) {
            stack.set(Gt6DataComponents.MATERIAL_ID.get(), materialBlock.materialId());
        }
        return List.of(stack);
    }
}

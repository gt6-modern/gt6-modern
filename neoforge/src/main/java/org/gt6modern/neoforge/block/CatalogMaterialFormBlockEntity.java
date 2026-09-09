// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Versioned placed-state owner for a catalog material-form block. */
public final class CatalogMaterialFormBlockEntity extends BlockEntity {
    private static final int SCHEMA_VERSION = 1;
    @Nullable
    private String materialId;

    public CatalogMaterialFormBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.CATALOG_MATERIAL_FORM.get(), pos, state);
    }

    @Nullable
    public String materialId() {
        return materialId;
    }

    public void setMaterialId(@Nullable String materialId) {
        this.materialId = materialId;
        setChanged();
        if (level != null) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("schema", SCHEMA_VERSION);
        if (materialId != null) tag.putString("material", materialId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int schema = tag.contains("schema") ? tag.getInt("schema") : SCHEMA_VERSION;
        if (schema != SCHEMA_VERSION) throw new IllegalStateException("Unsupported material-form block schema: " + schema);
        materialId = tag.contains("material") ? tag.getString("material") : null;
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

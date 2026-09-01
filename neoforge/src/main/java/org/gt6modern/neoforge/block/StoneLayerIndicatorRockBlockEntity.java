// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Versioned owner of one immutable material-backed indicator-rock payload. */
public final class StoneLayerIndicatorRockBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_stone_layer_indicator_rock";
    private static final String SCHEMA = "schema";
    private static final String MATERIAL = "material";
    private static final int SCHEMA_VERSION = 1;

    private MaterialId material;

    public StoneLayerIndicatorRockBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.STONE_LAYER_INDICATOR_ROCK.get(), pos, state);
    }

    public Optional<MaterialId> material() {
        return Optional.ofNullable(material);
    }

    /** Initialization is immutable and rejects unavailable rock-form payloads. */
    public boolean initialize(MaterialId candidate) {
        if (!StoneLayerIndicatorRockDrops.supports(candidate)) {
            return false;
        }
        if (material != null && !material.equals(candidate)) {
            return false;
        }
        material = candidate;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    /** Narrow real-NBT seam used by focused persistence tests. */
    public CompoundTag savePersistentData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    /** Malformed or cross-material data is ignored atomically. */
    public void loadPersistentData(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (material == null) {
            return;
        }
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA, SCHEMA_VERSION);
        data.putString(MATERIAL, material.toString());
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag data = tag.getCompound(DATA);
        if (!data.contains(SCHEMA, Tag.TAG_INT)
            || data.getInt(SCHEMA) != SCHEMA_VERSION
            || !data.contains(MATERIAL, Tag.TAG_STRING)) {
            return;
        }
        try {
            MaterialId candidate = MaterialId.parse(data.getString(MATERIAL));
            initialize(candidate);
        } catch (IllegalArgumentException ignored) {
            // Fail closed: retain the already initialized payload, if any.
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return savePersistentData(registries);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        loadPersistentData(tag, registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

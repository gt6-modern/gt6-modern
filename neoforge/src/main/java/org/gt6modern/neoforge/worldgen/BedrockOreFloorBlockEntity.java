// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.BedrockOreFloorState;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Persists the material metadata carried by the two legacy floor-block kinds. */
public final class BedrockOreFloorBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_bedrock_ore_floor";
    private static final String SCHEMA = "schema";
    private static final String MATERIAL = "material";
    private BedrockOreFloorState state;

    public BedrockOreFloorBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BEDROCK_ORE_FLOOR.get(), pos, blockState);
    }

    public BedrockOreFloorState state() {
        return state;
    }

    public void initialize(BedrockOreDefinition definition) {
        state = BedrockOreFloorState.fromDefinition(definition);
        setChanged();
    }

    void initialize(MaterialId material) {
        state = new BedrockOreFloorState(material);
        setChanged();
    }

    /** Narrow real-NBT test seam; production chunk IO uses the same methods. */
    CompoundTag savePersistentData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    /** Narrow real-NBT test seam; malformed data remains fail-closed. */
    void loadPersistentData(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (state == null) {
            return;
        }
        BedrockOreFloorState.Snapshot snapshot = state.snapshot();
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA, snapshot.schemaVersion());
        data.putString(MATERIAL, snapshot.materialId());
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
                || !data.contains(MATERIAL, Tag.TAG_STRING)) {
            return;
        }
        try {
            BedrockOreFloorState loaded = BedrockOreFloorState.restore(
                new BedrockOreFloorState.Snapshot(
                    data.getInt(SCHEMA), data.getString(MATERIAL)
                ),
                activeDefinitions()
            );
            if (state == null || state.material().equals(loaded.material())) {
                state = loaded;
            }
        } catch (IllegalArgumentException ignored) {
            // Invalid or stale identities never retarget an initialized floor block.
        }
    }

    private static List<BedrockOreDefinition> activeDefinitions() {
        List<BedrockOreDefinition> definitions = new ArrayList<>(
            OverworldBedrockOres.catalog().definitions()
        );
        definitions.addAll(NetherBedrockOres.catalog().definitions());
        return definitions;
    }
}

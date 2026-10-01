// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HolderLookup;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * The key-locked dungeon safe (P12-G08 S7, GAP-11 lock half, D-5; pinned
 * legacy {@code 3703e403}, MTE 3010 Key-Locked Safe): a chest-like container
 * whose {@code gt.key} NBT field carries the binding key id.
 *
 * <p>Legacy {@code ITileEntityKeyInteractable} semantics: a blank safe adopts
 * the id of the first key used on it; afterwards only a key carrying the same
 * id opens it. Worldgen binds dungeon safes up front, so only the matching
 * key (hidden in the shelf loot in front of the safe) opens them.</p>
 */
public final class DungeonSafeBlockEntity extends ChestBlockEntity {
    /** Legacy {@code NBT_KEY}; 0 is the unbound (blank) state. */
    public static final String NBT_KEY = "gt.key";

    private long keyId;

    public DungeonSafeBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return Gt6BlockEntities.DUNGEON_SAFE.get();
    }

    public long getKeyId() {
        return keyId;
    }

    public boolean isLocked() {
        return keyId != 0;
    }

    public void setKeyId(long id) {
        this.keyId = id;
        setChanged();
    }

    /**
     * Legacy safe {@code useKey}: a blank safe binds the presented key id,
     * a bound safe only answers its own id. A zero id never binds (the
     * legacy flow never passes a blank key id into a lock).
     */
    public boolean useKey(Player player, long usedKeyId) {
        if (keyId == 0) {
            if (usedKeyId == 0) return false;
            keyId = usedKeyId;
            setChanged();
            return true;
        }
        return keyId == usedKeyId;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong(NBT_KEY, keyId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        keyId = tag.contains(NBT_KEY) ? tag.getLong(NBT_KEY) : 0;
    }
}

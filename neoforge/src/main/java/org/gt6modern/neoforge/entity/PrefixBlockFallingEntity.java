// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.entity.Gt6ArrowSpecs;

/**
 * Prefix falling block: the modern port of {@code PrefixBlockFallingEntity}.
 *
 * <p>Vanilla {@code FallingBlockEntity} already reproduces the legacy landing
 * semantics (place the carried state, restore the BlockEntity tag, drop the
 * stack when the landing spot is occupied). Fall damage is tuned via
 * {@code setHurtsEntities(160, 3200)} so the vanilla
 * {@code min(i * perDistance, max)} formula equals the legacy
 * {@code 80 * min(i * 2, 40)} (TFC_DAMAGE_MULTIPLIER folded in). The legacy
 * over-600-tick drop is reproduced by discarding one tick early with a drop.
 */
public class PrefixBlockFallingEntity extends net.minecraft.world.entity.item.FallingBlockEntity {
    public PrefixBlockFallingEntity(EntityType<? extends PrefixBlockFallingEntity> type, Level level) {
        super(type, level);
    }

    public PrefixBlockFallingEntity(Level level, double x, double y, double z, BlockState state) {
        super(level, x, y, z, state);
        setHurtsEntities(Gt6ArrowSpecs.FALLING_DAMAGE_PER_DISTANCE, Gt6ArrowSpecs.FALLING_MAX_DAMAGE);
    }

    @Override
    public void tick() {
        if (!level().isClientSide
            && time == Gt6ArrowSpecs.FALLING_MAX_LIFETIME_TICKS - 1
            && !isRemoved()) {
            // legacy: drop the payload and die one tick before the vanilla
            // silent discard at 600.
            spawnAtLocation(new ItemStack(blockState.getBlock()));
            discard();
            return;
        }
        super.tick();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // vanilla already persists BlockState + BlockEntityData; nothing extra.
    }
}

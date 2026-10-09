// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Objects;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.Removal;

/**
 * Small one-instance lifecycle owner for a single {@link CatalogMassStorageRuntime}.
 *
 * <p>This is deliberately <em>not</em> a new storage abstraction. It exists only to make the
 * "at most once" removal semantics of one runtime explicit and to keep a stable, already-taken
 * portable-state payload for later decoration of loot that the caller emits.
 *
 * <p>Semantics:
 * <ul>
 *   <li>Before removal, {@link #previewPortableState} is a pure delegate to the runtime and caches
 *       nothing.</li>
 *   <li>{@link #takeDropsForRemoval} performs the real transition exactly once. Afterwards the
 *       runtime state is cleared and this owner exposes the cached portable payload via
 *       {@link #previewPortableState} for consistent later queries.</li>
 *   <li>The cached payload only <em>decorates</em> loot that the caller is already going to emit.
 *       It never guarantees a carrier item, never creates a machine {@link ItemStack}, never
 *       touches the world, and never alters loot tables.</li>
 * </ul>
 */
final class MassStorageRemoval {

    private final CatalogMassStorageRuntime runtime;

    private boolean removed;
    private CompoundTag removedPortable;

    MassStorageRemoval(CatalogMassStorageRuntime runtime) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
    }

    /**
     * Pure preview of the portable state.
     *
     * <p>If removal has already happened, returns a defensive copy of the cached payload. Otherwise
     * delegates directly to the runtime without caching or mutating anything.
     */
    CompoundTag previewPortableState(HolderLookup.Provider registries, boolean explosion) {
        if (this.removed) {
            return this.removedPortable.copy();
        }
        return this.runtime.previewPortableState(registries, explosion);
    }

    /**
     * Performs the one-time removal transition and returns the physical drops the caller should emit.
     *
     * <p>For {@code explosion == false} (ordinary content teardown, including no-loot removal), this
     * calls {@link CatalogMassStorageRuntime#takeForRemoval} exactly once, caches a copy of the
     * returned portable state, and returns the runtime drops.
     *
     * <p>For {@code explosion == true}, this captures the explosion preview, calls
     * {@link CatalogMassStorageRuntime#discardForExplosion()}, and returns an empty list while caching
     * the preview so later queries stay consistent.
     *
     * <p>If removal has already happened, returns {@link List#of()} and does nothing else.
     * {@link #removed} is only set after the underlying operation succeeds.
     */
    List<ItemStack> takeDropsForRemoval(HolderLookup.Provider registries, boolean explosion) {
        return this.takeDropsForRemoval(registries, explosion, (stack, count) -> {
            throw new IllegalStateException("unexpected surplus drop for mass storage removal");
        });
    }

    /**
     * Performs the one-time removal transition, routing any surplus drops to the given sink.
     *
     * <p>For {@code explosion == false}, the sink is passed to the runtime's surplus path and is
     * invoked at most once with any bounded whole surplus before the runtime state is
     * cleared. For {@code explosion == true}, the sink is never used and the explosion preview is
     * cached instead. If the sink throws, {@link #removed} stays false and the runtime is untouched.
     */
    List<ItemStack> takeDropsForRemoval(HolderLookup.Provider registries, boolean explosion,
            java.util.function.ObjIntConsumer<ItemStack> surplusSink) {
        if (this.removed) {
            return List.of();
        }

        List<ItemStack> drops;
        CompoundTag portable;

        if (explosion) {
            portable = this.runtime.previewPortableState(registries, true);
            this.runtime.discardForExplosion();
            drops = List.of();
        } else {
            Removal removal = this.runtime.takeForRemoval(registries, surplusSink);
            portable = removal.portableState();
            drops = removal.drops();
        }

        this.removedPortable = portable.copy();
        this.removed = true;
        return drops;
    }

    /**
     * Whether the one-time removal transition has already been performed.
     */
    boolean removed() {
        return this.removed;
    }
}

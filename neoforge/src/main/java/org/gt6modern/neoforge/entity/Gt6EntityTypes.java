// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Registries;

/** Entity types for the GAP-3 arrow family and the GAP-4 prefix falling block. */
public final class Gt6EntityTypes {
    public static final DeferredHolder<EntityType<?>, EntityType<MaterialArrowEntity>> MATERIAL_ARROW =
        Gt6Registries.ENTITY_TYPES.register("material_arrow",
            () -> EntityType.Builder.<MaterialArrowEntity>of(MaterialArrowEntity::new, MobCategory.MISC)
                .sized(0.5F, 0.5F)
                .clientTrackingRange(4)
                .updateInterval(20)
                .build("material_arrow"));

    public static final DeferredHolder<EntityType<?>, EntityType<PotionArrowEntity>> POTION_ARROW =
        Gt6Registries.ENTITY_TYPES.register("potion_arrow",
            () -> EntityType.Builder.<PotionArrowEntity>of(PotionArrowEntity::new, MobCategory.MISC)
                .sized(0.5F, 0.5F)
                .clientTrackingRange(4)
                .updateInterval(20)
                .build("potion_arrow"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrefixBlockFallingEntity>> FALLING_PREFIX_BLOCK =
        Gt6Registries.ENTITY_TYPES.register("falling_prefix_block",
            () -> EntityType.Builder.<PrefixBlockFallingEntity>of(PrefixBlockFallingEntity::new, MobCategory.MISC)
                .sized(0.98F, 0.98F)
                .clientTrackingRange(10)
                .updateInterval(20)
                .build("falling_prefix_block"));

    /** Forces class initialization so the holders register before binding. */
    public static void bootstrap() {}

    private Gt6EntityTypes() {}
}

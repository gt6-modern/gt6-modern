// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.neoforge.machine.CrusherBlockEntity;

/** Deferred BlockEntity types for the first machine slice. */
public final class Gt6BlockEntities {
    public static final Supplier<BlockEntityType<CrusherBlockEntity>> KINETIC_CRUSHER =
        Gt6Registries.BLOCK_ENTITY_TYPES.register(
            Gt6Blocks.KINETIC_CRUSHER_ID.getPath(),
            () -> new BlockEntityType<>(
                CrusherBlockEntity::new,
                Set.of(Gt6Blocks.KINETIC_CRUSHER.get()),
                null
            )
        );

    private Gt6BlockEntities() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6BlockEntities::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (!Gt6Blocks.KINETIC_CRUSHER_ID.equals(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KINETIC_CRUSHER.get())
            )) {
                throw new IllegalStateException("Kinetic Crusher BlockEntity registry mismatch");
            }
        });
    }
}

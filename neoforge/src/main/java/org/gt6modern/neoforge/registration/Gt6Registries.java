// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.data.Gt6DataGenerators;
import org.gt6modern.neoforge.entity.Gt6EntityTypes;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.Gt6ArrowItems;
import org.gt6modern.neoforge.machine.Gt6MachineCapabilities;
import org.gt6modern.neoforge.recipe.Gt6RecipeSerializers;
import org.gt6modern.neoforge.transport.Gt6TransportCapabilities;
import org.gt6modern.neoforge.tag.Gt6ItemTags;
import org.gt6modern.neoforge.worldgen.Gt6Worldgen;

/** The single attachment point for all GT6 Modern deferred registries. */
public final class Gt6Registries {
    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(Gt6ModernCore.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS =
        DeferredRegister.createBlocks(Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(Registries.ENTITY_TYPE, Gt6ModernCore.MOD_ID);

    private Gt6Registries() {
    }

    public static void register(IEventBus modEventBus) {
        Gt6DataComponents.bootstrap();
        Gt6RecipeSerializers.register(modEventBus);
        Gt6Fluids.register(modEventBus);
        Gt6Worldgen.bootstrap(modEventBus);
        // Block suppliers must exist before their corresponding BlockItems are created.
        Gt6Blocks.bootstrap(modEventBus);
        BedrockIndicatorFlowerBlocks.bootstrap(modEventBus);
        Gt6BlockEntities.bootstrap(modEventBus);
        Gt6Menus.bootstrap();
        Gt6BumbleItems.bootstrap();
        Gt6BumbleCombs.bootstrap();
        Gt6Items.bootstrap(modEventBus);
        // class-init registers the arrow items into ITEMS and the entity
        // types into ENTITY_TYPES before the deferred registers are bound.
        Gt6EntityTypes.bootstrap();
        Gt6ArrowItems.bootstrap();
        org.gt6modern.neoforge.item.DungeonKeyItems.bootstrap();
        Gt6MachineCapabilities.bootstrap(modEventBus);
        Gt6TransportCapabilities.bootstrap(modEventBus);
        Gt6ItemTags.bootstrap();
        Gt6DataGenerators.bootstrap(modEventBus);
        Gt6CreativeTabs.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        MENUS.register(modEventBus);
        DATA_COMPONENT_TYPES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
    }
}

// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.Gt6ModernCore;

/** Generated deferred Item registrations for the approved starter material/form plan. */
public final class Gt6Items {
    private static final Map<ResourceLocation, Supplier<Item>> MATERIAL_FORM_ITEMS =
        registerMaterialFormItems();

    private Gt6Items() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Items::onCommonSetup);
    }

    public static Map<ResourceLocation, Supplier<Item>> materialFormItems() {
        return MATERIAL_FORM_ITEMS;
    }

    private static Map<ResourceLocation, Supplier<Item>> registerMaterialFormItems() {
        Map<ResourceLocation, Supplier<Item>> items = new LinkedHashMap<>();
        for (MaterialFormRegistration registration
                : StarterRegistrationPlan.materialFormItems()) {
            Supplier<Item> item = Gt6Registries.ITEMS.registerSimpleItem(
                registration.itemId().getPath(),
                new Item.Properties()
            );
            Supplier<Item> duplicate = items.putIfAbsent(registration.itemId(), item);
            if (duplicate != null) {
                throw new IllegalStateException(
                    "Duplicate deferred Item registration: " + registration.itemId()
                );
            }
        }
        return Collections.unmodifiableMap(items);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Gt6Items::validateRuntimeRegistry);
    }

    private static void validateRuntimeRegistry() {
        for (Map.Entry<ResourceLocation, Supplier<Item>> entry
                : MATERIAL_FORM_ITEMS.entrySet()) {
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(entry.getValue().get());
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Starter Item registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
        }

        assertAbsent("bronze_ore");
        assertAbsent("bronze_crushed");
    }

    private static void assertAbsent(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            path
        );
        if (BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalStateException("Invalid starter Item was registered: " + id);
        }
    }
}

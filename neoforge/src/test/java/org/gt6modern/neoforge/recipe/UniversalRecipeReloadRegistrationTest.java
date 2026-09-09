// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.junit.jupiter.api.Test;

class UniversalRecipeReloadRegistrationTest {
    @Test
    void everyServerReloadUsesOneCoordinatorForTheThreeRecipeDirectories() throws Exception {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var event = new AddReloadListenerEvent(null, registries);
        Gt6ProcessingRecipes.onAddReloadListener(event);
        assertEquals(1, event.getListeners().size());
        // NeoForge wraps registrations; verify the actual delegate rather than the wrapper name.
        var registered=event.getListeners().getFirst();
        boolean coordinator=registered instanceof CombinedProcessingRecipeReloadListener;
        for(var field:registered.getClass().getDeclaredFields()) {
            if(!net.minecraft.server.packs.resources.PreparableReloadListener.class.isAssignableFrom(field.getType())) continue;
            field.setAccessible(true);
            coordinator |= field.get(registered) instanceof CombinedProcessingRecipeReloadListener;
        }
        assertTrue(coordinator,"The registered reload delegate must be the three-domain coordinator");
    }
}

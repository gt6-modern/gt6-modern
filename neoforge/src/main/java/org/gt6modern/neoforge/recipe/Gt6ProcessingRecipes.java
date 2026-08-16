// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/** Attaches the custom processing-recipe loader to every server data reload. */
public final class Gt6ProcessingRecipes {
    private Gt6ProcessingRecipes() {
    }

    public static void bootstrap() {
        NeoForge.EVENT_BUS.addListener(Gt6ProcessingRecipes::onAddReloadListener);
    }

    private static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new ProcessingRecipeReloadListener());
        event.addListener(new FluidProcessingRecipeReloadListener());
    }
}

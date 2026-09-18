// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.lang.ref.WeakReference;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** One tag-ready lifecycle for managed processing domains and subsequent native edits. */
@EventBusSubscriber(modid = "gt6modern")
public final class NativeRecipeEditBootstrap {
    private static volatile WeakReference<RecipeManager> published = new WeakReference<>(null);
    private NativeRecipeEditBootstrap() {}

    @SubscribeEvent public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) publishTagsUpdated(server);
    }

    @SubscribeEvent public static void onServerStarted(ServerStartedEvent event) {
        // Initial tag binding precedes world construction; source matches require a real Level.
        publishServerStarted(event.getServer());
    }

    static void publishTagsUpdated(MinecraftServer server) {
        publish(server, false);
    }

    static void publishServerStarted(MinecraftServer server) {
        publish(server, true);
    }

    private static void publish(MinecraftServer server, boolean deduplicateManager) {
        var level = server.getLevel(Level.OVERWORLD);
        if (level == null) return;
        var manager = server.getRecipeManager();
        if (deduplicateManager && published.get() == manager) return;
        var preparedBooks = OreDictionaryBookRegistry.prepare(level.registryAccess());
        UniversalProcessingRecipeManager.instance().refreshTagDomains(level.registryAccess());
        OreDictionaryBookRegistry.publish(preparedBooks);
        // Failure propagates to the initiating load/reload. apply stages on this manager and
        // leaves its pre-edit snapshot intact; it never restores old resources or old tags.
        // Processing and native publication are separate transactions: a native failure does
        // not undo a successful processing-domain refresh or the server's new tag snapshot.
        NativeRecipeEdits.applyRegisteredDomains(manager, level);
        published = new WeakReference<>(manager);
    }
}

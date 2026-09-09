// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.gt6modern.core.worldgen.CustomWorldgenSlotConfig;

/** Server data-pack reload surface for the reviewed TSV custom-slot format. */
public final class CustomWorldgenReloadListener extends SimplePreparableReloadListener<String> {
    public static final ResourceLocation CONFIG_RESOURCE =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "worldgen/custom_slots.tsv");

    public static void bootstrap() {
        NeoForge.EVENT_BUS.addListener(CustomWorldgenReloadListener::register);
    }

    private static void register(AddReloadListenerEvent event) {
        event.addListener(new CustomWorldgenReloadListener());
    }

    @Override
    protected String prepare(ResourceManager resources, ProfilerFiller profiler) {
        var resource = resources.getResource(CONFIG_RESOURCE);
        if (resource.isEmpty()) return CustomWorldgenSlotConfig.emptyTemplate();
        try (var input = resource.orElseThrow().open()) {
            byte[] bytes = input.readNBytes(CustomWorldgenSlotConfig.MAX_CONFIG_BYTES + 1);
            if (bytes.length > CustomWorldgenSlotConfig.MAX_CONFIG_BYTES)
                throw new IllegalArgumentException("Custom worldgen configuration exceeds its byte limit");
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Unable to read " + CONFIG_RESOURCE, exception);
        }
    }

    @Override
    protected void apply(String source, ResourceManager resources, ProfilerFiller profiler) {
        CustomWorldgenRuntime.instance().reload(source);
    }
}

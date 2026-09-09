// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Reads all recipe directories off-side and publishes them as one validated generation. */
public final class CombinedProcessingRecipeReloadListener
        extends SimplePreparableReloadListener<CombinedProcessingRecipeReloadListener.Prepared> {
    private final HolderLookup.Provider registries;
    public CombinedProcessingRecipeReloadListener(HolderLookup.Provider registries) {
        this.registries=java.util.Objects.requireNonNull(registries);
    }
    @Override protected Prepared prepare(ResourceManager resources, ProfilerFiller profiler) {
        return new Prepared(read(resources,ProcessingRecipeReloadListener.DIRECTORY),
            read(resources,FluidProcessingRecipeReloadListener.DIRECTORY),
            read(resources,UniversalProcessingRecipeReloadListener.DIRECTORY));
    }
    @Override protected void apply(Prepared prepared, ResourceManager resources, ProfilerFiller profiler) {
        Gt6ProcessingRecipes.reload(ProcessingRecipeManager.instance(),FluidProcessingRecipeManager.instance(),
            UniversalProcessingRecipeManager.instance(),registries,prepared.materials(),prepared.fluids(),prepared.universal());
    }
    private static Map<ResourceLocation,JsonElement> read(ResourceManager resources,String directory) {
        var result=new TreeMap<ResourceLocation,JsonElement>();
        String prefix=directory+"/";
        for(var entry:resources.listResources(directory,path->path.getPath().endsWith(".json")).entrySet()) {
            var file=entry.getKey();
            String path=file.getPath();
            if(!path.startsWith(prefix)) throw new IllegalArgumentException("Recipe resource outside directory: "+file);
            var id=ResourceLocation.fromNamespaceAndPath(file.getNamespace(),path.substring(prefix.length(),path.length()-5));
            try(var reader=entry.getValue().openAsReader()) {
                if(result.put(id,JsonParser.parseReader(reader))!=null)
                    throw new IllegalArgumentException("Duplicate recipe resource: "+id);
            } catch(IOException failure) {
                throw new IllegalArgumentException("Cannot read recipe resource "+file,failure);
            }
        }
        return Map.copyOf(result);
    }
    record Prepared(Map<ResourceLocation,JsonElement> materials,Map<ResourceLocation,JsonElement> fluids,
            Map<ResourceLocation,JsonElement> universal) {}
}

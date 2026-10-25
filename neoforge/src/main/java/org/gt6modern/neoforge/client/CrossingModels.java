// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Source GLOWING tool crossings (1878 Fiery Steel, 1892 Octine) draw their shell through
 * {@code BlockTextureDefault.get(..., glowing)}, which lights the material's solid block texture.
 * The tinted base pass is lit through the shared reload-owned wrapper that already serves the
 * GLOWING furniture families; the untinted overlay pass keeps ambient light there, matching the
 * source's single glowing texture. Non-GLOWING crossings are never wrapped.
 */
public final class CrossingModels {
    private CrossingModels() { }

    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        Gt6Blocks.machineBlocks().forEach((id, holder) -> {
            if (!(holder.get() instanceof MachineBlock block)) return;
            if (!glowing(block.entry())) return;
            MaterialLockerModels.installGlowingBlock(models, holder.get(), id);
        });
    }

    /** Same namespaced-id precondition as the tint and model paths: no id means no material query. */
    static boolean glowing(MachineCatalogEntry entry) {
        if (entry == null || !entry.legacyClass().equals("MultiTileEntityCrossing")) return false;
        String material = entry.materialId();
        if (material == null || material.indexOf(':') <= 0) return false;
        return RuleMaterialProfiles.require(MaterialId.parse(material)).hasProperty("GLOWING");
    }
}

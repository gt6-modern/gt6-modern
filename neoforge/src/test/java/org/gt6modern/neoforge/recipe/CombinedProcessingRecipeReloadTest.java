// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.*;
import org.junit.jupiter.api.Test;

class CombinedProcessingRecipeReloadTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void laterUniversalParseFailureKeepsAllThreePublishedRecipeViews() { verifyFailure(false); }
    @Test void crossDomainCollisionKeepsAllThreePublishedRecipeViews() { verifyFailure(true); }
    private static void verifyFailure(boolean collision) {
        var materials=new ProcessingRecipeManager();
        var fluids=new FluidProcessingRecipeManager();
        var manager=new UniversalProcessingRecipeManager(materials,fluids);
        var initial=StarterProcessingRecipes.IRON_ORE;
        var fluid=StarterFluidProcessingRecipes.MOLTEN_BRONZE;
        var universalId=ResourceLocation.parse("gt6modern:test/combined_reload");
        // Gravel is no longer isolated: the legitimate F04 vanilla-fixed gravel->flint mortar
        // catalog (source_0681) wins deterministic ordering, so this fixture uses the
        // non-gameplay barrier item, which no baseline registered catalog matches.
        var barrier=new ItemStackRecipeAdapter().toRecipeInput(new net.minecraft.world.item.ItemStack(
            net.minecraft.world.item.Items.BARRIER,2),REGISTRIES).orElseThrow();
        assertTrue(new UniversalProcessingRecipeManager(materials,fluids).index(REGISTRIES).find(
            StarterRecipeMaps.MORTAR,List.of(barrier),List.of(),
            org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH,16).isEmpty(),
            "baseline catalog must not match a barrier mortar input");
        var json=JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:mortar",
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:barrier"},"count":2}],
             "outputs":[{"item":"minecraft:flint","count":1}],
             "duration_ticks":16,"energy_type":"gt6modern:kinetic_push","energy_units_per_tick":16}
            """);
        Gt6ProcessingRecipes.reload(materials,fluids,manager,REGISTRIES,
            Map.of(ResourceLocation.parse(initial.id().toString()),ProcessingRecipeJson.encode(initial)),
            Map.of(ResourceLocation.parse(fluid.id().toString()),FluidProcessingRecipeJson.encode(fluid)),Map.of(universalId,json));
        assertEquals(List.of(initial),materials.recipes());
        assertEquals(List.of(fluid),fluids.recipes());
        var before=manager.index(REGISTRIES);
        assertEquals(RecipeId.parse(universalId.toString()),before.find(StarterRecipeMaps.MORTAR,List.of(barrier),
            List.of(),org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH,16).orElseThrow().recipe().id());
        var oldMaterialIndex=materials.index();
        var oldFluidIndex=fluids.index();
        var changed=StarterProcessingRecipes.COPPER_ORE;
        var nextUniversal=collision ? Map.of(ResourceLocation.parse(changed.id().toString()),json)
            : Map.of(universalId,JsonParser.parseString("{}"));
        assertThrows(IllegalArgumentException.class,()->Gt6ProcessingRecipes.reload(materials,fluids,manager,REGISTRIES,
            Map.of(ResourceLocation.parse(changed.id().toString()),ProcessingRecipeJson.encode(changed)),Map.of(),nextUniversal));
        assertSame(oldMaterialIndex,materials.index());
        assertSame(oldFluidIndex,fluids.index());
        assertSame(before,manager.index(REGISTRIES));
    }
}

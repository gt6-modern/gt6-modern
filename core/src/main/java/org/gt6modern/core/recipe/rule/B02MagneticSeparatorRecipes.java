// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Pinned Loader_Recipes_Ores.java L51: tiny SluiceSand only. */
public final class B02MagneticSeparatorRecipes {
    private B02MagneticSeparatorRecipes() {}

    private static final List<UniversalProcessingRecipe> ALL=List.of(tinySluiceSand());

    public static List<UniversalProcessingRecipe> all(){return ALL;}

    private static UniversalProcessingRecipe tinySluiceSand(){
        var input=tiny("sluice_sand",1);
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("b02/magnetic_separator/source_0051/sluice_sand_tiny"),
            StarterRecipeMaps.MAGNETIC_SEPARATOR,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(),input.components()),1)),
            List.of(tiny("stone",1),tiny("iron",2),tiny("neodymium",1),tiny("nickel",1),tiny("cobalt",1),tiny("manganese",1)),
            List.of(9640,72,72,72,72,72),List.of(),List.of(),16,
            new EnergyRequirement(EnergyTypeId.gt6Modern("mu"),16),0,new RecipeFlags(false,true,true));
    }

    private static RecipeItemStack tiny(String material,int count){
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),"dust_tiny",count).orElseThrow();
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02MiddleFinishedCircuitSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void finitePinnedSourceLinesAndPhysicalForms() throws Exception {
        assertEquals("3703e40308c8c030763fd6297dea8b210d2a77b1",B02AdvancedManufacturingRecipes.LEGACY_COMMIT);
        var source=Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/gregtech/items/MultiItemTechnological.java"));
        at(source,560,"IL.Circuit_Plate_Platinum","addItem(30006");
        at(source,586,"IL.Circuit_Part_Elite","addItem(30104");
        at(source,588,"IL.Circuit_Part_Ultimate","addItem(30106");
        at(source,654,"IL.Circuit_Board_Elite","addItem(30204");
        at(source,656,"IL.Circuit_Board_Ultimate","addItem(30206");
        at(source,702,"IL.Circuit_Advanced","addItem(30303");
        at(source,703,"IL.Circuit_Elite","addItem(30304");
        at(source,704,"IL.Circuit_Master","addItem(30305");
        at(source,705,"IL.Circuit_Ultimate","addItem(30306");
        at(source,613,"RM.Press.addRecipeX","16, 16","OP.wireFine.mat(MT.Au","OP.wireFine.mat(MT.Signalum, 1)",
            "OP.plateGemTiny.mat(MT.RedstoneAlloy, 1)","IL.Circuit_Part_Elite");
        at(source,689,"RM.Press.addRecipe2","16, 64","IL.Circuit_Plate_Platinum","IL.Circuit_Part_Elite      .get(4)",
            "IL.Circuit_Board_Elite");
        at(source,730,"RM.Bath.addRecipe1","0, 64","IL.Circuit_Board_Elite","MT.Sn              .liquid(U2, T)","IL.Circuit_Advanced");
        at(source,731,"RM.Bath.addRecipe1","0, 64","IL.Circuit_Board_Elite","MT.SolderingAlloy  .liquid(U2, T)","IL.Circuit_Elite");
        at(source,736,"RM.Bath.addRecipe1","0, 64","IL.Circuit_Board_Ultimate","MT.Sn              .liquid(U2, T)","IL.Circuit_Master");
        at(source,616,"MT.Pt","MT.RedstoneAlloy","IL.Circuit_Part_Ultimate");
        at(source,691,"IL.Circuit_Part_Ultimate   .get(4)","IL.Circuit_Board_Ultimate");
        at(source,737,"IL.Circuit_Board_Ultimate","MT.SolderingAlloy","IL.Circuit_Ultimate");
        // These other alternatives are source-valid, not global negative recipes. This scope does not add them.
        at(source,729,"IL.Circuit_Board_Elite","MT.Pb","IL.Circuit_Good");
        at(source,735,"IL.Circuit_Board_Ultimate","MT.Pb","IL.Circuit_Elite");
        for(var material:List.of("gold","signalum","platinum"))
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),"wire_fine",1).isPresent(),material);
        assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("redstone_alloy"),"plate_gem_tiny",1).isPresent());
        for(var material:List.of("silicon","germanium"))
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),"plate_gem_tiny",1).isEmpty(),material);
        var lines=Set.of(613,689,730,731,736);
        for(int line:lines){
            var matches=B02AdvancedManufacturingRecipes.all().stream().filter(r->r.id().value().path()
                .contains("source_%04d/".formatted(line))).toList();
            assertEquals(1,matches.size());
            if(line>=730){
                var fluid=matches.getFirst().fluidInputs().getFirst();
                assertEquals(72,fluid.amountMb());
                assertEquals(FluidId.gt6Modern(line==731?"molten_soldering_alloy":"molten_tin"),fluid.fluidId());
            }
        }
        for(int excluded:List.of(611,612,614,615,688,690,729,732,733,734,735))
            assertTrue(B02AdvancedManufacturingRecipes.all().stream().noneMatch(r->r.id().value().path()
                .contains("source_%04d/".formatted(excluded))));
    }
    private static void at(List<String> source,int line,String... tokens){
        for(String token:tokens)assertTrue(source.get(line-1).contains(token),"L"+line+" "+token);
    }
}

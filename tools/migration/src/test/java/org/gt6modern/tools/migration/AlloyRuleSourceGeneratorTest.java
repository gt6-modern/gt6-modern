// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.junit.jupiter.api.Test;

class AlloyRuleSourceGeneratorTest {
    @Test
    void declarationAndAdditionalRecipePreserveUnitsDividerAndSourceOrder() {
        String source = "Bronze = alloy(0).uumAloy(0, Cu, 3*U, Sn, 1*U);\n"
            + "Bronze.addAlloyingRecipe(new OreDictConfigurationComponent(4, "
            + "OM.stack(AnnealedCopper, 3*U), OM.stack(Sn, U)));\n"
            + "// Bronze.addAlloyingRecipe(new OreDictConfigurationComponent(9));\n";
        String[] rows = AlloyRuleSourceGenerator.project(source, MaterialCatalog.loadDefault()).split("\n");
        assertEquals(3, rows.length);
        assertEquals("schemaVersion\t1", rows[0]);
        assertEquals("gt6modern:bronze\t4\t1\tgt6modern:copper="
            + 3 * MaterialAmount.UNITS_PER_WHOLE + ";gt6modern:tin="
            + MaterialAmount.UNITS_PER_WHOLE, rows[1]);
        assertTrue(rows[2].startsWith("gt6modern:bronze\t4\t2\t"));
        assertTrue(rows[2].contains("gt6modern:annealed_copper=" + 3 * MaterialAmount.UNITS_PER_WHOLE));
    }

    @Test
    void unsupportedConfigurationFailsInsteadOfDisappearing() {
        assertThrows(IllegalArgumentException.class, () -> AlloyRuleSourceGenerator.project(
            "Bronze.addAlloyingRecipe(customConfiguration());", MaterialCatalog.loadDefault()));
    }

    @Test
    void glowstoneLoopBindsItsVariableAndKeepsBothBodyCallsPerMember() {
        String source = "for (OreDictMaterial tMat : ANY.Glowstone.mToThis) if (tMat != Glowstone) {\n"
            + "EnergeticAlloy.addAlloyingRecipe(new OreDictConfigurationComponent(1, "
            + "OM.stack(InductiveAlloy, 2*U), OM.stack(tMat, U)));\n"
            + "Lumium.addAlloyingRecipe(new OreDictConfigurationComponent(4, "
            + "OM.stack(Sn, 3*U), OM.stack(Ag, U), OM.stack(tMat, 4*U)));\n}\n";
        var rows = AlloyRuleSourceGenerator.project(source, MaterialCatalog.loadDefault()).lines().skip(1).toList();
        // Source MT1544-1550: seven glowstone materials, excluding plain Glowstone.
        assertEquals(12, rows.size());
        for (int index = 0; index < rows.size(); index += 2) {
            String[] first = rows.get(index).split("\t");
            String[] second = rows.get(index + 1).split("\t");
            assertEquals("2", first[2]);
            assertEquals("3", second[2]);
            String firstMember = first[3].substring(first[3].lastIndexOf(';') + 1).split("=")[0];
            String secondMember = second[3].substring(second[3].lastIndexOf(';') + 1).split("=")[0];
            assertEquals(firstMember, secondMember);
            assertTrue(!firstMember.equals("gt6modern:glowstone"));
        }
    }
}

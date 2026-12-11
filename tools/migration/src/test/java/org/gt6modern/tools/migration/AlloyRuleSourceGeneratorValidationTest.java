// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link AlloyRuleSourceGenerator}'s rejection and derivation paths, which the
 * three projection tests do not exercise. */
class AlloyRuleSourceGeneratorValidationTest {
    private static String project(String source) {
        return AlloyRuleSourceGenerator.project(source, MaterialCatalog.loadDefault());
    }

    @Test
    void zeroDividerIsDerivedFromTheTotalAcrossEveryComponent() {
        String row = project("Bronze = alloy(0).uumAloy(0, Cu, 3*U, Sn, 1*U);\n").split("\n")[1];
        String[] fields = row.split("\t");
        assertEquals("gt6modern:bronze", fields[0]);
        // Divider 0 means "total units over all components": 3*U + 1*U = 4 whole units.
        // An implementation that used only the first component (3) would fail here.
        assertEquals("4", fields[1], "divider 0 means total units / one whole, summed over all components");
        assertEquals("gt6modern:copper=" + 3 * MaterialAmount.UNITS_PER_WHOLE
            + ";gt6modern:tin=" + MaterialAmount.UNITS_PER_WHOLE, fields[3],
            "each component keeps its own projected quantity");
    }

    @Test
    void sourceWithoutAlloysIsRejected() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> project("// no alloy declarations here\n"));
        assertTrue(failure.getMessage().contains("No alloy configurations found"), failure.getMessage());
    }

    @Test
    void unsupportedAmountExpressionIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> project("Bronze = alloy(0).uumAloy(0, Cu, U*2);\n"));
        assertTrue(failure.getMessage().contains("Unsupported exact alloy amount"), failure.getMessage());
    }

    @Test
    void unresolvedMaterialIsRejected() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> project("Bronze = alloy(0).uumAloy(0, NotAMaterial, U);\n"));
        assertTrue(failure.getMessage().contains("Unresolved alloy material"), failure.getMessage());
    }

    @Test
    void extraRecipeWithANonStackComponentIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> project("Bronze.addAlloyingRecipe(new OreDictConfigurationComponent(1, Cu));\n"));
        assertTrue(failure.getMessage().contains("Unprojected alloy call"), failure.getMessage());
    }

    @Test
    void unterminatedMemberLoopIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> project("for (OreDictMaterial tMat : ANY.Glowstone.mToThis) if (tMat != Glowstone) {\n"
                        + "EnergeticAlloy.addAlloyingRecipe(new OreDictConfigurationComponent(1, OM.stack(tMat, U)));\n"));
        assertTrue(failure.getMessage().contains("Unprojected alloy call"), failure.getMessage());
        assertTrue(failure.getMessage().contains("MT.java:1"),
                "the unterminated loop header itself is reported, not its body: " + failure.getMessage());
    }
}

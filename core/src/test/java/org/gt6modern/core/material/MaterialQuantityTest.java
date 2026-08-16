// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.junit.jupiter.api.Test;

class MaterialQuantityTest {
    @Test
    void exactMaterialAmountArithmeticIsChecked() {
        MaterialAmount quarter = MaterialAmount.ofWholeFraction(1, 4);
        MaterialAmount threeQuarters = MaterialAmount.ofWholeFraction(3, 4);

        assertEquals(MaterialAmount.ONE_WHOLE, quarter.plus(threeQuarters));
        assertEquals(threeQuarters, MaterialAmount.ONE_WHOLE.minus(quarter));
        assertEquals(MaterialAmount.ONE_WHOLE, quarter.times(4));
        assertTrue(quarter.compareTo(threeQuarters) < 0);

        assertThrows(IllegalArgumentException.class, () -> new MaterialAmount(-1));
        assertThrows(IllegalArgumentException.class, () -> quarter.minus(threeQuarters));
        assertThrows(IllegalArgumentException.class, () -> MaterialAmount.ofWholeFraction(1, 17));
        assertThrows(
            ArithmeticException.class,
            () -> new MaterialAmount(Long.MAX_VALUE).plus(new MaterialAmount(1))
        );
        assertThrows(
            ArithmeticException.class,
            () -> new MaterialAmount(Long.MAX_VALUE).times(2)
        );
    }

    @Test
    void materialStacksCannotMixIdentities() {
        MaterialStack copper = new MaterialStack(
            StarterMaterials.COPPER_ID,
            MaterialAmount.ONE_WHOLE
        );
        MaterialStack tin = new MaterialStack(
            StarterMaterials.TIN_ID,
            MaterialAmount.ONE_WHOLE
        );

        assertEquals(
            MaterialAmount.ofWholeFraction(2, 1),
            copper.plus(copper).amount()
        );
        assertThrows(IllegalArgumentException.class, () -> copper.plus(tin));
    }

    @Test
    void starterFormConversionsAreExact() {
        MaterialFormStack dust = stack(StarterMaterialForms.DUST, 1);
        MaterialFormStack nuggets = stack(StarterMaterialForms.NUGGET, 9);
        MaterialFormStack crushed = stack(StarterMaterialForms.CRUSHED, 8);

        assertEquals(9, dust.convertExactly(StarterMaterialForms.TINY_DUST).itemCount());
        assertEquals(1, nuggets.convertExactly(StarterMaterialForms.INGOT).itemCount());
        assertEquals(9, crushed.convertExactly(StarterMaterialForms.DUST).itemCount());
        assertEquals(
            MaterialAmount.ofWholeFraction(9, 1),
            crushed.requireMaterialContent().amount()
        );
    }

    @Test
    void unknownAndFractionalConversionsFailInsteadOfRounding() {
        MaterialFormStack ore = stack(StarterMaterialForms.ORE, 1);
        MaterialFormStack smallDust = stack(StarterMaterialForms.SMALL_DUST, 1);

        assertThrows(IllegalStateException.class, ore::requireMaterialContent);
        assertThrows(
            IllegalArgumentException.class,
            () -> smallDust.convertExactly(StarterMaterialForms.TINY_DUST)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new MaterialFormStack(
                new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.INGOT),
                0
            )
        );
    }

    private static MaterialFormStack stack(
        org.gt6modern.core.form.MaterialForm form,
        long count
    ) {
        return new MaterialFormStack(
            new MaterialFormVariant(StarterMaterials.IRON, form),
            count
        );
    }
}

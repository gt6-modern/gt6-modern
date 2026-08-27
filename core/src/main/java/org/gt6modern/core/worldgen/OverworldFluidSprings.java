// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;

/**
 * T127G task 9 (D096): the seven Overworld {@code WorldgenFluidSpring}
 * registrations (Loader_Worldgen.java L782-L788, the GEN_OVERWORLD family;
 * the nine other-dimension springs L789-L797 stay PHASE_13).
 *
 * <p>Values are the legacy constructor arguments verbatim: probability,
 * indicator type, and the spring-fluid payload amount. Fluid identities
 * resolve through the T127C complete fluid catalog - the oil family keeps
 * the catalog's modern ids (legacy-name resolution precedent), geothermal
 * water is {@code watergeothermal}, natural gas is {@code gas_natural_gas}
 * and lava is the vanilla fluid. The body block is the fluid's own modern
 * registered source block (legacy placed the GT fluid block; lava uses the
 * vanilla block). The legacy infinite-source config gates
 * ({@code GenerateInfiniteOilSources}/{@code GenerateInfiniteGasSources})
 * only zero the TE payload - the body always generates - so the payload
 * carries the default-on values consumed by the D106 generated source.</p>
 */
public final class OverworldFluidSprings {
    private static final List<FluidSpringDefinition> SPRINGS = List.of(
        // L782 overworld.fluid.oil.extraheavy (OilExtraHeavy, 15, 400, 2,
        // Oil_ExtraHeavy 6000)
        spring("overworld.fluid.oil.extraheavy", 400,
            FluidId.gt6Modern("liquid_extra_heavy_oil"), 6000, 2),
        // L783 overworld.fluid.oil.heavy (OilHeavy, 15, 400, 2,
        // Oil_Heavy 6000)
        spring("overworld.fluid.oil.heavy", 400,
            FluidId.gt6Modern("liquid_heavy_oil"), 6000, 2),
        // L784 overworld.fluid.oil.medium (OilMedium, 15, 400, 2,
        // Oil_Medium 6000)
        spring("overworld.fluid.oil.medium", 400,
            FluidId.gt6Modern("liquid_medium_oil"), 6000, 2),
        // L785 overworld.fluid.oil.light (OilLight, 15, 400, 2,
        // Oil_Light 6000)
        spring("overworld.fluid.oil.light", 400,
            FluidId.gt6Modern("liquid_light_oil"), 6000, 2),
        // L786 overworld.fluid.gas.natural (GasNatural, 15, 200, 1,
        // Gas_Natural 3000)
        spring("overworld.fluid.gas.natural", 200,
            FluidId.gt6Modern("gas_natural_gas"), 3000, 1),
        // L787 overworld.fluid.water (WaterGeothermal, 15, 100, 3,
        // Water_Geothermal 500)
        spring("overworld.fluid.water", 100,
            FluidId.gt6Modern("watergeothermal"), 500, 3),
        // L788 overworld.fluid.lava (Blocks.lava, 0, 200, 1, Lava 1000)
        // [fix-round I-1: indicator is the legacy 1 (yellow/brown grass),
        // not 0 - WorldgenFluidSpring constructor order L51]
        spring("overworld.fluid.lava", 200,
            new FluidId("minecraft", "lava"), 1000, 1)
    );

    private OverworldFluidSprings() {
    }

    public static List<FluidSpringDefinition> springs() {
        return SPRINGS;
    }

    private static FluidSpringDefinition spring(
        String springId,
        int probability,
        FluidId bodyAndSpringFluid,
        long springAmountMb,
        int indicatorType
    ) {
        // The body block is the fluid's own source block: GT-owned fluids
        // register gt6modern:<path> LiquidBlocks in this batch; the vanilla
        // lava spring uses the vanilla block.
        return new FluidSpringDefinition(
            springId,
            probability,
            bodyAndSpringFluid,
            bodyAndSpringFluid.value(),
            bodyAndSpringFluid,
            springAmountMb,
            indicatorType
        );
    }

    static {
        Set<String> ids = new HashSet<>();
        for (FluidSpringDefinition spring : SPRINGS) {
            if (!ids.add(spring.springId())) {
                throw new IllegalStateException(
                    "Duplicate fluid spring id: " + spring.springId()
                );
            }
        }
    }
}

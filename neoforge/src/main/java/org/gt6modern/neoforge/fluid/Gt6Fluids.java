// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Platform fluid registrations for the first deliberately narrow water/steam slice. */
public final class Gt6Fluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(BuiltInRegistries.FLUID, Gt6ModernCore.MOD_ID);

    public static final Supplier<FluidType> STEAM_TYPE = FLUID_TYPES.register(
        "steam",
        () -> new FluidType(
            FluidType.Properties.create()
                .descriptionId("fluid_type.gt6modern.steam")
                .density(-100)
                .temperature(373)
                .viscosity(200)
                .canDrown(false)
                .canSwim(false)
                .canPushEntity(false)
                .pathType(null)
                .adjacentPathType(null)
        )
    );
    public static final Supplier<Fluid> STEAM = FLUIDS.register(
        "steam",
        () -> new BaseFlowingFluid.Source(properties())
    );
    public static final Supplier<Fluid> FLOWING_STEAM = FLUIDS.register(
        "flowing_steam",
        () -> new BaseFlowingFluid.Flowing(properties())
    );

    private Gt6Fluids() {
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(STEAM_TYPE, STEAM, FLOWING_STEAM)
            .bucket(Gt6Items.STEAM_BUCKET)
            .slopeFindDistance(1)
            .levelDecreasePerBlock(1)
            .tickRate(5);
    }
}

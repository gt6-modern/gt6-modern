// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.StarterFluidDefinitions;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Platform registrations for the deliberately narrow Phase 6 fluid catalog. */
public final class Gt6Fluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(BuiltInRegistries.FLUID, Gt6ModernCore.MOD_ID);

    private static final RegisteredFluid STEAM_REGISTRATION = register(
        StarterFluidDefinitions.STEAM,
        -100,
        200,
        () -> Gt6Items.STEAM_BUCKET.get()
    );
    private static final RegisteredFluid DISTILLED_WATER_REGISTRATION = register(
        StarterFluidDefinitions.DISTILLED_WATER,
        1_000,
        1_000,
        () -> Gt6Items.DISTILLED_WATER_BUCKET.get()
    );
    private static final RegisteredFluid MOLTEN_COPPER_REGISTRATION = register(
        StarterFluidDefinitions.MOLTEN_COPPER,
        3_000,
        6_000,
        () -> Gt6Items.MOLTEN_COPPER_BUCKET.get()
    );
    private static final RegisteredFluid MOLTEN_TIN_REGISTRATION = register(
        StarterFluidDefinitions.MOLTEN_TIN,
        3_000,
        6_000,
        () -> Gt6Items.MOLTEN_TIN_BUCKET.get()
    );
    private static final RegisteredFluid MOLTEN_BRONZE_REGISTRATION = register(
        StarterFluidDefinitions.MOLTEN_BRONZE,
        3_000,
        6_000,
        () -> Gt6Items.MOLTEN_BRONZE_BUCKET.get()
    );

    public static final Supplier<FluidType> STEAM_TYPE = STEAM_REGISTRATION.type();
    public static final Supplier<Fluid> STEAM = STEAM_REGISTRATION.source();
    public static final Supplier<Fluid> FLOWING_STEAM = STEAM_REGISTRATION.flowing();
    public static final Supplier<Fluid> DISTILLED_WATER = DISTILLED_WATER_REGISTRATION.source();
    public static final Supplier<Fluid> MOLTEN_COPPER = MOLTEN_COPPER_REGISTRATION.source();
    public static final Supplier<Fluid> MOLTEN_TIN = MOLTEN_TIN_REGISTRATION.source();
    public static final Supplier<Fluid> MOLTEN_BRONZE = MOLTEN_BRONZE_REGISTRATION.source();

    private Gt6Fluids() {
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }

    private static RegisteredFluid register(
        FluidDefinition definition,
        int density,
        int viscosity,
        Supplier<? extends Item> bucket
    ) {
        return new RegisteredFluid(definition, density, viscosity, bucket);
    }

    private static final class RegisteredFluid {
        private final FluidDefinition definition;
        private final int density;
        private final int viscosity;
        private final Supplier<? extends Item> bucket;
        private final Supplier<FluidType> type;
        private final Supplier<Fluid> source;
        private final Supplier<Fluid> flowing;

        private RegisteredFluid(
            FluidDefinition definition,
            int density,
            int viscosity,
            Supplier<? extends Item> bucket
        ) {
            this.definition = definition;
            this.density = density;
            this.viscosity = viscosity;
            this.bucket = bucket;
            String path = definition.id().value().path();
            type = FLUID_TYPES.register(path, this::createType);
            source = FLUIDS.register(path, () -> new BaseFlowingFluid.Source(properties()));
            flowing = FLUIDS.register(
                "flowing_" + path,
                () -> new BaseFlowingFluid.Flowing(properties())
            );
        }

        private FluidType createType() {
            FluidType.Properties properties = FluidType.Properties.create()
                .descriptionId("fluid_type.gt6modern." + definition.id().value().path())
                .density(density)
                .temperature(Math.toIntExact(definition.temperatureKelvin()))
                .viscosity(viscosity);
            if (definition == StarterFluidDefinitions.STEAM) {
                properties.canDrown(false)
                    .canSwim(false)
                    .canPushEntity(false)
                    .pathType(null)
                    .adjacentPathType(null);
            }
            return new FluidType(properties);
        }

        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flowing)
                .bucket(bucket)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(1)
                .tickRate(5);
        }

        private Supplier<FluidType> type() {
            return type;
        }

        private Supplier<Fluid> source() {
            return source;
        }

        private Supplier<Fluid> flowing() {
            return flowing;
        }
    }
}

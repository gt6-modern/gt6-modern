// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Complete T127C GT6-owned fluid registration surface. */
public final class Gt6Fluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(BuiltInRegistries.FLUID, Gt6ModernCore.MOD_ID);
    private static final CompleteFluidCatalog CATALOG = CompleteFluidCatalog.loadDefault();
    private static final FluidPresentationCatalog PRESENTATION =
        FluidPresentationCatalog.loadDefault();
    private static final Map<FluidId, RegisteredFluid> REGISTRATIONS = registerCatalog();

    public static final Supplier<FluidType> STEAM_TYPE = registration(StarterFluids.STEAM).type();
    public static final Supplier<Fluid> STEAM = registration(StarterFluids.STEAM).source();
    public static final Supplier<Fluid> FLOWING_STEAM = registration(StarterFluids.STEAM).flowing();
    public static final Supplier<Fluid> DISTILLED_WATER =
        registration(StarterFluids.DISTILLED_WATER).source();
    public static final Supplier<Fluid> MOLTEN_COPPER =
        registration(StarterFluids.MOLTEN_COPPER).source();
    public static final Supplier<Fluid> MOLTEN_TIN =
        registration(StarterFluids.MOLTEN_TIN).source();
    public static final Supplier<Fluid> MOLTEN_BRONZE =
        registration(StarterFluids.MOLTEN_BRONZE).source();

    private Gt6Fluids() {
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }

    public static CompleteFluidCatalog catalog() {
        return CATALOG;
    }

    public static Map<FluidId, Supplier<Fluid>> sourceFluids() {
        LinkedHashMap<FluidId, Supplier<Fluid>> result = new LinkedHashMap<>();
        REGISTRATIONS.forEach((id, registration) -> result.put(id, registration.source()));
        return Collections.unmodifiableMap(result);
    }

    public static Supplier<Fluid> source(FluidId id) {
        return registration(id).source();
    }

    public static Optional<FluidId> idOf(Fluid fluid) {
        return REGISTRATIONS.entrySet().stream()
            .filter(entry -> entry.getValue().source().get().isSame(fluid))
            .map(Map.Entry::getKey)
            .findFirst();
    }

    private static Map<FluidId, RegisteredFluid> registerCatalog() {
        LinkedHashMap<FluidId, RegisteredFluid> result = new LinkedHashMap<>();
        for (FluidCatalogEntry entry : CATALOG.entries()) {
            RegisteredFluid registration = new RegisteredFluid(entry);
            if (result.putIfAbsent(entry.id(), registration) != null) {
                throw new IllegalStateException("Duplicate complete fluid registration: " + entry.id());
            }
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Builds the {@link FluidType} for a catalog entry. The client surface
     * (the source icon shared by still/flowing and its source RGB tint) is
     * installed through {@link FluidType#initializeClient} because the
     * {@link FluidType.Properties} builder of NeoForge 21.1.230 has no texture
     * setters; without extensions {@code IClientFluidTypeExtensions} defaults
     * return {@code null} and any render of the fluid NPEs inside
     * {@code FluidSpriteCache}.
     */
    static FluidType createFluidType(FluidCatalogEntry entry) {
        FluidType.Properties properties = FluidType.Properties.create()
            .descriptionId("fluid_type.gt6modern." + entry.id().value().path())
            .density(entry.density())
            .temperature(Math.toIntExact(entry.temperatureKelvin()))
            .viscosity(entry.viscosity())
            .lightLevel(entry.luminosity());
        if (entry.phase() == FluidPhase.GAS || entry.phase() == FluidPhase.PLASMA) {
            properties.canDrown(false)
                .canSwim(false)
                .canPushEntity(false)
                .pathType(null)
                .adjacentPathType(null);
        }
        FluidPresentationCatalog.Resolved appearance = PRESENTATION.require(entry.id());
        return new FluidType(properties) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override
                    public ResourceLocation getStillTexture() {
                        return appearance.texture();
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return appearance.texture();
                    }

                    @Override
                    public int getTintColor() {
                        return appearance.tint();
                    }
                });
            }
        };
    }

    private static RegisteredFluid registration(FluidId id) {
        RegisteredFluid registration = REGISTRATIONS.get(id);
        if (registration == null) {
            throw new IllegalArgumentException("Unknown GT6-owned fluid: " + id);
        }
        return registration;
    }

    private static final class RegisteredFluid {
        private final FluidCatalogEntry entry;
        private final Supplier<FluidType> type;
        private final Supplier<Fluid> source;
        private final Supplier<Fluid> flowing;

        private RegisteredFluid(FluidCatalogEntry entry) {
            this.entry = entry;
            String path = entry.id().value().path();
            type = FLUID_TYPES.register(path, this::createType);
            source = FLUIDS.register(path, () -> new BaseFlowingFluid.Source(properties()));
            flowing = FLUIDS.register(
                "flowing_" + path,
                () -> new BaseFlowingFluid.Flowing(properties())
            );
        }

        private FluidType createType() {
            return createFluidType(entry);
        }

        private BaseFlowingFluid.Properties properties() {
            BaseFlowingFluid.Properties properties = new BaseFlowingFluid.Properties(
                type, source, flowing
            )
                .bucket(this::bucket)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(1)
                .tickRate(entry.phase() == FluidPhase.GAS ? 2 : 5);
            Supplier<? extends LiquidBlock> block = worldBlock();
            if (block != null) {
                properties.block(block);
            }
            return properties;
        }

        private Supplier<? extends LiquidBlock> worldBlock() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                entry.id().value().path()
            );
            Supplier<Block> block = Gt6Blocks.fluidBodyBlocks().get(id);
            if (block == null) {
                block = Gt6Blocks.surfaceWaterBlocks().get(id);
            }
            Supplier<Block> resolved = block;
            return resolved == null ? null : () -> (LiquidBlock) resolved.get();
        }

        private Item bucket() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                entry.id().value().path() + "_bucket"
            );
            Supplier<? extends Item> item = Gt6Items.fluidBuckets().get(id);
            if (item == null) {
                throw new IllegalStateException("Missing bucket registration for " + entry.id());
            }
            return item.get();
        }

        private Supplier<FluidType> type() { return type; }
        private Supplier<Fluid> source() { return source; }
        private Supplier<Fluid> flowing() { return flowing; }
    }
}

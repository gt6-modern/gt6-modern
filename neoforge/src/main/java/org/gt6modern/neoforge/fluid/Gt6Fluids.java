// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Complete T127C GT6-owned fluid registration surface. */
public final class Gt6Fluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Gt6ModernCore.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(BuiltInRegistries.FLUID, Gt6ModernCore.MOD_ID);
    private static final CompleteFluidCatalog CATALOG = CompleteFluidCatalog.loadDefault();

    /**
     * T127H-FLUID-ASSETS-B (issue #38): the shared tintable fluid sprite
     * pair every GT6-owned {@link FluidType} reports through
     * {@link IClientFluidTypeExtensions}. The 16x16 white placeholder PNGs
     * live under {@code textures/block/fluid/} so the block atlas stitches
     * them exactly like vanilla's own fluid sprites; per-fluid identity
     * comes from the tint color derived from the catalog's
     * {@link org.gt6modern.core.material.RgbaColor}.
     */
    public static final ResourceLocation STILL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "block/fluid/still"
    );
    public static final ResourceLocation FLOWING_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        Gt6ModernCore.MOD_ID, "block/fluid/flowing"
    );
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
            // T127H-FLUID-ASSETS-B (issue #38): FluidType.Properties has no
            // still/flowing texture setters on NeoForge 21.1.230, and the
            // IClientFluidTypeExtensions defaults return null, which makes
            // FluidSpriteCache.getFluidSprites NPE on the first render of
            // any GT6 fluid (incl. REI/JEI entries). Every type therefore
            // registers the shared tintable sprite pair plus its catalog
            // color through initializeClient.
            int tintColor = 0xFF00_0000
                | (entry.definition().color().red() << 16)
                | (entry.definition().color().green() << 8)
                | entry.definition().color().blue();
            return new FluidType(properties) {
                @Override
                public void initializeClient(java.util.function.Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new IClientFluidTypeExtensions() {
                        @Override
                        public ResourceLocation getStillTexture() {
                            return STILL_TEXTURE;
                        }

                        @Override
                        public ResourceLocation getFlowingTexture() {
                            return FLOWING_TEXTURE;
                        }

                        @Override
                        public int getTintColor() {
                            return tintColor;
                        }
                    });
                }
            };
        }

        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flowing)
                .bucket(this::bucket)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(1)
                .tickRate(entry.phase() == FluidPhase.GAS ? 2 : 5);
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

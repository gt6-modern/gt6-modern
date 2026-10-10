// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateCodecs;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.neoforge.machine.tool.CoinItemStateCodecs;

/** Stable namespaced semantic state carried by catalog-backed ItemStacks. */
public final class Gt6DataComponents {
    public static final Codec<String> MATERIAL_ID_CODEC = Codec.STRING.comapFlatMap(
        Gt6DataComponents::validateMaterialId,
        Function.identity()
    );

    public static final Supplier<DataComponentType<String>> MATERIAL_ID =
        Gt6Registries.DATA_COMPONENT_TYPES.register(
            "material_id",
            () -> DataComponentType.<String>builder()
                .persistent(MATERIAL_ID_CODEC)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build()
        );

    public static final Supplier<DataComponentType<ToolItemState>> TOOL_STATE =
        Gt6Registries.DATA_COMPONENT_TYPES.register("tool_state", () ->
            DataComponentType.<ToolItemState>builder()
                .persistent(ToolItemStateCodecs.CODEC)
                .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(ToolItemStateCodecs.CODEC))
                .build());

    public static final Supplier<DataComponentType<CoinItemState>> COIN_STATE =
        Gt6Registries.DATA_COMPONENT_TYPES.register("coin_state", () ->
            DataComponentType.<CoinItemState>builder()
                .persistent(CoinItemStateCodecs.CODEC)
                .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(CoinItemStateCodecs.CODEC))
                .build());

    /** Legacy ItemIntegratedCircuit metadata, retained independently of each consumer's accepted range. */
    public static final Supplier<DataComponentType<Integer>> SELECTOR_CONFIGURATION =
        Gt6Registries.DATA_COMPONENT_TYPES.register("selector_configuration", () ->
            DataComponentType.<Integer>builder()
                .persistent(Codec.intRange(0, 24))
                .networkSynchronized(ByteBufCodecs.VAR_INT)
                .build());

    /** Immutable, codec-backed contents carried by portable catalog fluid containers. */
    public static final Supplier<DataComponentType<SimpleFluidContent>> PORTABLE_FLUID_CONTENT =
        Gt6Registries.DATA_COMPONENT_TYPES.register(
            "portable_fluid_content",
            () -> DataComponentType.<SimpleFluidContent>builder()
                .persistent(SimpleFluidContent.CODEC)
                .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                .build()
        );

    /** Machine-bound schema marker paired with portable fluid contents. */
    public static final Supplier<DataComponentType<String>> PORTABLE_FLUID_MACHINE_SCHEMA =
        Gt6Registries.DATA_COMPONENT_TYPES.register(
            "portable_fluid_machine_schema",
            () -> DataComponentType.<String>builder()
                .persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build()
        );


    /** P12-G08 S2: legacy species base meta carried per ItemStack (D144). */
    public static final Supplier<DataComponentType<Integer>> BUMBLE_SPECIES =
        Gt6Registries.DATA_COMPONENT_TYPES.register("bumble_species", () ->
            DataComponentType.<Integer>builder()
                .persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT)
                .build());

    /** P12-G08 S2: bumblelyzer scan flag (legacy meta +5 lane). */
    public static final Supplier<DataComponentType<Boolean>> BUMBLE_SCANNED =
        Gt6Registries.DATA_COMPONENT_TYPES.register("bumble_scanned", () ->
            DataComponentType.<Boolean>builder()
                .persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL)
                .build());

    /** P12-G08 S2: versioned gene payload ({@link BumbleGeneData} v1, D144). */
    public static final Supplier<DataComponentType<org.gt6modern.neoforge.item.bumble.BumbleGeneData>> BUMBLE_GENES =
        Gt6Registries.DATA_COMPONENT_TYPES.register("bumble_genes", () ->
            DataComponentType.<org.gt6modern.neoforge.item.bumble.BumbleGeneData>builder()
                .persistent(org.gt6modern.neoforge.item.bumble.BumbleGeneData.CODEC)
                .networkSynchronized(org.gt6modern.neoforge.item.bumble.BumbleGeneData.STREAM_CODEC)
                .build());

    /** B04: versioned persistent codec: {schema:1,remaining:n}, with legacy bare-int fallback. */
    private static final Codec<Integer> TAPE_REMAINING_VERSIONED =
        com.mojang.serialization.codecs.RecordCodecBuilder.create(instance ->
            instance.group(
                Codec.intRange(1, 1).fieldOf("schema").forGetter((Integer remaining) -> 1),
                Codec.intRange(0, 10000000).fieldOf("remaining").forGetter((Integer remaining) -> remaining)
            ).apply(instance, (schema, remaining) -> remaining));

    /** B04: persistent codec that accepts versioned compounds and legacy bare ints, writing versioned. */
    private static final Codec<Integer> TAPE_REMAINING_PERSISTENT =
        Codec.either(TAPE_REMAINING_VERSIONED, Codec.intRange(0, 10000000))
            .xmap(
                either -> either.map(Function.identity(), Function.identity()),
                remaining -> com.mojang.datafixers.util.Either.left(remaining));

    /** B04: per-stack remaining uses for the taper tiers, bounded by the tier capacity. */
    public static final Supplier<DataComponentType<Integer>> TAPE_REMAINING =
        Gt6Registries.DATA_COMPONENT_TYPES.register("tape_remaining", () ->
            DataComponentType.<Integer>builder()
                .persistent(TAPE_REMAINING_PERSISTENT)
                .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Codec.intRange(0, 10000000)))
                .build());

    /** P12-E06 S3: legacy battery item charge state ({@code NBT_ENERGY}/{@code NBT_CAPACITY}). */
    public static final Supplier<DataComponentType<org.gt6modern.neoforge.machine.BatteryItemEnergy>> BATTERY_ENERGY =
        Gt6Registries.DATA_COMPONENT_TYPES.register("battery_energy", () ->
            DataComponentType.<org.gt6modern.neoforge.machine.BatteryItemEnergy>builder()
                .persistent(org.gt6modern.neoforge.machine.BatteryItemEnergy.CODEC)
                .networkSynchronized(org.gt6modern.neoforge.machine.BatteryItemEnergy.STREAM_CODEC)
                .build());

    private Gt6DataComponents() {
    }

    static void bootstrap() {
        // Forces class initialization before the deferred register is attached.
    }

    private static DataResult<String> validateMaterialId(String value) {
        try {
            MaterialId.parse(value);
            return DataResult.success(value);
        } catch (IllegalArgumentException exception) {
            return DataResult.error(() -> "Invalid GT6 material id: " + value);
        }
    }
}

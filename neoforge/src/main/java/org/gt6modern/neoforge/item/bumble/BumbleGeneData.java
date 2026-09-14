// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.gt6modern.core.bee.BumbleGenes;

/**
 * ItemStack-payload wrapper around the pure {@link BumbleGenes} model with an explicit
 * schema version (persistence policy). Decoding routes values through the core record
 * invariants, so out-of-range persisted genes clamp the same way as freshly generated
 * ones; an unknown schema version fails decode instead of silently reinterpreting.
 */
public record BumbleGeneData(int schema, BumbleGenes genes) {
    public static final int SCHEMA_VERSION = 1;

    public BumbleGeneData {
        java.util.Objects.requireNonNull(genes, "genes");
    }

    public BumbleGeneData(BumbleGenes genes) {
        this(SCHEMA_VERSION, genes);
    }

    public static final Codec<BumbleGeneData> CODEC = RecordCodecBuilder.create(
        (com.mojang.serialization.codecs.RecordCodecBuilder.Instance<BumbleGeneData> instance) ->
            instance.group(
            Codec.intRange(SCHEMA_VERSION, SCHEMA_VERSION).fieldOf("schema")
                .forGetter(BumbleGeneData::schema),
            Codec.FLOAT.fieldOf("humidity_min").forGetter(d -> d.genes.humidityMin()),
            Codec.FLOAT.fieldOf("humidity_max").forGetter(d -> d.genes.humidityMax()),
            Codec.LONG.fieldOf("temperature_min").forGetter(d -> d.genes.temperatureMin()),
            Codec.LONG.fieldOf("temperature_max").forGetter(d -> d.genes.temperatureMax()),
            Codec.INT.fieldOf("offspring").forGetter(d -> d.genes.offspring()),
            Codec.INT.fieldOf("workforce").forGetter(d -> d.genes.workforce()),
            Codec.INT.fieldOf("aggressiveness").forGetter(d -> d.genes.aggressiveness()),
            Codec.INT.fieldOf("lifespan").forGetter(d -> d.genes.lifespan()),
            Codec.BOOL.fieldOf("rainproof").forGetter(d -> d.genes.rainproof()),
            Codec.BOOL.fieldOf("stormproof").forGetter(d -> d.genes.stormproof()),
            Codec.BOOL.fieldOf("day_active").forGetter(d -> d.genes.dayActive()),
            Codec.BOOL.fieldOf("night_active").forGetter(d -> d.genes.nightActive()),
            Codec.BOOL.fieldOf("inside_active").forGetter(d -> d.genes.insideActive()),
            Codec.BOOL.fieldOf("outside_active").forGetter(d -> d.genes.outsideActive()))
            .apply(instance, BumbleGeneData::assemble));

    public static final StreamCodec<ByteBuf, BumbleGeneData> STREAM_CODEC = StreamCodec.ofMember(
        BumbleGeneData::write,
        BumbleGeneData::read);
    private static BumbleGeneData assemble(
        int schema,
        float humidityMin,
        float humidityMax,
        long temperatureMin,
        long temperatureMax,
        int offspring,
        int workforce,
        int aggressiveness,
        int lifespan,
        boolean rainproof,
        boolean stormproof,
        boolean dayActive,
        boolean nightActive,
        boolean insideActive,
        boolean outsideActive) {
        return new BumbleGeneData(schema, new BumbleGenes(
            humidityMin,
            humidityMax,
            temperatureMin,
            temperatureMax,
            offspring,
            workforce,
            aggressiveness,
            lifespan,
            rainproof,
            stormproof,
            dayActive,
            nightActive,
            insideActive,
            outsideActive));
    }

    private static DataResult<BumbleGeneData> validate(BumbleGeneData data) {
        return data.schema() == SCHEMA_VERSION
            ? DataResult.success(data)
            : DataResult.error(() -> "Unsupported bumble gene schema: " + data.schema());
    }

    private static void write(BumbleGeneData data, ByteBuf buffer) {
        buffer.writeInt(data.schema());
        buffer.writeFloat(data.genes.humidityMin());
        buffer.writeFloat(data.genes.humidityMax());
        buffer.writeLong(data.genes.temperatureMin());
        buffer.writeLong(data.genes.temperatureMax());
        buffer.writeInt(data.genes.offspring());
        buffer.writeInt(data.genes.workforce());
        buffer.writeInt(data.genes.aggressiveness());
        buffer.writeInt(data.genes.lifespan());
        buffer.writeBoolean(data.genes.rainproof());
        buffer.writeBoolean(data.genes.stormproof());
        buffer.writeBoolean(data.genes.dayActive());
        buffer.writeBoolean(data.genes.nightActive());
        buffer.writeBoolean(data.genes.insideActive());
        buffer.writeBoolean(data.genes.outsideActive());
    }

    private static BumbleGeneData read(ByteBuf buffer) {
        int schema = buffer.readInt();
        BumbleGenes genes = new BumbleGenes(
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readLong(),
            buffer.readLong(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readInt(),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readBoolean(),
            buffer.readBoolean());
        return new BumbleGeneData(schema, genes);
    }
}

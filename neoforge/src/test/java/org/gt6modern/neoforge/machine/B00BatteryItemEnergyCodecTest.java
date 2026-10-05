// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

/**
 * B00 defect 2: the portable battery component payload is explicitly versioned
 * (schema 1), rejects wrong-typed/unsupported markers, migrates only a genuinely
 * absent marker, and reports invalid charge as a DataResult error rather than a
 * thrown constructor exception. Network bytes stay two VAR_LONGs.
 */
class B00BatteryItemEnergyCodecTest {

    private static CompoundTag encodeNbt(BatteryItemEnergy value) {
        return (CompoundTag) BatteryItemEnergy.CODEC.encodeStart(NbtOps.INSTANCE, value).getOrThrow();
    }

    private static CompoundTag versionedTag(int version, long stored, long capacity) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", version);
        tag.putLong("stored", stored);
        tag.putLong("capacity", capacity);
        return tag;
    }

    @Test
    void currentSchemaWritesVersionMarkerAndRoundTrips() {
        BatteryItemEnergy original = new BatteryItemEnergy(1_000, 32_000);
        CompoundTag tag = encodeNbt(original);
        assertTrue(tag.contains("schema_version", Tag.TAG_INT), "marker must be an exact int tag");
        assertEquals(BatteryItemEnergy.SCHEMA_VERSION, tag.getInt("schema_version"));
        assertEquals(1_000L, tag.getLong("stored"));
        assertEquals(32_000L, tag.getLong("capacity"));
        BatteryItemEnergy decoded = BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(original, decoded);
    }

    @Test
    void zeroFullAndMaxValueRoundTrip() {
        for (BatteryItemEnergy value : new BatteryItemEnergy[] {
            new BatteryItemEnergy(0, 32_000),
            new BatteryItemEnergy(32_000, 32_000),
            new BatteryItemEnergy(0, 0),
            new BatteryItemEnergy(Long.MAX_VALUE, Long.MAX_VALUE),
        }) {
            assertEquals(value, BatteryItemEnergy.CODEC
                .parse(NbtOps.INSTANCE, encodeNbt(value)).getOrThrow());
        }
    }

    @Test
    void absentMarkerMigratesLegacyUnversionedPayload() {
        CompoundTag legacy = new CompoundTag();
        legacy.putLong("stored", 500);
        legacy.putLong("capacity", 32_000);
        BatteryItemEnergy decoded = BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        assertEquals(new BatteryItemEnergy(500, 32_000), decoded);
        CompoundTag upgraded = encodeNbt(decoded);
        assertTrue(upgraded.contains("schema_version", Tag.TAG_INT));
        assertEquals(BatteryItemEnergy.SCHEMA_VERSION, upgraded.getInt("schema_version"));
        assertEquals(decoded, BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, upgraded).getOrThrow());
    }

    @Test
    void legacyMigrationStillRejectsInvalidCharge() {
        CompoundTag legacy = new CompoundTag();
        legacy.putLong("stored", 999);
        legacy.putLong("capacity", 10);
        DataResult<BatteryItemEnergy> result = BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, legacy);
        assertTrue(result.error().isPresent(), "over-capacity legacy payload must fail");
    }

    @Test
    void wrongTypedMarkersFailAndNeverFallBackToLegacy() {
        Tag[] markers = {
            ByteTag.valueOf((byte) 1),
            LongTag.valueOf(1L),
            FloatTag.valueOf(1.0f),
            StringTag.valueOf("1"),
            new ListTag(),
            new CompoundTag(),
        };
        for (Tag marker : markers) {
            CompoundTag tag = new CompoundTag();
            tag.put("schema_version", marker);
            tag.putLong("stored", 10);
            tag.putLong("capacity", 100);
            DataResult<BatteryItemEnergy> result = BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, tag);
            assertTrue(result.error().isPresent(),
                "wrong-typed marker type " + marker.getType() + " must fail, not migrate");
        }
    }

    @Test
    void unsupportedVersionsFail() {
        for (int version : new int[] {0, -1, 2, Integer.MAX_VALUE, Integer.MIN_VALUE}) {
            DataResult<BatteryItemEnergy> result =
                BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, versionedTag(version, 10, 100));
            assertTrue(result.error().isPresent(), "schema_version " + version + " must fail");
        }
    }

    @Test
    void invalidStoredCapacityIsDataResultErrorNotException() {
        long[][] invalid = {
            {-1, 100},
            {101, 100},
            {0, -1},
        };
        for (long[] pair : invalid) {
            DataResult<BatteryItemEnergy> result = BatteryItemEnergy.CODEC.parse(
                NbtOps.INSTANCE, versionedTag(BatteryItemEnergy.SCHEMA_VERSION, pair[0], pair[1]));
            assertTrue(result.error().isPresent(),
                "invalid " + pair[0] + "/" + pair[1] + " must be a DataResult error");
        }
    }

    @Test
    void missingStoredOrCapacityFails() {
        CompoundTag noStored = new CompoundTag();
        noStored.putInt("schema_version", BatteryItemEnergy.SCHEMA_VERSION);
        noStored.putLong("capacity", 100);
        assertTrue(BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, noStored).error().isPresent());

        CompoundTag noCapacity = new CompoundTag();
        noCapacity.putInt("schema_version", BatteryItemEnergy.SCHEMA_VERSION);
        noCapacity.putLong("stored", 10);
        assertTrue(BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, noCapacity).error().isPresent());
    }

    @Test
    void streamCodecFormatIsTwoVarLongs() {
        BatteryItemEnergy original = new BatteryItemEnergy(7, 99);
        ByteBuf buf = Unpooled.buffer();
        try {
            BatteryItemEnergy.STREAM_CODEC.encode(buf, original);
            long readStored = ByteBufCodecs.VAR_LONG.decode(buf);
            long readCapacity = ByteBufCodecs.VAR_LONG.decode(buf);
            assertEquals(original.stored(), readStored);
            assertEquals(original.capacity(), readCapacity);
            assertEquals(0, buf.readableBytes(), "stream codec consumes exactly two VAR_LONGs");
        } finally {
            buf.release();
        }
    }

    @Test
    void streamCodecDecodesIndependentTwoVarLongs() {
        ByteBuf buf = Unpooled.buffer();
        try {
            ByteBufCodecs.VAR_LONG.encode(buf, 12_345L);
            ByteBufCodecs.VAR_LONG.encode(buf, 67_890L);
            BatteryItemEnergy decoded = BatteryItemEnergy.STREAM_CODEC.decode(buf);
            assertEquals(12_345L, decoded.stored());
            assertEquals(67_890L, decoded.capacity());
            assertEquals(0, buf.readableBytes(), "stream codec consumes exactly two VAR_LONGs");
        } finally {
            buf.release();
        }
    }

    @Test
    void wrongTypedStoredOrCapacityFailsInLegacyAndCurrent() {
        Tag[] wrongValues = {
            StringTag.valueOf("10"),
            new ListTag(),
            new CompoundTag(),
        };
        for (Tag wrong : wrongValues) {
            for (String field : new String[] {"stored", "capacity"}) {
                CompoundTag legacy = new CompoundTag();
                legacy.putLong("stored", 10);
                legacy.putLong("capacity", 100);
                legacy.put(field, wrong);
                assertTrue(BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, legacy).error().isPresent(),
                    "legacy wrong-typed " + field + " must fail");

                CompoundTag current = versionedTag(BatteryItemEnergy.SCHEMA_VERSION, 10, 100);
                current.put(field, wrong);
                assertTrue(BatteryItemEnergy.CODEC.parse(NbtOps.INSTANCE, current).error().isPresent(),
                    "current wrong-typed " + field + " must fail");
            }
        }
    }

    @Test
    void jsonCurrentSchemaRoundTripsAndPreservesCharge() {
        BatteryItemEnergy original = new BatteryItemEnergy(1_000, 32_000);
        JsonObject encoded = BatteryItemEnergy.CODEC
            .encodeStart(JsonOps.INSTANCE, original)
            .getOrThrow()
            .getAsJsonObject();
        assertTrue(encoded.get("schema_version").isJsonPrimitive(), "marker must be a JSON primitive");
        assertTrue(encoded.getAsJsonPrimitive("schema_version").isNumber(), "marker must be numeric");
        assertEquals(BatteryItemEnergy.SCHEMA_VERSION, encoded.get("schema_version").getAsInt());
        assertEquals(1_000L, encoded.get("stored").getAsLong());
        assertEquals(32_000L, encoded.get("capacity").getAsLong());
        assertEquals(original, BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void jsonAbsentMarkerMigratesLegacyAndUpgradesOnEncode() {
        JsonObject legacy = new JsonObject();
        legacy.addProperty("stored", 500L);
        legacy.addProperty("capacity", 32_000L);
        BatteryItemEnergy decoded =
            BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
        assertEquals(new BatteryItemEnergy(500, 32_000), decoded);
        JsonObject upgraded = BatteryItemEnergy.CODEC
            .encodeStart(JsonOps.INSTANCE, decoded)
            .getOrThrow()
            .getAsJsonObject();
        assertTrue(upgraded.has("schema_version"), "upgraded payload must carry a marker");
        assertEquals(BatteryItemEnergy.SCHEMA_VERSION, upgraded.get("schema_version").getAsInt());
        assertEquals(decoded, BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, upgraded).getOrThrow());
    }

    @Test
    void jsonExplicitNullMarkerRejectsAndNeverMigrates() {
        JsonObject tag = new JsonObject();
        tag.add("schema_version", JsonNull.INSTANCE);
        tag.addProperty("stored", 10L);
        tag.addProperty("capacity", 100L);
        DataResult<BatteryItemEnergy> result =
            BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, tag);
        assertTrue(result.error().isPresent(),
            "present JSON null marker must fail, not be treated as absent legacy");
    }

    @Test
    void jsonStringMarkerRejects() {
        JsonObject tag = new JsonObject();
        tag.add("schema_version", new JsonPrimitive("1"));
        tag.addProperty("stored", 10L);
        tag.addProperty("capacity", 100L);
        DataResult<BatteryItemEnergy> result =
            BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, tag);
        assertTrue(result.error().isPresent(), "string marker must fail");
    }

    @Test
    void jsonUnknownIntegerMarkerRejects() {
        JsonObject tag = new JsonObject();
        tag.addProperty("schema_version", 2);
        tag.addProperty("stored", 10L);
        tag.addProperty("capacity", 100L);
        DataResult<BatteryItemEnergy> result =
            BatteryItemEnergy.CODEC.parse(JsonOps.INSTANCE, tag);
        assertTrue(result.error().isPresent(), "unsupported integer marker must fail");
    }

    @Test
    void constructorRejectsInvalidCharge() {
        assertThrows(IllegalArgumentException.class, () -> new BatteryItemEnergy(-1, 100));
        assertThrows(IllegalArgumentException.class, () -> new BatteryItemEnergy(101, 100));
        assertThrows(IllegalArgumentException.class, () -> new BatteryItemEnergy(0, -1));
    }

    @Test
    void mutatorsUnchanged() {
        BatteryItemEnergy cell = new BatteryItemEnergy(100, 200);
        assertEquals(150, cell.withAdded(50).stored());
        assertEquals(0, cell.withRemoved(500).stored());
        assertEquals(200, cell.withAdded(50).capacity());
    }
}

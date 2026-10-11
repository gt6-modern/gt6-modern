// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.junit.jupiter.api.Test;

/**
 * B04: the compact block-entity sync packet must be applied through the real
 * {@code onDataPacket} packet entry. The tests build the exact wire packet produced by
 * {@link ClientboundBlockEntityDataPacket#STREAM_CODEC} and invoke
 * {@link MachineBlockEntity#onDataPacket} directly, so they cover the packet entry point
 * (not the rendered client or a full {@code ClientPacketListener} integration).
 *
 * <p>The production {@code onDataPacket} override preserves the inherited "ignore empty
 * compound" default ({@code if (!tag.isEmpty()) handleUpdateTag(...)}). The inherited
 * {@code onDataPacket} default loads the persistent payload, which is skipped for
 * compact tags because they omit {@code gt6modern_machine}. These tests therefore fail
 * against the inherited dispatch and pass only with the forwarding override.</p>
 */
class B04MachineCompactPacketTest {

    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SENSOR_VISUAL = "gt6modern_sensor_visual";
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(3, 70, 5);

    private static MachineCatalogEntry entryByLegacyId(int legacyId) {
        return MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
                .findFirst().orElseThrow();
    }

    private static MachineBlockEntity machine(int legacyId, BlockPos pos) {
        MachineCatalogEntry entry = entryByLegacyId(legacyId);
        BlockState state = Blocks.FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        return new MachineBlockEntity(BlockEntityType.FURNACE, pos, state, entry);
    }

    private static MachineBlockEntity sensor(BlockPos pos) {
        return machine(31004, pos);
    }

    private static MachineBlockEntity extender(BlockPos pos) {
        return machine(30000, pos);
    }

    // ------------------------------------------------------------------
    // Real wire packet construction (actual 1.21 codec sequence).
    // ------------------------------------------------------------------

    private static ClientboundBlockEntityDataPacket decodePacket(MachineBlockEntity receiver,
            CompoundTag tag) {
        ByteBuf raw = Unpooled.buffer();
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(raw, REGISTRIES);
        try {
            BlockPos.STREAM_CODEC.encode(buffer, receiver.getBlockPos());
            ByteBufCodecs.registry(Registries.BLOCK_ENTITY_TYPE).encode(buffer, receiver.getType());
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.encode(buffer, tag);
            ClientboundBlockEntityDataPacket packet =
                    ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer);
            assertEquals(receiver.getBlockPos(), packet.getPos(),
                    "the decoded packet must target the receiver position");
            assertEquals(receiver.getType(), packet.getType(),
                    "the decoded packet must carry the receiver block entity type");
            return packet;
        } finally {
            buffer.release();
        }
    }

    private static CompoundTag sniff(MachineBlockEntity receiver) {
        return receiver.getUpdateTag(REGISTRIES);
    }

    /** Real available side carrying an emitter-installed cover, advanced one click. */
    private static Map<AttachmentSide, ?> clickedEmitterVisuals(MachineBlockEntity be,
            int clicks) {
        be.attachments().install(AttachmentSide.EAST,
                Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        for (int i = 0; i < clicks; i++) {
            be.attachments().interact(AttachmentSide.EAST,
                    AttachmentInteraction.use(13, 2, false));
        }
        return be.attachments().currentVisuals();
    }

    // ------------------------------------------------------------------
    // 1) Successive sensor compact packets refresh the client-only coarse
    //    machine visual AND the sensor visual AND the cover visual, while
    //    the authoritative receiver state stays untouched.
    // ------------------------------------------------------------------

    @Test
    void successiveSensorPacketsRefreshVisualsWithoutAuthoritativeMutation() {
        MachineBlockEntity receiver = sensor(POS);
        CompoundTag before = receiver.saveWithoutMetadata(REGISTRIES);
        assertEquals(MachineVisualState.IDLE, receiver.synchronizedVisualState());
        SensorPanelCodec.Visual fallback = receiver.sensorPanelVisual();
        assertNotNull(fallback);

        // First packet source: real EAST emitter cover + 1 click, coarse ACTIVE,
        // and a distinct sensor mode/setpoint/averaging/readings/facings.
        MachineBlockEntity first = sensor(POS);
        first.setSensorFacings(Direction.EAST, Direction.WEST);
        first.sensorState().setSetPoint(4321);
        first.sensorState().setAveragingLength(4);
        first.sensorState().tick(11, 20);
        first.setVisualStateSource(() -> MachineVisualState.ACTIVE);
        Map<AttachmentSide, ?> senderVisuals = clickedEmitterVisuals(first, 1);
        CompoundTag firstTag = sniff(first);
        assertEquals(MachineVisualState.ACTIVE, first.visualState());
        SensorPanelCodec.Visual firstSensor =
                SensorPanelCodec.loadVisual(firstTag.getCompound(SENSOR_VISUAL));
        assertNotNull(firstSensor);

        receiver.onDataPacket(null, decodePacket(receiver, firstTag), REGISTRIES);
        assertEquals(MachineVisualState.ACTIVE, receiver.synchronizedVisualState());
        assertEquals(firstSensor, receiver.sensorPanelVisual());
        assertEquals(senderVisuals, receiver.attachments().receivedVisuals().attachments());
        assertEquals(firstTag, first.getUpdateTag(REGISTRIES),
                "the source compact tag must be reproducible");

        // Second packet source: EAST emitter + 2 clicks (advanced cover revision),
        // coarse IDLE, sensor advanced by cycleMode() until SMALLER.
        MachineBlockEntity second = sensor(POS);
        second.setSensorFacings(Direction.NORTH, Direction.SOUTH);
        while (second.sensorState().mode() != SensorMode.SMALLER) {
            second.sensorState().cycleMode();
        }
        second.sensorState().setSetPoint(7);
        second.sensorState().setAveragingLength(5);
        second.sensorState().tick(33, 44);
        second.sensorState().tick(55, 66);
        Map<AttachmentSide, ?> secondSenderVisuals = clickedEmitterVisuals(second, 2);
        CompoundTag secondTag = sniff(second);
        assertEquals(MachineVisualState.IDLE, second.visualState());
        SensorPanelCodec.Visual secondSensor =
                SensorPanelCodec.loadVisual(secondTag.getCompound(SENSOR_VISUAL));
        assertNotNull(secondSensor);
        assertNotEquals(firstSensor, secondSensor);
        assertNotEquals(senderVisuals, secondSenderVisuals,
                "an extra click must advance the cover revision");

        receiver.onDataPacket(null, decodePacket(receiver, secondTag), REGISTRIES);
        assertEquals(MachineVisualState.IDLE, receiver.synchronizedVisualState());
        assertEquals(secondSensor, receiver.sensorPanelVisual());
        assertEquals(secondSenderVisuals, receiver.attachments().receivedVisuals().attachments());

        // Authoritative receiver owned state (ring/mode/facings/covers) unchanged.
        assertEquals(before, receiver.saveWithoutMetadata(REGISTRIES),
                "compact packets must never mutate the authoritative saved state");
        assertEquals(SensorMode.DISPLAY, receiver.sensorState().mode());
        assertEquals(0, receiver.sensorState().setPoint());
        assertEquals(1, receiver.sensorState().averagingLength());
        assertEquals(Direction.SOUTH, receiver.sensorFrontFacing());
        assertEquals(Direction.NORTH, receiver.sensorInputFacing());
    }

    // ------------------------------------------------------------------
    // 2) Extender compact packets update front+second via onDataPacket in
    //    both directions; malformed payloads keep the previous valid facings.
    // ------------------------------------------------------------------

    @Test
    void extenderCompactPacketUpdatesFacingsAndRejectsMalformedBothDirections() {
        MachineBlockEntity receiver = extender(POS);
        assertNotNull(receiver.extender());

        // Valid forward update: front=EAST second=WEST.
        MachineBlockEntity forward = extender(POS);
        forward.extender().setFront(Direction.EAST);
        forward.extender().setSecond(Direction.WEST);
        CompoundTag forwardTag = sniff(forward);
        receiver.onDataPacket(null, decodePacket(receiver, forwardTag), REGISTRIES);
        assertEquals(Direction.EAST, receiver.extender().front());
        assertEquals(Direction.WEST, receiver.extender().second());

        // Valid reverse update: front=WEST second=EAST.
        MachineBlockEntity reverse = extender(POS);
        reverse.extender().setFront(Direction.WEST);
        reverse.extender().setSecond(Direction.EAST);
        CompoundTag reverseTag = sniff(reverse);
        receiver.onDataPacket(null, decodePacket(receiver, reverseTag), REGISTRIES);
        assertEquals(Direction.WEST, receiver.extender().front());
        assertEquals(Direction.EAST, receiver.extender().second());

        // Capture the authoritative owned state after the last valid face update.
        CompoundTag afterValid = receiver.saveWithoutMetadata(REGISTRIES);

        // Malformed payload must leave the previous valid facings intact.
        CompoundTag malformed = new CompoundTag();
        CompoundTag badExtender = new CompoundTag();
        badExtender.putInt("schema_version", 999);
        malformed.put("gt6modern_extender_runtime", badExtender);
        receiver.onDataPacket(null, decodePacket(receiver, malformed), REGISTRIES);
        assertEquals(Direction.WEST, receiver.extender().front(),
                "a malformed extender payload must leave the previous front facing");
        assertEquals(Direction.EAST, receiver.extender().second(),
                "a malformed extender payload must leave the previous second facing");

        assertEquals(afterValid, receiver.saveWithoutMetadata(REGISTRIES),
                "a malformed extender payload must not mutate the authoritative saved state");
    }

    // ------------------------------------------------------------------
    // 3) Empty compound is ignored (retains last valid client visual) while a
    //    non-empty malformed sensor payload triggers the existing decoder
    //    policy (fallback), with the authoritative receiver state untouched.
    // ------------------------------------------------------------------

    @Test
    void emptyIgnoredAndMalformedSensorPayloadFallsBackWithoutAuthoritativeMutation() {
        MachineBlockEntity receiver = sensor(POS);
        CompoundTag before = receiver.saveWithoutMetadata(REGISTRIES);
        SensorPanelCodec.Visual fallback = receiver.sensorPanelVisual();
        assertNotNull(fallback);

        MachineBlockEntity source = sensor(POS);
        source.sensorState().setSetPoint(999);
        source.sensorState().setAveragingLength(4);
        source.sensorState().tick(9, 18);
        CompoundTag validTag = sniff(source);
        SensorPanelCodec.Visual validSensor =
                SensorPanelCodec.loadVisual(validTag.getCompound(SENSOR_VISUAL));
        assertNotNull(validSensor);
        receiver.onDataPacket(null, decodePacket(receiver, validTag), REGISTRIES);
        assertEquals(validSensor, receiver.sensorPanelVisual());

        // Empty packet: the override preserves the inherited "ignore empty" default,
        // so the last valid client visual is RETAINED (not cleared).
        receiver.onDataPacket(null, decodePacket(receiver, new CompoundTag()), REGISTRIES);
        assertEquals(validSensor, receiver.sensorPanelVisual(),
                "an empty compound must be ignored and retain the last valid visual");

        // Non-empty malformed packet: existing decoder policy clears to fallback.
        CompoundTag malformedTag = new CompoundTag();
        CompoundTag badVisual = new CompoundTag();
        badVisual.putInt("schema_version", 99);
        malformedTag.put(SENSOR_VISUAL, badVisual);
        assertFalse(malformedTag.isEmpty());
        receiver.onDataPacket(null, decodePacket(receiver, malformedTag), REGISTRIES);
        assertEquals(fallback, receiver.sensorPanelVisual(),
                "a non-empty malformed sensor payload must clear to the fallback");

        assertEquals(before, receiver.saveWithoutMetadata(REGISTRIES),
                "empty/malformed compact packets must not mutate the authoritative state");
        assertEquals(SensorMode.DISPLAY, receiver.sensorState().mode());
        assertEquals(0, receiver.sensorState().setPoint());
        assertEquals(1, receiver.sensorState().averagingLength());
    }

    // ------------------------------------------------------------------
    // 4) Chest inventory protection: a persistent machine payload embedded
    //    in the packet is ignored, while the compact coarse machine visual
    //    still updates.
    // ------------------------------------------------------------------

    @Test
    void chestInventoryIgnoresPersistentPayloadWhileCompactVisualUpdates() {
        MachineBlockEntity receiver = machine(32745, POS);
        assertNotNull(receiver.chest());
        receiver.chest().setItem(0, new ItemStack(Items.DIAMOND, 7));
        CompoundTag before = receiver.saveWithoutMetadata(REGISTRIES);
        assertEquals(MachineVisualState.IDLE, receiver.synchronizedVisualState());

        MachineBlockEntity donor = machine(32745, POS);
        assertNotNull(donor.chest());
        donor.chest().setItem(0, new ItemStack(Items.GOLD_INGOT, 11));
        donor.setVisualStateSource(() -> MachineVisualState.ACTIVE);
        assertEquals(MachineVisualState.ACTIVE, donor.visualState());

        // Compact packet whose tag also smuggles the donor persistent machine payload.
        CompoundTag compactTag = sniff(donor);
        CompoundTag donorFull = new CompoundTag();
        donor.saveAdditional(donorFull, REGISTRIES);
        CompoundTag donorMachineData = donorFull.getCompound(MACHINE_DATA);
        assertFalse(donorMachineData.isEmpty());
        compactTag.put(MACHINE_DATA, donorMachineData.copy());

        receiver.onDataPacket(null, decodePacket(receiver, compactTag), REGISTRIES);

        assertEquals(MachineVisualState.ACTIVE, receiver.synchronizedVisualState(),
                "the compact coarse machine visual must still update");
        assertEquals(Items.DIAMOND, receiver.chest().getItem(0).getItem(),
                "the persistent payload in the packet must not replace the receiver inventory");
        assertEquals(7, receiver.chest().getItem(0).getCount(),
                "the receiver must keep its own diamond stack");
        assertEquals(before, receiver.saveWithoutMetadata(REGISTRIES),
                "the full saved chest owned state must be unchanged");
    }
}

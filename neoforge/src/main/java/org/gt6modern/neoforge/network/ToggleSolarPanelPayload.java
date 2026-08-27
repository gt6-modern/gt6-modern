// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/** Validated empty-hand toggle request for the two electric solar-panel catalog entries. */
public record ToggleSolarPanelPayload(BlockPos targetPos) implements CustomPacketPayload {
    public static final Type<ToggleSolarPanelPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "toggle_solar_panel")
    );
    public static final StreamCodec<FriendlyByteBuf, ToggleSolarPanelPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, payload) -> buffer.writeBlockPos(payload.targetPos()),
        buffer -> new ToggleSolarPanelPayload(buffer.readBlockPos())
    );

    public ToggleSolarPanelPayload { targetPos = Objects.requireNonNull(targetPos, "targetPos").immutable(); }
    @Override public Type<ToggleSolarPanelPayload> type() { return TYPE; }

    static void handle(ToggleSolarPanelPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        handleServer(player.serverLevel(), player, payload.targetPos());
    }

    /** Production server-side authority gate shared by packet handling and real-level tests. */
    public static boolean handleServer(Level level, Player player, BlockPos pos) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(pos, "pos");
        if (level.isClientSide || !player.getMainHandItem().isEmpty()) return false;
        if (!level.isInWorldBounds(pos) || !level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
            || (player instanceof ServerPlayer server && server.hasDisconnected())
            || !player.isAlive() || player.isSpectator()
            || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0 || !level.mayInteract(player, pos)
            || !(level.getBlockEntity(pos) instanceof MachineBlockEntity panel)) return false;
        if (panel.solarState() == null) return false;
        panel.toggleSolarStoppedByPlayer();
        return true;
    }
}

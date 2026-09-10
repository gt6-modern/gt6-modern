// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import org.gt6modern.core.network.SteamEngineControlValidation;
import org.gt6modern.core.network.SteamEngineControlDecision;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlockEntity;

/** Minimal client request to toggle one nearby loaded Bronze Steam Engine. */
public record ToggleSteamEnginePayload(BlockPos targetPos) implements CustomPacketPayload {
    public static final Type<ToggleSteamEnginePayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "toggle_steam_engine"
        )
    );
    public static final StreamCodec<FriendlyByteBuf, ToggleSteamEnginePayload> STREAM_CODEC =
        StreamCodec.of(
            (buffer, payload) -> buffer.writeBlockPos(payload.targetPos()),
            buffer -> new ToggleSteamEnginePayload(buffer.readBlockPos())
        );

    public ToggleSteamEnginePayload {
        targetPos = Objects.requireNonNull(targetPos, "targetPos").immutable();
    }

    @Override
    public Type<ToggleSteamEnginePayload> type() {
        return TYPE;
    }

    static void handle(ToggleSteamEnginePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos target = payload.targetPos();
        boolean inWorld = level.isInWorldBounds(target);
        boolean chunkLoaded = inWorld && level.getChunkSource().hasChunk(
            target.getX() >> 4,
            target.getZ() >> 4
        );
        BlockEntity blockEntity = chunkLoaded ? level.getBlockEntity(target) : null;
        SteamEngineControlValidation validation = new SteamEngineControlValidation(
            !player.hasDisconnected(),
            player.isAlive(),
            player.isSpectator(),
            inWorld,
            chunkLoaded,
            player.distanceToSqr(Vec3.atCenterOf(target)),
            inWorld && level.mayInteract(player, target),
            blockEntity instanceof BronzeSteamEngineBlockEntity
        );
        if (validation.decision() != SteamEngineControlDecision.ALLOW) {
            return;
        }

        BronzeSteamEngineBlockEntity engine = (BronzeSteamEngineBlockEntity) blockEntity;
        boolean stopped = engine.toggleStoppedByPlayer();
        player.displayClientMessage(
            Component.translatable(
                stopped
                    ? "message.gt6modern.steam_engine.stopped"
                    : "message.gt6modern.steam_engine.resumed"
            ),
            true
        );
    }
}

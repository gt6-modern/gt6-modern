// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import org.gt6modern.core.network.SteamEngineControlValidation;
import org.gt6modern.core.network.SteamEngineControlDecision;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/**
 * 关键不变量：网络越权 payload 校验（服务端权威）。
 *
 * <p>伪造 / 越权的 toggle 请求（越界坐标、他人机器坐标、超距、旁观者、
 * 非目标方块等）在服务端校验路径上必须全部被拒绝；截断的编码
 * buffer 解码必须 fail-closed（抛异常而不是解码出可用 payload）。</p>
 *
 * <p>完整 handler 需要 ServerLevel/ServerPlayer，无法直接单测；此处
 * 覆盖 codec 层截断 fail-closed 与纯校验函数 {@link
 * SteamEngineControlValidation#decision()} 对非法输入的拒绝。</p>
 */
class SteamEnginePayloadUnauthorizedAccessTest {
    private static SteamEngineControlValidation validation(
        boolean spectator,
        boolean inWorld,
        boolean chunkLoaded,
        double distanceSquared,
        boolean mayInteract,
        boolean isSteamEngine
    ) {
        return new SteamEngineControlValidation(
            true, true, spectator, inWorld, chunkLoaded,
            distanceSquared, mayInteract, isSteamEngine
        );
    }

    @Test
    void truncatedBufferDecodingFailsClosed() {
        ToggleSteamEnginePayload payload = new ToggleSteamEnginePayload(
            new BlockPos(12, 64, -9)
        );
        FriendlyByteBuf full = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ToggleSteamEnginePayload.STREAM_CODEC.encode(full, payload);
            byte[] encoded = new byte[full.readableBytes()];
            full.readBytes(encoded);
            assertTrue(encoded.length >= 2, "encoded payload must be truncatable");

            for (int truncatedLength = 0; truncatedLength < encoded.length; truncatedLength++) {
                FriendlyByteBuf truncated = new FriendlyByteBuf(Unpooled.wrappedBuffer(
                    encoded, 0, truncatedLength
                ));
                try {
                    assertThrows(
                        RuntimeException.class,
                        () -> ToggleSteamEnginePayload.STREAM_CODEC.decode(truncated),
                        "truncated length " + truncatedLength + " must fail closed"
                    );
                } finally {
                    truncated.release();
                }
            }
        } finally {
            full.release();
        }
    }

    @Test
    void positionOutsideWorldBoundsIsRejected() {
        // 服务端观察到坐标越界（伪造的非法方块位置）→ REJECT_POSITION。
        assertEquals(
            SteamEngineControlDecision.REJECT_POSITION,
            validation(false, false, false, 1.0D, true, true).decision()
        );
    }

    @Test
    void unloadedChunkIsRejected() {
        // 越权读取未加载区块内的"他人机器"坐标 → 拒绝。
        assertEquals(
            SteamEngineControlDecision.REJECT_UNLOADED_CHUNK,
            validation(false, true, false, 1.0D, true, true).decision()
        );
    }

    @Test
    void foreignOrDistantMachineCoordinatesAreRejected() {
        // 他人机器坐标：距离超过 8 格（64²）→ REJECT_DISTANCE。
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            validation(false, true, true, 64.0D + Math.ulp(64.0D), true, true).decision()
        );
        // 距离合法但对方块无交互权限 → REJECT_PERMISSION。
        assertEquals(
            SteamEngineControlDecision.REJECT_PERMISSION,
            validation(false, true, true, 1.0D, false, true).decision()
        );
    }

    @Test
    void nonSteamEngineTargetIsRejected() {
        // 坐标指向的是普通方块而非蒸汽机 → REJECT_TARGET，状态不得变化。
        assertEquals(
            SteamEngineControlDecision.REJECT_TARGET,
            validation(false, true, true, 1.0D, true, false).decision()
        );
    }

    @Test
    void spectatorSenderIsRejectedBeforeAnyTargetCheck() {
        assertEquals(
            SteamEngineControlDecision.REJECT_PLAYER,
            validation(true, true, true, 1.0D, true, true).decision()
        );
    }

    @Test
    void everyValidFactYieldsAllowAndBoundaryDistanceIsAccepted() {
        assertEquals(
            SteamEngineControlDecision.ALLOW,
            validation(false, true, true, 64.0D, true, true).decision()
        );
    }

    @Test
    void nonFiniteDistanceIsRejected() {
        // NaN / 无穷大距离（伪造的位置观测）必须 fail-closed。
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            validation(false, true, true, Double.NaN, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            validation(false, true, true, Double.POSITIVE_INFINITY, true, true).decision()
        );
    }
}

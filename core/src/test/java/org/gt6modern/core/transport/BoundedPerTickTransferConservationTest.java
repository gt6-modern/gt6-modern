// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 关键不变量：每 tick 有界传输 + 总量守恒。
 *
 * <p>连续多个 tick 注入超过单 tick 带宽的介质时，每 tick 实际迁移量
 * 不得超过带宽上限；N tick 后的累计迁移量必须恰为
 * min(总注入量, N × 带宽)，既无复制也无意外损失。</p>
 */
class BoundedPerTickTransferConservationTest {
    private static final int TICKS = 5;
    private static final long OFFERED_PER_TICK = 200;

    @Test
    void fluidPipeTransfersAtMostCapacityPerTickAndConservesTotalOverFiveTicks() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        // 木质流体管道：单 tick 带宽上限为定义的 capacity。
        NativeTransportRuntime fluid = new NativeTransportRuntime(
            catalog.byLegacyId(26_000).orElseThrow()
        );
        long bandwidth = fluid.definition().capacity();
        assertTrue(bandwidth > 0, "fluid pipe must declare a positive bandwidth");

        long totalTransferred = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            fluid.beginTick();
            long accepted = fluid.reserve(OFFERED_PER_TICK, false).acceptedUnits();
            assertTrue(accepted <= bandwidth, "tick " + tick + " exceeded bandwidth");
            assertEquals(
                Math.min(OFFERED_PER_TICK, bandwidth),
                accepted,
                "tick " + tick + " must consume min(offered, remaining bandwidth)"
            );
            assertEquals(accepted, fluid.usedUnitsThisTick());
            totalTransferred += accepted;
        }

        long totalOffered = TICKS * OFFERED_PER_TICK;
        assertEquals(Math.min(totalOffered, TICKS * bandwidth), totalTransferred);
    }

    @Test
    void itemPipeTransfersAtMostCapacityPerTickAndConservesTotalOverFiveTicks() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime item = new NativeTransportRuntime(
            catalog.byLegacyId(25_002).orElseThrow()
        );
        long bandwidth = item.definition().capacity();
        assertTrue(bandwidth > 0, "item pipe must declare a positive bandwidth");

        long totalTransferred = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            item.beginTick();
            long accepted = item.reserve(OFFERED_PER_TICK, false).acceptedUnits();
            assertTrue(accepted <= bandwidth, "tick " + tick + " exceeded bandwidth");
            totalTransferred += accepted;
        }

        long totalOffered = TICKS * OFFERED_PER_TICK;
        assertEquals(Math.min(totalOffered, TICKS * bandwidth), totalTransferred);
    }

    @Test
    void simulatedReservationsNeverConsumeBudgetAndPartialOfferIsRespected() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime fluid = new NativeTransportRuntime(
            catalog.byLegacyId(26_000).orElseThrow()
        );
        long bandwidth = fluid.definition().capacity();

        // simulate 查询不能吃掉预算，之后真实注入按剩余带宽截断。
        assertEquals(Math.min(OFFERED_PER_TICK, bandwidth),
            fluid.reserve(OFFERED_PER_TICK, true).acceptedUnits());
        assertEquals(0, fluid.usedUnitsThisTick());

        long partial = bandwidth / 2;
        assertEquals(partial, fluid.reserve(partial, false).acceptedUnits());
        // 剩余带宽内仍可继续注入，但绝不超过上限。
        long second = fluid.reserve(OFFERED_PER_TICK, false).acceptedUnits();
        assertTrue(second <= bandwidth - partial);
        assertEquals(partial + second, fluid.usedUnitsThisTick());
        assertEquals(0, fluid.reserve(1, false).acceptedUnits());
    }

    @Test
    void excessOfferBeyondBandwidthIsBoundedAndNeverNegativeAcrossManyTicks() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        NativeTransportRuntime fluid = new NativeTransportRuntime(
            catalog.byLegacyId(26_000).orElseThrow()
        );
        long bandwidth = fluid.definition().capacity();
        long hugeOffer = Long.MAX_VALUE / 4;

        long totalTransferred = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            fluid.beginTick();
            long accepted = fluid.reserve(hugeOffer, false).acceptedUnits();
            assertTrue(accepted >= 0 && accepted <= bandwidth);
            totalTransferred += accepted;
        }
        assertEquals(TICKS * bandwidth, totalTransferred);
    }

    @Test
    void deterministicCatalogEntriesBackThisTest() {
        // 固定输入：这两个 legacy id 必须稳定存在且种类正确，保证测试可确定性复现。
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        assertEquals(
            TransportKind.FLUID_PIPE,
            catalog.byLegacyId(26_000).orElseThrow().kind()
        );
        assertEquals(
            TransportKind.ITEM_PIPE,
            catalog.byLegacyId(25_002).orElseThrow().kind()
        );
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 关键不变量：网络图 reconnect 合并。
 *
 * <p>A-B-C 连通 → 断开边后分裂为多个组件 → 重新连接后必须合并回
 * 单一组件，revision 单调递增，且成员集合与最初完全一致。</p>
 */
class TransportGraphReconnectMergeTest {
    @Test
    void reconnectingSplitComponentsMergesBackIntoOneWithIdenticalMembership() {
        List<TransportNodeId> ids = List.of(
            node(0, 64, 0), node(1, 64, 0), node(2, 64, 0)
        );
        TransportNodeId a = ids.get(0);
        TransportNodeId b = ids.get(1);
        TransportNodeId c = ids.get(2);

        TransportGraph graph = new TransportGraph();
        ids.forEach(graph::addNode);
        assertTrue(graph.connect(a, b));
        assertTrue(graph.connect(b, c));
        long revisionAfterBuild = graph.topologyRevision();
        assertEquals(1, graph.componentCount());
        Set<TransportNodeId> originalMembership =
            graph.componentOf(a).orElseThrow().nodes();
        assertEquals(Set.copyOf(ids), originalMembership);

        // 断开 A-B：分裂为 {A} 与 {B, C} 两组件。
        assertTrue(graph.disconnect(a, b));
        assertEquals(2, graph.componentCount());
        assertEquals(Set.of(a), graph.componentOf(a).orElseThrow().nodes());
        assertEquals(Set.of(b, c), graph.componentOf(b).orElseThrow().nodes());
        assertTrue(graph.topologyRevision() > revisionAfterBuild);
        long revisionAfterSplit = graph.topologyRevision();

        // 重连 A-B：必须重新合并为单组件。
        assertTrue(graph.connect(a, b));
        assertEquals(1, graph.componentCount());
        assertEquals(
            Set.copyOf(ids),
            graph.componentOf(a).orElseThrow().nodes()
        );
        assertEquals(
            graph.componentOf(a).orElseThrow(),
            graph.componentOf(c).orElseThrow()
        );
        assertTrue(graph.topologyRevision() > revisionAfterSplit);
        assertEquals(Set.copyOf(ids), graph.nodes());
        assertEquals(2, graph.edgeCount());
    }

    @Test
    void reconnectIsIdempotentForRevisionAndMembershipStaysOriginal() {
        TransportNodeId a = node(0, 64, 0);
        TransportNodeId b = node(1, 64, 0);
        TransportNodeId c = node(1, 64, 1);
        TransportGraph graph = new TransportGraph();
        List.of(a, b, c).forEach(graph::addNode);
        graph.connect(a, b);
        graph.connect(b, c);
        Set<TransportNodeId> originalMembership =
            graph.componentOf(a).orElseThrow().nodes();

        graph.disconnect(a, b);
        assertEquals(2, graph.componentCount());
        assertTrue(graph.connect(a, b));
        long revisionAfterReconnect = graph.topologyRevision();

        // 已存在的边重连请求被幂等拒绝，不改变拓扑，也不推进 revision。
        assertFalse(graph.connect(a, b));
        assertEquals(revisionAfterReconnect, graph.topologyRevision());
        assertEquals(1, graph.componentCount());
        assertEquals(originalMembership, graph.componentOf(a).orElseThrow().nodes());
    }

    @Test
    void removingAndReaddingTheBridgeNodeRebuildsTheOriginalSingleComponent() {
        // 移除铰接节点 B 再重新加入并重连，同样必须合并回最初成员集合。
        TransportNodeId a = node(0, 64, 0);
        TransportNodeId b = node(1, 64, 0);
        TransportNodeId c = node(2, 64, 0);
        TransportGraph graph = new TransportGraph();
        List.of(a, b, c).forEach(graph::addNode);
        graph.connect(a, b);
        graph.connect(b, c);
        Set<TransportNodeId> originalMembership =
            graph.componentOf(a).orElseThrow().nodes();

        assertTrue(graph.removeNode(b));
        assertEquals(2, graph.componentCount());
        assertTrue(graph.addNode(b));
        assertTrue(graph.connect(a, b));
        assertTrue(graph.connect(b, c));

        assertEquals(1, graph.componentCount());
        assertEquals(originalMembership, graph.componentOf(a).orElseThrow().nodes());
        assertEquals(2, graph.edgeCount());
    }

    private static TransportNodeId node(int x, int y, int z) {
        return new TransportNodeId("minecraft:overworld", x, y, z);
    }
}

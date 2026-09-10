// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-182 locks: the two connection pipes have exactly one blockstate
 * writer (TransportConnectionModelProvider) — they never re-enter the
 * transport catalog placeholder loop — and their generated outputs are the
 * connection multipart presentation.
 */
class TransportPipeBlockstateOwnershipTest {
    private static final String[] CONNECTION_PIPES = {
        "bronze_fluid_pipe", "brass_item_pipe"
    };

    @Test
    void connectionPipesAreExcludedFromTheTransportCatalogLoop() {
        List<String> catalogPaths = Gt6Blocks.catalogTransportBlocks().keySet().stream()
            .map(id -> id.getPath())
            .toList();
        for (String pipe : CONNECTION_PIPES) {
            assertFalse(catalogPaths.contains(pipe),
                pipe + " re-entered the transport catalog loop: the blockstate "
                    + "would be double-written (issue #182 regression)");
        }
    }

    @Test
    void theConnectionProviderOwnsExactlyTheTwoPipes() {
        List<String> owned = TransportConnectionModelProvider
            .ownedConnectionPipeIds()
            .stream()
            .map(id -> id.getPath())
            .toList();
        assertEquals(List.of(CONNECTION_PIPES), owned);
    }

    @Test
    void generatedOutputsAreTheConnectionMultipartPresentation()
        throws IOException {
        for (String pipe : CONNECTION_PIPES) {
            byte[] blockstate = getClass().getResourceAsStream(
                "/assets/gt6modern/blockstates/" + pipe + ".json"
            ).readAllBytes();
            String json = new String(blockstate, java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("\"multipart\""),
                pipe + " blockstate must be the connection multipart");
            assertTrue(json.contains(pipe + "_center"),
                pipe + " blockstate must reference its center model");
            assertFalse(json.contains("block/block/"),
                pipe + " assets must not use the double-layer block/block/ path");
        }
    }
}

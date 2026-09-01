// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BedrockOreFloorStateTest {
    @Test
    void everyActiveDefinitionLinksToItsPrimaryMaterialDeterministically() {
        List<BedrockOreDefinition> definitions = activeDefinitions();
        assertEquals(72, definitions.size()); // 33 Overworld + 39 Nether registrations.

        List<String> first = definitions.stream()
            .map(BedrockOreFloorState::fromDefinition)
            .map(state -> state.material().toString())
            .toList();
        List<String> second = activeDefinitions().stream()
            .map(BedrockOreFloorState::fromDefinition)
            .map(state -> state.material().toString())
            .toList();
        assertEquals(first, second);
        assertEquals(38, first.stream().distinct().count());
        assertEquals(
            first.subList(0, 33),
            first.subList(33, 66),
            "GEN_FLOOR expansion must retain the same primary order in both catalogs"
        );
        assertEquals(
            List.of(
                "gt6modern:void_quartz",
                "gt6modern:glowstone",
                "gt6modern:gloomstone",
                "gt6modern:efrine",
                "gt6modern:nether_quartz",
                "gt6modern:firestone"
            ),
            first.subList(66, 72),
            "pure-Nether tail must stay linked to the six legacy registrations"
        );
    }

    @Test
    void snapshotRoundTripsAndRejectsSchemaOrCatalogMutation() {
        List<BedrockOreDefinition> definitions = activeDefinitions();
        BedrockOreFloorState state = BedrockOreFloorState.fromDefinition(
            NetherBedrockOres.catalog().definitions().getLast()
        );
        assertEquals(
            state,
            BedrockOreFloorState.restore(state.snapshot(), definitions)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> BedrockOreFloorState.restore(
                new BedrockOreFloorState.Snapshot(2, state.material().toString()),
                definitions
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> BedrockOreFloorState.restore(
                new BedrockOreFloorState.Snapshot(1, "gt6modern:not_in_bedrock_catalog"),
                definitions
            )
        );
    }

    private static List<BedrockOreDefinition> activeDefinitions() {
        List<BedrockOreDefinition> definitions = new ArrayList<>(
            OverworldBedrockOres.catalog().definitions()
        );
        definitions.addAll(NetherBedrockOres.catalog().definitions());
        return List.copyOf(definitions);
    }
}

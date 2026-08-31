// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collection;
import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/** Minecraft-free persisted identity of one generated bedrock-ore floor block. */
public record BedrockOreFloorState(MaterialId material) {
    public static final int SCHEMA_VERSION = 1;

    public BedrockOreFloorState {
        Objects.requireNonNull(material, "material");
    }

    /** Links a placed floor block directly to the winning catalog definition. */
    public static BedrockOreFloorState fromDefinition(BedrockOreDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        return new BedrockOreFloorState(definition.primaryMaterial());
    }

    public Snapshot snapshot() {
        return new Snapshot(SCHEMA_VERSION, material.toString());
    }

    /** Restores only material identities owned by the supplied active catalogs. */
    public static BedrockOreFloorState restore(
        Snapshot snapshot,
        Collection<BedrockOreDefinition> definitions
    ) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(definitions, "definitions");
        if (snapshot.schemaVersion() != SCHEMA_VERSION
                || snapshot.materialId() == null
                || snapshot.materialId().isBlank()) {
            throw new IllegalArgumentException("Invalid bedrock-ore floor snapshot");
        }
        MaterialId material = MaterialId.parse(snapshot.materialId());
        boolean catalogMaterial = definitions.stream()
            .anyMatch(definition -> definition.primaryMaterial().equals(material));
        if (!catalogMaterial) {
            throw new IllegalArgumentException(
                "Unknown bedrock-ore floor material: " + material
            );
        }
        return new BedrockOreFloorState(material);
    }

    public record Snapshot(int schemaVersion, String materialId) {
    }
}

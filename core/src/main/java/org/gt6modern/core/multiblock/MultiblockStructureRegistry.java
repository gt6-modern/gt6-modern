// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of known multiblock structure definitions.
 *
 * <p>Core holds the pure id -> definition map; the platform layer registers
 * concrete structures during startup and looks them up when validating a
 * part's binding.</p>
 */
public final class MultiblockStructureRegistry {

    private final Map<String, MultiblockStructureDefinition> byId = new LinkedHashMap<>();

    /** @throws IllegalArgumentException on duplicate ids. */
    public void register(MultiblockStructureDefinition definition) {
        if (byId.putIfAbsent(definition.id(), definition) != null) {
            throw new IllegalArgumentException("duplicate structure id: " + definition.id());
        }
    }

    public Optional<MultiblockStructureDefinition> byId(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public int size() {
        return byId.size();
    }
}

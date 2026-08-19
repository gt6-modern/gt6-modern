// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.registry.DomainRegistry;

/** Typed material registry backed by the strict deterministic domain registry. */
public final class MaterialRegistry {
    private final DomainRegistry<MaterialId, Material> entries =
        new DomainRegistry<>(Material::id);

    public Material register(Material material) {
        return entries.register(material);
    }

    public Optional<Material> get(MaterialId id) {
        return entries.get(id);
    }

    public Material require(MaterialId id) {
        return entries.require(id);
    }

    public List<Material> values() {
        return entries.values();
    }

    public int size() {
        return entries.size();
    }
}

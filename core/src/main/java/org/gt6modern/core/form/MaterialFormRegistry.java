// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.registry.DomainRegistry;

/** Typed registry for platform-neutral material forms. */
public final class MaterialFormRegistry {
    private final DomainRegistry<MaterialFormId, MaterialForm> entries =
        new DomainRegistry<>(MaterialForm::id);

    public MaterialForm register(MaterialForm form) {
        return entries.register(form);
    }

    public Optional<MaterialForm> get(MaterialFormId id) {
        return entries.get(id);
    }

    public MaterialForm require(MaterialFormId id) {
        return entries.require(id);
    }

    public List<MaterialForm> values() {
        return entries.values();
    }

    public int size() {
        return entries.size();
    }
}

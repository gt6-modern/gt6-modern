// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.gt6modern.core.material.MaterialCatalog;
import org.junit.jupiter.api.Test;

class MaterialSurfaceResourcesTest {
    @Test void allResolvedContentSurfacesReferenceRealGtTextures() {
        var resources = new java.util.TreeSet<String>();
        for (var material : MaterialCatalog.loadDefault().entries()) {
            for (var surface : java.util.List.of(CompleteMaterialAppearance.smooth(material.id()),
                    CompleteMaterialAppearance.molten(material.id()))) {
                var paths = new java.util.ArrayList<String>();
                paths.add(surface.baseTexture());
                paths.addAll(surface.faceOverrides().values());
                surface.overlayTexture().ifPresent(paths::add);
                for (String path : paths) {
                    if (!path.startsWith("gt6modern:")) continue;
                    String resource = "/assets/gt6modern/textures/" + path.substring("gt6modern:".length()) + ".png";
                    assertNotNull(getClass().getResource(resource), material.id() + " -> " + path);
                    resources.add(resource);
                    if (getClass().getResource(resource + ".mcmeta") != null) resources.add(resource + ".mcmeta");
                }
            }
        }
        resources.forEach(path -> System.out.println("H02-SURFACE-RESOURCE " + path));
    }
}

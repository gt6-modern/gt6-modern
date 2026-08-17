// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import org.junit.jupiter.api.Test;

class CompatibilityBaselineTest {
    @Test
    void packagedMetadataSupportsTheOptimizedFpsNeoForgeBaseline() throws IOException {
        Enumeration<URL> resources = getClass().getClassLoader()
            .getResources("META-INF/neoforge.mods.toml");
        String gt6Metadata = null;
        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            String candidate;
            try (var stream = resource.openStream()) {
                candidate = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            if (candidate.contains("modId=\"gt6modern\"")) {
                gt6Metadata = candidate;
                break;
            }
        }

        assertNotNull(gt6Metadata, "Missing generated GT6 Modern mod metadata");
        assertTrue(
            gt6Metadata.contains("versionRange=\"[21.1.230,)\""),
            "GT6 Modern must remain loadable on the pinned Optimized FPS baseline"
        );
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.regex.Pattern;
import org.gt6modern.core.machine.SolidBurningBox;
import org.junit.jupiter.api.Test;

class B03SolidBurningBoxSourceParityTest {
    @Test void allMetalSolidRatesAndEfficiencyMatchPinnedSource() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var source = Path.of(System.getProperty("gt6modern.repoRoot"),
            "legacy-reference/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java");
        var row = Pattern.compile("\\s(11[0156]\\d),\\s+1104.*?NBT_EFFICIENCY,\\s*(\\d+),\\s*NBT_OUTPUT,\\s*(\\d+)");
        var seen = new HashSet<Integer>();
        for (var line : Files.readAllLines(source)) {
            if (!line.contains("Burning Box (Solid,")) continue;
            var match = row.matcher(line);
            assertTrue(match.find(), line);
            int id = Integer.parseInt(match.group(1));
            assertTrue(seen.add(id));
            var box = new SolidBurningBox(id);
            assertEquals(Integer.parseInt(match.group(2)), box.efficiency(), "efficiency " + id);
            assertEquals(Integer.parseInt(match.group(3)), box.rate(), "rate " + id);
            assertTrue(line.contains("FM.Furnace") && line.contains("TD.Energy.HU"), line);
        }
        assertEquals(26, seen.size());
        for (int id = 1100; id <= 1112; id++) {
            assertTrue(seen.contains(id));
            assertTrue(seen.contains(id + 50));
        }
    }
}

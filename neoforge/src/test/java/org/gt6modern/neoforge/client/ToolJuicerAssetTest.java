// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolJuicerAssetTest {
    @Test void allTwelveJuicerSourceLayersArePackagedWithoutPixelChanges() {
        // Exact PNG bytes from pinned3703e403 assets/gregtech/textures/blocks/machines/tools/juicer.
        var colored = Map.of(
            "bottom", "c256f5702a40de69120972a020024ef47be7d6041b3bdc163d0df4c289e971a1",
            "insides", "e6ce4f96c5fbf7f4fe3088e72899827608d9b46f5d0948873e5089c864197251",
            "middleside", "c256f5702a40de69120972a020024ef47be7d6041b3bdc163d0df4c289e971a1",
            "middletop", "c256f5702a40de69120972a020024ef47be7d6041b3bdc163d0df4c289e971a1",
            "sides", "1944346bd9064a4960f5e28a1393a23aeeb88c219ddd14526e72676e8c1ea334",
            "top", "59880aac68573de2af64d3b5c661ec11b00226d1ea783d0619c6a8ca97c95b60");
        assertAll(colored.entrySet().stream().map(entry -> () -> {
            verify("colored/" + entry.getKey(), entry.getValue());
            verify("overlay/" + entry.getKey(), "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        }));
    }
    private static void verify(String suffix, String digest) throws Exception {
        var path = "/assets/gt6modern/textures/block/legacy/machines/tools/juicer/" + suffix + ".png";
        try (var stream = ToolJuicerAssetTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Source juicer texture missing: " + path);
            assertEquals(digest, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes())), path);
        }
    }
}

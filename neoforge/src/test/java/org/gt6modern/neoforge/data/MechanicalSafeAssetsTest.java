// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class MechanicalSafeAssetsTest {
    private static final List<String> ASSETS = List.of(
        "assets/gt6modern/textures/block/machine/safes/mechanical/colored/front.png:d11c0ac9ace3cb73c353e6a5b1a81fde432b3741e6bb5e96f719814d81afb8a3",
        "assets/gt6modern/textures/block/machine/safes/mechanical/overlay/front.png:411353d97c020ee3e96f7c393b0c4290b3e9ff888594821c09daff886e6e2088",
        "assets/gt6modern/textures/block/machine/safes/mechanical/colored/back.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/mechanical/overlay/back.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/block/machine/safes/mechanical/colored/side.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/mechanical/overlay/side.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/gui/mechanical_safe.png:e98f0b39414a50ecab0a96bfd7f37ff0e5620e0129f0646427c07a1ca7e812f6");
    @Test void sevenNonLogoCc0AssetsRetainThePinnedBytesIncludingTheFifteenSlotGui() throws Exception {
        for (String row : ASSETS) {
            String[] parts = row.split(":");
            try (var stream = getClass().getResourceAsStream("/" + parts[0])) {
                assertNotNull(stream, parts[0]);
                byte[] bytes = stream.readAllBytes();
                assertEquals(parts[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                var image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertNotNull(image);
                assertEquals(parts[0].contains("/gui/") ? 256 : 16, image.getWidth());
                assertEquals(parts[0].contains("/gui/") ? 256 : 16, image.getHeight());
            }
        }
    }
    @Test void everySafeGetsAllSixSourceFacingStatesIncludingTopAndBottom() {
        for (var entry : org.gt6modern.core.machine.MachineCatalog.loadDefault().entries()) {
            if (!org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)) continue;
            var states = MachineBlockAssetsProvider.facingBlockstateJson(ResourceLocation.parse(entry.id().toString()))
                .getAsJsonObject("variants");
            assertEquals(Set.of("facing=north", "facing=south", "facing=east", "facing=west", "facing=up", "facing=down"), states.keySet());
            assertEquals(270, states.getAsJsonObject("facing=up").get("x").getAsInt());
            assertEquals(90, states.getAsJsonObject("facing=down").get("x").getAsInt());
        }
    }
}

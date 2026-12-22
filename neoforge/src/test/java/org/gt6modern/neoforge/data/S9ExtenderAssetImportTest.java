// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Issue #377: the nine legacy texture directories that the S9 extender/bridge and
 * endergarbage-bin rows resolve to were listed as imported by the "P12-H03 S9 batch 5"
 * paragraph in {@code docs/assets/ASSET_PROVENANCE.md} but were in fact absent from the
 * tree and from the P12-H02 SHA ledger. Models for 30000/30001/30002/30255 (extenders),
 * 30500-30502/30755 (bridges) and 32709 (endergarbage bin) therefore referenced textures
 * that resolved to nothing and rendered as missing textures.
 *
 * <p>Authority for the file set is each legacy class's {@code Textures.BlockIcons.CustomIcon}
 * call in the pinned tree at {@code 3703e40308c8c030763fd6297dea8b210d2a77b1}:
 * {@code MultiTileEntityExtender} names colored+overlay in/out/side,
 * {@code MultiTileEntityBridge} names only colored+overlay side, and
 * {@code MultiTileEntityEnderGarbageBin} uses colored+overlay bottom/side/top.
 */
class S9ExtenderAssetImportTest {

    private static final String TEX = "/assets/gt6modern/textures/block/machine/";

    /** directory -> the file stems packaged under it, for each layer directory. */
    private static final Map<String, Map<String, List<String>>> IMPORTED = Map.of(
        "extenders/inv",
        Map.of("colored", List.of("in", "out", "side"), "overlay", List.of("in", "out", "side")),
        "extenders/inv_tank",
        Map.of("colored", List.of("in", "out", "side"), "overlay", List.of("in", "out", "side")),
        "extenders/tank",
        Map.of("colored", List.of("in", "out", "side"), "overlay", List.of("in", "out", "side")),
        "extenders/universal",
        Map.of("colored", List.of("in", "out", "side"), "overlay", List.of("in", "out", "side")),
        "extenders/bridge_inv",
        Map.of("colored", List.of("side"), "overlay", List.of("side")),
        "extenders/bridge_inv_tank",
        Map.of("colored", List.of("side"), "overlay", List.of("side")),
        "extenders/bridge_tank",
        Map.of("colored", List.of("side"), "overlay", List.of("side")),
        "extenders/bridge_universal",
        Map.of("colored", List.of("side"), "overlay", List.of("side")),
        "endergarbage/bin",
        Map.of("colored", List.of("bottom", "side", "top"), "overlay", List.of("bottom", "side", "top")));

    @Test
    void everyExtenderAndBinTextureIsPackaged() throws IOException {
        int checked = 0;
        for (Map.Entry<String, Map<String, List<String>>> family : IMPORTED.entrySet()) {
            for (Map.Entry<String, List<String>> layer : family.getValue().entrySet()) {
                for (String texture : layer.getValue()) {
                    String path = TEX + family.getKey() + "/" + layer.getKey() + "/" + texture + ".png";
                    try (InputStream stream = S9ExtenderAssetImportTest.class.getResourceAsStream(path)) {
                        assertNotNull(stream, "Missing imported texture: " + path);
                        byte[] signature = stream.readNBytes(4);
                        assertEquals(4, signature.length, "Truncated PNG: " + path);
                        assertEquals(0x89, Byte.toUnsignedInt(signature[0]), "PNG signature: " + path);
                        assertEquals('P', Byte.toUnsignedInt(signature[1]), "PNG signature: " + path);
                        assertEquals('N', Byte.toUnsignedInt(signature[2]), "PNG signature: " + path);
                        assertEquals('G', Byte.toUnsignedInt(signature[3]), "PNG signature: " + path);
                    }
                    checked++;
                }
            }
        }
        assertEquals(38, checked, "the nine issue #377 directories carry 38 legacy PNGs");
    }

    /** Guards the table itself: the extender and bridge sets must not silently converge. */
    @Test
    void bridgeSetsCarryOnlySideAndExtendersCarryInOutSide() {
        assertEquals(List.of("side"), IMPORTED.get("extenders/bridge_inv").get("colored"));
        assertEquals(List.of("in", "out", "side"), IMPORTED.get("extenders/inv").get("colored"));
        assertEquals(Map.of("colored", List.of("bottom", "side", "top"),
            "overlay", List.of("bottom", "side", "top")), IMPORTED.get("endergarbage/bin"));
    }
}

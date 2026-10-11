// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import net.minecraft.core.Direction;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.neoforge.machine.SensorPanelCodec;
import org.junit.jupiter.api.Test;

class SensorPanelRendererTest {

    private static SensorPanelCodec.Visual visual(
        SensorMode mode,
        boolean hexadecimal,
        int displayed
    ) {
        return new SensorPanelCodec.Visual(
            mode.legacyByte() & 0xFF,
            hexadecimal,
            displayed,
            0,
            1,
            0,
            Direction.NORTH,
            Direction.SOUTH
        );
    }

    @Test
    void displayDecimalZeroPadsToFiveDigits() {
        assertEquals(
            "65535",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.DISPLAY, false, 65535)
            )
        );
        assertEquals(
            "00050",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.DISPLAY, false, 50)
            )
        );
    }

    @Test
    void displayHexadecimalUppercaseWithPrefix() {
        assertEquals(
            "HABCD",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.DISPLAY, true, 0xABCD)
            )
        );
    }

    @Test
    void percentAppendsMarkerAndKeepsFiveDigits() {
        assertEquals(
            "00050%",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.PERCENT, false, 50)
            )
        );
        assertEquals(
            "H00FF%",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.PERCENT, true, 0xFF)
            )
        );
    }

    @Test
    void fullAndNotFullAreFixedStrings() {
        assertEquals(
            "=100%",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.FULL, false, 12345)
            )
        );
        assertEquals(
            "<100%",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.NOT_FULL, false, 12345)
            )
        );
    }

    @Test
    void comparisonModesUseOperatorPrefixAndFourDigits() {
        assertEquals(
            ">5535",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.GREATER, false, 65535)
            )
        );
        assertEquals(
            "=0001",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.EQUAL, false, 1)
            )
        );
        assertEquals(
            "<0001",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.SMALLER, false, 1)
            )
        );
        assertEquals(
            "~0001",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.SCALE, false, 1)
            )
        );
    }

    @Test
    void comparisonHexadecimalFourDigitsNoHPrefix() {
        assertEquals(
            ">ABCD",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.GREATER, true, 0xABCD)
            )
        );
        assertEquals(
            "~00FF",
            SensorPanelRenderer.formatDisplay(
                visual(SensorMode.SCALE, true, 0xFF)
            )
        );
    }

    @Test
    void unitSymbolMapsKnownLegacyClasses() {
        assertEquals(Optional.of("K"), SensorPanelRenderer.unitSymbol("MultiTileEntityThermometer"));
        assertEquals(Optional.of("L"), SensorPanelRenderer.unitSymbol("MultiTileEntityFluidometer"));
        assertEquals(Optional.of("m\u00B3"), SensorPanelRenderer.unitSymbol("MultiTileEntityBucketometer"));
        assertEquals(Optional.of("dam\u00B3"), SensorPanelRenderer.unitSymbol("MultiTileEntityKiloBucketometer"));
        assertEquals(Optional.of("g"), SensorPanelRenderer.unitSymbol("MultiTileEntityWeightometerLight"));
        assertEquals(Optional.of("kg"), SensorPanelRenderer.unitSymbol("MultiTileEntityWeightometerMedium"));
        assertEquals(Optional.of("t"), SensorPanelRenderer.unitSymbol("MultiTileEntityWeightometerHeavy"));
        assertEquals(Optional.of("kt"), SensorPanelRenderer.unitSymbol("MultiTileEntityWeightometerSuperHeavy"));
        assertEquals(Optional.of("\u03B8"), SensorPanelRenderer.unitSymbol("MultiTileEntityChronometer"));
        assertEquals(Optional.of("\u03B8"), SensorPanelRenderer.unitSymbol("MultiTileEntityTPSmeter"));
        assertEquals(Optional.of("EU"), SensorPanelRenderer.unitSymbol("MultiTileEntityElectrometer"));
        assertEquals(Optional.of("LU"), SensorPanelRenderer.unitSymbol("MultiTileEntityLaserometer"));
        assertEquals(Optional.of("RU"), SensorPanelRenderer.unitSymbol("MultiTileEntityTachometer"));
        assertEquals(Optional.of("G"), SensorPanelRenderer.unitSymbol("MultiTileEntityGibblometer"));
        assertEquals(Optional.of("G"), SensorPanelRenderer.unitSymbol("MultiTileEntityKiloGibblometer"));
        assertEquals(Optional.of("N"), SensorPanelRenderer.unitSymbol("MultiTileEntityGeigerCounter"));
        assertEquals(Optional.of("~"), SensorPanelRenderer.unitSymbol("MultiTileEntityProgressmeter"));
        assertEquals(Optional.of("\u263A"), SensorPanelRenderer.unitSymbol("MultiTileEntityPlayerCounter"));
        assertEquals(Optional.of("\u2600"), SensorPanelRenderer.unitSymbol("MultiTileEntityLuminometer"));
    }

    @Test
    void unknownAndItemUnitsAreEmpty() {
        assertTrue(SensorPanelRenderer.unitSymbol((String) null).isEmpty());
        assertTrue(SensorPanelRenderer.unitSymbol("some.other.Item").isEmpty());
        assertFalse(SensorPanelRenderer.unitSymbol("MultiTileEntityThermometer").isEmpty());
    }

    @Test
    void visualRejectsIdenticalFrontAndInput() {
        assertThrows(IllegalArgumentException.class, () -> new SensorPanelCodec.Visual(
            SensorMode.DISPLAY.legacyByte() & 0xFF,
            false,
            0,
            0,
            1,
            0,
            Direction.NORTH,
            Direction.NORTH
        ));
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Reviewed Cell/Barrel registration policies from pinned Loader_MultiTileEntities. */
public record CatalogFluidStorageDefinition(
    int legacyId, long capacityMb, long maximumTemperatureKelvin, boolean cell,
    boolean gasProof, boolean acidProof, boolean plasmaProof, boolean magicProof,
    boolean simpleOnly, boolean keepsFilter
) {
    public CatalogFluidStorageDefinition {
        if (capacityMb <= 0 || maximumTemperatureKelvin <= 0) throw new IllegalArgumentException("Invalid fluid storage definition");
    }
    public boolean accepts(CeramicJugFluid fluid, boolean simple) {
        return fluid != null && !fluid.powerConducting()
            && (gasProof || fluid.phase() != CeramicJugFluid.Phase.GAS)
            && (acidProof || !fluid.acid()) && (plasmaProof || !fluid.plasma())
            && (magicProof || !fluid.magic()) && (!simpleOnly || simple)
            && (cell ? fluid.temperatureKelvin() <= maximumTemperatureKelvin
                : fluid.temperatureKelvin() < maximumTemperatureKelvin);
    }
    /** meltingPoint is supplied by the shared, evaluated material profile. */
    public static CatalogFluidStorageDefinition of(int id, long meltingPoint) {
        return switch (id) {
            case 32008 -> new CatalogFluidStorageDefinition(32008, 8000L, 340, false, false, false, false, true, true, false); // Loader L2143
            case 32009 -> new CatalogFluidStorageDefinition(32009, 64000L, 340, false, false, false, false, true, true, false); // Loader L2145
            case 32010 -> new CatalogFluidStorageDefinition(32010, 16000L, 340, false, false, false, false, true, true, false); // Loader L2144
            case 32016 -> new CatalogFluidStorageDefinition(32016, 64000L, 340, false, false, false, false, true, true, false); // Loader L2146
            case 32017 -> new CatalogFluidStorageDefinition(32017, 16000L, 390, false, false, false, false, true, true, false); // Loader L2148
            case 32018 -> new CatalogFluidStorageDefinition(32018, 64000L, 440, false, false, false, false, true, true, false); // Loader L2149
            case 32019 -> new CatalogFluidStorageDefinition(32019, 16000L, 340, false, false, false, false, true, true, false); // Loader L2142
            case 32020 -> new CatalogFluidStorageDefinition(32020, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, false, true, false, false); // Loader L2155
            case 32021 -> new CatalogFluidStorageDefinition(32021, 4096000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, true, true, false, false); // Loader L2168
            case 32022 -> new CatalogFluidStorageDefinition(32022, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, false, true, false, false); // Loader L2157
            case 32023 -> new CatalogFluidStorageDefinition(32023, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, false, true, false, false); // Loader L2158
            case 32024 -> new CatalogFluidStorageDefinition(32024, 1024000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, true, true, false, false); // Loader L2166
            case 32063 -> new CatalogFluidStorageDefinition(32063, 256000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, true, true, false, false); // Loader L2165
            case 32064 -> new CatalogFluidStorageDefinition(32064, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, false, false, false); // Loader L2152
            case 32066 -> new CatalogFluidStorageDefinition(32066, 8192000L, 10000, false, true, true, true, true, false, false); // Loader L2169
            case 32067 -> new CatalogFluidStorageDefinition(32067, 10000000000L, 1000000000, false, true, true, true, true, false, false); // Loader L2170
            case 32070 -> new CatalogFluidStorageDefinition(32070, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, true, false, false); // Loader L2154
            case 32072 -> new CatalogFluidStorageDefinition(32072, 1000000L, 100000, false, true, true, true, true, false, true); // Loader L2171
            case 32083 -> new CatalogFluidStorageDefinition(32083, 512000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, true, false, false); // Loader L2164
            case 32087 -> new CatalogFluidStorageDefinition(32087, 128000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, true, true, false, false); // Loader L2161
            case 32090 -> new CatalogFluidStorageDefinition(32090, 128000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, true, false, false); // Loader L2159
            case 32093 -> new CatalogFluidStorageDefinition(32093, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, true, true, false, false); // Loader L2156
            case 32102 -> new CatalogFluidStorageDefinition(32102, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, false, false, false); // Loader L2151
            case 32109 -> new CatalogFluidStorageDefinition(32109, 32000L, 390, false, false, false, false, true, true, false); // Loader L2141
            case 32600 -> new CatalogFluidStorageDefinition(32600, 1000L, meltingPoint-10, true, true, false, false, false, false, false); // Loader L1770
            case 32601 -> new CatalogFluidStorageDefinition(32601, 1000L, meltingPoint-10, true, true, false, false, false, false, false); // Loader L1771
            case 32602 -> new CatalogFluidStorageDefinition(32602, 1000L, meltingPoint-10, true, true, false, false, false, false, false); // Loader L1772
            case 32603 -> new CatalogFluidStorageDefinition(32603, 1000L, meltingPoint-10, true, true, false, false, false, false, false); // Loader L1773
            case 32604 -> new CatalogFluidStorageDefinition(32604, 1000L, meltingPoint-10, true, true, true, false, false, false, false); // Loader L1774
            case 32605 -> new CatalogFluidStorageDefinition(32605, 1000L, 2700, true, true, true, false, true, false, false); // Loader L1775
            case 32606 -> new CatalogFluidStorageDefinition(32606, 1000L, meltingPoint-10, true, true, false, false, false, false, false); // Loader L1778
            case 32607 -> new CatalogFluidStorageDefinition(32607, 1000L, meltingPoint-50, true, true, false, false, false, false, false); // Loader L1779
            case 32608 -> new CatalogFluidStorageDefinition(32608, 1000L, meltingPoint-50, true, true, false, false, false, false, false); // Loader L1780
            case 32609 -> new CatalogFluidStorageDefinition(32609, 1000L, meltingPoint-50, true, true, false, false, false, false, false); // Loader L1781
            case 32610 -> new CatalogFluidStorageDefinition(32610, 1000L, meltingPoint-50, true, true, false, false, false, false, false); // Loader L1783
            case 32611 -> new CatalogFluidStorageDefinition(32611, 1000L, meltingPoint-50, true, true, true, false, false, false, false); // Loader L1784
            case 32612 -> new CatalogFluidStorageDefinition(32612, 1000L, meltingPoint-50, true, true, false, false, false, false, false); // Loader L1786
            case 32613 -> new CatalogFluidStorageDefinition(32613, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1788
            case 32614 -> new CatalogFluidStorageDefinition(32614, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1789
            case 32615 -> new CatalogFluidStorageDefinition(32615, 1000L, meltingPoint-50, true, true, true, false, true, false, false); // Loader L1790
            case 32616 -> new CatalogFluidStorageDefinition(32616, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1795
            case 32617 -> new CatalogFluidStorageDefinition(32617, 1000L, meltingPoint-50, true, true, false, true, true, false, false); // Loader L1796
            case 32618 -> new CatalogFluidStorageDefinition(32618, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1797
            case 32619 -> new CatalogFluidStorageDefinition(32619, 1000L, meltingPoint-50, true, true, true, false, true, false, false); // Loader L1800
            case 32620 -> new CatalogFluidStorageDefinition(32620, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1801
            case 32621 -> new CatalogFluidStorageDefinition(32621, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1806
            case 32622 -> new CatalogFluidStorageDefinition(32622, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1807
            case 32623 -> new CatalogFluidStorageDefinition(32623, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1808
            case 32624 -> new CatalogFluidStorageDefinition(32624, 1000L, 2700, true, true, true, false, true, false, false); // Loader L1776
            case 32625 -> new CatalogFluidStorageDefinition(32625, 1000L, meltingPoint-10, true, true, true, false, true, false, false); // Loader L1777
            case 32626 -> new CatalogFluidStorageDefinition(32626, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1798
            case 32627 -> new CatalogFluidStorageDefinition(32627, 1000L, meltingPoint-50, true, true, true, false, true, false, false); // Loader L1802
            case 32628 -> new CatalogFluidStorageDefinition(32628, 1000L, meltingPoint-50, true, true, true, false, true, false, false); // Loader L1803
            case 32629 -> new CatalogFluidStorageDefinition(32629, 1000L, meltingPoint-50, true, true, true, false, true, false, false); // Loader L1804
            case 32630 -> new CatalogFluidStorageDefinition(32630, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1805
            case 32631 -> new CatalogFluidStorageDefinition(32631, 1000L, Integer.MAX_VALUE, true, true, true, true, true, false, false); // Loader L1809
            case 32632 -> new CatalogFluidStorageDefinition(32632, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1793
            case 32633 -> new CatalogFluidStorageDefinition(32633, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1792
            case 32634 -> new CatalogFluidStorageDefinition(32634, 1000L, meltingPoint-50, true, true, true, true, true, false, false); // Loader L1787
            case 32635 -> new CatalogFluidStorageDefinition(32635, 1000L, meltingPoint-50, true, true, true, false, false, false, false); // Loader L1782
            case 32636 -> new CatalogFluidStorageDefinition(32636, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1785
            case 32637 -> new CatalogFluidStorageDefinition(32637, 1000L, meltingPoint-50, true, true, false, true, true, false, false); // Loader L1799
            case 32638 -> new CatalogFluidStorageDefinition(32638, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1794
            case 32639 -> new CatalogFluidStorageDefinition(32639, 1000L, meltingPoint-50, true, true, false, false, true, false, false); // Loader L1791
            case 32714 -> new CatalogFluidStorageDefinition(32714, 16000L, 340, false, false, false, false, false, true, false); // Loader L2140
            case 32715 -> new CatalogFluidStorageDefinition(32715, 32000L, 370, false, true, false, false, false, false, false); // Loader L2150
            case 32716 -> new CatalogFluidStorageDefinition(32716, 64000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, false, false, false, false); // Loader L2153
            case 32717 -> new CatalogFluidStorageDefinition(32717, 256000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, true, false, false); // Loader L2162
            case 32718 -> new CatalogFluidStorageDefinition(32718, 256000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, false, true, false, false); // Loader L2163
            case 32719 -> new CatalogFluidStorageDefinition(32719, 4096000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, true, true, true, false, false); // Loader L2167
            case 32733 -> new CatalogFluidStorageDefinition(32733, 8000L, 340, false, false, false, false, false, true, false); // Loader L2136
            case 32734 -> new CatalogFluidStorageDefinition(32734, 32000L, Math.multiplyExact(meltingPoint, 5) / 4, false, false, false, false, true, true, false); // Loader L2147
            case 32742 -> new CatalogFluidStorageDefinition(32742, 128000L, Math.multiplyExact(meltingPoint, 5) / 4, false, true, false, false, false, false, false); // Loader L2160
            case 32752 -> new CatalogFluidStorageDefinition(32752, 8000L, 340, false, false, false, false, false, true, false); // Loader L2137
            case 32753 -> new CatalogFluidStorageDefinition(32753, 8000L, 340, false, false, false, false, false, true, false); // Loader L2138
            case 32754 -> new CatalogFluidStorageDefinition(32754, 8000L, 340, false, false, false, false, false, true, false); // Loader L2139
            default -> throw new IllegalArgumentException("Not a Cell or Barrel: " + id);
        };
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.worldgen.OtherStoneLayerRemainderCatalog.HostOwnership;
import org.gt6modern.core.worldgen.OtherStoneLayerRemainderCatalog.LayerBlocker;
import org.gt6modern.core.worldgen.OtherStoneLayerRemainderCatalog.LayerEntry;
import org.gt6modern.core.worldgen.OtherStoneLayerRemainderCatalog.Summary;
import org.junit.jupiter.api.Test;

/** Locks the audit-only Loader_Worldgen L437-L475 remainder slice. */
class OtherStoneLayerRemainderCatalogTest {

    @Test
    void catalogLocksEveryConstructorInLegacyOrder() {
        assertEquals(
            List.of(
                "shale_eb|440-440|EXTERNAL_ALIAS|MT.STONES.Shale|gt6modern:shale|shale|",
                "shale_pfaa|441-441|EXTERNAL_ALIAS|MT.STONES.Shale|gt6modern:shale|shale|",
                "shale_bop|442-442|EXTERNAL_ALIAS|MT.STONES.Shale|gt6modern:shale|shale|",
                "shale_min|443-443|EXTERNAL_ALIAS|MT.STONES.Shale|gt6modern:shale|shale|",
                "shale_ub|444-444|EXTERNAL_ALIAS|MT.STONES.Shale|gt6modern:shale|shale|",
                "shale_primary|445-445|GT6_OWNED_BARE|MT.STONES.Shale|gt6modern:shale|shale|",
                "slate_min|447-447|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_eb|448-448|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_pfaa|449-449|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_dark_0|450-450|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_dark_1|451-451|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_dark_2|452-452|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_light_0|453-453|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_light_1|454-454|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_sc2_light_2|455-455|EXTERNAL_ALIAS|MT.STONES.Slate|gt6modern:slate|slate|",
                "slate_primary|456-456|GT6_OWNED_BARE|MT.STONES.Slate|gt6modern:slate|slate|",
                "quartzite_red_sand_pfaa|458-460|EXTERNAL_ALIAS|MT.RedSand|gt6modern:red_sand|quartzite|459",
                "quartzite_sand_pfaa|461-463|EXTERNAL_ALIAS|MT.Sand|gt6modern:sand|quartzite|462",
                "quartzite_sand_eb|464-466|EXTERNAL_ALIAS|MT.Sand|gt6modern:sand|quartzite|465",
                "quartzite_siltstone_bop|468-468|EXTERNAL_ALIAS|MT.STONES.Siltstone|gt6modern:siltstone|quartzite|",
                "quartzite_siltstone_ub|469-469|EXTERNAL_ALIAS|MT.STONES.Siltstone|gt6modern:siltstone|quartzite|",
                "quartzite_pfaa|470-470|EXTERNAL_ALIAS|MT.STONES.Quartzite|gt6modern:quartzite|quartzite|",
                "quartzite_ub|471-471|EXTERNAL_ALIAS|MT.STONES.Quartzite|gt6modern:quartzite|quartzite|",
                "quartzite_primary|472-475|GT6_OWNED_BARE|MT.STONES.Quartzite|gt6modern:quartzite|quartzite|473,474"
            ),
            OtherStoneLayerRemainderCatalog.entries().stream()
                .map(OtherStoneLayerRemainderCatalogTest::entryLock)
                .toList()
        );
    }

    @Test
    void summaryConservesFamilyOwnershipAndReadinessTotals() {
        Summary summary = OtherStoneLayerRemainderCatalog.summary();
        assertEquals(24, summary.totalEntries());

        // Conservation 1: all entries belong to exactly one natural family.
        assertEquals(6, summary.shaleEntries());
        assertEquals(10, summary.slateEntries());
        assertEquals(8, summary.quartziteEntries());
        assertEquals(
            summary.totalEntries(),
            summary.shaleEntries() + summary.slateEntries() + summary.quartziteEntries()
        );

        // Conservation 2: every constructor is alias-hosted or GT6-owned bare.
        assertEquals(21, summary.externalAliasEntries());
        assertEquals(3, summary.gt6OwnedBareEntries());
        assertEquals(
            summary.totalEntries(),
            summary.externalAliasEntries() + summary.gt6OwnedBareEntries()
        );

        // Conservation 3: the current-main readiness partition is exhaustive.
        assertEquals(0, summary.currentMainReadyEntries());
        assertEquals(24, summary.deferredEntries());
        assertEquals(
            summary.totalEntries(),
            summary.currentMainReadyEntries() + summary.deferredEntries()
        );
        assertTrue(
            OtherStoneLayerRemainderCatalog.entries().stream()
                .noneMatch(LayerEntry::currentMainReady)
        );
        assertEquals(
            5,
            OtherStoneLayerRemainderCatalog.entries().stream()
                .filter(entry -> entry.blockers().contains(
                    LayerBlocker.MATERIAL_HOST_MISMATCH_MODEL_UNSUPPORTED
                ))
                .count()
        );
    }

    @Test
    void inlineSitesRemainNestedButTheirMaterialsAreAlreadyRegistered() {
        var sites = OtherStoneLayerRemainderCatalog.inlineSites();
        assertEquals(
            List.of(
                "459|MT.Niter|gt6modern:niter|6|40-70|DESERT",
                "462|MT.Niter|gt6modern:niter|6|40-70|DESERT",
                "465|MT.Niter|gt6modern:niter|6|40-70|DESERT",
                "473|MT.CertusQuartz|gt6modern:certus_quartz|16|16-48|",
                "474|MT.OREMATS.Barite|gt6modern:barite|32|0-32|"
            ),
            sites.stream().map(site -> String.join("|",
                Integer.toString(site.legacyLine()),
                site.legacyMaterialSymbol(),
                site.material().toString(),
                Integer.toString(site.chanceDivisor()),
                site.legacyMinimumYInclusive() + "-" + site.legacyMaximumYInclusive(),
                site.biomeGroups().stream().map(Enum::name).collect(Collectors.joining(","))
            )).toList()
        );

        Map<MaterialId, Long> materialCounts = sites.stream().collect(Collectors.groupingBy(
            OtherStoneLayerRemainderCatalog.InlineSite::material,
            Collectors.counting()
        ));
        assertEquals(3L, materialCounts.get(MaterialId.gt6Modern("niter")));
        assertEquals(1L, materialCounts.get(MaterialId.gt6Modern("certus_quartz")));
        assertEquals(1L, materialCounts.get(MaterialId.gt6Modern("barite")));
        assertEquals(5L, materialCounts.values().stream().mapToLong(Long::longValue).sum());

        long aliasSites = OtherStoneLayerRemainderCatalog.entries().stream()
            .filter(entry -> entry.hostOwnership() == HostOwnership.EXTERNAL_ALIAS)
            .mapToLong(entry -> entry.inlineSites().size())
            .sum();
        long bareSites = OtherStoneLayerRemainderCatalog.entries().stream()
            .filter(entry -> entry.hostOwnership() == HostOwnership.GT6_OWNED_BARE)
            .mapToLong(entry -> entry.inlineSites().size())
            .sum();
        assertEquals(3L, aliasSites);
        assertEquals(2L, bareSites);
        assertEquals(5L, aliasSites + bareSites);

        MaterialRegistry registry = StarterMaterials.createRegistry();
        for (var site : sites) {
            assertTrue(
                registry.get(site.material()).isPresent(),
                () -> "Expected registered inline material " + site.material()
            );
        }
        assertEquals(5, OtherStoneLayerRemainderCatalog.summary().registeredInlineMaterials());
        assertEquals(0, OtherStoneLayerRemainderCatalog.summary().missingInlineMaterials());
    }

    @Test
    void formerlyDeferredParentMaterialsAndHostIdentitiesAreNowRegistered() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        List<MaterialId> requiredMaterials = OtherStoneLayerRemainderCatalog.entries().stream()
            .map(LayerEntry::semanticMaterial)
            .distinct()
            .toList();
        assertEquals(
            List.of(
                MaterialId.gt6Modern("shale"),
                MaterialId.gt6Modern("slate"),
                MaterialId.gt6Modern("red_sand"),
                MaterialId.gt6Modern("sand"),
                MaterialId.gt6Modern("siltstone"),
                MaterialId.gt6Modern("quartzite")
            ),
            requiredMaterials
        );
        for (MaterialId material : requiredMaterials) {
            assertTrue(
                registry.get(material).isPresent(),
                () -> "Full layer migration must register its semantic material: " + material
            );
        }

        var migratedHosts = OverworldStoneLayers.layers().stream()
            .map(layer -> layer.stoneBlock().path())
            .collect(Collectors.toSet());
        assertTrue(migratedHosts.contains("shale"));
        assertTrue(migratedHosts.contains("slate"));
        assertTrue(migratedHosts.contains("quartzite"));
    }

    @Test
    void reportAndGroupedRemainderStayDeferred() throws IOException {
        Path repository = repositoryRoot();
        String report = Files.readString(repository.resolve(
            "docs/archive/reports/T127G_W_F_STONE_REMAINDER_OTHER_2026-08-31.zh_CN.md"
        ));
        assertTrue(report.contains("24 = 6 + 10 + 8"));
        assertTrue(report.contains("24 = 21 + 3"));
        assertTrue(report.contains("24 = 0 + 24"));
        assertTrue(report.contains("5 = 3 + 1 + 1"));
        assertTrue(report.contains("5 = 3 + 2"));
        assertTrue(report.contains("审计不会自动把 grouped remainder 翻为 `MIGRATED_NOW`"));

        String adjudication = Files.readString(repository.resolve(
            "migration/generated/t127g-deferred-adjudication.json"
        ));
        assertGroupedRemainder(adjudication, "sl-group-site-remainder", 76);
        assertGroupedRemainder(adjudication, "sl-group-interface-remainder", 31);
        assertGroupedRemainder(adjudication, "sl-group-inline-remainder", 79);
    }

    private static String entryLock(LayerEntry entry) {
        return String.join("|",
            entry.auditId(),
            entry.legacyStartLine() + "-" + entry.legacyEndLine(),
            entry.hostOwnership().name(),
            entry.legacySemanticMaterialSymbol(),
            entry.semanticMaterial().toString(),
            entry.gt6FallbackHostPath(),
            entry.inlineSites().stream()
                .map(site -> Integer.toString(site.legacyLine()))
                .collect(Collectors.joining(","))
        );
    }

    private static void assertGroupedRemainder(String json, String id, int count) {
        int start = json.indexOf("\"id\": \"" + id + "\"");
        assertTrue(start >= 0, "Missing grouped remainder " + id);
        int end = json.indexOf("\n    },", start);
        assertTrue(end > start, "Unterminated grouped remainder " + id);
        String item = json.substring(start, end);
        assertTrue(item.contains("\"ruling\": \"DEFERRED-MATERIAL\""));
        assertTrue(item.contains("\"specialCase\": \"grouped count lock: " + count + "\""));
        assertFalse(item.contains("MIGRATED_NOW"));
    }

    private static Path repositoryRoot() {
        Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(workingDirectory.resolve("docs"))) {
            return workingDirectory;
        }
        Path parent = workingDirectory.getParent();
        assertTrue(parent != null && Files.isDirectory(parent.resolve("docs")));
        return parent;
    }
}

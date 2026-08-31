// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.Activation;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.AuditEntry;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.DirectionMode;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.DirectedPair;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.Disposition;
import org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalog.LegacySite;
import org.junit.jupiter.api.Test;

/** Exact audit locks for Loader_Worldgen.java L481-L571. */
class StoneLayerInterfaceAuditCatalogTest {

    @Test
    void sourceDeclarationsLockTwentyOneActiveCallsAndExcludeCommentedLine537() {
        assertEquals(
            List.of(
                "481:BOTH_SIDES:coal>stone:3",
                "486:BOTH_SIDES:lignite>stone:3",
                "491:BOTH_SIDES:oil_shale>stone:3",
                "496:BOTH_SIDES:komatiite>basalt:1",
                "499:BOTH_SIDES:gabbro>basalt:1",
                "502:BOTH_SIDES:limestone>basalt:2",
                "506:TOP_BOTTOM:dolomite>diorite:2",
                "510:BOTH_SIDES:dolomite>sylvite:1",
                "513:BOTH_SIDES:dolomite>quartzite:6",
                "521:BOTH_SIDES:talc>salt:1",
                "524:BOTH_SIDES:chalk>quartzite:3",
                "529:BOTH_SIDES:rhyolite>quartzite:1",
                "532:BOTH_SIDES:gneiss>gypsum:2",
                "541:BOTH_SIDES:granite>salt:1",
                "544:BOTH_SIDES:granite>sylvite:1",
                "547:BOTH_SIDES:granite_red>gneiss:2",
                "551:BOTH_SIDES:granite_black>gneiss:2",
                "555:BOTH_SIDES:granite_black>marble:4",
                "561:TOP_BOTTOM:granite_black>basalt:3",
                "566:BOTH_SIDES:granite_black>granite:1",
                "569:BOTH_SIDES:granite_black>granite_red:1"
            ),
            StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
                .map(declaration -> declaration.sourceLine() + ":" + declaration.mode()
                    + ":" + path(declaration.firstMaterial()) + ">"
                    + path(declaration.secondMaterial()) + ":" + declaration.sites().size())
                .toList()
        );
        assertEquals(19, StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
            .filter(declaration -> declaration.mode() == DirectionMode.BOTH_SIDES)
            .count());
        assertEquals(2, StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
            .filter(declaration -> declaration.mode() == DirectionMode.TOP_BOTTOM)
            .count());
        assertFalse(StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
            .anyMatch(declaration -> declaration.sourceLine() == 537));
        assertEquals(2, StoneLayerInterfaceAuditCatalog.directedPairs().stream()
            .filter(pair -> pair.sourceLine() == 532)
            .count());
    }

    @Test
    void directedExpansionLocksOrderOrientationAndFortyPairTotal() {
        assertEquals(
            List.of(
                "0:481:coal>stone", "1:481:stone>coal",
                "2:486:lignite>stone", "3:486:stone>lignite",
                "4:491:oil_shale>stone", "5:491:stone>oil_shale",
                "6:496:komatiite>basalt", "7:496:basalt>komatiite",
                "8:499:gabbro>basalt", "9:499:basalt>gabbro",
                "10:502:limestone>basalt", "11:502:basalt>limestone",
                "12:506:dolomite>diorite",
                "13:510:dolomite>sylvite", "14:510:sylvite>dolomite",
                "15:513:dolomite>quartzite", "16:513:quartzite>dolomite",
                "17:521:talc>salt", "18:521:salt>talc",
                "19:524:chalk>quartzite", "20:524:quartzite>chalk",
                "21:529:rhyolite>quartzite", "22:529:quartzite>rhyolite",
                "23:532:gneiss>gypsum", "24:532:gypsum>gneiss",
                "25:541:granite>salt", "26:541:salt>granite",
                "27:544:granite>sylvite", "28:544:sylvite>granite",
                "29:547:granite_red>gneiss", "30:547:gneiss>granite_red",
                "31:551:granite_black>gneiss", "32:551:gneiss>granite_black",
                "33:555:granite_black>marble", "34:555:marble>granite_black",
                "35:561:granite_black>basalt",
                "36:566:granite_black>granite", "37:566:granite>granite_black",
                "38:569:granite_black>granite_red", "39:569:granite_red>granite_black"
            ),
            StoneLayerInterfaceAuditCatalog.directedPairs().stream()
                .map(pair -> pair.ordinal() + ":" + pair.sourceLine() + ":"
                    + path(pair.topMaterial()) + ">" + path(pair.bottomMaterial()))
                .toList()
        );
        assertEquals(40, StoneLayerInterfaceAuditCatalog.directedPairs().size());
        assertEquals(40, StoneLayerInterfaceAuditCatalog.directedPairs().stream()
            .map(StoneLayerInterfaceAuditCatalogTest::key)
            .distinct()
            .count());
    }

    @Test
    void allFortyFourActiveSourceSitesLockLineWeightBandBiomeAndGate() {
        assertEquals(
            List.of(
                "482:amber:4:30:70:OCEAN_BEACH:ALWAYS",
                "483:amber:8:30:70:RIVER_LAKE:ALWAYS",
                "484:dominican_amber:8:30:70:SHROOM:ALWAYS",
                "487:amber:4:30:70:OCEAN_BEACH:ALWAYS",
                "488:amber:8:30:70:RIVER_LAKE:ALWAYS",
                "489:dominican_amber:8:30:70:SHROOM:ALWAYS",
                "492:amber:4:30:70:OCEAN_BEACH:ALWAYS",
                "493:amber:8:30:70:RIVER_LAKE:ALWAYS",
                "494:dominican_amber:8:30:70:SHROOM:ALWAYS",
                "497:perlite:4:0:16:-:ALWAYS",
                "500:perlite:4:0:16:-:ALWAYS",
                "503:ilmenite:8:0:32:-:ALWAYS",
                "504:rutile:12:0:32:-:ALWAYS",
                "507:opal:64:48:64:-:ALWAYS",
                "508:diatomite:16:16:64:-:ALWAYS",
                "511:iodine_salt:12:32:64:-:ALWAYS",
                "514:kyanite:16:32:72:-:ALWAYS",
                "515:lepidolite:32:16:48:-:ALWAYS",
                "516:spodumene:32:32:64:-:ALWAYS",
                "517:tantalite:128:16:48:-:HBM_ABSENT",
                "518:columbite:128:16:48:-:HBM_ABSENT",
                "519:coltan:32:8:56:-:HBM_ABSENT",
                "522:borax:8:16:48:-:ALWAYS",
                "525:asbestos:4:0:48:-:ALWAYS",
                "526:talc:4:0:80:-:ALWAYS",
                "527:glauconite:4:32:80:-:ALWAYS",
                "530:alunite:4:32:80:-:ALWAYS",
                "533:mirabilite:8:16:64:-:ALWAYS",
                "534:trona:8:16:64:-:ALWAYS",
                "542:zeolite:8:16:48:-:ALWAYS",
                "545:pollucite:8:16:48:-:ALWAYS",
                "548:vermiculite:8:48:80:-:ALWAYS",
                "549:asbestos:64:16:48:-:ALWAYS",
                "552:mica:8:16:48:-:ALWAYS",
                "553:biotite:16:16:48:-:ALWAYS",
                "556:lapis:8:0:48:-:ALWAYS",
                "557:sodalite:16:0:48:-:ALWAYS",
                "558:lazurite:16:0:48:-:ALWAYS",
                "559:pyrite:16:0:48:-:ALWAYS",
                "562:diamond:64:0:32:-:ALWAYS",
                "563:pink_diamond:32:0:32:JUNGLE:ALWAYS",
                "564:graphite:8:0:32:-:ALWAYS",
                "567:zircon:24:0:32:-:ALWAYS",
                "570:zircon:24:0:32:-:ALWAYS"
            ),
            StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
                .flatMap(declaration -> declaration.sites().stream())
                .map(StoneLayerInterfaceAuditCatalogTest::siteFact)
                .toList()
        );
        assertEquals(44, StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
            .mapToInt(declaration -> declaration.sites().size())
            .sum());
        assertEquals(3, StoneLayerInterfaceAuditCatalog.sourceDeclarations().stream()
            .flatMap(declaration -> declaration.sites().stream())
            .filter(site -> site.activation() == Activation.HBM_ABSENT)
            .count());
    }

    @Test
    void currentMainConservesNineMigratedPlusThirtyOneDeferredWithNoNewRuntimePair() {
        List<AuditEntry> audit = StoneLayerInterfaceAuditCatalog.currentMainAudit();
        assertEquals(40, audit.size());
        assertEquals(9, count(audit, Disposition.ALREADY_MIGRATED));
        assertEquals(0, count(audit, Disposition.RUNTIME_READY_NEW));
        assertEquals(31, count(audit, Disposition.DEFERRED_ENDPOINT_NOT_READY));
        assertEquals(40, 9 + 31);
        assertEquals(83, audit.stream().map(AuditEntry::pair)
            .mapToInt(pair -> pair.sites().size()).sum());
        assertEquals(19, audit.stream()
            .filter(entry -> entry.disposition() == Disposition.ALREADY_MIGRATED)
            .map(AuditEntry::pair)
            .mapToInt(pair -> pair.sites().size()).sum());
        assertEquals(64, audit.stream()
            .filter(entry -> entry.disposition() == Disposition.DEFERRED_ENDPOINT_NOT_READY)
            .map(AuditEntry::pair)
            .mapToInt(pair -> pair.sites().size()).sum());

        assertTrue(audit.stream()
            .filter(entry -> entry.disposition() == Disposition.ALREADY_MIGRATED)
            .allMatch(AuditEntry::bothEndpointsRuntimeReady));
        assertTrue(audit.stream()
            .filter(entry -> entry.disposition() == Disposition.DEFERRED_ENDPOINT_NOT_READY)
            .noneMatch(AuditEntry::bothEndpointsRuntimeReady));

        Set<String> auditedMigrated = audit.stream()
            .filter(entry -> entry.disposition() == Disposition.ALREADY_MIGRATED)
            .map(entry -> key(entry.pair()))
            .collect(Collectors.toSet());
        Set<String> runtimeMigrated = StoneLayerOreTables.INTERFACE_ENTRIES.stream()
            .map(entry -> path(entry.topMaterial()) + ">" + path(entry.bottomMaterial()))
            .collect(Collectors.toSet());
        assertEquals(runtimeMigrated, auditedMigrated);
    }

    @Test
    void existingNineRuntimeEntriesMatchTheAuditedSourceFacts() {
        Map<String, DirectedPair> expected = StoneLayerInterfaceAuditCatalog.currentMainAudit().stream()
            .filter(entry -> entry.disposition() == Disposition.ALREADY_MIGRATED)
            .map(AuditEntry::pair)
            .collect(Collectors.toMap(
                StoneLayerInterfaceAuditCatalogTest::key,
                Function.identity()
            ));

        for (StoneLayerOreTables.InterfaceEntry actual : StoneLayerOreTables.INTERFACE_ENTRIES) {
            DirectedPair pair = expected.get(
                path(actual.topMaterial()) + ">" + path(actual.bottomMaterial())
            );
            assertEquals(pair.sites().size(), actual.sites().size());
            for (int index = 0; index < pair.sites().size(); index++) {
                LegacySite source = pair.sites().get(index);
                StoneLayerOreSite runtime = actual.sites().get(index);
                assertEquals(source.oreMaterial(), runtime.material());
                assertEquals(source.chanceDivisor(), runtime.chanceDivisor());
                assertEquals(source.remappedMinimumYInclusive(), runtime.minimumYInclusive());
                assertEquals(source.remappedMaximumYInclusive(), runtime.maximumYInclusive());
                assertEquals(Set.copyOf(source.biomes()), runtime.biomes());
            }
        }
    }

    private static long count(List<AuditEntry> audit, Disposition disposition) {
        return audit.stream().filter(entry -> entry.disposition() == disposition).count();
    }

    private static String siteFact(LegacySite site) {
        String biomes = site.biomes().isEmpty()
            ? "-"
            : site.biomes().stream().map(Enum::name).collect(Collectors.joining(","));
        return site.sourceLine() + ":" + path(site.oreMaterial()) + ":"
            + site.chanceDivisor() + ":" + site.legacyMinimumYInclusive() + ":"
            + site.legacyMaximumYInclusive() + ":" + biomes + ":" + site.activation();
    }

    private static String key(DirectedPair pair) {
        return path(pair.topMaterial()) + ">" + path(pair.bottomMaterial());
    }

    private static String path(org.gt6modern.core.material.MaterialId material) {
        return material.value().path();
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.WorldgenLocation;
import org.junit.jupiter.api.Test;

class CustomWorldgenRuntimeTest {
    private static final String LARGE = "large\tgt6modern:zz_custom_fixture\ttrue\t200\t206"
        + "\t1\t256\t1\t0\tfalse\tgt6modern:copper\t-\t-\t-"
        + "\tminecraft:overworld\t-\t-\t-\t-\t-\n";
    private static final String VALID = "schemaVersion\t1\n"
        + "small\tgt6modern:custom_fixture\ttrue\t200\t201\t1\tgt6modern:copper"
        + "\tminecraft:overworld\t-\t-\t-\t-\t-\n";
    @Test
    void loadedSmallOreRowActuallyAddsAnAttemptInItsConfiguredBand() {
        CustomWorldgenRuntime runtime = new CustomWorldgenRuntime();
        runtime.reload(VALID);
        // Fixed source builtin bands end below 200. This invokes the actual
        // production small-ore planner; accepting text without applying it
        // cannot produce this copper attempt.
        var generated = runtime.smallOres(OverworldSmallOres.catalog()).plan(
            new WorldgenLocation(NamespacedId.parse("minecraft:overworld"), Set.of(),
                NamespacedId.parse("minecraft:plains"), Set.of()), bound -> 0);
        assertTrue(generated.stream().anyMatch(position -> position.y() == 200
            && position.definition().primaryMaterial().equals(MaterialId.gt6Modern("copper"))),
            "Loaded custom small ore must reach the real planner at Y=200");
    }

    @Test
    void invalidReloadsRetainThePreviouslyWorkingGenerationSnapshot() {
        var runtime = new CustomWorldgenRuntime();
        runtime.reload(VALID);
        for (String invalid : java.util.List.of("schemaVersion\t99\n",
            VALID.replace("gt6modern:copper", "gt6modern:alumina"),
            VALID.replace("minecraft:overworld", "minecraft:the_nether"),
            VALID.replace("200\t201", "320\t321"),
            VALID.replace("\t-\t-\t-\t-\t-", "\t-\tminecraft:plains\t-\t-\t-"))) {
            assertThrows(IllegalArgumentException.class, () -> runtime.reload(invalid));
            assertTrue(hasCustomAttempt(runtime));
        }
    }

    @Test
    void disabledAndRemovedRowsStopGenerating() {
        var runtime = new CustomWorldgenRuntime();
        runtime.reload(VALID.replace("\ttrue\t", "\tfalse\t"));
        assertFalse(hasCustomAttempt(runtime));
        runtime.reload(VALID);
        assertTrue(hasCustomAttempt(runtime));
        runtime.reload("schemaVersion\t1\n");
        assertFalse(hasCustomAttempt(runtime));
    }

    private static boolean hasCustomAttempt(CustomWorldgenRuntime runtime) {
        return runtime.smallOres(OverworldSmallOres.catalog()).plan(
            new WorldgenLocation(NamespacedId.parse("minecraft:overworld"), Set.of(),
                NamespacedId.parse("minecraft:plains"), Set.of()), bound -> 0)
            .stream().anyMatch(position -> position.y() == 200);
    }

    @Test
    void loadedLargeRowParticipatesInTheActualWeightedSelector() {
        var runtime = new CustomWorldgenRuntime();
        runtime.reload("schemaVersion\t1\nlarge\tgt6modern:zz_custom_fixture\ttrue\t200\t206"
            + "\t1\t256\t1\t0\tfalse\tgt6modern:copper\t-\t-\t-"
            + "\tminecraft:overworld\t-\t-\t-\t-\t-\n");
        var catalog = runtime.largeVeins(org.gt6modern.core.worldgen.StarterOverworldOreVeins.catalog());
        var location = new WorldgenLocation(NamespacedId.parse("minecraft:overworld"), Set.of(),
            NamespacedId.parse("minecraft:plains"), Set.of());
        var selected = catalog.selectDefault(location, catalog.defaultSelectionWeight(location) - 1);
        assertEquals("gt6modern:zz_custom_fixture", selected.id().toString());
        assertEquals(200, selected.heightRange().minimumBaseYInclusive());
    }

    @Test
    void resourceBytesAreReadAppliedAndConsumedByTheFeatureCatalogBoundary() {
        // Substitute only the pack I/O boundary; use Resource.open, the real
        // reload listener, strict decoder and the actual feature catalog lookup.
        var pack = (net.minecraft.server.packs.PackResources) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[] {net.minecraft.server.packs.PackResources.class},
            (proxy, method, args) -> { throw new UnsupportedOperationException(method.getName()); });
        var resource = new net.minecraft.server.packs.resources.Resource(pack,
            () -> new java.io.ByteArrayInputStream(VALID.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        var resources = (net.minecraft.server.packs.resources.ResourceManager) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[] {net.minecraft.server.packs.resources.ResourceManager.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getResource")) {
                    assertEquals(CustomWorldgenReloadListener.CONFIG_RESOURCE, args[0]);
                    return java.util.Optional.of(resource);
                }
                throw new UnsupportedOperationException(method.getName());
            });
        var listener = new CustomWorldgenReloadListener();
        try {
            listener.apply(listener.prepare(resources, null), resources, null);
            var catalog = Gt6SmallOreCatalogs.find(Gt6SmallOreCatalogs.overworldSmallOresId()).orElseThrow();
            assertTrue(catalog.plan(new WorldgenLocation(NamespacedId.parse("minecraft:overworld"), Set.of(),
                NamespacedId.parse("minecraft:plains"), Set.of()), bound -> 0).stream()
                .anyMatch(attempt -> attempt.y() == 200));
        } finally {
            CustomWorldgenRuntime.instance().reload("schemaVersion\t1\n");
        }
    }

    @Test
    void missingResourceClearsBothCatalogsWhileOversizedAndIoFailureRetainBoth() {
        // Catch partial publication or clearing on failed resource preparation:
        // both real consumers must retain the working Y=200 entries together.
        var listener = new CustomWorldgenReloadListener();
        var valid = resources(() -> new java.io.ByteArrayInputStream(
            (VALID + LARGE).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        try {
            listener.apply(listener.prepare(valid, null), valid, null);
            assertBothCustomConsumers(true);
            var oversized = resources(() -> new java.io.ByteArrayInputStream(
                new byte[org.gt6modern.core.worldgen.CustomWorldgenSlotConfig.MAX_CONFIG_BYTES + 1]));
            assertThrows(IllegalArgumentException.class,
                () -> listener.apply(listener.prepare(oversized, null), oversized, null));
            assertBothCustomConsumers(true);
            var unreadable = resources(() -> { throw new java.io.IOException("fixture read failure"); });
            assertThrows(java.io.UncheckedIOException.class,
                () -> listener.apply(listener.prepare(unreadable, null), unreadable, null));
            assertBothCustomConsumers(true);
            var missing = resources(null);
            listener.apply(listener.prepare(missing, null), missing, null);
            assertBothCustomConsumers(false);
        } finally {
            CustomWorldgenRuntime.instance().reload("schemaVersion\t1\n");
        }
    }

    private static void assertBothCustomConsumers(boolean expected) {
        var location = new WorldgenLocation(NamespacedId.parse("minecraft:overworld"), Set.of(),
            NamespacedId.parse("minecraft:plains"), Set.of());
        var small = Gt6SmallOreCatalogs.find(Gt6SmallOreCatalogs.overworldSmallOresId()).orElseThrow();
        assertEquals(expected, small.plan(location, bound -> 0).stream()
            .anyMatch(attempt -> attempt.y() == 200));
        var large = Gt6OreVeinCatalogs.find(Gt6OreVeinCatalogs.starterOverworldId()).orElseThrow();
        var selected = large.selectDefault(location, large.defaultSelectionWeight(location) - 1);
        assertEquals(expected, selected.id().toString().equals("gt6modern:zz_custom_fixture"));
    }

    private static net.minecraft.server.packs.resources.ResourceManager resources(
        net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> bytes
    ) {
        var pack = (net.minecraft.server.packs.PackResources) java.lang.reflect.Proxy.newProxyInstance(
            CustomWorldgenRuntimeTest.class.getClassLoader(),
            new Class<?>[] {net.minecraft.server.packs.PackResources.class},
            (proxy, method, args) -> { throw new UnsupportedOperationException(method.getName()); });
        var resource = bytes == null ? java.util.Optional.empty()
            : java.util.Optional.of(new net.minecraft.server.packs.resources.Resource(pack, bytes));
        return (net.minecraft.server.packs.resources.ResourceManager) java.lang.reflect.Proxy.newProxyInstance(
            CustomWorldgenRuntimeTest.class.getClassLoader(),
            new Class<?>[] {net.minecraft.server.packs.resources.ResourceManager.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getResource")) return resource;
                throw new UnsupportedOperationException(method.getName());
            });
    }
}

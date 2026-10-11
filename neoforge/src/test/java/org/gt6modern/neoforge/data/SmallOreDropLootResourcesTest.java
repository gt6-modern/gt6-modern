// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.worldgen.SmallOreDrops;
import org.gt6modern.neoforge.loot.SmallOreDropModifier;
import org.gt6modern.neoforge.registration.SmallOreCarriers;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.junit.jupiter.api.Test;

/**
 * G03 resource locks: the {@code gt6modern:small_ore_drop} global loot
 * modifier is registered, every small-ore carrier is mapped, and the
 * D008 self-drop loot tables stay intact underneath.
 *
 * <p>B01 adaptation: the old multiplier-from-source assumption and the
 * direct-host-dust gate are obsolete. Multipliers and host identity now
 * come from the resolved legacy crushing-target material
 * ({@code RuleMaterialProfiles.require(...).crushing().materialId()}), and
 * host dust is resolved against the resolved target material in the
 * canonical catalog/vanilla provider forms. All prior exclusion, explosion
 * and resource checks are preserved.</p>
 */
class SmallOreDropLootResourcesTest {
    /** D139 carrier namespace: {@code stone_layer_<host>__<material>[_small]_ore}. */
    private static final String STONE_LAYER_PREFIX = "stone_layer_";

    private static JsonObject readResource(String path) throws Exception {
        try (InputStream input = SmallOreDropLootResourcesTest.class
            .getResourceAsStream(path)) {
            assertNotNull(input, "missing resource " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void globalLootModifierIsRegisteredAsADataResource() throws Exception {
        JsonObject modifier = readResource(
            "/data/gt6modern/loot_modifiers/small_ore_drop.json");
        assertEquals("gt6modern:small_ore_drop", modifier.get("type").getAsString());
    }

    /**
     * NeoForge's {@code LootModifier.codecStart} declares {@code conditions}
     * with {@code fieldOf}, so the key is mandatory: without it the modifier
     * fails to decode at runtime ("No key conditions in MapLike"). An empty
     * array is the intended "always apply" form, since
     * {@code AllOfCondition.allOf(List.of())} matches vacuously.
     */
    @Test
    void globalLootModifierDeclaresTheMandatoryConditionsKey() throws Exception {
        JsonObject modifier = readResource(
            "/data/gt6modern/loot_modifiers/small_ore_drop.json");
        assertTrue(modifier.has("conditions"),
            "NeoForge requires a 'conditions' key; omitting it breaks loading");
        assertTrue(modifier.get("conditions").isJsonArray(),
            "'conditions' must be an array");
        assertTrue(modifier.getAsJsonArray("conditions").isEmpty(),
            "the small-ore modifier is unconditional; extra conditions would gate the drop");
    }

    @Test
    void globalLootModifierIsListedInTheNeoforgeRegistryJson() throws Exception {
        try (InputStream input = SmallOreDropLootResourcesTest.class
                .getResourceAsStream("/data/neoforge/loot_modifiers/global_loot_modifiers.json")) {
            assertNotNull(input, "missing /data/neoforge/loot_modifiers/global_loot_modifiers.json");
            // NeoForge canonical registry format: {"replace": bool, "entries": [id, ...]}
            JsonObject registry = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray listed = registry.getAsJsonArray("entries");
            assertTrue(listed.asList().stream().anyMatch(e ->
                "gt6modern:small_ore_drop".equals(e.getAsString())),
                "small_ore_drop modifier not listed for loading");
        }
    }

    /**
     * B01: the spec must reflect the resolved legacy crushing-target material
     * and its own ore multiplier, not the source family material. Source and
     * target ids are canonicalized through the catalog bindings first, since
     * carriers may carry runtime aliases. The old source-profile check is
     * replaced: source profile values are still assertable, but spec
     * assertions now target the resolved target material.
     */
    @Test
    void specUsesTheResolvedTargetMaterialMultipliers() {
        int checked = 0;
        for (SmallOreCarriers.Carrier carrier : SmallOreCarriers.carriers().values()) {
            MaterialId source = canonicalMaterial(carrier.materialPath());
            MaterialId target = CatalogMaterialBindings.catalogId(
                RuleMaterialProfiles.require(source).crushing().materialId());
            SmallOreDrops.Spec spec = SmallOreDropModifier.spec(carrier);
            int expectedOre = resolveOreMultiplier(target);
            assertEquals(expectedOre, spec.oreMultiplier(),
                () -> "target ore multiplier drift for " + carrier.materialPath()
                    + " -> " + target);
            assertEquals(1, spec.oreProcessingMultiplier(),
                () -> "oreProcessingMultiplier must remain the legacy default 1 for "
                    + carrier.materialPath());
            checked++;
        }
        assertTrue(checked > 0, "no carriers were checked: vacuous pass");
    }

    private static MaterialId canonicalMaterial(String materialPath) {
        return CatalogMaterialBindings.catalogId(
            MaterialId.gt6Modern(materialPath));
    }

    /**
     * The legacy source multiplier may still be assertable as a source-profile
     * fact (Malachite 5 / Redstone 4 / Iron 3), but it must no longer be
     * expected to flow through the small-ore spec, since the target replaces
     * the source for small-ore drops.
     */
    @Test
    void sourceMultipliersRemainSourceProfileFacts() {
        assertEquals(5, resolveSourceOreMultiplier("malachite"));
        assertEquals(4, resolveSourceOreMultiplier("redstone"));
        assertEquals(3, resolveSourceOreMultiplier("iron"));
        // Iron's source multiplier is 3, but its small-ore target is hematite;
        // the small-ore spec must therefore report hematite's multiplier, not 3.
        int ironSource = resolveSourceOreMultiplier("iron");
        MaterialId ironTarget =
            RuleMaterialProfiles.require(canonicalMaterial("iron")).crushing().materialId();
        assertEquals(MaterialId.gt6Modern("hematite"), ironTarget,
            "iron crushing target must be exactly hematite for the legacy small-ore path");
        int ironTargetMultiplier = resolveOreMultiplier(ironTarget);
        // Synthetic fixture exercising the deterministic spec adapter semantics.
        // This does NOT claim a registered IRON smallOre carrier exists; the real
        // catalog contains none (ordinary iron ore only). Registered-carrier
        // multiplier coverage is handled by the separate all-carriers test.
        SmallOreCarriers.Carrier ironFixture =
            new SmallOreCarriers.Carrier("iron", java.util.Optional.of("stone"));
        SmallOreDrops.Spec ironSpec = SmallOreDropModifier.spec(ironFixture);
        assertEquals(ironTargetMultiplier, ironSpec.oreMultiplier(),
            "iron small-ore spec must use the target multiplier, not source " + ironSource);
        assertEquals(1, ironSpec.oreProcessingMultiplier());
    }

    private static int resolveOreMultiplier(MaterialId material) {
        return Math.toIntExact(RuleMaterialProfiles.oreMultiplier(material));
    }

    private static int resolveSourceOreMultiplier(String materialPath) {
        return Math.toIntExact(RuleMaterialProfiles.oreMultiplier(
            canonicalMaterial(materialPath)));
    }

    @Test
    void explosionRejectedLootStaysEmpty() {
        ObjectArrayList<ItemStack> emptyLoot = new ObjectArrayList<>();
        ObjectArrayList<ItemStack> crushed = new ObjectArrayList<>(
            List.of(new ItemStack(net.minecraft.world.item.Items.STONE, 3)));
        assertTrue(SmallOreDropModifier.replaceLoot(emptyLoot, crushed).isEmpty(),
            "an explosion-survival-rejected drop must not yield crushed ore");
        assertEquals(crushed, SmallOreDropModifier.replaceLoot(crushed, crushed));
    }

    @Test
    void selfDropLootTablesStayIntactUnderneath() throws Exception {
        JsonObject table = readResource(
            "/data/gt6modern/loot_table/blocks/small_malachite_ore.json");
        assertEquals("minecraft:block", table.get("type").getAsString());
        var pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        var entry = pool.getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("gt6modern:small_malachite_ore", entry.get("name").getAsString());
        assertTrue(pool.toString().contains("survives_explosion"));
    }

    @Test
    void everySmallOreCarrierIsMapped() {
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                SmallOreCarriers.Carrier carrier = SmallOreCarriers.carriers().get(id);
                assertNotNull(carrier, () -> "small-ore carrier not mapped: " + id);
                assertEquals(family.material().id().value().path(),
                    carrier.materialPath());
            }
        }
    }

    /**
     * B01: secondary host dust must resolve against the resolved target
     * material / canonical catalog forms rather than the raw source family
     * path. Every mapped carrier must declare a host, and presence is
     * checked via the canonical dust provider forms (catalog OR vanilla OR
     * an exact registered direct dust). {@code dust_tiny} is not an
     * acceptable substitute for host dust.
     */
    @Test
    void secondaryHostsResolveToCanonicalDust() {
        int checked = 0;
        for (SmallOreCarriers.Carrier carrier : SmallOreCarriers.carriers().values()) {
            String hostPath = carrier.secondaryHostPath().orElseThrow(
                () -> new AssertionError(
                    "mapped small-ore carrier missing secondary host: " + carrier.materialPath()));
            MaterialId host = canonicalMaterial(hostPath);
            boolean supported = CatalogMaterialBindings
                .vanillaItem(host, "dust").isPresent()
                || org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
                    .supports(host, "dust")
                || dustFormRegistered(host);
            assertTrue(supported,
                () -> "resolved host dust unsupported for " + hostPath
                    + " (carrier " + carrier.materialPath() + ")");
            SmallOreDrops.Spec spec = SmallOreDropModifier.spec(carrier);
            assertTrue(spec.secondaryHostMaterial().isPresent(),
                () -> "secondary host not carried through spec for host " + hostPath);
            assertEquals(hostPath, spec.secondaryHostMaterial().get().value().path(),
                () -> "secondary host material drift for host " + hostPath);
            checked++;
        }
        assertTrue(checked > 0, "no secondary-host carriers were checked: vacuous pass");
    }

    private static boolean dustFormRegistered(MaterialId material) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", material.value().path() + "_dust");
        return org.gt6modern.neoforge.registration.Gt6Items.materialFormItems()
            .containsKey(id);
    }

    /**
     * B01: every mapped small carrier must resolve to exactly the host its
     * block-id prefix advertises, and the independent expected host set must
     * be exactly the four canonical hosts. A carrier silently missing, a
     * wrong host mapping, or an unexpected fifth host all fail.
     */
    @Test
    void allFourHostMappingsResolveIndependently() {
        java.util.Set<String> expectedHosts = new java.util.TreeSet<>();
        int checked = 0;
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                String expectedHost = hostFromSmallOreId(id.getPath());
                expectedHosts.add(expectedHost);
                SmallOreCarriers.Carrier carrier = SmallOreCarriers.carriers().get(id);
                assertNotNull(carrier,
                    () -> "small-ore carrier not mapped: " + id);
                assertEquals(expectedHost, carrier.secondaryHostPath().orElseThrow(
                        () -> new AssertionError("carrier missing secondary host: " + id)),
                    () -> "host mapping drift for " + id);
                checked++;
            }
        }
        assertTrue(checked > 0, "no carriers were checked: vacuous pass");
        assertEquals(
            new java.util.TreeSet<>(List.of("stone", "sand", "netherrack", "endstone")),
            expectedHosts,
            "expected host surface must be exactly the four canonical hosts");
    }

    private static String hostFromSmallOreId(String path) {
        if (path.startsWith("netherrack_")) {
            return "netherrack";
        }
        if (path.startsWith("end_stone_")) {
            return "endstone";
        }
        if (path.startsWith("sand_")) {
            return "sand";
        }
        return "stone";
    }

    /**
     * D147 exclusion (DECISIONS.md D147 / L508: "Stone-layer small carriers
     * keep the D139 self-drop policy"): D139's {@code stone_layer_*} carriers
     * must never enter this drop lane, otherwise the completed 5,160-carrier
     * G04 package would silently lose its identity-preserving self-drop and
     * start dropping crushed material. The family surface that feeds the
     * carrier map, the resulting carrier map, and the one-to-one mapping
     * between them are asserted separately so each guard can fail on its own.
     */
    @Test
    void stoneLayerCarriersNeverEnterTheCarrierMap() {
        List<ResourceLocation> leaked = new ArrayList<>();
        for (ResourceLocation id : SmallOreCarriers.carriers().keySet()) {
            if (id.getPath().startsWith(STONE_LAYER_PREFIX)) {
                leaked.add(id);
            }
        }
        assertTrue(leaked.isEmpty(),
            () -> "D147 violation: D139 stone-layer carriers entered gt6modern:small_ore_drop "
                + "and would lose their D139 self-drop: " + leaked);
    }

    @Test
    void stoneLayerCarriersNeverEnterTheFamilySurface() {
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                assertFalse(id.getPath().startsWith(STONE_LAYER_PREFIX),
                    () -> "D147 violation: StarterOreBlockFamilies feeds the D139 stone-layer "
                        + "carrier " + id + " into the small-ore drop lane");
            }
        }
    }

    @Test
    void smallOreCarrierMapMirrorsTheFamilySurface() {
        int familyIds = 0;
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            familyIds += family.smallOreIds().size();
        }
        assertEquals(familyIds, SmallOreCarriers.carriers().size(),
            "the small-ore carrier map must mirror the family surface one-to-one; a mismatch "
                + "means a candidate id was silently skipped instead of excluded by D147");
    }
}

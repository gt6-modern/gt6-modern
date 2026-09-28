// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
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
 */
class SmallOreDropLootResourcesTest {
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

    @Test
    void specUsesTheReviewedMaterialMultipliers() {
        assertEquals(5, reviewedMultiplier("malachite"));
        assertEquals(4, reviewedMultiplier("redstone"));
        assertEquals(3, reviewedMultiplier("iron"));
        for (SmallOreCarriers.Carrier carrier : SmallOreCarriers.carriers().values()) {
            if (reviewedMultiplier(carrier.materialPath()) == 1) continue; // no reviewed profile: legacy 1x1 default
            SmallOreDrops.Spec spec = SmallOreDropModifier.spec(carrier);
            int expected = reviewedMultiplier(carrier.materialPath());
            assertEquals(expected,
                spec.oreMultiplier() * spec.oreProcessingMultiplier(),
                () -> "carrier multiplier drift: " + carrier.materialPath());
        }
    }

    private static int reviewedMultiplier(String materialPath) {
        try {
            return Math.toIntExact(
                RuleMaterialProfiles.oreMultiplier(MaterialId.gt6Modern(materialPath)));
        } catch (RuntimeException missingProfile) {
            return 1;
        }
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

    @Test
    void secondaryHostsOnlyReferenceRegisteredDustItems() {
        for (SmallOreCarriers.Carrier carrier : SmallOreCarriers.carriers().values()) {
            if (carrier.secondaryHostPath().isPresent()) {
                ResourceLocation hostDust = ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", carrier.secondaryHostPath().get() + "_dust");
                assertTrue(
                    org.gt6modern.neoforge.registration.Gt6Items.materialFormItems()
                        .containsKey(hostDust),
                    () -> "host dust missing from registration: " + hostDust);
            }
        }
    }
}

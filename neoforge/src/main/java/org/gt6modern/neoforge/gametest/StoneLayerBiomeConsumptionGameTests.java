// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerBiomeGroup;
import org.gt6modern.core.worldgen.StoneLayerOreSelector;
import org.gt6modern.core.worldgen.StoneLayerWindow;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class StoneLayerBiomeConsumptionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void oceanBeachAndShroomHaveTheirExactLoadedSuccessorMembership(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var oceans = members(biomes, BiomeTags.IS_OCEAN);
        var beaches = members(biomes, BiomeTags.IS_BEACH);
        if (oceans.isEmpty() || beaches.isEmpty()) {
            throw new GameTestAssertException("Vanilla ocean/beach tag positive controls were not loaded");
        }
        var expected = new HashSet<>(oceans);
        expected.addAll(beaches);
        expected.add(ResourceLocation.parse("minecraft:stony_shore"));
        expected.add(ResourceLocation.parse("minecraft:mushroom_fields"));
        requireMembers(biomes, StoneLayerBiomeGroup.OCEAN_BEACH, expected);
        requireMembers(biomes, StoneLayerBiomeGroup.SHROOM,
            Set.of(ResourceLocation.parse("minecraft:mushroom_fields")));
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void mushroomFieldsActuallyAcceptsBothMappedSourceOreSites(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var mushroom = biomes.getHolderOrThrow(Biomes.MUSHROOM_FIELDS);
        var layer = OverworldStoneLayers.layers().stream()
            .filter(value -> value.layerId().equals("stone_l179")).findFirst().orElseThrow();
        var window = new StoneLayerWindow.Slot[7];
        Arrays.fill(window, StoneLayerWindow.rolling(layer, 40));
        for (String material : List.of("ocean_jasper", "tiger_iron")) {
            var site = layer.inlineSites().stream()
                .filter(value -> value.material().value().path().equals(material)).findFirst().orElseThrow();
            var selected = StoneLayerOreSelector.selectWindow(false, window, List.of(site), -20,
                group -> mushroom.is(tag(group)), new java.util.Random(0) {
                    @Override public int nextInt(int bound) { return 0; }
                }, (ore, small) -> true);
            if (selected.isEmpty() || !selected.get().material().value().path().equals(material)) {
                throw new GameTestAssertException("Loaded Mushroom Fields biome rejected source " + material + " site");
            }
        }
        helper.succeed();
    }

    private static TagKey<Biome> tag(StoneLayerBiomeGroup group) {
        return TagKey.create(Registries.BIOME, ResourceLocation.parse(group.tagId().toString()));
    }

    private static Set<ResourceLocation> members(Registry<Biome> biomes, TagKey<Biome> tag) {
        return biomes.getTag(tag).map(values -> values.stream()
            .map(holder -> holder.unwrapKey().orElseThrow().location())
            .collect(java.util.stream.Collectors.toSet())).orElse(Set.of());
    }

    private static void requireMembers(Registry<Biome> biomes, StoneLayerBiomeGroup group,
        Set<ResourceLocation> expected) {
        var actual = members(biomes, tag(group));
        if (!actual.equals(expected)) {
            throw new GameTestAssertException(group + " loaded membership expected " + expected + ", got " + actual);
        }
    }
}

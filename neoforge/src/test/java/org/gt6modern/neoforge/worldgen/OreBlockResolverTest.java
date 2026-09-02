// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.material.AmazoniteOpalMaterials;
import org.gt6modern.core.material.BedrockOreMaterials;
import org.gt6modern.core.material.AventurineBMaterials;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.JasperColorMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.SmallOreMaterials;
import org.gt6modern.core.material.SpinelBalasMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.WarmJasperMaterials;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class OreBlockResolverTest {
    @Test
    void exactGravelAndSandHostsResolveEveryCurrentSmallOreProducerPrimary() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();
        java.util.List<MaterialId> materials = java.util.stream.Stream.concat(
            java.util.stream.Stream.of(
                    org.gt6modern.core.worldgen.OverworldSmallOres.catalog(),
                    org.gt6modern.core.worldgen.NetherSmallOres.catalog(),
                    org.gt6modern.core.worldgen.EndSmallOres.catalog()
                )
                .flatMap(catalog -> catalog.definitions().stream())
                .map(definition -> definition.primaryMaterial()),
            java.util.stream.Stream.of(
                    org.gt6modern.core.worldgen.OverworldBedrockOres.catalog(),
                    org.gt6modern.core.worldgen.NetherBedrockOres.catalog()
                )
                .flatMap(catalog -> catalog.definitions().stream())
                .map(definition -> definition.primaryMaterial())
            )
            .distinct()
            .sorted(java.util.Comparator.comparing(MaterialId::toString))
            .toList();

        assertEquals(130, materials.size(), "current SMALL_ORE producer-union lock");
        assertTrue(materials.containsAll(JasperColorMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.containsAll(AmazoniteOpalMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.containsAll(org.gt6modern.core.material.FluoriteMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.containsAll(AventurineBMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.contains(BedrockOreMaterials.FERBERITE.id()));
        assertTrue(materials.containsAll(WarmJasperMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.containsAll(org.gt6modern.core.material.TigerEyeBMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        assertTrue(materials.containsAll(org.gt6modern.core.material.TigerEyeAMaterials.values().stream()
            .map(org.gt6modern.core.material.Material::id).toList()));
        for (MaterialId material : materials) {
            String path = material.value().path();
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("gravel_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material, Blocks.GRAVEL.defaultBlockState())
                    .orElseThrow().getBlock(),
                material.toString()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("sand_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material, Blocks.SAND.defaultBlockState())
                    .orElseThrow().getBlock(),
                material.toString()
            );
        }
    }

    @Test
    void opalAndAmazoniteResolveNormalAndRandomSmallGemOutputs() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();
        for (var material : AmazoniteOpalMaterials.values()) {
            String path = material.id().value().path();
            assertEquals(
                Gt6Blocks.oreBlocks().get(id(path + "_ore")).get(),
                resolver.resolve(material.id(), OreHostRock.STONE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("deepslate_" + path + "_ore")).get(),
                resolver.resolve(material.id(), OreHostRock.DEEPSLATE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.STONE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("deepslate_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.DEEPSLATE).orElseThrow().getBlock()
            );
        }
    }

    @Test
    void balasRubyAndSpinelResolveAllFourVanillaSmallOreCarriers() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();
        for (var material : SpinelBalasMaterials.values()) {
            String path = material.id().value().path();
            assertEquals(
                Gt6Blocks.oreBlocks().get(id(path + "_ore")).get(),
                resolver.resolve(material.id(), OreHostRock.STONE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("deepslate_" + path + "_ore")).get(),
                resolver.resolve(material.id(), OreHostRock.DEEPSLATE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.STONE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("deepslate_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.DEEPSLATE).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("gravel_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.GRAVEL).orElseThrow().getBlock()
            );
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("sand_small_" + path + "_ore")).get(),
                resolver.resolveSmall(material.id(), OreHostRock.SAND).orElseThrow().getBlock()
            );
        }
    }

    @Test
    void bedrockOnlyPrimaryGetsAlternateHostsButUnrelatedOreMaterialDoesNot() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        assertEquals(
            Gt6Blocks.oreBlocks().get(id("gravel_small_ferberite_ore")).get(),
            resolver.resolveSmall(
                BedrockOreMaterials.FERBERITE.id(), Blocks.GRAVEL.defaultBlockState()
            ).orElseThrow().getBlock()
        );
        assertEquals(
            Gt6Blocks.oreBlocks().get(id("sand_small_ferberite_ore")).get(),
            resolver.resolveSmall(
                BedrockOreMaterials.FERBERITE.id(), Blocks.SAND.defaultBlockState()
            ).orElseThrow().getBlock()
        );
        assertTrue(resolver.resolveSmall(
            ChemistryMaterials.RUTILE.id(), Blocks.GRAVEL.defaultBlockState()
        ).isEmpty(), "non-producer ORE_FORMS material must fail closed");
    }

    @Test
    void alternateHostsAreExactAndWrongCatalogHostCombinationsFailClosed() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        assertEquals(Optional.of(OreHostRock.GRAVEL), OreBlockResolver.classifyHost(
            Blocks.GRAVEL.defaultBlockState()
        ));
        assertEquals(Optional.of(OreHostRock.SAND), OreBlockResolver.classifyHost(
            Blocks.SAND.defaultBlockState()
        ));
        assertTrue(OreBlockResolver.classifyHost(
            Blocks.SUSPICIOUS_GRAVEL.defaultBlockState()
        ).isEmpty());
        assertTrue(OreBlockResolver.classifyHost(
            Blocks.RED_SAND.defaultBlockState()
        ).isEmpty());
        assertTrue(OreBlockResolver.classifyHost(
            Blocks.SANDSTONE.defaultBlockState()
        ).isEmpty());

        assertTrue(resolver.resolveSmall(
            MaterialId.gt6Modern("endium"), OreHostRock.NETHERRACK
        ).isEmpty(), "End-only primary must not gain a Nether carrier");
        assertTrue(resolver.resolveSmall(
            SmallOreMaterials.EFRINE.id(), OreHostRock.END_STONE
        ).isEmpty(), "Nether-only primary must not gain an End carrier");
        assertTrue(resolver.resolveSmall(
            MaterialId.gt6Modern("unknown"), OreHostRock.GRAVEL
        ).isEmpty());
        assertTrue(resolver.resolveSmall(
            StarterMaterials.COPPER_ID, Blocks.RED_SAND.defaultBlockState()
        ).isEmpty());

        Block gravelCopper = resolver.resolveSmall(
            StarterMaterials.COPPER_ID, OreHostRock.GRAVEL
        ).orElseThrow().getBlock();
        Block sandCopper = resolver.resolveSmall(
            StarterMaterials.COPPER_ID, OreHostRock.SAND
        ).orElseThrow().getBlock();
        assertNotEquals(Blocks.COPPER_ORE, gravelCopper);
        assertNotEquals(Blocks.DEEPSLATE_COPPER_ORE, sandCopper);
    }

    @Test
    void everyStarterHostVariantUsesGt6OwnedBlocksAndNeverVanilla() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        for (MaterialId material : new MaterialId[] {
            StarterMaterials.COPPER_ID,
            StarterMaterials.GOLD_ID,
            StarterMaterials.IRON_ID,
            StarterMaterials.TIN_ID
        }) {
            String path = material.value().path();
            Block stone = block(resolver, material, OreHostRock.STONE);
            Block deepslate = block(resolver, material, OreHostRock.DEEPSLATE);
            assertEquals(Gt6Blocks.oreBlocks().get(id(path + "_ore")).get(), stone);
            assertEquals(
                Gt6Blocks.oreBlocks().get(id("deepslate_" + path + "_ore")).get(),
                deepslate
            );
        }
        assertNotEquals(Blocks.COPPER_ORE, block(
            resolver, StarterMaterials.COPPER_ID, OreHostRock.STONE
        ));
        assertNotEquals(Blocks.DEEPSLATE_GOLD_ORE, block(
            resolver, StarterMaterials.GOLD_ID, OreHostRock.DEEPSLATE
        ));
    }

    @Test
    void ownedLookupReceivesTheHostFamily() {
        OreBlockResolver resolver = new OreBlockResolver((material, hostRock) -> Optional.of(
            hostRock == OreHostRock.STONE ? Blocks.COAL_ORE : Blocks.DEEPSLATE_COAL_ORE
        ));

        assertEquals(Blocks.COAL_ORE, block(
            resolver, StarterMaterials.GOLD_ID, OreHostRock.STONE
        ));
        assertEquals(Blocks.DEEPSLATE_COAL_ORE, block(
            resolver, StarterMaterials.GOLD_ID, OreHostRock.DEEPSLATE
        ));
    }

    @Test
    void unapprovedHostAndUnknownMaterialAreNotReplaced() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        // T127G-W-I2 (D100): copper is a Nether bedrock-ore primary and now
        // carries a netherrack carrier; tin is not, so it stays absent.
        assertTrue(resolver.resolve(
            StarterMaterials.TIN_ID, Blocks.NETHERRACK.defaultBlockState()
        ).isEmpty());
        assertTrue(
            resolver.resolve(MaterialId.gt6Modern("unknown"), OreHostRock.STONE).isEmpty()
        );
    }

    @Test
    void vanillaNetherrackUsesTheReviewedWidenedCarrierSet() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();
        for (MaterialId material : new MaterialId[] {
            MaterialId.gt6Modern("niter"),
            SmallOreMaterials.EFRINE.id(),
            MaterialId.gt6Modern("cinnabar")
        }) {
            String path = "netherrack_small_" + material.value().path() + "_ore";
            assertEquals(
                Gt6Blocks.oreBlocks().get(id(path)).get(),
                resolver.resolveSmall(material, Blocks.NETHERRACK.defaultBlockState())
                    .orElseThrow().getBlock()
            );
        }
        // T127G-W-I2 (D100): Niter and Efrine are also Nether bedrock-ore
        // catalog primaries, so their normal netherrack carriers resolve;
        // Cinnabar is not, so its normal lookup stays absent.
        assertEquals(
            Gt6Blocks.oreBlocks().get(id("netherrack_niter_ore")).get(),
            resolver.resolve(
                MaterialId.gt6Modern("niter"), Blocks.NETHERRACK.defaultBlockState()
            ).orElseThrow().getBlock()
        );
        assertEquals(
            Gt6Blocks.oreBlocks().get(id("netherrack_efrine_ore")).get(),
            resolver.resolve(
                SmallOreMaterials.EFRINE.id(), Blocks.NETHERRACK.defaultBlockState()
            ).orElseThrow().getBlock()
        );
        assertTrue(resolver.resolve(
            MaterialId.gt6Modern("cinnabar"), Blocks.NETHERRACK.defaultBlockState()
        ).isEmpty(), "cinnabar normal ore lookup must stay absent");
        assertTrue(resolver.resolveSmall(
            MaterialId.gt6Modern("niter"), Blocks.BASALT.defaultBlockState()
        ).isEmpty());
        assertTrue(resolver.resolveSmall(
            MaterialId.gt6Modern("niter"), Blocks.BLACKSTONE.defaultBlockState()
        ).isEmpty());
    }

    @Test
    void endStoneHostResolvesTheEndStoneCarrierLanes() {
        // T127G-W-END (D122; renumbers the void predeclared D103): the
        // legacy WD.setOre/setSmallOre endstone lanes bind to exact vanilla
        // end stone only.
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        assertEquals(Optional.of(OreHostRock.END_STONE), OreBlockResolver.classifyHost(
            Blocks.END_STONE.defaultBlockState()
        ));
        assertEquals(
            Gt6Blocks.oreBlocks().get(id("end_stone_naquadah_ore")).get(),
            block(resolver, MaterialId.gt6Modern("naquadah"), OreHostRock.END_STONE)
        );
        assertEquals(
            Gt6Blocks.oreBlocks().get(id("end_stone_small_endium_ore")).get(),
            resolver.resolveSmall(
                MaterialId.gt6Modern("endium"), OreHostRock.END_STONE
            ).orElseThrow().getBlock()
        );
    }

    private static Block block(
        OreBlockResolver resolver,
        MaterialId material,
        OreHostRock host
    ) {
        return resolver.resolve(material, host).orElseThrow().getBlock();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
}

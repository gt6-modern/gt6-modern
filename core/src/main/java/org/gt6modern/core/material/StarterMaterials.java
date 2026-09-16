// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.generated.GeneratedBulkMaterials;

/** The deliberately small GT6 material catalog used to prove the Phase 1 model. */
public final class StarterMaterials {
    public static final MaterialId IRON_ID = MaterialId.gt6Modern("iron");
    public static final MaterialId COPPER_ID = MaterialId.gt6Modern("copper");
    public static final MaterialId GOLD_ID = MaterialId.gt6Modern("gold");
    public static final MaterialId TIN_ID = MaterialId.gt6Modern("tin");
    public static final MaterialId BRONZE_ID = MaterialId.gt6Modern("bronze");

    public static final Material IRON = Material.element(
        IRON_ID,
        new ElementStats("Fe", 26, 30),
        new ThermalProperties(1811, 3134),
        new RgbaColor(200, 200, 200, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.MAGNETIC_PASSIVE,
            MaterialTags.NEVER_FURNACE
        )
    );

    public static final Material COPPER = Material.element(
        COPPER_ID,
        new ElementStats("Cu", 29, 34),
        new ThermalProperties(1357, 2835),
        new RgbaColor(255, 130, 90, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.FURNACE_SMELTABLE,
            MaterialTags.SOFT
        )
    );

    public static final Material TIN = Material.element(
        TIN_ID,
        new ElementStats("Sn", 50, 68),
        new ThermalProperties(505, 2875),
        new RgbaColor(220, 220, 220, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.FURNACE_SMELTABLE,
            MaterialTags.SOFT,
            MaterialTags.SOLDERING_MATERIAL
        )
    );

    public static final Material GOLD = Material.element(
        GOLD_ID,
        new ElementStats("Au", 79, 117),
        new ThermalProperties(1337, 3129),
        new RgbaColor(255, 230, 80, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.SOFT
        )
    );

    public static final Material BRONZE = Material.alloy(
        BRONZE_ID,
        new ThermalProperties(1357, 2835),
        new RgbaColor(210, 130, 60, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.DECOMPOSABLE,
            MaterialTags.MOLTEN,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.FURNACE_SMELTABLE,
            MaterialTags.SOFT
        ),
        List.of(
            new MaterialComponent(COPPER_ID, 3),
            new MaterialComponent(TIN_ID, 1)
        )
    );

    private StarterMaterials() {
    }

    public static MaterialRegistry createRegistry() {
        MaterialRegistry registry = new MaterialRegistry();
        // Deliberately not sorted: DomainRegistry owns observable deterministic order.
        registry.register(IRON);
        registry.register(COPPER);
        registry.register(GOLD);
        registry.register(TIN);
        registry.register(BRONZE);
        for (Material material : GeneratedBulkMaterials.values()) {
            registry.register(material);
        }
        for (Material material : ChemistryMaterials.values()) {
            registry.register(material);
        }
        for (Material material : OreProcessingReagentMaterials.values()) {
            registry.register(material);
        }
        // T127G coal-system extension (D087): unlocks the CokeOven batch-005 slice.
        for (Material material : CoalFamilyMaterials.values()) {
            registry.register(material);
        }
        // T127G task 4 vein-role extension (D089): W-A2/W-A3 large-vein materials.
        for (Material material : LargeVeinMaterials.values()) {
            registry.register(material);
        }
        // T127G task 5 bedrock-ore extension (D091): W-C GEN_FLOOR primaries.
        for (Material material : BedrockOreMaterials.values()) {
            registry.register(material);
        }
        // T127G task 6 small-ore extension (D092): W-B Overworld primaries.
        for (Material material : SmallOreMaterials.values()) {
            registry.register(material);
        }
        for (Material material : JasperColorMaterials.values()) {
            registry.register(material);
        }
        // T127G Tiger-Eye-A random-small-gem material-ready slice. Legacy
        // MATERIAL_ARRAY ids 8430..8432 stay in legacy order at consumers;
        // DomainRegistry continues to own registry sorting.
        for (Material material : TigerEyeAMaterials.values()) {
            registry.register(material);
        }
        // T127G RANDOM_SMALL_GEM_ORE slice: Opal 8312 and Amazonite 8417.
        for (Material material : AmazoniteOpalMaterials.values()) {
            registry.register(material);
        }
        // T127G random-small-gem extension: Balas Ruby 8303 and Spinel 8326.
        for (Material material : SpinelBalasMaterials.values()) {
            registry.register(material);
        }
        // T127G random-gem extension: values() is locked to the legacy
        // numeric-id order Jade 8321 -> Onyx Red 8415 -> Onyx Black 8416.
        for (Material material : OnyxJadeMaterials.values()) {
            registry.register(material);
        }
        // T127G-MAT-RANDOM-GEM-AVENTURINE-A: legacy ids 8446-8448.
        for (Material material : AventurineAMaterials.values()) {
            registry.register(material);
        }
        // T127G-MAT-RANDOM-GEM-AVENTURINE-B: legacy ids 8449-8451.
        for (Material material : AventurineBMaterials.values()) {
            registry.register(material);
        }
        // T127G warm Jasper batch: the three SET_GLASS random-small-gem identities.
        for (Material material : WarmJasperMaterials.values()) {
            registry.register(material);
        }
        // T127G deferred tiger-eye batch B: the legacy ids 8433..8435
        // RANDOM_SMALL_GEM_ORE carriers.
        for (Material material : TigerEyeBMaterials.values()) {
            registry.register(material);
        }
        // T127G fluorite random-small-gem family: legacy ids 8436..8444 and 9215.
        for (Material material : FluoriteMaterials.values()) {
            registry.register(material);
        }
        // T127G-W-I2 Nether bedrock-ore extension (D100): the five
        // still-missing pure-Nether primaries (Efrine is in SmallOreMaterials).
        for (Material material : NetherBedrockOreMaterials.values()) {
            registry.register(material);
        }
        // T127G task 7 stone-layer extension (D093): W-F Overworld rock slice.
        for (Material material : StoneLayerMaterials.values()) {
            registry.register(material);
        }
        // T127G task 8 stone-layer ore extension (D094): W-F2 deepslate
        // special-table and interface conversion-ore primaries.
        for (Material material : StoneLayerOreMaterials.values()) {
            registry.register(material);
        }
        // T127G-MAT-KNO3-NODEEP: unlocks the clean-install Granite-hosted
        // potassium-nitrate mNoDeep layer without adding a nitrate rock family.
        for (Material material : PotassiumNitrateMaterial.values()) {
            registry.register(material);
        }
        // P12-F03: the legacy Sluice Sand byproduct (MT.SluiceSand, id 8102),
        // resolving the Drying/Centrifuge sluice-juice dust outputs.
        for (Material material : SluiceSandMaterial.values()) {
            registry.register(material);
        }
        // P12-F03: the salt-family dust materials (MT.java Na 110, K 190,
        // Si 140, MnO2 9126, LiOH 8032, MgCl2 8018, Bischofite 9221,
        // CaSO4 8274, Na2SO4 8270, Na2CO3 8013), unlocking the reviewed
        // Mixer hydration / Electrolyzer water-electrolysis recipe slices.
        for (Material material : SaltFamilyMaterials.values()) {
            registry.register(material);
        }
        // P12-F03: the prerequisite calcium/silica chemistry materials
        // (MT.java Ca 200, SiO2 8000, CaCO3 9107).
        for (Material material : CalciumSilicaMaterials.values()) {
            registry.register(material);
        }
        // T127G-W-END End-dimension extension (D122; renumbers the void
        // predeclared D103): the End small-ore / large-vein primaries
        // (naquadah, trinium, endium, sugilite).
        for (Material material : EndMaterials.values()) {
            registry.register(material);
        }
        for (Material material : CompleteStoneLayerMaterials.values()) {
            registry.register(material);
        }
        return registry;
    }
}

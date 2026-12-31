// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;

/**
 * Deterministic starter translation catalogs derived from domain registrations.
 *
 * <p>B10 (#393 phase 1): the translation data was split by domain into sibling
 * package-private classes ({@code StarterInterfaceTranslations}, {@code StarterBumbleTranslations},
 * {@code StarterWorldTranslations}, {@code StarterCatalogTranslations},
 * {@code StarterMachineNameTranslations}, {@code StarterMaterialTerms} and
 * {@code StarterBootstrapTranslations}); this class keeps the public catalog contract
 * ({@link #EN_US}, {@link #ZH_CN}, {@link #catalog(String)}, the machine-variant key helpers
 * and {@link #translationKey}) and delegates. The produced en_us and zh_cn maps are
 * byte-identical to the pre-split single class.</p>
 */
public final class StarterTranslations {
    public static final String EN_US = "en_us";
    public static final String ZH_CN = "zh_cn";

    private StarterTranslations() {
    }

    public static Map<String, String> catalog(String locale) {
        Map<String, String> translations = new TreeMap<>();
        StarterBootstrapTranslations.addBootstrapTranslations(translations, locale);
        StarterInterfaceTranslations.addBasicProcessingUi(translations, locale);
        StarterInterfaceTranslations.addBuilderWandTranslations(translations, locale);
        StarterInterfaceTranslations.addBumbleBlockTranslations(translations, locale);
        StarterInterfaceTranslations.addBumbleItemTooltipTranslations(translations, locale);
        StarterInterfaceTranslations.addProspectorTranslations(translations, locale);
        StarterBumbleTranslations.addBumbleTranslations(translations, locale);
        StarterBumbleTranslations.addBumbleSpeciesTranslations(translations, locale);
        StarterInterfaceTranslations.addFluidContainerTranslations(translations, locale);
        StarterInterfaceTranslations.addFluidPipelineSegmentTranslations(translations, locale);
        StarterInterfaceTranslations.addMassStorageToolTranslations(translations, locale);
        StarterInterfaceTranslations.addEnderGarbageBinTooltips(translations, locale);
        StarterInterfaceTranslations.addFilterTranslations(translations, locale);
        StarterInterfaceTranslations.addGearboxAndMachineMessages(translations, locale);
        StarterInterfaceTranslations.addMoldTranslations(translations, locale);
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            translations.put(
                StarterCatalogTranslations.translationKey(registration),
                StarterCatalogTranslations.displayName(registration, locale)
            );
        }
        StarterWorldTranslations.addDeepslateOreTranslations(translations, locale);
        StarterWorldTranslations.addBedrockOreFloorTranslations(translations, locale);
        StarterWorldTranslations.addStoneLayerTranslations(translations, locale);
        StarterWorldTranslations.addDecorBlockTranslations(translations, locale);
        StarterWorldTranslations.addBedrockIndicatorFlowerTranslations(translations, locale);
        StarterWorldTranslations.addColoredClayPitTranslations(translations, locale);
        StarterCatalogTranslations.addCompleteCatalogTranslations(translations, locale);
        StarterMachineNameTranslations.addMachineVariantTranslations(translations, locale);
        StarterInterfaceTranslations.addContainerAndCoverTooltips(translations, locale);
        StarterInterfaceTranslations.addLootAndArrowTooltips(translations, locale);
        return Collections.unmodifiableMap(translations);
    }

    static void put(
        Map<String, String> translations, boolean chinese,
        String path, String english, String chineseName
    ) {
        translations.put(
            "block.gt6modern." + path,
            chinese ? chineseName : english
        );
    }

    public static String machineVariantTranslationKey(MachineCatalogEntry entry) {
        return StarterMachineNameTranslations.machineVariantTranslationKey(entry);
    }

    public static boolean hasMachineVariantKey(MachineCatalogEntry entry) {
        return StarterMachineNameTranslations.hasMachineVariantKey(entry);
    }

    static String replayParameterizedMachineName(MachineCatalogEntry entry, boolean chinese) {
        return StarterMachineNameTranslations.replayParameterizedMachineName(entry, chinese);
    }

    static boolean isSpecialCasedMachineName(MachineCatalogEntry entry) {
        return StarterMachineNameTranslations.isSpecialCasedMachineName(entry);
    }

    public static String translationKey(MaterialFormRegistration registration) {
        return StarterCatalogTranslations.translationKey(registration);
    }
}

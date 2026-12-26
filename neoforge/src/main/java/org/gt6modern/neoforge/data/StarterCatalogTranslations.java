// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.neoforge.data.generated.GeneratedBulkMaterialPresentation;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;

import static org.gt6modern.neoforge.data.StarterMaterialTerms.chineseFormPattern;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.chineseMaterialName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.englishFormName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.englishFormPattern;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.englishMaterialName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.simplifiedChineseFormName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.simplifiedChineseMaterialName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.title;
import static org.gt6modern.neoforge.data.StarterTranslations.EN_US;
import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;

/**
 * B10 (#393 phase 1): complete-catalog registry-path names and material/form item display names,
 * split out of StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterCatalogTranslations {
    private StarterCatalogTranslations() {
    }

    static void addCompleteCatalogTranslations(
        Map<String, String> translations,
        String locale
    ) {
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        MaterialCatalog materials = MaterialCatalog.loadDefault();
        content.variants().keySet().forEach(materialId -> {
            String english = materials.get(materialId).orElseThrow().oreDictionaryName();
            translations.put(
                MaterialFormItem.materialTranslationKey(materialId),
                locale.equals(ZH_CN) ? chineseMaterialName(materialId.value().path(), english) : english
            );
        });
        content.activeForms().forEach(form -> {
            translations.put(
                "form.gt6modern." + form.path(),
                locale.equals(ZH_CN) ? chineseFormPattern(form) : englishFormPattern(form)
            );
            String domain = form.kind() == ContentKind.BLOCK ? "block" : "item";
            translations.put(
                domain + ".gt6modern." + form.registryPath(),
                locale.equals(ZH_CN)
                    ? "未指定材料的GT6形态：" + title(form.path())
                    : "Unconfigured GT6 form: " + title(form.path())
            );
        });
        translations.put(
            "item.gt6modern.invalid_material_form",
            locale.equals(ZH_CN) ? "无效的材料/形态组合" : "Invalid material/form combination"
        );
        content.standaloneItems().forEach(entry -> translations.put(
            "item.gt6modern." + entry.registryPath(),
            locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs()
        ));
        content.standaloneBlocks().forEach(entry -> translations.put(
            "block.gt6modern." + entry.registryPath(),
            locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs()
        ));
        translations.put("block.gt6modern.longdistpipe_01", locale.equals(ZH_CN)
            ? "长距离物品管道" : "Long Distance Item Pipeline");
        CompleteFluidCatalog.loadDefault().entries().forEach(entry -> {
            String path = entry.id().value().path();
            String name = locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs();
            translations.put("fluid_type.gt6modern." + path, name);
            translations.put(
                "item.gt6modern." + path + "_bucket",
                locale.equals(ZH_CN) ? name + "桶" : name + " Bucket"
            );
        });
    }

    static String displayName(MaterialFormRegistration registration, String locale) {
        String key = translationKey(registration);
        var generated = GeneratedBulkMaterialPresentation.translation(locale, key);
        if (generated.isPresent()) {
            return generated.get();
        }
        String material = registration.variant().material().id().value().path();
        String form = registration.variant().form().id().value().path();
        if ("dust_div72".equals(form)) {
            var generatedDust = GeneratedBulkMaterialPresentation.translation(
                locale,
                "item.gt6modern." + material + "_dust"
            );
            if (generatedDust.isPresent()) {
                return switch (locale) {
                    case EN_US -> "1/72nd of a Pile of "
                        + removeSuffix(generatedDust.get(), " Dust") + " Dust";
                    case ZH_CN -> "1/72 堆" + removeSuffix(generatedDust.get(), "粉") + "粉";
                    default -> throw new IllegalArgumentException(
                        "Unsupported generated locale: " + locale
                    );
                };
            }
        }
        return switch (locale) {
            case EN_US -> englishFormName(englishMaterialName(material), form);
            case ZH_CN -> simplifiedChineseFormName(simplifiedChineseMaterialName(material), form);
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        };
    }

    static String removeSuffix(String value, String suffix) {
        if (!value.endsWith(suffix)) {
            throw new IllegalArgumentException(
                "Generated material translation has unexpected suffix: " + value
            );
        }
        return value.substring(0, value.length() - suffix.length());
    }

    static String translationKey(MaterialFormRegistration registration) {
        String form = registration.variant().form().id().value().path();
        String domain = form.equals("ore") ? "block" : "item";
        return domain + ".gt6modern." + registration.itemId().getPath();
    }
}

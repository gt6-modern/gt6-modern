// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;

/** Deterministic starter translation catalogs derived from domain registrations. */
public final class StarterTranslations {
    public static final String EN_US = "en_us";
    public static final String ZH_CN = "zh_cn";

    private StarterTranslations() {
    }

    public static Map<String, String> catalog(String locale) {
        Map<String, String> translations = new TreeMap<>();
        addBootstrapTranslations(translations, locale);
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            translations.put(
                translationKey(registration),
                displayName(registration, locale)
            );
        }
        return Collections.unmodifiableMap(translations);
    }

    public static String translationKey(MaterialFormRegistration registration) {
        String form = registration.variant().form().id().value().path();
        String domain = form.equals("ore") ? "block" : "item";
        return domain + ".gt6modern." + registration.itemId().getPath();
    }

    private static void addBootstrapTranslations(Map<String, String> translations, String locale) {
        switch (locale) {
            case EN_US -> {
                translations.put("block.gt6modern.bronze_steam_engine", "Bronze Steam Engine");
                translations.put("fluid_type.gt6modern.steam", "Steam");
                translations.put("item.gt6modern.steam_bucket", "Steam Bucket");
                translations.put("fluid_type.gt6modern.distilled_water", "Distilled Water");
                translations.put("item.gt6modern.distilled_water_bucket", "Distilled Water Bucket");
                translations.put("fluid_type.gt6modern.molten_copper", "Molten Copper");
                translations.put("item.gt6modern.molten_copper_bucket", "Molten Copper Bucket");
                translations.put("fluid_type.gt6modern.molten_tin", "Molten Tin");
                translations.put("item.gt6modern.molten_tin_bucket", "Molten Tin Bucket");
                translations.put("fluid_type.gt6modern.molten_bronze", "Molten Bronze");
                translations.put("item.gt6modern.molten_bronze_bucket", "Molten Bronze Bucket");
                translations.put("gui.gt6modern.machine.kinetic_stored", "Stored KU: %1$s");
                translations.put(
                    "message.gt6modern.steam_engine.stopped",
                    "Steam engine stopped."
                );
                translations.put(
                    "message.gt6modern.steam_engine.resumed",
                    "Steam engine resumed."
                );
                translations.put("block.gt6modern.kinetic_crusher", "Kinetic Crusher");
                translations.put("gui.gt6modern.machine.progress", "Progress: %1$s / %2$s");
                translations.put(
                    "fml.menu.mods.info.description.gt6modern",
                    "A modern, maintainable behavioral port of GregTech 6."
                );
                translations.put(
                    "message.gt6modern.bootstrap.parameterized",
                    "%1$s processed %2$s."
                );
                translations.put(
                    "message.gt6modern.bootstrap.ready",
                    "GT6 Modern language resources are active."
                );
            }
            case ZH_CN -> {
                translations.put("fluid_type.gt6modern.distilled_water", "蒸馏水");
                translations.put("item.gt6modern.distilled_water_bucket", "蒸馏水桶");
                translations.put("fluid_type.gt6modern.molten_copper", "熔融铜");
                translations.put("item.gt6modern.molten_copper_bucket", "熔融铜桶");
                translations.put("fluid_type.gt6modern.molten_tin", "熔融锡");
                translations.put("item.gt6modern.molten_tin_bucket", "熔融锡桶");
                translations.put("fluid_type.gt6modern.molten_bronze", "熔融青铜");
                translations.put("item.gt6modern.molten_bronze_bucket", "熔融青铜桶");
                translations.put("block.gt6modern.bronze_steam_engine", "青铜蒸汽机");
                translations.put("fluid_type.gt6modern.steam", "蒸汽");
                translations.put("item.gt6modern.steam_bucket", "蒸汽桶");
                translations.put("gui.gt6modern.machine.kinetic_stored", "已储存 KU：%1$s");
                translations.put(
                    "message.gt6modern.steam_engine.stopped",
                    "蒸汽机已停止。"
                );
                translations.put(
                    "message.gt6modern.steam_engine.resumed",
                    "蒸汽机已恢复运行。"
                );
                translations.put("block.gt6modern.kinetic_crusher", "动能粉碎机");
                translations.put("gui.gt6modern.machine.progress", "进度：%1$s / %2$s");
                translations.put(
                    "fml.menu.mods.info.description.gt6modern",
                    "面向现代 Minecraft、可维护的 GregTech 6 行为移植。"
                );
                translations.put(
                    "message.gt6modern.bootstrap.parameterized",
                    "%1$s 已处理 %2$s。"
                );
                translations.put(
                    "message.gt6modern.bootstrap.ready",
                    "GT6 Modern 语言资源已启用。"
                );
            }
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        }
    }

    private static String displayName(MaterialFormRegistration registration, String locale) {
        String material = registration.variant().material().id().value().path();
        String form = registration.variant().form().id().value().path();
        return switch (locale) {
            case EN_US -> englishFormName(englishMaterialName(material), form);
            case ZH_CN -> simplifiedChineseFormName(simplifiedChineseMaterialName(material), form);
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        };
    }

    private static String englishMaterialName(String material) {
        return switch (material) {
            case "bronze" -> "Bronze";
            case "copper" -> "Copper";
            case "iron" -> "Iron";
            case "tin" -> "Tin";
            default -> throw new IllegalArgumentException("Missing English material name: " + material);
        };
    }

    private static String englishFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + " Ore";
            case "crushed" -> "Crushed " + material + " Ore";
            case "dust" -> material + " Dust";
            case "small_dust" -> "Small Pile of " + material + " Dust";
            case "tiny_dust" -> "Tiny Pile of " + material + " Dust";
            case "ingot" -> material + " Ingot";
            case "nugget" -> material + " Nugget";
            default -> throw new IllegalArgumentException("Missing English form name: " + form);
        };
    }

    private static String simplifiedChineseMaterialName(String material) {
        return switch (material) {
            case "bronze" -> "青铜";
            case "copper" -> "铜";
            case "iron" -> "铁";
            case "tin" -> "锡";
            default -> throw new IllegalArgumentException("Missing Simplified Chinese material name: " + material);
        };
    }

    private static String simplifiedChineseFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + "矿石";
            case "crushed" -> "粉碎" + material + "矿石";
            case "dust" -> material + "粉";
            case "small_dust" -> "小堆" + material + "粉";
            case "tiny_dust" -> "微小堆" + material + "粉";
            case "ingot" -> material + "锭";
            case "nugget" -> material + "粒";
            default -> throw new IllegalArgumentException(
                "Missing Simplified Chinese form name: " + form
            );
        };
    }
}

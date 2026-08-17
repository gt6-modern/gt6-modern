// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.neoforge.data.generated.GeneratedBulkMaterialPresentation;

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
                translations.put("block.gt6modern.brass_item_pipe", "Brass Item Pipe");
                translations.put("block.gt6modern.bronze_fluid_pipe", "Bronze Fluid Pipe");
                translations.put("block.gt6modern.bronze_steam_engine", "Bronze Steam Engine");
                translations.put("block.gt6modern.deepslate_copper_ore", "Deepslate Copper Ore");
                translations.put("block.gt6modern.deepslate_gold_ore", "Deepslate Gold Ore");
                translations.put("block.gt6modern.deepslate_iron_ore", "Deepslate Iron Ore");
                translations.put("block.gt6modern.deepslate_tin_ore", "Deepslate Tin Ore");
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "Redstone Emitter Cover"
                );
                translations.put("item.gt6modern.item_filter_cover", "Item Filter Cover");
                translations.put("item.gt6modern.fluid_filter_cover", "Fluid Filter Cover");
                translations.put("item.gt6modern.cover_controller", "Cover Controller");
                translations.put("item.gt6modern.shutter_cover", "Shutter Cover");
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.attached",
                    "Redstone Emitter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.removed",
                    "Redstone Emitter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.side_occupied",
                    "That face already has an attachment."
                );
                translations.put(
                    "message.gt6modern.cover.incompatible_host",
                    "That cover is not compatible with this pipe."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.attached",
                    "Item Filter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.removed",
                    "Item Filter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.attached",
                    "Fluid Filter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.removed",
                    "Fluid Filter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.attached",
                    "Cover Controller attached."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.removed",
                    "Cover Controller removed."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.attached",
                    "Shutter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.removed",
                    "Shutter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_on",
                    "Attachments work when redstone input is ON."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_off",
                    "Attachments work when redstone input is OFF."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_normal",
                    "Shutter mode: normal."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_inverted",
                    "Shutter mode: inverted."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.pipe_face_blocked",
                    "An Item Filter cannot be installed between two item pipes."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.configured",
                    "Item filter set to %1$s."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.configured",
                    "Fluid filter set to %1$s."
                );
                translations.put(
                    "message.gt6modern.cover.filter.cleared",
                    "Filter target cleared."
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_whitelist",
                    "Filter mode: whitelist."
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_blacklist",
                    "Filter mode: blacklist."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.signal",
                    "Redstone signal: %1$s"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_weak",
                    "Redstone Emitter uses weak output."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_strong",
                    "Redstone Emitter uses strong output."
                );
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
                translations.put(
                    "message.gt6modern.steam_engine.rear_input_only",
                    "Steam can only enter through the rear face."
                );
                translations.put(
                    "message.gt6modern.steam_engine.cannot_accept_steam",
                    "The steam engine cannot accept steam right now."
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
                translations.put("block.gt6modern.brass_item_pipe", "黄铜物品管道");
                translations.put("block.gt6modern.bronze_fluid_pipe", "青铜流体管道");
                translations.put("fluid_type.gt6modern.distilled_water", "蒸馏水");
                translations.put("item.gt6modern.distilled_water_bucket", "蒸馏水桶");
                translations.put("fluid_type.gt6modern.molten_copper", "熔融铜");
                translations.put("item.gt6modern.molten_copper_bucket", "熔融铜桶");
                translations.put("fluid_type.gt6modern.molten_tin", "熔融锡");
                translations.put("item.gt6modern.molten_tin_bucket", "熔融锡桶");
                translations.put("fluid_type.gt6modern.molten_bronze", "熔融青铜");
                translations.put("item.gt6modern.molten_bronze_bucket", "熔融青铜桶");
                translations.put("block.gt6modern.bronze_steam_engine", "青铜蒸汽机");
                translations.put("block.gt6modern.deepslate_copper_ore", "深层铜矿石");
                translations.put("block.gt6modern.deepslate_gold_ore", "深层金矿石");
                translations.put("block.gt6modern.deepslate_iron_ore", "深层铁矿石");
                translations.put("block.gt6modern.deepslate_tin_ore", "深层锡矿石");
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "红石信号发射器覆板"
                );
                translations.put("item.gt6modern.item_filter_cover", "物品过滤器覆板");
                translations.put("item.gt6modern.fluid_filter_cover", "流体过滤器覆板");
                translations.put("item.gt6modern.cover_controller", "覆板控制器");
                translations.put("item.gt6modern.shutter_cover", "百叶阀覆板");
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.attached",
                    "已安装红石信号发射器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.removed",
                    "已拆下红石信号发射器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.side_occupied",
                    "这个表面已经装有覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.incompatible_host",
                    "这个覆板不能安装在该管道上。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.attached",
                    "已安装物品过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.removed",
                    "已拆下物品过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.attached",
                    "已安装流体过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.removed",
                    "已拆下流体过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.attached",
                    "已安装覆板控制器。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.removed",
                    "已拆下覆板控制器。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.attached",
                    "已安装百叶阀覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.removed",
                    "已拆下百叶阀覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_on",
                    "覆板将在红石输入开启时工作。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_off",
                    "覆板将在红石输入关闭时工作。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_normal",
                    "百叶阀模式：普通。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_inverted",
                    "百叶阀模式：反转。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.pipe_face_blocked",
                    "物品过滤器不能安装在两根物品管道之间。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.configured",
                    "物品过滤目标已设为：%1$s。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.configured",
                    "流体过滤目标已设为：%1$s。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.cleared",
                    "已清除过滤目标。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_whitelist",
                    "过滤模式：白名单。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_blacklist",
                    "过滤模式：黑名单。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.signal",
                    "红石信号强度：%1$s"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_weak",
                    "红石信号发射器当前使用弱充能输出。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_strong",
                    "红石信号发射器当前使用强充能输出。"
                );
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
                translations.put(
                    "message.gt6modern.steam_engine.rear_input_only",
                    "蒸汽只能从蒸汽机背面输入。"
                );
                translations.put(
                    "message.gt6modern.steam_engine.cannot_accept_steam",
                    "蒸汽机当前无法接收蒸汽。"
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
        String key = translationKey(registration);
        var generated = GeneratedBulkMaterialPresentation.translation(locale, key);
        if (generated.isPresent()) {
            return generated.get();
        }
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
            case "gold" -> "Gold";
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
            case "gold" -> "金";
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

// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

import static org.gt6modern.neoforge.data.StarterMachineNameTranslations.addMachineTranslations;
import static org.gt6modern.neoforge.data.StarterTranslations.EN_US;
import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;

/**
 * B10 (#393 phase 1): the long bootstrap translation switch (locale-specific overrides and
 * legacy names), split out of StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterBootstrapTranslations {
    private StarterBootstrapTranslations() {
    }

    static void addBootstrapTranslations(Map<String, String> translations, String locale) {
        translations.put("gui.gt6modern.tool_crafting.result_selection.previous",
            locale.equals(ZH_CN) ? "上一个合成结果" : "Previous crafting result");
        translations.put("gui.gt6modern.tool_crafting.result_selection.next",
            locale.equals(ZH_CN) ? "下一个合成结果" : "Next crafting result");
        translations.put("gui.gt6modern.tool_crafting.result_selection.position",
            locale.equals(ZH_CN) ? "第%s/%s项" : "%s of %s");
        switch (locale) {
            case EN_US -> {
                translations.put("transport.gt6modern.rotational_axle", "%1$s %2$s Rotational Axle");
                translations.put("transport.gt6modern.electric_wire", "%1$s %2$s Electric Wire");
                translations.put("transport.gt6modern.electric_cable", "%1$s %2$s Electric Cable");
                translations.put("transport.gt6modern.item_pipe", "%1$s %2$s Item Pipe");
                translations.put("transport.gt6modern.fluid_pipe", "%1$s %2$s Fluid Pipe");
                translations.put("transport.gt6modern.redstone_wire", "%1$s %2$s Redstone Wire");
                translations.put("transport.gt6modern.laser_wire", "%1$s %2$s Laser Wire");
                translations.put("transport.gt6modern.logistics_wire", "%1$s %2$s Logistics Wire");
                translations.put("block.gt6modern.brass_item_pipe", "Brass Item Pipe");
                translations.put("block.gt6modern.bronze_fluid_pipe", "Bronze Fluid Pipe");
                translations.put("block.gt6modern.bronze_steam_engine", "Bronze Steam Engine");
                translations.put("machine.gt6modern.solid_bronze", "Burning Box (Solid, Bronze)");
                translations.put("machine.gt6modern.boiler_bronze", "Steam Boiler Tank (Bronze)");
                translations.put("message.gt6modern.solid_bronze.fuel_hint", "Fuel: Coal or Charcoal. Insert and ignite at the front; keep air access and empty the ashes.");
                translations.put("message.gt6modern.boiler_bronze.status", "Water: %1$s / 4000 L; Steam: %2$s / 480000 L. For the Crusher, stop the engine to build pressure, then resume near 460000 L. Full pressure explodes!");
                translations.put("message.gt6modern.boiler_family.status", "Water: %1$s / 4000 L; Steam: %2$s / %3$s L. Steam flows above half pressure; full pressure explodes!");
                translations.put("message.gt6modern.portal.activated", "Portal activated! It relays items, fluids and GT energy to the closest paired portal within 512 m.");
                translations.put("block.gt6modern.surface_rock", "Surface Rock");
                translations.put(
                    "block.gt6modern.stone_layer_indicator_rock",
                    "Stone Layer Indicator Rock"
                );
                // W-I3b (D102): the Nether rack (zh placeholder pending T127H).
                translations.put("block.gt6modern.nether_rock_indicator", "Nether Surface Rack");
                for (String material : org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS) {
                    translations.put("block.gt6modern.nether_crystal_" + material,
                        material.replace('_', ' ') + " Nether Crystal Ore");
                }
                // T127G task 9 (D096): fluid-spring body blocks.
                translations.put("block.gt6modern.liquid_extra_heavy_oil", "Extra Heavy Oil");
                translations.put("block.gt6modern.liquid_heavy_oil", "Heavy Oil");
                translations.put("block.gt6modern.liquid_medium_oil", "Medium Oil");
                translations.put("block.gt6modern.liquid_light_oil", "Light Oil");
                translations.put("block.gt6modern.gas_natural_gas", "Natural Gas");
                translations.put("block.gt6modern.watergeothermal", "Geothermal Water");
                // T127G task 10 (D097): surface-water liquid blocks (PR #48 R1).
                translations.put("block.gt6modern.sea_water", "Sea Water");
                translations.put("block.gt6modern.riverwater", "River Water");
                translations.put("block.gt6modern.water_dirty", "Dirty Water");
                // Deepslate ore block names are derived per family (task 4 gap fix).
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "Redstone Emitter Cover"
                );
                translations.put("item.gt6modern.selector_tag", "Selector Tag");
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
                    "message.gt6modern.cover.catalog.attached",
                    "GT6 cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.removed",
                    "GT6 cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_outward",
                    "Cover direction: out of host."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_inward",
                    "Cover direction: into host."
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
                translations.put("message.gt6modern.cover.selector.reset_enabled", "Buttons will reset.");
                translations.put("message.gt6modern.cover.selector.reset_disabled", "Buttons stay pressed.");
                translations.put(
                    "message.gt6modern.cover.machine_controller.on",
                    "Machine runs when redstone input is ON."
                );
                translations.put(
                    "message.gt6modern.cover.machine_controller.off",
                    "Machine runs when redstone input is OFF."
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
                    "message.gt6modern.cover.filter.empty",
                    "Filter is empty."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.target",
                    "Filters for: %1$s"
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
                translations.put("message.gt6modern.cover.progress_scale.scales_up", "Redstone scales up.");
                translations.put("message.gt6modern.cover.progress_scale.scales_down", "Redstone scales down.");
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
                translations.put("message.gt6modern.measuring_pot.limit", "Limit: %1$s L");
                translations.put(
                    "message.gt6modern.barometer_gas_cylinder.limit",
                    "Gas cylinder limit: %1$s mB"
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
                addMachineTranslations(translations, locale);
            }
            case ZH_CN -> {
                translations.put("transport.gt6modern.rotational_axle", "%1$s %2$s 旋转轴");
                translations.put("transport.gt6modern.electric_wire", "%1$s %2$s 电线");
                translations.put("transport.gt6modern.electric_cable", "%1$s %2$s 电缆");
                translations.put("transport.gt6modern.item_pipe", "%1$s %2$s 物品管道");
                translations.put("transport.gt6modern.fluid_pipe", "%1$s %2$s 流体管道");
                translations.put("transport.gt6modern.redstone_wire", "%1$s %2$s 红石线");
                translations.put("transport.gt6modern.laser_wire", "%1$s %2$s 激光线");
                translations.put("transport.gt6modern.logistics_wire", "%1$s %2$s 物流线");
                translations.put("block.gt6modern.brass_item_pipe", "黄铜物品管道");
                translations.put("block.gt6modern.bronze_fluid_pipe", "青铜流体管道");
                translations.put("block.gt6modern.surface_rock", "地表岩石");
                translations.put(
                    "block.gt6modern.stone_layer_indicator_rock",
                    "岩层指示石"
                );
                translations.put("block.gt6modern.nether_rock_indicator", "下界地表岩架");
                for (String material : org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS) {
                    translations.put("block.gt6modern.nether_crystal_" + material,
                        material + " 下界晶体矿");
                }
                // T127G task 9 (D096): fluid-spring body blocks.
                translations.put("block.gt6modern.liquid_extra_heavy_oil", "超重质原油");
                translations.put("block.gt6modern.liquid_heavy_oil", "重质原油");
                translations.put("block.gt6modern.liquid_medium_oil", "中质原油");
                translations.put("block.gt6modern.liquid_light_oil", "轻质原油");
                translations.put("block.gt6modern.gas_natural_gas", "天然气");
                translations.put("block.gt6modern.watergeothermal", "地热水");
                // T127G task 10 (D097): surface-water liquid blocks (PR #48 R1).
                translations.put("block.gt6modern.sea_water", "海水");
                translations.put("block.gt6modern.riverwater", "河水");
                translations.put("block.gt6modern.water_dirty", "污水");
                translations.put("fluid_type.gt6modern.distilled_water", "蒸馏水");
                translations.put("item.gt6modern.distilled_water_bucket", "蒸馏水桶");
                translations.put("fluid_type.gt6modern.molten_copper", "熔融铜");
                translations.put("item.gt6modern.molten_copper_bucket", "熔融铜桶");
                translations.put("fluid_type.gt6modern.molten_tin", "熔融锡");
                translations.put("item.gt6modern.molten_tin_bucket", "熔融锡桶");
                translations.put("fluid_type.gt6modern.molten_bronze", "熔融青铜");
                translations.put("item.gt6modern.molten_bronze_bucket", "熔融青铜桶");
                translations.put("block.gt6modern.bronze_steam_engine", "青铜蒸汽机");
                translations.put("machine.gt6modern.solid_bronze", "青铜固体燃烧箱");
                translations.put("machine.gt6modern.boiler_bronze", "青铜蒸汽锅炉");
                translations.put("message.gt6modern.solid_bronze.fuel_hint", "燃料：煤炭、木炭。正面投入并点火，保持进气畅通并清理灰烬。");
                translations.put("message.gt6modern.boiler_bronze.status", "水：%1$s / 4000 L；蒸汽：%2$s / 480000 L。驱动粉碎机时先停蒸汽机蓄压，接近 460000 L 后开机；满压会爆炸！");
                translations.put("message.gt6modern.boiler_family.status", "水：%1$s / 4000 L；蒸汽：%2$s / %3$s L。超过半压才输出蒸汽，满压会爆炸！");
                translations.put("message.gt6modern.portal.activated", "传送门已激活！它会把物品、流体和 GT 能量中继到 512 米内最近的配对传送门。");
                // Deepslate ore block names are derived per family (task 4 gap fix).
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "红石信号发射器覆板"
                );
                translations.put("item.gt6modern.selector_tag", "选择器标签");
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
                    "message.gt6modern.cover.catalog.attached",
                    "已安装 GT6 覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.removed",
                    "已拆下 GT6 覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_outward",
                    "覆板方向：从宿主向外。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_inward",
                    "覆板方向：向宿主内部。"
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
                translations.put("message.gt6modern.cover.selector.reset_enabled", "按钮将自动复位。");
                translations.put("message.gt6modern.cover.selector.reset_disabled", "按钮将保持按下。");
                translations.put(
                    "message.gt6modern.cover.machine_controller.on",
                    "红石输入开启时机器运行。"
                );
                translations.put(
                    "message.gt6modern.cover.machine_controller.off",
                    "红石输入关闭时机器运行。"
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
                    "message.gt6modern.cover.filter.empty",
                    "过滤目标为空。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.target",
                    "过滤目标：%1$s"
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
                translations.put("message.gt6modern.cover.progress_scale.scales_up", "红石信号随进度升高。");
                translations.put("message.gt6modern.cover.progress_scale.scales_down", "红石信号随进度降低。");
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
                translations.put("message.gt6modern.measuring_pot.limit", "限额：%1$s L");
                translations.put(
                    "message.gt6modern.barometer_gas_cylinder.limit",
                    "气瓶限额：%1$s mB"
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
                addMachineTranslations(translations, locale);
            }
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        }
    }
}

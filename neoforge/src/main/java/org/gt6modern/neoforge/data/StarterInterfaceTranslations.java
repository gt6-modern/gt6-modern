// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

import static org.gt6modern.neoforge.data.StarterTranslations.EN_US;
import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;

/**
 * B10 (#393 phase 1): misc GUI, tooltip, cover and item-message translations, split out of
 * StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterInterfaceTranslations {
    private StarterInterfaceTranslations() {
    }

// Basic-processing GUI labels plus the advanced-button and USB-switch translations.
    static void addBasicProcessingUi(Map<String, String> translations, String locale) {
        translations.put("gui.gt6modern.basic_processing.inputs", locale.equals(ZH_CN) ? "输入" : "Inputs");
        translations.put("gui.gt6modern.basic_processing.outputs", locale.equals(ZH_CN) ? "输出" : "Outputs");
        translations.put("gui.gt6modern.basic_processing.fluid_inputs", locale.equals(ZH_CN) ? "流体输入" : "Fluids in");
        translations.put("gui.gt6modern.basic_processing.fluid_outputs", locale.equals(ZH_CN) ? "流体输出" : "Fluids out");
        translations.put("gui.gt6modern.basic_processing.fluid_amount", locale.equals(ZH_CN) ? "数量：%1$s mB" : "Amount: %1$s mB");
        translations.put("gui.gt6modern.basic_processing.fluid_readonly", locale.equals(ZH_CN) ? "仅显示；使用龙头或喷嘴提取" : "Display only; extract with a Tap or Nozzle");
        translations.put("gui.gt6modern.basic_processing.energy", locale.equals(ZH_CN) ? "储存：%1$s %2$s" : "Stored: %1$s %2$s");
        translations.put("gui.gt6modern.basic_processing.status", locale.equals(ZH_CN) ? "%1$s · 选择器：%2$s" : "%1$s · Selector: %2$s");
        translations.put("gui.gt6modern.basic_processing.phase.idle", locale.equals(ZH_CN) ? "空闲" : "Idle");
        translations.put("gui.gt6modern.basic_processing.phase.processing", locale.equals(ZH_CN) ? "加工中" : "Processing");
        translations.put("gui.gt6modern.basic_processing.phase.output_blocked", locale.equals(ZH_CN) ? "输出受阻" : "Output blocked");
        org.gt6modern.neoforge.machine.AdvancedButtonTranslations.add(translations, locale);
        org.gt6modern.neoforge.machine.UsbSwitchTranslations.add(translations, locale);
    }

    static void addBuilderWandTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        translations.put("message.gt6modern.builder_wand.tooltip", chinese
            ? "建造魔杖：对着方块点击即可用背包中的同种方块修补多方块结构"
            : "Builder's Wand: right-click a block to repair multiblock structures from matching blocks in your inventory");
    }

    static void addBumbleBlockTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        // Legacy LH.RANGE / TOOL_TO_ACCESS_SCOOP / TOOL_TO_MEASURE_THERMOMETER and the
        // onToolClick2 thermometer readout (MultiTileEntityBumbliary.java:88-92,301-304).
        translations.put("tooltip.gt6modern.bumbliary.range", chinese ? "范围：%1$s" : "Range: %1$s");
        translations.put("tooltip.gt6modern.bumbliary.scoop", chinese
            ? "使用 Scoop 提取（熊）蜂" : "Use Scoop to extract (Bumble-)Bees");
        translations.put("tooltip.gt6modern.bumble.thermometer", chinese
            ? "使用温度计测量" : "Use Thermometer to Measure");
        translations.put("message.gt6modern.bumble.thermometer", chinese
            ? "温度：%1$sK - 湿度：%2$s" : "Temperature: %1$sK - Humidity: %2$s");
        put(translations, "gui.gt6modern.bumblelyzer.batch", chinese,
            "Batch: %1$s", "批次：%1$s");
        put(translations, "gui.gt6modern.bumblelyzer.honey", chinese,
            "Honey: %1$s / %2$s mB", "蜂蜜：%1$s / %2$s mB");
        put(translations, "gui.gt6modern.bumbliary.life", chinese,
            "Life: %1$s", "寿命：%1$s");
        put(translations, "gui.gt6modern.bumbliary.breeding", chinese,
            "Breeding: %1$s", "繁育：%1$s");
        put(translations, "gui.gt6modern.bumbliary.offspring", chinese,
            "Offspring: %1$s", "幼蜂：%1$s");
        put(translations, "gui.gt6modern.bumbliary.temperature", chinese,
            "Temp: %1$s K", "温度：%1$s K");
        put(translations, "gui.gt6modern.bumbliary.humidity", chinese,
            "Humidity: %1$s%%", "湿度：%1$s%%");
        put(translations, "gui.gt6modern.bumbliary.sky", chinese,
            "Sky: %1$s", "天空：%1$s");
        put(translations, "gui.gt6modern.bumbliary.sky.open", chinese,
            "Open sky", "露天");
        put(translations, "gui.gt6modern.bumbliary.sky.sheltered", chinese,
            "Sheltered", "遮蔽");
        put(translations, "gui.gt6modern.bumbliary.status", chinese,
            "Status: %1$s", "状态：%1$s");
        put(translations, "gui.gt6modern.bumbliary.status.queen", chinese,
            "Queen active", "蜂后运行中");
        put(translations, "gui.gt6modern.bumbliary.status.breeding", chinese,
            "Breeding", "繁育中");
        put(translations, "gui.gt6modern.bumbliary.status.idle", chinese,
            "Idle", "空闲");
    }

    private static void put(Map<String, String> translations, String key, boolean chinese,
        String english, String chineseText) {
        translations.put(key, chinese ? chineseText : english);
    }

    /** Legacy MultiItemBumbles.addAdditionalToolTips L502-560 and getFlowerTooltip L351-367. */
    static void addBumbleItemTooltipTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, "tooltip.gt6modern.bumble.requirement", chinese, "Requirement: %1$s", "需求：%1$s");
        put(translations, "tooltip.gt6modern.bumble.flower.water", chinese, "Water", "水");
        put(translations, "tooltip.gt6modern.bumble.flower.magical", chinese, "Magical Biome, Thaumic Flowers or Rainbow Leaves", "魔法生物群系、神秘花或彩虹树叶");
        put(translations, "tooltip.gt6modern.bumble.flower.nether", chinese, "Netherwart", "下界疣");
        put(translations, "tooltip.gt6modern.bumble.flower.end", chinese, "End Portal, End Biome or Dragon Egg", "末地传送门、末地生物群系或龙蛋");
        put(translations, "tooltip.gt6modern.bumble.flower.stone", chinese, "Stone, Cobble or Mossy", "石头、圆石或苔石");
        put(translations, "tooltip.gt6modern.bumble.flower.cocoa", chinese, "Cocoa", "可可");
        put(translations, "tooltip.gt6modern.bumble.flower.frozen", chinese, "Snow or Ice", "雪或冰");
        put(translations, "tooltip.gt6modern.bumble.flower.shroom", chinese, "Mycelium or Mushrooms", "菌丝体或蘑菇");
        put(translations, "tooltip.gt6modern.bumble.flower.desert", chinese, "Desert Flowers and Cacti (even potted ones work)", "沙漠花朵与仙人掌（盆栽的也算）");
        put(translations, "tooltip.gt6modern.bumble.flower.clay", chinese, "Raw Clay Blocks", "生黏土块");
        put(translations, "tooltip.gt6modern.bumble.flower.rubber", chinese, "Rubber Tree Resin Holes", "橡胶树树脂孔");
        put(translations, "tooltip.gt6modern.bumble.flower.soul", chinese, "Soul Sand Blocks", "灵魂沙块");
        put(translations, "tooltip.gt6modern.bumble.flower.default", chinese, "Flowers (even potted ones work)", "花朵（盆栽的也算）");
        put(translations, "tooltip.gt6modern.bumble.no_data", chinese, "No Genetic Data to display", "没有可显示的基因数据");
        put(translations, "tooltip.gt6modern.bumble.no_data_random", chinese, "Generates random 'Outsider-Plains-Biome' Genes when used", "使用时生成随机的“外来平原生物群系”基因");
        put(translations, "tooltip.gt6modern.bumble.level", chinese, "Level: %1$s of 4", "等级：4 级中的第 %1$s 级");
        put(translations, "tooltip.gt6modern.bumble.not_scanned", chinese, "Not scanned yet!", "尚未扫描！");
        put(translations, "tooltip.gt6modern.bumble.data.humidity_temp", chinese, "Humidity: %1$s to %2$s   Temp: %3$sK to %4$sK", "湿度：%1$s 至 %2$s   温度：%3$sK 至 %4$sK");
        put(translations, "tooltip.gt6modern.bumble.data.offspring_life", chinese, "Offspring: %1$s   Life: %2$s ticks", "后代：%1$s   寿命：%2$s 刻");
        put(translations, "tooltip.gt6modern.bumble.data.efficiency", chinese, "Eff: %1$s%%   Aggro: %2$s%%", "效率：%1$s%%   攻击性：%2$s%%");
        put(translations, "tooltip.gt6modern.bumble.time.both", chinese, "Doesn't take breaks", "不休息");
        put(translations, "tooltip.gt6modern.bumble.time.day", chinese, "Works at Day", "白天工作");
        put(translations, "tooltip.gt6modern.bumble.time.night", chinese, "Works at Night", "夜晚工作");
        put(translations, "tooltip.gt6modern.bumble.time.neither", chinese, "Doesn't work at any Time (BUG!!!)", "任何时间都不工作（BUG！！！）");
        put(translations, "tooltip.gt6modern.bumble.weather.both", chinese, "Can fly during any Weather", "任何天气都能飞行");
        put(translations, "tooltip.gt6modern.bumble.weather.rain", chinese, "Can fly during Rain, but not during Storms", "雨天能飞行，但暴风雨时不能");
        put(translations, "tooltip.gt6modern.bumble.weather.storm", chinese, "Can fly during Storms, but not when it Rains", "暴风雨时能飞行，但下雨时不能");
        put(translations, "tooltip.gt6modern.bumble.weather.none", chinese, "Weak to Weather", "不耐天气");
        put(translations, "tooltip.gt6modern.bumble.inside.both", chinese, "Doesn't care whether to bee In- or Outside", "在室内或室外都可以");
        put(translations, "tooltip.gt6modern.bumble.inside.outside", chinese, "Needs to bee Outside", "需要在室外");
        put(translations, "tooltip.gt6modern.bumble.inside.inside", chinese, "Needs to bee Inside", "需要在室内");
        put(translations, "tooltip.gt6modern.bumble.inside.neither", chinese, "Doesn't work anywhere (BUG!!!)", "哪里都不工作（BUG！！！）");
    }

    static void addProspectorTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        translations.put("item.gt6modern.prospector", chinese ? "探矿仪" : "Prospector");
        translations.put("item.gt6modern.prospector.found_ore", chinese ? "%s！" : "%s!");
        translations.put("item.gt6modern.prospector.found_traces",
            chinese ? "发现了%s的痕迹" : "Found traces of %s");
        translations.put("item.gt6modern.prospector.no_traces",
            chinese ? "没有发现矿石痕迹" : "No traces of Ore found");
        translations.put("item.gt6modern.prospector.lava",
            chinese ? "这块岩石后面有熔岩" : "There is Lava behind this Rock");
        translations.put("item.gt6modern.prospector.fluid",
            chinese ? "这块岩石后面有流体" : "There is a Fluid behind this Rock");
        translations.put("item.gt6modern.prospector.air_pocket",
            chinese ? "这块岩石后面有空洞" : "There is an Air Pocket behind this Rock");
        translations.put("item.gt6modern.prospector.material_changing",
            chinese ? "这块岩石后面的材质正在变化" : "Material is changing behind this Rock");
    }

    static void addFluidContainerTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        translations.put("death.attack.gt6modern.alcohol", chinese
            ? "%1$s 死于酒精中毒" : "%1$s died from alcohol poisoning");
        translations.put("death.attack.gt6modern.caffeine", chinese
            ? "%1$s 摄入了过量咖啡因" : "%1$s overdosed on caffeine");
        translations.put("death.attack.gt6modern.dehydration", chinese
            ? "%1$s 摄入了致命剂量的盐" : "%1$s took more than the deadly dose of Salt");
        translations.put("death.attack.gt6modern.sugar", chinese
            ? "%1$s 死于糖尿病" : "%1$s died of Diabetes");
        translations.put("death.attack.gt6modern.fat", chinese
            ? "%1$s 心脏病发作了" : "%1$s got a Heart Attack");
        translations.put("death.attack.gt6modern.exploded", chinese ? "%1$s 炸开了" : "%1$s exploded");
        translations.put("message.gt6modern.pipeline.is_target", chinese ? "此端点是接收目标" : "Is the target");
        translations.put("message.gt6modern.pipeline.has_target", chinese ? "已找到目标" : "Has target");
        translations.put("message.gt6modern.pipeline.no_target", chinese ? "没有已加载的目标" : "Has no loaded target");
        translations.put("message.gt6modern.pipeline.sender", chinese ? "发送端坐标：X %s，Y %s，Z %s" : "Sender at: X %s Y %s Z %s");
        translations.put("message.gt6modern.pipeline.target_hint", chinese ? "目标应在：X %s，Y %s，Z %s" : "Target should be around: X %s Y %s Z %s");
        translations.put("message.gt6modern.barrel.sealed", chinese ? "已密封" : "Sealed");
        translations.put("message.gt6modern.barrel.normal", chinese ? "普通模式" : "Normal");
        translations.put("message.gt6modern.barrel.auto_output_enabled", chinese
            ? "将根据重力与物态填充上下相邻储罐" : "Will fill vertically adjacent tanks depending on gravity and state of matter");
        translations.put("message.gt6modern.barrel.auto_output_disabled", chinese
            ? "不会填充上下相邻储罐" : "Will not fill vertically adjacent tanks");
        translations.put("message.gt6modern.fluid_container.contents", chinese
            ? "内容：%1$s，%2$s / %3$s mB" : "Contents: %1$s, %2$s / %3$s mB");
        translations.put("message.gt6modern.fluid_container.empty", chinese ? "空" : "Empty");
    }

    static void addFluidPipelineSegmentTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        Object[][] materials = {
            { "stainless_steel", "Stainless Steel", "不锈钢" },
            { "tungsten", "Tungsten", "钨" },
            { "adamantium", "Adamantium", "精金" },
            { "draconium", "Draconium", "龙" }
        };
        for (Object[] material : materials) {
            String id = (String) material[0];
            long temperature = org.gt6modern.core.recipe.rule.RuleMaterialProfiles
                .require(org.gt6modern.core.material.MaterialId.parse("gt6modern:" + id))
                .meltingPointKelvin();
            String name = chinese ? (String) material[2] : (String) material[1];
            translations.put("block.gt6modern.long_distance_fluid_pipeline." + id,
                chinese
                    ? "长距离流体管线（" + name + "，" + temperature + " K）"
                    : "Long-Distance Fluid Pipeline (" + name + ", " + temperature + " K)");
        }
    }

    static void addMassStorageToolTranslations(Map<String, String> translations, String locale) {
        if (locale.equals(EN_US)) {
            translations.put("tooltip.gt6modern.mass_storage.capacity", "Can store items of one type. Capacity: %1$s");
            translations.put("tooltip.gt6modern.plastic_box.reset", "Crafting this box alone resets it to the next size and destroys all contents, filters, names and paid covers.");
            translations.put("tooltip.gt6modern.duct_tape.description", "Can fix anything!*");
            translations.put("tooltip.gt6modern.duct_tape.remaining", "Remaining Uses: %1$s");
            translations.put("tooltip.gt6modern.duct_tape.unstackable_use", "Not usable when stacked!");
            translations.put("message.gt6modern.mass_storage.insufficient_tape", "Not enough Tape left to contain the Items!");
            translations.put("message.gt6modern.mass_storage.contains", "Contains: %1$s %2$s");
            translations.put("message.gt6modern.mass_storage.empty", "Storage is empty");
            translations.put("message.gt6modern.mass_storage.auto_output_on", "Will fill inventories below");
            translations.put("message.gt6modern.mass_storage.auto_output_off", "Won't fill inventories below");
            translations.put("message.gt6modern.mass_storage.reset_filter_on", "Filter resets when empty");
            translations.put("message.gt6modern.mass_storage.reset_filter_off", "Filter stays when empty");
            translations.put("message.gt6modern.mass_storage.overflow_on", "Will emit overflow to inventories below");
            translations.put("message.gt6modern.mass_storage.overflow_off", "Won't emit overflow to inventories below");
            translations.put("message.gt6modern.mass_storage.sealed", "Will keep content when harvested");
        } else if (locale.equals(ZH_CN)) {
            translations.put("tooltip.gt6modern.mass_storage.capacity", "可存储一种物品，容量：%1$s");
            translations.put("tooltip.gt6modern.plastic_box.reset", "将此箱单独放入合成栏会重置为下一容量，并清空所有内容、过滤器、名称和已安装覆板。");
            translations.put("tooltip.gt6modern.duct_tape.description", "能修好一切！*");
            translations.put("tooltip.gt6modern.duct_tape.remaining", "剩余用量：%1$s");
            translations.put("tooltip.gt6modern.duct_tape.unstackable_use", "堆叠时不可使用！");
            translations.put("message.gt6modern.mass_storage.insufficient_tape", "剩余胶带不足，无法封存这些物品！");
            translations.put("message.gt6modern.mass_storage.contains", "存储：%1$s %2$s");
            translations.put("message.gt6modern.mass_storage.empty", "存储为空");
            translations.put("message.gt6modern.mass_storage.auto_output_on", "将填充下方容器");
            translations.put("message.gt6modern.mass_storage.auto_output_off", "不会填充下方容器");
            translations.put("message.gt6modern.mass_storage.reset_filter_on", "为空时重置过滤器");
            translations.put("message.gt6modern.mass_storage.reset_filter_off", "为空时保留过滤器");
            translations.put("message.gt6modern.mass_storage.overflow_on", "将向下方容器输出溢出");
            translations.put("message.gt6modern.mass_storage.overflow_off", "不会向下方容器输出溢出");
            translations.put("message.gt6modern.mass_storage.sealed", "收获时保留内容");
        }
    }

// Ender garbage bin tooltips.
    static void addEnderGarbageBinTooltips(Map<String, String> translations, String locale) {
        translations.put("tooltip.gt6modern.ender_garbage_bin.recovery", locale.equals(ZH_CN)
            ? "投入的物品与流体可通过本存档共享的末影垃圾场回收" : "Items and fluids can be recovered through this save's Ender Garbage Dump");
        translations.put("tooltip.gt6modern.ender_garbage_bin.redstone", locale.equals(ZH_CN)
            ? "红石信号暂停物品处理并阻止流体输入" : "Redstone pauses item processing and blocks fluid input");
        translations.put("tooltip.gt6modern.ender_garbage_bin.limits", locale.equals(ZH_CN)
            ? "黑名单物品与超出池容量的部分会被销毁" : "Blacklisted items and amounts beyond the pool limits are lost");
    }

    static void addFilterTranslations(Map<String, String> translations, String locale) {
        translations.put("gui.gt6modern.filter.title", locale.equals(ZH_CN)
            ? "过滤器" : "Filter");
        translations.put("gui.gt6modern.filter.prefix_title", locale.equals(ZH_CN)
            ? "前缀过滤器" : "Prefix Filter");
        translations.put("gui.gt6modern.filter.allow_short", locale.equals(ZH_CN)
            ? "放行" : "Allow");
        translations.put("gui.gt6modern.filter.block_short", locale.equals(ZH_CN)
            ? "拦截" : "Block");
        translations.put("gui.gt6modern.filter.whitelist", locale.equals(ZH_CN)
            ? "白名单过滤" : "Whitelist filter");
        translations.put("gui.gt6modern.filter.blacklist", locale.equals(ZH_CN)
            ? "黑名单过滤" : "Blacklist filter");
        translations.put("gui.gt6modern.filter.facings", locale.equals(ZH_CN)
            ? "主面：%1$s；副面：%2$s" : "Primary: %1$s; secondary: %2$s");
        translations.put("gui.gt6modern.filter.direction.down", locale.equals(ZH_CN)
            ? "下" : "Down");
        translations.put("gui.gt6modern.filter.direction.up", locale.equals(ZH_CN)
            ? "上" : "Up");
        translations.put("gui.gt6modern.filter.direction.north", locale.equals(ZH_CN)
            ? "北" : "North");
        translations.put("gui.gt6modern.filter.direction.south", locale.equals(ZH_CN)
            ? "南" : "South");
        translations.put("gui.gt6modern.filter.direction.west", locale.equals(ZH_CN)
            ? "西" : "West");
        translations.put("gui.gt6modern.filter.direction.east", locale.equals(ZH_CN)
            ? "东" : "East");
        translations.put("gui.gt6modern.filter.profile.items", locale.equals(ZH_CN)
            ? "过滤物品；主面绕过本过滤规则" : "Filters items; the primary side bypasses these rules");
        translations.put("gui.gt6modern.filter.profile.fluids", locale.equals(ZH_CN)
            ? "过滤流体；主面绕过本过滤规则" : "Filters fluids; the primary side bypasses these rules");
        translations.put("gui.gt6modern.filter.profile.both", locale.equals(ZH_CN)
            ? "过滤物品与流体；主面绕过本过滤规则" : "Filters items and fluids; the primary side bypasses these rules");
        translations.put("gui.gt6modern.filter.profile.prefix", locale.equals(ZH_CN)
            ? "按前缀过滤物品；流体不受本过滤器限制" : "Filters item prefixes; fluids pass this filter");
        translations.put("gui.gt6modern.filter.prefix", locale.equals(ZH_CN)
            ? "已选前缀：%1$s" : "Selected prefix: %1$s");
        translations.put("gui.gt6modern.filter.any_material", locale.equals(ZH_CN)
            ? "任意材料" : "Any material");
        translations.put("gui.gt6modern.filter.prefix_unset", locale.equals(ZH_CN)
            ? "未选择前缀：拦截所有物品" : "No prefix selected: all items are blocked");
        translations.put("gui.gt6modern.filter.prefix_hint", locale.equals(ZH_CN)
            ? "手持物品点击可选择或轮换其可用前缀；空手点击清除" : "Click with a held item to select or cycle its eligible prefixes; click empty-handed to clear");
        translations.put("gui.gt6modern.filter.ghost_hint", locale.equals(ZH_CN)
            ? "手持物品点击复制一个样本；空手左键清除，空手右键转换或放宽规则" : "Click with a held item to copy one sample; empty left-click clears, empty right-click converts or relaxes the rule");
        translations.put("gui.gt6modern.filter.shift_hint", locale.equals(ZH_CN)
            ? "Shift 点击背包物品，将首个未设定规则复制到空槽；不消耗物品" : "Shift-click an inventory item to copy the first missing rule into an empty slot; no items are consumed");
        translations.put("gui.gt6modern.filter.rule.empty", locale.equals(ZH_CN)
            ? "空过滤样本" : "Empty filter sample");
        translations.put("gui.gt6modern.filter.rule.exact", locale.equals(ZH_CN)
            ? "匹配物品身份、元数据及已配置的附加数据" : "Matches item identity, metadata and configured extra data");
        translations.put("gui.gt6modern.filter.rule.relaxed", locale.equals(ZH_CN)
            ? "匹配物品身份与元数据；忽略附加数据" : "Matches item identity and metadata; ignores extra data");
        translations.put("gui.gt6modern.filter.rule.wildcard", locale.equals(ZH_CN)
            ? "匹配原版物品族；忽略元数据与附加数据" : "Matches the legacy item family; ignores metadata and extra data");
        translations.put("gui.gt6modern.filter.rule.fluid", locale.equals(ZH_CN)
            ? "匹配此流体身份" : "Matches this fluid identity");
        translations.put("gui.gt6modern.filter.rule.prefix", locale.equals(ZH_CN)
            ? "匹配已选物品前缀" : "Matches the selected item prefix");
        translations.put("tooltip.gt6modern.filter.open", locale.equals(ZH_CN)
            ? "右键任意侧面配置过滤样本" : "Right-click any side to configure filter samples");
        translations.put("tooltip.gt6modern.filter.screwdriver", locale.equals(ZH_CN)
            ? "螺丝刀：切换白名单／黑名单" : "Screwdriver: toggle whitelist / blacklist");
        translations.put("tooltip.gt6modern.filter.soft_hammer", locale.equals(ZH_CN)
            ? "软锤：清除规则并恢复白名单" : "Soft hammer: clear rules and reset to whitelist");
        translations.put("tooltip.gt6modern.filter.wrench", locale.equals(ZH_CN)
            ? "扳手：设置主面朝向" : "Wrench: set primary facing");
        translations.put("tooltip.gt6modern.filter.monkey_wrench", locale.equals(ZH_CN)
            ? "活动扳手：设置副面朝向" : "Monkey wrench: set secondary facing");
        translations.put("tooltip.gt6modern.bookshelf.no_gui", locale.equals(ZH_CN)
            ? "28个单件储物格；点击书架前后两面存取" : "28 single-item slots; click either shelf face");
        translations.put("tooltip.gt6modern.bookshelf.tools", locale.equals(ZH_CN)
            ? "扳手可调整朝向；钳子可取出物品；放大镜可查看物品" : "Wrench sets facing; pincers retrieve items; magnifying glass inspects them");
        translations.put("tooltip.gt6modern.filter.magnifying_glass", locale.equals(ZH_CN)
            ? "放大镜：查看模式与朝向" : "Magnifying glass: report mode and facings");
        translations.put("message.gt6modern.filter.cleared", locale.equals(ZH_CN)
            ? "已清空过滤器" : "Cleared the filter");
    }

// Custom gearbox, direction, machine status, sensor, drawer and hopper texts.
    static void addGearboxAndMachineMessages(Map<String, String> translations, String locale) {
        translations.put("message.gt6modern.custom_gearbox.missing_gear", locale.equals(ZH_CN) ? "背包中没有对应材料的齿轮！" : "No gear of the corresponding material in your inventory!");
        translations.put("message.gt6modern.custom_gearbox.accepts", locale.equals(ZH_CN) ? "输入面：%1$s" : "Accepts from %1$s");
        translations.put("message.gt6modern.custom_gearbox.emits", locale.equals(ZH_CN) ? "输出面：%1$s" : "Emits to %1$s");
        translations.put("message.gt6modern.custom_gearbox.rotation", locale.equals(ZH_CN) ? "旋转功率：%1$s RU/t" : "%1$s RU/t");
        translations.put("message.gt6modern.custom_gearbox.invalid", locale.equals(ZH_CN) ? "齿轮啮合错误！" : "Gears are interlocked improperly!");
        translations.put("message.gt6modern.custom_gearbox.jammed", locale.equals(ZH_CN) ? "齿轮啮合正确，但已卡死！" : "Gears are interlocked properly, but jammed!");
        translations.put("message.gt6modern.custom_gearbox.valid", locale.equals(ZH_CN) ? "齿轮啮合正确。" : "Gears are interlocked properly.");
        translations.put("tooltip.gt6modern.custom_gearbox.speed", locale.equals(ZH_CN) ? "最大转速：%1$s RU" : "Maximum speed: %1$s RU");
        translations.put("tooltip.gt6modern.custom_gearbox.wrench", locale.equals(ZH_CN) ? "扳手：安装或拆卸背包中的齿轮" : "Wrench: install or remove gears from your inventory");
        translations.put("tooltip.gt6modern.custom_gearbox.monkeywrench", locale.equals(ZH_CN) ? "活动扳手：改变轴方向" : "Monkey wrench: change axle direction");
        translations.put("tooltip.gt6modern.custom_gearbox.softhammer", locale.equals(ZH_CN) ? "软锤：切换卡死状态；放大镜：查看啮合" : "Soft hammer: toggle jam; magnifying glass: inspect interlock");
        translations.put("direction.gt6modern.down", locale.equals(ZH_CN) ? "下" : "Down");
        translations.put("direction.gt6modern.up", locale.equals(ZH_CN) ? "上" : "Up");
        translations.put("direction.gt6modern.north", locale.equals(ZH_CN) ? "北" : "North");
        translations.put("direction.gt6modern.south", locale.equals(ZH_CN) ? "南" : "South");
        translations.put("direction.gt6modern.west", locale.equals(ZH_CN) ? "西" : "West");
        translations.put("direction.gt6modern.east", locale.equals(ZH_CN) ? "东" : "East");

        translations.put("message.gt6modern.steam_turbine.clockwise", locale.equals(ZH_CN)
            ? "顺时针" : "Clockwise");
        translations.put("message.gt6modern.steam_turbine.counterclockwise", locale.equals(ZH_CN)
            ? "逆时针" : "Counterclockwise");
        translations.put("message.gt6modern.electric_motor.clockwise", locale.equals(ZH_CN)
            ? "顺时针" : "Clockwise");
        translations.put("message.gt6modern.electric_motor.counterclockwise", locale.equals(ZH_CN)
            ? "逆时针" : "Counterclockwise");
        translations.put("message.gt6modern.electric_transformer.normal", locale.equals(ZH_CN)
            ? "正向" : "Normal");
        translations.put("message.gt6modern.electric_transformer.reversed", locale.equals(ZH_CN)
            ? "反向" : "Reversed");
        translations.put("message.gt6modern.thermal.temperature", locale.equals(ZH_CN)
            ? "温度：%1$s K" : "Temperature: %1$s K");
        translations.put("gui.gt6modern.sensor.averaging", locale.equals(ZH_CN)
            ? "平均窗口：%1$s 个采样" : "Average: %1$s samples");
        translations.put("message.gt6modern.drawer.access_sided", locale.equals(ZH_CN)
            ? "自动化访问：分面" : "Automation access: Sided");
        translations.put("message.gt6modern.drawer.access_anywhere", locale.equals(ZH_CN)
            ? "自动化访问：任意面" : "Automation access: Anywhere");
        translations.put("tooltip.gt6modern.hopper.slots", locale.equals(ZH_CN) ? "物品槽：%s" : "Item slots: %s");
        translations.put("tooltip.gt6modern.hopper.batch", locale.equals(ZH_CN) ? "传输数量：%s" : "Transfer amount: %s");
        translations.put("tooltip.gt6modern.hopper.exact", locale.equals(ZH_CN) ? "精确插入模式" : "Exact insertion mode");
        translations.put("tooltip.gt6modern.hopper.screwdriver", locale.equals(ZH_CN) ? "螺丝刀：调整传输数量" : "Screwdriver: adjust transfer amount");
        translations.put("tooltip.gt6modern.hopper.monkey_wrench", locale.equals(ZH_CN) ? "活动扳手：切换精确模式" : "Monkey wrench: toggle exact mode");
        translations.put("tooltip.gt6modern.hopper.magnifier", locale.equals(ZH_CN) ? "放大镜：查看设置" : "Magnifying glass: inspect settings");
        translations.put("tooltip.gt6modern.hopper.soft_hammer", locale.equals(ZH_CN) ? "软锤：重置设置" : "Soft hammer: reset settings");
        translations.put("tooltip.gt6modern.hopper.wrench", locale.equals(ZH_CN) ? "扳手：旋转或采收；采收时收集外壳" : "Wrench: rotate or harvest; collect the harvested shell");
        translations.put("message.gt6modern.hopper.queue_limit", locale.equals(ZH_CN)
            ? "最大堆叠数：%1$s" : "Max stack size: %1$s");
        translations.put("message.gt6modern.hopper.one_stack", locale.equals(ZH_CN)
            ? "每次输出至多一组" : "Emits up to one stack");
        translations.put("message.gt6modern.hopper.up_to_64", locale.equals(ZH_CN)
            ? "每次输出至多64个物品" : "Emits up to 64 items");
        translations.put("message.gt6modern.hopper.exact_batch", locale.equals(ZH_CN)
            ? "精确输出批量：%1$s" : "Exact output batch: %1$s");
        translations.put("message.gt6modern.hopper.divisible_batch", locale.equals(ZH_CN)
            ? "输出批量须可被%1$s整除" : "Divisible output batch: %1$s");
    }

    static void addMoldTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        String[][] messages = {
            {"select_shape", "Use a Chisel to select the casting shape.", "使用凿子选择铸型。"},
            {"produces", "Produces: %1$s", "产物：%1$s"},
            {"auto_on", "Crucible auto-input: on", "坩埚自动输入：开启"},
            {"auto_off", "Crucible auto-input: off", "坩埚自动输入：关闭"},
            {"redstone_on", "Crucible auto-input requires redstone.", "坩埚自动输入需要红石信号。"},
            {"redstone_off", "Crucible auto-input does not require redstone.", "坩埚自动输入无需红石信号。"},
            {"reset", "Crucible auto-input: off; redstone requirement disabled.", "坩埚自动输入：关闭；红石要求已取消。"},
            {"no_auto_direction", "No automatic input direction selected.", "尚未选择自动输入方向。"}
        };
        for (String[] message : messages) {
            translations.put("message.gt6modern.mold." + message[0], message[chinese ? 2 : 1]);
        }
        String[][] forms = {
            {"tool_head_builderwand", "Builder's Wand Cap", "建造魔杖端帽"},
            {"billet", "Billet", "坯料"},
            {"tool_head_raw_plow", "Raw Plow Head", "粗制犁头"},
            {"stick_long", "Long Rod", "长杆"},
            {"plate", "Plate", "板"},
            {"casing_small", "Small Casing", "小型外壳"},
            {"gear_gt", "Gear", "齿轮"},
            {"gear_gt_small", "Small Gear", "小齿轮"},
            {"ingot", "Ingot", "锭"},
            {"tool_head_raw_axe_double", "Raw Double Axe Head", "粗制双刃斧头"},
            {"tool_head_hammer", "Hammer Head", "锤头"},
            {"stick", "Rod", "杆"},
            {"tool_head_raw_chisel", "Raw Chisel Head", "粗制凿子头"},
            {"tool_head_file", "File Head", "锉刀头"},
            {"tool_head_raw_sword", "Raw Sword Blade", "粗制剑刃"},
            {"tool_head_raw_hoe", "Raw Hoe Head", "粗制锄头"},
            {"tool_head_raw_arrow", "Raw Arrow Head", "粗制箭头"},
            {"tool_head_raw_axe", "Raw Axe Head", "粗制斧头"},
            {"chunk_gt", "Chunk", "碎块"},
            {"ring", "Ring", "环"},
            {"plate_tiny", "Tiny Plate", "小型板"},
            {"bolt", "Bolt", "螺栓"},
            {"tool_head_raw_shovel", "Raw Shovel Head", "粗制锹头"},
            {"tool_head_raw_spade", "Raw Spade Head", "粗制铲头"},
            {"tool_head_raw_universal_spade", "Raw Universal Spade Head", "粗制万能铲头"},
            {"tool_head_screwdriver", "Screwdriver Tip", "螺丝刀头"},
            {"tool_head_raw_pickaxe", "Raw Pickaxe Head", "粗制镐头"},
            {"tool_head_raw_saw", "Raw Saw Blade", "粗制锯片"},
            {"tool_head_raw_sense", "Raw Scythe Blade", "粗制长柄镰刀刃"},
            {"nugget", "Nugget", "粒"},
            {"block_solid", "Solid Block", "固体块"}
        };
        for (String[] form : forms) {
            translations.put("form.gt6modern.mold." + form[0], form[chinese ? 2 : 1]);
        }
    }

// Bottle crate, key-locked safe, containers and cover tooltips; canned names.
    static void addContainerAndCoverTooltips(Map<String, String> translations, String locale) {
        translations.put("tooltip.gt6modern.bottle_crate.interact", locale.equals(ZH_CN)
            ? "无界面：点击格子存取整叠瓶子；扳手调整朝向" : "No GUI: click a cell to store or take a full bottle stack; wrench sets facing");
        translations.put("tooltip.gt6modern.key_locked_safe.key_controlled", locale.equals(ZH_CN)
            ? "钥匙控制" : "Key controlled");
        translations.put("tooltip.gt6modern.material_chest.pincers", locale.equals(ZH_CN)
            ? "用钳子取出物品" : "Use pincers to take out items");
        translations.put("tooltip.gt6modern.material_chest.wrench", locale.equals(ZH_CN)
            ? "用扳手调整水平朝向" : "Use a wrench to set horizontal facing");
        translations.put("tooltip.gt6modern.material_locker.interact", locale.equals(ZH_CN)
            ? "点击正面交换盔甲；用扳手调整六向朝向" : "Click the front to swap armor; use a wrench to set any of six facings");
        translations.put("message.gt6modern.cover.running_detector.when_true", locale.equals(ZH_CN)
            ? "条件为真时输出" : "Emits when condition is true");
        translations.put("message.gt6modern.cover.running_detector.when_false", locale.equals(ZH_CN)
            ? "条件为假时输出" : "Emits when condition is false");
        translations.put("message.gt6modern.cover.retriever.sample", locale.equals(ZH_CN)
            ? "过滤样本：%1$s" : "Filter sample: %1$s");
        translations.put("message.gt6modern.cover.retriever.empty", locale.equals(ZH_CN)
            ? "过滤样本为空：接受所有物品" : "Filter is empty: accepts all items");
        translations.put("message.gt6modern.cover.retriever.invalid", locale.equals(ZH_CN)
            ? "保存的样本无法读取；搬运已停止。用软锤清除样本。" : "Saved sample is unreadable; transfer stopped. Clear it with a soft hammer.");
        translations.put("message.gt6modern.cover.retriever.normal", locale.equals(ZH_CN)
            ? "正常过滤" : "Normal filter");
        translations.put("message.gt6modern.cover.retriever.inverted", locale.equals(ZH_CN)
            ? "反向过滤" : "Inverted filter");
        translations.put("tooltip.gt6modern.cover.retriever.no_nbt", locale.equals(ZH_CN)
            ? "不匹配附加 NBT 数据" : "Not NBT sensitive");
        translations.put("tooltip.gt6modern.cover.retriever.screwdriver", locale.equals(ZH_CN)
            ? "螺丝刀：切换正常/反向过滤" : "Screwdriver: toggle normal/inverted filtering");
        translations.put("tooltip.gt6modern.cover.retriever.soft_hammer", locale.equals(ZH_CN)
            ? "软锤：清除过滤样本" : "Soft hammer: clear the filter sample");
        translations.put("tooltip.gt6modern.cover.conveyor.interval", locale.equals(ZH_CN)
            ? "每 %1$s 游戏刻最多搬运一组物品" : "Transfers up to one stack every %1$s ticks");
        translations.put("tooltip.gt6modern.cover.conveyor.screwdriver", locale.equals(ZH_CN)
            ? "螺丝刀：切换搬运方向" : "Screwdriver: reverse transfer direction");
        translations.put("tooltip.gt6modern.cover.conveyor.controller", locale.equals(ZH_CN)
            ? "覆板控制器：停止或恢复搬运" : "Cover controller: stop or resume transfer");
        translations.put("tooltip.gt6modern.cover.conveyor.pipe_import", locale.equals(ZH_CN)
            ? "物品管道上的输送带始终向管道内输入" : "Conveyors on item pipes always import into the pipe");
        translations.put("message.gt6modern.cover.conveyor.outward", locale.equals(ZH_CN)
            ? "输送带：向外输出" : "Conveyor: exporting");
        translations.put("message.gt6modern.cover.conveyor.inward", locale.equals(ZH_CN)
            ? "输送带：向内输入" : "Conveyor: importing");
        translations.put("message.gt6modern.cover.conveyor.unsupported_host", locale.equals(ZH_CN)
            ? "当前宿主暂不支持输送带覆板" : "This host does not currently support Conveyor Covers");
        translations.put("tooltip.gt6modern.cover.vent.collection", locale.equals(ZH_CN)
            ? "每个工作周期最多收集 %s mB 环境气体" : "Collects up to %s mB of ambient gas per cycle");
        translations.put("tooltip.gt6modern.cover.vent.native_dimensions", locale.equals(ZH_CN)
            ? "当前支持主世界、下界和末地；需要已加载且无碰撞、无液体的相邻空间"
            : "Supports the Overworld, Nether and End; needs loaded, non-colliding, non-liquid adjacent space");
        translations.put("tooltip.gt6modern.cover.vent.controller", locale.equals(ZH_CN)
            ? "覆板控制器可暂停收集；使用撬棍拆除" : "Cover controllers can stop collection; remove with a crowbar");
        translations.put("message.gt6modern.cover.vent.unsupported_host", locale.equals(ZH_CN)
            ? "当前仅支持流体管道和普通单方块加工机器" : "Currently supports fluid pipes and ordinary single-block processing machines only");
        translations.put("tooltip.gt6modern.cover.drain.collection", locale.equals(ZH_CN)
            ? "收集雨水、原版水和熔岩源，以及受支持的地表水；受方向和环境条件限制"
            : "Collects rain, vanilla water and lava sources, and supported surface waters; direction and environment rules apply");
        translations.put("tooltip.gt6modern.cover.drain.source_environment", locale.equals(ZH_CN)
            ? "本阶段仅在没有额外模组时移除原版水/熔岩源；否则保留源方块"
            : "This stage removes vanilla water/lava sources only with no extra mods; otherwise the source stays intact");
        translations.put("tooltip.gt6modern.cover.drain.source_neighborhood", locale.equals(ZH_CN)
            ? "源移除仅支持已加载白名单邻域；未知方块、额外管道或变块流体交互将拒收；上方单浮萍还要求整个事件范围已加载且没有注册监听器"
            : "Source removal requires loaded, allowlisted surroundings; unknown blocks, other pipes or block-changing fluid interactions refuse collection. One lily above also requires its whole event area loaded with no registered listeners");
        translations.put("tooltip.gt6modern.cover.drain.entities", locale.equals(ZH_CN)
            ? "顶部覆板可收集原版鱿鱼、史莱姆和岩浆怪的流体"
            : "Top-mounted covers collect fluids from vanilla squid, slimes and magma cubes");
        translations.put("tooltip.gt6modern.cover.drain.hosts", locale.equals(ZH_CN)
            ? "当前仅支持青铜流体管道和目录流体管道"
            : "Currently supports Bronze and catalog fluid pipes only");
        translations.put("tooltip.gt6modern.cover.drain.controller", locale.equals(ZH_CN)
            ? "覆板控制器可暂停收集；使用撬棍拆除"
            : "Cover controllers can stop collection; remove with a crowbar");
        translations.put("message.gt6modern.cover.drain.unsupported_host", locale.equals(ZH_CN)
            ? "当前仅支持青铜流体管道和目录流体管道"
            : "Currently supports Bronze and catalog fluid pipes only");
        translations.put("tooltip.gt6modern.cover.pressure_valve.full_only", locale.equals(ZH_CN)
            ? "仅在单储罐流体管道装满时释放流体" : "Releases fluid only when the single-tank fluid pipe is full");
        translations.put("tooltip.gt6modern.cover.pressure_valve.tank_priority", locale.equals(ZH_CN)
            ? "优先向前方储罐输出；储罐拒收时不会改为排气，液体必须有储罐接收"
            : "The tank in front takes priority; refusal never falls back to exhaust. Liquids require a tank");
        translations.put("tooltip.gt6modern.cover.pressure_valve.gas_exhaust", locale.equals(ZH_CN)
            ? "仅当前方已加载、无储罐且无碰撞阻挡时排出气体；高温或低温排气可能伤害附近生物"
            : "Exhausts gas only into loaded space without a tank or collision; hot or cold exhaust may harm nearby living entities");
        translations.put("tooltip.gt6modern.cover.pressure_valve.controller", locale.equals(ZH_CN)
            ? "覆板控制器可暂停释放；使用撬棍拆除" : "Cover controllers can stop release; remove with a crowbar");
        translations.put("message.gt6modern.cover.pressure_valve.unsupported_host", locale.equals(ZH_CN)
            ? "需要单储罐流体管道，且安装面不能紧邻另一条流体管道"
            : "Requires a single-tank fluid pipe with no adjacent fluid pipe on the attachment side");
        translations.put("tooltip.gt6modern.cover.pump.throughput", locale.equals(ZH_CN)
            ? "每 20 游戏刻最多搬运 %1$s 升流体" : "Transfers up to %1$s L of fluid every 20 ticks");
        translations.put("tooltip.gt6modern.cover.pump.no_world_fluid", locale.equals(ZH_CN)
            ? "只搬运容器中的流体；不会抽取世界流体" : "Transfers stored fluid only; does not pump world fluids");
        translations.put("tooltip.gt6modern.cover.pump.screwdriver", locale.equals(ZH_CN)
            ? "螺丝刀：切换搬运方向" : "Screwdriver: reverse transfer direction");
        translations.put("tooltip.gt6modern.cover.pump.controller", locale.equals(ZH_CN)
            ? "覆板控制器：停止或恢复搬运" : "Cover controller: stop or resume transfer");
        translations.put("tooltip.gt6modern.cover.pump.pipe_import", locale.equals(ZH_CN)
            ? "流体管道上的泵始终向管道内输入" : "Pumps on fluid pipes always import into the pipe");
        translations.put("message.gt6modern.cover.pump.outward", locale.equals(ZH_CN)
            ? "泵：向外输出" : "Pump: exporting");
        translations.put("message.gt6modern.cover.pump.inward", locale.equals(ZH_CN)
            ? "泵：向内输入" : "Pump: importing");
        translations.put("message.gt6modern.cover.pump.unsupported_host", locale.equals(ZH_CN)
            ? "当前宿主暂不支持泵覆板" : "This host does not currently support Pump Covers");
        translations.put("message.gt6modern.cover.robot_arm.unsupported_host", locale.equals(ZH_CN)
            ? "当前宿主暂不支持机械臂覆板" : "This host does not currently support Robot Arm Covers");
        translations.put("message.gt6modern.cover.robot_arm.outward", locale.equals(ZH_CN)
            ? "机械臂：向外输出" : "Robot Arm: exporting");
        translations.put("message.gt6modern.cover.robot_arm.inward", locale.equals(ZH_CN)
            ? "机械臂：向内输入" : "Robot Arm: importing");
        translations.put("message.gt6modern.cover.robot_arm.source_slot", locale.equals(ZH_CN)
            ? "从槽位 %1$s 取出" : "Takes from slot: %1$s");
        translations.put("message.gt6modern.cover.robot_arm.target_slot", locale.equals(ZH_CN)
            ? "放入槽位 %1$s" : "Puts into slot: %1$s");
        FoodCannedNameTranslations.addTo(translations, locale);
    }

// Loot bag, dungeon chest, arrow, entity and dungeon key names.
    static void addLootAndArrowTooltips(Map<String, String> translations, String locale) {
        translations.put("block.gt6modern.basalt_bricks", locale.equals(ZH_CN) ? "玄武岩砖" : "Basalt Bricks");
        // P12-G08 S3 (GAP-8): the loot bag use-behavior tooltip (legacy
        // Behavior_Drop_Loot "Rightclick this on a Block to loot").
        translations.put("item.gt6modern.loot_bag.tooltip", locale.equals(ZH_CN)
            ? "对着方块右键点击以取出战利品" : "Rightclick this on a Block to loot");
        // P12-G08 S4 (GAP-7): the dungeon loot chest replacing vanilla
        // structure chests (legacy ChestGenHooksChestReplacer).
        translations.put("block.gt6modern.dungeon_chest", locale.equals(ZH_CN)
            ? "地牢战利品箱" : "Dungeon Loot Chest");
        // P12-G08 S6 (GAP-3): the GT arrow family (legacy Behavior_Arrow).
        translations.put("item.gt6modern.wooden_arrow", locale.equals(ZH_CN)
            ? "木质箭" : "Wooden Arrow");
        translations.put("item.gt6modern.plastic_arrow", locale.equals(ZH_CN)
            ? "塑料箭" : "Plastic Arrow");
        translations.put("item.gt6modern.potion_arrow", locale.equals(ZH_CN)
            ? "药水箭" : "Potion Arrow");
        // P12-G08 S6 (GAP-4): the prefix falling block (legacy
        // PrefixBlockFallingEntity).
        translations.put("entity.gt6modern.material_arrow", locale.equals(ZH_CN)
            ? "材料箭" : "Material Arrow");
        translations.put("entity.gt6modern.potion_arrow", locale.equals(ZH_CN)
            ? "药水箭" : "Potion Arrow");
        translations.put("entity.gt6modern.falling_prefix_block", locale.equals(ZH_CN)
            ? "前缀方块掉落实体" : "Prefix Block");
        // P12-G08 S7 (GAP-9/11): the DungeonGT skeleton lane — the key-locked
        // safe and the KEYS_CHEAP key family (legacy MTE 3010 + Behavior_Key).
        translations.put("block.gt6modern.dungeon_safe", locale.equals(ZH_CN)
            ? "上锁地牢保险箱" : "Key-Locked Safe");
        translations.put("item.gt6modern.dungeon_key_brass", locale.equals(ZH_CN)
            ? "黄铜钥匙" : "Brass Key");
        translations.put("item.gt6modern.dungeon_key_bronze", locale.equals(ZH_CN)
            ? "青铜钥匙" : "Bronze Key");
        translations.put("item.gt6modern.dungeon_key_iron", locale.equals(ZH_CN)
            ? "铁钥匙" : "Iron Key");
        translations.put("item.gt6modern.dungeon_key_lead", locale.equals(ZH_CN)
            ? "铅钥匙" : "Lead Key");
        translations.put("item.gt6modern.dungeon_key_tin", locale.equals(ZH_CN)
            ? "锡钥匙" : "Tin Key");
    }
}

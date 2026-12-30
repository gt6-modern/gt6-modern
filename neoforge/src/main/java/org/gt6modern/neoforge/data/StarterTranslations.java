// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.neoforge.data.generated.GeneratedBulkMaterialPresentation;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpecies;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;

/** Deterministic starter translation catalogs derived from domain registrations. */
public final class StarterTranslations {
    public static final String EN_US = "en_us";
    public static final String ZH_CN = "zh_cn";

    private StarterTranslations() {
    }

    public static Map<String, String> catalog(String locale) {
        Map<String, String> translations = new TreeMap<>();
        addBootstrapTranslations(translations, locale);
        translations.put("tooltip.gt6modern.foam_spray.uses", locale.equals(ZH_CN) ? "剩余使用次数：%s" : "Remaining uses: %s");
        translations.put("tooltip.gt6modern.foam_spray.single", locale.equals(ZH_CN) ? "请单个使用喷罐" : "Use one spray can at a time");
        translations.put("tooltip.gt6modern.foam.wet", locale.equals(ZH_CN) ? "湿润建筑泡沫" : "Wet construction foam");
        translations.put("tooltip.gt6modern.foam.dry", locale.equals(ZH_CN) ? "硬化建筑泡沫" : "Hardened construction foam");
        translations.put("tooltip.gt6modern.foam.owned", locale.equals(ZH_CN) ? "硬化后仅所有者可操作" : "Only the owner may interact once hardened");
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
        addBuilderWandTranslations(translations, locale);
        addProspectorTranslations(translations, locale);
        addBumbleTranslations(translations, locale);
        addBumbleSpeciesTranslations(translations, locale);
        addFluidContainerTranslations(translations, locale);
        addFluidPipelineSegmentTranslations(translations, locale);
        addMassStorageToolTranslations(translations, locale);
        translations.put("tooltip.gt6modern.ender_garbage_bin.recovery", locale.equals(ZH_CN)
            ? "投入的物品与流体可通过本存档共享的末影垃圾场回收" : "Items and fluids can be recovered through this save's Ender Garbage Dump");
        translations.put("tooltip.gt6modern.ender_garbage_bin.redstone", locale.equals(ZH_CN)
            ? "红石信号暂停物品处理并阻止流体输入" : "Redstone pauses item processing and blocks fluid input");
        translations.put("tooltip.gt6modern.ender_garbage_bin.limits", locale.equals(ZH_CN)
            ? "黑名单物品与超出池容量的部分会被销毁" : "Blacklisted items and amounts beyond the pool limits are lost");
        addFilterTranslations(translations, locale);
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
        addMoldTranslations(translations, locale);
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            translations.put(
                translationKey(registration),
                displayName(registration, locale)
            );
        }
        addDeepslateOreTranslations(translations, locale);
        addBedrockOreFloorTranslations(translations, locale);
        addStoneLayerTranslations(translations, locale);
        addDecorBlockTranslations(translations, locale);
        addBedrockIndicatorFlowerTranslations(translations, locale);
        addColoredClayPitTranslations(translations, locale);
        addCompleteCatalogTranslations(translations, locale);
        addMachineVariantTranslations(translations, locale);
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
        return Collections.unmodifiableMap(translations);
    }

    private static void addFilterTranslations(Map<String, String> translations, String locale) {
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

    private static void addMassStorageToolTranslations(Map<String, String> translations, String locale) {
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

    private static void addBuilderWandTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        translations.put("message.gt6modern.builder_wand.tooltip", chinese
            ? "建造魔杖：对着方块点击即可用背包中的同种方块修补多方块结构"
            : "Builder's Wand: right-click a block to repair multiblock structures from matching blocks in your inventory");
    }

    private static void addFluidPipelineSegmentTranslations(Map<String, String> translations, String locale) {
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

    private static void addFluidContainerTranslations(Map<String, String> translations, String locale) {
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


    private static void addProspectorTranslations(Map<String, String> translations, String locale) {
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


    private static void addBumbleTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        String[][] items = {
            {"bumble_drone", "Bumblebee Drone", "雄蜂"},
            {"bumble_princess", "Bumblebee Princess", "处女王"},
            {"bumble_queen", "Bumblebee Queen", "蜂后"},
            {"bumble_dead", "Dead Bumblebee", "死蜂"},
            {"bumble_hive", "Wild Bumblehive", "野生大黄蜂巢"},
            {"bumbliary", "Bumbliary", "蜂房机"},
            {"bumbliary_advanced", "Advanced Bumbliary", "高级蜂房机"},
            {"bumblelyzer", "Bumblelyzer (LV)", "蜂分析仪（低压）"},
            {"bumblelyzer_tier_2", "Bumblelyzer (MV)", "蜂分析仪（中压）"},
            {"bumblelyzer_tier_3", "Bumblelyzer (HV)", "蜂分析仪（高压）"},
            {"bumblelyzer_tier_4", "Bumblelyzer (EV)", "蜂分析仪（超强压）"},
            {"bumblelyzer_tier_5", "Bumblelyzer (IV)", "蜂分析仪（极端压）"}
        };
        for (String[] entry : items) {
            String key = entry[0].startsWith("bumble_hive") || entry[0].startsWith("bumbliary")
                || entry[0].startsWith("bumblelyzer")
                ? "block.gt6modern." + entry[0]
                : "item.gt6modern." + entry[0];
            translations.put(key, chinese ? entry[2] : entry[1]);
        }
        String[][] combs = {
            {"honey", "Honey Comb", "蜜巢脾"},
            {"water", "Water Comb", "水巢脾"},
            {"magic", "Magic Comb", "魔法巢脾"},
            {"nether", "Nether Comb", "下界巢脾"},
            {"end", "End Comb", "末地巢脾"},
            {"rock", "Rock Comb", "岩石巢脾"},
            {"jungle", "Jungle Comb", "丛林巢脾"},
            {"frozen", "Frozen Comb", "冰霜巢脾"},
            {"shroom", "Shroom Comb", "蘑菇巢脾"},
            {"sandy", "Sandy Comb", "沙漠巢脾"},
            {"clay", "Clay Comb", "粘土巢脾"},
            {"sticky", "Sticky Comb", "粘性巢脾"},
            {"royal", "Royal Comb", "皇室巢脾"},
            {"soul", "Soul Comb", "灵魂巢脾"},
            {"amnesic", "Amnesic Comb", "遗忘巢脾"},
            {"military", "Military Comb", "军事巢脾"},
            {"pyro", "Pyro Comb", "炽焱巢脾"},
            {"cryo", "Cryo Comb", "冰晶巢脾"},
            {"aero", "Aero Comb", "风驰巢脾"},
            {"tera", "Tera Comb", "大地巢脾"}
        };
        for (String[] comb : combs) {
            translations.put("item.gt6modern.comb_" + comb[0],
                chinese ? comb[2] : comb[1]);
        }
        // Legacy DamageSourceBumble L33 ("bumble") reports "<player> was allergic to
        // Bumblebees" (pinned 3703e403 L39); BumbleDamage#getLocalizedDeathMessage passes
        // the victim name as %1$s.
        translations.put("death.attack.gt6modern.chemical_pipe", chinese
            ? "%1$s 遭遇了化学事故" : "%1$s had a chemical accident");
        translations.put("death.attack.gt6modern.bumble", chinese
            ? "%1$s 对熊蜂过敏" : "%1$s was allergic to Bumblebees");
    }

    /**
     * P12-#321: emits the 640 per-species bumblebee name keys
     * ({@code item.gt6modern.bumble.<species>_<caste>[_scanned]}) that
     * {@code BumbleBeeItem.translationKey} resolves at runtime. The keys are built through
     * that same helper so display and datagen cannot drift, and generating them here
     * instead of hand-writing the lang JSON is what keeps {@code runData} from dropping
     * them again.
     *
     * <p>English is {@code species.name()} plus the pinned legacy suffix; Simplified
     * Chinese is the reviewed species name plus the matching reviewed suffix. Both
     * compositions reproduce the P12-H05 baseline catalog ({@code a8ed51b55}) verbatim for
     * all 640 keys. Fail-closed on a species without a reviewed zh_cn name.
     */
    private static void addBumbleSpeciesTranslations(
        Map<String, String> translations, String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        for (BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            for (int variant = 0; variant < BUMBLE_VARIANT_CASTES.length; variant++) {
                String key = BumbleBeeItem.translationKey(species.id(),
                    BUMBLE_VARIANT_CASTES[variant], variant >= BUMBLE_SCANNED_FIRST_VARIANT);
                String name = chinese ? chineseBumbleSpeciesName(species) : species.name();
                String suffix = chinese
                    ? BUMBLE_ZH_SUFFIXES[variant] : BUMBLE_EN_SUFFIXES[variant];
                translations.put(key, name + suffix);
            }
        }
    }

    /**
     * Shipped variants per species in pinned legacy {@code MultiItemBumbles.make} order:
     * meta offsets {@code {0,1,2,4}} are the four plain castes and {@code {5,6,7,9}} their
     * scanned counterparts (legacy {@code 3703e403} L582-L597).
     */
    private static final int[] BUMBLE_VARIANT_CASTES = {
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD,
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD
    };

    /** Index of the first scanned variant in {@link #BUMBLE_VARIANT_CASTES}. */
    private static final int BUMBLE_SCANNED_FIRST_VARIANT = 4;

    /**
     * English name suffixes in {@link #BUMBLE_VARIANT_CASTES} order, verbatim from the
     * pinned legacy append chain {@code MultiItemBumbles.make} L590-L597
     * ({@code aName + " Drone"} through {@code aName + " (Dead & Scanned)"}).
     */
    private static final String[] BUMBLE_EN_SUFFIXES = {
        " Drone", " Princess", " Queen", " (Dead)",
        " Drone (Scanned)", " Princess (Scanned)", " Queen (Scanned)", " (Dead & Scanned)"
    };

    /**
     * zh_cn suffixes in {@link #BUMBLE_VARIANT_CASTES} order, verbatim from the P12-H05
     * baseline catalog ({@code a8ed51b55}).
     */
    private static final String[] BUMBLE_ZH_SUFFIXES = {
        "雄蜂", "公主蜂", "蜂后", "（死亡）",
        "雄蜂（已扫描）", "公主蜂（已扫描）", "蜂后（已扫描）", "（死亡且已扫描）"
    };

    /**
     * Reviewed zh_cn species names keyed by legacy species id, verbatim from the P12-H05
     * baseline catalog ({@code a8ed51b55}). Each entry is the common prefix shared by that
     * species' eight baseline values, so {@code name + BUMBLE_ZH_SUFFIXES[variant]}
     * reproduces all 640 baseline strings byte-for-byte.
     */
    private static final Map<Integer, String> ZH_CN_BUMBLE_SPECIES_NAMES = Map.<Integer, String>ofEntries(
        Map.entry(0, "野生熊蜂"), // wild_bumblebee
        Map.entry(10, "圈养熊蜂"), // captive_bumblebee
        Map.entry(20, "普通熊蜂"), // common_bumblebee
        Map.entry(30, "培育熊蜂"), // cultivated_bumblebee
        Map.entry(100, "冲浪熊蜂"), // surfing_bumblebee
        Map.entry(110, "游泳熊蜂"), // swimming_bumblebee
        Map.entry(120, "潜水熊蜂"), // diving_bumblebee
        Map.entry(130, "深海熊蜂"), // subnautic_bumblebee
        Map.entry(200, "学徒熊蜂"), // apprentice_bumblebee
        Map.entry(210, "魔术师熊蜂"), // magician_bumblebee
        Map.entry(220, "巫师熊蜂"), // wizard_bumblebee
        Map.entry(230, "邓布熊蜂"), // dumblebee
        Map.entry(300, "下界熊蜂"), // nether_bumblebee
        Map.entry(310, "地狱熊蜂"), // hellish_bumblebee
        Map.entry(320, "小恶魔熊蜂"), // impish_bumblebee
        Map.entry(330, "恶魔熊蜂"), // demonic_bumblebee
        Map.entry(400, "末地熊蜂"), // end_bumblebee
        Map.entry(410, "虚空熊蜂"), // void_bumblebee
        Map.entry(420, "异化熊蜂"), // alienated_bumblebee
        Map.entry(430, "虚无熊蜂"), // nihilistic_bumblebee
        Map.entry(500, "石化熊蜂"), // stoned_bumblebee
        Map.entry(510, "摇滚熊蜂"), // rocking_bumblebee
        Map.entry(520, "硬摇滚熊蜂"), // hard_rock_bumblebee
        Map.entry(530, "猫王蜂"), // bumbelvis
        Map.entry(600, "丛林熊蜂"), // jungle_bumblebee
        Map.entry(610, "丛林熊蜂（T2）"), // jungle_bumblebee_t2
        Map.entry(620, "丛林熊蜂（T3）"), // jungle_bumblebee_t3
        Map.entry(630, "泰山蜂"), // bumblezan
        Map.entry(700, "霜冻熊蜂"), // frosty_bumblebee
        Map.entry(710, "北极熊蜂"), // north_pole_bumblebee
        Map.entry(720, "精灵蜂"), // bumble_elf
        Map.entry(730, "圣诞蜂"), // bumble_claus
        Map.entry(800, "蘑菇蜂"), // bumbleshroom
        Map.entry(810, "蟾蜍蜂"), // bumble_toad
        Map.entry(820, "马里奥蜂"), // bumble_bro
        Map.entry(830, "桃子蜂"), // bumble_peach
        Map.entry(900, "沙地熊蜂"), // sandy_bumblebee
        Map.entry(910, "沙地熊蜂（T2）"), // sandy_bumblebee_t2
        Map.entry(920, "沙地熊蜂（T3）"), // sandy_bumblebee_t3
        Map.entry(930, "邦博蜂"), // bumbobee
        Map.entry(10000, "创造熊蜂"), // creative_bumblebee
        Map.entry(10010, "建筑师蜂"), // builder_bumblebee
        Map.entry(10020, "石匠蜂"), // masonic_bumblebee
        Map.entry(10030, "光明会蜂"), // illuminumblebee
        Map.entry(10100, "工业熊蜂"), // industrial_bumblebee
        Map.entry(10110, "监工蜂"), // overseer_bumblebee
        Map.entry(10120, "大亨蜂"), // bumble_tycoon
        Map.entry(10130, "垄断蜂"), // monopolistic_bumblebee
        Map.entry(10200, "骑士蜂"), // bumbleknight
        Map.entry(10210, "殖民蜂"), // colonial_bumblebee
        Map.entry(10220, "皇室熊蜂"), // royal_bumblebee
        Map.entry(10230, "君主蜂"), // bumblemonarch
        Map.entry(10300, "哥特蜂"), // bumblegoth
        Map.entry(10310, "神秘学蜂"), // occult_bumblebee
        Map.entry(10320, "反基督蜂"), // antichristumblebee
        Map.entry(10330, "撒旦熊蜂"), // satanic_bumblebee
        Map.entry(10400, "健忘熊蜂"), // forgetful_bumblebee
        Map.entry(10410, "失忆熊蜂"), // amnesic_bumblebee
        Map.entry(10420, "阿尔茨海默蜂"), // bumbleheimers
        Map.entry(10430, "黑衣蜂"), // bumble_in_black
        Map.entry(10500, "列兵蜂"), // private_bumble
        Map.entry(10510, "中尉蜂"), // lt_bumbleson
        Map.entry(10520, "上校蜂"), // colonel_bumble_o_beeill
        Map.entry(10530, "将军蜂"), // general_bumblemond
        Map.entry(20000, "炽焰熊蜂"), // blazing_bumblebee
        Map.entry(20010, "燃烧熊蜂"), // flaming_bumblebee
        Map.entry(20020, "特兰陀蜂"), // bumbletrantor
        Map.entry(20030, "烈焰兵蜂"), // pyro_bumble
        Map.entry(20100, "暴雪熊蜂"), // blizzful_bumblebee
        Map.entry(20110, "冰冻熊蜂"), // freezing_bumblebee
        Map.entry(20120, "弗里兹先生蜂"), // mr_bumblefreeze
        Map.entry(20130, "冰霜兵蜂"), // cryo_bumble
        Map.entry(20200, "闪电熊蜂"), // blitzing_bumblebee
        Map.entry(20210, "风暴熊蜂"), // storming_bumblebee
        Map.entry(20220, "安昂蜂"), // bumbleaang
        Map.entry(20230, "气流兵蜂"), // aero_bumble
        Map.entry(20300, "玄武熊蜂"), // basalzed_bumblebee
        Map.entry(20310, "地震熊蜂"), // quakeing_bumblebee
        Map.entry(20320, "大地蜂"), // earth_bound_bumblebee
        Map.entry(20330, "大地兵蜂") // tera_bumble
    );

    private static String chineseBumbleSpeciesName(BumbleSpecies species) {
        String chinese = ZH_CN_BUMBLE_SPECIES_NAMES.get(species.id());
        if (chinese == null) {
            throw new IllegalStateException(
                "Missing zh_cn bumblebee species name review entry: " + species.id()
                    + " (" + species.path() + ")"
            );
        }
        return chinese;
    }

    private static void addMoldTranslations(Map<String, String> translations, String locale) {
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

    private static void addBedrockOreFloorTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "bedrock_ore", "Bedrock Ore", "基岩矿");
        put(
            translations,
            chinese,
            "bedrock_small_ore",
            "Small Bedrock Ore",
            "小型基岩矿"
        );
    }

    /**
     * T127G task 4 deepslate lang-key completion: every registered host-aware ore
     * block family gets a deepslate block name derived from the same reviewed
     * material/form terminology as the stone variant (previously only the four
     * T103 metals had hand-written bootstrap entries).
     */
    private static void addDeepslateOreTranslations(Map<String, String> translations, String locale) {
        for (org.gt6modern.neoforge.registration.StarterOreBlockFamilies.Family family
                : org.gt6modern.neoforge.registration.StarterOreBlockFamilies.entries()) {
            String path = family.material().id().value().path();
            translations.put(
                "block.gt6modern." + family.deepslateId().getPath(),
                locale.equals(ZH_CN)
                    ? "深层" + simplifiedChineseMaterialName(path) + "矿石"
                    : "Deepslate " + englishMaterialName(path) + " Ore"
            );
            // T127G task 6 (D092): the legacy oreSmall prefix names both
            // host-aware small-ore blocks.
            if (family.hasSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.smallStoneId().getPath(),
                    locale.equals(ZH_CN)
                        ? "小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Small " + englishMaterialName(path) + " Ore"
                );
                translations.put(
                    "block.gt6modern." + family.smallDeepslateId().getPath(),
                    locale.equals(ZH_CN)
                        ? "深层小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Deepslate Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasNetherrackSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.netherrackSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "下界岩小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Netherrack Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasSedimentOre()) {
                translations.put("block.gt6modern." + family.gravelOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "砂砾" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Gravel " + englishMaterialName(path) + " Ore");
                translations.put("block.gt6modern." + family.sandOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "沙子" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Sand " + englishMaterialName(path) + " Ore");
            }
            if (family.hasGravelSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.gravelSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "砂砾小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Gravel Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasSandSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.sandSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "沙子小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Sand Small " + englishMaterialName(path) + " Ore"
                );
            }
            // T127G-W-I2 (D100): normal netherrack-hosted ore names.
            if (family.hasNetherrackOre()) {
                translations.put(
                    "block.gt6modern." + family.netherrackOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "下界岩" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Netherrack " + englishMaterialName(path) + " Ore"
                );
            }
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // endstone carrier lanes (legacy oreEndstone / oreSmallEndstone
            // host names).
            if (family.hasEndStoneSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.endStoneSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "末地石小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Small " + englishMaterialName(path) + " Ore (End Stone)"
                );
            }
            if (family.hasEndStoneOre()) {
                translations.put(
                    "block.gt6modern." + family.endStoneOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "末地石" + simplifiedChineseMaterialName(path) + "矿石"
                        : englishMaterialName(path) + " Ore (End Stone)"
                );
            }
        }
    }

    /**
     * T127G task 7 (D093): the Overworld stone-layer block family. English
     * names follow the legacy T120 oreDictionaryNames (GraniteRed/Black carry
     * the legacy {@code setLocal("Red Granite"/"Black Granite")} aliases);
     * deepslate hosts use the same 深层 prefix as the ore family.
     */
    /**
     * T127G task 10 (D097): the decoration block names (legacy LH.add
     * strings of BlocksGT.Sands/BlockDiggable/prismarine/tree saplings;
     * the water fluids use the T127C fluid names).
     */
    private static void addDecorBlockTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        // Prismarine pair.
        put(translations, chinese, "prismarine_dark", "Dark Prismarine", "暗海晶石");
        put(translations, chinese, "prismarine_light", "Light Prismarine", "亮海晶石");
        // The three GT sand variants (BlockSands.java L34-L36).
        put(translations, chinese, "sand_magnetite", "Black Sand", "黑沙");
        put(translations, chinese, "sand_basaltic_mineral", "Basaltic Black Sand", "玄武岩黑沙");
        put(translations, chinese, "sand_granitic_mineral", "Granitic Black Sand", "花岗岩黑沙");
        // Peat (BlockDiggable.java L38 "Turf").
        put(translations, chinese, "peat", "Turf", "泥炭");
        // Red Clay (BlockDiggable.java L39 "Red Clay"; W-I3a, D101 — the
        // zh name is a verbatim translation pending the T127H review).
        put(translations, chinese, "red_clay", "Red Clay", "红粘土");
        // Ground logs.
        put(translations, chinese, "log_dry", "Dry Log", "干燥的原木");
        put(translations, chinese, "log_rotten", "Rotten Log", "腐朽的原木");
        put(translations, chinese, "log_mossy", "Mossy Log", "长苔的原木");
        put(translations, chinese, "log_frozen", "Frozen Log", "冰冻的原木");
        // Tree logs and leaves.
        put(translations, chinese, "rubber_log", "Rubber Log", "橡胶木原木");
        put(translations, chinese, "rubber_leaves", "Rubber Leaves", "橡胶树叶");
        put(translations, chinese, "rubber_sapling", "Rubber Sapling", "橡胶树苗");
        put(translations, chinese, "maple_log", "Maple Log", "枫木原木");
        put(translations, chinese, "maple_leaves", "Maple Leaves", "枫树叶");
        put(translations, chinese, "maple_sapling", "Maple Sapling", "枫树苗");
        put(translations, chinese, "willow_log", "Willow Log", "柳木原木");
        put(translations, chinese, "willow_leaves", "Willow Leaves", "柳树叶");
        put(translations, chinese, "willow_sapling", "Willow Sapling", "柳树苗");
        put(translations, chinese, "bluemahoe_log", "Blue Mahoe Log", "蓝槿原木");
        put(translations, chinese, "bluemahoe_leaves", "Blue Mahoe Leaves", "蓝槿树叶");
        put(translations, chinese, "bluemahoe_sapling", "Blue Mahoe Sapling", "蓝槿树苗");
        put(translations, chinese, "hazel_log", "Hazel Log", "榛木原木");
        put(translations, chinese, "hazel_leaves", "Hazel Leaves", "榛树叶");
        put(translations, chinese, "hazel_sapling", "Hazel Sapling", "榛树苗");
        put(translations, chinese, "cinnamon_log", "Cinnamon Log", "桂皮原木");
        put(translations, chinese, "cinnamon_leaves", "Cinnamon Leaves", "桂皮树叶");
        put(translations, chinese, "cinnamon_sapling", "Cinnamon Sapling", "桂皮树苗");
        put(translations, chinese, "coconut_log", "Coconut Log", "椰木原木");
        put(translations, chinese, "coconut_leaves", "Coconut Leaves", "椰树叶");
        put(translations, chinese, "coconut_sapling", "Coconut Sapling", "椰树苗");
        put(translations, chinese, "rainbowood_log", "Rainbowood Log", "虹木原木");
        put(translations, chinese, "rainbowood_leaves", "Rainbowood Leaves", "虹木树叶");
        put(translations, chinese, "rainbowood_sapling", "Rainbowood Sapling", "虹木树苗");
        put(translations, chinese, "bluespruce_log", "Blue Spruce Log", "蓝云杉原木");
        put(translations, chinese, "bluespruce_leaves", "Blue Spruce Leaves", "蓝云杉树叶");
        put(translations, chinese, "bluespruce_sapling", "Blue Spruce Sapling", "蓝云杉树苗");
        put(translations, chinese, "rubber_beam", "Rubber Beam", "橡胶木梁");
        translations.put("machine.gt6modern.tree_product.32736", chinese ? "采胶袋" : "Sap Bag");
        translations.put("machine.gt6modern.tree_product.32760", chinese ? "虹木树液孔" : "Rainbowood Sap Hole");
        translations.put("machine.gt6modern.tree_product.32761", chinese ? "枫树树液孔" : "Maple Sap Hole");
        translations.put("machine.gt6modern.tree_product.32762", chinese ? "橡胶树脂孔" : "Rubber Resin Hole");
        put(translations, chinese, "maple_beam", "Maple Beam", "枫木梁");
        put(translations, chinese, "willow_beam", "Willow Beam", "柳木梁");
        put(translations, chinese, "bluemahoe_beam", "Blue Mahoe Beam", "蓝槿木梁");
        put(translations, chinese, "hazel_beam", "Hazel Beam", "榛木梁");
        put(translations, chinese, "cinnamon_beam", "Cinnamon Beam", "桂皮木梁");
        put(translations, chinese, "coconut_beam", "Coconut Beam", "椰木梁");
        put(translations, chinese, "rainbowood_beam", "Rainbowood Beam", "虹木梁");
        put(translations, chinese, "bluespruce_beam", "Blue Spruce Beam", "蓝云杉木梁");
        // Plants.
        put(translations, chinese, "sticks", "Sticks", "树枝");
        put(translations, chinese, "glowtus", "Glowtus", "发光莲花");
        String[] lilyEnglish = {"Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan", "Light Gray", "Gray", "Pink", "Lime", "Yellow", "Light Blue", "Magenta", "Orange", "White"};
        String[] lilyChinese = {"黑色", "红色", "绿色", "棕色", "蓝色", "紫色", "青色", "淡灰色", "灰色", "粉色", "黄绿色", "黄色", "淡蓝色", "品红色", "橙色", "白色"};
        for (int color = 0; color < 16; color++) translations.put("block.gt6modern.glowtus.variant." + color,
            chinese ? lilyChinese[color] + "发光莲花" : lilyEnglish[color] + " Glowtus");
        put(translations, chinese, "fluid_spring_indicator_grass", "Fluid Spring Indicator Grass", "流体泉指示草");
        put(translations, chinese, "bush", "Bush", "灌木丛");
    }

    private static void put(
        Map<String, String> translations, boolean chinese,
        String path, String english, String chineseName
    ) {
        translations.put(
            "block.gt6modern." + path,
            chinese ? chineseName : english
        );
    }

    /** Legacy BlockFlowersA/B display names, keyed by stable modern blocks. */
    private static void addBedrockIndicatorFlowerTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "bedrock_indicator_altered_andesite_buckwheat",
            "Altered Andesite Buckwheat", "蚀变安山岩荞麦");
        put(translations, chinese, "bedrock_indicator_crosby_buckwheat",
            "Crosby Buckwheat", "克罗斯比荞麦");
        put(translations, chinese, "bedrock_indicator_alpine_catchfly",
            "Alpine Catchfly", "高山蝇子草");
        put(translations, chinese, "bedrock_indicator_viola_calaminaria",
            "Viola Calaminaria", "锌堇菜");
        put(translations, chinese, "bedrock_indicator_thlaspi_lereschianum",
            "Thlaspi Lereschianum", "莱雷希亚菥蓂");
        put(translations, chinese, "bedrock_indicator_tufted_evening_primrose",
            "Tufted Evening Primrose", "丛生月见草");
        put(translations, chinese, "bedrock_indicator_narcissus_sheldonia",
            "Narcissus Sheldonia", "雪多尼亚水仙");
        put(translations, chinese, "bedrock_indicator_orechid",
            "Orechid", "矿兰");
        put(translations, chinese, "bedrock_indicator_vindicator_flower",
            "Vindicator Flower", "稀土指示花");
        put(translations, chinese, "bedrock_indicator_artemisia_tridentata",
            "Artemisia Tridentata", "三齿蒿");
        put(translations, chinese, "bedrock_indicator_atriplex_canescens",
            "Atriplex Canescens", "灰白滨藜");
        put(translations, chinese, "bedrock_indicator_desert_trumpet",
            "Desert Trumpet", "沙漠号角花");
        put(translations, chinese, "bedrock_indicator_becium_homblei",
            "Becium Homblei", "霍姆布莱贝西姆草");
        put(translations, chinese, "bedrock_indicator_princes_plume",
            "Prince's Plume", "王子羽花");
        put(translations, chinese, "bedrock_indicator_thompsons_locoweed",
            "Thompsons Locoweed", "汤普森疯草");
        put(translations, chinese, "bedrock_indicator_pandanus_candelabrum",
            "Pandanus Candelabrum", "烛台露兜树");
        put(translations, chinese, "bedrock_indicator_tungstus",
            "Tungstus", "钨花");
    }

    /** T127G-W-F2b (D105): legacy BlockDiggable L52/L55-L57 names. */
    private static void addColoredClayPitTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "brown_clay", "Brown Clay", "棕色黏土");
        put(translations, chinese, "yellow_clay", "Yellow Clay (Bentonite)", "黄色黏土（膨润土）");
        put(translations, chinese, "blue_clay", "Blue Clay (Palygorskite)", "蓝色黏土（坡缕石）");
        put(translations, chinese, "white_clay", "White Clay (Kaolinite)", "白色黏土（高岭石）");
    }

    private static void addStoneLayerTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            String hostPath = entry.host().path().replaceFirst("^deepslate_", "");
            String host = entry.host().namespace().equals("minecraft")
                ? (chinese ? "石" : "Stone")
                : (chinese ? stoneLayerChineseName(hostPath) : stoneLayerEnglishName(hostPath));
            String ore = entry.material().value().path();
            String name = chinese
                ? (entry.deepslate() ? "深层" : "") + host + "·" + (entry.small() ? "小" : "")
                    + simplifiedChineseMaterialName(ore) + "矿石"
                : (entry.deepslate() ? "Deepslate " : "") + host + " " + (entry.small() ? "Small " : "")
                    + englishMaterialName(ore) + " Ore";
            translations.put("block.gt6modern." + entry.id().path(), name);
        }
        for (var definition
                : org.gt6modern.core.worldgen.OverworldStoneLayers.layers()) {
            if (!definition.stoneBlock().namespace().equals("gt6modern")) {
                continue;
            }
            // D118 noDeep entries keep sulfur/lignite as semantic materials,
            // but their clean-install physical presentation is Granite.
            String path = definition.stoneBlock().path();
            String english = stoneLayerEnglishName(path);
            String chineseName = stoneLayerChineseName(path);
            translations.put(
                "block.gt6modern." + definition.stoneBlock().path(),
                chinese ? chineseName : english
            );
            translations.put(
                "block.gt6modern." + definition.deepslateBlock().path(),
                chinese ? "深层" + chineseName : "Deepslate " + english
            );
            translations.put("block.gt6modern.cobble_" + path,
                chinese ? chineseName + "圆石" : english + " Cobblestone");
            translations.put("block.gt6modern.mossy_" + path,
                chinese ? "苔藓" + chineseName + "圆石" : "Mossy " + english + " Cobblestone");
        }
    }

    private static String stoneLayerEnglishName(String path) {
        return switch (path) {
            case "basalt" -> "Basalt";
            case "andesite" -> "Andesite";
            case "marble" -> "Marble";
            case "limestone" -> "Limestone";
            case "granite_black" -> "Black Granite"; // legacy setLocal alias, MT.java L3830
            case "granite_red" -> "Red Granite"; // legacy setLocal alias, MT.java L3829
            case "granite" -> "Granite";
            case "diorite" -> "Diorite";
            case "komatiite" -> "Komatiite";
            case "kimberlite" -> "Kimberlite";
            case "greenschist" -> "Green Schist";
            case "blueschist" -> "Blue Schist";
            case "shale" -> "Shale";
            case "slate" -> "Slate";
            case "quartzite" -> "Quartzite";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }

    private static String stoneLayerChineseName(String path) {
        return switch (path) {
            case "basalt" -> "玄武岩";
            case "andesite" -> "安山岩";
            case "marble" -> "大理石";
            case "limestone" -> "石灰岩";
            case "granite_black" -> "黑花岗岩";
            case "granite_red" -> "红花岗岩";
            case "granite" -> "花岗岩";
            case "diorite" -> "闪长岩";
            case "komatiite" -> "科马提岩";
            case "kimberlite" -> "金伯利岩";
            case "greenschist" -> "绿片岩";
            case "blueschist" -> "蓝片岩";
            case "shale" -> "页岩";
            case "slate" -> "板岩";
            case "quartzite" -> "石英岩";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }

    private static void addCompleteCatalogTranslations(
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


    /** Legacy {@code CS.VN} voltage-tier display codes (pinned CS.java L154). */
    private static final String[] LEGACY_VOLTAGE_NAMES = {
        "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM",
        "UV", "PUV1", "PUV2", "PUV3", "PUV4", "PUV5", "XV", "XV"
    };

    /**
     * Legacy any-alias materials (pinned {@code gregapi/data/ANY.java}): symbol
     * groups without a T120 identity that still carry their own display name
     * ({@code Quartz = any("Quartz") ... setLocal("Quartz")}, L72/L131).
     */
    private static final Map<String, String[]> LEGACY_ANY_ALIAS_NAMES = Map.of(
        "ANY.Quartz", new String[] {"Quartz", "石英"},
        "ANY.W", new String[] {"Tungsten", "钨"},
        "ANY.Steel", new String[] {"Steel", "钢"},
        "ANY.Wood", new String[] {"Wood", "木"},
        "ANY.Stone", new String[] {"Stone", "石"},
        "ANY.Iron", new String[] {"Iron", "铁"}
    );

    /**
     * P12-H05 S2: legacy {@code MT.}/{@code ANY.} material symbol -> modern material
     * path, resolved from the T120 identity catalog ({@code migration/generated/
     * material-catalog.json} {@code legacySymbol}/{@code modernId} pairs). Used to
     * replay machine names whose parameter material arrives as a legacy symbol.
     */
    static final Map<String, String> LEGACY_MACHINE_MATERIAL_SYMBOLS = Map.ofEntries(
        Map.entry("Ad", "adamantium"),
        Map.entry("Al", "aluminium"),
        Map.entry("Am", "americium"),
        Map.entry("Am_241", "americium_241"),
        Map.entry("AnnealedCopper", "annealed_copper"),
        Map.entry("ArsenicBronze", "arsenic_bronze"),
        Map.entry("ArsenicCopper", "arsenic_copper"),
        Map.entry("Au", "gold"),
        Map.entry("Be", "beryllium"),
        Map.entry("Bedrock_HSLA_Alloy", "bedrock_hsla_alloy"),
        Map.entry("Bi", "bismuth"),
        Map.entry("Black", "black"),
        Map.entry("BlackSteel", "black_steel"),
        Map.entry("BlueSteel", "blue_steel"),
        Map.entry("Blutonium", "blutonium"),
        Map.entry("Brass", "brass"),
        Map.entry("Brick", "clay_brick"),
        Map.entry("Bronze", "bronze"),
        Map.entry("Brown", "brown"),
        Map.entry("C", "carbon"),
        Map.entry("Cd_In_Ag_Alloy", "cd_in_ag_alloy"),
        Map.entry("Ceramic", "ceramic"),
        Map.entry("Co_60", "cobalt_60"),
        Map.entry("Cr", "chromium"),
        Map.entry("Cyanite", "cyanite"),
        Map.entry("DarkIron", "dark_iron"),
        Map.entry("Desh", "desh"),
        Map.entry("DeshAlloy", "workers_alloy"),
        Map.entry("Draconium", "draconium"),
        Map.entry("DraconiumAwakened", "draconium_awakened"),
        Map.entry("Dreamwood", "dreamwood"),
        Map.entry("DuraniumAlloy", "duranium"),
        Map.entry("Efrine", "efrine"),
        Map.entry("Electrum", "electrum"),
        Map.entry("Enderium", "enderium"),
        Map.entry("EnderiumBase", "enderium_base"),
        Map.entry("ElvenElementium", "elven_elementium"),
        Map.entry("EnergiumCyan", "energium_cyan"),
        Map.entry("EnergiumRed", "energium_red"),
        Map.entry("FierySteel", "fiery_steel"),
        Map.entry("GaiaSpirit", "gaia_spirit"),
        Map.entry("Graphene", "graphene"),
        Map.entry("Graphite", "graphite"),
        Map.entry("Greatwood", "greatwood"),
        Map.entry("Green", "green"),
        Map.entry("HSLA", "hsla_steel"),
        Map.entry("Infinity", "infinity"),
        Map.entry("Invar", "invar"),
        Map.entry("Ir", "iridium"),
        Map.entry("Iritanium", "titanium_iridium"),
        Map.entry("Iron", "iron"),
        Map.entry("IronWood", "ironwood"),
        Map.entry("Ke", "trinium"),
        Map.entry("Knightmetal", "knightmetal"),
        Map.entry("Leather", "leather"),
        Map.entry("Li", "lithium"),
        Map.entry("Livingwood", "livingwood"),
        Map.entry("Ludicrite", "ludicrite"),
        Map.entry("Lumium", "lumium"),
        Map.entry("Magnalium", "magnalium"),
        Map.entry("Manasteel", "manasteel"),
        Map.entry("MeteoricIron", "meteoric_iron"),
        Map.entry("MeteoricSteel", "meteoric_steel"),
        Map.entry("Mo", "molybdenum"),
        Map.entry("Nb", "niobium"),
        Map.entry("NetherBrick", "nether_brick"),
        Map.entry("Netherite", "netherite"),
        Map.entry("Nichrome", "nichrome"),
        Map.entry("NiobiumTitanium", "niobium_titanium"),
        Map.entry("Nq", "naquadah"),
        Map.entry("Nq_522", "naquadria"),
        Map.entry("Nq_528", "naquadah_enriched"),
        Map.entry("Octine", "octine"),
        Map.entry("Orange", "orange"),
        Map.entry("Os", "osmium_elemental"),
        Map.entry("Osmiridium", "osmiridium"),
        Map.entry("Pb", "lead"),
        Map.entry("Pd", "palladium"),
        Map.entry("Plastic", "plastic"),
        Map.entry("Porcelain", "porcelain"),
        Map.entry("Pt", "platinum"),
        Map.entry("Pu", "plutonium"),
        Map.entry("Pu_239", "plutonium_239"),
        Map.entry("Pu_241", "plutonium_241"),
        Map.entry("Pu_243", "plutonium_243"),
        Map.entry("Purple", "purple"),
        Map.entry("Quartz", "undefined"),
        Map.entry("Red", "red"),
        Map.entry("RedAlloy", "red_alloy"),
        Map.entry("RedSteel", "red_steel"),
        Map.entry("STONES.Basalt", "basalt"),
        Map.entry("STONES.Betweenstone", "betweenstone"),
        Map.entry("STONES.Blackstone", "blackstone"),
        Map.entry("STONES.GraniteBlack", "granite_black"),
        Map.entry("STONES.GraniteRed", "granite_red"),
        Map.entry("STONES.Holystone", "holystone"),
        Map.entry("STONES.Livingrock", "livingrock"),
        Map.entry("STONES.Umber", "umber"),
        Map.entry("Shimmerwood", "shimmerwood"),
        Map.entry("SiC", "carborundum"),
        Map.entry("Signalum", "signalum"),
        Map.entry("Silverwood", "silverwood"),
        Map.entry("Skyroot", "skyroot"),
        Map.entry("Sn", "tin"),
        Map.entry("StainlessSteel", "stainless_steel"),
        Map.entry("Steel", "steel"),
        Map.entry("SteelGalvanized", "steel_galvanized"),
        Map.entry("Steeleaf", "steeleaf"),
        Map.entry("Stone", "stone"),
        Map.entry("Syrmorite", "syrmorite"),
        Map.entry("T", "tritium"),
        Map.entry("Ta", "tantalum"),
        Map.entry("Ta4HfC5", "tantalum_hafnium_carbide"),
        Map.entry("Terrasteel", "terrasteel"),
        Map.entry("Th", "thorium"),
        Map.entry("Thaumium", "thaumium"),
        Map.entry("Ti", "titanium"),
        Map.entry("TinAlloy", "tin_alloy"),
        Map.entry("TitaniumGold", "titanium_gold"),
        Map.entry("Trinaquadalloy", "trinaquadalloy"),
        Map.entry("Trinitanium", "trinitanium"),
        Map.entry("TungstenAlloy", "hsla_tungsten_alloy"),
        Map.entry("TungstenCarbide", "tungsten_carbide"),
        Map.entry("TungstenSteel", "tungstensteel"),
        Map.entry("U_233", "uranium_233"),
        Map.entry("U_235", "uranium_235"),
        Map.entry("U_238", "uranium"),
        Map.entry("Ultimet", "ultimet"),
        Map.entry("V", "vanadium"),
        Map.entry("VanadiumSteel", "vanadium_steel"),
        Map.entry("VoidMetal", "void_metal"),
        Map.entry("W", "tungsten"),
        Map.entry("WOODS.Rainbowood", "rainbowood"),
        Map.entry("Wax", "wax"),
        Map.entry("WaxAmnesic", "wax_amnesic"),
        Map.entry("WaxBee", "wax_bee"),
        Map.entry("WaxMagic", "wax_magic"),
        Map.entry("WaxParaffin", "wax_paraffin"),
        Map.entry("WaxPlant", "wax_plant"),
        Map.entry("WaxRefractory", "wax_refractory"),
        Map.entry("WaxSoulful", "wax_soulful"),
        Map.entry("Weedwood", "weedwood"),
        Map.entry("White", "white"),
        Map.entry("Wood", "wood"),
        Map.entry("WoodTreated", "wood_treated"),
        Map.entry("Yellorium", "yellorium"),
        Map.entry("Yellow", "yellow"),
        Map.entry("Zr", "zirconium")
    );

    /**
     * Pinned {@code MT.java} tier arrays ({@code DATA.Heat_T}, L-theory order,
     * 0-based). Resolves parameterized machines whose expression indexes one of
     * the legacy tier groups while the display name splices {@code aMat}.
     */
    private static final Map<String, String[]> MT_DATA_TIER_MATERIALS = Map.of(
        "Heat_T", new String[] {
            "ANY.Stone", "ANY.Steel", "Invar", "Ti", "TungstenCarbide",
            "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W",
            "ANY.W", "ANY.W", "ANY.W", "ANY.W", "ANY.W"},
        "Kinetic_T", new String[] {
            "ANY.Wood", "Bronze", "ANY.Steel", "Ti", "TungstenSteel", "Ir",
            "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os", "Os"},
        "Electric_T", new String[] {
            "TinAlloy", "SteelGalvanized", "Al", "StainlessSteel", "Cr", "Ti",
            "Ir", "Os", "Trinitanium", "Trinaquadalloy", "Neutronium",
            "Neutronium", "Neutronium", "Neutronium", "Neutronium", "Neutronium"},
        "Flux_T", new String[] {
            "Sn", "Pb", "Invar", "Electrum", "EnderiumBase", "Enderium",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide", "TungstenCarbide", "TungstenCarbide",
            "TungstenCarbide"}
    );

    /**
     * Catalog rows whose expression was flattened by T127E datagen but whose
     * pinned {@code Loader_MultiTileEntities} definition assigns {@code aMat =
     * ANY.Quartz} right before the {@code aRegistry.add} call (smelting-crucible
     * stone-family special cases; keyed by catalog id path).
     */
    private static final Map<String, String> LEGACY_MACHINE_MATERIAL_OVERRIDES = Map.of(
        "machine/tool_machine/1018", "ANY.Quartz",
        "machine/tool_machine/1718", "ANY.Quartz",
        "machine/tool_machine/1068", "ANY.Quartz",
        "machine/tool_machine/1768", "ANY.Quartz",
        "machine/placeable/1868", "ANY.Quartz"
    );

    /**
     * Machine ids whose pinned definition parametrizes {@code aMat} through an
     * unresolved caller loop ({@code metalset(...)} products outside the migrated
     * Chest/Locker/Safe/furniture families and the scaffold loops). The generated catalog row
     * carries no material identity, so a per-variant name is unreplayable and
     * the entry keeps the family + legacy-id placeholder from getName().
     */
    private static final java.util.Set<String> UNTRACKED_MATERIAL_MACHINE_IDS = java.util.Set.of(
        "machine/storage_item/7500184",
        "machine/placeable/8400192",
        "machine/tool_machine/5000181",
        "machine/tool_machine/5500182"
    );

    /**
     * Translation key of one catalog machine variant, resolved by MachineBlockItem.
     *
     * <p>Path separators stay dot-normalized so the key spelling published by the
     * P12-H05-S2 baseline {@code a8ed51b55}
     * ({@code machine.gt6modern.variant.machine.energy_converter.1512}) keeps resolving;
     * only the legacy id suffix changes between variants.
     */
    public static String machineVariantTranslationKey(MachineCatalogEntry entry) {
        return "machine.gt6modern.variant." + entry.id().path().replace('/', '.');
    }

    /**
     * Data-driven variant-key decision shared by datagen and item naming: false for the
     * special-case entries that keep a bootstrap or family placeholder name.
     *
     * <p>Deliberately independent of the loaded language table. A dedicated server or a
     * receiver without the mod's resources must select the same key, so translation and
     * fallback stay with the receiving client.
     */
    public static boolean hasMachineVariantKey(MachineCatalogEntry entry) {
        return !isSpecialCasedMachineName(entry);
    }

    /** Emits one reviewed name per replayable catalog machine variant. */
    private static void addMachineVariantTranslations(
        Map<String, String> translations, String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!hasMachineVariantKey(entry)) {
                continue;
            }
            translations.put(
                machineVariantTranslationKey(entry),
                replayParameterizedMachineName(entry, chinese)
            );
        }
    }

    /** Material symbol carried inside one legacy name token, or null for {@code aMat}. */
    private static String materialSymbolFromToken(String token) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
            .compile("((?:MT|ANY)\\.[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*)\\s*\\.getLocal")
            .matcher(token);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String legacySymbolToPath(String symbol) {
        String path = LEGACY_MACHINE_MATERIAL_SYMBOLS.get(symbol);
        if (path == null && symbol.indexOf('.') >= 0) {
            path = LEGACY_MACHINE_MATERIAL_SYMBOLS.get(
                symbol.substring(symbol.lastIndexOf('.') + 1)
            );
        }
        if (path == null) {
            throw new IllegalStateException(
                "Unresolved legacy machine material symbol: " + symbol
            );
        }
        return path;
    }

    /**
     * Resolves the material a machine name splices at {@code getLocal()}/
     * {@code mNameLocal}. Resolution order: the symbol embedded in the name token
     * itself (Steam Turbine rows), the per-entry T127E override, the row's modern
     * material id, the pinned {@code MT.DATA} tier array indexed by the row
     * expression, and finally the row expression symbol. Fail-closed.
     */
    private static String[] resolveMachineMaterialNames(
        String tokenSymbol, MachineCatalogEntry entry
    ) {
        if (tokenSymbol != null && LEGACY_ANY_ALIAS_NAMES.containsKey(tokenSymbol)) {
            return LEGACY_ANY_ALIAS_NAMES.get(tokenSymbol);
        }
        String path = null;
        if (tokenSymbol != null) {
            path = legacySymbolToPath(tokenSymbol);
        } else {
            String override = LEGACY_MACHINE_MATERIAL_OVERRIDES.get(entry.id().path());
            if (override != null) {
                path = LEGACY_ANY_ALIAS_NAMES.containsKey(override)
                    ? null : legacySymbolToPath(override);
                if (path == null) {
                    return LEGACY_ANY_ALIAS_NAMES.get(override);
                }
            }
            if (path == null && !entry.materialId().isEmpty()) {
                path = entry.materialId().substring(entry.materialId().indexOf(':') + 1);
            }
            if (path == null && entry.materialExpression().startsWith("MT.DATA.")) {
                java.util.regex.Matcher tier = java.util.regex.Pattern
                    .compile("MT\\.DATA\\.(\\w+)\\[(\\d+)\\]")
                    .matcher(entry.materialExpression());
                if (!tier.matches()) {
                    throw new IllegalStateException(
                        "Parameterized machine template cannot be replayed: "
                            + entry.materialExpression() + " (" + entry.id() + ")"
                    );
                }
                String[] tiers = MT_DATA_TIER_MATERIALS.get(tier.group(1));
                if (tiers == null) {
                    throw new IllegalStateException(
                        "Unknown legacy MT.DATA tier array: " + tier.group(1)
                            + " (" + entry.id() + ")"
                    );
                }
                int index = Integer.parseInt(tier.group(2));
                if (index < 0 || index >= tiers.length) {
                    throw new IllegalStateException(
                        "Legacy MT.DATA index out of range: " + entry.materialExpression()
                            + " (" + entry.id() + ")"
                    );
                }
                String symbol = tiers[index];
                if (LEGACY_ANY_ALIAS_NAMES.containsKey(symbol)) {
                    return LEGACY_ANY_ALIAS_NAMES.get(symbol);
                }
                path = legacySymbolToPath(symbol);
            }
            if (path == null && entry.materialExpression().startsWith("ANY.")) {
                String[] alias = LEGACY_ANY_ALIAS_NAMES.get(entry.materialExpression());
                if (alias != null) {
                    return alias;
                }
                path = legacySymbolToPath(
                    entry.materialExpression().substring("ANY.".length())
                );
            }
            if (path == null && entry.materialExpression().startsWith("MT.")) {
                path = legacySymbolToPath(
                    entry.materialExpression().substring("MT.".length())
                );
            }
        }
        if (path == null) {
            throw new IllegalStateException(
                "Machine name references a material without a resolved material id: "
                    + entry.id() + " -> " + entry.localisedName()
            );
        }
        return new String[] {
            machineMaterialDisplayName(path),
            reviewedChineseMaterialName(path)
        };
    }

    /** Legacy {@code getLocal()} display name; reviewed aliases win over T120 identity. */
    private static String machineMaterialDisplayName(String materialPath) {
        String local = MACHINE_MATERIAL_LOCAL_NAMES.get(materialPath);
        return local != null ? local : englishMaterialName(materialPath);
    }

    static String replayParameterizedMachineName(MachineCatalogEntry entry, boolean chinese) {
        var nativeWood = org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry);
        if (nativeWood.isPresent()) {
            var wood = nativeWood.orElseThrow();
            String name = switch (wood) {
                case RUBBERWOOD -> chinese ? "橡胶木" : "Rubberwood";
                case MAPLE -> chinese ? "枫木" : "Maple";
                case WILLOW -> chinese ? "柳木" : "Willow";
                case BLUE_MAHOE -> chinese ? "蓝槿木" : "Blue Mahoe";
                case HAZEL -> chinese ? "榛木" : "Hazel";
                case CINNAMON -> chinese ? "桂皮木" : "Cinnamon";
                case COCONUT -> chinese ? "椰木" : "Coconut";
                case RAINBOWOOD -> chinese ? "虹木" : "Rainbowood";
                case COMPRESSED_WOOD -> chinese ? "压缩木" : "Compressed Wood";
                case WOOD -> chinese ? "木制" : "Wood";
                case TREATED -> chinese ? "处理木" : "Treated";
                case CRATE -> chinese ? "板条箱木" : "Crate-Wood";
                case DEAD -> chinese ? "枯木" : "Dead";
                case ROTTEN -> chinese ? "腐朽木" : "Rotten";
                case MOSSY -> chinese ? "生苔木" : "Mossy";
                case FROZEN -> chinese ? "冻结木" : "Frozen";
                case BLUE_SPRUCE -> chinese ? "蓝云杉木" : "Blue Spruce";
            };
            return name + (wood.bookshelf(entry) ? (chinese ? "书架" : " Bookshelf") : (chinese ? "瓶架" : " Bottle Crate"));
        }
        var bookshelf = org.gt6modern.core.machine.BookshelfVariant.forEntry(entry);
        if (bookshelf.isPresent()) {
            return switch (bookshelf.get()) {
                case OAK -> chinese ? "橡木书架" : "Oak Bookshelf";
                case SPRUCE -> chinese ? "云杉木书架" : "Spruce Bookshelf";
                case BIRCH -> chinese ? "白桦木书架" : "Birch Bookshelf";
                case JUNGLE -> chinese ? "丛林木书架" : "Jungle Bookshelf";
                case ACACIA -> chinese ? "金合欢木书架" : "Acacia Bookshelf";
                case DARK_OAK -> chinese ? "深色橡木书架" : "Dark Oak Bookshelf";
            };
        }
        var bottleWood = org.gt6modern.core.machine.BottleCrateState.variant(entry);
        if (bottleWood.isPresent()) {
            int index = bottleWood.get().index();
            String[] en = {"Oak", "Spruce", "Birch", "Jungle", "Acacia", "Dark Oak"};
            String[] zh = {"橡木", "云杉木", "白桦木", "丛林木", "金合欢木", "深色橡木"};
            return chinese ? zh[index] + "瓶架" : en[index] + " Bottle Crate";
        }
        StringBuilder english = new StringBuilder();
        StringBuilder simplified = new StringBuilder();
        java.util.regex.Matcher voltage = java.util.regex.Pattern.compile("VN\\[(\\d+)\\]").matcher("");
        for (String rawToken : entry.localisedName().split("\\+")) {
            String token = rawToken.trim();
            if (voltage.reset(token).matches()) {
                int index = Integer.parseInt(voltage.group(1));
                if (index < 0 || index >= LEGACY_VOLTAGE_NAMES.length) {
                    throw new IllegalStateException(
                        "Unknown legacy voltage index in machine name: " + token
                            + " (" + entry.id() + ")"
                    );
                }
                String code = LEGACY_VOLTAGE_NAMES[index];
                english.append(code);
                simplified.append(code);
            } else if (token.contains("getLocal()") || token.contains("mNameLocal")) {
                String[] names = resolveMachineMaterialNames(
                    materialSymbolFromToken(token), entry
                );
                english.append(names[0]);
                simplified.append(names[1]);
            } else {
                String literal = token.replace("\"", "");
                english.append(literal);
                simplified.append(chinese ? chineseMachineNamePiece(literal, entry) : literal);
            }
        }
        return chinese ? simplified.toString() : english.toString();
    }

    /**
     * Strict zh lookup for one replayed literal: first the expression-fragment
     * pieces, then the reviewed full-name catalog (literal-only machine rows).
     * Every replayed literal must have a reviewed entry; datagen fails closed.
     */
    private static String chineseMachineNamePiece(
        String literal, MachineCatalogEntry entry
    ) {
        String piece = ZH_CN_MACHINE_NAME_PIECES.get(literal);
        if (piece == null) {
            piece = ZH_CN_MACHINE_VARIANT_NAMES.get(literal);
        }
        if (piece == null) {
            throw new IllegalStateException(
                "Missing zh_cn machine name piece review entry: \"" + literal
                    + "\" (" + entry.id() + ")"
            );
        }
        return piece;
    }

    /** Strict zh material term lookup over the reviewed material terminology. */
    private static String reviewedChineseMaterialName(String materialPath) {
        String term = ZH_CN_MATERIAL_NAMES.get(materialPath);
        if (term == null) {
            throw new IllegalArgumentException(
                "Missing Simplified Chinese material name for machine naming: " + materialPath
            );
        }
        return term;
    }

    /**
     * Legacy {@code OreDictMaterial.getLocal()} display names for every material
     * referenced by machine names, from the pinned MT.java {@code setLocal} calls
     * and factory display names (migration/generated/material-catalog.json).
     * Distinct from {@link #englishMaterialName} wherever legacy setLocal diverges
     * from the ore-dictionary identity (e.g. "Red Granite" vs "GraniteRed").
     */
    private static final Map<String, String> MACHINE_MATERIAL_LOCAL_NAMES = Map.ofEntries(
        Map.entry("adamantium", "Adamantium"),
        Map.entry("aluminium", "Aluminium"),
        Map.entry("arsenic_bronze", "Arsenic Bronze"),
        Map.entry("arsenic_copper", "Arsenic Copper"),
        Map.entry("basalt", "Basalt"),
        Map.entry("bedrock_hsla_alloy", "Bedrock-HSLA-Alloy"),
        Map.entry("betweenstone", "Betweenstone"),
        Map.entry("bismuth", "Bismuth"),
        Map.entry("black", "Black"),
        Map.entry("black_steel", "Black Steel"),
        Map.entry("blackstone", "Blackstone"),
        Map.entry("blue_steel", "Blue Steel"),
        Map.entry("brass", "Brass"),
        Map.entry("bronze", "Bronze"),
        Map.entry("carbon", "Carbon"),
        Map.entry("ceramic", "Ceramic"),
        Map.entry("chromium", "Chromium"),
        Map.entry("compat/neutronium", "Neutronium"),
        Map.entry("dark_iron", "Dark Iron"),
        Map.entry("desh", "Desh"),
        Map.entry("draconium", "Draconium"),
        Map.entry("draconium_awakened", "Awakened Draconium"),
        Map.entry("duranium", "Duranium Alloy"),
        Map.entry("efrine", "Efrine"),
        Map.entry("elven_elementium", "Elementium"),
        Map.entry("electrum", "Electrum"),
        Map.entry("enderium", "Enderium"),
        Map.entry("enderium_base", "Enderium Base"),
        Map.entry("fiery_steel", "Fiery Steel"),
        Map.entry("gaia_spirit", "Gaia Spirit"),
        Map.entry("gold", "Gold"),
        Map.entry("granite_black", "Black Granite"),
        Map.entry("granite_red", "Red Granite"),
        Map.entry("holystone", "Holystone"),
        Map.entry("hsla_steel", "HSLA-Steel"),
        Map.entry("hsla_tungsten_alloy", "Tungsten Alloy"),
        Map.entry("infinity", "Infinity"),
        Map.entry("invar", "Invar"),
        Map.entry("iridium", "Iridium"),
        Map.entry("ironwood", "Ironwood"),
        Map.entry("knightmetal", "Knightmetal"),
        Map.entry("lead", "Lead"),
        Map.entry("livingrock", "Livingrock"),
        Map.entry("lumium", "Lumium"),
        Map.entry("manasteel", "Manasteel"),
        Map.entry("meteoric_iron", "Meteoric Iron"),
        Map.entry("meteoric_steel", "Meteoric Steel"),
        Map.entry("molybdenum", "Molybdenum"),
        Map.entry("nether_brick", "Nether Brick"),
        Map.entry("netherite", "Netherite"),
        Map.entry("niobium", "Niobium"),
        Map.entry("niobium_titanium", "Niobium Titanium"),
        Map.entry("octine", "Octine"),
        Map.entry("osmium_elemental", "Osmium"),
        Map.entry("palladium", "Palladium"),
        Map.entry("plastic", "Plastic"),
        Map.entry("red_alloy", "Red Alloy"),
        Map.entry("red_steel", "Red Steel"),
        Map.entry("signalum", "Signalum"),
        Map.entry("stainless_steel", "Stainless Steel"),
        Map.entry("steel", "Steel"),
        Map.entry("steel_galvanized", "Galvanized Steel"),
        Map.entry("stone", "Stone"),
        Map.entry("syrmorite", "Syrmorite"),
        Map.entry("tantalum", "Tantalum"),
        Map.entry("tantalum_hafnium_carbide", "Tantalum Hafnium Carbide"),
        Map.entry("terrasteel", "Terrasteel"),
        Map.entry("thaumium", "Thaumium"),
        Map.entry("tin", "Tin"),
        Map.entry("tin_alloy", "Tin Alloy"),
        Map.entry("titanium", "Titanium"),
        Map.entry("titanium_gold", "Titanium-Gold"),
        Map.entry("titanium_iridium", "Iritanium"),
        Map.entry("trinaquadalloy", "Trinaquadalloy"),
        Map.entry("trinitanium", "Trinitanium"),
        Map.entry("trinium", "Trinium"),
        Map.entry("tungsten", "Tungsten"),
        Map.entry("tungsten_carbide", "Tungsten Carbide"),
        Map.entry("tungstensteel", "Tungstensteel"),
        Map.entry("ultimet", "Ultimet"),
        Map.entry("umber", "Umberstone"),
        Map.entry("vanadium", "Vanadium"),
        Map.entry("vanadium_steel", "Vanadiumsteel"),
        Map.entry("void_metal", "Void Metal"),
        Map.entry("wax", "Wax"),
        Map.entry("wax_amnesic", "Amnesic Wax"),
        Map.entry("wax_bee", "Bees Wax"),
        Map.entry("wax_magic", "Magic Wax"),
        Map.entry("wax_paraffin", "Paraffin Wax"),
        Map.entry("wax_plant", "Plant Wax"),
        Map.entry("wax_refractory", "Refractory Wax"),
        Map.entry("wax_soulful", "Soulful Wax"),
        Map.entry("workers_alloy", "Workers Alloy"),
        Map.entry("wood", "Wood")
    );

    private static String machineMaterialEnglishName(String materialPath) {
        String local = MACHINE_MATERIAL_LOCAL_NAMES.get(materialPath);
        if (local == null) {
            throw new IllegalArgumentException(
                "Missing legacy local name for machine material: " + materialPath
            );
        }
        return local;
    }

    /**
     * Entries that resolve a dedicated bootstrap key in getName() instead of a
     * variant key (the dedicated solid-bronze burning box and bronze boiler and
     * the four legacy tree-product machines), the four legacy loop templates
     * whose name parameter is an unresolved tier index ({@code MT.DATA.Electric_T[i]}
     * with a literal {@code i} or {@code VN[i]}), and the unrolled chest and
     * crafting-table loops whose row carries no material identity at all
     * (see UNTRACKED_MATERIAL_MACHINE_IDS). Keyed by catalog id path; the legacyId
     * column of the catalog records the legacy render id, not the registry id.
     */
    static boolean isSpecialCasedMachineName(MachineCatalogEntry entry) {
        String path = entry.id().path();
        if (path.equals("machine/burning_box_generator/1102")
                || path.equals("machine/boiler_tank/1202")
                || path.equals("machine/placeable/32736")
                || path.equals("machine/placeable/32760")
                || path.equals("machine/placeable/32761")
                || path.equals("machine/placeable/32762")) {
            return true;
        }
        if (path.equals("machine/battery_box/10080939")
                || path.equals("machine/battery_box/10090940")
                || path.equals("machine/crystal_charger/101301015")
                || path.equals("machine/crystal_charger/101401016")) {
            return true;
        }
        return UNTRACKED_MATERIAL_MACHINE_IDS.contains(path);
    }

    private static String chineseMachineVariantName(String english) {
        String chinese = ZH_CN_MACHINE_VARIANT_NAMES.get(english);
        if (chinese == null) {
            throw new IllegalStateException(
                "Missing zh_cn machine variant name review entry: " + english
            );
        }
        return chinese;
    }

    /**
     * P12-H05 S2: reviewed Simplified Chinese pieces for replaying legacy machine
     * name concatenations. Keys are the exact literal fragments of the legacy
     * {@code Loader_MultiTileEntities} display-name expressions (quote marks and
     * code-alignment padding removed, inner spacing preserved); the material and
     * voltage tokens splice between them. Every piece is fail-closed in datagen.
     */
    private static final Map<String, String> ZH_CN_MACHINE_NAME_PIECES = Map.ofEntries(
        Map.entry(" Chest", "箱子"),
        Map.entry(" Hopper", "漏斗"),
        Map.entry(" Queue Hopper", "队列漏斗"),
        Map.entry(" reinforced wooden Chest", "强化木箱"),
        Map.entry("Locker (", "装备柜（"),
        Map.entry("Bookshelf (", "书架（"),
        Map.entry("Bottlecrate (", "瓶架（"),
        // B04 Loader_MultiTileEntities L134: source Mechanical + material + Safe.
        Map.entry("Mechanical ", "机械"),
        Map.entry("Key Locked ", "钥匙锁"),
        Map.entry(" Safe", "保险箱"),
        Map.entry(" Anvil", "砧"),
        Map.entry(" Axle", "轴"),
        Map.entry(" Cable", "线缆"),
        Map.entry(" Gearbox", "齿轮箱"),
        Map.entry(" Rotation Engine", "旋转引擎"),
        Map.entry(" Transformer Gearbox", "变压器齿轮箱"),
        Map.entry(" Wire", "线"),
        Map.entry(" Wirelamp", "丝灯"),
        Map.entry("-", "-"),
        Map.entry(")", "）"),
        // Heads: "<machine> (" opens the material parenthesizer.
        Map.entry("Alkaline Battery (", "碱性电池（"),
        Map.entry("Autocrafter (", "自动合成机（"),
        Map.entry("Automatic Hammer (", "自动锤（"),
        Map.entry("Automatic Igniter (", "自动点火器（"),
        Map.entry("Basin (", "盆（"),
        Map.entry("1", "1"),
        Map.entry("2", "2"),
        Map.entry("3", "3"),
        Map.entry("4", "4"),
        Map.entry("5", "5"),
        Map.entry("6", "6"),
        Map.entry("7", "7"),
        Map.entry("8", "8"),
        Map.entry("9", "9"),
        Map.entry("Battery Box (", "电池箱（"),
        Map.entry("Crystal Charger (T", "水晶充电器（T"),
        Map.entry("Large Battery Box (", "大型电池箱（"),
        Map.entry("Large Crystal Charger (T", "大型水晶充电器（T"),
        Map.entry("Boxinator (", "装箱机（"),
        Map.entry("Buildcraft Assembly Laser (", "BuildCraft 组装激光器（"),
        Map.entry("Bumblelyzer (", "蜂类分析仪（"),
        Map.entry("Burner Mixer (", "燃烧混合机（"),
        Map.entry("Burning Box (Gas, ", "燃气燃烧箱（"),
        Map.entry("Burning Box (Liquid, ", "液体燃烧箱（"),
        Map.entry("Burning Box (Solid, ", "固体燃烧箱（"),
        Map.entry("Buzzsaw (", "电锯（"),
        Map.entry("Canning Machine (", "装罐机（"),
        Map.entry("Capsule-Cell-Container (", "胶囊电池容器（"),
        Map.entry("Catalytic Cracker (", "催化裂化机（"),
        Map.entry("Centrifuge (", "离心机（"),
        Map.entry("Cluster Mill (", "多辊轧机（"),
        Map.entry("Compressor (", "压缩机（"),
        Map.entry("Crucible Crossing (", "十字坩埚架（"),
        Map.entry("Crucible Faucet (", "坩埚龙头（"),
        Map.entry("Crusher (", "破碎机（"),
        Map.entry("Crystallisation Crucible (", "结晶坩埚（"),
        Map.entry("Dense Burning Box (Gas, ", "致密燃气燃烧箱（"),
        Map.entry("Dense Burning Box (Liquid, ", "致密液体燃烧箱（"),
        Map.entry("Dense Burning Box (Solid, ", "致密固体燃烧箱（"),
        Map.entry("Dense Fluidized Bed Burning Box (", "致密流化床燃烧箱（"),
        Map.entry("Dense Heat Exchanger (", "致密热交换机（"),
        Map.entry("Diesel Engine (", "柴油机（"),
        Map.entry("Distillery (", "蒸馏机（"),
        Map.entry("Dryer (", "干燥机（"),
        Map.entry("Electric CO2 Laser (", "电动 CO2 激光器（"),
        Map.entry("Electric Dynamo (", "电动发电机（"),
        Map.entry("Electric Engine (", "电动引擎（"),
        Map.entry("Electric Heater (", "电热器（"),
        Map.entry("Electric Loom (", "电动织机（"),
        Map.entry("Electric Mixer (", "电动搅拌机（"),
        Map.entry("Electric Motor (", "电动机（"),
        Map.entry("Electric Sifter (", "电动筛选机（"),
        Map.entry("Electrolyzer (", "电解机（"),
        Map.entry("Electromagnet (", "电磁铁（"),
        Map.entry("Extruder (", "挤出机（"),
        Map.entry("Fluidized Bed Burning Box (", "流化床燃烧箱（"),
        Map.entry("Flux Dynamo (", "通量发电机（"),
        Map.entry("Flux Engine (", "通量引擎（"),
        Map.entry("Flux Heater (", "通量加热器（"),
        Map.entry("Flux Laser (", "通量激光器（"),
        Map.entry("Flux Magnet (", "通量磁体（"),
        Map.entry("Flux Motor (", "通量电动机（"),
        Map.entry("Heat Exchanger (", "热交换机（"),
        Map.entry("Injector (", "注入机（"),
        Map.entry("Laminator (", "层压机（"),
        Map.entry("Laser Absorber (", "激光吸收器（"),
        Map.entry("Lathe (", "车床（"),
        Map.entry("Lead-Acid Battery (", "铅酸电池（"),
        Map.entry("Lightning Processor (", "闪电处理器（"),
        Map.entry("Lithium-Cobalt Battery (", "锂钴电池（"),
        Map.entry("Lithium-Manganese Battery (", "锂锰电池（"),
        Map.entry("Compartment Drawer (", "分区抽屉（"),
        Map.entry("Mass Storage (", "海量存储（"),
        Map.entry("Logistics Mass Storage (", "物流海量存储（"),
        Map.entry("Long Distance Transformer Endpoint (", "远距离变压器端点（"),
        Map.entry("Loom (", "织机（"),
        Map.entry("Low Heat Extruder (", "低温挤出机（"),
        Map.entry("Magnetic Separator (", "磁选机（"),
        Map.entry("Mixer (", "搅拌机（"),
        Map.entry("Mold (", "模具（"),
        Map.entry("Nanoscale Fabricator (", "纳米制造机（"),
        Map.entry("Nickel-Cadmium Battery (", "镍镉电池（"),
        Map.entry("Oven (", "烤炉（"),
        Map.entry("Plantalyzer (", "植物分析仪（"),
        Map.entry("Polarizer (", "极化机（"),
        Map.entry("Press (", "压机（"),
        Map.entry("Pressure Washer (", "高压清洗机（"),
        Map.entry("Printer (", "打印机（"),
        Map.entry("Roasting Oven (", "焙烧炉（"),
        Map.entry("Roll Bender (", "辊弯机（"),
        Map.entry("Roll Former (", "辊压成型机（"),
        Map.entry("Rolling Mill (", "轧机（"),
        Map.entry("Rotational Pump (", "旋转泵（"),
        Map.entry("Sanding Machine (", "打磨机（"),
        Map.entry("Scanner (Visuals, ", "扫描仪（视觉，"),
        Map.entry("Shredder (", "撕碎机（"),
        Map.entry("Sifter (", "筛选机（"),
        Map.entry("Slicer (", "切片机（"),
        Map.entry("Sluice (", "洗矿槽（"),
        Map.entry("Smelter (", "冶炼炉（"),
        Map.entry("Smelting Crucible (", "熔炼坩埚（"),
        Map.entry("Squeezer (", "挤压机（"),
        Map.entry("Steam Boiler Tank (", "蒸汽锅炉罐（"),
        Map.entry("Steam Cracker (", "蒸汽裂化机（"),
        Map.entry("Steam Engine (", "蒸汽引擎（"),
        Map.entry("Steam Turbine (", "汽轮机（"),
        Map.entry("Strong Steam Boiler Tank (", "强力蒸汽锅炉罐（"),
        Map.entry("Strong Steam Engine (", "强力蒸汽引擎（"),
        Map.entry("Thermoelectric Cooler (", "温差冷却器（"),
        Map.entry("Thermofluxic Cooler (", "热通量冷却器（"),
        Map.entry("Transformer (", "变压器（"),
        Map.entry("Unboxinator (", "拆箱机（"),
        Map.entry("Wiremill (", "拉丝机（"),
        // Prefixes that carry the material before a trailing noun piece.
        Map.entry("Custom ", "定制"),
        Map.entry("Huge ", "巨型"),
        Map.entry("Large ", "大型"),
        Map.entry("Medium ", "中型"),
        Map.entry("Small ", "小型")
    );

    /**
     * Reviewed zh_cn machine display names keyed by the exact legacy English catalog
     * name. Material terms reuse the reviewed {@link #ZH_CN_MATERIAL_NAMES} vocabulary.
     */
    private static final Map<String, String> ZH_CN_MACHINE_VARIANT_NAMES = Map.<String, String>ofEntries(
        // Walls and dense walls.
        Map.entry("Wood Wall", "木墙"),
        Map.entry("Bronze Wall", "青铜墙"),
        Map.entry("Lead Wall", "铅墙"),
        Map.entry("Steel Wall", "钢墙"),
        Map.entry("Stainless Steel Wall", "不锈钢墙"),
        Map.entry("Galvanized Steel Wall", "镀锌钢墙"),
        Map.entry("Titanium Wall", "钛墙"),
        Map.entry("Tungsten Wall", "钨墙"),
        Map.entry("Tungstensteel Wall", "钨钢墙"),
        Map.entry("Invar Wall", "因瓦合金墙"),
        Map.entry("Adamantium Wall", "亚德曼金属墙"),
        Map.entry("Tantalum Hafnium Carbide Wall", "钽铪碳化物墙"),
        Map.entry("Dense Bronze Wall", "致密青铜墙"),
        Map.entry("Dense Lead Wall", "致密铅墙"),
        Map.entry("Dense Steel Wall", "致密钢墙"),
        Map.entry("Dense Stainless Steel Wall", "致密不锈钢墙"),
        Map.entry("Dense Galvanized Steel Wall", "致密镀锌钢墙"),
        Map.entry("Dense Titanium Wall", "致密钛墙"),
        Map.entry("Dense Tungsten Wall", "致密钨墙"),
        Map.entry("Dense Tungstensteel Wall", "致密钨钢墙"),
        Map.entry("Dense Invar Wall", "致密因瓦合金墙"),
        Map.entry("Dense Adamantium Wall", "致密亚德曼金属墙"),
        Map.entry("Dense Tantalum Hafnium Carbide Wall", "致密钽铪碳化物墙"),
        // Drums.
        Map.entry("Bronze Drum", "青铜鼓"),
        Map.entry("Stainless Steel Drum", "不锈钢鼓"),
        Map.entry("Invar Drum", "因瓦合金鼓"),
        Map.entry("Titanium Drum", "钛鼓"),
        Map.entry("Tungsten Drum", "钨鼓"),
        Map.entry("Tungstensteel Drum", "钨钢鼓"),
        Map.entry("Tungsten Alloy Drum", "HSLA钨合金鼓"),
        Map.entry("Adamantium Drum", "亚德曼金属鼓"),
        Map.entry("Thaumium Drum", "神秘锭鼓"),
        Map.entry("Manasteel Drum", "魔钢鼓"),
        Map.entry("Voidmetal Drum", "虚空金属鼓"),
        Map.entry("Draconium Drum", "龙锭鼓"),
        Map.entry("Awakened Draconium Drum", "觉醒龙锭鼓"),
        Map.entry("Infinity Drum", "无限鼓"),
        Map.entry("Gaia Drum", "盖亚鼓"),
        Map.entry("Desh Drum", "德什鼓"),
        Map.entry("Efrine Drum", "艾弗林鼓"),
        Map.entry("Syrmorite Drum", "瑟莫矿鼓"),
        // Tank main valves.
        Map.entry("Wood Tank Main Valve", "木制储罐主阀"),
        Map.entry("Small Invar Tank Main Valve", "小型因瓦合金储罐主阀"),
        Map.entry("Small Stainless Steel Tank Main Valve", "小型不锈钢储罐主阀"),
        Map.entry("Small Titanium Tank Main Valve", "小型钛储罐主阀"),
        Map.entry("Small Tungsten Tank Main Valve", "小型钨储罐主阀"),
        Map.entry("Small Tungstensteel Tank Main Valve", "小型钨钢储罐主阀"),
        Map.entry("Small Adamantium Tank Main Valve", "小型亚德曼金属储罐主阀"),
        Map.entry("Large Invar Tank Main Valve", "大型因瓦合金储罐主阀"),
        Map.entry("Large Stainless Steel Tank Main Valve", "大型不锈钢储罐主阀"),
        Map.entry("Large Titanium Tank Main Valve", "大型钛储罐主阀"),
        Map.entry("Large Tungsten Tank Main Valve", "大型钨储罐主阀"),
        Map.entry("Large Tungstensteel Tank Main Valve", "大型钨钢储罐主阀"),
        Map.entry("Large Adamantium Tank Main Valve", "大型亚德曼金属储罐主阀"),
        Map.entry("Small Dense Invar Tank Main Valve", "小型致密因瓦合金储罐主阀"),
        Map.entry("Small Dense Stainless Steel Tank Main Valve", "小型致密不锈钢储罐主阀"),
        Map.entry("Small Dense Titanium Tank Main Valve", "小型致密钛储罐主阀"),
        Map.entry("Small Dense Tungsten Tank Main Valve", "小型致密钨储罐主阀"),
        Map.entry("Small Dense Tungstensteel Tank Main Valve", "小型致密钨钢储罐主阀"),
        Map.entry("Small Dense Adamantium Tank Main Valve", "小型致密亚德曼金属储罐主阀"),
        Map.entry("Large Dense Invar Tank Main Valve", "大型致密因瓦合金储罐主阀"),
        Map.entry("Large Dense Stainless Steel Tank Main Valve", "大型致密不锈钢储罐主阀"),
        Map.entry("Large Dense Titanium Tank Main Valve", "大型致密钛储罐主阀"),
        Map.entry("Large Dense Tungsten Tank Main Valve", "大型致密钨储罐主阀"),
        Map.entry("Large Dense Tungstensteel Tank Main Valve", "大型致密钨钢储罐主阀"),
        Map.entry("Large Dense Adamantium Tank Main Valve", "大型致密亚德曼金属储罐主阀"),
        // Boilers, dynamos and turbine housings.
        Map.entry("Invar Boiler Main Barometer", "因瓦合金锅炉主气压计"),
        Map.entry("Stainless Steel Boiler Main Barometer", "不锈钢锅炉主气压计"),
        Map.entry("Titanium Boiler Main Barometer", "钛锅炉主气压计"),
        Map.entry("Tungstensteel Boiler Main Barometer", "钨钢锅炉主气压计"),
        Map.entry("Adamantium Boiler Main Barometer", "亚德曼金属锅炉主气压计"),
        Map.entry("Stainless Steel Dynamo Main Housing", "不锈钢发电机主机壳"),
        Map.entry("Titanium Dynamo Main Housing", "钛发电机主机壳"),
        Map.entry("Tungstensteel Dynamo Main Housing", "钨钢发电机主机壳"),
        Map.entry("Adamantium Dynamo Main Housing", "亚德曼金属发电机主机壳"),
        Map.entry("Graphene Gas Turbine Main Housing", "石墨烯燃气轮机主机壳"),
        Map.entry("Magnalium Gas Turbine Main Housing", "铝镁合金燃气轮机主机壳"),
        Map.entry("Trinitanium Gas Turbine Main Housing", "特里尼坦燃气轮机主机壳"),
        Map.entry("Vibramantium Gas Turbine Main Housing", "振德曼金属燃气轮机主机壳"),
        Map.entry("Graphene Steam Turbine Main Housing", "石墨烯汽轮机主机壳"),
        Map.entry("Magnalium Steam Turbine Main Housing", "铝镁合金汽轮机主机壳"),
        Map.entry("Trinitanium Steam Turbine Main Housing", "特里尼坦汽轮机主机壳"),
        Map.entry("Vibramantium Steam Turbine Main Housing", "振德曼金属汽轮机主机壳"),
        // Nozzles, funnels, taps, measuring pots, gas cylinders.
        Map.entry("Adamantium Nozzle", "亚德曼金属喷嘴"),
        Map.entry("Stainless Nozzle", "不锈钢喷嘴"),
        Map.entry("Steel Nozzle", "钢喷嘴"),
        Map.entry("Tungsten Nozzle", "钨喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Nozzle", "钽铪碳化物喷嘴"),
        Map.entry("Plastic Nozzle", "塑料喷嘴"),
        Map.entry("Adamantium Cap Nozzle", "亚德曼金属顶盖喷嘴"),
        Map.entry("Stainless Cap Nozzle", "不锈钢顶盖喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Cap Nozzle", "钽铪碳化物顶盖喷嘴"),
        Map.entry("Plastic Cap Nozzle", "塑料顶盖喷嘴"),
        Map.entry("Ceramic Funnel", "陶瓷漏斗"),
        Map.entry("Plastic Funnel", "塑料漏斗"),
        Map.entry("Adamantium Funnel", "亚德曼金属漏斗"),
        Map.entry("Stainless Funnel", "不锈钢漏斗"),
        Map.entry("Tungsten Funnel", "钨漏斗"),
        Map.entry("Tantalum Hafnium Carbide Funnel", "钽铪碳化物漏斗"),
        Map.entry("Ceramic Tap", "陶瓷龙头"),
        Map.entry("Plastic Tap", "塑料龙头"),
        Map.entry("Stainless Tap", "不锈钢龙头"),
        Map.entry("Adamantium Tap", "亚德曼金属龙头"),
        Map.entry("Tungsten Tap", "钨龙头"),
        Map.entry("Tantalum Hafnium Carbide Tap", "钽铪碳化物龙头"),
        Map.entry("Ceramic Measuring Pot", "陶瓷量杯"),
        Map.entry("Stainless Measuring Pot", "不锈钢量杯"),
        Map.entry("Tungsten Measuring Pot", "钨量杯"),
        Map.entry("Tantalum Hafnium Carbide Measuring Pot", "钽铪碳化物量杯"),
        Map.entry("Steel Barometer Gas Cylinder", "钢气压计气瓶"),
        Map.entry("Stainless Barometer Gas Cylinder", "不锈钢气压计气瓶"),
        Map.entry("Tungsten Barometer Gas Cylinder", "钨气压计气瓶"),
        Map.entry("Tantalum Hafnium Carbide Barometer Gas Cylinder", "钽铪碳化物气压计气瓶"),
        // Reactor rods.
        Map.entry("Empty Reactor Rod", "空反应堆棒"),
        Map.entry("Neutron Moderator Rod", "中子慢化棒"),
        Map.entry("Neutron Reflector Rod", "中子反射棒"),
        Map.entry("Neutron Absorber Rod", "中子吸收棒"),
        Map.entry("Lithium Breeder Rod", "锂增殖棒"),
        Map.entry("Tritium Enriched Rod", "氚浓缩棒"),
        Map.entry("Thorium-232 Fuel Rod", "钍-232 燃料棒"),
        Map.entry("Thorium-232 Breeder Rod", "钍-232 增殖棒"),
        Map.entry("Uranium-233 Fuel Rod", "铀-233 燃料棒"),
        Map.entry("Uranium-233 Enriched Rod", "铀-233 浓缩棒"),
        Map.entry("Uranium-235 Fuel Rod", "铀-235 燃料棒"),
        Map.entry("Uranium-238 Fuel Rod", "铀-238 燃料棒"),
        Map.entry("Uranium-238 Breeder Rod", "铀-238 增殖棒"),
        Map.entry("Plutonium-239 Fuel Rod", "钚-239 燃料棒"),
        Map.entry("Plutonium-239 Enriched Rod", "钚-239 浓缩棒"),
        Map.entry("Plutonium-241 Fuel Rod", "钚-241 燃料棒"),
        Map.entry("Plutonium-243 Fuel Rod", "钚-243 燃料棒"),
        Map.entry("Plutonium-244 Fuel Rod", "钚-244 燃料棒"),
        Map.entry("Americium-241 Fuel Rod", "镅-241 燃料棒"),
        Map.entry("Americium-245 Fuel Rod", "镅-245 燃料棒"),
        Map.entry("Depleted Thorium-232 Fuel Rod", "乏钍-232 燃料棒"),
        Map.entry("Depleted Uranium-233 Fuel Rod", "乏铀-233 燃料棒"),
        Map.entry("Depleted Uranium-235 Fuel Rod", "乏铀-235 燃料棒"),
        Map.entry("Depleted Uranium-238 Fuel Rod", "乏铀-238 燃料棒"),
        Map.entry("Depleted Plutonium-239 Fuel Rod", "乏钚-239 燃料棒"),
        Map.entry("Depleted Plutonium-241 Fuel Rod", "乏钚-241 燃料棒"),
        Map.entry("Depleted Plutonium-243 Fuel Rod", "乏钚-243 燃料棒"),
        Map.entry("Depleted Plutonium-244 Fuel Rod", "乏钚-244 燃料棒"),
        Map.entry("Depleted Americium-241 Fuel Rod", "乏镅-241 燃料棒"),
        Map.entry("Depleted Americium-245 Fuel Rod", "乏镅-245 燃料棒"),
        Map.entry("Yellorium Fuel Rod", "黄铀燃料棒"),
        Map.entry("Depleted Yellorium Fuel Rod", "乏黄铀燃料棒"),
        Map.entry("Blutonium Fuel Rod", "蓝钚燃料棒"),
        Map.entry("Depleted Blutonium Fuel Rod", "乏蓝钚燃料棒"),
        Map.entry("Cyanite Fuel Rod", "青晶石燃料棒"),
        Map.entry("Depleted Cyanite Fuel Rod", "乏青晶石燃料棒"),
        Map.entry("Ludicrite Fuel Rod", "卢迪矿燃料棒"),
        Map.entry("Depleted Ludicrite Fuel Rod", "乏卢迪矿燃料棒"),
        Map.entry("Naquadah Breeder Rod", "那夸达增殖棒"),
        Map.entry("Enriched Naquadah Fuel Rod", "浓缩那夸达燃料棒"),
        Map.entry("Depleted Enriched Naquadah Fuel Rod", "乏浓缩那夸达燃料棒"),
        Map.entry("Enriched Naquadah Enriched Rod", "浓缩那夸达浓缩棒"),
        Map.entry("Naquadria Fuel Rod", "那夸德里亚燃料棒"),
        Map.entry("Depleted Naquadria Fuel Rod", "乏那夸德里亚燃料棒"),
        // Tiered machines.
        Map.entry("Freezer (T1)", "冷冻机 (T1)"),
        Map.entry("Freezer (T2)", "冷冻机 (T2)"),
        Map.entry("Freezer (T3)", "冷冻机 (T3)"),
        Map.entry("Freezer (T4)", "冷冻机 (T4)"),
        Map.entry("Freezer (T5)", "冷冻机 (T5)"),
        Map.entry("Cryo Mixer (T1)", "低温混合机 (T1)"),
        Map.entry("Cryo Mixer (T2)", "低温混合机 (T2)"),
        Map.entry("Cryo Mixer (T3)", "低温混合机 (T3)"),
        Map.entry("Cryo Mixer (T4)", "低温混合机 (T4)"),
        Map.entry("Cryo Mixer (T5)", "低温混合机 (T5)"),
        Map.entry("Laser Engraver (T1)", "激光雕刻机 (T1)"),
        Map.entry("Laser Engraver (T2)", "激光雕刻机 (T2)"),
        Map.entry("Laser Engraver (T3)", "激光雕刻机 (T3)"),
        Map.entry("Laser Engraver (T4)", "激光雕刻机 (T4)"),
        Map.entry("Laser Engraver (T5)", "激光雕刻机 (T5)"),
        Map.entry("Laser Welder (T1)", "激光焊接机 (T1)"),
        Map.entry("Laser Welder (T2)", "激光焊接机 (T2)"),
        Map.entry("Laser Welder (T3)", "激光焊接机 (T3)"),
        Map.entry("Laser Welder (T4)", "激光焊接机 (T4)"),
        Map.entry("Laser Welder (T5)", "激光焊接机 (T5)"),
        Map.entry("Matter Fabricator (T1)", "物质制造机 (T1)"),
        Map.entry("Matter Fabricator (T2)", "物质制造机 (T2)"),
        Map.entry("Matter Fabricator (T3)", "物质制造机 (T3)"),
        Map.entry("Matter Fabricator (T4)", "物质制造机 (T4)"),
        Map.entry("Matter Fabricator (T5)", "物质制造机 (T5)"),
        Map.entry("Matter Replicator (T1)", "物质复制机 (T1)"),
        Map.entry("Matter Replicator (T2)", "物质复制机 (T2)"),
        Map.entry("Matter Replicator (T3)", "物质复制机 (T3)"),
        Map.entry("Matter Replicator (T4)", "物质复制机 (T4)"),
        Map.entry("Matter Replicator (T5)", "物质复制机 (T5)"),
        Map.entry("Quantum Energizer (T1)", "量子充能器 (T1)"),
        Map.entry("Quantum Energizer (T2)", "量子充能器 (T2)"),
        Map.entry("Quantum Energizer (T3)", "量子充能器 (T3)"),
        Map.entry("Quantum Energizer (T4)", "量子充能器 (T4)"),
        Map.entry("Quantum Energizer (T5)", "量子充能器 (T5)"),
        Map.entry("Molecular Scanner (T3)", "分子扫描仪 (T3)"),
        // Energium crystals and power cells.
        Map.entry("Red Energium Crystal (T0)", "红色能量水晶 (T0)"),
        Map.entry("Red Energium Crystal (T1)", "红色能量水晶 (T1)"),
        Map.entry("Red Energium Crystal (T2)", "红色能量水晶 (T2)"),
        Map.entry("Red Energium Crystal (T3)", "红色能量水晶 (T3)"),
        Map.entry("Red Energium Crystal (T4)", "红色能量水晶 (T4)"),
        Map.entry("Red Energium Crystal (T5)", "红色能量水晶 (T5)"),
        Map.entry("Cyan Energium Crystal (T0)", "青色能量水晶 (T0)"),
        Map.entry("Cyan Energium Crystal (T1)", "青色能量水晶 (T1)"),
        Map.entry("Cyan Energium Crystal (T2)", "青色能量水晶 (T2)"),
        Map.entry("Cyan Energium Crystal (T3)", "青色能量水晶 (T3)"),
        Map.entry("Cyan Energium Crystal (T4)", "青色能量水晶 (T4)"),
        Map.entry("Cyan Energium Crystal (T5)", "青色能量水晶 (T5)"),
        Map.entry("Power Cell (Empty)", "电力电池（空）"),
        Map.entry("Power Cell (Hydrogen)", "电力电池（氢）"),
        Map.entry("Aneutronic Fusion Power Cell (Empty)", "无中子聚变电力电池（空）"),
        Map.entry("Aneutronic Fusion Power Cell (Helium-3)", "无中子聚变电力电池（氦-3）"),
        Map.entry("Zero-Point-Module (ZPM)", "零点模块（ZPM）"),
        Map.entry("ZPM Decharger (Electric)", "ZPM 放电器（电力）"),
        Map.entry("ZPM Decharger (Quantum)", "ZPM 放电器（量子）"),
        Map.entry("Von da Graagg Generator", "冯·达·格拉格发电机"),
        // Large multiblocks.
        Map.entry("Large Crusher", "大型破碎机"),
        Map.entry("Large Shredder", "大型撕碎机"),
        Map.entry("Large Squeezer", "大型挤压机"),
        Map.entry("Large Sluice", "大型洗矿槽"),
        Map.entry("Large Autoclave", "大型高压釜"),
        Map.entry("Large Bathing Vat", "大型浴槽"),
        Map.entry("Large Batch Mixer", "大型间歇混合机"),
        Map.entry("Large Coagulator Array", "大型凝聚器阵列"),
        Map.entry("Large Centrifuge", "大型离心机"),
        Map.entry("Large Fermenter", "大型发酵机"),
        Map.entry("Large Heat Exchanger", "大型热交换机"),
        Map.entry("Large Electrolyzer", "大型电解机"),
        Map.entry("Large Electric Oven", "大型电烤箱"),
        Map.entry("Large Matter Fabricator", "大型物质制造机"),
        Map.entry("Large Copper Coil", "大型铜线圈"),
        Map.entry("Large Iridium Coil", "大型铱线圈"),
        Map.entry("Large Nichrome Coil", "大型镍铬合金线圈"),
        Map.entry("Large Niobium-Titanium Coil", "大型铌钛合金线圈"),
        Map.entry("Large Osmium Coil", "大型元素锇线圈"),
        Map.entry("Large Carborundum Coil", "大型金刚砂线圈"),
        Map.entry("Large Steel Crucible", "大型钢坩埚"),
        Map.entry("Large Invar Crucible", "大型因瓦合金坩埚"),
        Map.entry("Large Stainless Steel Crucible", "大型不锈钢坩埚"),
        Map.entry("Large Titanium Crucible", "大型钛坩埚"),
        Map.entry("Large Tungsten Crucible", "大型钨坩埚"),
        Map.entry("Large Tungstensteel Crucible", "大型钨钢坩埚"),
        Map.entry("Large Adamantium Crucible", "大型亚德曼金属坩埚"),
        Map.entry("Large Tantalum Hafnium Carbide Crucible", "大型钽铪碳化物坩埚"),
        Map.entry("Implosion Compressor", "内爆压缩机"),
        Map.entry("Fusion Reactor", "聚变反应堆"),
        Map.entry("Nuclear Reactor Core (1x1)", "核反应堆堆芯（1×1）"),
        Map.entry("Nuclear Reactor Core (2x2)", "核反应堆堆芯（2×2）"),
        Map.entry("Distillation Tower", "蒸馏塔"),
        Map.entry("Distillation Tower Part", "蒸馏塔部件"),
        Map.entry("Cryo Distillation Tower", "低温蒸馏塔"),
        Map.entry("Lightning Rod", "避雷针"),
        Map.entry("Lightning Rod Electric Output", "避雷针电力输出"),
        // Barrels.
        Map.entry("Wooden Barrel", "木桶"),
        Map.entry("Wooden Barrel (Cheap)", "简陋木桶"),
        Map.entry("Wooden Item Barrel", "木制物品桶"),
        Map.entry("Wooden Item Barrel (Cheap)", "简陋木制物品桶"),
        Map.entry("Greatwood Barrel", "伟木桶"),
        Map.entry("Greatwood Item Barrel", "伟木物品桶"),
        Map.entry("Silverwood Barrel", "银叶木桶"),
        Map.entry("Silverwood Item Barrel", "银叶木物品桶"),
        Map.entry("Livingwood Barrel", "活木桶"),
        Map.entry("Livingwood Item Barrel", "活木物品桶"),
        Map.entry("Dreamwood Barrel", "梦境木桶"),
        Map.entry("Dreamwood Item Barrel", "梦境木物品桶"),
        Map.entry("Ironwood Barrel", "铁木桶"),
        Map.entry("Ironwood Item Barrel", "铁木物品桶"),
        Map.entry("Shimmerwood Barrel", "微光木桶"),
        Map.entry("Shimmerwood Item Barrel", "微光木物品桶"),
        Map.entry("Weedwood Barrel", "杂草木桶"),
        Map.entry("Weedwood Item Barrel", "杂草木物品桶"),
        Map.entry("Skyroot Barrel", "天根木桶"),
        Map.entry("Skyroot Item Barrel", "天根木物品桶"),
        Map.entry("Rainbowood Barrel", "虹木桶"),
        // Bathing, kitchen and workshop machines.
        Map.entry("Autoclave", "高压釜"),
        Map.entry("Bath", "浴槽"),
        Map.entry("Bathing Pot", "浴锅"),
        Map.entry("Bathing Pot Table", "浴锅台"),
        Map.entry("Wooden Bathing Pot", "木制浴锅"),
        Map.entry("Wooden Bathing Pot Table", "木制浴锅台"),
        Map.entry("Coke Oven", "焦炉"),
        Map.entry("Fire Bricks", "耐火砖"),
        Map.entry("Brick Burning Box (Solid)", "砖砌固体燃烧箱"),
        Map.entry("Juicer", "榨汁机"),
        Map.entry("Fermenter", "发酵机"),
        Map.entry("Melter", "熔化炉"),
        Map.entry("Grindstone", "磨石"),
        Map.entry("Mortar", "研钵"),
        Map.entry("Sifting Table", "筛选台"),
        Map.entry("Coagulator", "凝聚器"),
        Map.entry("Generifier", "泛化器"),
        Map.entry("Ceramic Jug", "陶瓷壶"),
        Map.entry("Porcelain Cup", "瓷杯"),
        Map.entry("Ceramic Bowl", "陶瓷碗"),
        Map.entry("Ceramic Bowl Table", "陶瓷碗台"),
        Map.entry("Thermos Can", "保温罐"),
        // Filters and logistics.
        Map.entry("Filter (Items)", "过滤器（物品）"),
        Map.entry("Filter (Fluids)", "过滤器（流体）"),
        Map.entry("Filter (Items & Fluids)", "过滤器（物品与流体）"),
        Map.entry("Filter (Ore-Dictionary Prefixes)", "过滤器（矿辞前缀）"),
        Map.entry("Logistics Core", "物流核心"),
        Map.entry("Logistics Tank", "物流储罐"),
        Map.entry("Logistics Wire", "物流线缆"),
        Map.entry("Inventory Bridge", "物品栏桥"),
        Map.entry("Inventory Extender", "物品栏扩展器"),
        Map.entry("Tank Bridge", "储罐桥"),
        Map.entry("Tank Extender", "储罐扩展器"),
        Map.entry("Inventory and Tank Bridge", "物品栏与储罐桥"),
        Map.entry("Inventory and Tank Extender", "物品栏与储罐扩展器"),
        Map.entry("Universal Bridge", "通用桥"),
        Map.entry("Universal Extender", "通用扩展器"),
        Map.entry("HDD Switch", "HDD 开关"),
        Map.entry("USB Switch", "USB 开关"),
        Map.entry("Storage Inserter", "存储插入器"),
        Map.entry("Ender Garbage Bin", "末影垃圾桶"),
        Map.entry("Ender Garbage Dump", "末影垃圾场"),
        // Wooden transmission family.
        Map.entry("Hand Crank", "手摇曲柄"),
        Map.entry("Huge Wooden Axle", "巨型木轴"),
        Map.entry("Large Wooden Axle", "大型木轴"),
        Map.entry("Medium Wooden Axle", "中型木轴"),
        Map.entry("Small Wooden Axle", "小型木轴"),
        Map.entry("Wooden Rotation Engine", "木制旋转引擎"),
        Map.entry("Wooden Transformer Gearbox", "木制变压器齿轮箱"),
        Map.entry("Custom Wooden Gearbox", "定制木制齿轮箱"),
        // World content and placeables.
        Map.entry("Fluid Spring", "流体泉"),
        Map.entry("Berry Bush", "浆果丛"),
        Map.entry("Universal Plant Pot", "通用花盆"),
        Map.entry("Tapped Maple", "已开孔枫树"),
        Map.entry("Tapped Rainbowood", "已开孔虹木"),
        Map.entry("Bumble Hive", "大黄蜂巢"),
        Map.entry("Bumbliary", "大黄蜂蜂屋"),
        Map.entry("Advanced Bumbliary", "高级大黄蜂蜂屋"),
        // Miniature portals.
        Map.entry("Miniature Aether Portal", "微型天境传送门"),
        Map.entry("Miniature Alfheim Portal", "微型阿尔夫海姆传送门"),
        Map.entry("Miniature Aqua Cavern Dimension Portal", "微型水之洞窟维度传送门"),
        Map.entry("Miniature Atum Portal", "微型阿图姆传送门"),
        Map.entry("Miniature Betweenlands Portal", "微型隙间之地传送门"),
        Map.entry("Miniature Candy Portal", "微型糖果传送门"),
        Map.entry("Miniature Caveland Dimension Portal", "微型洞穴大陆维度传送门"),
        Map.entry("Miniature Cavenia Dimension Portal", "微型卡维尼亚维度传送门"),
        Map.entry("Miniature Cavern Dimension Portal", "微型洞窟维度传送门"),
        Map.entry("Miniature Caveworld Dimension Portal", "微型洞穴世界维度传送门"),
        Map.entry("Miniature Deep Dark Portal", "微型深暗之域传送门"),
        Map.entry("Miniature End Portal", "微型末地传送门"),
        Map.entry("Miniature Enviromine Portal", "微型环境矿穴传送门"),
        Map.entry("Miniature Erebus Portal", "微型冥府传送门"),
        Map.entry("Miniature Last Millenium Portal", "微型最后的千年传送门"),
        Map.entry("Miniature Mining Dimension Portal", "微型采矿维度传送门"),
        Map.entry("Miniature Nether Portal", "微型下界传送门"),
        Map.entry("Miniature Tropics Portal", "微型热带传送门"),
        Map.entry("Miniature Twilight Portal", "微型暮色传送门"),
        // Sensors.
        Map.entry("Progress Sensor", "进度传感器"),
        Map.entry("Tachometer Sensor", "转速计传感器"),
        Map.entry("Thermometer Sensor", "温度计传感器"),
        Map.entry("Chronometer Sensor", "计时器传感器"),
        Map.entry("Geiger Counter Sensor", "盖革计数器传感器"),
        Map.entry("Electrometer Sensor", "电量计传感器"),
        Map.entry("Luminometer Sensor", "光度计传感器"),
        Map.entry("Laser-O-Meter Sensor", "激光计量传感器"),
        Map.entry("Bucket-O-Meter Sensor", "桶计量传感器"),
        Map.entry("Kilo-Bucket-O-Meter Sensor", "千桶计量传感器"),
        Map.entry("Gibbl-O-Meter Sensor", "Gibbl 计量传感器"),
        Map.entry("Kilo-Gibbl-O-Meter Sensor", "千Gibbl 计量传感器"),
        Map.entry("Item-O-Meter Sensor", "物品计量传感器"),
        Map.entry("Fluid-O-Meter Sensor", "流体计量传感器"),
        Map.entry("Stack-O-Meter Sensor", "组计量传感器"),
        Map.entry("Player Counter Sensor", "玩家计数传感器"),
        Map.entry("TPS Sensor", "TPS 传感器"),
        Map.entry("Light Weight-O-Meter Sensor", "轻量计量传感器"),
        Map.entry("Medium Weight-O-Meter Sensor", "中量计量传感器"),
        Map.entry("Heavy Weight-O-Meter Sensor", "重量计量传感器"),
        Map.entry("Super Heavy Weight-O-Meter Sensor", "超重量计量传感器"),
        // Material items, placeables and misc.
        Map.entry("Plastic Canister", "塑料罐"),
        Map.entry("Plastic Storage Box (128)", "塑料储物箱 (128)"),
        Map.entry("Plastic Storage Box (256)", "塑料储物箱 (256)"),
        Map.entry("Plastic Storage Box (512)", "塑料储物箱 (512)"),
        Map.entry("Plastic Storage Box (1024)", "塑料储物箱 (1024)"),
        Map.entry("Mossy Stone Chest", "苔石箱"),
        Map.entry("C-Foam Block", "C 泡沫块"),
        Map.entry("C-Foam Panel", "C 泡沫板"),
        Map.entry("Concrete Panel", "混凝土板"),
        Map.entry("Asphalt Panel", "沥青板"),
        Map.entry("Wooden Panel", "木质板"),
        Map.entry("Wooden Bookshelf", "木书架"),
        Map.entry("Wooden Bottlecrate", "木制瓶架"),
        Map.entry("Greg o'Lantern", "Greg 南瓜灯"),
        Map.entry("Dynamite", "炸药"),
        Map.entry("Strong Dynamite", "强力炸药"),
        Map.entry("Boomstick", "爆破棍"),
        Map.entry("Sandwich", "三明治"),
        Map.entry("Scrap", "碎料"),
        Map.entry("Coin", "硬币"),
        Map.entry("Coinage Mold", "铸币模具"),
        Map.entry("Rope", "绳索"),
        Map.entry("Silk Rope", "丝绳"),
        Map.entry("Steel Rope", "钢丝绳"),
        Map.entry("Vine Rope", "藤绳"),
        Map.entry("Grass Rope", "草绳"),
        Map.entry("Plastic Rope", "塑料绳"),
        Map.entry("Plates", "板材"),
        Map.entry("Ingots", "锭"),
        Map.entry("Gem Plates", "宝石板材"),
        Map.entry("Loot Crate", "战利品箱"),
        Map.entry("Supporter Certificate", "支持者证书"),
        Map.entry("Long Distance Fluid Pipeline Endpoint", "长距离流体管道端点"),
        Map.entry("Long Distance Item Pipeline Endpoint", "长距离物品管道端点"),
        Map.entry("Laser Fiber Wire", "激光光纤线缆"),
        Map.entry("Heat Transmitter", "传热器"),
        Map.entry("Ventilation Unit", "通风装置"),
        Map.entry("Shredder Blades", "撕碎机刀片"),
        Map.entry("Crusher Wheels", "破碎机滚轮"),
        Map.entry("Centrifuge Part", "离心机部件"),
        Map.entry("Sluice Part", "洗矿槽部件"),
        Map.entry("Electrolyzer Part", "电解机部件"),
        Map.entry("Magic Field Absorber", "魔力场吸收器"),
        Map.entry("Bedrock Mining Drill Controller", "基岩采矿钻控制器"),
        Map.entry("Bedrock Mining Drill Head", "基岩采矿钻头"),
        Map.entry("Solar Panel (Germanium)", "太阳能板（锗）"),
        Map.entry("Solar Panel (Silicon)", "太阳能板（硅）"),
        Map.entry("Rock", "岩石"),
        Map.entry("Stick", "木棍"),
        Map.entry("Advanced Button", "高级按钮"),
        Map.entry("Cobalt-60 Fuel Rod", "钴-60 燃料棒"),
        Map.entry("Depleted Cobalt-60 Fuel Rod", "乏钴-60 燃料棒"),
        Map.entry("Control Quadcore Processor Unit", "控制型四核处理器单元"),
        Map.entry("Conversion Quadcore Processor Unit", "转换型四核处理器单元"),
        Map.entry("Logic Quadcore Processor Unit", "逻辑型四核处理器单元"),
        Map.entry("Storage Quadcore Processor Unit", "存储型四核处理器单元"),
        Map.entry("Versatile Quadcore Processor Unit", "通用型四核处理器单元"),
        Map.entry("Dust Funnel", "粉尘漏斗"),
        Map.entry("Netherite Drum", "下界合金鼓"),
        Map.entry("Steel Cap Nozzle", "钢顶盖喷嘴"),
        Map.entry("Tantalum Hafnium Carbide Drum", "钽铪碳化物鼓"),
        Map.entry("Tungsten Cap Nozzle", "钨顶盖喷嘴")
    );

    private static String englishFormPattern(FormCatalogEntry form) {
        String pattern = (form.preMaterial() + "%1$s" + form.postMaterial()).strip();
        return pattern.equals("%1$s") ? "%1$s " + title(form.path()) : pattern;
    }

    /**
     * P12-H05 S3: complete reviewed Simplified Chinese form-name table, keyed by
     * form path. Each value is a full display pattern carrying the {@code %1$s}
     * material placeholder. Every entry keeps the information encoded by the
     * English pre/post modifiers (size, count, quality, host stone) so distinct
     * English templates never collapse into the same Chinese string (the former
     * heuristic dropped those modifiers). Unknown paths abort datagen instead of
     * emitting a placeholder.
     */
    private static final Map<String, String> ZH_CN_FORM_NAMES = Map.<String, String>ofEntries(
        Map.entry("armor", "%1$s·护甲"),
        Map.entry("armor_boots", "%1$s·护甲靴子"),
        Map.entry("armor_chestplate", "%1$s·护甲胸甲"),
        Map.entry("armor_helmet", "%1$s·护甲头盔"),
        Map.entry("armor_leggings", "%1$s·护甲护腿"),
        Map.entry("arrow", "%1$s·箭"),
        Map.entry("arrow_gt_plastic", "轻质%1$s·箭"),
        Map.entry("arrow_gt_wood", "%1$s·箭"),
        Map.entry("battery", "%1$s·电池"),
        Map.entry("battery_singleuse", "%1$s·一次性电池"),
        Map.entry("beam", "%1$s·横梁"),
        Map.entry("billet", "%1$s·坯料"),
        Map.entry("block", "%1$s·方块"),
        Map.entry("block_bamboo", "%1$s·竹块"),
        Map.entry("block_dust", "%1$s·粉块"),
        Map.entry("block_gem", "%1$s·宝石块"),
        Map.entry("block_glass", "%1$s·玻璃块"),
        Map.entry("block_ingot", "%1$s·锭块"),
        Map.entry("block_plate", "%1$s·板块"),
        Map.entry("block_plate_gem", "%1$s·宝石板块"),
        Map.entry("block_raw", "%1$s·粗矿块"),
        Map.entry("block_secondary", "%1$s·副产方块"),
        Map.entry("block_solid", "%1$s·实心块"),
        Map.entry("block_wool", "%1$s·羊毛块"),
        Map.entry("bolt", "%1$s·螺栓"),
        Map.entry("book", "%1$s·书"),
        Map.entry("bottle", "%1$s·瓶"),
        Map.entry("boule_gt", "%1$s·晶球"),
        Map.entry("bucket", "%1$s·桶"),
        Map.entry("bullet_gt_large", "%1$s·大型子弹"),
        Map.entry("bullet_gt_medium", "%1$s·中型子弹"),
        Map.entry("bullet_gt_small", "%1$s·小型子弹"),
        Map.entry("cable_gt01", "%1$s·1x电缆"),
        Map.entry("cable_gt02", "%1$s·2x电缆"),
        Map.entry("cable_gt04", "%1$s·4x电缆"),
        Map.entry("cable_gt08", "%1$s·8x电缆"),
        Map.entry("cable_gt12", "%1$s·12x电缆"),
        Map.entry("capcellcon", "%1$s·胶囊电池容器"),
        Map.entry("capsule", "%1$s·胶囊"),
        Map.entry("casing_machine", "%1$s·机械外壳"),
        Map.entry("casing_machine_dense", "%1$s·致密机械外壳"),
        Map.entry("casing_machine_double", "%1$s·坚固机械外壳"),
        Map.entry("casing_machine_quadruple", "%1$s·强化机械外壳"),
        Map.entry("casing_small", "%1$s·物品外壳"),
        Map.entry("cell", "%1$s·单元"),
        Map.entry("chain", "%1$s·链条"),
        Map.entry("chemtube", "含%1$s的玻璃试管"),
        Map.entry("chunk", "%1$s·碎块"),
        Map.entry("chunk_gt", "%1$s·碎块"),
        Map.entry("circuit", "%1$s·电路"),
        Map.entry("clean_gravel", "%1$s·洁净砂砾"),
        Map.entry("clump", "%1$s·团块"),
        Map.entry("cluster", "自然%1$s矿簇"),
        Map.entry("cobblestone", "%1$s·圆石"),
        Map.entry("compressed", "压缩%1$s"),
        Map.entry("compressed_cobblestone", "%1$s·压缩圆石"),
        Map.entry("compressed_dirt", "%1$s·压缩泥土"),
        Map.entry("compressed_gravel", "%1$s·压缩砂砾"),
        Map.entry("compressed_sand", "%1$s·压缩沙"),
        Map.entry("compressed_stone", "%1$s·压缩石"),
        Map.entry("computer", "%1$s·计算机"),
        Map.entry("craft", "%1$s·合成品"),
        Map.entry("crafting", "%1$s·合成台"),
        Map.entry("crafting_tool", "%1$s·合成工具"),
        Map.entry("crate_gt_dust", "%1$s·粉尘半箱"),
        Map.entry("crate_gt_gem", "%1$s·宝石半箱"),
        Map.entry("crate_gt_ingot", "%1$s·锭半箱"),
        Map.entry("crate_gt_plate", "%1$s·板半箱"),
        Map.entry("crate_gt_plate_gem", "%1$s·宝石板半箱"),
        Map.entry("crate_gt_raw", "%1$s·矿石半箱"),
        Map.entry("crate_gt64_dust", "%1$s·粉尘箱"),
        Map.entry("crate_gt64_gem", "%1$s·宝石箱"),
        Map.entry("crate_gt64_ingot", "%1$s·锭箱"),
        Map.entry("crate_gt64_plate", "%1$s·板箱"),
        Map.entry("crate_gt64_plate_gem", "%1$s·宝石板箱"),
        Map.entry("crate_gt64_raw", "%1$s·矿石箱"),
        Map.entry("crushed", "%1$s·粉碎矿"),
        Map.entry("crushed_centrifuged", "%1$s·精炼粉碎矿"),
        Map.entry("crushed_centrifuged_tiny", "%1$s·微量精炼粉碎矿"),
        Map.entry("crushed_purified", "%1$s·洗净粉碎矿"),
        Map.entry("crushed_purified_tiny", "%1$s·微量洗净粉碎矿"),
        Map.entry("crushed_tiny", "%1$s·微量粉碎矿"),
        Map.entry("crystal", "%1$s·水晶"),
        Map.entry("crystal_pure", "%1$s·纯净水晶"),
        Map.entry("crystalline", "%1$s·晶体"),
        Map.entry("dirty_gravel", "%1$s·污浊砂砾"),
        Map.entry("dust", "%1$s·粉"),
        Map.entry("dust_div72", "%1$s·1/72堆粉"),
        Map.entry("dust_impure", "%1$s·含杂粉"),
        Map.entry("dust_pure", "%1$s·洗净粉"),
        Map.entry("dust_refined", "%1$s·精炼粉"),
        Map.entry("dust_small", "%1$s·小堆粉"),
        Map.entry("dust_tiny", "%1$s·微小堆粉"),
        Map.entry("dye", "%1$s·染料"),
        Map.entry("dye_ceramic", "%1$s·陶瓷染料"),
        Map.entry("dye_mixable", "%1$s·可混染料"),
        Map.entry("fence", "%1$s·栅栏"),
        Map.entry("foil", "%1$s·箔"),
        Map.entry("frame_gt", "%1$s·框架"),
        Map.entry("gear_gt", "%1$s·齿轮"),
        Map.entry("gear_gt_small", "%1$s·小齿轮"),
        Map.entry("gem", "%1$s·宝石"),
        Map.entry("gem_chipped", "%1$s·碎裂宝石"),
        Map.entry("gem_exquisite", "%1$s·极品宝石"),
        Map.entry("gem_flawed", "%1$s·有瑕宝石"),
        Map.entry("gem_flawless", "%1$s·无瑕宝石"),
        Map.entry("gem_legendary", "%1$s·传说宝石"),
        Map.entry("gem_ore", "%1$s·宝石矿石"),
        Map.entry("gem_polished", "%1$s·抛光宝石"),
        Map.entry("gem_raw", "%1$s·粗制宝石"),
        Map.entry("gem_uncut", "%1$s·未切割宝石"),
        Map.entry("glass", "%1$s·玻璃"),
        Map.entry("ingot", "%1$s·锭"),
        Map.entry("ingot_double", "%1$s·双联锭"),
        Map.entry("ingot_hot", "%1$s·热锭"),
        Map.entry("ingot_quadruple", "%1$s·四联锭"),
        Map.entry("ingot_quintuple", "%1$s·五联锭"),
        Map.entry("ingot_triple", "%1$s·三联锭"),
        Map.entry("item", "%1$s·物品"),
        Map.entry("item_secondary", "%1$s·副产物品"),
        Map.entry("lens", "%1$s·透镜"),
        Map.entry("log", "%1$s·原木"),
        Map.entry("minecart_wheels", "%1$s·矿车车轮"),
        Map.entry("nugget", "%1$s·粒"),
        Map.entry("ore", "%1$s·矿石"),
        Map.entry("ore_andesite", "安山岩·%1$s矿石"),
        Map.entry("ore_basalt", "玄武岩·%1$s矿石"),
        Map.entry("ore_bedrock", "基岩·%1$s矿石"),
        Map.entry("ore_betweenstone", "间界石·%1$s矿石"),
        Map.entry("ore_blackgranite", "黑花岗岩·%1$s矿石"),
        Map.entry("ore_blackstone", "黑石·%1$s矿石"),
        Map.entry("ore_blueschist", "蓝片岩·%1$s矿石"),
        Map.entry("ore_callisto", "木卫四·%1$s矿石"),
        Map.entry("ore_ceres", "谷神星·%1$s矿石"),
        Map.entry("ore_darkprismarine", "暗海晶石·%1$s矿石"),
        Map.entry("ore_deadrock", "死岩·%1$s矿石"),
        Map.entry("ore_deepslate", "深板岩·%1$s矿石"),
        Map.entry("ore_deimos", "火卫二·%1$s矿石"),
        Map.entry("ore_dense", "%1$s·致密矿石"),
        Map.entry("ore_diorite", "闪长岩·%1$s矿石"),
        Map.entry("ore_end", "末地·%1$s矿石"),
        Map.entry("ore_endstone", "末地石·%1$s矿石"),
        Map.entry("ore_eris", "阋神星·%1$s矿石"),
        Map.entry("ore_europa", "木卫二·%1$s矿石"),
        Map.entry("ore_ganymede", "木卫三·%1$s矿石"),
        Map.entry("ore_gneiss", "片麻岩·%1$s矿石"),
        Map.entry("ore_gravel", "砂砾·%1$s矿石"),
        Map.entry("ore_grayschist", "灰片岩·%1$s矿石"),
        Map.entry("ore_greenschist", "绿片岩·%1$s矿石"),
        Map.entry("ore_holystone", "圣石·%1$s矿石"),
        Map.entry("ore_iapetus", "土卫八·%1$s矿石"),
        Map.entry("ore_io", "木卫一·%1$s矿石"),
        Map.entry("ore_jupiter", "木星·%1$s矿石"),
        Map.entry("ore_kepler22b", "开普勒22b·%1$s矿石"),
        Map.entry("ore_kimberlite", "金伯利岩·%1$s矿石"),
        Map.entry("ore_komatiite", "科马提岩·%1$s矿石"),
        Map.entry("ore_lightprismarine", "亮海晶石·%1$s矿石"),
        Map.entry("ore_limestone", "石灰岩·%1$s矿石"),
        Map.entry("ore_livingrock", "活石·%1$s矿石"),
        Map.entry("ore_marble", "大理石·%1$s矿石"),
        Map.entry("ore_mars", "火星·%1$s矿石"),
        Map.entry("ore_mercury", "水星·%1$s矿石"),
        Map.entry("ore_moon", "月球·%1$s矿石"),
        Map.entry("ore_mud", "泥土·%1$s矿石"),
        Map.entry("ore_neptune", "海王星·%1$s矿石"),
        Map.entry("ore_nether", "下界·%1$s矿石"),
        Map.entry("ore_netherrack", "下界岩·%1$s矿石"),
        Map.entry("ore_normal", "%1$s·普通矿石"),
        Map.entry("ore_oberon", "天卫四·%1$s矿石"),
        Map.entry("ore_phobos", "火卫一·%1$s矿石"),
        Map.entry("ore_pinkschist", "粉片岩·%1$s矿石"),
        Map.entry("ore_pitstone", "坑石·%1$s矿石"),
        Map.entry("ore_pluto", "冥王星·%1$s矿石"),
        Map.entry("ore_poor", "%1$s·贫矿石"),
        Map.entry("ore_quartzite", "石英岩·%1$s矿石"),
        Map.entry("ore_raw", "%1$s·粗矿石"),
        Map.entry("ore_red_sand", "红沙·%1$s矿石"),
        Map.entry("ore_redgranite", "红花岗岩·%1$s矿石"),
        Map.entry("ore_rhea", "土卫五·%1$s矿石"),
        Map.entry("ore_rich", "%1$s·富矿石"),
        Map.entry("ore_sand", "沙·%1$s矿石"),
        Map.entry("ore_sandstone", "砂岩·%1$s矿石"),
        Map.entry("ore_saturn", "土星·%1$s矿石"),
        Map.entry("ore_shale", "页岩·%1$s矿石"),
        Map.entry("ore_siltstone", "粉砂岩·%1$s矿石"),
        Map.entry("ore_slate", "板岩·%1$s矿石"),
        Map.entry("ore_small", "%1$s·小矿石"),
        Map.entry("ore_space", "太空·%1$s矿石"),
        Map.entry("ore_strangesand", "奇异沙·%1$s矿石"),
        Map.entry("ore_titan", "土卫六·%1$s矿石"),
        Map.entry("ore_titania", "天卫三·%1$s矿石"),
        Map.entry("ore_triton", "海卫一·%1$s矿石"),
        Map.entry("ore_umberstone", "红棕石·%1$s矿石"),
        Map.entry("ore_uranus", "天王星·%1$s矿石"),
        Map.entry("ore_vanillagranite", "花岗岩·%1$s矿石"),
        Map.entry("ore_vanillastone", "石头·%1$s矿石"),
        Map.entry("ore_venus", "金星·%1$s矿石"),
        Map.entry("oreberry", "%1$s·矿浆果"),
        Map.entry("orebush", "%1$s·矿浆果丛"),
        Map.entry("pane_glass", "%1$s·玻璃板"),
        Map.entry("paper", "%1$s·纸"),
        Map.entry("pebbles", "%1$s·卵石"),
        Map.entry("pipe", "%1$s·管道"),
        Map.entry("pipe_huge", "%1$s·巨型管道"),
        Map.entry("pipe_large", "%1$s·大型管道"),
        Map.entry("pipe_medium", "%1$s·中型管道"),
        Map.entry("pipe_nonuple", "%1$s·九联管道"),
        Map.entry("pipe_quadruple", "%1$s·四联管道"),
        Map.entry("pipe_restrictive_huge", "%1$s·巨型限制性管道"),
        Map.entry("pipe_restrictive_large", "%1$s·大型限制性管道"),
        Map.entry("pipe_restrictive_medium", "%1$s·中型限制性管道"),
        Map.entry("pipe_restrictive_small", "%1$s·小型限制性管道"),
        Map.entry("pipe_restrictive_tiny", "%1$s·微型限制性管道"),
        Map.entry("pipe_small", "%1$s·小型管道"),
        Map.entry("pipe_tiny", "%1$s·微型管道"),
        Map.entry("plank", "%1$s·木板"),
        Map.entry("plant_gt_berry", "%1$s·浆果"),
        Map.entry("plant_gt_blossom", "%1$s·花朵"),
        Map.entry("plant_gt_fiber", "生%1$s纤维"),
        Map.entry("plant_gt_twig", "%1$s·细枝"),
        Map.entry("plant_gt_wart", "%1$s·疣"),
        Map.entry("plate", "%1$s·板"),
        Map.entry("plate_curved", "%1$s·弯曲板"),
        Map.entry("plate_dense", "%1$s·致密板"),
        Map.entry("plate_double", "%1$s·双联板"),
        Map.entry("plate_gem", "%1$s·晶化板"),
        Map.entry("plate_gem_tiny", "%1$s·微型晶化板"),
        Map.entry("plate_quadruple", "%1$s·四联板"),
        Map.entry("plate_quintuple", "%1$s·五联板"),
        Map.entry("plate_steamcraft", "%1$s·薄板"),
        Map.entry("plate_tiny", "%1$s·微型板"),
        Map.entry("plate_triple", "%1$s·三联板"),
        Map.entry("rail_gt", "%1$s·轨道"),
        Map.entry("raw_ore_chunk", "%1$s·粗矿碎块"),
        Map.entry("record", "%1$s·唱片"),
        Map.entry("reduced", "%1$s·还原产物"),
        Map.entry("ring", "%1$s·环"),
        Map.entry("rock", "%1$s·岩石"),
        Map.entry("rock_gt", "%1$s·含矿岩石"),
        Map.entry("rotor", "%1$s·转子"),
        Map.entry("round", "%1$s·圆坯"),
        Map.entry("rubble", "%1$s·岩屑"),
        Map.entry("scrap", "%1$s·碎料"),
        Map.entry("scrap_gt", "%1$s·碎料"),
        Map.entry("scraps", "%1$s·碎片"),
        Map.entry("screw", "%1$s·螺丝"),
        Map.entry("sheet_gt", "%1$s·板材"),
        Map.entry("slab", "%1$s·台阶"),
        Map.entry("spring", "%1$s·弹簧"),
        Map.entry("spring_small", "%1$s·小弹簧"),
        Map.entry("stained_clay", "%1$s·染色黏土"),
        Map.entry("stair", "%1$s·楼梯"),
        Map.entry("stick", "%1$s·杆"),
        Map.entry("stick_long", "%1$s·长杆"),
        Map.entry("stone", "%1$s·石"),
        Map.entry("stone_bricks", "%1$s·石砖"),
        Map.entry("stone_chiseled", "%1$s·錾制石"),
        Map.entry("stone_cobble", "%1$s·碎石"),
        Map.entry("stone_cracked", "%1$s·开裂石"),
        Map.entry("stone_mossy", "%1$s·生苔石"),
        Map.entry("stone_mossy_bricks", "%1$s·生苔石砖"),
        Map.entry("stone_polished", "%1$s·磨制石"),
        Map.entry("stone_smooth", "%1$s·平滑石"),
        Map.entry("tool", "%1$s·工具"),
        Map.entry("tool_axe", "%1$s·斧"),
        Map.entry("tool_hoe", "%1$s·锄"),
        Map.entry("tool_pickaxe", "%1$s·镐"),
        Map.entry("tool_shears", "%1$s·剪刀"),
        Map.entry("tool_shovel", "%1$s·锹"),
        Map.entry("tool_sword", "%1$s·剑"),
        Map.entry("tool_head_arrow", "%1$s·箭头"),
        Map.entry("tool_head_axe", "%1$s·斧头"),
        Map.entry("tool_head_axe_double", "%1$s·双面斧头"),
        Map.entry("tool_head_builderwand", "%1$s·建造魔杖帽"),
        Map.entry("tool_head_buzz_saw", "%1$s·电锯锯片"),
        Map.entry("tool_head_chainsaw", "%1$s·链锯头"),
        Map.entry("tool_head_chisel", "%1$s·凿头"),
        Map.entry("tool_head_construction_pickaxe", "%1$s·建筑镐头"),
        Map.entry("tool_head_drill", "%1$s·钻头"),
        Map.entry("tool_head_file", "%1$s·锉刀头"),
        Map.entry("tool_head_hammer", "%1$s·锤头"),
        Map.entry("tool_head_hoe", "%1$s·锄头"),
        Map.entry("tool_head_pickaxe", "%1$s·镐头"),
        Map.entry("tool_head_pickaxe_gem", "%1$s·宝石镶尖镐头"),
        Map.entry("tool_head_plow", "%1$s·犁头"),
        Map.entry("tool_head_raw_arrow", "%1$s·毛坯箭头"),
        Map.entry("tool_head_raw_axe", "%1$s·毛坯斧头"),
        Map.entry("tool_head_raw_axe_double", "%1$s·毛坯双面斧头"),
        Map.entry("tool_head_raw_chisel", "%1$s·毛坯凿头"),
        Map.entry("tool_head_raw_hoe", "%1$s·毛坯锄头"),
        Map.entry("tool_head_raw_pickaxe", "%1$s·毛坯镐头"),
        Map.entry("tool_head_raw_plow", "%1$s·毛坯犁头"),
        Map.entry("tool_head_raw_saw", "%1$s·毛坯锯片"),
        Map.entry("tool_head_raw_sense", "%1$s·毛坯感应刃"),
        Map.entry("tool_head_raw_shovel", "%1$s·毛坯锹头"),
        Map.entry("tool_head_raw_spade", "%1$s·毛坯铲头"),
        Map.entry("tool_head_raw_sword", "%1$s·毛坯剑刃"),
        Map.entry("tool_head_raw_universal_spade", "%1$s·毛坯万能铲头"),
        Map.entry("tool_head_saw", "%1$s·锯片"),
        Map.entry("tool_head_screwdriver", "%1$s·螺丝刀头"),
        Map.entry("tool_head_sense", "%1$s·感应刃"),
        Map.entry("tool_head_shovel", "%1$s·锹头"),
        Map.entry("tool_head_spade", "%1$s·铲头"),
        Map.entry("tool_head_sword", "%1$s·剑刃"),
        Map.entry("tool_head_universal_spade", "%1$s·万能铲头"),
        Map.entry("tool_head_wrench", "%1$s·扳手头"),
        Map.entry("tree", "%1$s·树"),
        Map.entry("tree_leaves", "%1$s·树叶"),
        Map.entry("tree_sapling", "%1$s·树苗"),
        Map.entry("wire_fine", "%1$s·细线材"),
        Map.entry("wire_gt01", "%1$s·1x线材"),
        Map.entry("wire_gt02", "%1$s·2x线材"),
        Map.entry("wire_gt03", "%1$s·3x线材"),
        Map.entry("wire_gt04", "%1$s·4x线材"),
        Map.entry("wire_gt05", "%1$s·5x线材"),
        Map.entry("wire_gt06", "%1$s·6x线材"),
        Map.entry("wire_gt07", "%1$s·7x线材"),
        Map.entry("wire_gt08", "%1$s·8x线材"),
        Map.entry("wire_gt09", "%1$s·9x线材"),
        Map.entry("wire_gt10", "%1$s·10x线材"),
        Map.entry("wire_gt11", "%1$s·11x线材"),
        Map.entry("wire_gt12", "%1$s·12x线材"),
        Map.entry("wire_gt13", "%1$s·13x线材"),
        Map.entry("wire_gt14", "%1$s·14x线材"),
        Map.entry("wire_gt15", "%1$s·15x线材"),
        Map.entry("wire_gt16", "%1$s·16x线材")
    );

    private static String chineseFormPattern(FormCatalogEntry form) {
        String pattern = ZH_CN_FORM_NAMES.get(form.path());
        if (pattern == null) {
            throw new IllegalStateException(
                "Missing Simplified Chinese form name review entry: " + form.path()
            );
        }
        return pattern;
    }

    /**
     * Single broad table of Simplified Chinese material display names, keyed by
     * T120 material path (material.* catalog translation path). Unknown paths
     * fall back to the English oreDictionaryName via
     * {@link #chineseMaterialName(String, String)}.
     *
     * Reviewed together with {@link #ZH_CN_FORM_REVIEWED_MATERIAL_NAMES}:
     * the curated table below is a strict key subset of this map except for
     * four deliberately preserved terminology drifts (listed on that map).
     */
    private static final Map<String, String> ZH_CN_MATERIAL_NAMES = Map.<String, String>ofEntries(
            Map.entry("copper", "铜"),
            Map.entry("iron", "铁"),
            Map.entry("gold", "金"),
            Map.entry("tin", "锡"),
            Map.entry("bronze", "青铜"),
            Map.entry("silver", "银"),
            Map.entry("lead", "铅"),
            Map.entry("zinc", "锌"),
            Map.entry("nickel", "镍"),
            Map.entry("aluminium", "铝"),
            Map.entry("tungsten", "钨"),
            Map.entry("titanium", "钛"),
            Map.entry("platinum", "铂"),
            Map.entry("water", "水"),
            Map.entry("steam", "蒸汽"),
            Map.entry("wood", "木材"),
            Map.entry("stone", "石头"),
            Map.entry("diamond", "钻石"),
            Map.entry("emerald", "绿宝石"),
            // T127H-TERMS batch 1: first 214 reviewed Simplified Chinese
            // material terms (elements/isotopes, compounds, alloys, minerals,
            // rocks, woods, foods, fuels) - part of the 1354-entry zh==en
            // backlog; remaining ~1140 follow in rolling batches.
            // Superheavy elements without BMP glyphs stay on the English
            // fallback until a font-safe policy exists (T127H review).
            Map.entry("acacia", "金合欢木"),
            Map.entry("actinium", "锕"),
            Map.entry("alder", "桤木"),
            Map.entry("alexandrite", "变石"),
            Map.entry("almond", "杏仁"),
            Map.entry("alumina", "氧化铝"),
            Map.entry("aluminium_alloy", "铝合金"),
            Map.entry("aluminium_brass", "铝黄铜"),
            Map.entry("aluminium_fluoride", "氟化铝"),
            Map.entry("aluminium_hydroxide", "氢氧化铝"),
            Map.entry("alunite", "明矾石"),
            Map.entry("amazonite", "天河石"),
            Map.entry("americium", "镅"),
            Map.entry("americium_241", "镅-241"),
            Map.entry("americium_242", "镅-242"),
            Map.entry("ammonia", "氨"),
            Map.entry("ancient_debris", "远古残骸"),
            Map.entry("andesite", "安山岩"),
            Map.entry("annealed_copper", "退火铜"),
            Map.entry("anthracite", "无烟煤"),
            Map.entry("antimony", "锑"),
            Map.entry("applewood", "苹果木"),
            Map.entry("aqua_regia", "王水"),
            Map.entry("argon", "氩"),
            Map.entry("arsenic", "砷"),
            Map.entry("arsenic_bronze", "砷青铜"),
            Map.entry("arsenic_copper", "砷铜"),
            Map.entry("ashes", "灰烬"),
            Map.entry("ashwood", "白蜡木"),
            Map.entry("aspen", "山杨木"),
            Map.entry("astatine", "砹"),
            Map.entry("azurite", "蓝铜矿"),
            Map.entry("balsa", "轻木"),
            Map.entry("bamboo", "竹子"),
            Map.entry("baobab", "猴面包树木"),
            Map.entry("barite", "重晶石"),
            Map.entry("barium", "钡"),
            Map.entry("bark", "树皮"),
            Map.entry("barley", "大麦"),
            Map.entry("basalt", "玄武岩"),
            Map.entry("basaltic_mineral_sand", "玄武质矿物砂"),
            Map.entry("bastnasite", "氟碳铈矿"),
            Map.entry("battery_alloy", "蓄电池合金"),
            Map.entry("bedrock", "基岩"),
            Map.entry("beech", "山毛榉木"),
            Map.entry("bentonite", "膨润土"),
            Map.entry("berkelium", "锫"),
            Map.entry("beryllium", "铍"),
            Map.entry("beryllium_7", "铍-7"),
            Map.entry("beryllium_8", "铍-8"),
            Map.entry("bio_fuel", "生物燃料"),
            Map.entry("biomass", "生物质"),
            Map.entry("biotite", "黑云母"),
            Map.entry("birch", "白桦木"),
            Map.entry("bischofite", "水氯镁石"),
            Map.entry("bismuth_bronze", "铋青铜"),
            Map.entry("bixbite", "红绿柱石"),
            Map.entry("black_aventurine", "黑砂金石"),
            Map.entry("black_bronze", "黑青铜"),
            Map.entry("black_end_sand", "黑色末地沙"),
            Map.entry("black_fluorite", "黑萤石"),
            Map.entry("black_steel", "黑钢"),
            Map.entry("blackstone", "黑石"),
            Map.entry("blue_alloy", "蓝合金"),
            Map.entry("blue_aventurine", "蓝砂金石"),
            Map.entry("blue_fluorite", "蓝萤石"),
            Map.entry("blue_jasper", "蓝碧玉"),
            Map.entry("blue_steel", "蓝钢"),
            Map.entry("blueschist", "蓝片岩"),
            Map.entry("bone", "骨头"),
            Map.entry("boron", "硼"),
            Map.entry("boron_11", "硼-11"),
            Map.entry("boxwood", "黄杨木"),
            Map.entry("brass", "黄铜"),
            Map.entry("brazilwood", "苏木"),
            Map.entry("bromargyrite", "溴银矿"),
            Map.entry("bromine", "溴"),
            Map.entry("brown_aventurine", "棕砂金石"),
            Map.entry("butane", "丁烷"),
            Map.entry("butter", "黄油"),
            Map.entry("butternutwood", "灰胡桃木"),
            Map.entry("cadmium", "镉"),
            Map.entry("caesium", "铯"),
            Map.entry("calcite", "方解石"),
            Map.entry("calcium", "钙"),
            Map.entry("calcium_carbonate", "碳酸钙"),
            Map.entry("calcium_chloride", "氯化钙"),
            Map.entry("calcium_sulfate", "硫酸钙"),
            Map.entry("californium", "锎"),
            Map.entry("carbon", "碳"),
            Map.entry("carbon_13", "碳-13"),
            Map.entry("carbon_14", "碳-14"),
            Map.entry("carbon_dioxide", "二氧化碳"),
            Map.entry("carbon_monoxide", "一氧化碳"),
            Map.entry("carbon_trioxide", "三氧化碳"),
            Map.entry("cast_iron", "铸铁"),
            Map.entry("cedar", "雪松木"),
            Map.entry("celestine", "天青石"),
            Map.entry("ceramic", "陶瓷"),
            Map.entry("cerium", "铈"),
            Map.entry("chalk", "白垩"),
            Map.entry("charcoal", "木炭"),
            Map.entry("cheese", "奶酪"),
            Map.entry("cherrywood", "樱桃木"),
            Map.entry("chert", "燧石岩"),
            Map.entry("chestnutwood", "栗木"),
            Map.entry("chili", "辣椒"),
            Map.entry("chlorine", "氯"),
            Map.entry("chloroauric_acid", "氯金酸"),
            Map.entry("chloroplatinic_acid", "氯铂酸"),
            Map.entry("chocolate", "巧克力"),
            Map.entry("chromium", "铬"),
            Map.entry("chromium_dioxide", "二氧化铬"),
            Map.entry("cinnamon", "肉桂"),
            Map.entry("cinnamonwood", "肉桂木"),
            Map.entry("citruswood", "柑橘木"),
            Map.entry("clay", "黏土"),
            Map.entry("clay_brick", "黏土砖"),
            Map.entry("cobalt", "钴"),
            Map.entry("cobalt_60", "钴-60"),
            Map.entry("cobalt_brass", "钴黄铜"),
            Map.entry("cocoa", "可可"),
            Map.entry("cocobolowood", "黄檀木"),
            Map.entry("coconutwood", "椰木"),
            Map.entry("coffee", "咖啡"),
            Map.entry("concrete", "混凝土"),
            Map.entry("constantan", "康铜"),
            Map.entry("corn", "玉米"),
            Map.entry("creosote", "杂酚油"),
            Map.entry("crude_oil", "原油"),
            Map.entry("cryolite", "冰晶石"),
            Map.entry("curium", "锔"),
            Map.entry("curry", "咖喱"),
            Map.entry("cypress", "柏木"),
            Map.entry("dacite", "英安岩"),
            Map.entry("damascus_steel", "大马士革钢"),
            Map.entry("dark_ashes", "暗色灰烬"),
            Map.entry("dark_matter", "暗物质"),
            Map.entry("dark_oak", "深色橡木"),
            Map.entry("datolite", "硅钙硼石"),
            Map.entry("deepslate", "深板岩"),
            Map.entry("deuterium", "氘"),
            Map.entry("diatomite", "硅藻土"),
            Map.entry("diesel", "柴油"),
            Map.entry("dioptase", "透视石"),
            Map.entry("diorite", "闪长岩"),
            Map.entry("disulfuric_acid", "二硫酸"),
            Map.entry("dolomite", "白云石"),
            Map.entry("douglas_fir", "花旗松木"),
            Map.entry("duralumin", "硬铝"),
            Map.entry("dynamite", "炸药"),
            Map.entry("dysprosium", "镝"),
            Map.entry("ebony", "乌木"),
            Map.entry("eclogite", "榴辉岩"),
            Map.entry("einsteinium", "锿"),
            Map.entry("electrical_steel", "电工钢"),
            Map.entry("electron", "电子"),
            Map.entry("electrum", "琥珀金"),
            Map.entry("elm", "榆木"),
            Map.entry("emery", "刚玉砂"),
            Map.entry("endstone", "末地石"),
            Map.entry("epidote", "绿帘石"),
            Map.entry("erbium", "铒"),
            Map.entry("ethanol", "乙醇"),
            Map.entry("europium", "铕"),
            Map.entry("fermium", "镄"),
            Map.entry("ferric_chloride", "氯化铁"),
            Map.entry("ferric_oxyhydroxide", "羟基氧化铁"),
            Map.entry("ferrous_chloride", "氯化亚铁"),
            Map.entry("fish_oil", "鱼油"),
            Map.entry("flint", "燧石"),
            Map.entry("fluorine", "氟"),
            Map.entry("fluorite", "萤石"),
            Map.entry("francium", "钫"),
            Map.entry("fresh_water", "淡水"),
            Map.entry("fuel", "燃料"),
            Map.entry("gabbro", "辉长岩"),
            Map.entry("gadolinium", "钆"),
            Map.entry("gallium", "镓"),
            Map.entry("garnet_sand", "石榴石砂"),
            Map.entry("germanium", "锗"),
            Map.entry("glass", "玻璃"),
            Map.entry("glycerol", "甘油"),
            Map.entry("gneiss", "片麻岩"),
            Map.entry("gold_198", "金-198"),
            Map.entry("hafnium", "铪"),
            Map.entry("helium", "氦"),
            Map.entry("holmium", "钬"),
            Map.entry("hydrogen", "氢"),
            Map.entry("indium", "铟"),
            Map.entry("iodine", "碘"),
            Map.entry("jade", "玉"),
            Map.entry("junglewood", "丛林木"),
            Map.entry("kanthal", "铁铬铝合金"),
            Map.entry("kaolinite", "高岭石"),
            Map.entry("kapok", "木棉"),
            Map.entry("kerosine", "煤油"),
            Map.entry("kimberlite", "金伯利岩"),
            Map.entry("komatiite", "科马提岩"),
            Map.entry("krypton", "氪"),
            Map.entry("kyanite", "蓝晶石"),
            Map.entry("larch", "落叶松木"),
            Map.entry("latex", "乳胶"),
            Map.entry("lava", "熔岩"),
            Map.entry("lawrencium", "铹"),
            Map.entry("lazurite", "青金石"),
            Map.entry("leather", "皮革"),
            Map.entry("licorice", "甘草"),
            Map.entry("lignite", "褐煤"),
            Map.entry("lignite_coke", "褐煤焦"),
            Map.entry("limestone", "石灰岩"),
            Map.entry("limewood", "椴木"),
            Map.entry("lin_oil", "亚麻籽油"),
            Map.entry("lithium", "锂"),
            Map.entry("lithium_6", "锂-6"),
            // T127H-TERMS batch 2: 300 more reviewed terms - priority 1
            // ores/minerals (garnet family, tungstates, gem color
            // variants, vitriols), priority 2 petrology (schists,
            // greywacke, rhyolite, planet rocks), priority 3 chemical
            // intermediates, elements and isotopes (uranium/plutonium
            // families, rare earths; BMP glyphs only). Backlog 1140 -> 840.
            Map.entry("almandine", "铁铝榴石"),
            Map.entry("amber", "琥珀"),
            Map.entry("amethyst", "紫水晶"),
            Map.entry("andradite", "钙铁榴石"),
            Map.entry("apatite", "磷灰石"),
            Map.entry("aquamarine", "海蓝宝石"),
            Map.entry("arsenopyrite", "砷黄铁矿"),
            Map.entry("balas_ruby", "巴拉斯红宝石"),
            Map.entry("bauxite", "铝土矿"),
            Map.entry("black_vitriol", "黑矾"),
            Map.entry("blue_diamond", "蓝钻石"),
            Map.entry("blue_phosphorus", "蓝磷"),
            Map.entry("blue_sapphire", "蓝宝石"),
            Map.entry("blue_vitriol", "蓝矾"),
            Map.entry("borax", "硼砂"),
            Map.entry("carborundum", "金刚砂"),
            Map.entry("cassiterite", "锡石"),
            Map.entry("cat_s_eye", "猫眼石"),
            Map.entry("chalcopyrite", "黄铜矿"),
            Map.entry("chromite", "铬铁矿"),
            Map.entry("cinnabar", "朱砂"),
            Map.entry("cobalt_hexahydrate", "六水合钴"),
            Map.entry("cobaltite", "辉钴矿"),
            Map.entry("coltan", "钶钽铁矿"),
            Map.entry("columbite", "铌铁矿"),
            Map.entry("cooperite", "硫铂矿"),
            Map.entry("copernicium", "鎶"),
            Map.entry("cyan_vitriol", "青矾"),
            Map.entry("dominican_amber", "多米尼加琥珀"),
            Map.entry("ethylene", "乙烯"),
            Map.entry("eudialyte", "异性石"),
            Map.entry("ferberite", "铁钨矿"),
            Map.entry("galena", "方铅矿"),
            Map.entry("garnierite", "硅镁镍矿"),
            Map.entry("glauconite", "海绿石"),
            Map.entry("glue", "胶水"),
            Map.entry("golden_amber", "金色琥珀"),
            Map.entry("goshenite", "透绿柱石"),
            Map.entry("granite", "花岗岩"),
            Map.entry("granite_black", "黑花岗岩"),
            Map.entry("granite_red", "红花岗岩"),
            Map.entry("granitic_mineral_sand", "花岗质矿物砂"),
            Map.entry("graphene", "石墨烯"),
            Map.entry("graphite", "石墨"),
            Map.entry("gray_vitriol", "灰矾"),
            Map.entry("grayschist", "灰片岩"),
            Map.entry("green_aventurine", "绿砂金石"),
            Map.entry("green_diamond", "绿钻石"),
            Map.entry("green_fluorite", "绿萤石"),
            Map.entry("green_jasper", "绿碧玉"),
            Map.entry("green_sapphire", "绿色蓝宝石"),
            Map.entry("green_vitriol", "绿矾"),
            Map.entry("greenschist", "绿片岩"),
            Map.entry("greenstone", "绿岩"),
            Map.entry("greywacke", "杂砂岩"),
            Map.entry("grossular", "钙铝榴石"),
            Map.entry("gunpowder", "火药"),
            Map.entry("hawk_s_eye", "鹰眼石"),
            Map.entry("heavy_water", "重水"),
            Map.entry("heliodor", "金绿柱石"),
            Map.entry("hexafluorosilicic_acid", "氟硅酸"),
            Map.entry("holy_water", "圣水"),
            Map.entry("honey", "蜂蜜"),
            Map.entry("huebnerite", "锰钨矿"),
            Map.entry("hydrochloric_acid", "盐酸"),
            Map.entry("hydrogen_fluoride", "氟化氢"),
            Map.entry("hydrogen_peroxide", "过氧化氢"),
            Map.entry("hydrosulfuric_acid", "氢硫酸"),
            Map.entry("ice", "冰"),
            Map.entry("ilmenite", "钛铁矿"),
            Map.entry("invar", "因瓦合金"),
            Map.entry("iridium", "铱"),
            Map.entry("kesterite", "锌黄锡矿"),
            Map.entry("lanthanium", "镧"),
            Map.entry("lapis", "青金岩"),
            Map.entry("lepidolite", "锂云母"),
            Map.entry("lithium_chlorate", "氯酸锂"),
            Map.entry("lithium_chloride", "氯化锂"),
            Map.entry("lithium_hydroxide", "氢氧化锂"),
            Map.entry("lithium_oxide", "氧化锂"),
            Map.entry("lithium_perchlorate", "高氯酸锂"),
            Map.entry("lonsdaleite", "朗斯代尔石"),
            Map.entry("lutetium", "镥"),
            Map.entry("magenta_fluorite", "品红萤石"),
            Map.entry("magnalium", "铝镁合金"),
            Map.entry("magnesium", "镁"),
            Map.entry("magnesium_carbonate", "碳酸镁"),
            Map.entry("magnesium_chloride", "氯化镁"),
            Map.entry("magnetite", "磁铁矿"),
            Map.entry("malachite", "孔雀石"),
            Map.entry("manganese", "锰"),
            Map.entry("manganese_chloride", "氯化锰"),
            Map.entry("marble", "大理石"),
            Map.entry("mars_sand", "火星沙"),
            Map.entry("mars_stone", "火星岩石"),
            Map.entry("martian_vitriol", "火星矾"),
            Map.entry("maxixe", "马克西绿柱石"),
            Map.entry("mercury", "汞"),
            Map.entry("methane", "甲烷"),
            Map.entry("methane_ice", "甲烷冰"),
            Map.entry("mica", "云母"),
            Map.entry("migmatite", "混合岩"),
            Map.entry("milk", "牛奶"),
            Map.entry("milky_quartz", "乳石英"),
            Map.entry("mirabilite", "芒硝"),
            Map.entry("molybdenite", "辉钼矿"),
            Map.entry("molybdenum", "钼"),
            Map.entry("monazite", "独居石"),
            Map.entry("moon_stone", "月球岩石"),
            Map.entry("moonstone", "月长石"),
            Map.entry("morganite", "摩根石"),
            Map.entry("neon", "氖"),
            Map.entry("neptunium", "镎"),
            Map.entry("nether_brick", "下界砖"),
            Map.entry("netherrack", "下界岩"),
            Map.entry("nichrome", "镍铬合金"),
            Map.entry("niobium", "铌"),
            Map.entry("niter", "硝石"),
            Map.entry("nitric_acid", "硝酸"),
            Map.entry("nitrogen", "氮"),
            Map.entry("nitrogen_dioxide", "二氧化氮"),
            Map.entry("nitrogen_monoxide", "一氧化氮"),
            Map.entry("obsidian", "黑曜石"),
            Map.entry("ocean_jasper", "海洋碧玉"),
            Map.entry("oil", "油"),
            Map.entry("oil_sand", "油砂"),
            Map.entry("oil_shale", "油页岩"),
            Map.entry("opal", "蛋白石"),
            Map.entry("orange_fluorite", "橙萤石"),
            Map.entry("orange_sapphire", "橙色蓝宝石"),
            Map.entry("osmiridium", "锇铱合金"),
            Map.entry("oxygen", "氧"),
            Map.entry("palladium", "钯"),
            Map.entry("palygorskite", "坡缕石"),
            Map.entry("paper", "纸"),
            Map.entry("peat", "泥炭"),
            Map.entry("pentlandite", "镍黄铁矿"),
            Map.entry("perlite", "珍珠岩"),
            Map.entry("petrol", "汽油"),
            Map.entry("petroleum_coke", "石油焦"),
            Map.entry("phosphate", "磷酸盐"),
            Map.entry("phosphorite", "磷块岩"),
            Map.entry("phosphorus", "磷"),
            Map.entry("pinalite", "皮纳尔矿"),
            Map.entry("pink_diamond", "粉红钻石"),
            Map.entry("pink_fluorite", "粉红萤石"),
            Map.entry("pink_vitriol", "粉矾"),
            Map.entry("pinkschist", "粉红片岩"),
            Map.entry("pitchblende", "沥青铀矿"),
            Map.entry("plutonium", "钚"),
            Map.entry("plutonium_238", "钚-238"),
            Map.entry("plutonium_239", "钚-239"),
            Map.entry("plutonium_240", "钚-240"),
            Map.entry("plutonium_241", "钚-241"),
            Map.entry("plutonium_243", "钚-243"),
            Map.entry("pollucite", "铯榴石"),
            Map.entry("polonium", "钋"),
            Map.entry("potassium", "钾"),
            Map.entry("powellite", "钼钙矿"),
            Map.entry("praseodymium", "镨"),
            Map.entry("promethium", "钷"),
            Map.entry("propane", "丙烷"),
            Map.entry("propylene", "丙烯"),
            Map.entry("protactinium", "镤"),
            Map.entry("pumice", "浮石"),
            Map.entry("purple_alloy", "紫色合金"),
            Map.entry("purple_diamond", "紫钻石"),
            Map.entry("purple_sapphire", "紫色蓝宝石"),
            Map.entry("pyrite", "黄铁矿"),
            Map.entry("pyrolusite", "软锰矿"),
            Map.entry("pyrope", "镁铝榴石"),
            Map.entry("quartz_sand", "石英砂"),
            Map.entry("quartzite", "石英岩"),
            Map.entry("quicklime", "生石灰"),
            Map.entry("radium", "镭"),
            Map.entry("radon", "氡"),
            Map.entry("rainforest_jasper", "雨林碧玉"),
            Map.entry("realgar", "雄黄"),
            Map.entry("red_alloy", "红色合金"),
            Map.entry("red_aventurine", "红砂金石"),
            Map.entry("red_diamond", "红钻石"),
            Map.entry("red_fluorite", "红萤石"),
            Map.entry("red_jasper", "红碧玉"),
            Map.entry("red_phosphorus", "红磷"),
            Map.entry("red_sand", "红沙"),
            Map.entry("red_vitriol", "红矾"),
            Map.entry("redrock", "红岩"),
            Map.entry("rhenium", "铼"),
            Map.entry("rhodium", "铑"),
            Map.entry("rhyolite", "流纹岩"),
            Map.entry("rose_gold", "玫瑰金"),
            Map.entry("rubber", "橡胶"),
            Map.entry("rubidium", "铷"),
            Map.entry("ruby", "红宝石"),
            Map.entry("russellite", "铋钨矿"),
            Map.entry("ruthenium", "钌"),
            Map.entry("rutile", "金红石"),
            // R2: legacy MT.java L1143 SaltWater (NaCl, alias Brine) vs
            // L1160 SaltedWater (KCl) are DIFFERENT fluids - distinct names.
            Map.entry("salted_water", "钾盐水"),
            Map.entry("saltwater", "盐水"),
            Map.entry("samarium", "钐"),
            Map.entry("sand", "沙"),
            Map.entry("sapphire", "纯蓝宝石"),
            Map.entry("scandium", "钪"),
            Map.entry("scheelite", "白钨矿"),
            Map.entry("selenium", "硒"),
            Map.entry("semiheavy_water", "半重水"),
            Map.entry("shale", "页岩"),
            Map.entry("silicon", "硅"),
            Map.entry("silicon_dioxide", "二氧化硅"),
            Map.entry("siltstone", "粉砂岩"),
            Map.entry("silver_iodide", "碘化银"),
            Map.entry("slate", "板岩"),
            Map.entry("smithsonite", "菱锌矿"),
            Map.entry("smokey_quartz", "烟晶"),
            Map.entry("snow", "雪"),
            Map.entry("sodalite", "方钠石"),
            Map.entry("sodium", "钠"),
            Map.entry("sodium_aluminate", "铝酸钠"),
            Map.entry("sodium_bisulfate", "硫酸氢钠"),
            Map.entry("sodium_carbonate", "碳酸钠"),
            Map.entry("sodium_fluoride", "氟化钠"),
            Map.entry("sodium_hydrogencarbonate", "碳酸氢钠"),
            Map.entry("sodium_hydroxide", "氢氧化钠"),
            Map.entry("sodium_nitrate", "硝酸钠"),
            Map.entry("sodium_persulfate", "过硫酸钠"),
            Map.entry("sodium_pyrosulfate", "焦硫酸钠"),
            Map.entry("sodium_sulfate", "硫酸钠"),
            Map.entry("sodium_sulfide", "硫化钠"),
            Map.entry("sodium_sulfite", "亚硫酸钠"),
            Map.entry("soldering_alloy", "焊料合金"),
            Map.entry("soulsand", "灵魂沙"),
            Map.entry("spessartine", "锰铝榴石"),
            Map.entry("sphalerite", "闪锌矿"),
            Map.entry("spinel", "尖晶石"),
            Map.entry("spodumene", "锂辉石"),
            Map.entry("stainless_steel", "不锈钢"),
            Map.entry("stannite", "黄锡矿"),
            Map.entry("steel", "钢"),
            Map.entry("sterling_silver", "925银"),
            Map.entry("stibnite", "辉锑矿"),
            Map.entry("strontium", "锶"),
            Map.entry("sugar", "糖"),
            Map.entry("sulfur_dioxide", "二氧化硫"),
            Map.entry("sulfur_trioxide", "三氧化硫"),
            Map.entry("sulfuric_acid", "硫酸"),
            Map.entry("sunstone", "日长石"),
            Map.entry("sylvite", "钾盐"),
            Map.entry("tallow", "牛脂"),
            Map.entry("tantalite", "钽铁矿"),
            Map.entry("tantalum", "钽"),
            Map.entry("tanzanite", "坦桑石"),
            Map.entry("technetium", "锝"),
            Map.entry("tellurium", "碲"),
            Map.entry("terbium", "铽"),
            Map.entry("tetrahedrite", "黝铜矿"),
            Map.entry("thallium", "铊"),
            Map.entry("thorium", "钍"),
            Map.entry("thulium", "铥"),
            Map.entry("tiger_eye", "虎眼石"),
            Map.entry("tiger_iron", "虎铁石"),
            Map.entry("tin_alloy", "锡合金"),
            Map.entry("topaz", "托帕石"),
            Map.entry("tritiated_water", "氚水"),
            Map.entry("tritium", "氚"),
            Map.entry("trona", "天然碱"),
            Map.entry("uraninite", "晶质铀矿"),
            Map.entry("uranium", "铀"),
            Map.entry("uranium_233", "铀-233"),
            Map.entry("uranium_235", "铀-235"),
            Map.entry("uranium_235_hexafluoride", "六氟化铀-235"),
            Map.entry("uranium_235_tetrafluoride", "四氟化铀-235"),
            Map.entry("uranium_238_hexafluoride", "六氟化铀-238"),
            Map.entry("uranium_238_tetrafluoride", "四氟化铀-238"),
            Map.entry("uranium_hexafluoride", "六氟化铀"),
            Map.entry("uranium_tetrafluoride", "四氟化铀"),
            Map.entry("uvarovite", "钙铬榴石"),
            Map.entry("vanadium", "钒"),
            Map.entry("vanadium_magnetite", "钒磁铁矿"),
            Map.entry("vermiculite", "蛭石"),
            Map.entry("vitriol_of_clay", "黏土矾"),
            Map.entry("wax", "蜡"),
            Map.entry("white_end_sand", "白色末地沙"),
            Map.entry("white_fluorite", "白萤石"),
            Map.entry("white_phosphorus", "白磷"),
            Map.entry("white_vitriol", "白矾"),
            Map.entry("wolframite", "黑钨矿"),
            Map.entry("wollastonite", "硅灰石"),
            Map.entry("wrought_iron", "熟铁"),
            Map.entry("wulfenite", "钼铅矿"),
            Map.entry("xenon", "氙"),
            Map.entry("yellow_aventurine", "黄砂金石"),
            Map.entry("yellow_diamond", "黄钻石"),
            Map.entry("yellow_fluorite", "黄萤石"),
            Map.entry("yellow_jasper", "黄碧玉"),
            Map.entry("yellow_sapphire", "黄色蓝宝石"),
            Map.entry("ytterbium", "镱"),
            Map.entry("yttrium", "钇"),
            Map.entry("zeolite", "沸石"),
            Map.entry("zircon", "锆石"),
            Map.entry("zirconium", "锆"),
            // T127H-TERMS batch 3: 300 more reviewed terms - colour
            // variants, woods and wood treatments, foods/farm oils,
            // community-standard mod proper nouns (Thaumcraft/Botania/
            // Thermal/EIO/Tinkers), Thaumcraft infused shards, astronomy-
            // standard planet rocks, residual safe chemistry, and the
            // first 92 IUPAC-systematic hypothetical superheavy elements
            // rendered as <Chinese-digit>号元素 (unique two/three-root
            // parse of the digit roots; BMP-only by construction).
            // Backlog 840 -> 540.
            Map.entry("advanced", "高级"),
            Map.entry("aerotheum", "风之馏分"),
            Map.entry("ardite", "阿迪特"),
            Map.entry("basic", "基础"),
            Map.entry("bibiennium", "二二九号元素"),
            Map.entry("bibihexium", "二二六号元素"),
            Map.entry("bibinilium", "二二零号元素"),
            Map.entry("bibioctium", "二二八号元素"),
            Map.entry("bibipentium", "二二五号元素"),
            Map.entry("bibiquadium", "二二四号元素"),
            Map.entry("bibiseptium", "二二七号元素"),
            Map.entry("biennennium", "二九九号元素"),
            Map.entry("biennhexium", "二九六号元素"),
            Map.entry("biennnilium", "二九零号元素"),
            Map.entry("biennoctium", "二九八号元素"),
            Map.entry("biennpentium", "二九五号元素"),
            Map.entry("biennquadium", "二九四号元素"),
            Map.entry("biennseptium", "二九七号元素"),
            Map.entry("biennunium", "二九一号元素"),
            Map.entry("bihexennium", "二六九号元素"),
            Map.entry("bihexhexium", "二六六号元素"),
            Map.entry("bihexnilium", "二六零号元素"),
            Map.entry("bihexoctium", "二六八号元素"),
            Map.entry("bihexpentium", "二六五号元素"),
            Map.entry("bihexquadium", "二六四号元素"),
            Map.entry("bihexseptium", "二六七号元素"),
            Map.entry("bihexunium", "二六一号元素"),
            Map.entry("binilennium", "二零九号元素"),
            Map.entry("binilhexium", "二零六号元素"),
            Map.entry("binilnilium", "二零零号元素"),
            Map.entry("biniloctium", "二零八号元素"),
            Map.entry("binilpentium", "二零五号元素"),
            Map.entry("binilquadium", "二零四号元素"),
            Map.entry("binilseptium", "二零七号元素"),
            Map.entry("binilunium", "二零一号元素"),
            Map.entry("bioctennium", "二八九号元素"),
            Map.entry("biocthexium", "二八六号元素"),
            Map.entry("bioctnilium", "二八零号元素"),
            Map.entry("bioctoctium", "二八八号元素"),
            Map.entry("bioctpentium", "二八五号元素"),
            Map.entry("bioctquadium", "二八四号元素"),
            Map.entry("bioctseptium", "二八七号元素"),
            Map.entry("bioctunium", "二八一号元素"),
            Map.entry("bipentennium", "二五九号元素"),
            Map.entry("bipenthexium", "二五六号元素"),
            Map.entry("bipentnilium", "二五零号元素"),
            Map.entry("bipentoctium", "二五八号元素"),
            Map.entry("bipentpentium", "二五五号元素"),
            Map.entry("bipentquadium", "二五四号元素"),
            Map.entry("bipentseptium", "二五七号元素"),
            Map.entry("bipentunium", "二五一号元素"),
            Map.entry("biquadennium", "二四九号元素"),
            Map.entry("biquadhexium", "二四六号元素"),
            Map.entry("biquadnilium", "二四零号元素"),
            Map.entry("biquadoctium", "二四八号元素"),
            Map.entry("biquadpentium", "二四五号元素"),
            Map.entry("biquadquadium", "二四四号元素"),
            Map.entry("biquadseptium", "二四七号元素"),
            Map.entry("biquadunium", "二四一号元素"),
            Map.entry("biseptennium", "二七九号元素"),
            Map.entry("bisepthexium", "二七六号元素"),
            Map.entry("biseptnilium", "二七零号元素"),
            Map.entry("biseptoctium", "二七八号元素"),
            Map.entry("biseptpentium", "二七五号元素"),
            Map.entry("biseptquadium", "二七四号元素"),
            Map.entry("biseptseptium", "二七七号元素"),
            Map.entry("biseptunium", "二七一号元素"),
            Map.entry("bitrihexium", "二三六号元素"),
            Map.entry("bitrinilium", "二三零号元素"),
            Map.entry("bitrioctium", "二三八号元素"),
            Map.entry("bitripentium", "二三五号元素"),
            Map.entry("bitriquadium", "二三四号元素"),
            Map.entry("bitriseptium", "二三七号元素"),
            Map.entry("bitriunium", "二三一号元素"),
            Map.entry("biunennium", "二一九号元素"),
            Map.entry("biunhexium", "二一六号元素"),
            Map.entry("biunnilium", "二一零号元素"),
            Map.entry("biunoctium", "二一八号元素"),
            Map.entry("biunpentium", "二一五号元素"),
            Map.entry("biunquadium", "二一四号元素"),
            Map.entry("biunseptium", "二一七号元素"),
            Map.entry("biununium", "二一一号元素"),
            Map.entry("black", "黑色"),
            Map.entry("black_eye", "黑龙之眼"),
            Map.entry("blue", "蓝色"),
            Map.entry("brown", "棕色"),
            Map.entry("callisto_rock", "木卫四岩石"),
            Map.entry("ceres_rock", "谷神星岩石"),
            Map.entry("conductive_iron", "导电铁"),
            Map.entry("cryotheum", "寒之馏分"),
            Map.entry("cyan", "青色"),
            Map.entry("dark_thaumium", "暗色神秘锭"),
            Map.entry("darkwood", "暗木"),
            Map.entry("deimos_rock", "火卫二岩石"),
            Map.entry("dragon_eye", "龙之眼"),
            Map.entry("dreamwood", "梦境木"),
            Map.entry("elderwood", "长老木"),
            Map.entry("elite", "精英"),
            Map.entry("elven_dragonstone", "龙石"),
            Map.entry("elven_elementium", "源质钢"),
            Map.entry("elven_quartz", "精灵石英"),
            Map.entry("end_steel", "末影钢"),
            Map.entry("ender_eye", "末影之眼"),
            Map.entry("ender_pearl", "末影珍珠"),
            Map.entry("enderium", "末影合金"),
            Map.entry("enderium_base", "末影合金基底"),
            // R2: Endium (MT.java L1824, metalore, HEE HeeEndium) is not
            // Thermal's Enderium alloy (L1794) - use the curated-path name.
            Map.entry("endium", "末地合金"),
            Map.entry("energetic_alloy", "聚能合金"),
            Map.entry("eris_rock", "阋神星岩石"),
            Map.entry("eucalyptus", "桉木"),
            Map.entry("europa_rock", "木卫二岩石"),
            Map.entry("fir", "冷杉木"),
            Map.entry("frying_oil_hot", "热煎油"),
            Map.entry("gaia_spirit", "盖亚之魂"),
            Map.entry("ganymede_rock", "木卫三岩石"),
            Map.entry("gingko", "银杏木"),
            Map.entry("glowstone", "荧石"),
            Map.entry("good", "优良"),
            Map.entry("gray", "灰色"),
            Map.entry("greatwood", "伟木"),
            Map.entry("green", "绿色"),
            Map.entry("hawthorn", "山楂木"),
            Map.entry("hazel", "榛木"),
            Map.entry("hemlock", "铁杉木"),
            Map.entry("hemp_oil", "大麻油"),
            Map.entry("hickory", "山核桃木"),
            Map.entry("holly", "冬青木"),
            Map.entry("honeydew", "蜜瓜"),
            Map.entry("hornbeam", "鹅耳枥木"),
            Map.entry("iapetus_rock", "土卫八岩石"),
            Map.entry("indigo", "靛青色"),
            // R2: Infinite (MT.java L987) is a tier name, not the
            // Infinity alloy material (L1867 setalmachine 8801).
            Map.entry("infinite", "无限级"),
            Map.entry("infinity", "无限"),
            Map.entry("infused_air", "风之灌注"),
            Map.entry("infused_balance", "平衡灌注"),
            Map.entry("infused_dull", "暗淡灌注"),
            Map.entry("infused_earth", "地之灌注"),
            Map.entry("infused_entropy", "混沌灌注"),
            Map.entry("infused_fire", "火之灌注"),
            Map.entry("infused_order", "秩序灌注"),
            Map.entry("infused_vis", "神秘灌注"),
            Map.entry("infused_water", "水之灌注"),
            Map.entry("io_rock", "木卫一岩石"),
            Map.entry("ipe", "重蚁木"),
            Map.entry("iroko", "绿柄桑木"),
            Map.entry("ironwood", "铁木"),
            Map.entry("jacaranda", "蓝花楹木"),
            Map.entry("jupiter_rock", "木星岩石"),
            Map.entry("knightmetal", "骑士金属"),
            Map.entry("light_blue", "浅蓝色"),
            Map.entry("light_gray", "浅灰色"),
            Map.entry("lime", "青柠色"),
            Map.entry("livingrock", "活石"),
            Map.entry("livingwood", "活木"),
            Map.entry("locust", "洋槐木"),
            Map.entry("logwood", "洋苏木"),
            Map.entry("lumium", "流明合金"),
            Map.entry("maclura", "桑橙木"),
            Map.entry("magenta", "品红色"),
            Map.entry("magicwood", "魔法木"),
            Map.entry("mahogany", "桃花心木"),
            Map.entry("mana_diamond", "魔力钻石"),
            Map.entry("mana_quartz", "魔力石英"),
            Map.entry("manasteel", "魔钢"),
            Map.entry("mangrove", "红树木"),
            Map.entry("manyullyn", "玛玉灵"),
            Map.entry("maple", "枫木"),
            Map.entry("marshmallow", "棉花糖"),
            Map.entry("master", "大师"),
            Map.entry("mercury_rock", "水星岩石"),
            Map.entry("meteoric_iron", "陨铁"),
            Map.entry("meteoric_steel", "陨钢"),
            Map.entry("meteorite", "陨石"),
            Map.entry("mint", "薄荷"),
            Map.entry("moon_turf", "月壤"),
            Map.entry("neptune_rock", "海王星岩石"),
            Map.entry("nether_quartz", "下界石英"),
            Map.entry("nether_star", "下界之星"),
            Map.entry("netherite", "下界合金"),
            Map.entry("netherized_diamond", "下界化钻石"),
            Map.entry("niobium_nitride", "氮化铌"),
            Map.entry("niobium_pentoxide", "五氧化二铌"),
            Map.entry("niobium_titanium", "铌钛合金"),
            Map.entry("nougat", "牛轧糖"),
            Map.entry("nut_oil", "坚果油"),
            Map.entry("nutmeg", "肉豆蔻"),
            Map.entry("oak", "橡木"),
            Map.entry("oat", "燕麦"),
            Map.entry("oberon_rock", "天卫四岩石"),
            Map.entry("obsidian_steel", "黑曜石钢"),
            Map.entry("olive_oil", "橄榄油"),
            Map.entry("orange", "橙色"),
            Map.entry("palm", "棕榈木"),
            Map.entry("papayawood", "番木瓜木"),
            Map.entry("peanut", "花生"),
            Map.entry("pearwood", "梨木"),
            Map.entry("pepper_black", "黑胡椒"),
            Map.entry("petrotheum", "岩之馏分"),
            Map.entry("phobos_rock", "火卫一岩石"),
            Map.entry("phosphor", "磷光体"),
            Map.entry("pine", "松木"),
            Map.entry("pink", "粉红色"),
            Map.entry("pistachio", "开心果"),
            Map.entry("plumwood", "李木"),
            Map.entry("pluto_rock", "冥王星岩石"),
            Map.entry("poplar", "杨木"),
            Map.entry("potassium_feldspar", "钾长石"),
            Map.entry("potato", "土豆"),
            Map.entry("primitive", "原始"),
            Map.entry("prismane", "棱烷"),
            Map.entry("pulsating_iron", "脉冲铁"),
            Map.entry("purple", "紫色"),
            Map.entry("pyrotheum", "炽之馏分"),
            Map.entry("red", "红色"),
            Map.entry("red_matter", "红物质"),
            Map.entry("red_meteor", "红色陨石"),
            Map.entry("redstone_alloy", "红石合金"),
            Map.entry("redwood", "红杉木"),
            Map.entry("rhea_rock", "土卫五岩石"),
            Map.entry("rice", "稻米"),
            Map.entry("rosewood", "玫瑰木"),
            Map.entry("rowan", "花楸木"),
            Map.entry("rye", "黑麦"),
            Map.entry("sakura", "樱花木"),
            Map.entry("salt", "盐"),
            Map.entry("salted_butter", "咸黄油"),
            Map.entry("saturn_rock", "土星岩石"),
            Map.entry("seed_oil", "种子油"),
            // R2: Forestry Sequoia (MT.java L3944) is the coast redwood;
            // Giganteum (L3933) is the giant sequoia - three-way split with
            // redwood 红杉木.
            Map.entry("sequoia", "北美红杉木"),
            Map.entry("shimmerwood", "微光木"),
            Map.entry("signalum", "信号合金"),
            Map.entry("silverwood", "银叶木"),
            Map.entry("soularium", "灵魂合金"),
            Map.entry("spruce", "云杉木"),
            Map.entry("stannic_chloride", "氯化锡"),
            Map.entry("steeleaf", "钢叶"),
            Map.entry("sunflower_oil", "葵花籽油"),
            Map.entry("sweetgum", "枫香木"),
            Map.entry("sycamore", "悬铃木"),
            Map.entry("tantalum_hafnium_carbide", "钽铪碳化物"),
            Map.entry("tantalum_pentoxide", "五氧化二钽"),
            Map.entry("tea", "茶"),
            Map.entry("teak", "柚木"),
            Map.entry("terrasteel", "泰拉钢"),
            Map.entry("thaumium", "神秘锭"),
            Map.entry("titan_rock", "土卫六岩石"),
            Map.entry("titanium_aluminide", "钛铝合金"),
            Map.entry("titanium_gold", "钛金合金"),
            Map.entry("titanium_iridium", "钛铱合金"),
            Map.entry("titanium_tetrachloride", "四氯化钛"),
            Map.entry("tofu", "豆腐"),
            Map.entry("tribiennium", "三二九号元素"),
            Map.entry("tribihexium", "三二六号元素"),
            Map.entry("tribinilium", "三二零号元素"),
            Map.entry("tribioctium", "三二八号元素"),
            Map.entry("tribipentium", "三二五号元素"),
            Map.entry("tribiquadium", "三二四号元素"),
            Map.entry("tribiseptium", "三二七号元素"),
            Map.entry("tribiunium", "三二一号元素"),
            Map.entry("triennennium", "三九九号元素"),
            Map.entry("triennhexium", "三九六号元素"),
            Map.entry("triennnilium", "三九零号元素"),
            Map.entry("triennoctium", "三九八号元素"),
            Map.entry("triennpentium", "三九五号元素"),
            Map.entry("triennquadium", "三九四号元素"),
            Map.entry("triton_rock", "海卫一岩石"),
            Map.entry("tungsten_carbide", "碳化钨"),
            Map.entry("tungsten_trioxide", "三氧化钨"),
            Map.entry("tungstic_acid", "钨酸"),
            Map.entry("ultimate", "终极"),
            Map.entry("umber", "红棕色"),
            Map.entry("unstable", "不稳定"),
            Map.entry("uranus_rock", "天王星岩石"),
            Map.entry("vanadium_gallium", "钒镓合金"),
            Map.entry("vanadium_steel", "钒钢"),
            Map.entry("vanilla", "香草"),
            Map.entry("venus_rock", "金星岩石"),
            Map.entry("vibrant_alloy", "活力合金"),
            Map.entry("void_metal", "虚空金属"),
            Map.entry("walnutwood", "胡桃木"),
            Map.entry("wenge", "鸡翅木"),
            Map.entry("whale_oil", "鲸油"),
            Map.entry("wheat", "小麦"),
            Map.entry("white", "白色"),
            Map.entry("willow", "柳木"),
            Map.entry("wood_bleached", "漂白木"),
            Map.entry("wood_compressed", "压缩木"),
            Map.entry("wood_dead", "枯木"),
            Map.entry("wood_frozen", "冻结木"),
            Map.entry("wood_mossy", "生苔木"),
            Map.entry("wood_polished", "抛光木"),
            Map.entry("wood_rotten", "腐朽木"),
            Map.entry("wood_rubber", "橡胶木"),
            Map.entry("wood_scorched", "焦木"),
            Map.entry("wood_tainted", "污染木"),
            Map.entry("wood_treated", "处理木"),
            Map.entry("wood_varnished", "上漆木"),
            Map.entry("yellow", "黄色"),
            Map.entry("yew", "紫杉木"),
            Map.entry("yttrium_barium_cuprate", "钇钡铜氧"),
            // T127H-TERMS batch 4: 300 more reviewed terms - fictional
            // metals with community-standard zh names (vibranium/
            // adamantium/naquadah families incl. tri-/duranium compound
            // series), adjudicated transliterations for Metallurgy and
            // lesser-mod ores/rocks, elemental variant irons/steels,
            // space glowstones, Betweenlands middle gems, misc woods,
            // elementary particles, and the remaining 122 IUPAC-systematic
            // hypothetical superheavy elements as <Chinese-digit>号元素.
            // Backlog 540 -> 240.
            Map.entry("abyssal_oat", "深渊燕麦"),
            Map.entry("abyssalnite", "深渊矿"),
            Map.entry("adamantine", "精金"),
            Map.entry("adamantite", "精金矿"),
            Map.entry("adamantium", "亚德曼金属"),
            Map.entry("air", "空气"),
            Map.entry("alduorite", "阿尔多矿"),
            Map.entry("ambrosium", "安布罗粉"),
            Map.entry("amethyst_ender", "末地紫水晶"),
            Map.entry("amordrine", "阿莫德矿"),
            Map.entry("angmallen", "安马伦"),
            Map.entry("aqua_middle", "水之髓石"),
            Map.entry("atlarus", "阿特拉矿"),
            Map.entry("basalz", "玄武元素"),
            Map.entry("bedrock_hsla_alloy", "基岩HSLA合金"),
            Map.entry("bedrockium", "基岩合金"),
            Map.entry("betweenstone", "间界石"),
            Map.entry("blaze", "烈焰元素"),
            Map.entry("blaze_quartz", "烈焰石英"),
            Map.entry("blitz", "闪电元素"),
            Map.entry("blizz", "冰雪元素"),
            Map.entry("blue_mahoe", "蓝槿木"),
            Map.entry("bluestone", "蓝岩"),
            Map.entry("blutonium", "蓝钚"),
            Map.entry("breeze", "旋风元素"),
            Map.entry("carminite", "胭脂矿"),
            Map.entry("castlerock", "城堡岩"),
            Map.entry("celenegil", "塞勒矿"),
            Map.entry("certus_quartz", "赛特斯石英"),
            Map.entry("ceruclase", "瑟鲁矿"),
            Map.entry("charged_certus_quartz", "充能赛特斯石英"),
            Map.entry("chimerite", "嵌合矿"),
            Map.entry("continuum", "连续体"),
            Map.entry("coralium", "珊瑚矿"),
            Map.entry("cosmic_neutronium", "宇宙中子素"),
            Map.entry("cragrock", "峭壁岩"),
            Map.entry("crimson_middle", "绯之髓石"),
            Map.entry("dark_iron", "暗铁"),
            Map.entry("data", "数据"),
            Map.entry("deadrock", "死岩"),
            Map.entry("deep_iron", "深渊铁"),
            Map.entry("desh", "德什"),
            Map.entry("desichalkos", "德西铜"),
            Map.entry("diamond_industrial", "工业钻石"),
            Map.entry("diduranium_trioxide", "三氧化二杜拉尼姆"),
            Map.entry("draconium", "龙锭"),
            Map.entry("draconium_awakened", "觉醒龙锭"),
            Map.entry("dreadium", "惧锭"),
            Map.entry("duranium", "杜拉尼姆"),
            Map.entry("duranium_elemental", "元素杜拉尼姆"),
            Map.entry("duranium_hexaastatide", "六砹化杜拉尼姆"),
            Map.entry("duranium_hexabromide", "六溴化杜拉尼姆"),
            Map.entry("duranium_hexachloride", "六氯化杜拉尼姆"),
            Map.entry("duranium_hexafluoride", "六氟化杜拉尼姆"),
            Map.entry("duranium_hexaiodide", "六碘化杜拉尼姆"),
            Map.entry("ectoplasm", "灵质"),
            Map.entry("efrine", "艾弗林"),
            Map.entry("enori", "恩诺里"),
            Map.entry("ethaxium", "埃克萨斯"),
            Map.entry("eximite", "艾克斯矿"),
            Map.entry("fiery_steel", "炽焰钢"),
            Map.entry("fireleaf", "火叶"),
            Map.entry("flamascus_steel", "焰纹钢"),
            Map.entry("fluix", "福洛伊克斯"),
            Map.entry("force", "原力"),
            Map.entry("foxfirewood", "狐火木"),
            Map.entry("frozen_iron", "寒冰铁"),
            Map.entry("giganteumwood", "巨杉木"),
            Map.entry("gilded_iron", "鎏金铁"),
            Map.entry("gloomstone", "幽暗石"),
            Map.entry("glowstone_ceres", "谷神星荧石"),
            Map.entry("glowstone_enceladus", "土卫二荧石"),
            Map.entry("glowstone_io", "木卫一荧石"),
            Map.entry("glowstone_pluto", "冥王星荧石"),
            Map.entry("glowstone_proteus", "海卫八荧石"),
            Map.entry("glowstone_refined", "精炼荧石"),
            Map.entry("glyceryl", "甘油酯"),
            Map.entry("gold_inductive", "感应金"),
            Map.entry("gravitonium", "引力子素"),
            Map.entry("green_middle", "绿之髓石"),
            Map.entry("haderoth", "哈德矿"),
            Map.entry("holystone", "圣石"),
            Map.entry("hsla_spring_steel", "HSLA弹簧钢"),
            Map.entry("hsla_steel", "HSLA钢"),
            Map.entry("hsla_tungsten_alloy", "HSLA钨合金"),
            Map.entry("hss_e", "HSS-E钢"),
            Map.entry("hss_g", "HSS-G钢"),
            Map.entry("hss_s", "HSS-S钢"),
            Map.entry("iffesal", "伊弗萨尔"),
            Map.entry("ignatius", "伊格纳矿"),
            Map.entry("infuscolium", "因福斯矿"),
            Map.entry("inolashite", "因诺矿"),
            Map.entry("iron_compressed", "压缩铁"),
            Map.entry("iron_magnetic", "磁化铁"),
            Map.entry("kalendrite", "卡伦矿"),
            Map.entry("kreknorite", "克雷克矿"),
            Map.entry("lavender_quartz", "薰衣草石英"),
            Map.entry("lemurite", "雷姆矿"),
            Map.entry("ludicrite", "卢迪矿"),
            Map.entry("magic", "魔法"),
            Map.entry("mahoe", "槿木"),
            Map.entry("mauftrium", "莫夫矿"),
            Map.entry("mazestone", "迷宫石"),
            Map.entry("meutoite", "缪托矿"),
            Map.entry("midasium", "弥达斯矿"),
            Map.entry("naquadah", "那夸达"),
            Map.entry("naquadah_enriched", "富集那夸达"),
            Map.entry("naquadria", "那夸德里亚"),
            Map.entry("neodymium_magnetic", "磁化钕"),
            Map.entry("neutrino", "中微子"),
            Map.entry("neutron", "中子"),
            Map.entry("nitro_carbon", "硝基碳"),
            Map.entry("nitro_fuel", "硝基燃料"),
            Map.entry("obsidian_refined", "精炼黑曜石"),
            Map.entry("octine", "奥克汀"),
            Map.entry("onyx_black", "黑缟玛瑙"),
            Map.entry("onyx_red", "红缟玛瑙"),
            Map.entry("orichalcum", "奥利哈刚"),
            Map.entry("oriharukon", "奥里哈康"),
            Map.entry("photon", "光子"),
            Map.entry("pitstone", "坑石"),
            Map.entry("prometheum", "普罗米修姆"),
            Map.entry("proton", "质子"),
            Map.entry("quantum", "量子"),
            Map.entry("quartz_black", "黑石英"),
            Map.entry("red_quartz", "红石英"),
            Map.entry("redstonia", "红石尼亚"),
            Map.entry("rubracium", "鲁布拉矿"),
            Map.entry("sacred_oak", "神圣橡木"),
            Map.entry("sanguinite", "血石矿"),
            Map.entry("scabyst", "痂岩"),
            Map.entry("shadow_iron", "暗影铁"),
            Map.entry("shadow_steel", "暗影钢"),
            Map.entry("slimy_bone", "黏液骨"),
            Map.entry("spectre_iron", "幽灵铁"),
            Map.entry("steel_galvanized", "镀锌钢"),
            Map.entry("steel_magnetic", "磁化钢"),
            Map.entry("sunnarium", "太阳合金"),
            Map.entry("superconductor", "超导体"),
            Map.entry("syrmorite", "瑟莫矿"),
            Map.entry("tartarite", "塔尔矿"),
            Map.entry("templerock", "庙岩"),
            Map.entry("thorntree", "荆棘木"),
            Map.entry("triennseptium", "三九七号元素"),
            Map.entry("triennunium", "三九一号元素"),
            Map.entry("trihexennium", "三六九号元素"),
            Map.entry("trihexhexium", "三六六号元素"),
            Map.entry("trihexnilium", "三六零号元素"),
            Map.entry("trihexoctium", "三六八号元素"),
            Map.entry("trihexpentium", "三六五号元素"),
            Map.entry("trihexquadium", "三六四号元素"),
            Map.entry("trihexseptium", "三六七号元素"),
            Map.entry("trihexunium", "三六一号元素"),
            Map.entry("trinaquadalloy", "三那夸达合金"),
            Map.entry("trinilennium", "三零九号元素"),
            Map.entry("trinilhexium", "三零六号元素"),
            Map.entry("trinilnilium", "三零零号元素"),
            Map.entry("triniloctium", "三零八号元素"),
            Map.entry("trinilpentium", "三零五号元素"),
            Map.entry("trinilquadium", "三零四号元素"),
            Map.entry("trinilseptium", "三零七号元素"),
            Map.entry("trinilunium", "三零一号元素"),
            Map.entry("trinium", "特里尼姆"),
            Map.entry("trioctennium", "三八九号元素"),
            Map.entry("triocthexium", "三八六号元素"),
            Map.entry("trioctnilium", "三八零号元素"),
            Map.entry("trioctoctium", "三八八号元素"),
            Map.entry("trioctpentium", "三八五号元素"),
            Map.entry("trioctquadium", "三八四号元素"),
            Map.entry("trioctseptium", "三八七号元素"),
            Map.entry("trioctunium", "三八一号元素"),
            Map.entry("tripentennium", "三五九号元素"),
            Map.entry("tripenthexium", "三五六号元素"),
            Map.entry("tripentnilium", "三五零号元素"),
            Map.entry("tripentoctium", "三五八号元素"),
            Map.entry("tripentpentium", "三五五号元素"),
            Map.entry("tripentquadium", "三五四号元素"),
            Map.entry("tripentseptium", "三五七号元素"),
            Map.entry("tripentunium", "三五一号元素"),
            Map.entry("triquadennium", "三四九号元素"),
            Map.entry("triquadhexium", "三四六号元素"),
            Map.entry("triquadnilium", "三四零号元素"),
            Map.entry("triquadoctium", "三四八号元素"),
            Map.entry("triquadpentium", "三四五号元素"),
            Map.entry("triquadquadium", "三四四号元素"),
            Map.entry("triquadseptium", "三四七号元素"),
            Map.entry("triquadunium", "三四一号元素"),
            Map.entry("triseptennium", "三七九号元素"),
            Map.entry("trisepthexium", "三七六号元素"),
            Map.entry("triseptnilium", "三七零号元素"),
            Map.entry("triseptoctium", "三七八号元素"),
            Map.entry("triseptpentium", "三七五号元素"),
            Map.entry("triseptquadium", "三七四号元素"),
            Map.entry("triseptseptium", "三七七号元素"),
            Map.entry("triseptunium", "三七一号元素"),
            Map.entry("tritanium", "三钛"),
            Map.entry("tritanium_dioxide", "二氧化三钛"),
            Map.entry("tritanium_elemental", "元素三钛"),
            Map.entry("tritanium_hexaastatide", "六砹化三钛"),
            Map.entry("tritanium_hexabromide", "六溴化三钛"),
            Map.entry("tritanium_hexachloride", "六氯化三钛"),
            Map.entry("tritanium_hexafluoride", "六氟化三钛"),
            Map.entry("tritanium_hexaiodide", "六碘化三钛"),
            Map.entry("tritriennium", "三三九号元素"),
            Map.entry("tritrihexium", "三三六号元素"),
            Map.entry("tritrinilium", "三三零号元素"),
            Map.entry("tritrioctium", "三三八号元素"),
            Map.entry("tritripentium", "三三五号元素"),
            Map.entry("tritriquadium", "三三四号元素"),
            Map.entry("tritriseptium", "三三七号元素"),
            Map.entry("tritriunium", "三三一号元素"),
            Map.entry("triunennium", "三一九号元素"),
            Map.entry("triunhexium", "三一六号元素"),
            Map.entry("triunnilium", "三一零号元素"),
            Map.entry("triunoctium", "三一八号元素"),
            Map.entry("triunpentium", "三一五号元素"),
            Map.entry("triunquadium", "三一四号元素"),
            Map.entry("triunseptium", "三一七号元素"),
            Map.entry("triununium", "三一一号元素"),
            Map.entry("tungsten_sintered", "烧结钨"),
            Map.entry("unbiennium", "一二九号元素"),
            Map.entry("unbinilium", "一二零号元素"),
            Map.entry("unbioctium", "一二八号元素"),
            Map.entry("unbiquadium", "一二四号元素"),
            Map.entry("unbiseptium", "一二七号元素"),
            Map.entry("unbiunium", "一二一号元素"),
            Map.entry("unennennium", "一九九号元素"),
            Map.entry("unennhexium", "一九六号元素"),
            Map.entry("unennnilium", "一九零号元素"),
            Map.entry("unennoctium", "一九八号元素"),
            Map.entry("unennpentium", "一九五号元素"),
            Map.entry("unennquadium", "一九四号元素"),
            Map.entry("unennseptium", "一九七号元素"),
            Map.entry("unennunium", "一九一号元素"),
            Map.entry("unhexennium", "一六九号元素"),
            Map.entry("unhexhexium", "一六六号元素"),
            Map.entry("unhexnilium", "一六零号元素"),
            Map.entry("unhexoctium", "一六八号元素"),
            Map.entry("unhexpentium", "一六五号元素"),
            Map.entry("unhexquadium", "一六四号元素"),
            Map.entry("unhexseptium", "一六七号元素"),
            Map.entry("unhexunium", "一六一号元素"),
            Map.entry("unoctennium", "一八九号元素"),
            Map.entry("unoctnilium", "一八零号元素"),
            Map.entry("unoctquadium", "一八四号元素"),
            Map.entry("unoctunium", "一八一号元素"),
            Map.entry("unpentennium", "一五九号元素"),
            Map.entry("unpenthexium", "一五六号元素"),
            Map.entry("unpentnilium", "一五零号元素"),
            Map.entry("unpentoctium", "一五八号元素"),
            Map.entry("unpentpentium", "一五五号元素"),
            Map.entry("unpentquadium", "一五四号元素"),
            Map.entry("unpentseptium", "一五七号元素"),
            Map.entry("unpentunium", "一五一号元素"),
            Map.entry("unquadennium", "一四九号元素"),
            Map.entry("unquadhexium", "一四六号元素"),
            Map.entry("unquadnilium", "一四零号元素"),
            Map.entry("unquadoctium", "一四八号元素"),
            Map.entry("unquadquadium", "一四四号元素"),
            Map.entry("unquadseptium", "一四七号元素"),
            Map.entry("unquadunium", "一四一号元素"),
            Map.entry("unseptennium", "一七九号元素"),
            Map.entry("unsepthexium", "一七六号元素"),
            Map.entry("unseptnilium", "一七零号元素"),
            Map.entry("unseptoctium", "一七八号元素"),
            Map.entry("unseptpentium", "一七五号元素"),
            Map.entry("unseptseptium", "一七七号元素"),
            Map.entry("unseptunium", "一七一号元素"),
            Map.entry("untriennium", "一三九号元素"),
            Map.entry("untrihexium", "一三六号元素"),
            Map.entry("untrinilium", "一三零号元素"),
            Map.entry("untrioctium", "一三八号元素"),
            Map.entry("untripentium", "一三五号元素"),
            Map.entry("untriquadium", "一三四号元素"),
            Map.entry("untriseptium", "一三七号元素"),
            Map.entry("untriunium", "一三一号元素"),
            Map.entry("uu_amplifier", "UU放大器"),
            Map.entry("uu_matter", "UU物质"),
            Map.entry("valonite", "瓦洛矿"),
            Map.entry("vibramantium", "振德曼金属"),
            Map.entry("vibranium", "振金"),
            Map.entry("vibranium_silver", "振金银合金"),
            Map.entry("vibranium_steel", "振金钢"),
            Map.entry("vinteum", "文特姆"),
            Map.entry("vinteum_purified", "纯化文特姆"),
            Map.entry("void_crystal", "虚空水晶"),
            Map.entry("void_quartz", "虚空石英"),
            Map.entry("vulcanite", "火神矿"),
            Map.entry("vyroxeres", "维罗矿"),
            Map.entry("wax_amnesic", "失忆蜡"),
            Map.entry("wax_bee", "蜂蜡"),
            Map.entry("wax_magic", "魔法蜡"),
            Map.entry("wax_paraffin", "石蜡"),
            Map.entry("wax_plant", "植物蜡"),
            Map.entry("wax_refractory", "耐火蜡"),
            Map.entry("wax_soulful", "灵魂蜡"),
            Map.entry("witchwood", "巫木"),
            Map.entry("workers_alloy", "工人合金"),
            Map.entry("yellorite", "黄铀矿"),
            Map.entry("yellorium", "黄铀"),
            // T127H-TERMS batch 5 (final): the remaining 226 terms -
            // T120/legacy reviewed terms never mirrored at the material.*
            // level, potassium salt series, simple organics/plastics,
            // foods/waters, the seven technical.* legacy MT placeholders
            // (圆石/水晶/空/空值/有机物/精炼铁/未知 - catalog entries with
            // tooltip visibility), adjudicated mod nouns (alloys, meteoric
            // steels, hexorium variants, Aether/Betweenlands/Thaumcraft
            // woods and gems) and the last hypothetical superheavies with
            // the IUPAC i-elision parse. The 14 REAL superheavy elements
            // whose standard zh names need CJK-ext glyphs stay on the
            // English fallback per the captain font-safety ruling:
            //   bohrium
            //   darmstadtium
            //   dubnium
            //   flerovium
            //   flerovium_298
            //   hassium
            //   livermorium
            //   meitnerium
            //   moscovium
            //   nihonium
            //   oganesson
            //   roentgenium
            //   rutherfordium
            //   seaborgium
            // Backlog 240 -> 0 (14 whitelisted).
            Map.entry("alumite", "阿卢米特"),
            Map.entry("arcane_ashes", "奥术灰烬"),
            Map.entry("arcane_compound", "奥术化合物"),
            Map.entry("aredrite", "阿雷德矿"),
            Map.entry("asbestos", "石棉"),
            Map.entry("asphalt", "沥青"),
            Map.entry("astral_silver", "星辉银"),
            Map.entry("autumnwood", "秋木"),
            Map.entry("bakelite", "电木"),
            Map.entry("bibitrium", "二二三号元素"),
            Map.entry("biennbium", "二九二号元素"),
            Map.entry("bienntrium", "二九三号元素"),
            Map.entry("bihexbium", "二六二号元素"),
            Map.entry("bihextrium", "二六三号元素"),
            Map.entry("binilbium", "二零二号元素"),
            Map.entry("biniltrium", "二零三号元素"),
            Map.entry("bioctbium", "二八二号元素"),
            Map.entry("biocttrium", "二八三号元素"),
            Map.entry("bipentbium", "二五二号元素"),
            Map.entry("bipenttrium", "二五三号元素"),
            Map.entry("biquadbium", "二四二号元素"),
            Map.entry("biquadtrium", "二四三号元素"),
            Map.entry("biseptbium", "二七二号元素"),
            Map.entry("bisepttrium", "二七三号元素"),
            Map.entry("bismuth", "铋"),
            Map.entry("bitribium", "二三二号元素"),
            Map.entry("bitritrium", "二三三号元素"),
            Map.entry("biunbium", "二一二号元素"),
            Map.entry("biuntrium", "二一三号元素"),
            Map.entry("blue_spruce", "蓝云杉木"),
            Map.entry("blue_topaz", "蓝托帕石"),
            Map.entry("brown_limonite", "褐铁矿"),
            Map.entry("carmot", "卡莫特矿"),
            Map.entry("cd_in_ag_alloy", "镉铟银合金"),
            Map.entry("clay_brown", "棕黏土"),
            Map.entry("clay_compound", "黏土混合物"),
            Map.entry("clay_red", "红黏土"),
            Map.entry("coal", "煤"),
            Map.entry("coal_coke", "焦炭"),
            Map.entry("construction_foam", "建筑泡沫"),
            Map.entry("craponite", "克拉波尼特"),
            Map.entry("crimsonwood", "绯红木"),
            Map.entry("crystal_matrix", "晶体矩阵"),
            Map.entry("crystalline_alloy", "晶体合金"),
            Map.entry("crystalline_pink_slime", "晶体粉红黏液"),
            Map.entry("cyanite", "青晶石"),
            Map.entry("diamantine", "钻石合金"),
            Map.entry("dilithium", "二锂"),
            Map.entry("dolamide", "多拉迈德"),
            Map.entry("electrotine_alloy", "电石合金"),
            Map.entry("electrum_flux", "通量琥珀金"),
            Map.entry("elvorium", "埃尔沃姆"),
            Map.entry("emeradic", "艾默拉迪克"),
            Map.entry("energetic_silver", "聚能银"),
            Map.entry("energium_cyan", "能量青晶"),
            Map.entry("energium_red", "能量红晶"),
            Map.entry("etherealwood", "缥缈木"),
            Map.entry("farnsium", "法恩西姆"),
            Map.entry("ferrite", "铁氧体"),
            Map.entry("figwood", "无花果木"),
            Map.entry("firestone", "火焰石"),
            Map.entry("fish_cooked", "熟鱼"),
            Map.entry("fish_raw", "生鱼"),
            Map.entry("fish_rotten", "腐鱼"),
            Map.entry("forcicium", "原力晶体"),
            Map.entry("forcillium", "原力矿"),
            Map.entry("frezarite", "弗雷扎矿"),
            Map.entry("goldwood", "金木"),
            Map.entry("gravitite", "重力石"),
            Map.entry("greenheart", "绿心木"),
            Map.entry("gypsum", "石膏"),
            Map.entry("hard_plastic", "硬塑料"),
            Map.entry("hazelnut", "榛子"),
            Map.entry("helium_3", "氦-3"),
            Map.entry("helium_neon", "氦氖混合"),
            Map.entry("hellbark", "地狱皮木"),
            Map.entry("hematite", "赤铁矿"),
            Map.entry("hepatizon", "肝铜"),
            Map.entry("hexorium_black", "黑六索矿"),
            Map.entry("hexorium_blue", "蓝六索矿"),
            Map.entry("hexorium_green", "绿六索矿"),
            Map.entry("hexorium_red", "红六索矿"),
            Map.entry("hexorium_white", "白六索矿"),
            Map.entry("hydrated_coal", "含水煤"),
            Map.entry("hydrogen_borate", "硼酸"),
            Map.entry("iodine_salt", "碘盐"),
            Map.entry("japanese_maple", "日本枫木"),
            Map.entry("kepler22b_rock", "开普勒22b岩石"),
            Map.entry("live_root", "活根"),
            Map.entry("lubricant", "润滑剂"),
            Map.entry("mac_guffium", "麦高芬元素"),
            Map.entry("meat_cooked", "熟肉"),
            Map.entry("meat_raw", "生肉"),
            Map.entry("meat_rotten", "腐肉"),
            Map.entry("melodic_alloy", "律动合金"),
            Map.entry("mendelevium", "钔"),
            Map.entry("meteoflame_black_steel", "黑陨焰钢"),
            Map.entry("meteoflame_blue_steel", "蓝陨焰钢"),
            Map.entry("meteoflame_red_steel", "红陨焰钢"),
            Map.entry("meteoflame_steel", "陨焰钢"),
            Map.entry("meteoric_black_steel", "陨质黑钢"),
            Map.entry("meteoric_blue_steel", "陨质蓝钢"),
            Map.entry("meteoric_red_steel", "陨质红钢"),
            Map.entry("mingrade", "明级"),
            Map.entry("mithril", "秘银"),
            Map.entry("muspelheim_power", "穆斯贝尔海姆之力"),
            Map.entry("neodymium", "钕"),
            Map.entry("niflheim_power", "尼福尔海姆之力"),
            Map.entry("nikoline_alloy", "尼古拉合金"),
            Map.entry("nikolite", "尼古拉石"),
            Map.entry("nobelium", "锘"),
            Map.entry("ogrewood", "食人魔木"),
            Map.entry("olivewood", "橄榄木"),
            Map.entry("osmium_elemental", "元素锇"),
            Map.entry("oureclase", "欧雷矿"),
            Map.entry("padauk", "缅茄木"),
            Map.entry("palis", "帕利斯"),
            Map.entry("peanut_wood", "花生木"),
            Map.entry("peat_bituminous", "沥青质泥炭"),
            Map.entry("peridot", "橄榄石"),
            Map.entry("petrified_wood", "化石木"),
            Map.entry("pez", "PEZ糖"),
            Map.entry("pig_iron", "生铁"),
            Map.entry("pink_ivory", "粉红象牙木"),
            Map.entry("plastic", "塑料"),
            Map.entry("platinum_group_sludge", "铂族泥浆"),
            Map.entry("porcelain", "瓷器"),
            Map.entry("potassium_aluminate", "铝酸钾"),
            Map.entry("potassium_bisulfate", "硫酸氢钾"),
            Map.entry("potassium_carbonate", "碳酸钾"),
            Map.entry("potassium_fluoride", "氟化钾"),
            Map.entry("potassium_heptafluorotantalate", "七氟钽酸钾"),
            Map.entry("potassium_hydroxide", "氢氧化钾"),
            Map.entry("potassium_nitrate", "硝酸钾"),
            Map.entry("potassium_persulfate", "过硫酸钾"),
            Map.entry("potassium_pyrosulfate", "焦硫酸钾"),
            Map.entry("potassium_sulfate", "硫酸钾"),
            Map.entry("potassium_sulfide", "硫化钾"),
            Map.entry("potassium_sulfite", "亚硫酸钾"),
            Map.entry("prismarine", "海晶石"),
            Map.entry("prismarine_dark", "暗海晶石"),
            Map.entry("purpleheart", "紫心木"),
            Map.entry("pvc", "聚氯乙烯"),
            Map.entry("rainbow_eucalyptus", "彩虹桉木"),
            Map.entry("rainbowood", "彩虹木"),
            Map.entry("rare_earth", "稀土"),
            Map.entry("red_steel", "红钢"),
            Map.entry("redstone", "红石"),
            Map.entry("sea_water", "海水"),
            Map.entry("silver_pine", "银松木"),
            Map.entry("sky_stone", "天空石"),
            Map.entry("skyroot", "天根木"),
            Map.entry("sluice_sand", "淘洗砂"),
            Map.entry("soylent_green", "索伦特绿"),
            Map.entry("space_stone", "太空石"),
            Map.entry("sperrylite", "砷铂矿"),
            Map.entry("stellar_alloy", "星辰合金"),
            Map.entry("stolzite", "钨铅矿"),
            Map.entry("sugilite", "苏纪石"),
            Map.entry("sulfur", "硫"),
            Map.entry("sunny_quartz", "阳光石英"),
            Map.entry("syzgium", "蒲桃木"),
            Map.entry("talc", "滑石"),
            Map.entry("technical/cobblestone", "圆石"),
            Map.entry("technical/crystal", "水晶"),
            Map.entry("technical/empty", "空"),
            Map.entry("technical/null", "空值"),
            Map.entry("technical/organic", "有机物"),
            Map.entry("technical/refined_iron", "精炼铁"),
            Map.entry("technical/unknown", "未知"),
            Map.entry("teflon", "特氟龙"),
            Map.entry("titania_rock", "天卫三岩石"),
            Map.entry("towerwood", "塔木"),
            Map.entry("tribibium", "三二二号元素"),
            Map.entry("tribitrium", "三二三号元素"),
            Map.entry("triennbium", "三九二号元素"),
            Map.entry("trienntrium", "三九三号元素"),
            Map.entry("trihexbium", "三六二号元素"),
            Map.entry("trihextrium", "三六三号元素"),
            Map.entry("trinilbium", "三零二号元素"),
            Map.entry("triniltrium", "三零三号元素"),
            Map.entry("trinitanium", "特里尼坦"),
            Map.entry("trioctbium", "三八二号元素"),
            Map.entry("triocttrium", "三八三号元素"),
            Map.entry("tripentbium", "三五二号元素"),
            Map.entry("tripenttrium", "三五三号元素"),
            Map.entry("triquadbium", "三四二号元素"),
            Map.entry("triquadtrium", "三四三号元素"),
            Map.entry("trisepttrium", "三七三号元素"),
            Map.entry("tritribium", "三三二号元素"),
            Map.entry("tritritrium", "三三三号元素"),
            Map.entry("triunbium", "三一二号元素"),
            Map.entry("triuntrium", "三一三号元素"),
            Map.entry("tungstate", "钨酸盐"),
            Map.entry("tungstensteel", "钨钢"),
            Map.entry("ultimet", "极限合金"),
            Map.entry("unbibium", "一二二号元素"),
            Map.entry("unbitrium", "一二三号元素"),
            Map.entry("unennbium", "一九二号元素"),
            Map.entry("unenntrium", "一九三号元素"),
            Map.entry("unhexbium", "一六二号元素"),
            Map.entry("unhextrium", "一六三号元素"),
            Map.entry("unoctbium", "一八二号元素"),
            Map.entry("unocttrium", "一八三号元素"),
            Map.entry("unpenttrium", "一五三号元素"),
            Map.entry("unquadbium", "一四二号元素"),
            Map.entry("unquadtrium", "一四三号元素"),
            Map.entry("unseptbium", "一七二号元素"),
            Map.entry("unsepttrium", "一七三号元素"),
            Map.entry("untribium", "一三二号元素"),
            Map.entry("untritrium", "一三三号元素"),
            Map.entry("ununennium", "一一九号元素"),
            Map.entry("vanadium_pentoxide", "五氧化二钒"),
            Map.entry("vivid_alloy", "鲜活合金"),
            Map.entry("volcanic_ashes", "火山灰"),
            Map.entry("warpedwood", "诡异木"),
            Map.entry("water_dirty", "污水"),
            Map.entry("water_distilled", "蒸馏水"),
            Map.entry("weedwood", "杂草木"),
            Map.entry("white_cedar", "白雪松木"),
            Map.entry("white_elm", "白榆木"),
            Map.entry("whitebeam", "白面子木"),
            Map.entry("wyvernwood", "飞龙木"),
            Map.entry("yellow_limonite", "沼铁矿"),
            Map.entry("zanite", "赞尼特"),
            Map.entry("zebrawood", "斑马木")
    );

    private static String chineseMaterialName(String path, String fallback) {
        return ZH_CN_MATERIAL_NAMES.getOrDefault(path, fallback);
    }

    private static String title(String path) {
        StringBuilder result = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString();
    }

    public static String translationKey(MaterialFormRegistration registration) {
        String form = registration.variant().form().id().value().path();
        String domain = form.equals("ore") ? "block" : "item";
        return domain + ".gt6modern." + registration.itemId().getPath();
    }

    private static void addMachineTranslations(Map<String, String> translations, String locale) {
        translations.put(
            "itemGroup.gt6modern",
            locale.equals(ZH_CN) ? "GT6 现代机械" : "GT6 Modern"
        );
        for (MachineFamily family : MachineFamily.values()) {
            String key = "machine.gt6modern." + family.name().toLowerCase(java.util.Locale.ROOT);
            translations.put(key, machineFamilyName(family, locale) + " %1$s");
        }
    }

    private static String machineFamilyName(MachineFamily family, String locale) {
        String english = switch (family) {
            case BASIC_PROCESSING -> "Basic Processing Machine";
            case BOILER_TANK -> "Boiler Tank";
            case STEAM_ENGINE -> "Steam Engine";
            case BURNING_BOX_GENERATOR -> "Burning Box Generator";
            case ENERGY_CONVERTER -> "Energy Converter";
            case BATTERY_BOX -> "Battery Box";
            case CRYSTAL_CHARGER -> "Crystal Charger";
            case LASER_CHAIN -> "Laser Chain";
            case GEAR_BOX -> "Gear Box";
            case MULTIBLOCK_ENERGY -> "Multiblock Energy";
            case MULTIBLOCK_PROCESSOR -> "Multiblock Processor";
            case MULTIBLOCK_STORAGE -> "Multiblock Storage";
            case MULTIBLOCK_PART -> "Multiblock Part";
            case NUCLEAR_REACTOR -> "Nuclear Reactor";
            case SENSOR -> "Sensor";
            case PORTAL -> "Portal";
            case COMPUTER -> "Computer";
            case AUTOTOOL -> "Auto Tool";
            case TOOL_MACHINE -> "Tool Machine";
            case FLUID_PUMP -> "Fluid Pump";
            case STORAGE_ITEM -> "Storage Item";
            case FLUID_TANK -> "Fluid Tank";
            case PLACEABLE -> "Placeable Machine";
            case FLUX_COMPAT -> "Flux Compat Machine";
            case BUILDCRAFT_COMPAT -> "BuildCraft Compat Machine";
            case TRANSPORT -> "Transport Machine";
        };
        if (locale.equals(ZH_CN)) {
            return switch (family) {
                case BASIC_PROCESSING -> "基础加工机";
                case BOILER_TANK -> "锅炉罐";
                case STEAM_ENGINE -> "蒸汽引擎";
                case BURNING_BOX_GENERATOR -> "燃烧箱发电机";
                case ENERGY_CONVERTER -> "能量转换器";
                case BATTERY_BOX -> "电池箱";
                case CRYSTAL_CHARGER -> "水晶充电器";
                case LASER_CHAIN -> "激光链";
                case GEAR_BOX -> "齿轮箱";
                case MULTIBLOCK_ENERGY -> "多方块能量";
                case MULTIBLOCK_PROCESSOR -> "多方块处理器";
                case MULTIBLOCK_STORAGE -> "多方块存储";
                case MULTIBLOCK_PART -> "多方块部件";
                case NUCLEAR_REACTOR -> "核反应堆";
                case SENSOR -> "传感器";
                case PORTAL -> "传送门";
                case COMPUTER -> "计算机";
                case AUTOTOOL -> "自动工具";
                case TOOL_MACHINE -> "工具机";
                case FLUID_PUMP -> "流体泵";
                case STORAGE_ITEM -> "存储物品";
                case FLUID_TANK -> "流体罐";
                case PLACEABLE -> "可放置机器";
                case FLUX_COMPAT -> "Flux 兼容机器";
                case BUILDCRAFT_COMPAT -> "BuildCraft 兼容机器";
                case TRANSPORT -> "运输机械";
            };
        }
        return english;
    }

    private static void addBootstrapTranslations(Map<String, String> translations, String locale) {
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

    private static String displayName(MaterialFormRegistration registration, String locale) {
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

    private static String removeSuffix(String value, String suffix) {
        if (!value.endsWith(suffix)) {
            throw new IllegalArgumentException(
                "Generated material translation has unexpected suffix: " + value
            );
        }
        return value.substring(0, value.length() - suffix.length());
    }

    /**
     * Canonical English material names come from the T120 material catalog
     * ({@code migration/generated/material-catalog.json} oreDictionaryName);
     * since T127G task 4 the family switches are no longer hand-maintained.
     */
    private static final MaterialCatalog T120_CATALOG = MaterialCatalog.loadDefault();

    /**
     * P12-F03: curated divergences between the modern content id and the T120
     * catalog identity name. MT.MnO2 (id 9126) keeps its legacy oreDictionary
     * identity "Pyrolusite" in the reviewed catalog (batch byproducts reference
     * it), while the registered dust material uses the chemical name
     * manganese_dioxide per the reviewed P12-F03 plan.
     */
    private static final Map<String, String> EN_CATALOG_NAME_DIVERGENCES = Map.of(
        "manganese_dioxide", "Manganese Dioxide",
        // P12-F03: MT.CaCO3 (id 9107) keeps its legacy oreDictionary identity
        // "Calcite" in the reviewed catalog, while the registered dust material
        // uses the chemical name calcium_carbonate per the reviewed P12-F03
        // plan (same divergence policy as manganese_dioxide).
        "calcium_carbonate", "Calcium Carbonate"
    );

    private static String englishMaterialName(String material) {
        String divergence = EN_CATALOG_NAME_DIVERGENCES.get(material);
        if (divergence != null) {
            return divergence;
        }
        return T120_CATALOG
            .get(MaterialId.gt6Modern(material))
            .orElseThrow(() -> new IllegalArgumentException("Missing T120 material identity: " + material))
            .oreDictionaryName();
    }

    private static String englishFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + " Ore";
            case "crushed" -> "Crushed " + material + " Ore";
            // Legacy OP.java prefix names: "Purified ..." / "Refined ..." (L136-140).
            case "crushed_tiny" -> "Tiny Crushed " + material + " Ore";
            case "crushed_purified" -> "Purified " + material + " Ore";
            case "crushed_purified_tiny" -> "Tiny Purified " + material + " Ore";
            case "crushed_centrifuged" -> "Refined " + material + " Ore";
            case "crushed_centrifuged_tiny" -> "Tiny Refined " + material + " Ore";
            case "dust" -> material + " Dust";
            case "dust_div72" -> "1/72nd of a Pile of " + material + " Dust";
            case "small_dust" -> "Small Pile of " + material + " Dust";
            case "tiny_dust" -> "Tiny Pile of " + material + " Dust";
            case "gem" -> material + " Gem";
            case "ingot" -> material + " Ingot";
            case "nugget" -> material + " Nugget";
            default -> throw new IllegalArgumentException("Missing English form name: " + form);
        };
    }

    /**
     * Reviewed Simplified Chinese material terminology. Standard mineralogical
     * names for the T127G task 4 vein families; final terminology polish stays
     * with the T127H review (same policy as T127B uncommon-name retention).
     */

    /**
     * Curated Simplified Chinese material terminology for the generated form
     * names (item/block display path). Strict resolution: paths outside this
     * table throw instead of falling back to English.
     *
     * Relationship to {@link #ZH_CN_MATERIAL_NAMES}: same terms, declared
     * adjacently because the two paths cannot share one map without changing
     * behavior. Every key is a subset of the broad map, and every term is
     * identical to it except four status-quo drifts preserved verbatim
     * pending T127H terminology review (do not silently unify):
     * jade 玉vs翡翠; onyx_red 红缟玛瑙vs红玛瑙;
     * onyx_black 黑缟玛瑙vs黑玛瑙; naquadah 那夸达vs钠克达.
     */
    private static final Map<String, String> ZH_CN_FORM_REVIEWED_MATERIAL_NAMES = Map.<String, String>ofEntries(
            Map.entry("bronze", "青铜"),
            Map.entry("copper", "铜"),
            Map.entry("gold", "金"),
            Map.entry("iron", "铁"),
            Map.entry("tin", "锡"),
            // P12-F03: Sluice Sand (MT.SluiceSand 8102).
            Map.entry("sluice_sand", "淘洗砂"),
            // P12-F03 salt-family (MT.java ids 110/190/140/9126/8032/8018/9221/8274/8270/8013).
            Map.entry("sodium", "钠"),
            Map.entry("potassium", "钾"),
            Map.entry("silicon", "硅"),
            Map.entry("manganese_dioxide", "二氧化锰"),
            Map.entry("lithium_hydroxide", "氢氧化锂"),
            Map.entry("magnesium_chloride", "氯化镁"),
            Map.entry("bischofite", "水氯镁石"),
            Map.entry("calcium_sulfate", "硫酸钙"),
            Map.entry("sodium_sulfate", "硫酸钠"),
            Map.entry("sodium_carbonate", "碳酸钠"),
            // P12-F03 calcium/silica prerequisites (MT.java ids 200/8000/9107).
            Map.entry("calcium", "钙"),
            Map.entry("silicon_dioxide", "二氧化硅"),
            Map.entry("calcium_carbonate", "碳酸钙"),
            // T127F batch D2 chemistry/ore extension.
            Map.entry("bauxite", "铝土矿"),
            Map.entry("ilmenite", "钛铁矿"),
            Map.entry("rutile", "金红石"),
            Map.entry("kaolinite", "高岭石"),
            Map.entry("alumina", "氧化铝"),
            Map.entry("arsenic", "砷"),
            Map.entry("aluminium_hydroxide", "氢氧化铝"),
            Map.entry("potassium_hydroxide", "氢氧化钾"),
            Map.entry("sodium_hydroxide", "氢氧化钠"),
            Map.entry("potassium_aluminate", "铝酸钾"),
            Map.entry("sodium_aluminate", "铝酸钠"),
            // P12-F02 reviewed special ore-washing reagents.
            Map.entry("mercury", "汞"),
            Map.entry("sodium_persulfate", "过硫酸钠"),
            Map.entry("potassium_persulfate", "过硫酸钾"),
            Map.entry("pyrotheum", "炽焱"),
            Map.entry("octine", "奥克汀"),
            // T127G coal-system extension (T120 oreDictionaryName).
            Map.entry("coal", "煤"),
            Map.entry("coal_coke", "焦炭"),
            Map.entry("lignite", "褐煤"),
            Map.entry("lignite_coke", "褐煤焦"),
            Map.entry("oil_shale", "油页岩"),
            Map.entry("asphalt", "沥青"),
            // T127G task 4 bulk vein-role metals (D089; ore/crushed items).
            Map.entry("silver", "银"),
            Map.entry("lead", "铅"),
            Map.entry("neodymium", "钕"),
            Map.entry("palladium", "钯"),
            // T127G-W-END (D122; renumbers the void predeclared D103):
            // platinum gains ORE_FORMS, so its ore-family carrier names now
            // resolve through this switch too.
            Map.entry("platinum", "铂"),
            Map.entry("iridium", "铱"),
            Map.entry("molybdenum", "钼"),
            Map.entry("nickel", "镍"),
            Map.entry("thorium", "钍"),
            // T127G task 4 W-A2 gem/mineral families.
            Map.entry("apatite", "磷灰石"),
            Map.entry("blue_phosphorus", "蓝磷"),
            Map.entry("phosphate", "磷酸盐"),
            Map.entry("lazurite", "青金石"),
            Map.entry("sodalite", "方钠石"),
            Map.entry("lapis", "青金岩"),
            Map.entry("azurite", "蓝铜矿"),
            Map.entry("blue_sapphire", "蓝宝石"),
            Map.entry("orange_sapphire", "橙色蓝宝石"),
            Map.entry("yellow_sapphire", "黄色蓝宝石"),
            Map.entry("green_sapphire", "绿色蓝宝石"),
            Map.entry("purple_sapphire", "紫色蓝宝石"),
            Map.entry("ruby", "红宝石"),
            Map.entry("almandine", "铁铝榴石"),
            Map.entry("pyrope", "镁铝榴石"),
            Map.entry("andradite", "钙铁榴石"),
            Map.entry("uvarovite", "钙铬榴石"),
            Map.entry("grossular", "钙铝榴石"),
            Map.entry("spessartine", "锰铝榴石"),
            Map.entry("graphite", "石墨"),
            Map.entry("diamond", "钻石"),
            Map.entry("aquamarine", "海蓝宝石"),
            Map.entry("maxixe", "马克西绿柱石"),
            Map.entry("emerald", "绿宝石"),
            Map.entry("bixbite", "红绿柱石"),
            Map.entry("goshenite", "透绿柱石"),
            Map.entry("heliodor", "金绿柱石"),
            Map.entry("morganite", "摩根石"),
            // T127G-MAT-RANDOM-GEM-AVENTURINE-A, legacy ids 8446-8448.
            Map.entry("brown_aventurine", "棕砂金石"),
            Map.entry("yellow_aventurine", "黄砂金石"),
            Map.entry("green_aventurine", "绿砂金石"),
            // T127G task 8 stone-layer ore primaries (D094).
            Map.entry("amethyst", "紫水晶"),
            Map.entry("topaz", "托帕石"),
            Map.entry("tanzanite", "坦桑石"),
            Map.entry("blue_topaz", "蓝托帕石"),
            // T127G warm Jasper slice; canonical terms match the complete
            // catalog's reviewed zh_cn material-name table.
            Map.entry("red_jasper", "红碧玉"),
            Map.entry("ocean_jasper", "海洋碧玉"),
            Map.entry("rainforest_jasper", "雨林碧玉"),
            Map.entry("mithril", "秘银"),
            Map.entry("pink_diamond", "粉红钻石"),
            Map.entry("brown_limonite", "褐铁矿"),
            Map.entry("yellow_limonite", "沼铁矿"), // legacy "BogIron" alias, MT.java L3741
            // T127G-MAT-STONE-SITES reviewed material/form families. These
            // terms match the existing ore-block translation catalog above.
            Map.entry("bromargyrite", "溴银矿"),
            Map.entry("dioptase", "透视石"),
            Map.entry("dolomite", "白云石"),
            Map.entry("phosphorite", "磷块岩"),
            Map.entry("red_phosphorus", "红磷"),
            Map.entry("alexandrite", "变石"),
            // T127G task 9 inline-site primaries (D096). Plain Sapphire and
            // BlueSapphire are distinct legacy materials that both render as
            // 蓝宝石; 纯蓝宝石 disambiguates the plain one in the modern ids.
            Map.entry("stannite", "黄锡矿"),
            Map.entry("kesterite", "锌黄锡矿"),
            Map.entry("tantalite", "钽铁矿"),
            Map.entry("columbite", "铌铁矿"),
            Map.entry("sapphire", "纯蓝宝石"),
            // T127G task 4 W-A3 simple/OREMATS families.
            Map.entry("iodine_salt", "碘盐"),
            Map.entry("salt", "盐"),
            Map.entry("sylvite", "钾盐"),
            Map.entry("redstone", "红石"),
            Map.entry("milky_quartz", "乳石英"),
            Map.entry("certus_quartz", "赛特斯石英"),
            Map.entry("peridot", "橄榄石"),
            Map.entry("zircon", "锆石"),
            Map.entry("pyrolusite", "软锰矿"),
            Map.entry("magnesium_carbonate", "碳酸镁"),
            Map.entry("talc", "滑石"),
            Map.entry("gypsum", "石膏"),
            Map.entry("asbestos", "石棉"),
            Map.entry("monazite", "独居石"),
            Map.entry("borax", "硼砂"),
            Map.entry("zeolite", "沸石"),
            Map.entry("coltan", "钶钽铁矿"),
            Map.entry("lepidolite", "锂云母"),
            Map.entry("spodumene", "锂辉石"),
            Map.entry("chromite", "铬铁矿"),
            Map.entry("pitchblende", "沥青铀矿"),
            Map.entry("uraninite", "晶质铀矿"),
            Map.entry("bastnasite", "氟碳铈矿"),
            Map.entry("galena", "方铅矿"),
            Map.entry("barite", "重晶石"),
            Map.entry("kyanite", "蓝晶石"),
            Map.entry("glauconite", "海绿石"),
            Map.entry("cooperite", "硫铂矿"),
            Map.entry("sperrylite", "砷铂矿"),
            Map.entry("wulfenite", "钼铅矿"),
            Map.entry("molybdenite", "辉钼矿"),
            Map.entry("powellite", "钼钙矿"),
            Map.entry("scheelite", "白钨矿"),
            Map.entry("russellite", "铋钨矿"),
            Map.entry("tungstate", "钨酸盐"),
            Map.entry("pinalite", "皮纳尔矿"),
            Map.entry("garnierite", "硅镁镍矿"),
            Map.entry("cobaltite", "辉钴矿"),
            Map.entry("pentlandite", "镍黄铁矿"),
            Map.entry("cinnabar", "朱砂"),
            Map.entry("tetrahedrite", "黝铜矿"),
            Map.entry("stibnite", "辉锑矿"),
            // T127G task 5 bedrock-ore primaries (D091).
            Map.entry("ferberite", "铁钨矿"),
            Map.entry("wolframite", "黑钨矿"),
            Map.entry("stolzite", "钨铅矿"),
            Map.entry("huebnerite", "锰钨矿"),
            Map.entry("arsenopyrite", "砷黄铁矿"),
            Map.entry("vanadium_pentoxide", "五氧化二钒"),
            Map.entry("hematite", "赤铁矿"),
            Map.entry("sphalerite", "闪锌矿"),
            Map.entry("smithsonite", "菱锌矿"),
            Map.entry("niter", "硝石"),
            Map.entry("cassiterite", "锡石"),
            Map.entry("chalcopyrite", "黄铜矿"),
            // T127G task 6 small-ore primaries (D092).
            Map.entry("amber", "琥珀"),
            Map.entry("craponite", "克拉波尼特"),
            Map.entry("eudialyte", "异性石"),
            Map.entry("malachite", "孔雀石"),
            Map.entry("pollucite", "铯榴石"),
            Map.entry("pyrite", "黄铁矿"),
            Map.entry("sulfur", "硫"),
            Map.entry("blue_jasper", "蓝碧玉"),
            Map.entry("green_jasper", "绿碧玉"),
            Map.entry("yellow_jasper", "黄碧玉"),
            // T127G random-small-gem tiger-eye batch B.
            Map.entry("black_eye", "黑龙之眼"),
            Map.entry("hawk_s_eye", "鹰眼石"),
            Map.entry("tiger_iron", "虎铁石"),
            // T127G fluorite random-small-gem family.
            Map.entry("fluorite", "萤石"),
            Map.entry("red_fluorite", "红萤石"),
            Map.entry("pink_fluorite", "粉红萤石"),
            Map.entry("blue_fluorite", "蓝萤石"),
            Map.entry("green_fluorite", "绿萤石"),
            Map.entry("black_fluorite", "黑萤石"),
            Map.entry("white_fluorite", "白萤石"),
            Map.entry("yellow_fluorite", "黄萤石"),
            Map.entry("orange_fluorite", "橙萤石"),
            Map.entry("magenta_fluorite", "品红萤石"),
            // T127G task 11 (D098): nikolite, legacy MT.java L1541
            // aliases "Electrotine"/"Teslatite" are not ported (identity
            // is the T120 oreDictionaryName "Nikolite").
            Map.entry("nikolite", "尼古拉石"),
            // T127G random-small-gem Tiger-Eye-A material slice. Keep these
            // aligned with the reviewed T127H terminology catalog above.
            Map.entry("tiger_eye", "虎眼石"),
            Map.entry("cat_s_eye", "猫眼石"),
            Map.entry("dragon_eye", "龙之眼"),
            // T127G RANDOM_SMALL_GEM_ORE Amazonite/Opal slice.
            Map.entry("opal", "蛋白石"),
            Map.entry("amazonite", "天河石"),
            // T127G-MAT-RANDOM-GEM-AVENTURINE-B (legacy ids 8449-8451).
            Map.entry("black_aventurine", "黑砂金石"),
            Map.entry("blue_aventurine", "蓝砂金石"),
            Map.entry("red_aventurine", "红砂金石"),
            // T127G-MAT-RANDOM-GEM-SPINEL-BALAS: reviewed T127H terms
            // already present in the complete-catalog translation path.
            Map.entry("balas_ruby", "巴拉斯红宝石"),
            Map.entry("spinel", "尖晶石"),
            // T127G-W-I1 (D099): T127H-TERMS R1 dual-path unification -
            // the curated switch now agrees with chineseMaterialName.
            Map.entry("efrine", "艾弗林"),
            // T127G random-gem Jade/Onyx extension. The canonical ids keep
            // the two legacy Onyx colours distinct; alias "Onyx" remains
            // evidence rather than a third material identity.
            Map.entry("jade", "翡翠"),
            Map.entry("onyx_red", "红玛瑙"),
            Map.entry("onyx_black", "黑玛瑙"),
            // T127G-W-I2 (D100): vanilla-aligned terms where the vanilla
            // zh_cn name is canonical; T127H-TERMS R1 unified the rest with
            // chineseMaterialName so both paths render the same name.
            Map.entry("glowstone", "荧石"),
            Map.entry("nether_quartz", "下界石英"),
            Map.entry("void_quartz", "虚空石英"),
            Map.entry("gloomstone", "幽暗石"),
            Map.entry("firestone", "火焰石"),
            // T127G task 6 extraTags (D092): bulk zinc/bismuth gain ORE_FORMS,
            // so their ore-family item names now resolve through this switch.
            Map.entry("zinc", "锌"),
            Map.entry("bismuth", "铋"),
            // T127G-MAT-KNO3-NODEEP: the T127H catalog already owns the
            // reviewed term; this form-rendering switch must agree with it.
            Map.entry("potassium_nitrate", "硝酸钾"),
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // End-dimension material identities.
            Map.entry("naquadah", "钠克达"),
            Map.entry("trinium", "特里尼姆"),
            Map.entry("endium", "末地合金"),
            Map.entry("sugilite", "苏纪石")
    );

    private static String simplifiedChineseMaterialName(String material) {
        String curated = ZH_CN_FORM_REVIEWED_MATERIAL_NAMES.get(material);
        if (curated == null && org.gt6modern.core.material.CompleteStoneLayerMaterials.values()
            .stream().anyMatch(entry -> entry.id().value().path().equals(material))) {
            curated = ZH_CN_MATERIAL_NAMES.get(material);
        }
        if (curated == null) {
            throw new IllegalArgumentException(
                "Missing Simplified Chinese material name: " + material
            );
        }
        return curated;
    }

    private static String simplifiedChineseFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + "矿石";
            case "crushed" -> "粉碎" + material + "矿石";
            case "crushed_tiny" -> "微量粉碎" + material + "矿石";
            case "crushed_purified" -> "洗净" + material + "矿石";
            case "crushed_purified_tiny" -> "微量洗净" + material + "矿石";
            case "crushed_centrifuged" -> "精炼" + material + "矿石";
            case "crushed_centrifuged_tiny" -> "微量精炼" + material + "矿石";
            case "dust" -> material + "粉";
            case "dust_div72" -> "1/72 堆" + material + "粉";
            case "small_dust" -> "小堆" + material + "粉";
            case "tiny_dust" -> "微小堆" + material + "粉";
            case "gem" -> material + "宝石";
            case "ingot" -> material + "锭";
            case "nugget" -> material + "粒";
            default -> throw new IllegalArgumentException(
                "Missing Simplified Chinese form name: " + form
            );
        };
    }


}

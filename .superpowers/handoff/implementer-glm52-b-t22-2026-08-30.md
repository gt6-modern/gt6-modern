# Handoff — implementer-glm52-b / t22（T127H-TERMS-B5 终批，术语线收官）

## Goal
积压 240 归零（+14 白名单），落实 captain 两项裁定，AssetCoverageLockTest 终态基线。

## Current Progress
- 分支 agent/dsh-deepseek/t127h-terms-batch5（commit ab11cfb8），stacked：batch5 → batch4（PR #52）→ batch3（PR #51）→ batch2（PR #50）→ batch1（PR #49）→ t15（PR #48）→ main。
- 裁定①落实：14 个无 BMP 字形真实超重元素（bohrium/dubnium/seaborgium/rutherfordium/hassium/darmstadtium/roentgenium/meitnerium/nihonium/flerovium+298/livermorium/moscovium/oganesson）zh==en 白名单；AssetCoverageLockTest 断言 zh==en 面恰等于该 14 条集合（注释 awaiting CJK-ext font support）；字体政策依据记在 PR #54 正文与 commit message。
- 裁定②落实：technical.* 溯源 = T120 目录 legacy MT TECHNICAL 占位材料（modernId gt6modern:technical/<name>，tooltip 可见）→ 逐条翻译：圆石/水晶/空/空值/有机物/精炼铁/未知。注意 switch key 必须用目录路径 'technical/<name>'（斜杠），语言键的点号是 materialTranslationKey 拼接产物——踩坑一次已修。
- 其余 219 条：T120 未镜像术语（铋/煤/焦炭/石膏/赤铁矿/硫/滑石/橄榄石/秘银/红石/钨钢/砷铂矿/苏纪石/锘/钔…）、钾盐系 12、有机/塑料/食物/水系、陨铁陨焰钢系 7、六索矿色系 5、Aether/Betweenlands/Thaumcraft 木材宝石 ~25、IUPAC 假想元素尾部（i-省略解析：strip 'ium' 失败再 strip 'um'，唯一解析）。
- 终态实测：untranslated=14（恰白名单）、translated=1359、AssetCoverageLockTest 绿（下限 1300）。
- 验证：test build 两次独立全绿；runData 两次 written:0。
- PR #54 已开（base=batch4）：https://github.com/gt6-modern/gt6-modern/pull/54。CLAIMS 已直推 main。
- 五批累计：214+300+300+300+226 = 1340 条新译 + 白名单 14 = 1354 全覆盖。

## What Worked
- merge5 的「exact coverage」设计：missing/extra 双向零才通过，终批没有漏网。
- IUPAC i-省略两段式解析（先 strip 'ium' 再 strip 'um'）补齐了前批解析不了的 *bium/*trium 尾部。

## What Didn't Work
- technical.* 的 switch key 用点号不生效（目录路径是斜杠）——runData 后 census 仍显示 7 条未译才暴露；终批务必以 census 复核而不是假设。

## Next Steps
1. 合并链：#48→#49→#50→#51→#52→#54 依次 retarget main（每次 retarget 后 diff 收窄至该批 3 文件）。
2. 未来升级项：客户端支持 CJK-ext 字体后，把 14 条白名单升级为标准中文元素名并删除白名单断言（届时 zh==en 面应为空集）。
3. 术语线收官；无剩余积压。

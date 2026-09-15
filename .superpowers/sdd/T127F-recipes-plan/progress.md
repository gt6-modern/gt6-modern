# SDD ledger — plan: docs/PLANS/T127F-recipes-plan.md

基线：05c8e2c（2026-08-22）。

Task 1: complete (commits 05c8e2c..70100a7, review clean; 7 minor deferred: binding线性扫描缓存/注释与行为不符/javadoc/冗余断言/双字段速率债/模板在场不可达差异/mMaxChances D077已知限制)

Task 2: fix round 1/5 (2 Important open — 无花括号循环误标resolved风险/非RM receiver误套raw模板; 规格则 7/7 已过)

Task 2: fix round 1/5 (2 addressed, 0 open; commits 55c3235..8866a14)
Task 2: complete (commits 70100a7..8866a14, review clean; minors deferred: entry级resolved命名歧义/测试正则drift风险/死方法receiverOf/char字面量假设/嵌套无花括号for外层截断[保守方向]/报告自审一处引用不实)

Task 3: fix round 1/5 (1 Important open — 007误标29条Bath Pyrotheum行为dynamic-handler; 规格已过, 特别核实独立结论: 实现者判断成立)

Task 3: fix round 1/5 (1 addressed, 0 open; commits 650aa4f..c2841dc; scripts idempotent independently verified)
Task 3: complete (commits 8866a14..c2841dc, review clean after 1 fix; minors deferred: 007死分支/区间外断言偏弱/脚本硬编码映射与core非单一来源)

Task 4: fix round 1/5 (2 Important open — chance行枚举5组38行非3组/死代码守卫; 规格有条件通过, 特别裁定: 无漏迁, generalized流体+chance实战须写入D2简报)

Task 4: fix round 1/5 (commits ae4053d..7a7a21d — 勘误/守卫/Glycerol根因+NO误析修复连带迁移5条, 复审中)

Task 4: complete (commits c2841dc..7a7a21d, review clean after 1 fix; 硬性要求移交D2: 非100%chance实战+generalized混合行; minors deferred: registry()每decode重建681条/EUt断言强度)

Task 5 (D2): complete (commits 7a7a21d..bb321df, review clean; 12条Autoclave迁移穷尽可表达集[独立核实]; minors deferred: EUt=0旁路全局策略D081 revisit/环境限制⚠️full build未实机)

Task 6 (E): fix round 1/5 (2 Important open — D083理由勘误smelting codec/CokeOven24条误入R1桶应为material-pending; 零迁移经独立裁定正当: 形变矩阵本体在Handlers动态注册)

Task 6 (E): fix round 1/5 (2 addressed, 0 open; commits a912fba..2cf7fb6; 实现者39行修正比审查24条更准, 复审双向核验39=24+15)
Task 6 (E): complete (commits bb321df..2cf7fb6, review clean after 1 fix; 零迁移正当; minors deferred: Oil流体文案矛盾[EXPLICIT_CREATE无material绑定]/no-catalog-extraction硬编码evidence/modify-add启发式/build.gradle末行)

Task 7 (F): fix round 1/5 (1 Important open — D086/PARITY_MATRIX计数1711应为1709[296+415+998]; 规格则6/6已过, 闭包4/36结论独立核实正确)

Task 7 (F): fix round 1/5 (1 addressed, 0 open; commit 394fa61; 复审由控制者直接读diff完成: 恰两处数值勘误与审查处方逐字一致)
Task 7 (F): complete (commits 2cf7fb6..394fa61, review clean after 1 fix; minors deferred: HANDOFF策略不一致记录/starter manifest升级条件/fluidOutputs复用类型/dup检查顺序/lineSeparator跨OS[CI注意]/入库文档引用PLANS文件)

Final review: clean — T127F 可宣告完成, 无Critical/阻塞Important; 4条必收口修复+2条T127G前置已分派批F实现者单一收尾提交

Final fix: 591773e (7项收口: 表格分解/计划入库+引用闭合/.tmp ignore/javadoc勘误/死方法删除/compat DROP_PENDING行/T127G前置2条)
T127F: COMPLETE — 05c8e2c..591773e, 14 commits, 6批全部审查闭环, 最终审查clean. STOP before T127G.

# 独立复审：mydanyi 8 个 PR（issue #309/#311/#312/#313/#317/#319/#324/#325 的修复）

- 复审日期：2026-09-30；复审方式：**只读、对抗式**（读 blob/diff + legacy 仲裁，未跑构建）
- 复审人：dsh-captain；三条最严重发现由 captain **亲自复核**（非转述）
- 状态：**结论已定，但尚未发到 GitHub** —— 本会话 `github-write` 服务器的 `pull_request_review_write` 持续报 `unknown method`、`add_issue_comment` 报 `missing required parameter: owner`（同一 payload 先前可用，属工具层故障）。待恢复后按本文发出。

## 结论速览

| PR | 修什么 | 结论 | 必须修项 |
|---|---|---|---|
| #338 | #319 census 守卫路径 | **建议合并** | 无（1 条建议：裸路径回退补 `Files.isRegularFile`） |
| #334 | #311 chance==0 语义 | **建议合并** | 无（1 条建议：javadoc 标注 0 语义已被占用） |
| #336 | #313 juicer 模型接线 | **建议合并** | 无 |
| #337 | #317 cup 双基准 | **建议合并** | 无（建议 DECISIONS 落档 lava 语义、补跨容器一致性） |
| #332 | #309 legacy 守卫(P0) | 有条件合并 | D129 更正块须披露「skip 会让缺 submodule 环境的源级回归静默变绿」并给强制重跑策略 |
| #333 | #324 loot 解码 | 有条件合并 | 改写后的 GameTest **期望值镜像被测实现**，不能作为「掉落行为实证」；须改为独立期望或降级措辞 |
| #339 | #325 gametest 基线 | 有条件合并 | 守卫**只校验格式**（删一行 + `red_count` 改 13 照绿）；须加真实消费者或把措辞降级为「格式守卫」 |
| #335 | #312 form 词汇分叉 | **需修改** | ① fail-fast 守卫**零生产调用**却声称 "fails fast at startup"；② `matches()` 半归一（构造归一、匹配不归一 → `form_small_dust` 永不匹配） |

## 三条最严重发现（captain 亲自复核）

**A) #335 的 fail-fast 守卫在生产端零调用。** `git grep -n requireCatalogCoversRegistryForms` 仅命中：自身 javadoc/定义（`CatalogFormVocabulary.java:24,46`）+ `CatalogFormVocabularyTest.java:41,51`。其 CLAIMS 行与 javadoc 均声称「启动校验 / fails fast at startup」，而 `MaterialRecipeRule.java:42` 的静默 `Optional.empty()` **原样保留** ⇒ issue #312 的核心诉求「静默丢弃 → fail-closed」**未达成**。

**B) #335 `RecipeItemSelector` 构造归一但 `matches()` 不归一。** 构造器用归一路径校验，`:54` 匹配用原始 `formPath()` → `new CatalogMaterial(m,"small_dust")` 能构造成功但 `matches()` 期望 `form_dust_small`/实际 `form_small_dust` 失配。当前 214 处生产调用全用目录方言，故为**潜在**缺陷；但唯一相关测试只断言构造与 `formPath()`，**永远发现不了**。

**C) #333 的 GameTest 期望值镜像被测实现。** `OverworldOreMiningGameTests:80-84` 调 `SmallOreDrops.compute(SmallOreDropModifier.spec(carrier), …)`（与被测 modifier **同一函数、同一坐标**），`:87` 在镜像为空时回落 `block.asItem()` ⇒ **crushed 物未注册时该测试照样绿**，恰是 #324 的故障形态。

## 共同缺陷模式（8 个里 4 个命中）

**「新守卫靠自证」**：守卫只在测试里被调用（#335）· 期望值由被测实现自己推导（#333）· 断言在修复前后同绿（#337 名单基准断言）· 只校验格式不校验语义（#339）。共同点：**没人证明生产路径真的在跑**。

## 值得肯定的两点

- 各 PR body 都**主动披露**未验证项（#337 自纠 lava 断言、#334 标注未验证项），这种披露文化应保留；
- #336 是唯一把「测试绕过真实接线」缺口**真正闭合**的（`BAKED_MODEL_INSTALLERS` 进真实 `ModelEvent.ModifyBakingResult`，守卫在未接线时必红）。

## 未验证（诚实边界）

所有 PR 的 Docker/gradle 运行数字均未复跑（只读复审）。#334、#336 的「修复前必红」经**代码推演**独立确认；#332 的「有 submodule 通道一致性」、#339 的两轮 run 数字属**未验证**。
# P12-E02 S2 follow-up (b) 收尾裁定与待发条目

- 分支：`agent/captain/e02-machine-attachments-gametest`（提交 `36a6c7108`，已推）——**未开 PR**
- 基点：`178e9d0e9`（= #331 head）。**理由**：五条要验的修复只存在于 #331，main 尚未包含（已核：`main:MachineBlock.java` 无 `SideAttachmentInteractions` 引用），从 main 拉会让测试既不可能绿、也失去「缺修复即变红」的对照意义。
- **PR base 待定**：应指向 `agent/captain/e02-machine-attachments`（stacked），或等 #331 合并后再开。等 owner 定。
- **github-write 工具故障**：`pull_request_review_write` → `unknown method`；`add_issue_comment` / `issue_write` → `missing required parameter`（`owner`/`method` 明明在参数里）。同一 payload 先前可用 ⇒ 工具层故障。故本文先把裁定与待发条目落盘。

## 交付物（(b) 完成）

`MachineCoverGameTests.java`（新增 283 行）+ `data/gt6modern_e02covers/structure/e02covers.platform.nbt`（新增 112B，共用平台模板的副本）。**两个文件均为纯新增（`A`），未改任何既有测试、未动生产代码。**

- 命名空间隔离：`@GameTestHolder("gt6modern_e02covers")`；运行日志实证 `Enabled Gametest Namespaces: [gt6modern_e02covers]` → `5 tests are now running` ⇒ **只跑 5 条，存量 14 红一次未被拉起**。
- 绿：`All 5 required tests passed :)`。**7 组单独变异**各自按其预期变红（含 #8 的两个半面：信号暴露 + `updateNeighborsAt` 通知；以及「只摘空手卸载」的变异只红一条）。

## 三条裁定

### (i) #4 成型 controller —— 接受降级（已声明不覆盖）
只做**单方块等价**（真机器 + cover controller + shutter + 真红石块邻居 + 真 tick），断言**双向翻转**（未供电 INPUT_ON ⇒ 宿主 stopped ⇒ shutter 挡能量；controller 面放红石块 ⇒ 放行）。**未覆盖**：成型多方块结构的装配与「成型态才存在的策略读取」；原因：会变成结构装配工程，并与别的结构切片耦合；成型 controller 走**同一个** `tickServer` 刷新通道。

### (ii) #3 实机渲染 —— 标注无法覆盖（环境边界）
服务端 GameTest 覆盖「服务端 payload（tag + packet）」+ 注册代码路径；**实机渲染断言不到**（客户端环境边界，非未做）；**未引入**客户端测试基础设施。

### (iii) #8 共享红石映射几何 —— 不改 (b)，另开条目（见下）
**保留现状**：机器侧与 transport 宿主**完全一致**地使用共享 helper。理由：(b) 的授权是「把机器接上同一套 helper」，**不含重定共用语义**；只改机器侧会让两侧语义分叉，改共享侧则会同时改变**已验收的** transport 行为。

## 待发 issue（工具恢复后创建）：共享红石映射取侧可能与 legacy 相反

**现象（实测）**：发射器 cover 装机器 NORTH 面 ⇒ 消费者放 NORTH **不亮**、放 SOUTH **亮**（同时 `getSignal(machine, NORTH)==1`）⇒ 面 F 的 cover 只被 `F.getOpposite()` 侧消费者看到。

**机制**：`SideAttachmentInteractions.weakSignal/strongSignal` 用 `AttachmentDirections.attachmentSide(coverSide)` 取**被查询面**的附件（`L305-314`/`L318-327`）；而消费者调 `getSignal(emitterPos, d)` 时 `d` 是「消费者→发射器」方向。两个约定叠加后与直觉相反。

**已核对的 legacy 证据（起步用，非结论）**：`gregapi/cover/covers/CoverRedstoneEmitter.java`
- `:55` `getRedstoneOutStrong(byte aCoverSide, CoverData aData, byte aDefaultRedstone)`
- `:60` `getRedstoneOutWeak(byte aCoverSide, CoverData aData, byte aDefaultRedstone)`
- `:56` `return aData.mValues[aCoverSide] != 0 ? getRedstoneOutWeak(...) : 0;`
⇒ legacy 传入的是「**cover 自己所在的那一面**」并从该面发出 ⇒ 「cover 从自己那面发出」似与现代实现相反；但**还需核对 legacy 宿主侧**（谁在查询、传哪个方向）才能定案。

**验收（若判定为缺陷）**：面向消费者的那面装发射器 cover，消费者应读到非零强度；不得因此改变已验收的 transport 行为（必须改则需同步复核 transport 断言并在 DECISIONS 落档）；需覆盖 `weakSignal`/`strongSignal` 与 `getSignal`/`getDirectSignal`。

## 一处自我更正（值得记录）

实现者上一轮报「卸 cover 没有玩家路径」——**是错的**。`SideAttachmentInteractions.useWithoutItem:239-246` 就是空手 + shift 的卸载分支（并把 cover 物归还玩家）。因此 #1 的「卸」确实可达，现已断言并单独变异证红。**这条更正说明：先前的“不可达”结论若不落到代码行，会把一个真实存在的可达路径误判为缺口。**
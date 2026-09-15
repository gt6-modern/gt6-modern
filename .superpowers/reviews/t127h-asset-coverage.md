# T127H-ASSET-COVERAGE 全注册表资产覆盖核查报告

- 日期：2026-08-30 | 分支：agent/dsh-glm/t127h-asset-coverage | 基线：origin/main b1394bae
- 方法：AssetCoverageLockTest（JUnit，随 PR 落库为永久防回归锁）遍历全部注册面：
  blocks 3,198（ore/stoneLayer/decor/coloredClayPit/netherCrystal/catalogForm/catalogStandalone/catalogTransport/machine），
  items 6,175（materialForm/oreBlock/stoneLayer/decor/coloredClayPit/netherCrystal/catalogForm/Standalone/Transport/Machine/fluidBuckets）。

## 结论：机械缺口 = 0

| 资产面 | 覆盖 | 说明 |
|---|---|---|
| blockstate | 3,195/3,195 已审计全非空 | 例外 3 个地表水液体方块（sea_water/riverwater/water_dirty）避让在途 issue #39（fix-39-liquid-blockstates） |
| item model | 6,175/6,175 非空 | 含 681 流体桶模型 |
| lang(en+zh) | 100% 可解析非空 | 机器/运输族走设计内参数化族键（machine.gt6modern.<族> 26 族、transport.gt6modern.<族> 8 族），其余走 per-id 键 |
| 语言锁内容 | en/zh 键集完全相等（6,300=6,300）、零空值、零单侧键 | 此前只验行数；本次实测内容级 |

## 语义缺口（只列不修）

1. zh_cn 未翻译积压：1,354 个键 zh==en，全部为 material.gt6modern.*（T120 legacy 材料专名目录，待 T127H 术语审校批量翻译）。已由测试锁边界：超出该域或数量变化的未翻译面将使 AssetCoverageLockTest 失败。
2. 流体 still/flowing 纹理：在途 issue #38（implementer-glm52-b，0fe994eb；预检报告已交），本核查避让。
3. 地表水液体方块 blockstate：在途 issue #39（fix-39-liquid-blockstates），本核查避让；其翻译键已存在非空。

## 复核备注

- 4,900 个初扫「缺口」经分类全部为机器/运输参数化族键解析的假阳性（34 个族键 en+zh 均存在非空）。
- 防回归：AssetCoverageLockTest 四用例（blockstate+翻译、模型+翻译、语言键集/非空、未翻译积压边界）。

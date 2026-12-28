# Changelog

格式大致遵循 [Keep a Changelog](https://keepachangelog.com/)。版本号与 `dev/gradle.properties` 的 `version` 对齐。

## [0.3.0] - 2026-12-28

### Changed

- 定点交易搜索原点默认 **世界出生点**（`locateOriginMode=world_spawn`）；可改 `villager`
- 距出生点 **>64 区块** 时用 **32×32** 网格代理原点
- locate **两档扩圈**（adaptive → min(2×, searchRadius)）
- 交易 skip 过多（默认 8）后放松结构 id / 目的地区块去重，保证货架张数
- 每村民最多 **1** 张实时卷（`realtimeScrollChance`）
- 实时卷 locate **失败满 3 次销毁** + 火焰熄灭音；tooltip 显示剩余次数

### Config

- `locateOriginMode`、`originGridSwitchChunks`、`originGridSizeChunks`、`dedupeRelaxAfterSkips`、`realtimeMaxFails`

## [0.2.0] - 2026-12-28

### Changed

- 定点 / 实时材质区分：定点按维度套原版旗帜图案 `item_model` 占位（主世界 globe / 下界 piglin / 末地 skull / 未知 flow）；实时仍为纸
- 制图师结构卷默认出**定点**；`realtimeScrollChance` 默认 **0.05**；locate 失败不再降级为实时（跳过该 id）
- locate 搜索半径按 `structure_set` spacing **自适应**（`useAdaptiveSearchRadius`，`searchRadius` 为上限）
- 蓄力长音改客户端播放，松开 / 完成蓄力时停止

### Consume

- 实时 / 赌狗：locate 失败 **不消耗**
- 三种卷：不安全落地 **消耗**

### Config

- 新增 `realtimeScrollChance`、`useAdaptiveSearchRadius`（见 `effects.json`）

## [0.1.0] - 2026-12-28

### Added

- 结构传送卷轴：定点（anchored）、实时（realtime）、赌狗（gambler）
- 三本维度图鉴书（主世界 / 下界 / 末地）；制图师每本独立 **40%** 报价概率
- 制图师交易：加权抽取 **5～11** 张不重复结构卷；可选赌狗卷
- 分层配置 `config/structuretravel_config/`（`effects.json` + `structure_config/`）
- 内置原版结构规则表（村庄 / 废门 / 废弃营地等默认关闭）
- 存档级 `discovered.json`：未配置结构自动启用，并按 `structure_set` spacing 估交易 weight（读不到则 75）
- 传送前后特效：蓄力传送门音效/粒子；到达后黑暗、反胃、隐身、抗性、火焰抗性、水下呼吸
- 安全落地检索；已售目的地区块可选去重
- 打包脚本 `package.ps1` / `package.bat` → `dist/<version>/`

### Notes

- 目标运行时：Minecraft **26.3** / Fabric Loader **0.20.1** / Fabric API **0.169.0+26.3** / Java **25**
- 客户端与服务端安装**同一份** jar（`environment: *`）
- 自动估权 v1 主要使用公开 `spacing`，未读 `frequency`（见 docs 分析_03）

### Docs

- `docs/0.1/` 分析与计划基线；交接说明见 `交接_01_0.1使用说明与配置生成.md`

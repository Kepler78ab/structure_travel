# Structure Travel（结构传送卷轴）

Fabric 模组：制图师出售结构传送卷轴与维度图鉴书。目标 **Minecraft 26.3**。

| 项 | 值 |
|----|-----|
| Mod ID | `structuretravel` |
| 当前版本 | **0.2.0** |
| 环境 | `*`（**客户端与服务端安装同一份 jar**） |
| 许可 | CC0-1.0 |

## 依赖

| 依赖 | 版本 |
|------|------|
| Minecraft | 26.3 |
| Fabric Loader | ≥ 0.20.1 |
| Fabric API | 0.169.0+26.3（或兼容） |
| Java | ≥ 25 |

## 安装

1. 安装 Fabric Loader + Fabric API。  
2. 将 `dist/0.2.0/structuretravel-0.2.0.jar`（或自行打包产物）放入：
   - 客户端：`.minecraft/mods/`
   - 服务端：`<server>/mods/`
3. 双方版本一致后再进世界。

发布产物目录：`dist/<version>/`（含 `README.txt`）。

## 玩法摘要

- **制图师**交易：加权 **5～11** 张不重复结构卷（约 **95% 定点 / 5% 实时**）+ 赌狗 + 图鉴各 **40%**。  
- **定点卷轴**：村民锚点预 locate；材质按维度旗帜图案占位。  
- **实时卷轴**：使用时以玩家位置 locate；纸材质；locate 失败不消耗。  
- **赌狗卷**：随机结构；locate 失败不消耗；不安全落地消耗。  
- **图鉴书**：主世界 / 下界 / 末地。  
- locate 半径按结构 spacing 自适应（`searchRadius` 为上限）。

0.1 配置基线：[docs/0.1/交接_01_0.1使用说明与配置生成.md](docs/0.1/交接_01_0.1使用说明与配置生成.md)  
0.2 变更方案：[docs/0.2/计划_01_材质交易概率与蓄力体验.md](docs/0.2/计划_01_材质交易概率与蓄力体验.md)

变更记录：[CHANGELOG.md](CHANGELOG.md)

## 配置位置（首次启动自动生成）

```text
config/structuretravel_config/
  effects.json                 # 特效、交易数量、经济默认
  structure_config/
    default.json               # 由内置清单写出，可改；可加其它 *.json 覆盖
    *.json

<存档>/serverconfig/structuretravel/
  discovered.json              # 本档新发现结构（自动估权）
```

合并优先级（后者覆盖前者字段）：**内置 → 全局 structure_config → 存档 discovered**。

## 开发

| 路径 | 用途 |
|------|------|
| `dev/` | Gradle / IDEA 工程根 |
| `docs/` | 分析、计划、交接文档 |
| `dist/` | 打包输出（可进 git） |
| `package.bat` / `package.ps1` | 打可安装 jar |

```text
# 编译（Agent 以编译通过为准，不跑客户端）
cd dev
gradlew compileJava

# 打包 0.1.0 → dist/0.1.0/
..\package.bat
# 或
..\package.ps1 -Version 0.1.0
```

IDEA：Open → `structure-travel/dev` → Loom 的 **Minecraft Client** 本地自测。

## 文档索引（0.1）

见 [docs/0.1/final_analysis/分析_01_文件索引.md](docs/0.1/final_analysis/分析_01_文件索引.md)。

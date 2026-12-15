# Timeless and Classics Zero — For Server Support

面向 **Minecraft 1.20.1 Forge** 的 TaCZ 定制分支，重点优化服务端表现。

## 来源与授权

- 上游：[MCModderAnchor/TACZ](https://github.com/MCModderAnchor/TACZ)，分支 `1.20.1`，版本 `1.2.0`
- 许可证：**GPL-3.0**（代码）；默认枪包素材遵循上游的 **CC BY-NC-ND 4.0** 声明
- 本仓库为个人定制分支，非官方发布，与原作者无关联

## 这个分支做了什么

在保留原版功能与玩法逻辑的前提下，对热路径做等价性能优化。

### 服务端

| 模块 | 优化 |
| --- | --- |
| `LivingEntityMixin` | 空闲实体快速返回，避免对每个实体每 tick 跑完整枪械逻辑 |
| `SyncedEntityData` / `DataHolder` / `SyncedDataKey` | 同步写入改用单次遍历与复用容器，去掉 stream 管道 |
| `EntityKineticBullet` | 每 tick 去掉 `ClipContext` 构造，速度更新改标量写入；保留实体子弹与原版伤害 |
| `BlockRayTrace` | 内联 DDA 射线，去掉 lambda 与流体查询开销 |
| `SoundManager` | 枪声广播改普通循环，去掉 stream + 捕获 lambda + 每玩家 supplier |
| `GunPackLoader` / `NamespaceFilteredPackResources` | 目录形式枪包去掉 `SecureJar.from` 全量索引；专用服务端跳过 assets 索引 |

实测（JVM 微基准）：射线 3/16/64/256 格 = 796/1078/3485/10969 ns；同步写入 625→302 ns（−51.6%）；枪包加载 550→3 ms（−99.5%）。

### 客户端渲染

| 模块 | 优化 |
| --- | --- |
| `BedrockCubeBox` / `BedrockCubePerFace` | 手写 4×4 变换，避免每顶点四元数分配 |
| `BedrockPart` | 复用临时四元数与不可变 cube 视图 |
| `BedrockModel` | 复用 delegate renderer 列表 |
| `BedrockGunModel` | 静态附件类型快照，去掉每帧 lambda |
| `ModernKineticGunItem` | 无 Lua 脚本时跳过脚本 API 构造 |

## 仓库内容范围

本仓库开源**源码、构建脚本与文档**。以下内容未包含，请自行从上游获取：

- `src/main/resources/assets/tacz/custom/tacz_default_gun/` — 默认枪包素材（音效、贴图、模型），
  遵循上游的 **CC BY-NC-ND 4.0**，不从本仓库重新分发。可从
  [上游 TACZ](https://github.com/MCModderAnchor/TACZ) 的 `1.20.1` 分支获取后放回该目录。
- `libs/` — 构建依赖 jar（Oculus、SimpleBedrockModel），从上游 release 或 Maven 获取。
- `src/main/reserve repository/` — 建模源文件（bbmodel），不参与构建。

## 构建

需要 JDK 17、Gradle（仓库自带 wrapper）以及上述枪包素材：

```bash
# 先把默认枪包素材放回 src/main/resources/assets/tacz/custom/tacz_default_gun/
./gradlew build
```

成品在 `build/libs/`。运行服务端需要 Forge 1.20.1-47.3.19 或更高。

## 未包含的功能改动

本仓库不包含 mesh/poly_mesh 支持，也不修改伤害模型（不使用 hitscan、不接入 Bukkit）。
枪口烟雾按上游原版行为保留。

## 已知限制

开发环境无 GPU，未做客户端实机 FPS 测量；上表数字来自 JVM 微基准与调用次数统计。

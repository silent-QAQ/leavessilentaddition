# 0142-0149 Patch Recovery Attribution

本文档用于恢复 `0142-0149` 这一批功能时，明确区分三类归属，避免再次把“受管 patch 链”和“仓库直管源码”混在一起。

## 三类归属

### 1. `minecraft-patches` 受管

- 目录：`leaves-server/minecraft-patches/...`
- 对应输出：`leaves-server/src/minecraft/java/...`
- 适用内容：NMS / Minecraft 侧行为修改
- 验证方式：`.\gradlew.bat :leaves-server:rebuildMinecraftPatches`

### 2. `paper-patches` 受管

- 目录：`leaves-server/paper-patches/...`
- 对应输出：`paper-server/src/main/java/...`
- 适用内容：Paper / CraftBukkit / paper-server 侧源码修改
- 验证方式：`.\gradlew.bat :leaves-server:rebuildPaperServerPatches`

### 3. `leaves-server/src/main/java` 直管源码

- 目录：`leaves-server/src/main/java/...`
- 适用内容：Leaves 自有源码，例如：
  - `org/leavesmc/leaves/LeavesConfig.java`
  - `org/leavesmc/leaves/command/...`
  - `org/leavesmc/leaves/util/...`
- 说明：
  - 这部分不是 `paper-patches` 受管导出链的一部分
  - `rebuildPaperServerPatches` 不会为这部分自动生成 numbered patch
  - 如需正式发布补丁包，需要额外整理一套独立发布材料

## 0142-0149 归属表

| 编号 | 功能 | minecraft-patches 受管 | paper-patches 受管 | leaves-server/src/main/java 直管源码 |
|---|---|---|---|---|
| `0142` | 传送门去光照区域控制 | `ca/spottedleaf/moonrise/paper/PaperHooks.java` | 无 | `org/leavesmc/leaves/command/NoLightCommand.java` `org/leavesmc/leaves/util/PortalNoLightSavedData.java` `org/leavesmc/leaves/LeavesConfig.java` 中命令注册 |
| `0143` | 坚韧玫瑰 | `net/minecraft/world/level/block/WitherRoseBlock.java` | 无 | 无 |
| `0144` | 潜影盒 CCE 抑制器重引入 | `net/minecraft/world/level/block/ShulkerBoxBlock.java` `net/minecraft/core/dispenser/ShulkerBoxDispenseBehavior.java` | 无 | `org/leavesmc/leaves/LeavesConfig.java` 中 `shulker-box-cce-reintroduced` 配置与校验 |
| `0145` | `/creeper` 与头颅规则 | `net/minecraft/world/entity/monster/Creeper.java` `net/minecraft/world/entity/monster/skeleton/Skeleton.java` `net/minecraft/world/entity/player/Player.java` | 无 | `org/leavesmc/leaves/command/CreeperCommand.java` `org/leavesmc/leaves/LeavesConfig.java` |
| `0146` | 易碎深板岩 / 黑曜石 / 矿石 | `net/minecraft/world/level/block/state/BlockBehaviour.java` | 无 | `org/leavesmc/leaves/LeavesConfig.java` |
| `0147` | 还原发射器给硫方怪穿装备 Bug | `net/minecraft/world/entity/monster/cubemob/SulfurCube.java` | 无 | `org/leavesmc/leaves/LeavesConfig.java` |
| `0148` | 硫方怪岩浆伤害归属给塞入岩浆块的玩家 | `net/minecraft/world/entity/monster/cubemob/SulfurCube.java` | 无 | 无 |
| `0149` | 船拴绳弹性距离 / 断裂距离配置化 | `net/minecraft/world/entity/vehicle/boat/AbstractBoat.java` | 无 | `org/leavesmc/leaves/LeavesConfig.java` |

## 当前恢复结论

- `0142-0149` 不能简单理解成“全都回到 numbered patch”
- 其中：
  - `minecraft-patches` 侧需要恢复进正式受管序列
  - `leaves-server/src/main/java` 侧需要作为仓库直管源码单独整理
- 当前仓库的 `rebuildMinecraftPatches` / `rebuildPaperServerPatches` 只会重建现有受管序列，不会自动把 `0142+` 新编号纳入正式链

## 0142 当前状态

### 已确认的内容

- `0142` 的 Minecraft 侧真实改动是：
  - `leaves-server/src/minecraft/java/ca/spottedleaf/moonrise/paper/PaperHooks.java`
- `0142` 的直管源码侧真实改动是：
  - `leaves-server/src/main/java/org/leavesmc/leaves/command/NoLightCommand.java`
  - `leaves-server/src/main/java/org/leavesmc/leaves/util/PortalNoLightSavedData.java`
  - `leaves-server/src/main/java/org/leavesmc/leaves/LeavesConfig.java` 中 `NoLightCommand.INSTANCE.register();`

### 已整理的恢复材料

- `recovery-patches/0142/0142-minecraft-managed.patch`
  - 对应 `minecraft-patches` 受管侧
  - 内容是 `PaperHooks.java` 的最小功能 patch
- `recovery-patches/0142/0142-leaves-main-direct.patch`
  - 对应 `leaves-server/src/main/java` 直管源码侧
  - 内容包含：
    - `LeavesConfig.java` 的 `NoLightCommand` 导入与注册
    - `NoLightCommand.java`
    - `PortalNoLightSavedData.java`

### 已验证的限制

- 无论是：
  - 修改受管 worktree 后执行 `:leaves-server:rebuildMinecraftPatches`
  - 在上游链提交后执行 `:leaves-server:rebuildMinecraftPatches`
  - 手工放回 `0142-*.patch` 后执行 `:leaves-server:rebuildMinecraftPatches`
- 结果都会回到当前正式序列 `0001-0141`
- 也就是说，`0142` 目前还没有进入“正式受管编号链”

## 0143 当前状态

### 归属

- 仅属于 `minecraft-patches` 受管侧
- 不涉及 `paper-patches`
- 不涉及 `leaves-server/src/main/java` 直管源码

### 已确认的内容

- 文件：
  - `leaves-server/src/minecraft/java/net/minecraft/world/level/block/WitherRoseBlock.java`
- 实际差异：
  - `mayPlaceOn(...)` 从
    - `return state.is(BlockTags.SUPPORTS_WITHER_ROSE);`
  - 改为
    - `return super.mayPlaceOn(state, level, pos) || state.is(BlockTags.SUPPORTS_WITHER_ROSE);`

### 已整理的恢复材料

- `recovery-patches/0143/0143-minecraft-managed.patch`
  - 对应历史命名：
    - `leaves-server/minecraft-patches/features/0143-Add-resilient-wither-rose-placement.patch`

### 当前结论

- `0143` 是标准的单文件 Minecraft 侧行为 patch
- 它比 `0142` 简单，不需要额外拆分直管源码部分

## 0144 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/level/block/ShulkerBoxBlock.java`
  - `net/minecraft/core/dispenser/ShulkerBoxDispenseBehavior.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - `org/leavesmc/leaves/LeavesConfig.java` 中 `shulker-box-cce-reintroduced` 配置与校验

### 已确认的内容

- Minecraft 侧职责：
  - 比较器读取特定命名潜影盒时走容器读数路径，重新触发 `ClassCastException` 型更新抑制器
  - 发射器放置可用潜影盒时移除其自定义名称，避免成品继续保留触发名
- 直管源码侧职责：
  - 将原布尔配置改为字符串规则
  - 支持 `true` / `false` / 自定义字符串
  - `true` 时兼容两种默认名称：
    - `更新抑制器`
    - `updateSuppression`

### 已整理的恢复材料

- `recovery-patches/0144/0144-minecraft-managed.patch`
  - 对应历史命名：
    - `leaves-server/minecraft-patches/features/0144-Reintroduce-shulker-box-CCE-update-suppressor.patch`
- `recovery-patches/0144/0144-leaves-main-direct.patch`
  - 对应 `leaves-server/src/main/java` 直管源码侧

### 当前结论

- `0144` 是典型的“Minecraft 受管 + LeavesConfig 直管源码”混合项
- 不属于 `paper-patches` 受管链

## 0145 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/entity/monster/Creeper.java`
  - `net/minecraft/world/entity/monster/skeleton/Skeleton.java`
  - `net/minecraft/world/entity/player/Player.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - `org/leavesmc/leaves/command/CreeperCommand.java`
  - `org/leavesmc/leaves/LeavesConfig.java`

### 已整理的恢复材料

- `recovery-patches/0145/0145-minecraft-managed.patch`
- `recovery-patches/0145/0145-leaves-main-direct.patch`

### 当前结论

- `0145` 只保留 `/creeper`、`super-charged-creeper`、`player-drop-head` 相关 hunks
- 已显式排除同文件中的其它历史改动

## 0146 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/level/block/state/BlockBehaviour.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - `org/leavesmc/leaves/LeavesConfig.java`

### 已整理的恢复材料

- `recovery-patches/0146/0146-minecraft-managed.patch`
- `recovery-patches/0146/0146-leaves-main-direct.patch`

### 当前结论

- `0146` 只保留 `soft-deepslate` / `soft-obsidian` / `soft-ores`
- 已排除 `BlockBehaviour.java` 中其它不属于本功能的历史差异

## 0147 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/entity/monster/cubemob/SulfurCube.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - `org/leavesmc/leaves/LeavesConfig.java`

### 已整理的恢复材料

- `recovery-patches/0147/0147-minecraft-managed.patch`
- `recovery-patches/0147/0147-leaves-main-direct.patch`

### 当前结论

- `0147` 只恢复“发射器给硫方怪穿装备”的旧行为开关

## 0148 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/entity/monster/cubemob/SulfurCube.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - 无

### 已整理的恢复材料

- `recovery-patches/0148/0148-minecraft-managed.patch`

### 当前结论

- `0148` 仅为 SulfurCube 热伤害来源归属修复
- 不需要额外配置项

## 0149 当前状态

### 归属

- `minecraft-patches` 受管侧：
  - `net/minecraft/world/entity/vehicle/boat/AbstractBoat.java`
- `paper-patches`：
  - 无
- `leaves-server/src/main/java` 直管源码侧：
  - `org/leavesmc/leaves/LeavesConfig.java`

### 已整理的恢复材料

- `recovery-patches/0149/0149-minecraft-managed.patch`
- `recovery-patches/0149/0149-leaves-main-direct.patch`

### 当前结论

- `0149` 只恢复船拴绳弹性距离与断裂距离配置化

## 下一步建议

1. 先继续逐项拆分 `0142-0149`
2. 对每一项分别整理：
   - 受管链材料
   - 直管源码材料
3. 最后视需要额外建立一套 `leaves-patches` 发布包，用来承载 `leaves-server/src/main/java` 这部分功能改动
## Current Runtime Status (2026-07-02)

- The following direct-source pieces are now confirmed present in the packaged runtime JAR:
  - `0142` `NoLightCommand` registration in `LeavesConfig.java`
  - `0144` `shulker-box-cce-reintroduced` config wiring in `LeavesConfig.java`
  - `0145` `CreeperCommand` registration plus `command-creeper`, `super-charged-creeper`, `player-drop-head`
  - `0146` `soft-deepslate`, `soft-obsidian`, `soft-ores`
  - `0147` `restore-sulfur-cube-dispenser-equip-bug`
  - `0149` `boat-leash-elastic-distance`, `boat-leash-snap-distance`
- `leaves-patches/` and `recovery-patches/` remain release/recovery artifacts only; they do not enter packaging unless their contents are also restored into the active source / managed patch chains.

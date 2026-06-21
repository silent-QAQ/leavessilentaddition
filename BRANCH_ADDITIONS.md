# 本分支相较上游 Leaves 的新增内容说明

本文档用于说明当前分支在上游 `Leaves dev/26.2` 基础上额外加入的功能、补丁和配置项，方便后续维护、合并、发布与回溯。

## 总览

当前分支除继承上游 Leaves 原有功能外，额外加入了以下几类自定义内容：

- 假人增强与 Carpet 风格控制扩展
- 大木桶功能
- 传送门去光照区域控制
- 坚韧玫瑰
- 潜影盒 CCE 更新抑制器重新引入
- 苦力怕命令与头颅相关规则
- 易碎深板岩 / 黑曜石 / 矿石
- 还原“发射器给硫方怪穿装备”旧 Bug
- 非法物品合成配方系统

这些内容一部分已经整理为正式 numbered patch，另一部分仍以本地补丁包形式存在。

## 1. 假人增强与 Carpet 风格控制扩展

本分支包含一个额外的本地补丁包：

- `fakeplayer-carpet-controls.patch`

该补丁不是上游 Leaves 原生内容，主要在 Leaves 现有 fakeplayer 基础上补充了更接近 Carpet `/player` 体系的控制能力。

### 已加入的能力

- 支持更完整的 `/player` 风格假人控制
- 增加 `keepi`、`replenish`、`replenishchest` 等子命令
- 增强假人的移动、视角、跳跃、潜行、疾跑、攻击、使用、停止、下马等控制
- 假人背包 GUI 增加中文化与动作按钮
- GUI 中通过“点击按钮触发指令”的方式操作，而不是直接调用内部逻辑
- 强化左键与右键模拟

### 已补的关键行为

- `slot 9`、`slot 10` 的左键动作不仅能攻击实体，也能模拟破坏方块
- `slot 11` 的右键动作不仅能交互，也能模拟放置等右键行为
- `keepi` 已补成真实可用的死亡保留开关
- `replenish` 已补成真实可用的自动补货
- `replenishchest` 已补成真实可用的附近容器补货
- 手持物品耗尽时，可从假人背包、末影箱、背包内潜影盒、末影箱内潜影盒、附近容器中补到手上

### 相关代码位置

- `leaves-server/src/main/java/org/leavesmc/leaves/command/bot/PlayerCommand.java`
- `leaves-server/src/main/java/org/leavesmc/leaves/bot/ServerBot.java`
- `leaves-server/src/main/java/org/leavesmc/leaves/bot/BotUtil.java`

## 2. 大木桶功能

正式补丁：

- `leaves-server/minecraft-patches/features/0140-Add-large-barrel-pairing.patch`
- `leaves-server/minecraft-patches/features/0141-Refine-large-barrel-interactions.patch`

### 功能说明

- 模仿 carpettisaddition 风格，引入“大木桶”
- 两个木桶只要满足“背对背”条件，就能组成类似大箱子的双容器
- 不要求像大箱子那样只支持水平同向，还支持不同方向组合
- 支持上下纵向排列，只要满足背对背即可组成大木桶
- 为大木桶提供独立标题文本，而不是复用普通木桶或大箱子标题
- 比较器读取大木桶时，红石信号规则与大箱子保持一致
- 已继续检查并补强与漏斗 / Hopper 的交互，使其更接近双容器视角

## 3. 传送门去光照控制

正式补丁：

- `leaves-server/minecraft-patches/features/0142-Add-no-light-portal-region-hook.patch`

### 功能说明

- 新增 `/nolight` 命令
- 可对一片区域内的地狱传送门和末地传送门关闭或恢复发光
- 用途是让指定区域传送门不再提供光照

### 相关命令

- `/nolight <x1> <y1> <z1> <x2> <y2> <z2> true`
- `/nolight <x1> <y1> <z1> <x2> <y2> <z2> false`

其中：

- `true` 表示关闭该区域内传送门光照
- `false` 表示恢复该区域内传送门光照

## 4. 坚韧玫瑰

正式补丁：

- `leaves-server/minecraft-patches/features/0143-Add-resilient-wither-rose-placement.patch`

### 功能说明

- 凋零玫瑰允许种植在任意方块上
- 例如可以直接种在地狱砖块等原本不允许种植的方块上

## 5. 潜影盒 CCE 更新抑制器重新引入

正式补丁：

- `leaves-server/minecraft-patches/features/0144-Reintroduce-shulker-box-CCE-update-suppressor.patch`

### 功能说明

- 重新引入基于 `ClassCastException` 的潜影盒更新抑制器
- 作用场景是使用比较器读取带有非 `Inventory` 类方块实体的潜影盒时触发的旧机制
- 仅在较新版本兼容语境下重新提供该能力

### 配置项

- `modify.minecraft-old.block-updater.shulker-box-cce-reintroduced`

### 配置规则

- `false`：关闭功能
- `true`：命名为 `更新抑制器` 或 `updateSuppression` 的潜影盒可用于制作更新抑制器
- 其它字符串：命名为该字符串的潜影盒可用于制作更新抑制器

### 附加行为

- 可用作更新抑制器的潜影盒被发射器放置时，会自动清除其自定义名称

## 6. 苦力怕命令与头颅规则

正式补丁：

- `leaves-server/minecraft-patches/features/0145-Add-creeper-command-and-head-rules.patch`

### 功能说明

- 新增 `/creeper` 命令
- 可在指定玩家附近制造一次苦力怕爆炸
- 爆炸只伤害实体，不破坏方块
- 增强闪电苦力怕的多头颅掉落逻辑
- 增加玩家被闪电苦力怕击杀时掉头规则

### 配置项

- `modify.command-creeper`
- `modify.super-charged-creeper`
- `modify.player-drop-head`

### 说明

- `command-creeper` 为字符串型开关，默认值为 `false`
- `super-charged-creeper` 为布尔开关
- `player-drop-head` 为布尔开关

## 7. 易碎深板岩 / 黑曜石 / 矿石

正式补丁：

- `leaves-server/minecraft-patches/features/0146-Add-soft-deepslate-obsidian-and-ores.patch`

### 功能说明

- `soft-deepslate`
  - 启用后深板岩及其变种硬度与石头 / 圆石一致
- `soft-obsidian`
  - 启用后黑曜石硬度与末地石一致
- `soft-ores`
  - 启用后矿石硬度与其对应母岩保持一致
  - 例如石头矿石、深板岩矿石、下界矿石会分别按对应基底硬度处理

### 配置项

- `modify.soft-deepslate`
- `modify.soft-obsidian`
- `modify.soft-ores`

## 8. 还原“发射器给硫方怪穿装备”旧 Bug

正式补丁：

- `leaves-server/minecraft-patches/features/0147-Restore-sulfur-cube-dispenser-equip-bug.patch`

### 功能说明

- 恢复 26.2 预览期曾出现、后来被修复的一个旧行为
- 启用后允许发射器再次给硫方怪穿装备

### 配置项

- `modify.restore-sulfur-cube-dispenser-equip-bug`

## 9. 非法物品合成配方系统

这部分属于本分支新增能力，核心实现位于：

- `leaves-server/src/main/java/org/leavesmc/leaves/util/IllegalItemRecipeHelper.java`

配置定义位于：

- `leaves-server/src/main/java/org/leavesmc/leaves/LeavesConfig.java`

### 配置分类

- `modify.illegal-item-recipes.enable`
- `modify.illegal-item-recipes.reinforced-deepslate`
- `modify.illegal-item-recipes.bedrock`
- `modify.illegal-item-recipes.barrier`
- `modify.illegal-item-recipes.end-portal-frame`
- `modify.illegal-item-recipes.light-15`
- `modify.illegal-item-recipes.light-lower`

### 配方内容

- 强化深板岩
  - 四角使用砂岩
  - 十字位使用深板岩
  - 中心使用下界合金锭
- 基岩
  - 八个深板岩围绕一个强化深板岩
- 屏障
  - 使用基岩合成
- 末地传送门框架
  - 可合成 `x3`
- 光源方块 `15`
  - 使用火把与玻璃瓶合成
- 更低等级光源方块
  - 由更高一级光源方块和玻璃板递降合成

### 已处理的问题

此前重载或清理非法配方时会出现日志警告：

- `Tried to load unrecognized recipe: leaves:illegal_item_recipe_* removed now.`

本分支已修复该问题，做法是：

- 仅在配方实际存在时才调用 `Bukkit.removeRecipe(...)`

因此不会再无条件删除不存在的非法配方并刷出警告。

## 10. 补丁导出状态

目前这批分支增量中，已整理成正式 numbered feature patch 的主要有：

- `0140` 大木桶基础配对
- `0141` 大木桶交互细化
- `0142` 传送门去光照区域控制
- `0143` 坚韧玫瑰
- `0144` 潜影盒 CCE 更新抑制器重新引入
- `0145` 苦力怕命令与头颅规则
- `0146` 易碎深板岩 / 黑曜石 / 矿石
- `0147` 发射器给硫方怪穿装备旧 Bug 还原

仍需特别注意的本地补丁包：

- `fakeplayer-carpet-controls.patch`

它包含了当前分支最重的一组假人扩展能力，如果后续要正式并入 patch 序列，建议单独拆分、编号并补说明头。

## 11. 总结

相较上游 Leaves，本分支的主要方向不是通用性能或基础兼容修复，而是额外强化了：

- 技术生存 / 红石玩法相关特性
- 假人操作与脚本化控制
- 原版旧机制或旧 Bug 的可配置回归
- 非法物品、特殊方块和特殊容器玩法扩展

如果后续要对外发布，建议把本文档与对应 patch 一并保留，便于区分“上游 Leaves 自带能力”和“本分支私有增强”。

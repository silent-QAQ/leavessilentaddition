# Leaves Patches Release Pack

这是基于当前 `recovery-patches/0142-0149` 整理出的正式发布包目录。

## 目的

- 将 `0142-0149` 的恢复材料整理成可发布、可阅读、可继续维护的目录
- 明确区分：
  - `minecraft-patches` 受管侧材料
  - `leaves-server/src/main/java` 直管源码侧材料
- 方便后续：
  - 手工恢复
  - 分支迁移
  - 对外发布
  - 继续拆分进正式 patch 序列

## 目录规则

- 每个功能使用一个独立目录，格式：
  - `0142-功能名`
- 每个目录内可能包含两类 patch：
  - `xxxx-minecraft-managed.patch`
  - `xxxx-leaves-main-direct.patch`

说明：

- `*-minecraft-managed.patch`
  - 表示该功能对应 `leaves-server/minecraft-patches/...` 侧的恢复材料
  - 对应 `leaves-server/src/minecraft/java/...`
- `*-leaves-main-direct.patch`
  - 表示该功能对应 `leaves-server/src/main/java/...` 的直管源码恢复材料
  - 这部分不是 `paper-patches` 受管导出链

## 当前包含

- `0142-no-light-portal-region`
- `0143-resilient-wither-rose`
- `0144-shulker-box-cce-reintroduced`
- `0145-creeper-command-and-head-rules`
- `0146-soft-deepslate-obsidian-ores`
- `0147-sulfur-cube-dispenser-equip-bug`
- `0148-sulfur-cube-magma-damage-attribution`
- `0149-boat-leash-config`

## 重要说明

- 这套目录是“发布包”和“恢复材料包”，不是已经重新纳入 paperweight 正式受管编号链的证明
- 当前 `rebuildMinecraftPatches` / `rebuildPaperServerPatches` 仍然不会自动把 `0142+` 新编号纳入正式序列
- 如果后续要把这些内容重新塞回正式 numbered patch 序列，需要额外处理序列管理本身

## 相关文档

- `PATCH_RECOVERY_0142_0149.md`
- `BRANCH_ADDITIONS.md`

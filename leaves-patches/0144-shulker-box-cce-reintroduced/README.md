# 0144 Shulker Box CCE Reintroduced

- 功能：重新引入基于潜影盒比较器读取的 CCE 更新抑制器
- 包含：
  - `0144-minecraft-managed.patch`
  - `0144-leaves-main-direct.patch`
- 说明：
  - Minecraft 侧负责比较器读取与发射器清名逻辑
  - Leaves 主源码侧负责 `shulker-box-cce-reintroduced` 配置与校验

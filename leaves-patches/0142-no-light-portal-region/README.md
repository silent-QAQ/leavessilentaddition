# 0142 No Light Portal Region

- 功能：区域内关闭/恢复地狱传送门与末地传送门光照
- 包含：
  - `0142-minecraft-managed.patch`
  - `0142-leaves-main-direct.patch`
- 说明：
  - Minecraft 侧负责 portal light hook
  - Leaves 主源码侧负责 `/nolight` 命令与区域存档逻辑

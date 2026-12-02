# Block Filter

一个用于 **Minecraft 26.3 (Fabric)** 的客户端方块显示过滤 Mod。支持选择单个或多个指定方块，将世界中的其他方块**完全隐藏**或转为**半透明**，方便建筑、探矿、查找特定方块或调试结构。

- **作者**：[Tiking-owo](https://github.com/Tiking-owo)
- **仓库**：[https://github.com/Tiking-owo/blockfilter](https://github.com/Tiking-owo/blockfilter)
- **支持版本**：Minecraft `26.3` / Fabric Loader `>= 0.20.0` / Fabric API
- **渲染兼容**：同时支持原版渲染管线与 **Sodium (`0.9.2+mc26.3`)**

---

## 功能特性

- **自定义多选 / 单选方块**：仅保留选中的方块正常显示，其他方块（含普通方块、流体与方块实体）自动隐藏或半透明化。
- **双渲染模式**：
  - **完全隐藏 (`HIDE`)**：跳过未选中方块的网格渲染，并自动处理相邻面剔除，避免目标方块被邻接方块遮挡面。
  - **半透明 (`TRANSLUCENT`)**：未选中方块以可调不透明度（`10–255`，默认 `45`）渲染，便于保留空间参照。
- **GUI 图形界面**：
  - 支持按中/英文方块名与方块 ID 实时搜索。
  - 支持列表点击多选、筛选「仅已选」、一键「添加准星方块」、清空已选。
  - 支持在 GUI 内直接自定义 Mod 快捷键。
- **快捷键操作**（可在 GUI 或游戏按键设置中修改）：
  - `F7`：**准星单显** — 每次按下立即切换为只显示当前准星对准的方块并开启过滤。
  - `F8`：**开关过滤** — 快速开启或关闭方块过滤。
  - `F9`：**打开界面** — 打开 Block Filter 设置界面。
- **客户端指令**（`/bf` 与 `/blockfilter` 均可）：
  - `/bf` 或 `/bf gui` — 打开设置界面
  - `/bf toggle` / `/bf on` / `/bf off` — 开关过滤
  - `/bf mode hide` / `/bf mode translucent` — 切换完全隐藏 / 半透明模式
  - `/bf alpha <10-255>` — 设置半透明不透明度
  - `/bf add [方块ID]` — 添加指定方块（省略参数则添加准星对准的方块）
  - `/bf remove [方块ID]` — 移除指定方块（省略参数则移除准星对准的方块）
  - `/bf list` — 查看当前已选方块列表
  - `/bf clear` — 清空所有已选方块

---

## 安装与构建

### 使用方法
1. 确保已安装 **Fabric Loader >= 0.20.0** 与对应版本的 **Fabric API**（Minecraft `26.3`）。
2. 将构建好的 `blockfilter-1.0.0.jar` 放入游戏目录的 `mods/` 文件夹中。
3. 配置文件会自动保存至 `config/blockfilter.json`。

### 从源码构建
需要 **JDK 25**：

```bash
./gradlew build
```

构建产物位于 `build/libs/blockfilter-1.0.0.jar`。

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。

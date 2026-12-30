# Lucidity · Fabric 26.x

基于 [原作者的 mc26.x 分支](https://github.com/hotpad100c/lucidity2.0/tree/mc26.x)。本分支为 26.1 系列和 26.2 提供客户端构建，保留上游 26.3 的构建配置。

## 安装

使用 Java 25 和 Fabric Loader 0.19.5。按游戏版本选择一行，将 Lucidity 和三项前置模组一起放入客户端的 `mods` 目录。默认使用 **X + V** 打开配置。

| Minecraft | Lucidity 文件后缀 | [Fabric API](https://modrinth.com/mod/fabric-api) | [MaLiLib](https://modrinth.com/mod/malilib) | RyansRenderingKit 2.2.0 |
| --- | --- | --- | --- | --- |
| 26.1、26.1.1、26.1.2 | `+26.1.jar` | 0.155.3+26.1.2 | 0.28.12 | [26.1 版](https://jitpack.io/com/github/hotpad100c/ryansrenderingkit/2.2.0-mc26.1/ryansrenderingkit-2.2.0-mc26.1.jar) |
| 26.2 | `+26.2.jar` | 0.161.0+26.2 | 0.29.6 | [26.2 版](https://jitpack.io/com/github/hotpad100c/ryansrenderingkit/2.2.0-mc26.2/ryansrenderingkit-2.2.0-mc26.2.jar) |

Sodium 为可选模组。26.1 和 26.1.1 使用 Sodium 0.8.9，26.1.2 和 26.2 可使用各自对应的 0.9.2。Lucidity 已包含选择性渲染，请移除独立的 Selective Rendering 模组。

[Emergency Exit](https://github.com/Shader-Escape/emergency-exit) 已内嵌。26.1 系列构建使用其 CC0 版本 `0.1.5-26.1.2`，只将内嵌副本的 Minecraft 依赖范围调整为 `~26.1`，保留原始类文件。

## 26.1.2 投掷物轨迹

按 **X + V** 打开配置，在 **功能 → 实体与生物 → 投掷物轨迹** 找到模式按钮。左键按下列顺序循环，右键反向切换。若绑定了快捷键，关闭后再开启会恢复上次选择的范围。

- **禁用**（默认）隐藏所有轨迹和落点。
- **所有投掷物** 显示自己、其他玩家和生物的手持预览，以及 128 格内支持的飞行投射物。
- **仅自己** 保留自己的手持预览和客户端确认由自己发射的投射物，隐藏其他来源及归属不明的投射物。

轨迹线使用边缘抗锯齿和局部曲线插值。主手或副手持有末影珍珠、雪球、鸡蛋时，轨迹默认依次为紫色、淡灰色、浅黄色，可在该项设置里分别调色。蓝色和棕色鸡蛋沿用鸡蛋配色。

细线延伸到预测接触点，同色线框标出命中前 1 个游戏刻的投掷物碰撞箱。末影珍珠的预计传送位置在框的底面中心。原版投掷有随机散布，目标移动也会影响实际落点。这些改动仅在 26.1.2 生效，仍使用上表的 `+26.1.jar`。

## 构建与测试

在仓库根目录使用 JDK 25 运行以下命令。Windows 下请将 `./gradlew` 换为 `gradlew.bat`。

```sh
./gradlew :26.1:buildAndCollect :26.2:buildAndCollect
```

模组和源码包会输出到 `build/libs/3.0.0/`。游戏只需安装不带 `-sources` 的模组文件。

`:26.1` 默认使用 Minecraft 26.1.2 编译，传入 `-Pmc26_1=26.1` 可在初版运行同一套代码。普通客户端采用独立的版本目录，GameTest 每次使用新建的测试世界。以下命令分别执行带 Sodium 的严格 Mixin 检查和不带 Sodium 的单人世界测试。

```sh
./gradlew :26.1:runClient -Pmc26_1=26.1 -Psodium -PmixinAudit
./gradlew :26.1:runClient -Psodium -PmixinAudit
./gradlew :26.2:runClient -Psodium -PmixinAudit

./gradlew :26.1:runClientGameTest -Pmc26_1=26.1 -PgametestScenes=projection,transparency,server_thread_shapes,open_gui_hotkey
./gradlew :26.1:runClientGameTest -PgametestScenes=projection,transparency,server_thread_shapes,open_gui_hotkey
./gradlew :26.1:runClientGameTest -Pmc26_1=26.1.2 -PgametestScenes=trajectory_throwables,trajectory_modes
./gradlew :26.2:runClientGameTest -PgametestScenes=projection,transparency,server_thread_shapes,open_gui_hotkey
```

单人世界测试可追加 `-PgametestSodium` 启用 Sodium。测试需要可用的图形环境。

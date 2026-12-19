# Syncmatica Bridge

Syncmatica Bridge 是 Minecraft 26.3 的 Fabric 客户端 Mod。单人和多人游戏都能为 Litematica 放置选择目标服务器。选当前服务器即可通过 Syncmatica 分享，选其他服务器时任务会保留到下次进服。服务端继续使用已有的 Syncmatica。

[English](README.md) | 简体中文

## 安装

把 [v0.2.0 正式版](https://github.com/haidanQAQ/syncmatica-bridge/releases/tag/v0.2.0)中的 `syncmatica-bridge-26.3-0.2.0.jar` 放进客户端实例的 `mods` 目录，保留原有依赖。

| 依赖 | 版本 |
| --- | --- |
| Minecraft Java Edition | 26.3 |
| Java | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.166.2+26.3（构建和验证版本） |
| Syncmatica | 0.3.20 |
| Litematica | 0.29.1 |
| MaLiLib | 0.30.2 |

## 使用

1. 在单人或多人游戏的 Litematica 放置列表里，按住 Shift 点击「分享」。
2. 选择服务器。列表会显示多人游戏里保存的服务器。如果你通过直接连接进入了未保存的服务器，列表也会显示当前服务器。主机地址只显示首尾各两位，端口会隐藏。
3. 选当前服务器时点击「立即分享」。选择其他服务器或处于单人游戏时，点击「加入待上传列表」，之后用同一实例和账号正常进入目标服务器即可补传。服务端确认后会在聊天栏提示。
4. 在暂停菜单左上角打开「待上传原理图」查看或移除任务。进入目标服务器后可以手动重试。

任务独立保存在游戏实例的 `syncmatica-bridge/pending` 下。入队时复制原理图，并保存其名称、维度、坐标、旋转、镜像和 Syncmatica 支持的子区域修改。更换或覆盖存档时，只要该队列目录仍在，任务就会保留。请使用你入队时选定的服务器地址登录。直接连接时，域名和 IP 即使指向同一服务器，也会按不同地址匹配。

上传中断会在后续连接时重试。服务端已经登记同一放置时，Bridge 会在同步列表后核对放置 UUID 和原理图哈希，再完成该任务。文件传输从头重试，遵循 Syncmatica 原有权限和限额。Litematica 主菜单的「共享原理图」入口只在多人游戏显示。

## 游戏内验收

- 单人加入队列，完全退出游戏，再启动并打开队列。确认记录仍在。
- 先进无关服务器，检查任务保留。再正常进目标服务器，检查同步列表里的维度、坐标、朝向和子区域调整。
- 等到成功提示后重连，检查没有新增重复放置。用同一原理图在另外一个坐标创建放置，确认两处都能入队。
- 试一次上传中断再重连。确认未完成任务仍在，并能补传。
- 在服务器 A 选择当前服务器，确认无需重连即可分享。另建任务选择服务器 B，确认只在进入 B 后补传。
- 确认 Litematica 主菜单的「共享原理图」在单人游戏隐藏、多人游戏显示。两种模式下，放置列表的「分享」均会打开服务器选择框。

## 从源码构建

使用 Java 25。把以下依赖放进仓库的 `local-mods` 目录。这个目录由 Git 忽略。

- `syncmatica-fabric-26.3-0.3.20.jar`
- `litematica-fabric-26.3-0.29.1.jar`
- `malilib-fabric-26.3-0.30.2.jar`

Linux 或 macOS 下运行 `./gradlew build`，Windows 下运行 `gradlew.bat build`。产物在 `build/libs`。如果已有 26.3 的本地编译依赖，也可以为 `-PlocalMinecraftClasspath=路径` 提供 UTF-8 的类路径清单，每行填写一个 Jar 的路径。清单应包含名称未混淆的 26.3 Minecraft Jar、Fabric Loader、Mixin 和 Minecraft 的编译依赖。

[Syncmatica 26.3-0.3.20 上游](https://github.com/sakura-ryoko/syncmatica/tree/26.3-0.3.20) · [CC0-1.0](LICENSE)

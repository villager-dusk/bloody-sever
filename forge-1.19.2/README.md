# Bloody Sever — Forge 1.19.2

从 1.20.1 的 1.0.7 功能版本独立移植，原工程保留。

## 安装

Java 17、Minecraft 1.19.2、Forge 43.4.1。

客户端和服务端都在 mods 文件夹安装以下三个模组：

- `bloody-sever-1.19.2-1.0.8.jar`（本项目 `build/libs`）
- Epic Fight **19.5.26**（固定版本，本工程 `libs/epicfight-19.5.26.jar`）
- CravenCraft's Bloody Bits **1.2.1-1.19.2**（本工程 `libs/bloodybits-1.2.1-1.19.2.jar`）

不要混装 1.20.1 的文件。前置模组需单独安装，不包含在本模组 JAR 内。

## 功能与设置

- 玩家持物成功近战，每击默认 **80%** 触发一次断肢；可连续砍下不同部位。
- 优先玩家准星射线命中的剩余肢体；未命中时比较武器骨骼与剩余肢体骨骼的世界坐标距离。
- 玩家断肢默认启用；伤口状态通过网络同步，重生恢复。
- 身体断面和掉落肢体端面分别朝外喷血，使用 Bloody Bits 血液实体。
- 默认流血 **60 秒**、出血量 **3 倍**；每个伤口每秒造成 1 点伤害。
- 掉落肢体具有简化物理：重力、方块碰撞、反弹、摩擦、旋转、移动玩家推力；默认 90 秒消失。
- 双腿断掉后躯干下移，调整碰撞与眼高，避免悬空。
- 无 Epic Fight patch 的普通模型使用 ModelPart 适配，覆盖常见人形、四足和鸡等模型；不保证自定义骨架或 GeckoLib 模型兼容。
- 对 Bloody Bits 1.2.1 的空玩家标识做兼容处理，避免模拟玩家出血崩溃。

存档配置：`<存档>/serverconfig/bloodysever-server.toml`。新建默认配置为上述数值；已有存档的设置以其配置文件为准。

管理员指令（权限等级 2）：

```text
/bloodysever status <实体>
/bloodysever players true
/bloodysever cut <实体> <head|left_arm|right_arm|left_leg|right_leg>
/bloodysever heal <实体或选择器>
```

## 开发

安装 JDK 17 并设置 JAVA_HOME。依赖准备好后，在 PowerShell 中运行：

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

`-PvisualQA runClient` 为独立客户端场景检查，会创建新测试存档；测试夹具不进入发布 JAR。

## 本次验证

- 发布 JAR 已完成 `build` 和 `reobfJar`。
- 最终代码的 16 项 Forge GameTest 全部通过：连续断肢、玩家伤害与重生、指令空标识、准星与骨骼定位、双腿断后碰撞和眼高、物理碰撞与玩家推力、流血时间与血量、伤口存档与网络编码等。
- 实际客户端成功进入新建 1.19.2 世界。玩家渲染回归通过，牛、猪、羊、鸡的部件分组、躯干落地偏移和快照检查通过。
- 实际场景截图：`run-visual/screenshots/port-qa.png`；客户端记录：`port-client-qa.log`；最终构建和服务端回归记录：`port-final-validation.log`。
- 客户端场景检查后补齐了 Bloody Bits 的原生血液归属消息发送；此改动已重新构建并通过全部 16 项服务端测试。尚未进行两个真实客户端的完整联机对砍验证，也未验证所有第三方生物模型。
- 测试场景会临时关闭流血伤害，便于观察；发布 JAR 默认伤害仍是每个伤口每秒 1 点。

## 1.0.8 护甲修复

在 1.20.1 完成护甲修复及实机检查后迁移到此版本，前置仍为 Epic Fight **19.5.26** 和 Bloody Bits **1.2.1-1.19.2**。

- 断肢保存并同步砍下瞬间的装备快照，包含物品 NBT、染色和附魔；实体后来换装不会改变断肢上的装备外观。
- 头盔跟随头部、袖甲跟随对应手臂、护腿和靴子跟随对应腿部。本体缺失部位不再留下悬空护甲。
- Epic Fight 护腿、靴子的无分组模型按三角形骨骼权重拆为各个肢体；不修改共享原模型，资源重载时清理缓存。
- 无 patch 的普通人形模型使用原版护甲渲染，实测包括盔甲架。
- 肢体皮肤按 Epic Fight 19 的三角形模式绘制，避免按原版四边形拼接而出现破面。
- 这是外观快照，不复制掉落装备物品。新断下的肢体生效，更新之前已经掉落的肢体没有历史装备数据。
- 1.19.2 本身不支持 1.20.1 盔甲纹饰，此版本保留染色和附魔光效。

`armor-port-qa.log`：17 项 Forge GameTest 全部通过，新增装备快照独立复制、NBT 和生成数据完整往返、旧存档兼容检查。`armor-port-final-client.log`：实际客户端加载检查、十个断肢的装备及位置同步、左右护甲隔离与三角形完整性检查。实际画面在 `run-armor-visual/screenshots/armor-qa.png` 和 `armor-fallback-qa.png`。

测试场景为观察效果而临时关闭喷血和流血伤害，不进入发布 JAR。默认断肢概率 80%、60 秒流血、三倍血量保持原设置。尚未覆盖所有第三方自定义护甲、所有头部装饰或双客户端对砍。

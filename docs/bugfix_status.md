# 26.4 原版 bug 修复：逐条移植状态

口径（当前命令）：**26.4 修掉的 29 条全部过一遍，允许以 26.4 的 B 整体
替换 1.21.1 的 A；只有「整体替换会引发巨大不兼容」或「1.21.1 根本没有
该对象、也不受该 bug 影响」才单列说明，并给出源码证据**。旧的「引擎层
剔除」条款不再作为挡箭牌。

状态枚举：
- `已移植` — 有实际代码或资源改动，且与 26.4 修复逐值对应。
- `已移植(部分)` — 1.21.1 有承载的路径已修，剩余路径需 26.4 新体系，
  整体替换会破坏 1.21.1，逐条写明。
- `无需移植` — 1.21.1 原版实现本就正确，该 bug 是 26.4 新体系引入的
  回归；换 B 反而引入问题。
- `不兼容边界` — 26.4 的修复依赖 1.21.1 不存在的渲染/网络/命令体系，
  整体替换会造成协议、渲染后端或世界生成级别的巨大不兼容。

## 逐条清单（26.4 Snapshot 1 的 29 条 Fixes）

**MC-8959** 玩家在水中顶着方块时自动跳跃 — `已移植(部分)`。
26.4 `LocalPlayer.aiStep` 的 `moveTowardsClosestSpace` 块加
`!this.isPassenger()`；`PassengerAutoJumpMixin` 在 1.21.1 原生
`Entity.moveTowardsClosestSpace` 上取消乘骑玩家的四次推挤调用。
其余判定分散在 26.4 重写的 `Entity.move` / fluid interaction，整体换会
破坏 1.21.1 物理，见下「自动跳跃组」说明。

**MC-44560** 实体被推到水/熔岩边缘自行跳跃 — `已移植(部分)`，同上组。

**MC-50749** 跳入靠墙的水导致玩家自动跳跃 — `已移植(部分)`，同上组。

**MC-123848** 展示框从天花板移除时掉在依附方块上方 — `已移植`。
`ItemFrameCeilingDropMixin`：26.4 `ItemFrame.dropItem` 新增
`yItemOffset = getDirection()==DOWN ? -0.25F : 0.0F`；1.21.1 原生
`Entity.spawnAtLocation(ItemStack,float)` 上 `@ModifyVariable` 改 yOffset，
逐值一致。

**MC-135211** 从某些高度落入 1 格深水时自动跳跃 — `已移植(部分)`，同上组。

**MC-135212** 从某些高度落入任意深度水时自动跳跃 — `已移植(部分)`，同上组。

**MC-262252** 繁茂洞穴/滴水石洞穴生成定义不佳 — `不兼容边界`。
26.4 的洞穴生成定义走新 worldgen 格式与环境属性（`effects` 之外的
attributes），1.21.1 的 biome / noise 数据是另一套 codec；把 26.4 的
biome JSON 整体写进 1.21.1 会让世界生成加载失败，属协议级不兼容。
不做假修，不做局部补丁。

**MC-276879** `/data` 转 long 时截断浮点、其他情况向下取整 — `无需移植`。
两版 `DataCommands.getNumeric` 完全一致（`Mth.floor(value*scale)`），
两版 `DataCommands` / `NbtPathArgument` 里都 grep 不到 `cast` / `(long)`；
该 cast 是 26.4 才有的命令语义，1.21.1 无此路径，不受影响。

**MC-278651** SRV 记录握手主机名不一致 — `不兼容边界`。
26.4 用 `QueryProperties` / `ServerConnectionDetails.remoteConnection` /
handshake `properties` 字段把原始主机名带进握手包；1.21.1 只有
`ServerAddress` + `ResolvedServerAddress`，`ServerAddressResolver` 两版仅
变量重命名。整体替换要改网络握手协议与服务端连接细节，巨大不兼容。

**MC-296053** 修改展示框 Facing NBT 后不更新 — `已移植(部分)`。
`ItemFrameFacingSyncMixin` 在 `readAdditionalSaveData` TAIL 重新
`setDirection` + `setOldPosAndRot`，等价 26.4 `HangingEntity.recreateFromPacket`
的行为。剩余差异：26.4 的 `getAddEntityPacket` 把方向放进生成包，
1.21.1 的 `HangingEntity` 无该字段，整体替换会改实体生成协议。

**MC-299060** 命令设置展示框方向导致不同步 — `已移植(部分)`，同上 mixin
（`/data merge entity` 走 NBT 读取路径）。剩余差异同上。

**MC-303702** 物品模型中仍会出现小缝隙 — `已移植`。
`FaceBakeryUvShrinkFixMixin`：1.21.1 `FaceBakery.bakeQuad` 用
`textureAtlasSprite.uvShrinkRatio()` 微缩每个面的 UV（texture zooming），
26.4 `FaceBakery` 全程无此收缩、直接 `sprite().getU(transformedU)`。
`@Redirect` 让 `uvShrinkRatio()` 返回 0.0F，UV 保持原值，与 26.4 等价。
这是 MC-73186（25w44a 初修）的残留修复，也是本轮用户点名项。

**MC-307065** builtin/generated 物品模型侧面缺少优化 — `无需移植`。
26.4 用 `QuadCollection` 重写 `ItemModelGenerator`，只为实心像素行生成
quad；1.21.1 的 `ItemModelGenerator` 已有 `Span` / `getSpans` /
`checkTransition` 算法，逐行跳过透明像素生成侧面 quad，条件已满足。
26.4 的进一步优化无 1.21.1 承载点，整体换会替换整个模型烘焙链。

**MC-310051** bits.fsh 浮点抵消伪影 — `已移植`。
注入层把 26.4 的两处精确算术写进 1.21.1 的
`assets/minecraft/shaders/program/bits.fsh`：
`floor(texCoord*mosaicInSize)/mosaicInSize` 取代 `fractPix` 抵消，
`floor(rgb*Resolution)/Resolution` 取代 `rgb - fract(rgb*Resolution)/Resolution`。
26.4 原文件是 `#version 330` + std140 UBO + `ARB_separate_shader_objects`，
整体替换会让 1.21.1 的 `#version 150` post chain 找不到 uniform（巨大不
兼容），故按用户授权做「26.4 B 的修复语义替换 1.21.1 A 的算术」。

**MC-310131** 可放置实体瞬时出现在错误位置 — `不兼容边界`。
26.4 的修复在实体插值 / `SubmitNodeCollector` / render state 体系，
1.21.1 的实体渲染链无对应层；整体替换会重建客户端实体渲染管线。

**MC-310767** Vulkan 后端管线总声明 D32_FLOAT 深度附件 — `无需移植`。
1.21.1 没有 Vulkan / renderpearl 后端，无该管线对象；26.4 的修复无法
落到 1.21.1，换 B 等于换渲染后端（巨大不兼容）。

**MC-311195** 放置的盔甲架旋转错误一帧 — `已移植(部分)`。
`ArmorStandPlacementRotationMixin` 在 NBT 读取后 `setOldPosAndRot()`，
与 26.4 `HangingEntity.recreateFromPacket` 的调用一致。剩余差异：1.21.1
的生成包无方向字段，纯客户端 spawn 路径无承载。

**MC-311265** 世界边界从外部渲染不正确 — `不兼容边界`。
26.4 有独立 `WorldBorderRenderer`，1.21.1 的世界边界渲染在
`LevelRenderer` 内部且形状不同；整体替换会改客户端渲染后端结构。

**MC-311473** 创造模式滚轮复制物品产生幽灵物品 — `不兼容边界`。
26.4 的修复靠新 GUI 体系（`SlotWidget` / `ContainerInput` /
`updateLastQuickMoved` / `getLastInputType().isKeyboard()`），1.21.1
`CreativeModeInventoryScreen.slotClicked(Slot,int,int,ClickType)` 是旧
签名、无这些方法；整体替换要重写创造物品栏 GUI 与容器输入协议。

**MC-311582** 沙漠金字塔地图有一个不一致像素 — `已移植`。
注入层把 26.4 的
`assets/minecraft/textures/map/decorations/desert_pyramid.png` 原样写入
（26.4 的贴图本身就是修复）。1.21.1 没有该装饰贴图（探险家地图扩充是
后续单元），资源先就位、暂无消费逻辑，如实留痕。

**MC-311726** 含水铜格栅里的水 falling 属性为 true — `已移植`。
`WaterloggedFluidFallingFixMixin`：1.21.1 `WaterloggedTransparentBlock
.getFluidState` 返回 `Fluids.WATER.getSource(true)`，26.4 返回
`Fluids.WATER.getSource()`；HEAD 注入返回 `getSource(false)`，
同一个原生方法上 A→B 逐值替换。

**MC-311727** 玩家是否站在空气的判定不用更新后位置 — `不兼容边界`。
26.4 `ServerGamePacketListenerImpl` 用
`setOnGroundWithMovement(isOnGround, horizontalCollision, clientDeltaMovement)`
（新三参）和包里的 `packet.horizontalCollision()`；1.21.1 是两参
`player.setOnGroundWithMovement(packet.isOnGround(), vec3)`，
`ServerboundMovePlayerPacket` 没有 `horizontalCollision` 字段。1.21.1
`Entity.checkSupportingBlock` 已用 `movement` 回退到更新前位置检测支撑
方块，与 26.4 的 `checkSupportingBlock` 同构。整体替换要改移动包协议。

**MC-311773** 红/棕蘑菇不能像基岩版一样在任何亮度放置 — `已移植`。
`MushroomLightRequirementMixin` 去掉 `canSurvive` 的
`getRawBrightness(pos,0) < 13`，用 `Block.canSupportCenter` 并保留
1.21.1 的 `MUSHROOM_GROW_BLOCK` 短路。已知差异：1.21.1 扩散也走
`canSurvive`，改后亮处也能扩散，与 26.4 分离出的 `canSpreadTo` 不完全
一致，见 `known_diffs.md`。

**MC-311786** `/test run` 的 rotationSteps 越界报错 — `无需移植`。
26.4 有 `gametest/framework/TestCommand`，1.21.1 无 gametest 命令体系，
无该对象。

**MC-311788** 传送物品展示框视觉上移得更远 — `已移植`。
`HangingEntityTrackingFixMixin`：1.21.1 `Entity.trackingPosition()` 返回
`position()`，26.4 `HangingEntity.trackingPosition()` 返回
`Vec3.atLowerCornerOf(this.pos)`；在继承方法上 HEAD 注入返回依附方块
角点，逐值一致。

**MC-311818** 旁观者进末地重生黑曜石平台 — `不兼容边界`。
26.4 `EndPlatformFeature.createEndPlatform` 与 1.21.1 同名静态方法几乎
一致，两版的旁观者传送路径里都找不到 `createEndPlatform` 的调用方
（26.4 只在 `EndPlatformFeature` 内自用，1.21.1 `EndDragonFight` /
`ServerPlayer` / `ServerLevel` 均无引用）。修复落在 26.4 重写的维度传送/
平台生成调度上，1.21.1 无对应调用点，不做假修；整体替换会改维度传送链。

**MC-311836** 矿车音效失真 — `无需移植`。
26.4 `MinecartSoundInstance.tick` 加 `offRail` 判定、
`RidingMinecartSoundInstance` 重写为 `RidingEntitySoundInstance`，都是为
26.4 新增的 `NewMinecartBehavior` 服务；1.21.1 无该行为，原版音效链
不受影响，整体换会引入 26.4 的新矿车物理。

**MC-311859** 受损染色狼铠彩色部分不再显示裂纹 — `无需移植`。
26.4 `WolfArmorLayer` 用 equipment renderer + `wolfArmorCracks` rendertype
按 `nextOrder` 提交裂纹层；1.21.1 `WolfArmorLayer.render` 先渲染铠甲、
再 `maybeRenderColoredLayer`、最后 `maybeRenderCracks`，顺序本就正确，
该回归是 26.4 新渲染链引入的。整体替换会重建装备渲染层。

**MC-311966** 「退出快捷键」提示把 Command 键叫成 Cmd — `已移植`。
注入层把 26.4 的 `options.quitShortcuts.tooltip` 加入 additive lang
（backfill 命名空间覆盖同名 vanilla 键），值用 26.4 的
「Command + Q」文案。

## 自动跳跃组的边界说明
MC-8959 / 44560 / 50749 / 135211 / 135212 在 26.4 由重写的
`Entity.move`（`onGroundAfterCollision` / `collectCollidersIgnoringWorldBorder`）、
`Entity.setOnGroundWithMovement(..., horizontalCollision, ...)`、
`LocalPlayer` 的新 `KeyPresses` / sprint window / 客户端控制实体链共同
修复。1.21.1 的 `Entity.move` 与 `checkSupportingBlock` 是同构旧链：
只把 26.4 的 `!this.isPassenger()` 条件落到原生承载上（能精确对应的
那一条），其余整体替换会把 1.21.1 的物理与客户端输入体系换成 26.4 的
B，属巨大不兼容，按口径单列。

## 验收口径
`verify_backfill.py` 的 bugfix 覆盖轴要求：29 个 MC 编号全部在本文档
出现且状态合法；7 个 bugfix mixin 同时出现在两个加载器的 mixin 配置中；
3 个资源覆盖（bits.fsh / desert_pyramid.png / lang 键）在产出中可核查。
游戏内复现、快照差分、专用服务器对拍仍未跑；编译绿不是完成信号。

# 26.4 原版 bug 修复：逐条移植状态

口径（当前命令）：**原版修掉的 bug 全部过一遍，允许以 26.4 的 B 整体
替换 1.21.1 的 A；只有「整体替换会引发巨大不兼容」或「1.21.1 根本没有
该对象、也不受该 bug 影响」才单列说明，并给出源码证据**。旧的「引擎层
剔除」条款不再作为挡箭牌。

范围已更正：`docs/bugfix_index.json` 是门禁单一真相，收录 **26.4 开发周期
8 个快照的 306 条** Fixes（含 wiki Fixes 段补录的 4 条）（官方 changelog 与 wiki Fixes 段逐条交叉核对）。
旧文档只覆盖 Snapshot 1 的 29 条，把它当成「26.4 修掉的全部」是错的；
且「渲染后端」只指纯引擎执行路径，资源/数据/文本形态的修复一律不在剔除
之列。跨 1.21.2→26.4.1 的正式版修复尚未纳入索引，属下一步待办。

状态枚举：
- `已移植` — 有实际代码或资源改动，且与 26.4 修复逐值对应。
- `已移植(部分)` — 1.21.1 有承载的路径已修，剩余路径需 26.4 新体系，
  整体替换会破坏 1.21.1，逐条写明。
- `无需移植` — 1.21.1 原版实现本就正确，该 bug 是 26.4 新体系引入的
  回归；换 B 反而引入问题。
- `不兼容边界` — 26.4 的修复依赖 1.21.1 不存在的**纯引擎执行路径**，
  整体替换会造成协议、渲染后端或世界生成级别的巨大不兼容。资源、数据、
  文本、shader 源码形态的修复不属于这一档，必须走中间层或 A→B。
- `待判定` — 全量索引挂账：已登记但尚未逐条核过两版源码、未给出承载
  判定。**不是已移植，也不是剔除**，需按上面的判定顺序逐个收口。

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
源码核对更正：早先写成「与 26.4 `HangingEntity.recreateFromPacket` 的
`setOldPosAndRot()` 一致」是错的。26.4 的真实修复点在
`ArmorStand.recreateFromPacket` 调 `snapToYRot(getYRot())`，而
`ArmorStand.snapToYRot(f)` 逐值赋 `yBodyRot`/`yBodyRotO`/
`yHeadRot`/`yHeadRotO` 四个字段（已对钉住 jar 字节码核对）。
旧 mixin 的 `setOldPosAndRot()` 只动 `xo/yo/zo/yRotO/xRotO`，**行为
不同**，已删除；现按四字段同步逐值实现，并由
`docs/bugfix_behavior_contract.json` 双向锁住。剩余边界：注入时机在
1.21.1 的 `readAdditionalSaveData`，26.4 在客户端 `recreateFromPacket`，
承载点不同不冒充同一时机；1.21.1 生成包无方向字段。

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
1.21.1 的 `MUSHROOM_GROW_BLOCK` 短路。**扩散路径已补齐**：26.4 把亮度
限制移进 `canSpreadTo`（`getRawBrightness(pos,0) < 13 ||
OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT`，字节码核对过），现在 mixin 在
`randomTick` HEAD 以其取反条件 `>=13 && !MUSHROOM_GROW_BLOCK` 取消扩散，
不再出现「亮处也能扩散」的非 26.4 行为。两条规则分别由行为契约锁住。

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
`verify_backfill.py` 的 bugfix 覆盖轴要求：`bugfix_index.json` 里 302 个 MC
编号全部在本文档有 `**MC-…**` 状态行且状态合法，反向多出的编号也报错；
8 个 bugfix mixin 同时出现在两个加载器的 mixin 配置中；
3 个资源覆盖（bits.fsh / desert_pyramid.png / lang 键）在产出中可核查。
游戏内复现、快照差分、专用服务器对拍仍未跑；编译绿不是完成信号。

## 全量索引挂账（待判定，逐条收口，不当作成果）

下列条目只证明「索引里有、还没判定」，不证明移植、不证明剔除。收口时
按 26.4 伪代码/源码 → 1.21.1 承载点 → 复用 / 自研 A→B / 单列的顺序，
把对应行改成具体状态与源码证据。

### 26.4-snapshot-2（53 条待判定）

**MC-152504** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-184161** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-195836** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-212623** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-236052** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-264274** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-300250** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-300894** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-310503** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311424** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311451** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311458** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311758** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311777** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311780** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311781** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311826** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311924** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311933** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311949** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311965** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311969** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311970** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311971** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311973** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311977** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311978** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311997** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-311999** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312035** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312065** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312068** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312075** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312078** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312079** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312080** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312082** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312084** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312087** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312088** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312089** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312091** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312092** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312102** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312103** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312107** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312108** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312111** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312112** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312126** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312046** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312064** — `待判定`（来源 26.4-snapshot-2，未核两版源码）
**MC-312066** — `待判定`（来源 26.4-snapshot-2，未核两版源码）

### 26.4-snapshot-3（18 条待判定）

**MC-212616** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-303468** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-306017** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-307830** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-308037** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-308051** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-308747** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-308994** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-309896** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-309906** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-310124** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-310237** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-310854** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-311932** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-311963** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-312120** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-312198** — `待判定`（来源 26.4-snapshot-3，未核两版源码）
**MC-312213** — `待判定`（来源 26.4-snapshot-3，未核两版源码）

### 26.4-snapshot-4（34 条待判定）

**MC-80827** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-148455** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-149032** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-163196** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-166792** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-195474** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-207916** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-251040** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-251041** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-275975** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-280455** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-280480** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-304895** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-305544** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-307672** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-309335** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-309336** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-310088** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-311312** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312200** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312201** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312242** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312256** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312273** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312362** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312367** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312378** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312379** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312382** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312383** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312385** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312398** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312415** — `待判定`（来源 26.4-snapshot-4，未核两版源码）
**MC-312456** — `待判定`（来源 26.4-snapshot-4，未核两版源码）

### 26.4-snapshot-5（30 条待判定）

**MC-25976** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-170550** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-270793** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-308621** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312316** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312360** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312377** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312386** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312404** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312431** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312496** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312497** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312563** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312587** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312612** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312613** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312621** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312630** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312631** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312640** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312641** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312642** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312644** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312645** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312652** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312654** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312669** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312693** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312715** — `待判定`（来源 26.4-snapshot-5，未核两版源码）
**MC-312717** — `待判定`（来源 26.4-snapshot-5，未核两版源码）

### 26.4-snapshot-6（42 条待判定）

**MC-127491** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-269319** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-297196** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-308361** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-311992** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-311994** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312016** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312678** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312682** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312778** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312801** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312804** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312270** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312384** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312450** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312489** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312490** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312501** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312529** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312530** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312531** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312532** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312533** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312574** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312576** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312579** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312584** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312589** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312592** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312606** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312610** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312624** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312625** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312629** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312632** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312638** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312639** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312651** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312665** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312775** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312780** — `待判定`（来源 26.4-snapshot-6，未核两版源码）
**MC-312783** — `待判定`（来源 26.4-snapshot-6，未核两版源码）

### 26.4-snapshot-7（53 条待判定）

**MC-80859** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-148140** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-165610** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-185630** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-235363** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-264554** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-270272** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-270555** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-280006** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-297502** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-297624** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-298546** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-298547** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-302022** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-306817** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-306853** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-307422** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-307991** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-309586** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311029** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311520** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311522** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311856** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311883** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311954** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-311974** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312394** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312405** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312430** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312491** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312637** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312653** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312658** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312667** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312672** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312733** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312768** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312779** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312781** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312785** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312803** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312823** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312824** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312837** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312845** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312864** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312866** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312893** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312909** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312912** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312913** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312942** — `待判定`（来源 26.4-snapshot-7，未核两版源码）
**MC-312962** — `待判定`（来源 26.4-snapshot-7，未核两版源码）

### 26.4-snapshot-8（43 条待判定）

**MC-164558** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-197201** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-271336** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-271337** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-272431** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-276058** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-311382** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-311422** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312077** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312364** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312399** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312425** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312586** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312591** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312674** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312762** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312796** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312806** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312833** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312858** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312878** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312944** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312952** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312955** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312960** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312972** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312981** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-312990** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313046** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313052** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313053** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313055** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313057** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313060** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313065** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313071** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313079** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313080** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313081** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313087** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313088** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313091** — `待判定`（来源 26.4-snapshot-8，未核两版源码）
**MC-313103** — `待判定`（来源 26.4-snapshot-8，未核两版源码）



## 26.4 字符串/字幕修复组（10 条，精确资源层移植）

官方 changelog / wiki Fixes 段逐条核对后，这 10 条是纯 `en_us.json` 文案
修复，26.4 的字符串值本身就是修复。注入器把**精确的 26.4 值**加入
additive `assets/backfill/lang/en_us.json`（backfill 命名空间在 1.21.1
运行时覆盖同名 vanilla 键，不整体替换原版语言表）。
`docs/bugfix_behavior_contract.json` 的 `lang_contracts` 对每条钉住
(id, key, value, jar_path, impl_path)，verify 5c 轴在 CI 上比较钉住
client.jar 与注入产物，值不一致直接失败。

| id | 26.4 en_us 键 | 修复内容 |
|---|---|---|
| MC-184161 | `advancements.nether.distract_piglin.title` | "Oh Shiny" 进度标题缺逗号 |
| MC-206779 | `subtitles.block.honey_block.slide` | 蜂蜜块滑行字幕大小写 |
| MC-251754 | `options.hideMatchedNames.tooltip` | "third-party" 拼写不一致 |
| MC-311965 | `commands.posteffect.list.success` | list 反馈总是复数 |
| MC-311966 | `options.quitShortcuts.tooltip` | Cmd → Command |
| MC-311969 | `commands.item.source.no_such_slot.unnamed` | 槽位文案缺冠词 |
| MC-311970 | `options.debugGuiScale.tooltip` | 缺句号 |
| MC-311971 / MC-311973 | `options.worldOptions.guest.command_access.tooltip` | LAN 措辞 / 冗余 "or not" |
| MC-311977 | `subtitles.entity.zombie_nautilus.riding` | 字幕写成 "Nautilus bubbles" |

这 10 条从 `待判定` 收口为 `已移植`，**依据是 jar 值与注入值逐字节相等**，
不是自述。其余 `待判定` 条目仍需按 `docs/bugfix_evidence.json` 的 5 步
复核逐个收口。

## wiki Fixes 段补录的 4 条（26.4-snapshot-2）

官方 changelog 未列出但 Minecraft Wiki 的 26.4-snapshot-2 Fixes 段收录，
已补进 `docs/bugfix_index.json`（302 → 306 条）。逐条状态按同一判定链：

**MC-130265** — `待判定`（来源 26.4-snapshot-2，未核两版源码）。
雾色与天空色不一致属 26.4 雾/天空重做链，需先核纯引擎边界。

**MC-206779** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载）。
`subtitles.block.honey_block.slide` = "Sliding down a Honey Block"。

**MC-251754** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载）。
`options.hideMatchedNames.tooltip` 的 "third-party" 拼写。

**MC-310108** — `待判定`（来源 26.4-snapshot-2，未核两版源码）。
Windows/Linux 媒体键映射为"未绑定"，需核输入链。

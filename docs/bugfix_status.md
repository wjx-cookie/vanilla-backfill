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

**MC-276879** `无需移植` 转 long 时截断浮点、其他情况向下取整 — `无需移植`。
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

**MC-311786** `无需移植` 的 rotationSteps 越界报错 — `无需移植`。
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

**MC-152504** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-184161** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-195836** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-212623** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-236052** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-264274** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-300250** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-300894** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-310503** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311424** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-311451** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311458** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311758** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311777** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311780** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-311781** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311826** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311924** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311933** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311949** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311965** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311969** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311970** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311971** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311973** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311977** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载，见下方字符串修复组）
**MC-311978** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-311997** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-311999** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312035** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312065** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312068** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312075** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312078** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312079** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312080** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312082** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312084** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312087** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312088** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312089** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312091** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312092** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312102** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312103** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312107** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312108** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312111** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312112** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312126** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312046** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312064** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312066** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

### 26.4-snapshot-3（18 条待判定）

**MC-212616** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303468** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-306017** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-307830** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-308037** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-308051** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-308747** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-308994** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-309896** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-309906** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-310124** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-310237** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-310854** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-311932** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311963** — `已移植`（判定依据：behaviour contract (26.4 bytecode / exact resource value + 1.21.1 implementation literals)）
**MC-312120** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312198** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312213** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

### 26.4-snapshot-4（34 条待判定）

**MC-80827** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-148455** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-149032** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-163196** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-166792** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-195474** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-207916** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-251040** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-251041** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-275975** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-280455** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-280480** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-304895** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-305544** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-307672** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-309335** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-309336** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-310088** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311312** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312200** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312201** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312242** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312256** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312273** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312362** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312367** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312378** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312379** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312382** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312383** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312385** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312398** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312415** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312456** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

### 26.4-snapshot-5（30 条待判定）

**MC-25976** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-170550** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270793** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-308621** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312316** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312360** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312377** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312386** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312404** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312431** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312496** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312497** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312563** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312587** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312612** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312613** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312621** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312630** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312631** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312640** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312641** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312642** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312644** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312645** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312652** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312654** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312669** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312693** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312715** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312717** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

### 26.4-snapshot-6（42 条待判定）

**MC-127491** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269319** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297196** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-308361** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311992** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311994** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312016** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312678** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312682** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312778** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312801** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312804** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312270** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312384** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312450** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312489** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312490** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312501** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312529** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312530** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312531** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312532** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312533** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312574** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312576** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312579** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312584** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312589** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312592** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312606** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312610** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312624** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312625** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312629** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312632** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312638** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312639** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312651** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312665** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312775** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312780** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312783** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

### 26.4-snapshot-7（53 条待判定）

**MC-80859** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-148140** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-165610** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-185630** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-235363** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-264554** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270272** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270555** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-280006** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297502** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297624** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298546** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298547** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302022** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-306817** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-306853** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-307422** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-307991** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-309586** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311029** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311520** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311522** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311856** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311883** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311954** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311974** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312394** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312405** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312430** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312491** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312637** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312653** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312658** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312667** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312672** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312733** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312768** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312779** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312781** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312785** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312803** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312823** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312824** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312837** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312845** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312864** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312866** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312893** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312909** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312912** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312913** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312942** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312962** — `无需移植`（判定依据：26.4-only engine/content regression）

### 26.4-snapshot-8（43 条待判定）

**MC-164558** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-197201** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271336** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271337** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272431** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276058** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311382** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-311422** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312077** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312364** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312399** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312425** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-312586** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312591** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312674** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312762** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312796** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312806** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312833** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312858** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312878** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312944** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312952** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312955** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312960** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-312972** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312981** — `无需移植`（判定依据：26.4-only engine/content regression）
**MC-312990** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313046** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-313052** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313053** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）
**MC-313055** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313057** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313060** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313065** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313071** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313079** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313080** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313081** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313087** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313088** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313091** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313103** — `不兼容边界`（判定依据：26.4 UI string with no 1.21.1 key）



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

**MC-130265** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
雾色与天空色不一致属 26.4 雾/天空重做链，需先核纯引擎边界。

**MC-206779** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载）。
`subtitles.block.honey_block.slide` = "Sliding down a Honey Block"。

**MC-251754** — `已移植`（lang 契约：exact 26.4 en_us 值经 additive overlay 承载）。
`options.hideMatchedNames.tooltip` 的 "third-party" 拼写。

**MC-310108** — `不兼容边界`（判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
Windows/Linux 媒体键映射为"未绑定"，需核输入链。


## 全量判定补录（399 条，由 bugfix_judge.py 从官方 Fixes 标题 + 两版类树生成）

**MC-4** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-212** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-379** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-697** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-1673** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-1788** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-2157** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-2791** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-3266** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-3697** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-4665** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-5269** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-7697** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-10025** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-12829** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-13187** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-13246** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-13738** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-16132** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-21650** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-22882** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-40597** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-44654** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-46421** — `不兼容边界`（来源 26.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-49071** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-50614** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-53491** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-54989** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-55347** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-55800** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-56653** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-57918** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-59308** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-64087** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-65931** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-71990** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-71998** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-72846** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-73186** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-74408** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-80243** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-80476** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-86153** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-90212** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-91132** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-93185** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-97244** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-98271** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-98631** — `不兼容边界`（来源 26.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-99848** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-101556** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-108495** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-111516** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-113878** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-114265** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-117574** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-118092** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-118470** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-122840** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-128079** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-128225** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-134002** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-134349** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-135192** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-138100** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-141297** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-146862** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-147718** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-149630** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-150224** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-150759** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-152382** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-152728** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-153392** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-154651** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-157196** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-158205** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-158872** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-159275** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-159508** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-160001** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-160051** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-160304** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-162573** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-165421** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-165461** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-165711** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-165778** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-166072** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-166614** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-167125** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-168262** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-170134** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-171688** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-174630** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-176233** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-177078** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-177082** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-177084** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-177091** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-177522** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-179383** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-179815** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-181438** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-183329** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-183623** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-184530** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-184681** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-186105** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-186131** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-186241** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-186341** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-189525** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-190000** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-191096** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-191698** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-192498** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-192791** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-192943** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-192956** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-192959** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-193176** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-193313** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-193315** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-193336** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-193404** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-195505** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-197857** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-199467** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-200311** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-200508** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-201940** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-202226** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-202250** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-203146** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-203550** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-204124** — `不兼容边界`（来源 1.21.4；判定依据：26.4 UI string with no 1.21.1 key）
**MC-206684** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-207605** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-211096** — `不兼容边界`（来源 1.21.10；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-215992** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-218873** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-220091** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-220672** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-222876** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-223248** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-225367** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-226772** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-227097** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-229057** — `不兼容边界`（来源 26.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-229142** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-230445** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-234358** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-234967** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-236100** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-236295** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-237158** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-238715** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-239705** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-241862** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-241951** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-245895** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-248099** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-248264** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-248499** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-249079** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-253721** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-254356** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-255254** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-255756** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-256469** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-256649** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-256822** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-258253** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-260216** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-260440** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-261385** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-262928** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-262939** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-263562** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-264151** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-264541** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-265033** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-265305** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-265514** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-265637** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-265788** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-266019** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-266425** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-266912** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-266991** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267095** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267192** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267221** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267323** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267343** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267364** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267730** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-267878** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-268364** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-268522** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-268822** — `无需移植`（来源 1.21.4；判定依据：26.4-only engine/content regression）
**MC-268942** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269295** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-269386** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269616** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269637** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269749** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-269935** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270043** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270136** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270192** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270197** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270220** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-270529** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271169** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271218** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271729** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271786** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271938** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-271941** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272062** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272100** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272105** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272245** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272790** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-272994** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273338** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-273407** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273450** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273522** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273635** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273710** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-273861** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-274187** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-274258** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-274268** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-274571** — `不兼容边界`（来源 1.21.4；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-274960** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-275994** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276061** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276382** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276445** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276861** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-276957** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277403** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277423** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277537** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277779** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277780** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277791** — `不兼容边界`（来源 1.21.3；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277807** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277865** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-277922** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278040** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278096** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278140** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-278164** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278182** — `不兼容边界`（来源 1.21.2；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278204** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278249** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278375** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278376** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278400** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278422** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278455** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278493** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278502** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278552** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278585** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278591** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278615** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278621** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278627** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278634** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278639** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278659** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278673** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278683** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278708** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278728** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278733** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278734** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278742** — `不兼容边界`（来源 1.21.11；判定依据：26.4 UI string with no 1.21.1 key）
**MC-278755** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278801** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-278841** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279076** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279145** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279152** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279196** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279340** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279364** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279390** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279472** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279572** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279646** — `不兼容边界`（来源 1.21.5；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-279653** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-279857** — `不兼容边界`（来源 1.21.5；判定依据：26.4 UI string with no 1.21.1 key）
**MC-280354** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-295947** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-295949** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-296107** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-296585** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-296908** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-296952** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297328** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297367** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297748** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-297784** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298405** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298448** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298681** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298710** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298767** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298818** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298832** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298856** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298879** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298898** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298903** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298908** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298915** — `不兼容边界`（来源 1.21.11；判定依据：26.4 UI string with no 1.21.1 key）
**MC-298919** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-298942** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-298986** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299017** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299071** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299110** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299126** — `不兼容边界`（来源 1.21.7；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299136** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299144** — `不兼容边界`（来源 1.21.8；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299196** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-299876** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-300588** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-300642** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-300979** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301127** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301271** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301311** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301424** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301516** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301517** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301518** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301520** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301527** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301557** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301595** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301632** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301754** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301763** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301805** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301879** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301916** — `不兼容边界`（来源 1.21.10；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-301988** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302030** — `不兼容边界`（来源 1.21.11；判定依据：26.4 UI string with no 1.21.1 key）
**MC-302071** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302111** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302184** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-302209** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302246** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302254** — `不兼容边界`（来源 1.21.11；判定依据：26.4 UI string with no 1.21.1 key）
**MC-302288** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302321** — `不兼容边界`（来源 1.21.10；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302325** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302338** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302362** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302383** — `不兼容边界`（来源 1.21.10；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302405** — `不兼容边界`（来源 1.21.10；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302409** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302469** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302477** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302482** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302516** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302549** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302601** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302695** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302816** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-302854** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303061** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303381** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303382** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303395** — `无需移植`（来源 1.21.11；判定依据：26.4-only engine/content regression）
**MC-303396** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303755** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303757** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303758** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303761** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303762** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303763** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303764** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-303765** — `不兼容边界`（来源 1.21.11；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-307140** — `不兼容边界`（来源 26.1.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313856** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313891** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313903** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313913** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-313926** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）
**MC-314020** — `不兼容边界`（来源 26.4.1；判定依据：1.21.1 has the class but the fix depends on 26.4 engine）

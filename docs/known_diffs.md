# 苍白群系：源码核实与差异留痕

本文件记录「实现中觉得伪代码/API 对不上时回 26.4 源码核实」的结论。依据为私仓
`main` 分支 26.4 反编译源码与 `mc/1.21.1` 的 1.21.1 源码，逐行比对；不静默降级。

## 已核实、与伪代码一致（无差异）
- `EyeblossomBlock.txt`：`EYEBLOSSOM_XZ_RANGE=3` / `Y=2`，`animateTick` 的 1/700 +
  下方 `PALE_MOSS_BLOCK`，`randomTick` 播 `transform().longSwitchSound`、`tick` 播
  `shortSwitchSound`，`tryChangingState` 的 `GameEvent.BLOCK_CHANGE`、
  `nextIntBetweenInclusive((int)(d*5),(int)(d*10))` 排队刻，
  `spawnTransformParticle` 的 `0.5+nextDouble`、速度向量、`(int)(20*lifetime)`、
  数量 1 速度 0，`entityInside` 的 25 刻中毒 —— 与 26.4 源码逐行一致。
- `Creaking.txt` / `CreakingAi.txt`：属性 1.0/0.4/3.0/32.0、动画 15/8、
  实体事件 4/66、144.0 距离平方、卡住计数 >4、45 刻拆解、home_pos 键、
  `PLAYER_NOT_WEARING_DISGUISE_ITEM` 语义、0.5 注视阈值 —— 一致。
- 音效 id 取自 26.4 `SoundEvents.java` 注册名：`block.eyeblossom.open_long` /
  `open` / `close_long` / `close` / `idle`；`entity.creaking.sway`（= `CREAKING_SWAY`）、
  `block.creaking_heart.hurt/idle/spawn`、`entity.creaking.spawn` 等。

## 已修的实现错误（核实后纠正，不是伪代码错）
- 受伤音误写成 `entity.creaking.hurt`；26.4 是 `SoundEvents.CREAKING_SWAY`
  (`entity.creaking.sway`)，`getHurtSound` 与实体事件 66 均按此改。
- `setTransient` 的 5 个寻路代价被简化；现已按 26.4 `DAMAGING/POWDER_SNOW/LAVA
  8.0`、`FIRE/FIRE_IN_NEIGHBOR 0.0` 折到 1.21.1 `PathType`（见下）。
- `tearDown` 粒子方块用错（原 `pale_oak_log` + 默认 heart）；26.4 是
  `Blocks.PALE_OAK_WOOD` 与 `CREAKING_HEART` 的 `STATE=AWAKE`。
- 变换粒子原把 `(int)(20*lifetime)` 当 `DustColorTransitionOptions.scale`；
  现注册 `minecraft:trail` 粒子，按 26.4 `TrailParticleOption(target, color,
  duration)` 形状发包。
- 编造的 `block.resin.place` / `item.boat.pale_oak.place` 音效 id 已删除。

## 旧方法等价承载（无还原度损失）
- 26.4 `Attributes.STEP_HEIGHT=1.0625` → 1.21.1 覆写 `Entity.maxUpStep()`。
- 26.4 `MobEffects.NAUSEA` → 1.21.1 `MobEffects.CONFUSION`（同为
  `minecraft:nausea`）。
- 26.4 `PushReaction.POPPED` → 1.21.1 `DESTROY`。
- 26.4 `level.findBlocksIn(...).filterState(...)` → `BlockPos.betweenClosed`，
  状态比较同为引用相等。
- 26.4 `nextIntBetweenInclusive` → 1.21.1 `Mth.nextInt`（闭区间实现）。
- 26.4 `CreakingHeartState` 枚举 → 原生 `StringRepresentable` 同名自建。

## 显式近似（有还原度损失，逐条列明）
- **PathType**：26.4 `PathType.DAMAGING/POWDER_SNOW/LAVA/FIRE/FIRE_IN_NEIGHBOR`；
  1.21.1 `PathType` 只有 `DAMAGE_FIRE(16.0)`、`DANGER_FIRE(8.0)`、
  `POWDER_SNOW(-1.0)`、`LAVA(-1.0)`。实现取 `DAMAGE_FIRE=8.0`（对应
  DAMAGING）、`POWDER_SNOW=8.0`、`LAVA=8.0`、`DANGER_FIRE=0.0`（合并
  FIRE 与 FIRE_IN_NEIGHBOR）。寻路代价在极端地形可能与 26.4 不同。
- **注视判定**：26.4 `isLookingAtMe(player, 0.5, false, true, eyeY,
  Y+0.5*scale, (eyeY+Y)/2)`；1.21.1 无此重载。实现保留三个采样高度与 0.5
  阈值，用 `getLookAngle()` 点积近似；两个布尔参数（视线遮挡、是否含中心点）
  无对应行为，未表达。
- **遮挡谓词**：26.4 `NEAR_PLANE_INTERSECTS_*` 与「与包围盒相交」为
  `StateArgumentPredicate<AABB>`；1.21.1 无法表达，`ofLegacyCopy`/`ofFullCopy`
  均不复制 `isViewBlocking`，由 1.21.1 原生遮挡路径承担。
- **蜜蜂判定**：26.4 `Bee.attractsBees(state)` + `entityInside` 覆写；
  1.21.1 无 `entityInside` 与 `attractsBees`，用 `stepOn` +
  `BlockTags.FLOWERS` 承载 25 刻中毒。触发时机与 26.4 不完全相同。
- **拆解粒子**：26.4 `ParticleTypes.BLOCK_CRUMBLE`；1.21.1 无，用
  `ParticleTypes.BLOCK` 承载方块状态与数量/散布。
- **盆栽随机刻**：26.4 盆栽眼之花带随机刻；1.21.1 `FlowerPotBlock` 不把
  `randomTick` 转给内容物，昼夜切换对盆栽内花不生效。
- **树生长器**：26.4 苍白橡树苗用 `TreeGrowers.PALE_OAK`（引用
  `TreePlacements.PALE_OAK_CHECKED` / `PALE_OAK_CREAKING_CHECKED`）；1.21.1
  无该地物，暂借 `TreeFeatures.OAK` 并注册 `pale_oak` 生长器名，
  树形与嘎吱之心挂树生成不等价。待 pale_garden 卡的世界生成数据落地补齐。

## 资产与 API 缺口（不静默）
- **音效通道**：pinned 快照 `ec42eb7…` 内含 `src/assets/minecraft/` 的 json
  与 png，但 **0 个 .ogg、无 sounds.json**；注入器已把 `sounds.json` 与
  `sounds/*.ogg` 列为必需通道，缺失时显式报 `ASSET GAP`，当前仍缺音频来源。
- **trail 粒子客户端**：`minecraft:trail` 已按 26.4 形状注册并可由服务端发包，
  1.21.1 客户端无对应 `ParticleProvider`，粒子暂不可见。
- **方块声音集**：26.4 `SoundEvents.RESIN.placeSound()` 等来自
  `BlockSoundSets` 动态 id；1.21.1 无 `BlockSoundSets`，`扩散树脂` 的放置音
  与 `GameEvent.BLOCK_PLACE` 在 creaking_heart 卡落地时按原生等价物承载并留痕。
- **环境属性**：26.4 `EnvironmentAttributes.EYEBLOSSOM_OPEN` /
  `CREAKING_ACTIVE`；1.21.1 无属性层，实现用世界昼夜时刻判定，逐层查询语义
  不等价。
- **刷怪工具**：26.4 `SpawnUtil.trySpawn(..., 5/16/8, 在碰撞体顶部且不含树叶)`
  与 `EntitySpawnReason`；1.21.1 用 `EntityType.spawn` 承载，生成策略差异在
  creaking_heart 卡落地时留痕。

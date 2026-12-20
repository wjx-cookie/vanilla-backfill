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
- **树生长器（树苗骨粉）**：26.4 苍白橡树苗用 `TreeGrowers.PALE_OAK`（引用
  `TreePlacements.PALE_OAK_CHECKED` / `PALE_OAK_CREAKING_CHECKED`）；1.21.1
  无该地物，`pale_oak` 生长器名暂借 `TreeFeatures.OAK`，树苗催生的树形不等价。
  **自然生成的树形已精确还原**：注入的 `worldgen/configured_feature/pale_oak.json`
  与 `pale_oak_creaking.json` 按 26.4 原样降维（dark_oak trunk/foliage placer、
  three_layers_feature_size、pale_oak_log/leaves provider），两个 26.4 独占
  decorator 已由模组注册并原样保留（见「树装饰器」节）。

## 资产与 API 缺口（不静默）
- **音效通道（已闭合）**：26.4 与 1.21.1 一样把 `sounds.json` 与
  `sounds/*.ogg` 放在客户端 jar 之外的资产索引里，pinned 反编译快照因此
  只有 0 个 .ogg。`fetch_assets.py` 在构建机上下载**完整资产索引**并逐项
  sha1 校验全部音效对象，写入注入层；注入器逐条核对
  `PaleGardenIds.soundIds()` 的 20 个确切 26.4 事件 id 及其引用的 ogg，
  缺失即硬失败（或 `BACKFILL_ALLOW_AUDIO_GAP=1` 显式放宽）。无替代音频。
- **trail 粒子客户端（已闭合）**：`Trail.java` 的 codec/发包形状按 26.4
  `TrailParticleOption` 修正为「三 double target + INT color + VAR_INT
  duration」与 `target/color/duration` 字段名；`TrailParticleClient` 逐行复刻
  `TrailParticle` 的 `ARGB.scaleRGB` 三通道随机、`quadSize=0.26`、
  `lerp(1/(lifetime-age))` 与全亮 15728880，用 1.21.1 原生
  `TextureSheetParticle` + `PARTICLE_SHEET_OPAQUE` 承载 26.4 的
  `SingleQuadParticle.Layer.OPAQUE`。Fabric 走 `ClientModInitializer` 的
  `ParticleFactoryRegistry`，NeoForge 走 `RegisterParticleProvidersEvent`；
  注入器写入 26.4 原样 `assets/minecraft/particles/trail.json`
  （`minecraft:generic_0` 是 1.21.1 原生粒子纹理）。
- **方块声音集**：26.4 `SoundEvents.RESIN.placeSound()` 来自 `BlockSoundSets`
  动态 id；1.21.1 无 `BlockSoundSets`。`扩散树脂` 的放置音在
  `CreakingHeartEntity.creakingHurt()` 里用 `SoundEvents.STONE_PLACE` 承载，
  `GameEvent.BLOCK_PLACE` 与 `GameEvent.Context.of(方块状态)` 按 26.4 原样发出。
- **环境属性**：26.4 `EnvironmentAttributes.EYEBLOSSOM_OPEN` /
  `CREAKING_ACTIVE`；1.21.1 无属性层，实现用世界昼夜时刻判定，逐层查询语义
  不等价。
- **刷怪工具**：26.4 `SpawnUtil.trySpawnMob(..., SPAWNER, 5/16/8,
  ON_TOP_OF_COLLIDER_NO_LEAVES, true)` 与 `EntitySpawnReason`；1.21.1 无
  `SpawnUtil`/`EntitySpawnReason`，`CreakingHeartEntity.spawnProtector()` 用
  `MobSpawnType.SPAWNER` + `EntityType.create(...)` 逐条复刻：
  `Mth.randomBetweenInclusive(-16,16)` 的 5 次尝试、世界边界、`noCollision`、
  `checkSpawnRules`/`checkSpawnObstruction`、y 从 8 向下扫描到 -8、
  `ON_TOP_OF_COLLIDER_NO_LEAVES` 的 `Block.isFaceFull` + 非 `BlockTags.LEAVES`
  判定，`ENTITY_PLACE` 游戏事件与实体事件 60 也按 26.4 原样。仅
  `playAmbientSound()` 与 `EntitySpawnReason` 语义由原生 API 承载。

## 卡 5 及后续卡片：源码核实结果
- **CreakingHeartBlock**：逐行核对 26.4 的 196 行。`updateShape` 的
  `scheduleTick(1)`、`tick` 的 `updateState`、`hasRequiredLogs` 的轴向双邻检查
  （26.4 `getValueOrElse(AXIS, axis)` → 1.21.1 `hasProperty/getValue`）、
  `isSurroundedByLogs`、1/16 的 idle 音、`getStateForPlacement`、rotate、
  20–24 经验（26.4 `preventsBlockDrops` 即 `abilities.instabuild`，等价于
  1.21.1 `isCreative()`）、比较器输出与状态属性名 `creaking_heart_state`
  全部一致。1.21.1 无 `affectNeighborsAfterRemoval`，用 `onRemove` +
  `updateNeighbourForOutputSignal`（正是 26.4 `Containers` 助手的实现）承载；
  无 `ServerExplosion`/`shouldAffectBlocklikeEntities`，用
  `Explosion.interactsWithBlocks()` + `DamageSources.explosion(爆炸)` 承载。
- **CreakingHeartBlockEntity**：逐行核对 26.4 的 361 行。`serverTick` 顺序、
  20+`nextInt(5)` 周期、100 刻 emitter（每 10 刻的插值音位置/音量、
  >50 刻双向粒子）、AWAKE 时 2–3 团树脂扩散、depth 2 / 64 节点 BFS、
  末端 trail 粒子 `nextInt(40)+10`、30 刻宽限期、34 格超出、
  `15 - floor(clamp(d,0,32)/32*15)` 比较器值、`creaking` UUID 存取，
  均按 26.4 落地。1.21.1 `BlockPos.breadthFirstTraversal` 用 Predicate 且无
  `TraversalNodeStatus.STOP`，以标志位跳过剩余节点；`sendParticles` 无 force
  参数，显式构造 `overrideLimiter=true` 的粒子包发给全体玩家。
- **CreakingAi**：26.4 的 84 行逐行核对。CORE 优先级 0（Swim 0.8 受
  `canMove` 门控、LookAtTargetSink 45/90、MoveToTargetSink）、IDLE/FIGHT
  优先级 10、`RunOne` 权重 2/2/1、`updateActivity` 切换分支都还原。
  1.21.1 无 `ActivityData`、`Brain.provider(sensors, activities)`、
  `MeleeAttack.create(谓词, 40)`、`NEAREST_VISIBLE_ATTACKABLE_PLAYERS`，
  分别用 `Brain.addActivity*`、透明 `GatedMelee` 包装器与单玩家记忆承载。
- **实体与物品**：`creaking` 实体类型补齐 `0.9×2.7 / eyeHeight 2.3 /
  tracking 8`；两端注册默认属性（Fabric 属性注册表 / NeoForge
  `EntityAttributeCreationEvent`）；`pale_oak_boat` 与
  `pale_oak_chest_boat` 用原生 `Boat`/`ChestBoat` 子类 + 逐行复刻的
  `BoatItem.use` 承载（26.4 的 `Boat.Type.PALE_OAK` 与 spawns 组件无 1.21.1
  对应，船的 variant 保持 OAK，掉落物指向我们的物品）；`creaking_spawn_egg`
  用 16545810 / 6250335 两色；`resin_brick` 为普通物品，纹饰材料由注入的
  `trim_material/resin.json` 数据驱动注册表承载。

## 树装饰器（已闭合）
核实 26.4 `TreeDecoratorType.java`、`TreeDecorator.java`、
`PaleMossDecorator.java`、`CreakingHeartDecorator.java` 与 1.21.1 对应源码。
1.21.1 没有 `pale_moss` / `creaking_heart` 类型，且
`TreeDecoratorType.register` 是 private —— 用 mixin invoker
（`TreeDecoratorTypeInvoker`）在原版注册表下以 **minecraft: 原版 id** 注册
这两个 `TreeDecoratorType`，这是双加载器通用的正常模组做法。
两个 decorator 的 codec 与 `place()` 逐行复刻 26.4：PaleMoss 的
`ground_probability=0.8` 地面 patch（经 `RegistryAccess` 查注入的
`minecraft:pale_moss_patch` 配置地物）、`trunk_probability=0.4` /
`leaves_probability=0.15` 的悬挂苔藓链（`0.5` 停止条件）、tip 属性；
CreakingHeart 的 `probability=1.0`、洗牌后六向 `LOGS` 检查、DORMANT +
NATURAL 放置。1.21.1 `Context` 缺 `checkBlock`，用同类
`LevelSimulatedReader.isStateAtPosition` 承载；`updateShape` 无
`ScheduledTickAccess`，HangingMoss 用 `LevelAccessor.scheduleTick` 承载。
转换模块不再丢弃这两个 decorator：`pale_oak` 保留 pale_moss，
`pale_oak_creaking` 保留 pale_moss + creaking_heart。

## 群系自然生成：精确等价
核实 26.4 `OverworldBiomeBuilder.java`（1158 行）与 1.21.1（1069 行）的
气候格表：`PLATEAU_BIOMES[2][4]` 是两版**唯一**与本组相关的差异——26.4 为
`Biomes.PALE_GARDEN`，1.21.1 为 `Biomes.DARK_FOREST`；其余格与
`addBiomes()` 逻辑一致。`OverworldBiomeBuilderMixin` 在构造尾部只改这一格为
`minecraft:pale_garden`，参数点位置与 26.4 完全相同；群系内容由注入的
`worldgen/biome/pale_garden.json` 提供。Mixin 配置已由
`fabric.mod.json` 与 `neoforge.mods.toml` 的 `[[mixins]]` 声明。

## 注入通道与统计（本地端到端实测）
以真实 26.4.1 客户端 jar（`version.json` id=26.4.1、resource_major=104）
本地端到端实测：assets 192（含 `particles/trail.json`）、items→models/item
23、lang 68、loot 34、tags 6、降维数据 48 通道、显式近似 6 条。转换模块
`.github/scripts/pale_garden_convert.py` 覆盖：
- 26.4 `worldgen/feature/` → 1.21.1 `worldgen/configured_feature/`（provider
  扁平 `{id,properties}` → `{Name,Properties}` + 类型化 provider；
  `tree`、`simple_block`、`vegetation_patch`、`random_selector`）
- `worldgen/placed_feature` 的 `would_survive` 状态形状与
  `matching_block_tag` 的 `#` 前缀
- `recipe` 的 `{id:…}` 结果 → `{item:…}`，字符串原料/标签 → 原生形状
- `advancement/adventure/heart_transplanter`、`trim_material/resin`、
  `worldgen/biome/pale_garden`（attributes → effects/spawners/spawn_costs，
  `#RRGGBB` → int，`carvers` 数组 → `{air:[…]}`）
- 26.4 `lang/en_us.json` 的 68 个相关键增量写入
  `assets/backfill/lang/en_us.json`（不覆盖原版语言表）

**6 条显式数据近似**（注入器打印为 `DATA GAPS`，不静默）：
trim_material 的 `item_model_index`/ingredient 为 1.21.1 必填字段；
`place_pale_oak_log` 进度的 any_of/all_of 与 offset 无 1.21.1 对应，
用 `#minecraft:pale_oak_logs` 位置检查承载；`dry_foliage_color` 为 26.4 独占；
`music_volume 0.0` 无对应字段；`schedule_tick` 无对应；
`soil_beneath_tree` provider 用 `dirt` + `force_dirt=false`。

## 仍未闭合的缺口
本组三项硬缺口（音效通道、trail 粒子客户端、两个树装饰器）本轮已闭合；
注入器在受限网络（无资产索引）下仍会以 `ASSET GAP` 显式失败或按
`BACKFILL_ALLOW_AUDIO_GAP=1` 明确标注，绝不静默替代。

- **注视判定、PathType、遮挡谓词、蜜蜂判定、拆解粒子、盆栽随机刻、
  环境属性逐层查询**：见上文「显式近似」与「资产与 API 缺口」，均为
  1.21.1 API 表达力所限，未做静默降级。
- **树苗骨粉催生树形**：1.21.1 无 `TreeGrowers.PALE_OAK`，暂借
  `TreeFeatures.OAK`；自然生成的树形不受影响。
- **6 条数据近似**：见上文，注入器每次构建都打印为 `DATA GAPS`。
- **差分验收**：7 条属性轴同输入序列差分、FACING×AMOUNT 形状组合、
  服务端对拍均未执行；编译绿不被当作完成信号。

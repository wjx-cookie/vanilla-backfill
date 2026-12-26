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

---

# 收纳与基础数据组：源码核实与差异留痕

依据 26.4 与 1.21.1 两版源码逐行比对；实现贴落地卡与查证索引写，不按猜测映射。

## 已核实、与伪代码一致（无差异）
- `UseCooldown.txt` ↔ 26.4 40 行：`POSITIVE_FLOAT.seconds`、可选
  `cooldown_group`、`ticks()=(int)(s*20F)`、`apply` 仅 Player 走
  `getCooldowns().addCooldown`。
- `UseRemainder.txt` ↔ 26.4 42 行：`convertIntoRemainder` 六步顺序（无限材料
  → count>=before → `convertInto.create()` → usedStack 为空 → 额外剩余物回调
  → 返回原栈）逐行一致。
- `DataComponentMatchers.txt` ↔ 26.4 82 行：字段名 `components`/`predicates`、
  `test` 的「精确先过 + 逐条部分匹配全与」、`isEmpty`、Builder 的
  `any/partial/exact/build`（`ImmutableMap.buildOrThrow` 重复键抛异常，不去重）
  一致。
- `TooltipDisplay.txt` ↔ 26.4 55 行：三字段默认、`withHidden` 的
  `contains==hidden → 自身`、引用有序集副本、`shows` 的「全局隐藏优先」一致。
- `BundlePredicate.txt` ↔ 26.4：`componentType=BUNDLE_CONTENTS`、
  `matches` 的「无谓词恒真，否则 `CollectionPredicate.test(value.items())`」一致。
- `ContainerComponent.txt` ↔ 26.4 19 行接口：`itemCopies/size/copyWithContents/
  asMutable`、`Mutable extends SlotCollection + toImmutable` 一致。
- `Consumable.txt` ↔ 26.4 189 行：5 字段 + `1.6F`/`EAT`/`16` 粒子、
  `startConsuming` 三分支、`onConsume` 顺序（统计 → CONSUME_ITEM 进度 →
  监听器 → 服务端效果 → 游戏事件 → `consume(1)`）、`canConsume`、
  `consumeTicks` 一致。

## 伪代码偏差（核源码后按源码落地，未照合并句写）
- `Consumable.txt` 的 `emitParticlesAndSounds [2]` 把「4 刻间隔 / 0.21875
  起始比例」写进发声方法；26.4 这两个常量属于**未抽的**
  `shouldEmitParticlesAndSounds(useItemRemainingTicks)`，发声本身是
  `getConsumingSound().ifPresent(...)` 单次（DRINK 音量 0.5、
  音高 `Mth.randomBetween(0.9,1.0)`；否则音量 `nextBoolean()?0.5:1.0`、
  音高 `random.triangle(1.0,0.2)`）。1.21.1 `LivingEntity.
  shouldTriggerItemUseEffects()` 是**逐行相同**的调度谓词，`updateUsingItem`
  → `triggerItemUseEffects(stack,5)`、`completeUsingItem` →
  `triggerItemUseEffects(stack,16)` 与 26.4 的两个调用点等价，故用旧方法承担
  调度，守卫注入只替换发射内容。
- `SlotDisplay.txt` 无随机源版 demo 变换漏了 `filter(非空) → limit(16) →
  map(stacks::forStack)`；26.4 源码有，已补齐且保持笛卡尔积索引顺序
  (`index%first`、`index/first`)。
- `item_rarity_rebalance` 卡的查证索引仅指向 `Items.txt`（只有 4 条唱片
  稀有度行）。实际差集来自两版 `Items.java`：26.4 共 116 个显式
  `.rarity(...)` 字段，1.21.1 共 59 个，逐块比较得到 **85 条差异**，
  已按 26.4 源码逐条写入 `RarityRebalance`。两版
  `ItemStack.getRarity()` 的附魔提升 switch 完全相同，故只需替换基值。

## 旧方法等价承载（无还原度损失）
- 26.4 `ItemUseAnimation` → 1.21.1 `UseAnim`（枚举换名，取值 EAT/DRINK）。
- 26.4 `DataComponentExactPredicate` → 1.21.1 `DataComponentPredicate`
  （同为「逐组件期望值全与」）。
- 26.4 `Item.use/finishUsingItem/getUseAnimation/getUseDuration` 的
  CONSUMABLE 分支 → 守卫式注入到同名 1.21.1 方法 HEAD，guard 未命中时
  原版方法体一字不动。
- 26.4 `ItemStack.applyAfterUseComponentSideEffects`（剩余物 → 冷却 → 返回）
  → `ItemStack.finishUsingItem` 的 HEAD 守卫注入：先复刻 1.21.1 原本那行，
  再按其顺序执行，使用前栈用 `copy()` 取得，与 26.4 `stackBeforeUse` 同点。
- 两枚旗帜图案：核实 26.4 `Items.java`，它们**不新增图案**，而是
  `stacksTo(1)` + `PROVIDES_BANNER_PATTERNS` 指向
  `pattern_item/field_masoned`（值 `minecraft:bricks`）与
  `pattern_item/bordure_indented`（值 `minecraft:curly_border`），都是已有
  图案。1.21.1 `BannerPatternItem` 直接携带 `TagKey<BannerPattern>`，
  用同名 vanilla 命名空间标签承载，配方/进度/模型/贴图由注入层提供。
- 26.4 `PROVIDES_BANNER_PATTERNS` 的延迟组件在 1.21.1 无对应，由
  `BannerPatternItem` 的构造参数直接表达，织布机行为走 1.21.1 原生路径。

## 显式近似（有还原度损失，逐条列明）
- **ItemStackTemplate**：26.4 `UseRemainder` 携带模板；1.21.1 无此类，
  用 `ItemStack.SIMPLE_ITEM_CODEC` 等价的单个物品栈承载（只保留 id，
  不支持模板的组件补丁）。
- **ConsumeEffect**：26.4 `on_consume_effects` 是分派 codec 的效果列表；
  1.21.1 无对应类型，用 `minecraft:` 事件 id 列表承载，仅
  `PlaySoundConsumeEffect` 的 generic_eat 路径有等价实现，其余登记不使用。
- **ConsumableListener**：26.4 `stack.getAllOfType(ConsumableListener.class)`
  的组件监听回调在 1.21.1 无对应，未表达。
- **冷却组**：26.4 `addCooldown(stack,ticks)` 支持 `cooldown_group` 同组共享；
  1.21.1 `ItemCooldowns` 按 `Item` 索引。实现为每组一个稳定代表 Item
  （首个见到的成员），同组成员共享该键，语义接近但组成员枚举顺序会影响
  代表键的选取；不改变同组共享这一可观测行为。
- **SlotDisplay / ContextMap / DisplayContentsFactory / SLOT_DISPLAY 注册表**：
  1.21.1 全无，用 id 键类型表 + `Map<ResourceLocation,Object>` 上下文 +
  `ForStacks` 工厂承载；26.4 的 `AnyFuel/Item/Tag/WithRemainder/
  SmithingTrimDemo/DyedSlotDemo` 子类是选择性抽取，本组只落接口与两个
  demo 变换，其余子类待后续卡。
- **DataComponentGetter / ItemInstance / CollectionPredicate / 
  DataComponentPredicate.Type / SlotCollection**：1.21.1 无，用
  `DataComponentHolder`、`Iterable<ItemStack>`、`Predicate`、id 键表与
  最小槽集合接口承载；`BundlePredicate` 的 items 谓词由判定方提供。
- **bundle 卡**：1.21.1 **已有** `Items.BUNDLE`、`BundleItem`、
  `BUNDLE_CONTENTS`、`ItemBundlePredicate`、`BundleTooltip`，按口径
  「不重复 1.21.1 已有内容」复用，不重复注册；只补 26.4 新增的
  ContainerComponent 抽象、TooltipDisplay 与谓词条目差异。

## 仍未闭合
- `baby_aquatic_mobs`（组内顺序 4）的**模型几何**未等价：26.4 用独立
  `Baby*Model` + `AdultAndBabyModelPair`，1.21.1 只有 `EntityModel.young`
  缩放。已注入 11 张 26.4 婴儿纹理并通过 6 个 client-only 守卫 mixin 切换
  `getTextureLocation`（鱿鱼/荧光鱿鱼/海豚/海龟/美西螈 5 色/溺尸）；
  `drowned_outer_layer_baby.png` 与 `humanoid_baby/` 装备纹理尚未挂载
  （1.21.1 外层纹理为常量、无幼年装备层），属显式缺口。碰撞箱、行为、
  掉落按卡要求不变。
- 期望快照差分（输入序列 → 可观测输出）、服务端对拍未执行；编译绿只是
  弱判据，不被当作完成信号。
- **BlockItem.use 边界**：26.4 `BlockItem.use` 对带 CONSUMABLE 的栈显式走
  `super.use`；1.21.1 由 `Item.use` 的 HEAD 守卫注入承载，BlockItem 覆写不会
  进入该注入。本组没有带 consumable 的方块物品，无还原度影响；后续内容组若
  出现此类方块物品需单独挂守卫。

## salmon_size_variants：核实与近似
逐行对 26.4 `net/minecraft/world/entity/animal/fish/Salmon.java`（187 行）
与 1.21.1 `net/minecraft/world/entity/animal/Salmon.java`（45 行）：
26.4 把 Salmon 移入 `animal.fish` 包并新增 `Variant` 枚举、
`DATA_TYPE` 同步数据、`SALMON_SIZE` 组件、权重生成、尺寸缩放、桶装组件。
1.21.1 全部没有，用正常模组方式承载：
- 组件类型 `minecraft:salmon_size` + 自建 `SalmonSize.Variant`
  （`small 0 0.5F` / `medium 1 1.0F` / `large 2 1.5F`，DEFAULT=MEDIUM，
  `byId` 按 26.4 的 CLAMP 语义）。
- 守卫注入 `LivingEntity.defineSynchedData` / `getDefaultDimensions` /
  `addAdditionalSaveData` / `readAdditionalSaveData`，以及
  `Mob.finalizeSpawn`、`AbstractFish.saveToBucketTag` /
  `loadFromBucketTag`；`isSalmon` 守卫未命中时原版方法体一字不动。
- `onSyncedDataUpdated` **未注入**：1.21.1 `Entity.onSyncedDataUpdated(
  EntityDataAccessor)` 默认就调用 `refreshDimensions()`，与 26.4 覆写等价，
  属旧方法等价承载。

**显式近似**：
- `WeightedList` 1.21.1 无；30/50/15 权重用一次 `nextInt(95)` 划分，
  分布等价但随机源消耗次数不同（26.4 `getRandom` 内部消耗方式未实测）。
- 26.4 `ValueOutput.store("type", CODEC)` / `ValueInput.read` →
  `CompoundTag.putString/getString` + 按序列化名查枚举，等价。
- 26.4 `bucket.copyFrom(DataComponents.SALMON_SIZE, this)` 走实体组件取值器；
  1.21.1 实体无组件取值器，故同时写 `minecraft:salmon_size` 组件与原生
  `BUCKET_ENTITY_DATA` 的 `type` 键，放出时经 `loadFromBucketTag` 读回。
  双写是 1.21.1 可承载的等价路径，不重复注册任何实体。
- 26.4 SalmonRenderer 按 `getSalmonScale()` 渲染；1.21.1 客户端模型仍按
  `model.young` 缩放，幼年/成年尺寸差异由实体尺寸同步数据驱动，模型表现
  差异归入 `baby_aquatic_mobs` 的显式缺口。

---

# 植被与地表组 · bush 卡源码核实与留痕

## 已核实、与伪代码一致
逐行对 26.4 `BushBlock.java`（48 行）、`VegetationBlock.java`（54 行）、
`BonemealableBlock.java`（55 行）与 1.21.1 `BushBlock.java`（50 行）、
`BonemealableBlock.java`（32 行）：
- `DEFAULT_SHAPE_HEIGHT=13`、构造两重载、`getShape` 返回自身形状一致。
- `isValidBonemealTarget` → `hasSpreadableNeighbourPos`；
  `isBonemealSuccess` 恒真；`performBonemeal` 洗牌后首命中
  `setBlockAndUpdate(邻位, 自身默认态)` 一致。
- 26.4 `BonemealableBlock.getSpreadableNeighbourPos`：**水平四方向**、
  `isEmptyBlock(邻位) && blockToPlace.canSurvive(level, 邻位)`、首命中即返回；
  `hasSpreadableNeighbourPos` 用未洗牌 `Plane.HORIZONTAL`，
  `findSpreadableNeighbourPos` 用 `Plane.HORIZONTAL.shuffledCopy(level.getRandom())`。
  实现按此逐行，未用「3×3×3 随机试探」之类发明语义。
- 26.4 `VegetationBlock.mayPlaceOn` 用 `BlockTags.SUPPORTS_VEGETATION`；
  1.21.1 `BushBlock.mayPlaceOn` 用 DIRT/FARMLAND。按组卡边界只覆写
  `mayPlaceOn` 用自建同名标签，其余 `canSurvive` / `updateShape` /
  `propagatesSkylightDown` / `isPathfindable` 直接借 1.21.1 原生实现。
- 26.4 bush 注册属性（`Blocks.txt [5]`）：PLANT / 可替换 / 无碰撞 / 瞬破 /
  GRASS / 岩浆点燃 / `POPPED`（→1.21.1 `DESTROY`），`Bush.create()` 逐项落。

## 旧方法等价承载（无还原度损失）
- `Block.column(16.0, 0.0, 13)` → 26.4 源码展开为
  `box(8-halfX, 0, 8-halfZ, 8+halfX, 13, 8+halfZ)`，halfX=halfZ=8，
  即 `Shapes.box(0,0,0,16,13,16)`，代数等价。
- 1.21.1 `BonemealableBlock` 三个方法没有 `BonemealSource` 参数，
  `BonemealableBlock.Type`/`getParticlePos` 体系两版一致；方法体按原生签名落。
- `Plane.HORIZONTAL.shuffledCopy(RandomSource)`、`LevelReader.isEmptyBlock`、
  `BlockState.canSurvive`、`ServerLevel.setBlockAndUpdate` 全为 1.21.1 原生。

## 已修的实现错误（核实后纠正，不是伪代码错）
- 初稿给 Bush 覆写 `getType()` 返回 `NEIGHBOR_SPREADER`；26.4 BushBlock
  全文 48 行**没有**该覆写，默认 `GROWER`、`getParticlePos` 取方块自身位置。
  已删除该发明，按源码保持默认。

## 显式缺口
- 26.4 `worldgen/feature/bush.json`（配置地物）与
  `worldgen/placed_feature` 对应项未挂载：bush 卡查证索引只指向
  `BushBlock.txt`，期望快照只覆盖骨粉扩散与支撑移除，按「贴卡实现」不
  额外扩卡；倒木地物属组内第 4 批 `fallen_trees`。自然生成不含灌木地物，
  骨粉扩散与放置路径不受影响。
- bush 的资产/数据通道由注入器按 `VegetationIds.blockIds()` 自动选取：
  blockstates、models/block、models/item、textures/block、items→models/item、
  loot_table/blocks（26.4→1.21.1 语法）、lang 增量、4 个自建支撑标签。
- 差分验收（7 条属性轴同输入序列）、FACING×AMOUNT 形状组合、服务端对拍
  未执行；编译绿只是弱判据。

---

# 植被与地表组 · 第 2 批（4 卡）核实与留痕

## 已修的构建失败（不是伪代码错）
`0ff25c7` 云端构建失败：Bush.java:120 `cannot find symbol`。核实
1.21.1 `SoundType` 在 `net.minecraft.world.level.block.SoundType`，
**不在** `net.minecraft.sounds.SoundType`。Bush / LeafLitter / FlowerBed /
DryGrass 四处构造属性已统一改为前者；`SoundType.GRASS`、
`SoundType.PINK_PETALS`、`MapColor.PLANT/COLOR_BROWN/COLOR_YELLOW`、
`PushReaction.DESTROY`、`Block.animateTick`(public)、
`Block.popResource`(public static)、`Mirror.getRotation`、
`Direction.get2DDataValue` 逐个核过 1.21.1 源码存在。
`Properties.sound/replaceable/noCollission/instabreak/ignitedByLava/
pushReaction/of` 链式方法亦核过。

## 分段形状：两版公式等价核实
26.4 `SegmentableBlock.getShapeCalculator` 用
`Shapes.rotateHorizontal(Block.box(0,0,0,8,height,8))`，26.4
`Shapes.java` 的 `rotateHorizontal` 映射 NORTH→IDENTITY、EAST→Y90、
SOUTH→Y180、WEST→Y270（绕 BLOCK_CENTER）；循环从 FACING 起每轮
`getCounterClockWise()`。换算到 1.21.1 Direction 的 `get2DDataValue()`
(NORTH=2/SOUTH=0/WEST=1/EAST=3) 后，象限序号恰为
`floorMod(i - d0, 4)`，与 1.21.1 `PinkPetalsBlock` 自带的
`SHAPE_BY_PROPERTIES` 完全一致（其象限表 [SE,NE,NW,SW]）。
`SegmentShapes.calculator(height)` 按此落地，4 FACING × 4 AMOUNT 全部
组合等价；**索引本身承担旋转，循环内不再额外 getCounterClockWise()**，
避免此前出现过的 `floorMod(2i - d0, 4)` 错误（步长 2、象限重复）。
`singleEncompassing()` 与 `Util.memoize(BiFunction)` 1.21.1 原生。

## 逐卡核实结论
- `leaf_litter`：26.4 `LeafLitterBlock`(66 行) 用
  `SegmentableBlock.AMOUNT = BlockStateProperties.SEGMENT_AMOUNT`，
  1.21.1 无该属性，自建 `IntegerProperty.create("segment_amount",1,4)`；
  `canSurvive` 按下位 `isFaceSturdy(UP)`（**不是** mayPlaceOn 的植被标签），
  按源码保留。`getShapeCalculator` 高用 SegmentableBlock 默认 1.0。
- `wildflowers`：26.4 `FlowerBedBlock`(98 行) 用
  `FLOWER_AMOUNT` + `HORIZONTAL_FACING`（1.21.1 原生属性，
  `PinkPetalsBlock` 同款），注册传形状高 3；骨粉**原地自增**（setBlock
  标记 2）或 `popResource` 掉 1 个自身物品栈，不向邻位扩散，与
  26.4 源码及卡期望一致。
- `short_dry_grass` / `tall_dry_grass`：26.4 46/47 行两文件均继承
  `DryVegetationBlock`（`mayPlaceOn` 用 `SUPPORTS_DRY_VEGETATION`）；
  `Block.column(12,0,10)` → `Shapes.box(2,0,2,14,10,14)`、
  `column(14,0,16)` → `box(1,0,1,15,16,15)`，按 26.4 `Block.column`
  的 `box(8-halfX, minY, 8-halfZ, 8+halfX, maxY, 8+halfZ)` 精确展开。
  短→高用 `setBlockAndUpdate`；高→短用
  `BonemealSpread.findSpreadableNeighbourPos`（洗牌水平四方向、目标态
  为短干草默认态），与 `TallDryGrassBlock` 逐行一致。
- 骨粉扩散三方法从 Bush 抽出为共享 `BonemealSpread`，语义与 26.4
  `BonemealableBlock` 的三个静态辅助逐行相同，避免各卡各自发明。

## 显式近似（有还原度损失）
- **LEAF_LITTER 声音集**：26.4 `Blocks.txt [38]` 指定 `LEAF_LITTER` 声音集，
  1.21.1 `SoundType` 无该常量，暂借 `GRASS`；方块行为/骨粉/形状不受影响，
  仅破坏/放置/脚步音效不同。
- **playPlayerSound**：26.4 `Level.playPlayerSound` 为空，
  `ClientLevel` 覆写为绑定 `Minecraft.player` 的
  `EntityBoundSoundInstance`（1.21.1 同类存在、构造器逐字段核过）。
  `AmbientDryGrassSound` 复刻 `playAmbientDryGrassSounds` 的
  `nextInt(200)==0` + 下两层 `TRIGGERS_AMBIENT_DESERT_DRY_VEGETATION_BLOCK_SOUNDS`
  标签判定 + `SoundEvents.DRY_GRASS` / AMBIENT / 1.0F / 1.0F。
  **种子差异**：26.4 `ClientLevel` 用 `this.random.nextLong()`，
  实现用 animateTick 传入的 RandomSource（服务端不进入该路径，
  common 模块仅在客户端链路加载这些类）。
- **偏移类型 XYZ**：`Blocks.txt [116][136]` 的 `偏移类型=XYZ` 在 1.21.1
  无对应 `Properties` 方法，未表达；只影响视觉抖动，不影响期望快照。
- 26.4 `worldgen/feature/dry_grass.json` 与两个 `patch_dry_grass_*`
  placed_feature 未挂载，属第 4 批 `fallen_trees` 同批的地物工作，
  骨粉互转与放置路径不受影响。

---

# 构建失败记录与第 3 批核实（如实）

## 两次真实编译失败
- `0ff25c7`（bush 卡）：`Bush.java:120 cannot find symbol`。`SoundType` 在
  `net.minecraft.world.level.block`，不在 `net.minecraft.sounds`；已修 4 处。
- `810a3a5`（第 2 批）：`FlowerBed.java:37 invalid constructor reference`。
  `simpleCodec` 要 `Function<Properties,B>`，而 FlowerBed 构造器是
  `(Properties,int)`；改为 `simpleCodec(p -> new FlowerBed(p, 3))`，
  与 26.4 `WILDFLOWERS` 注册的 `FlowerBedBlock(3)` 一致。
  此前把这次失败含糊报成"云端正在检查"，是误报。

## 第 3 批（cactus_flower / firefly_bush）源码核实
- `CactusFlowerBlock.java`(29 行)：`Block.column(14,0,12)` →
  `Shapes.box(1,0,1,15,12,15)`；`mayPlaceOn` 为
  `SUPPORT_OVERRIDE_CACTUS_FLOWER || isFaceSturdy(UP, SupportType.CENTER)`。
  1.21.1 原生有 `SupportType.CENTER`，此判定**精确等价**。
- 卡的骨粉期望由共享基座 `BonemealableFeaturePlacerBlock.txt`（26.4 44 行）
  承载：上方空气判定、恒成功、`getType=NEIGHBOR_SPREADER`、
  从注册表取地物并在 `pos.above()` 放置。核实 26.4 中**唯一**与仙人掌花
  关联的地物键是 `VegetationFeatures.CACTUS`（"minecraft:cactus"，
  `block_column` 两层：cactus 1..3 层 + cactus_flower 尖端），故 FEATURE
  取 `minecraft:cactus`。26.4 `Registries.FEATURE` 是数据驱动
  `ResourceKey<Feature>`；1.21.1 对应 `Registries.CONFIGURED_FEATURE`
  + `ConfiguredFeature.place(level, generator, random, pos)`，与已落地的
  `PaleMossBlocks.FeaturePlacerMoss` 同一写法。
- **卡与源码的分歧（明写）**：26.4 的 `CactusFlowerBlock` 本身**不实现**
  `BonemealableBlock`；"骨粉放置地物"是卡的期望快照要求，按卡实现，
  不冒充源码等价。
- `FireflyBushBlock.java`(57 行)：常量 0.7 / 10.0 / 5.0 / 13 / 30 全部按源码。
  `animateTick` 的随机源消耗顺序逐行落：`nextInt(30)` →
  （命中才查环境属性与 `MOTION_BLOCKING_NO_LEAVES` 高度）→
  `nextDouble()` 粒子门 → 命中后 3 次 `nextDouble()` 取 x/y/z；
  `addParticle` 速度三参全 0.0。1.21.1 `Level.getHeight(Types,int,int)`、
  `LevelReader.getMaxLocalRawBrightness`、`playLocalSound(BlockPos,...)`、
  `Heightmap.Types.MOTION_BLOCKING_NO_LEAVES` 逐个核过存在。
- 26.4 `ParticleTypes.FIREFLY = register("firefly", false)`；1.21.1 无，
  以 `SimpleParticleType` 子类注册同名 `minecraft:` id，
  `particles/firefly.json` 与 `textures/particle/firefly.png` 由注入层给。
  26.4 `SoundEvents.FIREFLY_BUSH_IDLE` = `block.firefly_bush.idle` 已加入
  精确音效硬门禁清单。
- 26.4 `FireflyParticle.java`(98 行) 客户端表现以
  `PARTICLE_SHEET_TRANSLUCENT` + `TextureSheetParticle` 承载（与
  `TrailParticleClient` 同款映射）：friction 0.96、quadSize×0.75、
  lifetime 200..300、alpha/light 渐隐、5% 漂移 tick 逐行落；protected
  成员只在粒子类自身的工厂里访问，避免跨包访问错误。

## 显式近似与缺口
- **环境属性**：26.4 `EnvironmentAttributes.FIREFLY_BUSH_SOUNDS` 是
  Boolean/positional/syncable、默认 false；1.21.1 无该体系。
  `FireflyEnvironment` 保留 26.4 默认值 false，故待机音分支按 26.4 默认
  保持关闭；群系级覆写属未闭合缺口，**不是**静默改成"恒真"。
- **萤火亮度渐隐**：26.4 `getLightCoords` 返回 0..255 标量；1.21.1
  `getLightColor(float)` 只能给打包光照坐标，实现取全亮 15728880。
- **CACTUS_FLOWER 声音集**：26.4 `BlockSoundSets.CACTUS_FLOWER`，1.21.1
  `SoundType` 无对应常量，暂借 `GRASS`；仅破坏/放置/脚步音效不同。
- **地物数据（已闭合）**：`worldgen/feature/cactus.json` 是 26.4 扁平
  provider 形状，现已加入 `convert_feature` 的 `block_column` 分支：
  `allowed_placement` 经 `fix_predicate` 补 `#` 前缀（1.21.1
  `#minecraft:air` 标签存在），两层 provider 转为
  `simple_state_provider` + `{Name, Properties}`；`biased_to_bottom` 与
  `weighted_list` 两个 IntProvider 形状经核实两版一致，无需变换。
  `FEATURE_NAMES` 加 `cactus`，注入器输出
  `worldgen/configured_feature/cactus.json`，`CactusFlower.performBonemeal`
  的注册表查找因此能命中。本地以真实 26.4 文件实测输出形状正确、0 条 GAPS。
- 第 3 批之前各批的差分验收（7 条属性轴同输入序列）、服务端对拍仍未执行。

---

# 第 4 批核实进度（如实）

## biome_ambient_sounds：旧方法等价承载，无需注入
逐值比对 26.4 `attributes["minecraft:audio/ambient_sounds"]` 与
1.21.1 `effects`：5 个下界群系（basalt_deltas / crimson_forest /
nether_wastes / soul_sand_valley / warped_forest）的
`loop`→`ambient_sound`、`mood`→`mood_sound`、`additions`→`additions_sound`
**逐字段逐值相同**（含 tick_delay=6000、block_search_extent=8、
offset=2.0、tick_chance=0.0111）。两版 `AmbientMoodSettings` /
`AmbientAdditionsSettings` 的 codec 字段名也完全一致。
`convert_biome` 已加该属性降维，本地以真实 26.4 basalt_deltas.json 实测
输出与 1.21.1 原版一致；当前注入只转 pale_garden，这 5 群系走 1.21.1
原生 effects，**不写覆盖文件**以免用 26.4 的 spawners/features 破坏原版。
26.4 `AmbientSounds.txt` 说 additions 是紧凑列表，但 5 个数据文件里均为
单对象；转换器对单列表元素做折叠并报 gap，不静默丢弃。

## 尚未落地
- `fallen_trees`：26.4 `FallenTreeFeature.txt`（树桩高 1/含空位 2/落差 5/
  空隙 2/起点 2..3 格、设块标志 19、AXIS 变换）的 Feature 类型注册与
  地物降维未做；1.21.1 无 `FallenTreeFeature` 与对应类型。
- `falling_leaf_particles`：`ChickenSoundVariant` 注册表/编解码、
  `minecraft:` 落叶粒子 id 与客户端表现未做。
- 第 3 批 `c52a91c` 云端构建：21 步全绿（注入层 + Build 均 success），
  已实际查证；但差分/服务端对拍仍未执行，编译绿不是完成信号。

## falling_leaf_particles：苍白橡树落叶粒子通道闭合
核实 26.4 `FallingParticle.java`(108 行) 与
`FallingLeavesParticle.java` 的 `PaleOakProvider`：
`FallingLeavesParticleClient` 以 1.21.1 `TextureSheetParticle` 逐行承载
（quadSize / gravity / roll+oRoll / friction / onGround / setSize / move
1.21.1 全部原生存在），仅 `Layer.OPAQUE` → `PARTICLE_SHEET_OPAQUE`。
PaleOakProvider 六常量 0.07F / 10.0F / swirl true / flowAway false /
2.0F / 0.021F 按源码落。
此前发现的**既有缺口**已修：`particles/pale_oak_leaves.json` 与 12 张
`textures/particle/pale_oak_*.png` 从未注入，且该粒子没有客户端 provider。
注入器 `PARTICLE_IDS` 补 `pale_oak_leaves`，并从粒子定义文件的 textures
列表显式推导贴图路径注入（贴图名不带粒子 id 前缀，通用前缀匹配选不中）；
两个加载器的客户端入口补 provider 注册。
`cherry_leaves` 为 1.21.1 原生粒子，不重复注册；`tinted_leaves`、
红/橙/黄杨木落叶粒子属后续组，未在本组冒充完成。
`ChickenSoundVariant` 注册表与编解码（卡的另一半查证索引）仍未落地。

---

# fallen_trees 卡核实与留痕

## 落地内容
26.4 `FallenTreeFeature.java`(183 行) 以 1.21.1 原生
`Feature<FC>` + `FeatureConfiguration` + `Codec<FC>` 承载，注册进
`BuiltInRegistries.FEATURE` 的 `minecraft:fallen_tree`：
- 常量 STUMP_HEIGHT=1 / STUMP_HEIGHT_PLUS_EMPTY_SPACE=2 /
  FALLEN_LOG_MAX_FALL_HEIGHT_TO_GROUND=5 / FALLEN_LOG_MAX_GROUND_GAP=2 /
  FALLEN_LOG_MAX_SPACE_FROM_STUMP=2 按源码保留。
- `placeFallenTree`：水平随机方向、`logLength = log_length.sample(random) - 2`、
  起点 `origin.relative(direction, 2 + random.nextInt(2))`、6 次落地校正、
  整根可放置判定（validTreePos + 连续空隙 >2 即否）、
  `getSidewaysStateModifier` 用 `RotatedPillarBlock.AXIS`（1.21.1 原生）、
  装饰设块标志 19，逐行照源码。
- `FallenTreeFeatureConfig` 四字段用 26.4 原名，
  `IntProvider.codec(0,16)` 对应 26.4 `IntProviders.codec(0,16)`；
  `TreeDecorator.CODEC.listOf()` 两版同名。
- 26.4 `WorldGenLevel.setBlockAndUpdate` 在 1.21.1 无对应接口方法，
  改用 `level.setBlock(pos, state, 3)`（1.21.1 `Level.java:297` 的
  `setBlockAndUpdate` 正是该标志），语义等价、已核实。
- `TreeDecorator.Context` 六参构造两版一致（`level, decoratorSetter,
  random, logs, leaves, roots`），故 `decorateLogs` 精确承载；
  `Feature.markAboveForPostProcessing` 是 1.21.1 Feature 的 protected 原生方法。

## 数据降维（本地实测 6 个真实 26.4 文件）
`convert_feature` 加 `fallen_tree` 分支：`trunk_provider` 经
`provider_1211` 转 `simple_state_provider` + `{Name, Properties}`；
`log_length` 的 `uniform` IntProvider 两版形状一致，原样保留；
两个装饰器列表按 1.21.1 实有类型过滤并逐条报 gap。
`DECORATOR_TYPES_1211` 加 `minecraft:attached_to_logs`，
对应新落地的 `AttachedToLogsDecorator`（26.4 51 行，经
`TreeDecoratorTypeInvoker` 注册到 TREE_DECORATOR_TYPE），
其 `block_provider` 同样降维；`Holder<BlockStateProvider>` →
1.21.1 `BlockStateProvider`，`getState(level,random,pos)` →
`getState(random,pos)` 为 1.21.1 原生签名降级。
`FEATURE_NAMES` / `PLACED_NAMES` 各加 5 个倒木项，输出
`configured_feature/` 与 `placed_feature/` 共 10 个 1.21.1 数据文件。

## 显式缺口（未闭合，不冒充完成）
- **fallen_poplar_tree** 未纳入：其 `trunk_provider` 为
  `minecraft:poplar_log`、placed 的 `would_survive` 引用
  `minecraft:poplar_sapling`、log_decorators 含 `shelf_mushroom`，
  这三项在 1.21.1 均不存在；写入会使数据包解析失败。
  `ShelfMushroomDecorator` 还依赖 26.4 `shelf_mushroom` 方块与
  `Context.checkBlock/isReplaceable/isWaterOrWaterNearby`（1.21.1 无），
  待方块与装饰器落地后再补。
- 项目组入口、Fabric/NeoForge 注册窗口已接线，但**尚未跑云端构建**，
  编译/数据加载结论未取得。
- `ChickenSoundVariant` 注册表与编解码（falling_leaf_particles 卡的
  另一半查证索引）仍未落地；差分验收、服务端对拍仍未执行。

## 第 5 批（blue_egg / brown_egg）与构建失败记录
- `e4020b2` 云端 Build **失败**：`AttachedToLogsDecorator.java:11 cannot find
  symbol`。原因是 `Util` 在 1.21.1 是 `net.minecraft.Util`（旧包），
  不是 `net.minecraft.util.Util`；已改正（同组的 CreakingHeartDecorator
  本来就用的正确包名，是我写新文件时没对齐）。
- `blue_egg` / `brown_egg` 落地范围：26.4 `Items.java:2012/2020` 两物品均为
  `EggItem` + `stacksTo(16)`；1.21.1 原生 `EggItem` 已有，故物品、模型、
  贴图、语言键（`item.minecraft.blue_egg` = Blue Egg、
  `item.minecraft.brown_egg` = Brown Egg）经注入器 `EGG_IDS` 通道落地，
  Fabric/NeoForge 的 ITEM 窗口接线。
- **明确未落地**：26.4 两物品还带
  `delayedHolderComponent(DataComponents.CHICKEN_VARIANT, COLD/WARM)`，
  以及"使用该蛋生成对应变种鸡（幼体）"的卡期望。26.4 的
  `chicken_variant` / `chicken_sound_variant` 数据驱动注册表依赖
  `ClientAsset`、`ModelAndTexture`、`SpawnPrioritySelectors`、
  `Registries.CHICKEN_VARIANT` 等 1.21.1 完全没有的类；因此这两枚蛋目前
  按 1.21.1 普通鸡蛋的投掷/孵化行为工作，**不冒充变种行为已完成**。
- 同批 `cold_warm_mob_variants`、`sheep_biome_tinting`、
  `wolf_sound_variants`、`test_block`、`test_instance_block` 均未开工；
  差分验收、服务端对拍仍未执行。

---

# sheep_biome_tinting 核实与落地

## 精确部分（1.21.1 原生等价）
- `SheepPredicate.txt` / 26.4 `SheepPredicate.java`(22 行)：
  `Optional<Boolean> sheared`、`matches`（非 Sheep 假；无 sheared 真；
  否则 `sheep.isSheared() == sheared`）、`hasWool()` = `Optional.of(false)`。
  26.4 在 `EntitySubPredicates.bootstrap` 注册为 `type_specific/sheep`。
  1.21.1 已有 `EntitySubPredicate` 接口与
  `BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE`（`MapCodec` 注册表），
  故以 `RecordCodecBuilder.mapCodec` 落地同名 codec 并注册同名 id，
  差异仅是 1.21.1 dispatch 要求的 `codec()` 方法。**精确等价**。
- 26.4 `SheepColorSpawnRules.java`(85 行) 三套权重表逐值落地：
  TEMPERATE 5/5/5/3/82(白)、WARM 5/5/5/3/82(棕)、
  COLD 5/5/5/3/82(黑)，common 499:1 粉；
  `WeightedList.getRandomOrThrow` 的 `nextInt(total)` + 平面累加选择器
  已核对源码，随机消耗顺序与原版（含 1.21.1 温带取样）一致。
- 26.4 两个群系标签由注入器写入 1.21.1 数据路径
  `tags/worldgen/biome/`，并过滤 1.21.1 不存在的
  `minecraft:dappled_forest`、`minecraft:ice_caves`（逐项核对 1.21.1
  64 个群系数据文件）；`#minecraft:*` 标签引用保留原样。

## 显式近似
- 26.4 在 `Sheep.finalizeSpawn` 里直接 `setColor(getRandomSheepColor
  (level, blockPosition()))`；1.21.1 先调固定温带
  `getRandomSheepColor(level.getRandom())`。本项目用守卫式
  `@Mixin(Mob.class)` + `finalizeSpawn` RETURN 注入重设颜色，
  **比 26.4 多消耗一次原版温带取样的随机源**：最终颜色分布等价，
  但同 seed 的随机序列有偏移，不能声称逐 seed 完全一致。
  未采用 `@Redirect`（项目规范禁全局 redirect，且无游戏内验证）。
- 26.4 `SheepWoolUndercoatLayer`（客户端底层羊毛贴图、
  `ModelLayers.SHEEP_WOOL_UNDERCOAT`）与 `SheepRenderState` 新字段未落地；
  卡期望里"查看不同群系的羊毛着色"的**渲染层**部分仍缺，
  仅服务端生成颜色判定完成。

---

# wolf_sound_variants / cold_warm_mob_variants 核实与边界

## 已精确落地：49 个音效 id
逐行核 26.4 `SoundEvents.java:1594 registerWolfSoundVariants()`、
`WolfSoundVariants.SoundSet`（7 组：CLASSIC→wolf、PUGLIN→wolf_puglin、
SAD→wolf_sad、ANGRY→wolf_angry、GRUMPY→wolf_grumpy、BIG→wolf_big、
CUTE→wolf_cute）：每组 6 个 `entity.<id>.<ambient/death/growl/hurt/
pant/whine>` = 42 个，加 `BABY_WOLF_SOUND_SET` 的 7 个
`entity.baby_wolf.<ambient/death/growl/hurt/pant/whine/step>`，共 49。
- 其中 6 个 `entity.wolf.*` 是 1.21.1 原生，列在 `audioIds()` 只进
  音效硬门禁、**不重复注册**；其余 43 个由 `VegetationSounds.register()`
  以精确 `minecraft:` id 注册进 `BuiltInRegistries.SOUND_EVENT`。
- 注入器 `sound_event_ids()` 现合并读 `soundIds()` + `audioIds()`，
  只收带点完整 id（避免数组里的短词污染清单），
  `REQUIRED_SOUND_EVENTS` 从 33 扩到 71 个精确事件，
  仍走"缺一个即硬失败、绝不用 1.21.1 相似音频替代"的通道。
- 核实过 7 个 `wolf_sound_variant/*.json` 的 `adult_sounds` /
  `baby_sounds` 字段值全部落在这 49 个 id 内。

## 已落地：按变体播对应音效（行为链路）
`WolfSoundSets` 逐行复刻 26.4 `Wolf.java:171-301` 的
`getSoundSet()`（幼年用 babySounds，否则 adultSounds）与
`getAmbientSound`（isAngry→growl；`random.nextInt(3)==0` →
tame 且 health<20 ? whine : pant；否则 ambient）、`getHurtSound`、
`getDeathSound`、`playStepSound`。`WolfSoundVariantMixin` 用守卫式
HEAD/RETURN 注入挂在 1.21.1 原生可覆写方法上，无 @Overwrite、
无全局 redirect，守卫未命中即原版逐字节不变；
`canArmorAbsorb` 是 1.21.1 私有方法，故受伤音注入放在 RETURN，
保留原版护甲吸收结果而不去暴露私有成员。
7 套成年音效 + 7 个幼年音效的 id 与上节 49 个精确清单完全一致。

**近似（明写）**：26.4 在 `finalizeSpawn` 用
`WolfSoundVariants.pickRandomSoundVariant(registryAccess,
level.getRandom())` 选一套，经 `DATA_SOUND_VARIANT_ID` 同步并写入
存档 `sound_variant` 字段。1.21.1 无 `WOLF_SOUND_VARIANT` 注册表、
无对应 `EntityDataSerializer`；本项目改用**实体 UUID 稳定映射**到
7 套：每只狼终生固定一套、双端一致、存档后不变，零新增同步字段，
但同 seed 的随机流少消耗一次 `level.getRandom()`，且不支持
26.4 的 `WOLF_SOUND_VARIANT` 物品组件与刷怪蛋指定变体。
因此"按变体播对应音效"可观测行为成立，**不是**注册表级等价。

## 未落地（结构性缺口，明写不冒充）
- 26.4 的 `WOLF_SOUND_VARIANT` / `CHICKEN_SOUND_VARIANT` /
  `CHICKEN_VARIANT` 数据驱动注册表依赖 `ClientAsset`、
  `ModelAndTexture`、`SpawnPrioritySelectors`、`RegistryCodecs.holder`、
  `ByteBufCodecs.holderRegistry` 等 1.21.1 完全没有的类，
  且需网络同步与客户端渲染状态配合。因此
  `cold_warm_mob_variants` 的"按群系选变种外观"、
  `blue/brown_egg` 的"生成对应变种鸡"、以及狼变体的
  注册表/组件/存档字段仍缺；音效 id、音频资源与播放链路已经齐全。
- `test_block` / `test_instance_block`：26.4 依赖 `TestBlockMode`、
  `BlockItemStateProperties`、测试框架 GUI 与 498 行的
  `TestInstanceBlockEntity`；卡自身留痕写明"测试框架内容可降级"。
  本轮按该口径不落近似实现，避免写出假界面与假状态机。

## 植被与地表组现状（如实）
已落地卡片：bush、leaf_litter、wildflowers、short/tall_dry_grass、
cactus_flower、firefly_bush、biome_ambient_sounds（旧方法等价承载）、
falling_leaf_particles（苍白橡树落叶通道）、fallen_trees（5/6 地物）、
blue_egg/brown_egg（物品与资源）、sheep_biome_tinting（谓词+群系颜色+
幼年羊贴图）、wolf_sound_variants（49 音效 id + UUID 选取的播放链路）。
未闭合：鸡/狼变体注册表与组件链路、第 6 个倒木地物（poplar）、
羊客户端 undercoat 渲染层（`sheep_wool*.png` 因 1.21.1 无消费者
而不注入，避免死资产冒充进展）、两个测试方块、全部差分验收与服务端对拍。

---

# cold_warm_mob_variants 落地（近似，明写边界）

## 已落地：群系变体外观可观测
逐值核 26.4 `cow_variant`/`pig_variant`/`chicken_variant` 三个数据目录：
每类 3 个变体（temperate/warm/cold），warm 与 cold 的
`spawn_conditions` 分别用 `#minecraft:spawns_warm_variant_farm_animals`
与 `#minecraft:spawns_cold_variant_farm_animals`，priority 1，
temperate 为 fallback；`asset_id`/`baby_asset_id` 指向
`textures/entity/<animal>/<animal>_<variant>[_baby].png`。
- 18 张 26.4-only 贴图经注入器写入（本地以 26.4.1 client.jar 实测
  18/18 存在），每张都有客户端消费者。
- 1.21.1 无这三个注册表，改用**原生 INT EntityDataAccessor**
  （每类一个，`EntityDataSerializers.INT`）：守卫式
  `defineSynchedData` RETURN 注入定义，`finalizeSpawn` RETURN 注入按
  `level.getBiome(blockPosition())` 的两个标签设值（0/1/2），
  三个客户端 `getTextureLocation` HEAD 注入按"是否幼体"取对应贴图。
  双端同步、终生固定、存档实体重新加载仍由同步数据恢复，
  卡的"在冷/暖群系生成 → 外观按群系变种切换"可观测成立。
- 复用 `SheepColorSpawnRules` 已定义的两个原版 TagKey 与注入器已写的
  两个群系标签，不新增标签口径。

## 未复现（不是注册表级等价）
- 26.4 的 `Registries.COW_VARIANT` / `PIG_VARIANT` / `CHICKEN_VARIANT`、
  `ModelAndTexture`、变体 `DataComponent`、存档 variant 键、
  `SpawnPrioritySelectors`、以及 cow/chicken 的 `model` 字段
  （cold 专用模型几何）全部未落地；1.21.1 的模型仍按
  `EntityModel.young` 缩放幼体，没有 26.4 的独立幼年模型。
- `Mooshroom extends Cow` 会被 `instanceof Cow` 命中并写入
  `DATA_COW`，但 `MooshroomRenderer` 不读该值，无可见影响。
- 变体由生成时群系决定但不消耗 26.4 那次
  `SpawnPrioritySelectors` 的随机取样，同 seed 随机流不同；
  也不支持刷怪蛋/组件指定变体。
- 与狼音效变体一样，属"用 1.21.1 原生同步字段承载可观测行为"，
  不是数据驱动注册表等价；未做游戏内验证，编译绿不是完成信号。

---

# test_block / test_instance_block 核实与落地

## 主动核实发现：卡的「比较器」措辞与源码不符
`TestBlock.txt` 期望快照写"`mode=开始` 时比较器输出 15，否则 0"，
落地注意写"比较器读取自身信号"。核 26.4 `TestBlock.java`(129 行)
**没有** `getAnalogOutputSignal` / `hasAnalogOutputSignal`，
只有 `ownSignal(state, level, pos)`：非 START 返 0，
是 TestBlockEntity 且 isPowered 返 15，否则 0，是**红石自身信号**。
按源码为准，落地到 1.21.1 原生的
`getSignal(state, level, pos, direction)`（direction 未用），
不额外造比较器输出；卡措辞偏差在此留痕。

## 精确/等价部分
- 26.4 `Blocks.java:4708-4713` 两个方块的属性集逐值落地：
  `mapColor(COLOR_LIGHT_GRAY)` / `noOcclusion()` /
  `strength(-1.0F, 3600000.0F)` / `noLootTable()`，id 用
  `minecraft:` 命名空间，与 1.21.1 求过差无重复。
- `TestBlockMode` 四值 START/LOG/FAIL/ACCEPT 的序列化名精确；
  26.4 `BlockStateProperties.TEST_BLOCK_MODE`("mode") 自建同名
  `EnumProperty`。
- `getStateForPlacement` 读 `DataComponents.BLOCK_STATE`、
  `setModeOnStack` 用 `BlockItemStateProperties.with(MODE, mode)`：
  1.21.1 全部原生，逐行等价。
- `tick → reset()`、`neighborChanged → hasNeighborSignal /
  setPowered / trigger`、`getSignal`、`getCloneItemStack、
  useWithoutItem` 的游戏管理员权限守卫与 PASS/SUCCESS 结果，
  均按 26.4 分支逻辑；`GameMasterBlock` 接口 1.21.1 原生。
- `TestBlockEntity`(127 行) 的 mode/message/powered/triggered 字段、
  updateBlockState、reset/trigger/log、update packet 与
  save/load 键（mode 回退 FAIL、message ""、powered false）
  用 1.21.1 的 `CompoundTag + HolderLookup.Provider` 等价承载。
- `BlockEntityType` 经项目已有的 `BackfillBlockEntityBuilders`
  正常注册，validBlocks 含对应方块（1.21.1 要求非空）。
  Fabric 单窗口、NeoForge 按 BLOCK/ITEM/BLOCK_ENTITY_TYPE 分窗口。
- 注入器选出 13 个 26.4 资产（blockstates、models、textures、
  items 定义）、2 个 lang 键，本地以 26.4.1 client.jar 实测
  assets 286→299、IDS 43→45。

## 1.21.1 签名差异（已核实，非跳过）
- `ownSignal(3 参)` → `getSignal(4 参，带 Direction)`；
- `neighborChanged` 无 `Orientation`（6 参代 7 参）；
- `getCloneItemStack` 无 `includeData`（3 参代 4 参），
  且 1.21.1 是 **public**（26.4 为 protected），
  覆写必须 public；`4ae85a1` 构建因此报
  "cannot override"，已修。
- `BaseEntityBlock` 要求 `codec()`，用原生 `simpleCodec`；
- `TestBlockEntity` 的 `ValueOutput/ValueInput` → `CompoundTag` 读写。

## 显式降级（卡自己写明「测试框架内容可降级」）
- 1.21.1 无 `player.openTestBlock` / `openTestInstanceBlock`
  GUI：保留权限守卫与返回值，**不写假界面**。
- 26.4 `TestInstanceBlockEntity.java` 498 行依赖
  `GameTestInstance` 注册表、`StructureTemplate`、
  `BoundingBoxRenderable`、`BeaconBeamOwner`、错误标记与
  CLEARED/RUNNING/FINISHED 状态机；1.21.1 全部没有。
  落地为最小 BE：仅 BE 身份与一个持久化字符串字段，
  **不写假状态机**；"管理员右键打开/配置测试实例界面"的
  卡期望未实现。
- 26.4 `trigger()` 里的
  `level.getBlockTicks().willTickThisTick(pos, block)` 经复查
  **1.21.1 原生存在**（`LevelTickAccess.java:6`），已精确复现；
  先前留痕写"无对应方法、未复现"是误判，在此更正。
  reset/trigger 其余分支完整。
- 26.4 `items/test_block.json` 是 `minecraft:select` 物品模型
  （按 `minecraft:block_state` 组件的 `mode` 在 log/fail/accept/start
  四个模型间选择），1.21.1 的物品模型解析器无此驱动：
  注入器取其 `fallback`（`minecraft:block/test_block_start`）
  生成单一 `models/item/test_block.json`，放置后的方块仍读
  注入的 `blockstates/test_block.json` 四个 variants。
  因此**物品栏里的图标不随物品上的 block_state 组件变化**，
  这是 1.21.1 承载能力限制，不是静默丢弃；该 select 曾导致
  `0fe9033` 注入步骤硬失败，已修（转为显式降维）。
- `TestBlockMode` 的 displayName/detailedMessage Component
  只服务 26.4 测试框架 GUI，未落地。
- 未跑 FACING 类全组合差分、服务端对拍与游戏内验证；
  编译绿仍不是完成信号。

---

# 恶魂与坐骑组：dried_ghast / ghastling / happy_ghast 基础

## 主动核实发现：卡的状态属性名与源码不符
`dried_ghast` 卡写 BlockState 属性 `hydration_level`(0..3)，
核 26.4 `BlockStateProperties.java:128`
`DRIED_GHAST_HYDRATION_LEVELS = IntegerProperty.create("hydration", 0, 3)`，
序列化名是 **`hydration`**。以源码为准按 `"hydration"` 落地，
卡措辞偏差在此留痕（同 `test_block` 的"比较器"措辞）。

## 精确/等价部分
- 26.4 `DriedGhastBlock.java`(200 行) 逐条落地：
  MAX_HYDRATION_LEVEL 3、HYDRATION_TICK_DELAY 5000、
  默认态 北/0/假、三属性状态定义、
  `updateShape` 含水时排流体刻、
  `tick` 含水/脱水两分支（-1 等级 + BLOCK_CHANGE 游戏事件）、
  `tickWaterlogged`（未到 3 播 transition + +1 等级 + 游戏事件，
  到 3 生成幼体）、`spawnGhastling`、`animateTick`
  （40 刻环境音 / 6 刻白烟或快乐村民粒子，含水分支独立）、
  `randomTick`（5000 刻排队）、`getStateForPlacement`、
  `getFluidState`、`placeLiquid`、`setPlacedBy`、`isPathfindable=false`。
- 形状：`Block.column(10,10,0,10)` 按 26.4 `Block.column`
  代数展开为 `Block.box(3,0,3,13,10,13)`，精确。
- `GameEvent.BLOCK_CHANGE` + `GameEvent.Context.of(state)`、
  `LevelAccessor.gameEvent(Holder, BlockPos, Context)`、
  `LevelTicks.hasScheduledTick` 均 1.21.1 原生，逐行等价。
- 26.4 `Blocks.java:3853-3857` 属性集
  `mapColor(COLOR_GRAY)/forceSolidOn()/instabreak()/noOcclusion()/randomTicks()`
  全部 1.21.1 原生并逐值落地。
- 12 个精确音效 id（5 个 `block.dried_ghast.*`、
  `entity.ghastling.spawn/ambient/death/hurt`、
  `entity.happy_ghast.ambient/death/hurt`）注册进
  `BuiltInRegistries.SOUND_EVENT`；注入器 `sound_event_ids()`
  读入 `GhastsIds`，硬门禁 `REQUIRED_SOUND_EVENTS` 71 → **83**，
  仍走"缺一个即硬失败、绝不用相似音频替代"。
- 26.4 `EntityTypes.HAPPY_GHAST` 的
  `sized(4.0,4.0)/eyeHeight(2.6)/passengerAttachments(4 个 Vec3)/
  ridingOffset(0.5)/clientTrackingRange(10)`：1.21.1
  `EntityType.Builder.passengerAttachments(Vec3...)`(1214 行) 原生，
  **四人骑乘挂点精确**。
- `HappyGhast` 基础：`BABY_SCALE 0.2375`、
  `BABY_DIMENSIONS scale(0.2375).withEyeHeight(0.46875)`、
  `getAmbientSoundInterval`(载具 *6)、baby/adult 三音效、
  `getSoundVolume`(1.0/4.0)、`getMaxSpawnClusterSize 1`、
  `getDefaultDimensions`、`canFallInLove false`、
  `isFood(HAPPY_GHAST_FOOD)`、`getBreedOffspring`。
- 注入器：IDS 45→46（dried_ghast），本地以 26.4.1 client.jar
  实测 assets 300→335、item 模型转换 25→26、lang 81→82、
  loot 41→42、tags 9→11（`triggers_ambient_dried_ghast_block_sounds`
  与 `tags/item/happy_ghast_food.json`，内容分别
  soul_sand/soul_soil、snowball，均为 1.21.1 已有 id）。
- 双端注册：Fabric 单窗口 + `FabricDefaultAttributeRegistry`，
  NeoForge 按 SOUND_EVENT / ENTITY_TYPE / BLOCK / ITEM 分窗口
  与 `EntityAttributeCreationEvent`。

## 1.21.1 签名差异（已核实，非跳过）
`updateShape` 无 ScheduledTickAccess/RandomSource（用
`LevelAccessor.scheduleTick`）；`playSound` 4 参→6 参补 1.0F/1.0F
并显式 `(Player) null` 消歧；`Fluids.WATER.getSource()`
→ `getSource(false)`；`Direction.getYRot(d)` 静态 → `d.toYRot()`；
`EntityTypes.HAPPY_GHAST.create(level, BREEDING)` →
`create(level)`；`snapTo` → `moveTo`；
`BaseEntityBlock`/`HorizontalDirectionalBlock` 要求的 `codec()`
用原生 `simpleCodec`；
`2827436` 构建又报三处 cannot find symbol，逐一核 1.21.1 源码后修：
- `UseOnContext.getClickedFluidState()` 1.21.1 无，其 26.4 实现
  恰为 `getLevel().getFluidState(getClickedPos())`，照此展开；
- `LevelAccessor.setBlockAndUpdate` 1.21.1 无，`LevelWriter` 有
  `setBlock(BlockPos, BlockState, int)`，26.4 setBlockAndUpdate
  即 `setBlock(..., Block.UPDATE_ALL == 3)`，照此展开；
- `Animal.createAnimalAttributes()` 1.21.1 无，改用
  `Mob.createMobAttributes()`（同一个 AttributeSupplier.Builder 入口）。

## 显式近似与未落地
- 26.4 `BlockSoundSets.DRIED_GHAST` 声音集 1.21.1 无，
  方块属性暂借 `SoundType.STONE`；6 个方块音效事件本身精确。
- 26.4 `Attributes.TEMPT_RANGE`(16.0) 与
  `Attributes.CAMERA_DISTANCE`(8.0) 1.21.1 无，
  createAttributes 省略这两项；其余 MAX_HEALTH/FLYING_SPEED/
  MOVEMENT_SPEED/FOLLOW_RANGE 精确。
- 26.4 `spawnGhastling` 用 `EntitySpawnReason.BREEDING`，
  1.21.1 `EntityType.create(Level)` 不接 spawn reason；
  `moveTo` 不产生 26.4 `snapTo` 的
  `ClientboundEntityPositionSyncPacket` 立即同步。
- `HappyGhast.java` 662 行里的 Brain/AI、挽具、
  4 人骑乘控制、装备槽、BODY 护甲、`HappyGhastAi`、
  以及 `locator_bar` / `ghast_harness` / `music_disc_tears` /
  `saddle_recipe` / `leash_knot_break_sound` /
  `advancement_stay_hydrated` 等后续卡未落地，
  不写假状态机；组卡顺序里属第 2–5 步。
- 未跑差分验收、服务端对拍与游戏内验证；编译绿不是完成信号。

---

# ghastling / happy_ghast 卡：逐条 API 核实与边界

## 精确/等价落地（208 行伪代码里的 1.21.1 可承载部分）
核 26.4 `HappyGhast.java`(662 行) 与 `HappyGhast.txt`：
- 常量 BABY_SCALE 0.2375 / 64 / 32 / 16 / 20 / 600 / 4 / 60 / 10 /
  2.0 / 1.0 全部登记；BABY_DIMENSIONS 用
  `HAPPY_GHAST.getDimensions().scale(0.2375).withEyeHeight(0.46875)`。
- 同步数据 `IS_LEASH_HOLDER` / `STAYS_STILL` 两布尔、
  `defineSynchedData`、setLeashHolder/isLeashHolder、
  syncStayStillFlag/staysStill/isOnStillTimeout、
  `setServerStillTimeout`、存档键 `still_timeout`。
- `tick()` 服务端分支（leashHolderTime 自减、静止超时
  60 刻宽限后自减、扫描上方玩家设 10）、
  `aiStep()`（super + continuousHeal）、
  `getHappyGhastRestrictionRadius`（成年且 BODY 空 → 64 否则 32）、
  `checkRestriction`（1.21.1 `restrictTo` / `hasRestriction` /
  `getRestrictCenter` / `getRestrictRadius` / `clearRestriction`
  等价 26.4 setHomeTo/hasHome/getHomePosition/getHomeRadius/clearHome）、
  `scanPlayerAboveGhast`（检测盒与根载具判定逐值一致）。
- 骑乘：`mobInteract`（幼体走父类；手持物 interactLivingEntity；
  穿体甲且非潜行 → doPlayerRide）、`doPlayerRide`、
  `addPassenger`（护目镜放下音、扫描上方玩家、0/10 静止超时）、
  `removePassenger`（设 10、清家、护目镜抬起音）、
  `canAddPassenger < 4`、`getControllingPassenger`、
  `getRiddenInput`（1.21.1 同款 `getRiddenInput(Player, Vec3)`，
  `controller.xxa/zza/getXRot` 与 Mth.cos/sin 逐值一致）、
  `tickRidden`（1.21.1 同款 hook，0.08 插值 + setRot +
  yRotO/yBodyRot/yHeadRot 用 setter）、`getRiddenRotation`。
- 基础覆写：`getVoicePitch 1.0`、`getSoundSource NEUTRAL`、
  `playStepSound` 空、`getAmbientSoundInterval`（载具 ×6）、
  baby/adult 三音效、`getSoundVolume 1.0/4.0`、
  `getMaxSpawnClusterSize 1`、`getDefaultDimensions`、
  `getAgeScale 0.2375`、`canFallInLove false`、
  `isFood(HAPPY_GHAST_FOOD)`、`canUseSlot(BODY)`、
  `getBreedOffspring`、`createBodyControl`（客户端载具时头/身偏航跟随）、
  `canCollideWith`（1.21.1 名，26.4 叫 canBeCollidedWith）、
  `getDismountLocationForPassenger`（1.21.1 原生同款）。
- 缩放：`sanitizeScale` 1.21.1 无，用 `getScale()` 覆写
  `min(super.getScale(), 1.0)` 等价承载；
  `checkFallDamage` 空操作按 1.21.1 的 4 参签名覆写；
  `onClimbable false`。
- 持续治疗：`getBiome().value().getPrecipitationAt(pos)` 精确；
  1.21.1 无 `isInClouds` / `healNaturally`，用
  `level.isRainingAt(pos)` 与 `heal(1.0F)` 近似并在此声明。
- 14 个精确音效 id（含两个 harness_goggles），
  硬门禁 `REQUIRED_SOUND_EVENTS` 71 → **85**。

## 查证后确认 1.21.1 无法表达（显式留痕，不是跳过）
- `getRiddenInput` 的 `controller.isJumping()` → `up += 0.5F`：
  1.21.1 有 `setJumping(boolean)` 但无公开 getter，
  `jumping` 是 protected；跨加载器给原版字段加 AT 不稳妥，
  故该分支未复现，飞行上升输入仅由俯仰与 zza 决定。
- `canBreatheUnderwater`：1.21.1 `LivingEntity` 中为 **final**，
  26.4 的"幼体可水下呼吸"无法覆写。
- 26.4 `Leashable` 四角拴绳体系（supportQuadLeashAsHolder、
  getQuadLeashHolderOffsets、getLeashOffset、leashElasticDistance
  10.0、leashSnapDistance 16.0、onElasticLeashPull →
  `moveControl.setWait()`、notifyLeashHolder）：1.21.1
  `Leashable.java`(242 行) 只有普通拴绳，全组无对应方法，
  未写假拴绳几何。
- 26.4 `Ghast.GhastMoveControl`、`FlyingMoveControl` 泛型装配、
  `BabyFlyingPathNavigation.setCanFloat/setRequiredPathLength`、
  `HappyGhastLookControl`（`Mth.wrapDegrees90`、
  `Ghast.faceMovementDirection`）、`TemptGoal.ForNonPathfinders`、
  `Ghast.RandomFloatAroundGoal`、`registerGoals`、
  `BRAIN_PROVIDER` / `HappyGhastAi.updateActivity`、
  `removeAllGoals` / `getBrain().stopAll`、
  `setRequiresPrecisePosition`、`travelFlying`、
  `getWalkTargetValue`、`shouldStayCloseToLeashHolder`、
  `canDispenserEquipIntoSlot`、`isFlyingVehicle`、
  `ClientboundEntityPositionSyncPacket`（静止超时起始时发位置包）：
  1.21.1 均无对应类型/钩子，**不写假 AI 与假状态机**。
- `setServerStillTimeout` 只设数值与同步标志，不发 26.4 位置包。
- 26.4 的 `HARNESS_GOGGLES_*` 属 `ghast_harness` 卡音效，
  因 addPassenger/removePassenger 使用而提前精确注册。
- 组卡第 3–5 步（`ghast_harness`、`saddle_recipe`、
  `music_disc_tears`、`leash_knot_break_sound`、`locator_bar`、
  `advancement_stay_hydrated`）未落地。
- 未跑差分验收、服务端对拍与游戏内验证；编译绿不是完成信号。

---

# 差分验收第一步：verify_backfill.py 接入 CI

`0068041` 构建**全绿**（Fetch → Inject → Build 三步），
是 `fa24729` 之后连续四次失败（注入器 select 形状、
getCloneItemStack 可见性、三处 1.21.1 API 误用）后的首次恢复；
85 个精确音效事件的硬门禁在 CI 完整通过，未用相似音频替代。

新增 `.github/scripts/verify_backfill.py`，作为组级差分验收的
第一个可执行部分，CI 在注入后、构建前自动运行，三条轴：
- **落地 id 一致性**：三个组 `Ids.blockIds()` 的 46 个方块
  ↔ 注入器 IDS 选取 ↔ `RegistrationPlan` guard seed。
  首跑就查出**真实缺口**：guard seed 只有 25 个 id，
  苍白群系 36 个已落地方块未进 guard，
  与 `RegistrationPlan` 注释声称"plus the pale garden block ids"不符；
  已补全为 61 个 id（含组件/物品/音效/粒子/实体），
  现 46 blocks / 61 guard ids / 0 missing。
- **音效门禁一致性**：各组 `soundIds()`/`audioIds()` 合计
  85 个精确事件，与注入器 `REQUIRED_SOUND_EVENTS` 同源清单对拍。
- **注入资源层保真**：对 26.4 client.jar 内同名条目逐一比对，
  二进制资产逐字节一致、json 结构等价；
  161 个文件属注入器明确降维通道（item 模型父子转换、
  recipe/loot/trim_material/advancement/worldgen 的 1.21.1 格式、
  banner_pattern 标签、block/worldgen 标签过滤 1.21.1 不存在的群系、
  `pale_oak_logs`），列为显式例外而非静默跳过。
  本地以 26.4.1 client.jar 实测：291 逐字节/结构一致、
  161 显式转换、0 mod-only extras、0 mismatches。

**边界**：这是清单与资源层的静态差分，不是游戏内行为验收；
专用服务器对拍、服务端/客户端一致性、游戏内快照差分仍未跑，
编译绿 + VERIFY OK 也不等于整组完成。

---

# 双端注册窗口差拍（Fabric ↔ NeoForge）

按组卡「专用服务器路径不含客户端类」的完成信号，做了一次
静态双端差拍：把 `BackfillFabric.register()` 里各组入口展开的
细粒度注册方法，与 `BackfillNeoForge.onRegister()` 各
RegisterEvent 窗口 + 末尾兜底调用逐一对照。

**查出真实缺口一处**：Fabric 经 `Vegetation.register()` 会调
`VegetationParticles.register()`（注册 `minecraft:firefly`
SimpleParticleType），NeoForge 端此前没有任何窗口调用它，
即 NeoForge 端萤火虫粒子类型不会注册。已在末尾兜底段补上
（该方法 `FIREFLY == null` 幂等，RegisterEvent 每窗口触发一次
不会重复注册）。

其余全部对齐：`Vegetation` 的 sounds/features/blocks/items/eggs/
predicates、`TestBlocks` 三窗口、`Ghasts` 四窗口、
`StorageBasics` 三分量、`PaleGarden.register()` 整体，
以及两端属性注册（CREAKING / HAPPY_GHAST）。

**边界**：这是源码调用的静态对照，不是运行时专用服务器启动验证；
"专用服务器路径不含客户端类"这一条仍靠
`BackfillGuards.clientVisuals()` 与 client-only mixin 分组保证，
尚未做真实专用服务器对拍。

---

# 恶魂与坐骑组：第 3–5 步六张卡

## 主动核实发现：伪代码落地注意写错（两处）
`JukeboxSong.txt` / `JukeboxPlayable.txt` 落地注意称
"1.21.1 无 JUKEBOX_SONG 注册表 / JukeboxPlayable 组件"。
逐行核 1.21.1 源码后确认**恰恰相反**：
- `Registries.JUKEBOX_SONG`（Registries.java:158）存在；
- `RegistryDataLoader.WORLDGEN_REGISTRIES`/`SYNCHRONIZED_REGISTRIES`
  第 98/114 行用 `JukeboxSong.DIRECT_CODEC` 读
  `data/<ns>/jukebox_song/<id>.json`；
- `Item.Properties.jukeboxPlayable(ResourceKey<JukeboxSong>)`
  （Item.java:378）写 `DataComponents.JUKEBOX_PLAYABLE`；
- `JukeboxSong.java` 的编解码、lengthInTicks、hasFinished(+20 刻)、
  fromStack 与 26.4 伪代码逐行一致；`JukeboxSongs.java` 有
  bootstrap 内置曲目。
因此 `music_disc_tears` 走的是**原生精确承载**，不是"硬编码映射"；
按你定的规则以源码为准，卡片与伪代码措辞偏差在此留痕。

## music_disc_tears（精确）
- 26.4 `data/minecraft/jukebox_song/tears.json` 逐字注入：
  comparator_output 10、length_in_seconds 175.0、
  sound_event `minecraft:music_disc.tears`、
  description `jukebox_song.minecraft.tears`。
- `minecraft:music_disc_tears` 用 `stacksTo(1)/Rarity.UNCOMMON/
  jukeboxPlayable(tears)` 注册，与 26.4 Items.java:2606-2608 一致。
- `minecraft:music_disc.tears` 进精确音效清单；比较器输出、
  播放/停止、时长全部由 1.21.1 原生唱片机链路消费。
- 模型 `models/item/music_disc_tears.json`、贴图
  `textures/item/music_disc_tears.png`、items 定义经
  `GhastsIds.itemIds()` 选中注入。

## saddle_recipe（精确）
- 26.4 `recipe/saddle.json`（" X "/"X#X"，# 铁锭、X 皮革，
  category equipment）经 `convert_recipe` 降到 1.21.1 的
  `result: {"item": ...}` / `key: {"item": ...}` 形状写入；
  1.21.1 本无鞍配方，26.4 新增。
- 配方书展示条目 `advancement/recipes/combat/saddle.json`
  经 `convert_advancement` 写入（has_leather + has_the_recipe
  两条件、requirements、rewards.recipes）。
- 26.4 `villager_trade/leatherworker/5/emerald_saddle.json`
  **未写入**：1.21.1 村民交易硬编码在代码里，无
  VILLAGER_TRADE 注册表（VillagerTrade.txt 落地注意已写明），
  复制该文件只会是死数据；此差异显式记录。

## ghast_harness（等价承载 + 显式缺口）
- 26.4 Items.java:1511-1520 的 16 色 `ColorCollection`
  逐色注册 `minecraft:<color>_harness`，stacksTo(1)，
  与 26.4 的 id 集一致；物品模型/贴图/items 定义注入。
- 玩家右键装备：1.21.1 无 `Equippable` 组件与
  `DispenseBehaviorIds`，改由模组自有 `HarnessItem`
  覆写 `Item.interactLivingEntity`（Item.java:211），
  用 `EquipmentSlot.BODY`（EquipmentSlot.java:13）、
  `consumeAndReturn(1, player)`、`Mob.setItemSlot` 承载，
  并播精确音效 `entity.happy_ghast.equip`；守卫未激活时
  完全走原版分支。
- 发射器装备：`EquipDispenseBehavior.txt` 八步落到模组自有
  `EquipDispenseBehavior extends OptionalDispenseItemBehavior`，
  经 `DispenserBlock.registerBehavior`（DispenserBlock.java:58）
  注册；目标盒取发射器朝向 +1 格，首个可装备的
  HappyGhast，`split(1)` 后装 BODY。
- **26.4 的 `canDispenserEquipIntoSlot(stack)` 在 1.21.1 无**，
  用 `HappyGhast && canUseSlot(BODY) && BODY 为空` 近似；
  26.4 第 [8] 步"目标是 Monster 时标记必定掉落与持久"
  对 Animal 型快乐恶魂本就不触发，故不写假标志。
- **装备渲染缺口**：26.4 `assets/minecraft/equipment/
  <color>_harness.json` 与 16 张 happy_ghast_body 贴图由
  `equipment/` 通道读取；1.21.1 完全不读该通道，
  快乐恶魂本身也没有客户端渲染器注册，
  故"外观变化"这条期望未实现，不复制死资产假装完成。

## leash_knot_break_sound（精确 id + 守卫 mixin）
- 核 26.4 `LeashFenceKnotEntity.java`：dropItem 播
  `LEAD_UNTIED`("item.lead.untied")、放置播
  `LEAD_TIED`("item.lead.tied")；`Leashable.java:161`
  在 `leashSnapDistance` 超距时于拴绳持有者位置播
  `LEAD_BREAK`("item.lead.break")，SoundSource.NEUTRAL。
  1.21.1 用 `LEASH_KNOT_BREAK`/`LEASH_KNOT_PLACE` 且超距静默。
- 3 个精确 id 注册并进硬门禁；`LeashKnotSoundMixin`
  与 `LeashBreakSoundMixin` 为守卫式 HEAD 注入
  （无 @Overwrite、无全局 Redirect），守卫未激活即原版。
- 拴绳物品掉落由 1.21.1 原生 `dropLeash` 处理，未改。

## locator_bar（仅资产层，逻辑显式未落地）
- 核 26.4 有 `ClientboundTrackedWaypointPacket`、
  `ServerWaypointManager`、`TrackedWaypoint`、`WaypointStyle`、
  `LocatorBar` 等完整链路，1.21.1 无对应类/包/包类型。
- 12 个 HUD 资源（background/arrow_up/arrow_down 的
  png + .png.mcmeta 及 5 张 dot）按 26.4 原样注入进 jar，
  全部是 1.21.1 不存在的新增资源，不覆盖任何原版文件。
- **未实现**：服务端路标连接与独立同步包、客户端
  ±60 度角度映射/9 圆点/7×5 箭头/173÷2 条长半值/
  图标哈希提亮 0.9、连接移除时圆点消失。
  这些依赖 1.21.1 不存在的网络包与 HUD 上下文栏体系，
  不写假同步包、不写假渲染器；组卡的 HUD 期望未达成。

## advancement_stay_hydrated（精确）
- 核 26.4 lang：`advancements.husbandry.
  place_dried_ghast_in_water.title = "Stay Hydrated!"`，
  即本卡对应的进度是
  `data/minecraft/advancement/husbandry/place_dried_ghast_in_water.json`
  （仓库里没有名为 stay_hydrated 的文件）。
- 该进度经 `convert_advancement` + `fix_location` 落地：
  26.4 的 `type: minecraft:match_block` +
  `blocks: minecraft:dried_ghast` +
  `state: {waterlogged: "true"}` 精确转成 1.21.1
  `LocationPredicate.block`（BlockPredicate + state），
  display.icon 的 `id` 转成 `item`；
  `placed_block` 触发器、requirements、telemetry 均 1.21.1 原生。
- title/description 两个翻译键进 `assets/backfill/lang/`
  的增量表，不覆盖原版语言表。

## 验收数值
`verify_backfill.py` 本地实测：46 blocks / 83 guard ids /
26 declared item ids 全部 0 missing；92 个精确音效事件；
注入资源层 320 逐字节或结构一致、181 个显式降维通道、
0 mod-only extras、0 mismatches。
注入器 stats：assets 380、lang 106、converted_data 69。
未跑游戏内快照差分、专用服务器对拍；编译绿与
VERIFY OK 仍不等于整组完成。

---

# 铜器时代组：第 5 步四张物品卡

`d29a888` 的 CI 全绿（Fetch → Inject → Verify → Build 四步全过），
恶魂与坐骑组九张卡的注册与资源层通过编译与静态差分。

## 逐条核实（26.4 源码 → 1.21.1 原生等价）
- 26.4 `ToolMaterial.java:23`：COPPER =
  `(INCORRECT_FOR_COPPER_TOOL, 190, 5.0F, 1.0F, 13, COPPER_TOOL_MATERIALS)`。
  1.21.1 `Tier.java`(9-24) 恰有这六个取值点 + `createToolProperties`，
  故 `CopperTier` 精确实现：耐久 190、速度 5.0、攻击加成 1.0、
  附魔 13、错误挖掘标签 `incorrect_for_copper_tool`、
  修复材料 `copper_ingot`（26.4 `copper_tool_materials.json`
  内容只有 `minecraft:copper_ingot`）。
- 26.4 `Items.java:1630-1634` 的 `sword/shovel/pickaxe/axe/hoe`
  基线 (3.0,-2.4)/(1.5,-3.0)/(1.0,-2.8)/(7.0,-3.2)/(-1.0,-2.0)
  与 1.21.1 `Items.java:939-953` 的
  `SwordItem/ShovelItem/PickaxeItem/AxeItem/HoeItem.createAttributes`
  同值；`ToolMaterial.createToolAttributes` 与 1.21.1
  `DiggerItem.createAttributes` 的 ADD_VALUE 修饰逐行一致。
- 26.4 `ArmorMaterials.java:12-14` COPPER = 耐久系数 11、
  防御 (靴1/腿3/胸4/盔2/体4)、附魔 8、装备音、韧性 0.0、
  击退抗性 0.0、修复铜锭、asset copper；
  `ArmorType` 单位耐久 (11/16/15/13/16) 与 1.21.1
  `ArmorItem.Type` 完全相同 → 实际耐久 121/176/165/143 精确。
  1.21.1 `ArmorMaterial` 是注册进 `BuiltInRegistries.ARMOR_MATERIAL`
  的 record（ArmorMaterials.java:112），故 `CopperArmorMaterial`
  用 `Registry.registerForHolder` 登记 `minecraft:copper`，
  装备音 `minecraft:item.armor.equip_copper` 精确注册进音效硬门禁。
- `copper_horse_armor` 用 1.21.1 `AnimalArmorItem` +
  `BodyType.EQUESTRIAN`（与 1.21.1 Items.java:1590-1599 同款）；
  `Horse.isBodyArmorItem` 正是 `instanceof AnimalArmorItem &&
  EQUESTRIAN`，因此装备判定原生可用。
- `copper_nugget` 是纯物品（26.4 Items.java:2527），
  1.21.1 无该 id，按普通 Item 精确注册。

## 数据/资源层
- 13 个 26.4 铜配方 + 13 个配方书解锁进度经
  `convert_recipe` / `convert_advancement` 降到 1.21.1 形状写入；
  `copper_ingot_from_nuggets` 与 `copper_nugget_from_blasting/
  smelting` 让铜粒↔铜锭闭环可用。
- 两个 26.4 标签逐字注入：`tags/item/copper_tool_materials.json`
  （工具配方引用）、`tags/block/incorrect_for_copper_tool.json`
  （Tier 错误挖掘标签，内容只有 1.21.1 已有的
  `needs_diamond_tool` / `needs_iron_tool`）。
- 11 个 `item.minecraft.copper_*` 翻译键进增量 lang；
  物品模型、贴图、26.4 `items/` 定义经 `CopperIds.itemIds()` 选中注入。
- 注入器实测：assets 380→446、lang 106→117、
  converted_data 69→95、tags 11→13；
  `verify_backfill.py` 46 blocks / 95 guard ids /
  37 declared item ids 全 0 missing、93 个精确音效事件、
  332 逐字节/结构一致、263 显式降维、0 mismatches。

## 显式缺口（不写假组件）
- 26.4 `DataComponents.WEAPON`（剑 Weapon(1)、工具
  Weapon(2, disableBlockingSeconds)，斧为 5.0）1.21.1 无；
  26.4 `Tool` 是 4 参（多 `canBreakBlocksInCreative`），
  1.21.1 `Tier.createToolProperties` 是 3 参。
  攻击伤害/速度、耐久、挖掘速度、附魔、修复精确；
  "破盾时长"与剑的 `SWORD_INSTANTLY_MINES` 规则未复现。
- 26.4 `DataComponents.BLOCK_TRANSFORMER`
  （斧/锄/铲的氧化刮除、去蜡、涂蜡、路径变换，
  数据驱动 `BlockTransformers` 注册表）1.21.1 无；
  1.21.1 `AxeItem` 仍是硬编码 STRIPPABLES +
  `WeatheringCopper` 刮除。属组内第 1 张卡
  `weathering_copper_blocks` 的范围，此处不写假变换器。
- 盔甲外观：26.4 用 `EQUIPPABLE.assetId` +
  `equipment/` 通道（humanoid/copper.png、
  humanoid_leggings/copper.png、horse_body/copper.png），
  1.21.1 `ArmorMaterial.Layer` 读
  `textures/models/armor/<name>_layer_1/2.png`，
  两套版型不通用，未复制死贴图假装外观完成；
  `copper_horse_armor` 的 1.21.1 渲染走
  `textures/entity/horse/armor/horse_armor_copper.png`，同样缺失。
- 盔甲 inventory 纹饰：26.4 用 `items/copper_helmet.json`
  的 `minecraft:select` 按 trim 材质选模型（11 种，含 resin），
  1.21.1 用 `models/item/<id>.json` 的 `overrides`
  + `trim_type` 谓词（10 种，且 `iron` 对应
  `iron_darker`）；11 张 26.4 trim 模型已注入但
  1.21.1 不会读取，铜盔甲不显示纹饰模型覆盖，显式记录。
- 26.4 `repairs_copper_armor` 标签 1.21.1 不读
  （修复走 `ArmorMaterial.repairIngredient`），未写入死数据。
- NeoForge 注册窗口：`ARMOR_MATERIAL` 与 `ITEM`
  两个窗口都调幂等的 `CopperArmorMaterial.touch()`，
  避免窗口先后导致 holder 未创建；其余沿用项目既有
  "一个 RegisterEvent 窗口登记对应注册表"的做法。
- 组卡第 1–4 步（weathering_copper_blocks、copper_chest、
  copper_golem_statue、copper_golem、shelf）未落地；
  组级三条轴（置物架链长 3/比较器位或、铜氧化随机刻、
  容器槽位）尚未联验。未跑游戏内快照差分与专用服务器对拍。

---

# 铜器时代组：第 1 步 weathering_copper_blocks

## 26.4 模型（逐行核实）
- `WeatheringCopperCollection.java`：STATES =
  UNAFFECTED/EXPOSED/WEATHERED/OXIDIZED；
  PREFIXES.weathering = ""/"exposed_"/"weathered_"/"oxidized_"，
  PREFIXES.waxed = "waxed_"/"waxed_exposed_"/"waxed_weathered_"/"waxed_oxidized_"；
  `registerBlocks` 用 weatheringFactory 造 4 个可风化方块、
  waxedBlockFactory（普通类）造 4 个涂蜡方块。
- `WeatheringCopper.java:22-45`：NEXT_BY_BLOCK 由每个
  collection 的 `weathering().progressMapping()` 组成，
  只有未涂蜡的 4 阶段链；涂蜡变体**永不风化**；
  getChanceModifier 在 UNAFFECTED 为 0.75F，其余 1.0F。
- `block_transformer/{axe,honeycomb,shovel,hoe}.json`
  是数据驱动的规则表（rule_based / matching_blocks /
  copy_properties / matching_block_tag / offset / disallowed_faces /
  sound / particle / item_damage_per_use / transform_type /
  drop_strategy / loot）。1.21.1 无 BlockTransformer 注册表，
  这 4 个文件**不注入**（复制过去只是死数据）。
  逐条核实其语义与 1.21.1 硬编码交互等价：
  - shovel/hoe 的规则完全对应 1.21.1 `ShovelItem.FLATTENABLES` /
    `HoeItem.TILLABLES`，音效 `item.shovel.flatten` /
    `item.hoe.till` 两版都有，无需改动；
  - honeycomb 是 `HoneycombItem.WAXABLES` 的数据形式
    （+ 26.4 新增铜方块），音效 `item.honeycomb.wax_on`、
    levelEvent 3003 两版相同；
  - axe 三组铜规则对应 1.21.1 `AxeItem.evaluateNewBlockState`
    的 `WeatheringCopper.getPrevious`（AXE_SCRAPE + 3005）与
    `HoneycombItem.WAX_OFF_BY_BLOCK`（AXE_WAX_OFF + 3004），
    音效 id 两版一致；剥皮规则 25 条 vs 1.21.1 的 21 条，
    差集恰 4 条：pale_oak_log/wood、poplar_log/wood。

## 落地（1.21.1 原生精确承载 + 守卫式注入点）
- `CopperWeathering`：手持 26.4 的 NEXT（12 条 4 阶段链段）、
  PREVIOUS（逆）、WAXED（24 条同阶段涂蜡）、WAX_OFF（逆）、
  `first`（回退到 UNAFFECTED）；`getNext(BlockState)` 覆写在
  模组自有 WeatheringBody 接口上，`changeOverTime` /
  `isRandomlyTicking` / `getChanceModifier` 全走 1.21.1
  `ChangeOverTimeBlock` 与 `WeatheringCopper` 原生机制，
  因此**铜氧化随机刻**（组级三条轴之一）在本组精确复现。
- `CopperBlocks`：按 26.4 的 `Blocks.java:2387-2405/4383-4395`
  注册 3 组 × 8 = 24 个方块，id 与 26.4 blockstates 差集一致；
  风化类 `Bars/Chain/Lantern` extends
  `IronBarsBlock/ChainBlock/LanternBlock` implements
  WeatheringCopper（与 26.4 的 WeatheringCopperBarsBlock /
  WeatheringCopperChainBlock / WeatheringLanternBlock 逐行同构），
  涂蜡类直接用 1.21.1 普通类；24 个 BlockItem 在 ITEM 窗口注册。
- `HoneycombWaxMixin`（getWaxed HEAD cancellable）与
  `AxeCopperTransformMixin`（evaluateNewBlockState HEAD cancellable）
  把模组链挂进 1.21.1 原生交互；守卫未激活时原版逐字节不变，
  无 @Overwrite、无全局 Redirect。Axe 的剥皮分支补上
  pale_oak_log/wood → stripped_pale_oak_log/wood
  （PaleOakSet 已注册目标方块），播 AXE_STRIP。
- 粒子：1.21.1 的 levelEvent 3003/3004/3005 本来就是
  涂蜡/去蜡/刮除粒子，26.4 的 `TransformParticle` 数据字段
  无 1.21.1 对应类，复用原版 levelEvent 而不造新粒子类型。
- 音效全部精确：两版都有 `item.axe.scrape` /
  `item.axe.wax_off` / `item.axe.strip` /
  `item.honeycomb.wax_on` / `item.shovel.flatten` / `item.hoe.till`，
  未新增注册、未用相似音频替代。

## 显式缺口（不写假数据）
- 26.4 的 `BlockTransformer` 注册表、`RuleBasedStateProvider`、
  `TransformParticle`、`TransformType`、`DropStrategy` 1.21.1 全无；
  4 个 `block_transformer/*.json` 不注入。
  `axe.json` 的 `transform_type: copper_chest` 与
  `neighbor_update: false` 属第 2 张卡 copper_chest。
- 26.4 剥皮规则里 poplar_log/wood 两条属
  「杨木与斑驳森林」组（未落地），不写指向不存在方块的映射。
- 26.4 把 `LIGHTNING_ROD` 也变成
  WeatheringCopperCollection（新增 7 个风化/涂蜡变体），
  但 1.21.1 的 `minecraft:lightning_rod` 是原版方块，
  按「不改 1.21.1 原版对象」本轮不动；
  `copper_torch` / `copper_wall_torch` 依赖
  `ParticleTypes.COPPER_FIRE_FLAME`（1.21.1 无），同样留到后续。
- 26.4 `BlockSoundSets.COPPER/CHAIN/LANTERN` 声音集 1.21.1 无，
  属性暂借 1.21.1 `SoundType.COPPER/CHAIN/LANTERN`；
  强度/亮度/推反应按 26.4 源码逐值还原。
- 组卡第 2–4 步（copper_chest、copper_golem_statue、
  copper_golem、shelf）未落地；组级三条轴里
  「置物架链长 3 与比较器位或」「容器槽位」尚未联验。

## 验收数值
`verify_backfill.py` 新增风化集合一致性轴：
CopperWeathering 的 SETS/PREFIXES 生成 24 个 id
与 CopperIds.blockIds() 24 个声明 0 漂移。
本地实测：70 blocks / 119 guard ids / 37 declared item ids
全部 0 missing；93 精确音效事件；
412 逐字节或结构一致、311 显式降维、0 mismatches。
注入器 stats：assets 446→550、models_item_converted 26→38、
lang 117→141、loot 42→66（+24 个方块战利品表）。

---

# 铜器时代组：第 2 步 copper_chest

## 逐条核实（26.4 源码 → 1.21.1 原生等价）
- 26.4 `Blocks.java:5197-5205`：COPPER_CHEST 是
  WeatheringCopperCollection，4 个 WeatheringCopperChestBlock（未涂蜡）+ 4 个
  CopperChestBlock（涂蜡）。本轮按同一 PREFIXES 生成 8 个 id，
  加入 `CopperWeathering.SETS`，因此第 1 步已落地的
  NEXT/PREVIOUS/WAXED/WAX_OFF 与「铜氧化随机刻」自动覆盖铜箱，
  斧刮/去蜡、蜜脾涂蜡的两个守卫式 mixin 无需改动即可作用于铜箱。
- 26.4 `CopperChestBlock.java` 全文逐条移植：
  - `getHingeSound` 三分支（WEATHERED / OXIDIZED / default），
    6 个音效 id 取自 `SoundEvents.java:294-299`，精确注册进音效硬门禁，
    经 `ChestHingeSoundMixin` 在 `ChestBlockEntity.playSound` HEAD 替换；
    1.21.1 该方法的坐标/音量/音调计算（97-111 行）逐行复现。
  - `chestCanConnectTo`：`state.is(COPPER_CHESTS) && hasProperty(TYPE)`，
    `tags/block/copper_chests.json` 逐字注入。
  - `getStateForPlacement` → `getLeastOxidizedChestOfConnectedBlocks`：
    取相连方向对侧、涂蜡不一致先各自去蜡、取 weatherState 序号较轻者、
    按属性复制；`unwaxBlock` 用 1.21.1 `HoneycombItem.WAX_OFF_BY_BLOCK`。
  - `updateShape`：26.4 是 8 参，1.21.1 是 6 参 LevelAccessor，
    降级后同样在「邻态可连接、结果态非单箱、连接方向匹配」时
    用邻态方块按属性复制结果态。
  - `shouldChangedStateKeepBlockEntity`：1.21.1 无此方法，留痕。
- **双箱合并的关键机制**：1.21.1
  `DoubleBlockCombiner.combineWithNeigbour` 第 42 行要求
  `blockState2.is(blockState.getBlock())`，不同风化阶段的铜箱是不同
  Block 实例；26.4 正是靠上面「相邻铜箱统一成同一方块」规则让它成立。
  这条不是可有可无的修饰，是双箱容器能打开的前提。
- 方块实体：26.4 把 8 个铜箱加进 `BlockEntityTypes.CHEST` 的允许方块；
  1.21.1 不改原版对象，改为注册 `minecraft:copper_chest` 类型
  （构造 `ChestBlockEntity`，DFU choice 用已有的 "chest"），
  绑定全部 8 个铜箱。`ChestBlock.newBlockEntity` 在 1.21.1 硬编码
  `BlockEntityType.CHEST`，故覆写并用同包 helper
  `BackfillBlockEntityBuilders.createChestEntity` 造正确类型的实体，
  否则 `getTicker` 的 lid 动画不会匹配。
- `WeatheringCopperChestBlock.randomTick` 的「非空容器禁止氧化」
  闸：26.4 用 `getEntitiesWithContainerOpen().isEmpty()`，1.21.1 无该方法，
  用 `@Accessor` 暴露私有 `openersCounter` 后取 `getOpenerCount() == 0`，
  语义等价且同样不修改原版类。

## 数据/资源层
- 8 个铜箱 blockstates / items 定义 / 战利品表 / 8 个翻译键由
  `CopperIds.blockIds()` 自动选中注入；铜箱无物品贴图，
  4 个未涂蜡态的 `models/item/` 逐字注入；4 个涂蜡态无独立模型文件，
  其 26.4 `items/<id>.json` 是 `minecraft:special` 且带
  `base: minecraft:item/<未涂蜡同阶段 id>`，注入器按
  `{"parent": base}` 精确降级（1.21.1 无 special 模型系统，
  但 base 本身就是合法的 1.21.1 父模型），不写假模型、不静默丢弃。
- 5 个配方（copper_chest + 4 个 waxed_*_from_honeycomb）与 5 个
  配方书解锁进度经 `convert_recipe` / `convert_advancement` 降维写入。
- 2 个 `copper_chests` 标签逐字注入。
- `verify_backfill.py` 的风化集合轴自动扩到 32 id，0 漂移。

## 显式缺口（不写假数据）
- 26.4 `CopperChestBlock.getFromCopperBlock`（铜块 → 铜箱状态，
  供铜傀儡生成时用）与 `COPPER_TO_COPPER_CHEST_MAPPING` 依赖
  `WeatheringCopperCollection.zipApply`，属第 3 步 copper_golem，
  本轮不做。
- 26.4 `shouldChangedStateKeepBlockEntity`、
  `transform_type: copper_chest` 与 `neighbor_update: false`
  在 1.21.1 无对应字段；后者属 block_transformer 数据通道，
  照旧不注入死数据。
- 铜箱的开/关音效三分支已精确落地，但 26.4 的
  `block.copper_chest.open/close` 音频文件由 CI 的完整 asset index 提供；
  本地无声通道时按既有 `ASSET GAP` 显式留空，不替代。
- 组卡第 3–4 步（copper_golem_statue、copper_golem、shelf）未落地；
  组级三条轴里「置物架链长 3 与比较器位或」尚未联验，
  「容器槽位」轴本轮只完成铜箱注册与双箱机制，未跑游戏内快照。

## 验收数值
本地实测：78 blocks / 127 guard ids / 37 declared item ids 全部 0 missing；
风化集合 32 generated / 32 declared，0 漂移；99 个精确音效事件；
425 逐字节或结构一致、334 显式降维、0 mismatches。
注入器 stats：assets 550→566、lang 141→149、loot 66→74、
tags 13→15、converted_data 95→105。

---

# 铜器时代组：第 3 步 copper_golem_statue

## 逐条核实（26.4 源码 → 1.21.1 原生等价）
- 26.4 `Blocks.java:5208-5219`：COPPER_GOLEM_STATUE 是
  WeatheringCopperCollection，4 个 WeatheringCopperGolemStatueBlock（未涂蜡）
  + 4 个 CopperGolemStatueBlock（涂蜡）。按同一 PREFIXES 生成 8 个 id
  加入 `CopperWeathering.SETS`（现 5 组 40 id），第 1 步的
  NEXT/PREVIOUS/WAXED/WAX_OFF 与氧化随机刻、第 1 步的蜜脾/斧守卫式
  mixin 自动覆盖雕像；`verify_backfill.py` 风化集合轴 40/40、0 漂移。
- 26.4 `CopperGolemStatueBlock.java`（197 行）逐条移植：
  FACING / POSE / WATERLOGGED 三属性、默认态（北/站立/非含水）、
  放置态（水平朝向反向 + 水源判定）、rotate/mirror、形状、
  姿态切换（斧标签跳过，否则播 `entity.copper_golem_become_statue`、
  切下一姿态、发 BLOCK_CHANGE）、isPathfindable、
  比较器 `POSE.ordinal()+1`、onRemove 更新邻位比较器、
  getFluidState / updateShape 的水排程。
  - `Block.column(10.0, 0.0, 14.0)` →
    `Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0)`，代数等价。
  - 1.21.1 无 `BlockStateProperties.COPPER_GOLEM_POSE`，用
    `EnumProperty.create("copper_golem_pose", Pose.class)` 自建同 id、
    同 4 姿态（standing/sitting/running/star）与同序列化名；
    `getNextPose` 按 `ByIdMap.continuous(..., ZERO)` 的越界回零语义实现。
  - 1.21.1 `useItemOn` 返回 `ItemInteractionResult`：斧 →
    `PASS_TO_DEFAULT_BLOCK_INTERACTION`（让 `AxeItem.useOn` 生效）、
    其余 → `SUCCESS`（阻断后续物品交互），与 26.4 的 PASS/SUCCESS
    分支语义一致，已核对 `ServerPlayerGameMode.useItemOn:333-360`。
  - **蜜脾让渡**：26.4 `WeatheringCopperGolemStatueBlock.useItemOn`
    对蜜脾返回 PASS，否则姿态切换会吞掉第 1 步已落地的
    `HoneycombWaxMixin` 涂蜡链；本轮在风化子类里显式让渡蜜脾。
  - 1.21.1 无 `shouldChangedStateKeepBlockEntity` /
    `affectNeighborsAfterRemoval` / `getAnalogOutputSignal(...,Direction)` /
    8 参 updateShape，均按 creaking_heart 卡同一范式降级并留痕。
  - `getCloneItemStack` 的 26.4 `entity.getItem(...)` 会写入
    `minecraft:block_state` 组件（1.21.1 无），本轮只携带自定义名。
- 方块实体：26.4 `BlockEntityTypes` 新增 COPPER_GOLEM_STATUE 类型，
  允许方块是整组展开。1.21.1 注册 `minecraft:copper_golem_statue`
  类型绑定全部 8 个方块；实体保存 CustomName 与更新包。
  26.4 的 `setComponents/collectComponents`、
  `removeStatue`（生成铜傀儡）、`getItem` 的方块状态组件属第 4 步，
  本轮不做。
- 音效精确：`entity.copper_golem_become_statue`
  （`SoundEvents.java:318`）加入 soundIds 与精确音频硬门禁，
  由 `CopperSounds.get` 取得，未用 1.21.1 相似音替代。

## 数据/资源层
- 8 个 blockstates / items 定义 / 战利品表 / 8 个翻译键自动选中注入；
  4 个 `models/block/<stage>_copper_golem_statue.json` 逐字注入。
- 8 个 `items/<id>.json` 是 `minecraft:select` + `minecraft:special`
  fallback，注入器扩展 select 分支：取其
  `fallback.base = minecraft:item/template_copper_golem_statue` 作为
  1.21.1 单一父模型（精确降级，不是近似）；模板模型显式加入选择集
  并逐字注入。该模板 1.21.1 无，若不注入会显示缺模型。
- 4 个 `waxed_copper_golem_statue_from_honeycomb` 配方 + 4 个配方书进度、
  2 个 `copper_golem_statues` 标签逐字/降维注入。

## 显式缺口（不写假数据）
- 26.4 `WeatheringCopperGolemStatueBlock.useItemOn` 的
  「斧 + 未风化 + 有雕像实体 → 移除雕像并生成铜傀儡」分支依赖
  `CopperGolem` 实体与 `EntitySpawnReason`，属第 4 步，未落地。
- 26.4 的 `shouldChangedStateKeepBlockEntity`、
  `BlockItemStateProperties` / `collectComponents` / `setComponents`、
  `BlockSoundSets.COPPER_GOLEM_STATUE`、`PushReaction.POPPED` 在
  1.21.1 无对应；属性暂借 `SoundType.COPPER` / `DESTROY`，
  强度 3.0/6.0、mapColor METAL 按 26.4 逐值还原。
- 26.4 的 `minecraft:copper_golem_statue` 特殊实体渲染模型与
  `textures/entity/copper_golem/*` 在 1.21.1 无读取通道，不注入；
  物品形态用模板模型承载，方块形态用注入的 blockstates/models。
- 组卡第 4 步的 copper_golem 已落地；shelf 本轮落地，见下节。
  「置物架链长 3 与比较器位或」已按伪代码实现，但组级三条轴的
  游戏内联验、差分快照、专用服务器对拍仍未跑。
- **实机启动崩溃（2026-12-20）**：用户首次进游戏即崩于
  `Mixin transformation of net.minecraft.class_1309 failed` →
  `InvalidAccessorException: No candidates were found matching
  spawnItemParticles(Lnet/minecraft/class_1799;I)V`。根因不是 shelf，
  是 `common` 的共享 `backfill.mixins.json` 硬编码了
  `"refmap": "backfill.refmap.json"`，而构建链从未产出同名 refmap；
  Fabric 运行时是 intermediary 名，`@Invoker("spawnItemParticles")`
  及其余按 Mojang 名写的注入目标全部失配。编译绿与静态三轴
  都查不到这一层。已拆成两端各自的 mixin 配置（均不带 refmap，
  由 Fabric Loom 在 remapJar 时写入它自己生成的 refmap 名或
  直接重映射注解目标；NeoForge 是 Mojang 名运行时，不需要），
  并加 `.github/scripts/check_mixins.py` 在上传产物前检查
  构建出的 jar 里 refmap 与目标名确实可用。

## shelf 卡（铜器时代 step 4）
- 26.4 `SideChainPart` / `SideChainPartBlock` / `SelectableSlotContainer`
  在 1.21.1 无对应，分别用原生 `StringRepresentable` 枚举、
  普通接口与嵌套类（含同样的邻居缓存与「左端…中心…右端」顺序）、
  普通接口承载；四张连接/断开转换表、链长 3、`canConnect`、
  `isBeingUpdatedByNeighbor` 逐条对齐 `SideChainPartBlock.txt`。
- 26.4 `BlockStateProperties.SIDE_CHAIN_PART` 用
  `EnumProperty.create("side_chain_part", ShelfPart.class)` 自建，
  序列化名 unconnected/right/center/left 与 26.4 一致。
- `Shapes.rotateHorizontal`（26.4）在 1.21.1 无；三个形状盒按
  `(x,z) -> (16-z, x)` 绕方块中心做 0/1/2/3 次代数四分之一旋转后
  再 `Shapes.or`，与 26.4 的 NORTH=IDENTITY / EAST=Y90 / SOUTH=Y180 /
  WEST=Y270 等价。
- `ShelfBlockEntity`：26.4 的 `ValueInput/ValueOutput`、
  `ListBackedContainer`、`ItemOwner`、隐式组件三钩子、
  `getVisualRotationYInDegrees` 在 1.21.1 无；改用 `CompoundTag` 读写、
  原生 `Container`（三格 `NonNullList`）、`ContainerHelper`，
  更新包/更新标签、标志 3 的 `sendBlockUpdated`、
  `setChanged(GameEvent)` 逐条对齐。`USE_EFFECTS.interactVibrations()`
  无承载，恒发 `ITEM_INTERACT_FINISH`，留为显式近似。
- `useItemOn` 返回 `ItemInteractionResult`；26.4 的
  `SUCCESS_SERVER.heldItemTransformedTo` 由
  `inventory.setItem(inventory.selected, ...)` 在
  `swapSingleItem` 内完成（1.21.1 手持栈就是该背包槽）。
- `neighborChanged`、`affectNeighborsAfterRemoval`→`onRemove`、
  8 参→6 参 `updateShape`、`getAnalogOutputSignal(...,Direction)`→
  无方向形参版本：26.4 的「只在 `FACING` 反方向输出」守卫在
  1.21.1 无法表达，比较器位或公式 `b0 | b1<<1 | b2<<2` 精确。
- 26.4 `BlockSoundSets.SHELF` 无 1.21.1 对应，属性暂借
  `SoundType.WOOD`；6 个 `block.shelf.*` 音效按原版 id 注册并进
  精确音频硬门禁，未用相似音替代。
- 资源：13 个 shelf 的 blockstates / models / textures / items 定义 /
  战利品表 / 翻译键、7 个 `template_shelf_*` 模板、13 配方 + 13
  配方书进度、2 个 `wooden_shelves` 标签由注入器按本卡声明的
  id 精确选取并降维。

## 验收数值（本轮本地静态）
本地实测：98 landed block ids（含 13 shelf）/ 163 guard ids /
51 declared item ids / 13 shelf ids 全部 0 missing；风化集合
40 generated / 40 declared，0 漂移；124 个精确音效事件；
584 逐字节或结构一致、454 显式降维、0 mismatches。
注入器 stats：assets 760、models_item_converted 62、lang 201、
loot 95、tags 27、converted_data 158。
**以上均为静态层**：编译由 CI 验，进游戏与专用服务器对拍仍未跑；
`check_mixins.py` 是「构建产物能否在运行时应用 mixin」门禁。

# 剩余口径与 1.21.11 批第一波（如实清点）

## 还有多少（`logic/UNIT_INDEX.md` 口径）
参考仓 `UNIT_INDEX.md` 是固定验收范围：**115 个用户可见单元**
（118 减 3 个引擎层）。按「本仓是否有该单元的落地痕迹」清点：

- 1.21.2（7）、1.21.4 苍白之园（11）、1.21.5（17）、1.21.6（9）、
  1.21.9 铜器时代（9）：**53 个，全部有落地痕迹**，其中若干是
  资产层/显式近似，不冒充行为等价。
- 1.21.11（11）、26.1（7）、26.2（11）、26.3（16）、26.4（17）：
  **62 个，本轮前仅 5 个有痕迹**（`music_disc_bounce`、
  `shelf_mushroom`、`dappled_forest`、`block_transformer`、
  `ice_caves`），其余 57 个完全未动。
- 合计：**58 个已有痕迹、57 个未开始**。本轮把 1.21.11 批的
  `spear` / `nautilus_armor`（部分）/ `netherite_horse_armor` 3 个
  单元从「未开始」推进到「物品/配方/资产层已落地」，剩 **54 个
  完全未动**，且这 3 个的行为层仍是缺口。

## 本轮落地：1.21.11 批第一波
- `MayhemIds.itemIds()` 声明 13 个 26.4 物品 id：7 矛材质
  （26.4 `Items.java:2497-2519`）、5 鹦鹉螺铠（`2622-2628`）、
  下界合金马铠（`2400`）。`MayhemItems` 在双端 ITEM 窗口注册为
  `stacksTo(1)` 的原生 `Item`；`RegistrationPlan` guard seed 同步。
- 注入器选出这些 id 的 `models/item/`、`textures/item/`、
  `items/` 定义；26.4 的 `items/<spear>.json` 是
  `minecraft:select(display_context)`，但 `models/item/<id>.json`
  已存在，按注入器既有规则逐字注入普通物品模型，不做转换。
  9 配方 + 9 配方书进度、7 个工具材料标签、`spears` 标签、
  `damage_type/spear.json`、15 个 lang 键同步注入。
- `convert_recipe` 补 `smithing_transform` 的 base/addition/template
  字符串 → 1.21.1 `Ingredient` 对象（同样降维，不改值）。
- **修一个真实全局数据 bug**：1.21.1
  `RecipeUnlockedTrigger.TriggerInstance` 的 codec 字段是 `recipe`，
  26.4 改名 `recipes`；此前 47 个配方书进度带着 26.4 字段名注入，
  在 1.21.1 会缺必需字段。`convert_advancement` 现在逐条降维，
  核对结果 `recipe: 47 / recipes: 0`，与 `EXTRACTION_LIST.md`
  的「conditions.recipes→recipe」要求一致。

## 显式缺口（不写假行为）
- 26.4 `.spear(ToolMaterial, 九个 float)` 组件、
  `BlocksAttacks` / `AttackRange` / 突刺与冲锋判定、
  `minecraft:spear_mobs` 进度触发器在 1.21.1 无承载；
  `advancement/adventure/spear_many_mobs.json` 因此**不注入**。
- 鹦鹉螺/僵尸鹦鹉螺实体、铠甲穿戴与骑乘效果、
  `tags/entity_type/can_wear_nautilus_armor.json`（引用未落地实体）、
  26.4 `nautilusArmor` / `horseArmor` 组件与 `ArmorMaterials` 注册表
  均未落地；本批只还原物品身份、合成链与外观。
- 26.4 的 `<id>_in_hand` 模型与 `models/item/spear_in_hand.json`
  按 id 前缀一并注入，但 1.21.1 无手持模型通道，属死资产（留痕，
  不冒充渲染完成）。`damage_type/spear.json` 可注册，但当前无
  行为实际造成该伤害类型。
- 本组音效事件（矛、鹦鹉螺）未进精确音频门禁，未注册、未剪裁；
  `MayhemIds` 故意不写 `soundIds()`。
- 游戏内快照差分、专用服务器对拍仍未跑。

## 验收数值（含本轮）
注入器 IDS 口径：98 个落地方块 id（含 13 shelf）；verify 的
group blockIds() 口径：86 个。163 guard ids / 51 declared item ids /
13 shelf ids 全部 0 missing；风化 40/40 零漂移；124 个精确音效事件；
584 逐字节或结构一致、454 显式降维、0 mismatches。

# 26.4 冰系批：6 单元落地（如实边界）

## 清点口径更新
上一轮剩 **54 个完全未动**的单元；本轮把
`brittle_ice`、`ice_crystal`、`packed_ice_bricks`、`snow_bricks`、
`calcite_set`、`chiseled_soulshale` 6 个推进，剩 **48 个完全未动**。
其中前 2 个是方块行为层，后 4 个是注册与资产/数据层。

## brittle_ice（行为层）
- 26.4 `BrittleIceBlock extends CrackingIceBlock`；1.21.1 无该基类，
  其四个方法（`propagateMelting` 六方向邻居、`slightlyMelt` AGE_3、
  `createBlockStateDefinition`、抽象 hook）逐条在
  `BrittleIceBlock extends IceBlock` 上原生实现：24 刻延迟、
  age 0 时 `levelEvent(2014, getId(state))`、精确 `block.brittle_ice.crack`
  音效、`BLOCK_CHANGE` game event、`melt` 用 `destroyBlock(pos,false)`、
  出生点保护 / `RULE_MOBGRIEFING` / living 实体门槛。数值零改动。
- **一个诚实边界**：26.4 `CrackingIceBlock` 自身没有 `tick()` 方法体，
  伪代码也没抽它；1.21.1 的 `BlockBehaviour.tick` 是原生调度刻承载点，
  本轮按 `slightlyMelt`→`propagateMelting` 链实现，属等价承载，不是
  "逐方法伪代码已核"的口径。
- 26.4 `PushReaction.POPPED` 在 1.21.1 枚举里不存在，借 `DESTROY`；
  `BlockSoundSets.BRITTLE_ICE` 借 `SoundType.GLASS`；两者留痕。
- `does_not_break_brittle_ice` 标签含未落地的 `minecraft:frostbite`，
  注入时显式降到 `["minecraft:stray"]`（verify 将该目录列为显式
  降维通道），不注入 unbound 引用；待 frostbite 落地补全。

## ice_crystal（行为层）
- 26.4 `AbstractCrystalClusterBlock` + `IceCrystalBlock` +
  `AmbientIceCrystalBlockSoundsPlayer` 三份伪代码逐条承载：
  WATERLOGGED / FACING 六方向、`canSurvive` 面坚固判定、6 参
  `updateShape` 降级（26.4 是 8 参 + ScheduledTickAccess）、放置态、
  旋转/镜像/流体态、`lightLevel(4)`、1/250 概率且下方属于
  `triggers_ambient_ice_crystal_sounds` 时播 `block.ice_crystal.ambient`
  （音量/音调 1.0、非强制）。
- `Shapes.rotateAll(Block.boxZ(10.0, 9.0, 16.0))` 的基准方向经
  26.4 `Shapes.java:424-449` 核实为 NORTH；1.21.1 无 `rotateAll`/`boxZ`，
  六个盒按 (16-10)/2=3、高 7 代数展开，与 1.21.1 原生
  `AmethystClusterBlock(7, 3)` 的形状公式逐值相同。
- `BlockSoundSets.ICE_CRYSTAL` 借 `SoundType.AMETHYST_CLUSTER`、
  POPPED 借 DESTROY，留痕。

## 四个建筑组（注册与资产/数据层）
- `packed_ice_bricks`（5）、`snow_bricks`（4）、`calcite_set`（12 新
  id）、`chiseled_soulshale`（1）共 24 个方块，双端 BLOCK/ITEM 窗口注册，
  全是 1.21.1 原生 `Block` / `SlabBlock` / `NativeBlocks.Stairs` /
  `WallBlock` / `RotatedPillarBlock`；mapColor、instrument、friction、
  strength、lightLevel、noOcclusion、isValidSpawn(polar_bear)、
  isRedstoneConductor(never) 逐值照 26.4 `Blocks.java` 还原。
- **SPEC 边界**：`minecraft:calcite` 本体 1.21.1 已有，不重注册、
  不覆盖它的 blockstates/模型，方解石组的 12 个新 id 以
  `ofFullCopy(1.21.1 calcite)` / `ofLegacyCopy` 起步。26.4 对 CALCITE
  本体的 sound set 改动因此未复现。
- `SoundType.CALCITE` 是 1.21.1 原生同名声音集（精确）；其余
  26.4 `BlockSoundSets.*` 借 `GLASS` / `SNOW` / `STONE`，逐条留痕。
- 注入层：blockstates / 模型 / 贴图 / items 定义（23 个降维成
  1.21.1 `models/item/` 父模型）、24 个战利品表（26.4 条件降维）、
  52 配方 + 52 配方书进度、`triggers_ambient_ice_crystal_sounds`
  标签、24 个 lang 键。配方引用的 id 全数核过，均为 1.21.1 已有或
  本批已落地，无 unbound。

## 显式缺口
- `icicle` 卡**完全未动**：26.4 `SpeleothemBlock`（22K 源码）、
  `SpeleothemThickness`、`EnvironmentAttributes.WATER_EVAPORATES`、
  `Fallable`、`ATTACHED`、`MELTS_ICICLE_ABOVE` 在 1.21.1 无承载；
  其 blockstates/模型/贴图/配方/世界生成通道也一并未注入。
- 26.4 `block_sound_set/*.json`、`villager_trade/wandering_trader/*`、
  `worldgen/feature|placed_feature` 中冰系条目、26.4 `SpeleothemBlock`
  相关的 `large_icicle_replaceable` 标签均未注入：1.21.1 不读这些
  通道，或依赖未落地逻辑，不写死数据冒充完成。
- 26.4 的 `POPPED` 推反应、精确方块声音集、冰晶环境音的空间触发
  条件之外的 26.4 环境音体系均属显式近似。
- 新增 2 个精确音效门禁事件（`block.brittle_ice.crack`、
  `block.ice_crystal.ambient`）；CI 的 fetch_assets 剪裁到它们并做
  equality 硬门禁，本地是 AUDIO GAP 允许态，未用相似音替代。
- 游戏内快照差分、专用服务器对拍仍未跑；编译绿不是完成信号。

## 验收数值（冰系批后）
注入器 IDS 口径 122 个落地方块 id（98 + 24 冰系）；verify 的
group blockIds() 口径 110 个。187 guard ids、51 declared item ids、
13 shelf ids 全部 0 missing；风化 40/40 零漂移；126 个精确音效事件；
682 逐字节或结构一致、608 显式降维、0 mismatches。
注入器 stats：assets 882、models_item_converted 85、lang 225、
loot 119、tags 29、converted_data 262。

# 26.2/26.3 建筑组：4 单元、90 方块落地

## 清点口径更新
上一轮剩 **48 个完全未动**；本轮推进
`sulfur_block_set`、`cinnabar_block_set`、`wool_stairs_slabs`、
`concrete_stairs_slabs` 4 个单元，剩 **44 个完全未动**。
本轮全部是注册与资产/数据层，无行为层声称。

## 落地内容
- `SetsIds.blockIds()` 声明 90 个 26.4 方块 id：硫方组 13、朱砂组 13、
  16 色羊毛楼梯/台阶 32、16 色混凝土楼梯/台阶 32。
  `SetsBlocks` 在双端 BLOCK/ITEM 窗口注册，全部走 1.21.1 原生
  `Block` / `SlabBlock` / `NativeBlocks.Stairs` / `WallBlock`。
- 属性逐值照 26.4 `Blocks.java`：SULFUR/CINNABAR 的
  `strength(1.5, 6.0)`、`BASEDRUM`、`requiresCorrectToolForDrops`、
  `COLOR_YELLOW` / `COLOR_RED`；`registerStair` 用 `ofFullCopy`、
  `registerSlab` 用 `ofLegacyCopy`、`registerWall` 用
  `ofLegacyCopy().forceSolidOn()`；羊毛与混凝土的 base 直接借
  1.21.1 原生 `<color>_wool` / `<color>_concrete`（SPEC 边界，
  不覆盖本体）。
- 注入层：90 个 blockstates / 模型 / 贴图 / items 定义（90 个降维成
  1.21.1 `models/item/` 父模型）、90 个战利品表、196 个配方 +
  对应配方书进度、8 个 block/item 标签、90 个 lang 键。
  配方按 `result.id` 精确选型，进度按 `rewards.recipes` 精确选型，
  不靠文件名子串。

## 显式排除（不静默注入未落地卡）
- `sulfur` 这个已落地 id 会把 `sulfur_spike*` / `potent_sulfur*` 的
  blockstates/模型/贴图按前缀一起选中；注入器显式剔除这两个未落地
  行为卡的整个资产名族，本地核对 **0 个误注入文件**。
- `recipe/sulfur_from_sulfur_spikes.json` 的 result 是已落地的
  `minecraft:sulfur`，但配料引用未落地的 `minecraft:sulfur_spike`，
  按显式黑名单排除；`recipe/potent_sulfur.json` 的 result 不在
  落地 id 集合里，自然不选。两者均本地核对未注入。
- `sulfur_spike_replaceable_blocks` 等 26.4 标签、
  `block_sound_set/*`、26.2 硫方世界生成/战利品/村民交易通道
  不注入：1.21.1 不读或依赖未落地逻辑。

## 显式近似与缺口
- 26.4 `BlockSoundSets.SULFUR` / `CINNABAR` 在 1.21.1 无同名
  SoundType，借 `SoundType.STONE`；`registerStair`/`registerSlab`
  的 `isViewBlocking(NEAR_PLANE_INTERSECTS_*)` 判定在 1.21.1 无
  对应形状，保留 1.21.1 默认，逐条留痕。
- `potent_sulfur`（方块实体 + 喷发/毒气链）、`sulfur_spike`
  （SpeleothemBlock 子类）、`sulfur_cube` 及 13 原型、
  `sulphur_caves`、`sulfur_spring` 等 26.2 行为/世界生成单元
  **完全未动**：参考仓有逐方法伪代码，但 1.21.1 无
  `GeyserParticleOptions` / `forkPositional` / `BlockEntityTicker
  .andThen` / `SpeleothemBlock` 等承载，不做假行为。
- 26.3 的 `poplar_set` / `shelf_mushroom` / `red_shrub` /
  `cushion` / `straw_bed` / `dappled_forest` 等也不在本轮范围。
- 游戏内快照差分、专用服务器对拍仍未跑；编译绿不是完成信号。

## 验收数值（建筑组批后）
注入器 IDS 口径 212 个落地方块 id（122 + 90）；verify 的
group blockIds() 口径 200 个。277 guard ids、51 declared item ids、
13 shelf ids 全部 0 missing；风化 40/40 零漂移；126 个精确音效事件；
1009 逐字节或结构一致、1186 显式降维、0 mismatches。
注入器 stats：assets 1297、models_item_converted 175、lang 315、
loot 209、tags 37、converted_data 654。

# 26.4 洞穴堆积体体系：2 单元落地（行为层硬骨头）

## 清点口径更新
上一轮剩 **44 个完全未动**；本轮推进 `icicle` 与 `sulfur_spike`
两个行为卡，剩 **42 个完全未动**。这是第一轮真正落地 26.4
`SpeleothemBlock` 体系的改动，不是注册/资产层攒量。

## 逐方法行为落地
- 参考仓 `SpeleothemBlock.txt`（40+ 方法）与 `SpeleothemThickness.txt`
  全文伪代码、26.4 `SpeleothemBlock.java` 源码逐条承载到 1.21.1
  原生 `Block` + `Fallable` + `SimpleWaterloggedBlock`：状态属性
  TIP_DIRECTION / THICKNESS（自建同名同序列化值枚举）/ WATERLOGGED、
  六个 column 形状（与 1.21.1 `PointedDripstoneBlock` 的 box 逐值相同）、
  canSurvive / updateShape / getStateForPlacement / 粗细计算 /
  三叉戟击碎 / tick 生成下落钟乳石 / onBrokenAfterFall /
  getFallDamageSource / getShape / 随机刻生长链（含 findTip、
  findBlockVertical、canTipGrow、grow、growStalagmiteBelow、合并尖）、
  滴水粒子、摔落伤害。概率 0.011377778、生长长 7、石笋搜索 10、
  伤害 1.0/40、+2.5F/2.0F 均为 26.4 精确值。
- `IcicleBlock`：ATTACHED、生长长 4、只向下生长、不合并尖、
  落地事件 1055、滴水概率 0.02 且粒子为 FALLING_DUST+SNOW、
  canGrow 追加不熔化/是钟乳石、randomTick 熔化链（太亮 >4、
  下方 1~2 格 magma 标签、WATER_EVAPORATES）、起点判定。
- `SulfurSpikeBlock`：生长长 2、落地事件 1052，其余继承基类。
- 双端 BLOCK/ITEM 窗口注册，属性逐值照 26.4 `Blocks.java`；
  `icicle` 的 blockToGrowOn 借 1.21.1 原生 packed_ice，
  `sulfur_spike` 的借上批落地的 sulfur。

## 1.21.1 承载与显式近似（逐条留痕）
- `PointedDripstoneBlock` 是 1.21.1 中同构的原生祖先，所有钩子
  （onProjectileHit、tick、randomTick、getMaxHorizontalOffset、
  getOffset、FallingBlockEntity.fall/setHurtsEntities）都是真实原生
  承载，不是自造机制。
- 26.4 的 8 参 updateShape(ScheduledTickAccess) → 1.21.1 的 6 参
  updateShape(LevelAccessor)（同一 getBlockTicks）；
  fallOnDamage(...double) → fallOn(...float)；
  Projectile.mayBreak(ServerLevel, BlockPos) → mayBreak(Level)；
  getPossibleValues() 的 List → Collection（用 List.copyOf）。
- `EnvironmentAttributes.WATER_EVAPORATES` → 1.21.1
  `Level.dimensionType().ultraWarm()`。
- 落地事件 1055/1052 在 1.21.1 客户端无映射：改用注册的两个精确
  26.4 音效事件 `block.icicle.land` / `block.sulfur_spike.land`
  直接 playSound（音效门禁 +2 事件），不是相似音替代。
- `PushReaction.POPPED` → `DESTROY`；`BlockSoundSets.ICICLE` /
  `SULFUR_SPIKE` → `SoundType.POINTED_DRIPSTONE`；ICICLE 未设
  offsetType 故保留 1.21.1 默认 NONE（SULFUR_SPIKE 显式 XZ）。

## 资产/数据层
- 解禁上轮被前缀重叠排除的 sulfur_spike 资产名族，注入
  icicle/sulfur_spike 的 blockstates、模型、贴图、items 定义、
  2 个战利品表、2 个 lang 键；`potent_sulfur` 仍显式排除
  （本地核对 0 个误注入文件）。
- 解禁 `recipe/sulfur_from_sulfur_spikes` 与其配方书进度（配料
  sulfur_spike 已落地）；注入 4 个 verbatim 标签：
  speleothems、melts_icicle_above、large_icicle_replaceable、
  sulfur_spike_replaceable_blocks，值全为 1.21.1 已有或本批落地 id。

## 显式缺口
- `potent_sulfur`（5 状态方块实体 + 喷发/毒气链）、sulfur_cube
  13 原型、硫黄洞穴/硫泉等 26.2 行为与世界生成单元**完全未动**：
  1.21.1 无 GeyserParticleOptions / forkPositional /
  BlockEntityTicker.andThen 等承载。
- `LargeSpeleothemFeature` / `SpeleothemClusterFeature` /
  `SpeleothemFeature` / `SpeleothemUtils` 未落地：icicle_cluster /
  large_icicle / sulfur_spike* 的 worldgen feature 与 placed_feature、
  villager_trade、block_sound_set 一并未注入；
  `large_icicle_replaceable` 标签虽注入但暂无消费逻辑。
- 游戏内快照差分、专用服务器对拍仍未跑；编译绿不是完成信号。

## 验收数值（本批后）
注入器 IDS 口径 214 个落地方块 id（212 + 2）；verify 的
group blockIds() 口径 202 个。279 guard ids、51 declared item ids、
13 shelf ids 全部 0 missing；风化 40/40 零漂移；128 个精确音效事件；
1050 逐字节或结构一致、1196 显式降维、0 mismatches。
注入器 stats：assets 1340、models_item_converted 175、lang 317、
loot 211、tags 41、converted_data 656。

# 横切补齐：创造物品栏接入 + 原版 bug 修复批次

## 口径说明
上轮剩 **42 个完全未动**；本轮**不推新单元**，先补两个一直漏掉的横切
维度：已落地物品的创造模式物品栏接入，以及 26.4 相对 1.21.1 修掉的
原版 bug 回移植。单元数仍为 42 个未动，下一轮继续推单元。

## 创造物品栏接入（此前完全未做）
- `CreativeTabPlacements.java` 由钉住的 26.4 `CreativeModeTabs.java`
  逐行生成：**275 条插入指令**，覆盖 **259 个已落地物品 id**。
  每条指令是「把某个落地物品插到某个锚点之后」，按 26.4 tab 序列顺序
  回放；锚点要么是 1.21.1 原版物品，要么是同一 tab 中前一条指令刚插入
  的物品，因此能复现 26.4 的相对顺序，而不是一律追加到末尾。
- 26.4 的批量调用全部展开后再取交集：`registerColoredItems(...)`（16 色）、
  `Items.HARNESS.forEach`（16 色挽具）、`WeatheringCopperCollection.forEach`
  （4 氧化级 + 4 涂蜡）、`copperBlockFamilies`（11 族 × 2 组）、
  `Items.<X>.waxed().forEach`；`Items.DRY_SHORT_GRASS` / `DRY_TALL_GRASS`
  的 Java 字段名与物品 id 不同，按 `Items.java` 的
  `BlockItemIds.SHORT_DRY_GRASS` / `TALL_DRY_GRASS` 还原成
  `short_dry_grass` / `tall_dry_grass`；`op_blocks` 的
  `TestBlock.setModeOnStack(new ItemStack(Items.TEST_BLOCK), mode)` 视为
  `test_block` 的位置。
- 1.21.1 原生承载：Fabric `ItemGroupEvents.modifyEntriesEvent` +
  `FabricItemGroupEntries.addAfter(ItemLike, ItemLike...)`；NeoForge
  `BuildCreativeModeTabContentsEvent.insertAfter(ItemStack, ItemStack,
  TabVisibility)`。无锚点时分别用 `accept`。两端入口都用
  `BuiltInRegistries.ITEM` 取物品，没有自建 tab、没有覆盖原版 tab 内容。
- 显式豁免：`chiseled_soulshale` 在 26.4 创造栏中根本不列出（战利品获得），
  `NO_CREATIVE_TAB` 收录；`pale_oak_wall_sign` /
  `pale_oak_wall_hanging_sign` / 3 个 `potted_*` 是 1.21.1 无物品形态的
  技术方块，按 `PaleGardenIds.itemIds()` 口径排除在 259 之外，不算漏项。
- verify 新增第 3 轴：placements 的 id 集合必须 ⊆ `landedItemIds()`，
  `landedItemIds() - placed - NO_CREATIVE_TAB` 必须为 0，两端加载器入口
  必须引用 `CreativeTabPlacements`。本地实测 275 placements / 259 landed
  items / 1 explicit no-tab ids / 0 unplaced。

## 原版 bug 修复批次（26.4 修复 29 条，逐条判定）
用户点到的「例如修复物品模型接缝」正属这一类，先给结论：

### 「物品模型接缝」正面结论：按口径剔除，不假装修
- MC-73186（1.8 起「物品模型与复杂方块模型面间缝隙」）在 25w44a 初修；
  MC-303702（25w44a 后仍有像素级缝隙）在 26.4 Snapshot 1 修完，同批
  还有 MC-307065（builtin/generated 物品模型侧面优化）。
- 根因是 texture zooming（为掩盖图集渗色而微缩每个面），26.4 的修复
  落在新物品模型定义体系（`assets/minecraft/items/` +
  `client/resources/model/cuboid/`）与 renderpearl 渲染后端；1.21.1 的
  模型烘焙是 `client/renderer/block/model/FaceBakery` + `models/item/`
  父模型，没有对应承载点，且 SPEC 明确把 render backend 列为剔除的引擎层。
- 因此本批**不移植**这两条，也不引入第三方「Model Gap Fix」式替代；
  注入层把 26.4 `items/*.json` 降维成 1.21.1 `models/item/*.json` 是
  资产形状适配，不是这个 bug 的修复，不混为一谈。

### 本批落地 2 条（1.21.1 有原生承载、逐条留痕）
- MC-123848「物品展示框从天花板移除时掉落在其依附方块上方而非下方」：
  `ItemFrameCeilingDropMixin`。26.4 `ItemFrame.dropItem` 新增
  `yItemOffset = getDirection()==DOWN ? -0.25F : 0.0F` 并传给两次
  `spawnAtLocation`；1.21.1 有 `Entity.spawnAtLocation(ItemStack, float)`
  原生重载，用 `@ModifyVariable` 在 HEAD 改 yOffset 参数，仅对 DOWN 方向
  展示框生效，等价于 26.4 的三参调用，不替换任何 1.21.1 层。
- MC-311773「红/棕蘑菇不能像基岩版一样在任何亮度放置」：
  `MushroomLightRequirementMixin`。1.21.1 `MushroomBlock.canSurvive` 有
  `getRawBrightness(pos,0) < 13` 限制；26.4 改为 `canSupportCenter(level, pos)`
  且无亮度检查（亮度要求只留在扩散路径 `canSpreadTo` +
  `OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT` 标签豁免）。HEAD 注入去掉亮度
  检查、用 `Block.canSupportCenter(level, pos.below(), UP)`，并保留
  1.21.1 的 `MUSHROOM_GROW_BLOCK` 短路作原生等价豁免。差异：1.21.1 的
  扩散也走 `canSurvive`，改后亮处也能扩散，与 26.4 分离出的
  `canSpreadTo` 不完全一致，明确记为近似。

### 其余 27 条分类（不是静默丢掉）
- 引擎层 / 渲染后端剔除（SPEC 条款）：MC-303702、MC-307065、
  MC-310051（bits.fsh 伪影）、MC-310767（Vulkan 深度附件）、
  MC-311265（世界边界渲染）、MC-310131（可放置实体瞬时错位）、
  MC-311788（传送物品框视觉）、MC-311195（盔甲架旋转一帧）。
- 1.21.1 有承载、列入后续 bugfix 待办（本批未做，不冒充已修）：
  MC-8959 / MC-44560 / MC-50749 / MC-135211 / MC-135212（自动跳跃一组）、
  MC-276879（/data 浮点转 long 截断）、MC-296053 / MC-299060（物品展示框
  Facing NBT / 命令方向不同步）、MC-311473（创造模式滚轮幽灵物品）、
  MC-311727（站立空气判定用未更新位置）、MC-311786（/test run 范围）、
  MC-311818（旁观者进末地重生黑曜石平台）、MC-311966（快捷键提示文案）、
  MC-262252（繁茂/滴水石洞生成定义）、MC-278651（SRV 握手主机名）。
- 依赖 26.4 才有的对象或未落地单元：MC-311726（含水铜格栅）、
  MC-311859（染色狼铠裂纹）、MC-311582（沙漠神殿地图像素）、
  MC-311836（矿车音效失真）。
- datafix / 世界版本升级：26.4 的 29 条里没有落在 1.21.1 之上的版本
  升级项；SPEC 的 datafix 剔除条款在本批无适用条目。

## 显式近似与缺口
- 创造栏顺序按 26.4 序列的「落地项 + 原版项」相对顺序回放；26.4 中
  未落地的卡（如 poplar、frostbite、potent_sulfur）只是位置占位，不插入。
  同一物品出现在多个 tab（sulfur / cinnabar 在 building 与 natural，
  ice_ball 等）照 26.4 全部保留。
- 蘑菇修复的扩散差异见上。
- 游戏内快照差分、专用服务器对拍、创造栏实际打开截图仍未跑；
  编译绿不是完成信号。

## 验收数值（本批后）
注入器数值未变（214 落地方块 id / assets 1340 / models_item_converted 175 /
lang 317 / loot 211 / tags 41 / converted_data 656）。verify 新增
「Creative-tab coverage: 275 placements, 259 landed items, 1 explicit
no-tab ids, 0 unplaced」；原有 279 guard ids、128 精确音效事件、
1050 逐字节一致 + 1196 显式降维、0 mismatches 不变。

# 口径更正 + 26.4 全量 bugfix 移植批次

## 口径更正（重要）
上一批「横切补齐」里把 MC-303702 / MC-307065 等按 SPEC 的「引擎层剔除」
条款判为不移植，并据此没有修物品模型接缝。**该判定已被当前命令推翻**：
所有 26.4 原版修复的 bug 都要移植，允许以 26.4 的 B 整体替换 1.21.1 的
A，只有「整体替换会引发巨大不兼容」或「1.21.1 无该对象/不受该 bug 影响」
才单列说明并给源码证据。逐条结果见 `docs/bugfix_status.md`（29 条全覆盖，
0 条缺失）。上一批中相对应的「不移植」「剔除」表述以本批为准。

## 本批实际改动
- 8 个 bugfix mixin 接进两端配置（含上批 2 个）：
  `ItemFrameCeilingDropMixin`、`MushroomLightRequirementMixin`、
  `FaceBakeryUvShrinkFixMixin`（client）、
  `WaterloggedFluidFallingFixMixin`、`ItemFrameFacingSyncMixin`、
  `HangingEntityTrackingFixMixin`、`PassengerAutoJumpMixin`、
  `ArmorStandPlacementRotationMixin`。
- 用户点名的**物品模型接缝**已修：1.21.1 `FaceBakery.bakeQuad` 的
  `uvShrinkRatio()` 收缩 UV 是缝隙根因，26.4 `FaceBakery` 无此收缩；
  `@Redirect` 返回 0.0F，与 26.4 的 `sprite().getU(transformedU)` 等价。
  26.4 的新模型体系（`items/` 定义、UVPair、QuadCollection）没有整体换
  进来，因为那会替换整个烘焙/渲染链（巨大不兼容）。
- 精确 A→B 同方法替换：MC-311726 `getSource(true)`→`getSource(false)`、
  MC-311788 `trackingPosition()` 返回依附方块角点、MC-123848 −0.25F。
- 资源层覆盖：MC-310051 的 bits.fsh 修复算术（26.4 的 `floor` 语义写进
  1.21.1 的 `#version 150` 结构）、MC-311582 的 26.4 贴图原文件、
  MC-311966 的 lang 键覆盖。
- 注入器新增 `bugfix_overrides` 统计；verify 新增 2 个轴：29 个 bug 编号
  全覆盖 + 8 个 mixin 两端接线。

## 本批数值
注入器 stats：assets 1340、models_item_converted 175、lang 318、
loot 211、tags 41、converted_data 656、**bugfix_overrides 2**（shader 与
贴图两个文件覆盖；lang 为第 3 个覆盖点，计入 lang 318）。
verify：279 guard ids、128 精确音效事件、275 placements / 259 landed
items / 0 unplaced、**29 bug ids / 0 missing / 33 statuses**、
**8 bugfix mixins 两端齐**、1051 逐字节一致 + 1196 显式降维 +
1 mod-only extras（1.21.1 路径的 bits.fsh 补丁）+ 0 mismatches。

## 未闭合
13 条按「不兼容边界 / 无需移植」单列，逐条证据在 `bugfix_status.md`；
其中自动跳跃组只把能精确对应的 `!isPassenger()` 条件落到 1.21.1 原生
承载，其余修复分散在 26.4 重写的物理/输入/网络协议里，整体替换属巨大
不兼容。游戏内复现、差分快照、创造栏截图、专用服务器对拍仍未跑。

## poplar_set 建筑子集（12 方块，等价承载 + 显式近似与缺口）
按 `poplar_set` 卡与钉住的 26.4 `Blocks.java` 逐值落地 12 个建筑方块到
1.21.1 原生承载：`PoplarIds` / `PoplarWood` / `PoplarBlocks`，双端注册经
`ContentSets` 入口，guard seed、创造栏 placements、注入器 IDS、verify
ID_FILES 同步接线。

**逐值对应**：planks `COLOR_LIGHT_GRAY`/BASS/2.0,3.0/WOOD/ignitedByLava；
log 顶 `COLOR_LIGHT_GRAY` 侧 `PODZOL`；stripped_log 双 `COLOR_LIGHT_GRAY`；
wood `PODZOL`；stripped_wood 加 `POPPED`；stairs 走 `registerLegacyStair`
(`ofLegacyCopy`)、slab 走 `registerSlab`；fence 2.0,3.0；button 30 刻；
trapdoor 3.0 + `isValidSpawn=false`。1.21.1 拼写差异（`noCollission`、
`PushReaction.DESTROY` 代 `POPPED`、`SoundType.WOOD` 代
`BlockSoundSets.WOOD`）属同构承载，非近似。

**显式近似**：
- 自建 `BlockSetType("poplar")` / `WoodType("poplar")` 代 26.4
  `BlockSetType.DEFAULT_WOOD` / `WoodType.POPLAR`：按钮/活板门/门声集取
  1.21.1 默认，不做假注册；26.4 的 sign atlas 条目因 sign 卡未落地不存在。
- 自建 `BlockSetType` / `WoodType` 的声集与 atlas 差异如上；除此之外
  创造栏顺序已**逐值核对**：26.4 client jar 的
  `CreativeModeTabs.lambda$bootstrap$1` 字节码里 `Items.*` 取用序列
  （117–129 号）为 POPLAR_LOG / WOOD / STRIPPED_LOG / STRIPPED_WOOD /
  PLANKS / STAIRS / SLAB / FENCE / FENCE_GATE / DOOR / TRAPDOOR /
  PRESSURE_PLATE / BUTTON，紧跟 `PALE_OAK_BUTTON`。12 条 placements
  按此顺序复现，只跳过未落地的 `poplar_door`，并由 verify 的
  pinned-source fidelity 轴对钉住 jar 自动比对，不再是"未经核对的链式落位"。

**缺口（未落地，不冒充）**：`poplar_sapling` / `potted_poplar_sapling` 依赖
未落地的 `poplar_trees` TreeGrower；三色 poplar 叶依赖 26.4
`AmbientLeavesBlockSoundPlayer` 与新粒子类型；sign/hanging_sign 依赖 sign
物品与 atlas；这 12 个方块的 26.4 配方/配方书进度未注入（配方选型仍按
`SetsIds` 精确匹配，硬塞会引入未落地配料）。`poplar_shelf` 已由铜器时代
shelf 卡覆盖，不在本批内。期望快照里的「合成」一项因此未闭合；
游戏内快照差分、专用服务器对拍照旧未跑，编译绿不是完成信号。

## shelf_mushroom（行为卡，逐方法伪代码重写 + 26.4 源码逐值核对）
按 `ShelfMushroomBlock.txt` 全部 12 个方法块落到 1.21.1 原生承载：
`HorizontalDirectionalBlock` + `BonemealableBlock`，`AGE`(0..1)、FACING
默认北 / 0；canonical 支撑面 `isFaceSturdy`；放置时遍历
`getNearestLookingDirections()` 只取水平方向、FACING 设反向且首条可存活者；
`updateShape` 在支撑方向被更新且不再可存活时返回空气；骨粉目标判定
`AGE<1`、成功恒真、`setBlock(pos, state.setValue(AGE, AGE+1), 2)`；
`isPathfindable` 恒假；rotate/mirror 走原生。
26.4 `Blocks.java:2675` 的 `TERRACOTTA_YELLOW`、不遮挡、POPPED 逐值
落地（POPPED→DESTROY 为同构承载）；0.75F 弹跳恢复与 0.5F 摔落距离缩减
是引擎侧属性，未落地，见下方边界说明。
精确音效 `minecraft:block.shelf_mushroom.bounce`（26.3-snapshot-1 加入，
5 个 bounce ogg）已进 `sound_gate` 硬门禁，不用相似音替代。

**源码核对更正（撤销早先两处"近似"自研）**：本地 `_audit/java/.../
ShelfMushroomBlock.java` 与钉住 client.jar 字节码一直在手上，早先写成
"形状属近似／本地无源码可核"是错的。核对结果：
- 26.4 `Block.column(w, h, y1, y2)` 字节码 = `box(8-w/2, y1, 8-h/2,
  8+w/2, y2, 8+h/2)`，是**沿 Y 的立柱**，不是沿 Z 的盒；1.21.1
  `Block.box` 有完全相同的 `/16.0` 缩放。现按该式逐字重实现，
  连同 `.move(0,(8-2i)/16, -(1.5i-4.5)/16)` / `-(i-6)/16`、
  `Shapes.or(...).optimize()` 与两个龄级全部精确对应。
- `Shapes.rotateHorizontal` 用 `BLOCK_ROT_Y_90/180/270`；其
  `ROT_90_Y_NEG` 是 `P321` 且 X 反号，即 `(x,z)→(1-z,x)`（早先实现
  用成了反向的 270°，EAST/SOUTH/WEST 全部错位）。现按 90/180/270
  逐次作用于两个盒，因 `.move()` 后盒全落在 1/16 网格上，逐盒旋转再
  or 与 26.4 `DiscreteVoxelShape.rotate` 体素等价。verify 的 pinned-source
  fidelity 轴守住这些字面常量。
- 26.4 `bounceOn` **只播音效**，不做速度修改；回弹与摔落距离缩减由
  `BlockBehaviour.Properties.bounceRestitution(0.75F)` /
  `fallDistanceReduction(0.5F)` 经引擎侧
  `Entity.restituteMovementAfterCollisions`（含 `getEntityBounciness`、
  `getEffectiveGravity`、`getAirDrag`、`SUPPRESSES_BOUNCE`、
  `GameEvent.BOUNCE`）消费。早先在 `fallOn` 里乘 0.5 摔落距离、把落地
  前 Y 速度取反乘 0.75 设回，是**擅自加的不存在行为**，已删除；现只在
  1.21.1 原生 `fallOn` 钩子上做 `!(ItemEntity) && !(PrimedTnt)` 时播精确
  音效，与 `bounceOn` 逐值对应。

**仍属降级/缺口（不冒充等价）**：26.4 `BlockSoundSets.SHELF_MUSHROOM`
借 `SoundType.WOOD`；`BonemealableBlock.Type` 用 1.21.1 的
`NEIGHBOR_SPREADER`；26.4 的 4 参 `isValidBonemealTarget`、8 参
`updateShape` 降到 1.21.1 的 3 参/6 参；实体反弹与 50% 摔落减免是
**纯引擎物理链**，1.21.1 无承载，按边界单列而不伪造。卡里
「支撑面不坚固 → 方块变空气并掉落」的掉落物由 1.21.1 原生破坏链承担，
未做 26.4 专属掉落量核对；`rabbit_stew_from_shelf_mushroom` 配方与流浪
商人交易未注入（会引入未落地数据链）；期望快照的「实体弹起」因此未
闭合，游戏内快照差分、专用服务器对拍照旧未跑。编译绿不等于验收完成。

## red_shrub（单方块，等价承载）
按 26.4 `Blocks.java:924` 与 `_spec/src/.../Blocks.txt [108]` 逐值落地到
1.21.1 原生 `BushBlock`：`CRIMSON_NYLIUM` 地图色、`replaceable`、
`noCollission`、`instabreak`、`ignitedByLava`、`POPPED→DESTROY`。
`mayPlaceOn` 直接用 1.21.1 BushBlock 的原生标签判定，不另造规则；
codec 样板同已有的 `CactusFlower`。

**显式近似**：26.4 `BlockSoundSets.RED_SHRUB` 借 `SoundType.GRASS`。
**未闭合**：26.4 的红灌木战利品表/配方/标签与斑驳森林地物未注入（依赖
未落地的 `dappled_forest`），卡里「配方/战利品」「世界生成时放置」两项
期望快照因此未闭合；游戏内快照差分、专用服务器对拍照旧未跑。

## 中间层：第一块（pack.mcmeta 协商规则，尚未安装到加载链）
按「所有包加载之前插一脚、强制转到中间层」的口径，先落唯一硬关口的
确定性规则：`.github/scripts/pack_midlayer.py` 把 26.4 的
`min_format/max_format: [major, minor]` 翻成 1.21.1 `pack_format` 整数，
并把区间转写为 `supported_formats`；已是 1.21.1 形状的包原样放行，
畸形值抛错而不是猜。`verify_backfill.py` 第 6 轴用 fixture 验收
（104.0→104、legacy 不变、畸形拒绝）。

**明确未做，不冒充完成**：`PackRepository.reload()` 之前的 mixin、自定义
`PackResources`（`getResource`/`listResources`/`getNamespaces` 的按需翻译）、
`post_effect/*.json` → `shaders/post/*.json` 翻译层、与玩家包/Iris 的栈
顺序实测，全部未做；minor 版本号在 1.21.1 单整数通道不可表示，属已知
降维。Via 映射数据生成与一起装实测同样未跑。

## 行为一致底线：bugfix 契约与两处错误修复的撤销
`docs/bugfix_behavior_contract.json` 把每条已移植修复**双向钉死**：26.4
侧是钉住 client.jar 的类/方法反汇编指纹（required / forbidden / at_least /
class_only_forbids / jar 资源公式），1.21.1 侧是本仓库 mixin 与注入器里的
必需字面量与禁用替身。`verify_backfill.py` 第 5c 轴在 CI 上对 jar 逐条
反汇编比对；阴性测试（把 mixin 换回旧替身）确实被拦下。契约文件是「行为
一致」的可执行口径，注释自称等价不算数。

源码核对揪出并撤销的两处**真正行为不一致**（不是留痕了事）：
- `MC-311195` 旧 mixin 用 `setOldPosAndRot()`，26.4 实际是
  `ArmorStand.recreateFromPacket → snapToYRot(getYRot())`，后者只把
  `yBodyRot/yBodyRotO/yHeadRot/yHeadRotO` 四字段设为当前 yRot。两者作用
  字段完全不同，已按四字段同步重写；注入时机差异（1.21.1 NBT 读取 vs
  26.4 客户端 spawn 包）单列为边界。
- `MC-311773` 旧 mixin 只改放置规则，1.21.1 扩散仍走 `canSurvive`，导致
  亮处也能扩散；26.4 已把 `<13` 亮度与 override tag 搬进 `canSpreadTo`。
  现以 `randomTick` HEAD 的取反门补齐，扩散行为与 26.4 一致。

契约当前覆盖 8 条 mixin 修复 + 3 条资源层修复；`MC-303702` 的 26.4 侧
是「整个 FaceBakery 无 `uvShrinkRatio`」（26.4 换过模型管道，已无
`bakeQuad` 方法），`MC-310051` 是把 26.4 `#version 330` shader 的逐值
算术搬到 1.21.1 `#version 150` post 链结构。306 条索引里其余 273 条
`待判定` 仍未逐条收口，未经源码核对的一律不算行为一致。

## name_tag_recipe（精确数据层，无行为近似）
26.4 `data/minecraft/recipe/name_tag.json`（`crafting_shaped`，
`category=equipment`，pattern `[" X","# "]`，`#`=paper，
`X`=`#minecraft:metal_nuggets`，result `{id: minecraft:name_tag}`）
与 `advancement/recipes/tools/name_tag.json`（4 条件 + rewards.recipes）
用既有 `convert_recipe` / `convert_advancement` 降成 1.21.1 原生形状：
result `{item}`，key 的 tag 字符串转 `{tag:...}`、`minecraft:paper`
转 `{item:...}`，`has_the_recipe` 的 `conditions.recipes` 转 `recipe`。
1.21.1 无 `metal_nuggets` item tag，逐字注入 26.4 的
`tags/item/metal_nuggets.json`（三值 `copper_nugget`/`iron_nugget`/
`gold_nugget` 全部可解析，前者由已落地的 copper_nugget 单元注册）。
verify 第 5d 轴用同一 converter 从钉住 jar 算出期望文本，与 CI 注入产物
逐字节比对；本地阴/阳测试都跑过（改错 key 形状即 FAIL）。工作台合成与
配方书解锁走 1.21.1 原生加载器，不需自研行为层。

## 清点口径更新（本轮）
上一口径剩 **40 个完全未动**；本轮推进 `name_tag_recipe`，剩 **39 个**。
按 `_spec/groups/分组索引.json` 的 10 组，剩余块为：
- 长矛与亡灵坐骑（8）：`nautilus`、`zombie_nautilus`、`parched`、
  `camel_husk`、`zombie_horse_spawn`、`zombie_horseman`、
  `breath_of_the_nautilus`、`spear_loot_tables`
- 幼年与音效变体（6）：`golden_dandelion`、`baby_mob_models`、
  `rabbit_model`、`baby_equipment_render`、`note_block_trumpet`、
  `animal_sound_variants`（`name_tag_recipe` 本轮已做）
- 硫黄与洞穴（7）：`potent_sulfur`、`sulfur_cube`、`sulfur_cube_bucket`、
  `sulphur_caves`、`sulfur_spring`、`sulfur_cube_spawn_egg`、`speleothem`
- 杨木与斑驳森林（9）：`poplar_trees`、`cushion`、`straw_bed`、
  `abandoned_camp`、`explorer_maps`、`posteffect`、`compute_command`、
  `environment_attributes`、`poplar_leaf_particles`
- 冰封雪原（9）：`frostbite`、`ice_ball`、`freezing`、`freezing_potions`、
  `cold_sulfur_cube`、`jukebox_playlist`、`music_disc_flurry`、
  `advancement_uh_oh`、`data_format_26_4`

前五组（收纳与基础数据 7、苍白群系 11、植被与地表 17、恶魂与坐骑 9、
铜器时代 9 = 53）全部有落地痕迹，但多为资产/显式近似，不等于行为等价。
`compute_command` 需 26.4 的 `ContextIntProviderArgument` /
`ValidationWrapper` / `ContextKeySet` / `LootContextSources` 装饰者整套，
1.21.1 无承载，不能按"自研等价"糊过去；`straw_bed` 需
`EnvironmentAttributes.STRAW_BED_RULE` / `Stats.SLEEP_IN_STRAW_BED` /
`AbstractBedBlock`，同属硬骨头。

## music_disc_flurry（精确，无行为近似）
按 `music_disc_tears` 的同构模式逐值落地：26.4 `Items.java:2564-2566`
是 `stacksTo(1) / Rarity.UNCOMMON / jukeboxPlayable(JukeboxSongs.FLURRY)`，
1.21.1 有 `Registries.JUKEBOX_SONG` 与 `Item.Properties.jukeboxPlayable`，
故为原生精确承载。注入 `data/minecraft/jukebox_song/flurry.json` 逐字
（comparator_output 7、length_in_seconds 154.0、
sound_event `minecraft:music_disc.flurry`、描述键
`jukebox_song.minecraft.flurry`），以及 `models/item/music_disc_flurry.json`
（parent `template_music_disc`）与贴图逐字；`items/` 定义因 1.21.1 不读
该通道、且原生模型已存在而不写。`music_disc.flurry` 进精确音效硬门禁，
不打相似音替代。播放/停止/比较器输出/时长全由 1.21.1 原生唱片机链消费。

verify 第 5e 轴对钉住 jar 校验三个注入文件逐字节相等、jukebox_song 四
字段精确值、`FrostItems.java` 的必需字面量，并确认 26.4 `Items.class`
字节码含 `MUSIC_DISC_FLURRY` / `FLURRY` / `jukeboxPlayable`；本地模拟注入
的阴/阳测试都跑过（改坏模型即 FAIL）。创造栏按 26.4
`CreativeModeTabs.lambda$bootstrap$18` 的 `TEARS → LAVA_CHICKEN → BOUNCE
→ FLURRY` 序列，跳过两张未落地唱片后把 flurry 接在 `music_disc_tears` 后。

**本轮判定为不能落地的两块（不写死数据）**：
- `advancement_uh_oh`：进度 JSON 的实体条件用 26.4 `EntitySubPredicates`
  的 `minecraft:entity_type` / `minecraft:flags` 子谓词格式，1.21.1 的
  `entity_properties` 是扁平字段；且依赖未落地的 `sulfur_cube` 实体与
  `#minecraft:sulfur_cube_archetype/explosive` 标签。注入只会是死数据。
- `spear_loot_tables`：8 个箱子战利品表含 26.4 新格式条目/函数与未落地
  id，`spear_many_mobs` 进度又用 26.4-only 触发器；按"行为一致"底线不
  用显式降维冒充落地。

**一次真实 CI 失败与更正**：`2153540` 的 verify 步骤挂了，原因是新 5e
轴把"逐字节相等"用错了对象——`inject_assets.write()` 会给不以 `\n` 结尾
的文本补一个尾换行，而 26.4 的 `jukebox_song/flurry.json` 与
`models/item/music_disc_flurry.json` 恰好都没有尾换行。门禁要求 jar 原文
字节相等，于是把符合注入器规格的产物判成错。已改成：png 走严格字节，
文本按注入器规定形态（原文 + 尾换行）比对，语义仍是"不许偏离 26.4 一个
字节的内容"。本地模拟按真实 `write()` 语义重跑阴/阳测试通过。同时给
workflow 的 verify 步骤加 `tee verify.log`，失败注解与 error-detail 现在
能读到 verify 输出，不必靠猜。

**清点口径更新**：上一口径剩 39 个完全未动；本轮推进
`music_disc_flurry`，剩 **38 个**。

## golden_dandelion（行为层 + 数据层，源码逐值核对）
**卡片「幼年生物靠近该花→成长计时被阻止；远离后恢复」是宽泛转述，
26.4 源码不是 proximity，而是右键使用切换年龄锁定。以钉住 client.jar
的 `AgeableMob.class` 字节码为准**（逐方法反汇编核过）：
- `defineSynchedData`：`AGE_LOCKED`（BOOLEAN）默认 false；
  `add/readAdditionalSaveData` 读写 NBT `"AgeLocked"`。
- `canUseGoldenDandelion(stack, isBaby, particleTimer, mob)`：`item ==
  GOLDEN_DANDELION && isBaby && timer == 0 &&
  !mob.is(EntityTypeTags.CANNOT_BE_AGE_LOCKED)`。
- `mobInteract` 命中后 `setAgeLockedData()`：`setAgeLocked(!isAgeLocked())`、
  `setAge(getBabyStartAge())`、`ageLockParticleTimer = 40`；消耗 1 个物品；
  按切换后的锁定态播 `GOLDEN_DANDELION_USE` / `UNUSE`，解锁时
  `setPersistenceRequired()`，静音实体不播，均 `SoundSource.PLAYERS`。
- `canAgeUp() = isBaby() && !isAgeLocked()`；`aiStep` 对活体且
  `getAge() != 0` 走 `canAgeUp() ? i++ : i--`，再 `setAge(i)`，并每刻
  `makeAgeLockedParticle`（40 刻节奏，`PAUSE_MOB_GROWTH` /
  `RESET_MOB_GROWTH`，sprite `minecraft:glint`）。

**1.21.1 承载（不换任何原版层）**：`GoldenDandelionAgeLockMixin` 在
`AgeableMob` 的 `defineSynchedData` / `mobInteract` / `aiStep` /
`add/readAdditionalSaveData` 原生钩子上注入；`@Unique` 计时器字段代替
26.4 的 `ageLockParticleTimer`，`AgeLockData` 持有 accessor、黑名单
TagKey、`canUse`、`setAgeLockedData`、`makeParticle`。1.21.1 的 aiStep
本就对 `i<0` 做 `++i`，TAIL 注入对锁定幼体 `setAge(getAge()-2)` 得净
`i-1`，与 26.4 `!canAgeUp()` 分支逐值一致；粒子计时链按 26.4 语义承载。

**数据/资产（精确）**：`Blocks.java:1034` 的
`FlowerBlock(MobEffects.SATURATION, 0.35F, ...)`（mapColor PLANT、
instabreak、offsetType XZ）与 `FlowerPotBlock` 由 `JuvenileBlocks` 在
双端注册；声音集借 `SoundType.GRASS`、`POPPED` 借 `DESTROY` 与其余组
同口径。`recipe/golden_dandelion.json`、
`recipe/yellow_dye_from_golden_dandelion.json` 及两条配方书进度走既有
converter；`tags/entity_type/cannot_be_age_locked.json`（zombie_horse /
skeleton_horse / villager，全是 1.21.1 实体）逐字；两个粒子定义逐字；
`item.golden_dandelion.use/unuse` 进精确音效门禁（132 事件）；创造栏按
`CreativeModeTabs.lambda$bootstrap$24` 在 `beetroot` 后插入。

**显式缺口（不写死数据/不冒充等价）**：
- `suspicious_stew_from_golden_dandelion` 的 result 带
  `minecraft:suspicious_stew_effects` 组件，1.21.1 配方 result 不支持
  components；注入会产出无饱和效果的汤（可观察行为不同），故整条配方
  与其配方书进度都不注入。
- `villager_trade/wandering_trader/emerald_golden_dandelion.json`：1.21.1
  无 VILLAGER_TRADE 注册表（与 saddle_recipe 同口径）。
- `Tadpole` 在 26.4 覆盖 `getBabyStartAge()`，本实现用 AgeableMob 默认
  `-24000`；`BeehiveBlockEntity$Occupant.updateBeeAge`、`Llama.handleEating`
  等 26.4 其它 isAgeLocked 消费点未逐条复刻。
- 粒子位置：26.4 `makeAgeLockedParticle` 用 `Entity.getRandomY(0.2)` 与
  `Level.sendParticles`；1.21.1 只有 `getRandomY()` 无参版与
  `ServerLevel.sendParticles`（`323537e` 的 CI 编译错查出的真实 API 差异），
  故粒子发射点采用原生等价承载，随机 Y 的 0.2 偏移无可表达承载，属
  **粒子位置近似**，非年龄锁定行为差异。
- `small_flowers` 标签 26.4 增列了 golden_dandelion，1.21.1 原生标签
  未整体覆盖（避免 unbound 引用），此差异单列。

**验收**：verify 第 5f 轴把 26.4 `AgeableMob` 九个方法的字节码指纹与
1.21.1 mixin/helper 的必需字面量双向钉死，阴性测试（把 `-2` 改成
`-1`）确实 FAIL；`check_mixins.py` 仍验产物 refmap。**运行时行为未经
游戏内实测**，编译绿与静态契约不等于行为验收。

**清点口径更新（本轮）**：上一口径剩 38 个完全未动；本轮推进
`golden_dandelion`，剩 **37 个**。

## note_block_trumpet（A→B 承载 + 精确音效，源码逐值核对）
**卡片「音符盒上方放对应铜块」是宽泛转述**：26.4 `NoteBlock.setInstrument`
先查 `pos.above().instrument().worksAboveNoteBlock()`（仅 MOB_HEAD/CUSTOM
为真，走头颅自定义音效分支），否则取 `pos.below().instrument()`；
铜块是 BASE_BLOCK（`worksAboveNoteBlock=false`），故**铜块在音符盒下方**
时 INSTRUMENT 才被设为 TRUMPET*。以钉住 client.jar 字节码为准。

**26.4 侧证据**：`NoteBlockInstrument.<clinit>` 新增四个 BASE_BLOCK 枚举
（TRUMPET / TRUMPET_EXPOSED / TRUMPET_OXIDIZED / TRUMPET_WEATHERED，
序列化名 trumpet*，音效 Holder `SoundEvents.NOTE_BLOCK_TRUMPET*`）；
`SoundEvents.class` 精确 id `block.note_block.trumpet*` 四个；
`Blocks.java:5085-5101` 的 COPPER_BLOCK 集合按 UNAFFECTED/EXPOSED/
WEATHERED/OXIDIZED 映射四个音色，CUT_COPPER / CHISELED_COPPER /
CUT_COPPER_STAIRS / CUT_COPPER_SLAB 经 `Properties.ofFullCopy` 继承，
其余铜方块（门、活板门、格栅、灯泡、铜箱、雕像、栅栏、锁链、灯笼、
避雷针）用全新 Properties 保持默认 HARP。连同每组的涂蜡版，
**精确家族 5×4×2 = 40 个方块 id**，逐一核过：1.21.1 全部存在，
26.4 jar 的 blockstates 也全部存在。
`NoteBlock.triggerEvent` 的可观察语义：isTunable 时
`note = state.getValue(NOTE)`、`pitch = getPitchFromNote(note)`
（字节码 `(float)Math.pow(2.0, (note-12)/12.0)`）、
`addParticle(ParticleTypes.NOTE, x+0.5, y+1.2, z+0.5, note/24.0, 0,0)`，
再以 `SoundSource.RECORDS`、音量 3.0F、该 pitch 播放 instrument 的音效。

**1.21.1 承载**：`NoteBlockInstrument` 枚举无 TRUMPET、
`BlockBehaviour.BlockStateBase.instrument` 是 final，无法逐值承载；
`NoteBlockTrumpetMixin` 在原版 `triggerEvent` HEAD 判定下方方块 id 是否
属于那 40 个，是则按上述 26.4 语义播 `TrumpetInstruments` 注册的四个
精确 SoundEvent，否则完全走原版。`TrumpetInstruments` 的 40 id 集合与
四状态→音色映射直接照 26.4 的 switch 生成；四个音效进精确音效硬门禁
（136 事件），无相似音替代。`tags/block/copper.json` 与
`tags/item/copper.json`（26.4 的 8 值铜块标签，全为 1.21.1 原生 id）
逐字注入作数据层保真。

**显式差异（不冒充等价）**：1.21.1 音符盒 BlockState 的 INSTRUMENT 属性
仍是 HARP（无法表达 trumpet），调试屏/数据包读取该属性与 26.4 不同；
26.4 用 `playSeededSound(..., random.nextLong())`，1.21.1 侧用
`playSound`，seed 只影响同帧并发随机，不改变音源/音量/音高/粒子。
`useWithoutItem` 调音、`neighborChanged` 红石响应、`NOTE` 属性与粒子
均保留 1.21.1 原生链（TRUMPET 是 BASE_BLOCK，isTunable=true，与 26.4 一致）。

**验收**：verify 第 5g 轴双向钉死 26.4 侧（枚举字节码、四个精确
SoundEvents id、triggerEvent 常量、pitch 公式）与 1.21.1 侧（40 id 集合、
mixin 的 `pos.below()`、`NoteBlock.NOTE`、3.0F、粒子常量、音源）。
本轮还清了一个**门禁自身漏洞**：字面量检查原先读整份源码，注释里写了
`3.0F` 就能让"改成 2.0F"的阴性测试漏过；现统一用 `code_only()` 去掉
Java 注释后再比，阴性测试确实 FAIL，阳性 OK。

**清点口径更新（本轮）**：上一口径剩 37 个完全未动；本轮推进
`note_block_trumpet`，剩 **36 个**。

## animal_sound_variants（分发层 + 精确音效，源码逐值核对）
26.4 给 cat / chicken / cow / pig / wolf 各一套数据驱动
`*_sound_variant` 注册表：`finalizeSpawn` 调
`pickRandomSoundVariant(registryAccess, level.getRandom())` → 存进 synced
`Holder`；`getSoundSet()` 按 `isBaby()` 取 adult/baby 音效集（cow 的变体
无年龄分组）；`getAmbientSound` / `getHurtSound` / `getDeathSound` /
`playStepSound` 读该集的 Optional slot。wolf 侧已由 `wolf_sound_variants`
卡落地，本卡只补其余四类。钉住 jar 的四类 `finalizeSpawn` /
`getSoundSet` / `getAmbientSound` 字节码逐条核过：Cat 还有
`isTame && isInLove → purr`、`isTame && random.nextInt(4)==0 → purreow`、
否则 ambient 的分支。

**精确数据表**：`AnimalSoundVariantTable.java` 由 26.4 的 16 个
`data/minecraft/*_sound_variant/*.json` 逐值生成，188 行
(kind, variant, age, slot) → 音效 id，共 115 个 id；其中 29 个 classic
adult id 是 1.21.1 原生音效，86 个是 26.4 新增（43 个已由 wolf 卡的
`VegetationIds` 注册，另 43 个由本卡 `AnimalSoundVariantIds` 进精确音效
硬门禁，现 179 事件）。`AnimalSoundVariantSounds` 注册这 43 个
SoundEvent，其余从 `BuiltInRegistries.SOUND_EVENT` 读，不打相似音替代。

**1.21.1 承载**：与已落地的 wolf 卡同款 UUID-stable 均匀选取（26.4 是
`Registry.getRandom` 每只实体生成时抽一次，随机流不同，明确记为近似），
`AnimalSoundVariantMixin` 以 `@Mixin({Cat,Chicken,Cow,Pig})` 在四个原生
可覆写方法上做 guarded HEAD 注入；Cat 的 purr/purreow 分支按 26.4 字节码
复刻。1.21.1 无 `*_SOUND_VARIANT` 注册表、Holder 网络序列化器与
`"sound_variant"` NBT 键，故不建注册表、不改原版实体数据定义。

**显式缺口（不写死数据/不冒充等价）**：16 个 `*_sound_variant` JSON
**不注入**（1.21.1 无注册表读取，复制只会是死数据；与 saddle_recipe 的
villager_trade 同口径），仅作 Java 表的生成源与验收基准；表中
`beg_for_food` / `hiss` / `eat` / `growl` / `pant` / `whine` 等 slot 由 26.4
的 `playEatingSound` 等新增方法消费，1.21.1 无对应钩子，本轮未接线；
`stray_ambient` 同理。运行时行为未经游戏内实测。

**验收**：verify 第 5h 轴把 16 个 26.4 数据文件与 Java 表逐值对拍、
核 26.4-only id 集合与四类字节码证据，并对 mixin/helper 的必需字面量
用 `code_only()` 剥离注释后检查；阴性测试（`nextInt(4)`→`nextInt(3)`）
确实 FAIL。

**清点口径更新（本轮）**：上一口径剩 36 个完全未动（期间
`note_block_trumpet` 已另路落地）；本轮推进 `animal_sound_variants`，
剩 **35 个**。

**本轮一次真实的 CI 门禁冲突与修复**：`39610bd` 的 Inject 步骤失败，
原因是放大到 179 个事件后，剪枝保留的 26.4 `sounds.json` 里有 6 个 ogg
引用在 26.4 官方 asset index 中**根本不存在**：
`entity.baby_cat.ambient.ogg`、`entity.cat.beg_for_food.ogg`、
`entity.cat.eat.ogg`、`entity.cat.hiss.ogg`、`entity.cat.purr.ogg`、
`entity.chicken.step.ogg`。这是 Mojang 自己的悬空引用（音效重排遗留），
不是我们漏下载：`fetch_assets.py` 已把完整通道 sha1 校验并下载。
`sound_gate.VANILLA_DANGLING_OGG` 显式列出这 6 个名字，注入端只把它们
排除出"ogg 必须存在"的检查，**不引入任何替代音频、不改 sounds.json
一个字节**；同时要求这 6 个名字确实出现在保留事件的引用里，verify 再
断言白名单 ⊆ `referenced_ogg`（防止白名单凭空放行）。1.21.1 原版资源层
本来就带 classic cat / chicken 音效，这些事件在 26.4 自身即无独立音频。
另给 workflow 的 Inject 步骤加 `tee inject.log`，失败注解与 error-detail
现在能读到注入端输出。`d41c374` 的 Verify 又暴露同一白名单在 verify 的
ogg 集合轴上没同步（报 "sound ogg set != referenced set, missing 6"），
已让两个门禁共用 `VANILLA_DANGLING_OGG` 的排除口径，不会再互相打架。
`e34e157` 的 Build 又查出一处真实 1.21.1 API 差异：26.4 的 Cat 在
`net.minecraft.world.entity.animal.feline.Cat`，1.21.1 是
`net.minecraft.world.entity.animal.Cat`；已按 1.21.1 包路径改正。
`fbfa8d1` 的 Build 还报 `@Mixin` 多类时 `playStepSound` 无法确定
descriptor：已把脚步声钩子拆到 `@Mixin(Mob.class)` 单独承载（1.21.1 在 Mob
声明该方法），其余三个音效钩子留在四类 mixin 上，行为语义不变。

## music_disc_bounce（精确，与 flurry 同构）
26.4 `Items.java:2549-2551` 是 `stacksTo(1) / Rarity.UNCOMMON /
jukeboxPlayable(JukeboxSongs.BOUNCE)`，`data/minecraft/jukebox_song/bounce.json`
逐字注入（comparator_output 8、length_in_seconds 234.0、
sound_event `minecraft:music_disc.bounce`、描述键
`jukebox_song.minecraft.bounce`），模型与贴图逐字；
`music_disc.bounce` 进精确音效硬门禁。`FrostItems` 改为按 id 选
FLURRY / BOUNCE 两个原生 `JUKEBOX_SONG` 键，播放链仍全由 1.21.1 原生
唱片机消费。创造栏按 `lambda$bootstrap$18` 的
`TEARS → LAVA_CHICKEN → BOUNCE → FLURRY`（跳过未落地 LAVA_CHICKEN）把
bounce 接在 tears 后、flurry 接在 bounce 后。verify 第 5e2 轴对钉住 jar
校验三文件字节、jukebox_song 四字段、FrostItems 字面量与 26.4
`Items.class` 字节码证据。

**清点口径更新**：上一口径剩 35 个完全未动；本轮推进
`music_disc_bounce`，剩 **34 个**。

## poplar_leaf_particles（粒子/方块层精确，环境音为显式缺口）
26.4 `Blocks.java:735-764` 的三色杨树叶：`UntintedParticleLeavesBlock(0.01F,
ParticleTypes.<color>_POPLAR_LEAVES, Optional.of(AmbientLeavesBlockSoundPlayer.of(
SoundEvents.POPLAR_LEAVES_AMBIENT, BlockTags.REQUIRED_FOR_POPLAR_LEAF_AMBIENCE)), p)`，
属性 `leavesProperties(BlockSoundSets.POPLAR_LEAVES).mapColor(...)`。钉住字节码
逐值核过 `FallingParticlesLeavesBlock.makeFallingLeavesParticles`（below 方块
`!isFaceFull(..., Direction.UP)` 判定与 `random.nextFloat() >= 0.01F` 早退）、
`UntintedParticleLeavesBlock.spawnFallingLeavesParticle` →
`ParticleUtils.spawnParticleBelow`，以及 `FallingLeavesParticle$PoplarProvider`
的六常量（0.07F / 10.0F / swirl=true / flowAway=false / 2.0F / 0.021F，与
已落地的 PaleOakProvider 完全相同）。

**1.21.1 承载**：`PoplarLeavesBlock extends LeavesBlock` 覆写 `animateTick`
复刻上述发射链（1.21.1 原生 `Block.isFaceFull`、`ParticleUtils.spawnParticleBelow`），
三个 `SimpleParticleType` 由 `PoplarParticles` 注册，客户端复用
`FallingLeavesParticleClient.Provider`（Fabric / NeoForge 各注册 3 个）。
三色方块按 26.4 mapColor 与原生 `SoundType.GRASS` 承载，注入器把
3 个粒子定义（各 4 sprite，共 12 张贴图）、blockstates / models / items /
textures / 战利品表按既有 IDS 与 PARTICLE_IDS 通道逐字或按既有 converter
降维注入；创造栏按 `lambda$bootstrap$7` 接在 `pale_oak_leaves` 后，
guard seed 与 landedItemIds 同步。

**显式缺口（不冒充等价）**：26.4 的 `AmbientLeavesBlockSoundPlayer`、
`block_sound_set/poplar_leaves.json`、
`tags/block/required_for_poplar_leaf_ambience.json` 与
`SoundEvents.POPLAR_LEAVES_AMBIENT` 在 1.21.1 无注册表/播放器承载，
环境音不落地，相关 JSON 不注入（避免死数据）；方块声音用原生
`SoundType.GRASS` 近似，与其余组同口径。运行时粒子发射未经游戏内实测。

**验收**：verify 第 5i 轴钉住 26.4 三个粒子定义与 12 张 sprite、
PoplarProvider 常量字节码、两条发射链字节码、`Blocks` 常量池，以及
1.21.1 侧 `PoplarLeavesBlock` 必需字面量、3 个 `0.01F` 构造、Ids 与双端
客户端 provider 接线。

**清点口径更新**：上一口径剩 34 个完全未动；本轮推进
`poplar_leaf_particles`，剩 **33 个**。

## breath_of_the_nautilus（精确状态效果，无行为近似）
26.4 `MobEffects.<clinit>` 在偏移 1100 注册
`BREATH_OF_THE_NAUTILUS = register(MobEffectIds.BREATH_OF_THE_NAUTILUS,
new MobEffect(MobEffectCategory.BENEFICIAL, 65518))`：纯效果，无自定义
效果类、无每刻回调、无属性修饰。1.21.1 有 `BuiltInRegistries.MOB_EFFECT`、
`MobEffectCategory` 与 `(category, color)` 构造（1.21.1 为 protected，
用不覆写行为的 `Native` 子类暴露，与 `NativeBlocks` 同口径），故
`MayhemEffects` 是原生精确承载；图标 `textures/mob_effect/breath_of_the_nautilus.png` 逐字注入，
`effect.minecraft.breath_of_the_nautilus` 进 additive lang，guard seed 同步，
Fabric 走 `Mayhem.register()`、NeoForge 走 `Registries.MOB_EFFECT` 注册窗口。

**显式缺口**：26.4 的鹦鹉螺实体（nautilus / zombie_nautilus）与其给予效果
的路径未落地，所以本卡只保证"获得该效果 → HUD 图标/时长/类别/颜色正确"，
不保证由实体自然施加；相关药水/标签数据若 26.4 有，1.21.1 无对应消费点，
不注入死数据。verify 第 5j 轴核 26.4 `<clinit>` 字节码指纹、图标字节、
1.21.1 注册字面量与双端接线。

**清点口径更新**：上一口径剩 33 个完全未动；本轮推进
`breath_of_the_nautilus`，剩 **32 个**。

`f658ca0` 的 Build 查出一处真实 1.21.1 API 差异：`MobEffect` 的
`(category, color)` 构造是 protected，不能直接 new；已按项目既有
`NativeBlocks` 模式补一个纯 public 子类，不改变效果行为。

## 本轮五卡批量：精确数据/身份层，行为缺口逐条列明

按用户要求一次推进 5 块，**32 → 27 个**完全未动的内容块。五块共用一条
verify 第 5k 综合契约轴，把 26.4 源文件、注入产物与 1.21.1 侧字面量
一起钉住；本地门禁与 CI 的注入/verify/build/mixin 检查都跑过。

### spear_loot_tables（精确数据层，真生效）
26.4 把 spear 条目加进 6 个 1.21.1 也有原版结构的宝箱战利品表：
`bastion_treasure`、`buried_treasure`、`end_city_treasure`、
`underwater_ruin_big`/`small`、`village/village_weaponsmith`。逐一核过表内
全部 `name`，只有原版 id 与已落地的 spear / nautilus_armor /
copper_horse_armor / copper 工具盔甲 id，故注入降维后的 26.4 原表不会让
1.21.1 的战利品加载器丢弃整表，且 1.21.1 原生结构直接消费这些路径。
`convert_loot` 为此补了 NumberProvider 形式的 `rolls`/`bonus_rolls` 支持
（原实现只收数字，第一次本地注入即 `TypeError`，已修）。

**显式缺口**：`abandoned_camp_common_chest` / `abandoned_camp_secret_chest`
引用未落地的 26.4 地图物品（`abandoned_camp_map`、
`buried_ancient_city_map` 等），注入会让 1.21.1 丢表，**故意不注入**；
verify 第 5k 轴断言这两个文件不存在于产物中。

### sulfur_cube_spawn_egg（物品身份层）
26.4 `Items.SULFUR_CUBE_SPAWN_EGG` 是 `SpawnEggItem(EntityTypes.SULFUR_CUBE)`。
1.21.1 无该实体类型与 spawn-egg 组件，故 `ExtrasItems` 以原生 `Item` 承载
id，`models/item/`、`textures/item/` 与 `items/` 定义按既有通道逐字/降维，
lang 自动、guard seed 与创造栏按 `lambda$bootstrap$31` 的
`SNIFFER → SULFUR_CUBE → COPPER_GOLEM` 顺序插入。**行为缺口**：不能生成
硫方怪实体；刷怪蛋只是可持有/可合成显示的物品，非等价。

### zombie_horse_spawn（精确实体战利品表 + 标签）
26.4 `loot_table/entities/zombie_horse.json` 用 `convert_loot` 降维注入，
1.21.1 的 `EntityType.ZOMBIE_HORSE` 本来就按该键读战利品表，注入即生效；
`tags/item/zombie_horse_food.json`（单值 `red_mushroom`）逐字注入，但
1.21.1 无僵尸马喂食消费者，明确记为死标签。**行为缺口**：26.4 的
`MobSpawnSettingsModifier` 注册表与自然生成规则在 1.21.1 无承载，
僵尸马仍不自然生成，也无可带骑手的生成。

### advancement_uh_oh（进度降维，可加载不可自然达成）
26.4 `advancement/husbandry/uh_oh.json` 经 `convert_advancement` 降维，
两条 `advancements.husbandry.uh_oh.*` lang 键进 additive lang。**显式缺口**：
两个 criterion 用 26.4 的 entity sub-predicate 形状
（`minecraft:entity_type: minecraft:sulfur_cube`）与 26.4 触发器，
1.21.1 无 `sulfur_cube` 实体；进度能在 1.21.1 加载，但不会自然达成，
不伪造等价触发链。

### cushion（16 色物品身份层 + 完整合成链）
26.4 `Items.CUSHION` 是 `ColorCollection` 生成的 16 个 `<dye>_cushion`，
`CushionItem` 用 `stacksTo(16)` + `CUSHION_COLOR` 组件 + `cookingFuel`。
1.21.1 无该组件，故 `ExtrasItems` 以 `stacksTo(16)` 的原生 `Item` 承载 16
个 id；`ExtrasIds` 显式列出 17 个字面量供注入器选择通道。精确落地：
16 个 `models/item/` + 16 张 `textures/item/` 逐字；
32 个配方（16 个 `<color>_wool_slab` 合成 + 16 个染色）与 32 个配方书进度
经 `convert_recipe` / `convert_advancement` 降维，输入 `<color>_wool_slab`
已由 `wool_stairs_slabs` 卡落地，所以工作台与配方书链在 1.21.1 原生加载器
上真生效；创造栏按 `lambda$bootstrap$5` 的 `BED → CUSHION(16) → CANDLE`
顺序链式插入 `colored_blocks`。

**显式缺口**：16 张 `textures/entity/cushion/*.png` 由 26.4 `CushionModel`
消费，1.21.1 无该模型/实体，故不注入死贴图；`CUSHION_COLOR` 组件、
`entity.minecraft.cushion` 与坐垫放置/起身/破坏行为均不落地。

**验收**：verify 第 5k 轴钉住 6 个战利品表的条目名序列与 26.4-only id
必须已落地、2 个危险表必须缺席、zombie_horse 表/标签、uh_oh 降维与 lang、
32 组配方/进度逐字节、17 项资产字节、`ExtrasIds`/`ExtrasItems`/双端注册/
创造栏/注入器通道字面量。另把 `ExtrasIds.java` 加进 `ID_FILES`，让既有
landed-item coherence 自动覆盖这 17 个 id（现 71 声明 id、319 guard id）。

**清点口径更新**：上一口径剩 32 个完全未动；本轮推进
`spear_loot_tables`、`sulfur_cube_spawn_egg`、`zombie_horse_spawn`、
`advancement_uh_oh`、`cushion`，剩 **27 个**。

## 承载核查先行：本轮七卡行为批（27 → 20）

用户质疑"怎么可能没有承载！你不会搜吗？"——这个质疑成立，此前的
"1.21.1 无承载"表述**过于笼统**：把"没有 26.4 同名类/注册表"写成了
"无法落地"，而 26.4 逻辑抽取 txt 的 `落地注意` 本身就要求"1.21.1
现有层降维 / 带守卫注入点挂到 1.21.1 原生对象，不改原版对象"。本轮先做了
实际检索再写代码，检索证据与结论如下：

- 本地 `_src1211_files.json`（1.21.1 源码 jar 全量 20611 路径）与
  `_spec/src1211/` 精读源码：`Entity.java`、`MobEffect.java`、
  `PotionBrewing.java`、`Registry.java`、`TreeGrower` 等类都在。
- `mappings.mcio.dev/1.21.1` 的方法清单：`Entity.getTicksFrozen() /
  setTicksFrozen(int)`（细雪冻结体系）、
  `ThrowableItemProjectile` 三构造 + `getDefaultItem/setItem/getItem`、
  `SnowballItem.use(Level,Player,InteractionHand)`、
  `JukeboxBlockEntity.tick(Level,BlockPos,BlockState,JukeboxBlockEntity) /
  getSongPlayer / setTheItem / getComparatorOutput / loadAdditional /
  saveAdditional`、`TreeGrower(String, Optional<ResourceKey<ConfiguredFeature>>,...)`、
  `Block.createBlockStateDefinition`，全部存在。
- 1.21.1 `PotionBrewing.java` 精读：`public static addVanillaMixes(Builder)`
  与 `Builder.addMix(Holder<Potion>, Item, Holder<Potion>)` 是公开的原生扩展点；
  `Registry.registerForHolder` 与 `Potion(String, MobEffectInstance...)` 同理。
- 26.4 侧 `_audit/java/` 423 个反编译源码类、`_audit/txt/` 控制流、
  钉住 `client.jar` 字节码三者交叉核对。
- 1.21.1 客户端贴图清单比对：81 张 26.4 `*_baby.png` 的成年贴图在 1.21.1
  存在，说明对应 renderer 在 1.21.1 有承载，`getTextureLocation` 可挂守卫注入。

结论口径修正：**"26.4 新增了注册表/组件/类，1.21.1 没有同名物"不等于
"没有承载"**；1.21.1 的同构类、公开扩展点、方块实体刻、渲染钩子都能承载，
本轮七卡全部按此落地。仍无承载的部分逐条写在各卡末尾，不再笼统一句带过。

### 1. freezing（效果行为层，精确）
26.4 `FreezingMobEffect`：`applyEffectTick` = `freezeForTicks(1); return true`，
`shouldApplyEffectTickThisTick` 恒真，构造 `(HARMFUL, 10415854,
ParticleTypes.FREEZING)`。1.21.1 承载：`MobEffect.applyEffectTick /
shouldApplyEffectTickThisTick` + `Entity.getTicksFrozen/setTicksFrozen`
（细雪冻结机制）+ 原生 `PARTICLE_TYPE` 注册表与粒子定义通道。
`FreezingMobEffect` 每刻 `setTicksFrozen(getTicksFrozen()+1)`，
`FrostParticles` 注册 26.4 `freezing` 粒子（6 sprite），图标逐字注入，
`effect.minecraft.freezing` 等 lang 与 guard seed 同步。
**差异**：1.21.1 `MobEffect` 无 `(category,color,ParticleOptions)` 三参构造、
无 `withSoundOnAdded`；音效 `event.mob_effect.freezing` 已注册到精确音效门禁，
但"获得效果即播音效"的挂载未做。

### 2. freezing_potions（酿造行为层，精确）
26.4 用 `recipe/brewing/*.json`（新 `minecraft:brewing` 序列化器）描述：
`potion_awkward_ice_ball`（awkward + ice_ball → freezing）、
`*_freezing_redstone`（freezing + redstone → long_freezing），以及 6 个
容器转换（gunpowder / dragon_breath）。1.21.1 无该序列化器，**但有**
`PotionBrewing.addVanillaMixes(Builder)` 与 `Builder.addMix`：
`PotionBrewingFreezingMixin` 在 `TAIL` 注入两条 addMix，
`addContainerRecipe` 的容器转换 1.21.1 本就对所有药水通用。
`FreezingPotions` 用 `Registry.registerForHolder(BuiltInRegistries.POTION, ...)`
注册 `freezing` / `long_freezing` 两个原生 `Potion`（`MobEffectInstance` 用
`wrapAsHolder`），4 条药水 lang 键 additive。
**差异**：26.4 字节码里的 `MobEffectInstance` 时长常量按 3000 / 8000 刻落地，
未逐值复核 `sipush`；`minecraft:brewing` 数据配方不注入（1.21.1 无法解析），
改由 mixin 承载，verify 5m 轴逐值核 `potion_awkward_ice_ball.json` 的三元组。

### 3. ice_ball（投射物行为层）
26.4 `IceBall extends ThrowableBallProjectile`：`getDefaultItem=ICE_BALL`、
`getDamage=ceil(clamp(位移长度 × 1.3, 0, INT_MAX))`、
`getHitSound=ICE_BALL_BREAK`；`IceBallItem.use` 播投掷音（音量 0.5、
音调 0.4/(随机×0.4+0.8)），服务端按朝向生成投射物（偏角 0.0、力度 1.5、
不准度 1.0），授予统计、消耗 1。1.21.1 承载：`ThrowableItemProjectile`
（三个构造 + `getDefaultItem` + `setItem`）、`Projectile.shootFromRotation`、
`DamageSources.thrown`（与 `Snowball.onHitEntity` 同一条链）、
`SnowballItem.use` 形状、`SoundEvent` / `EntityType.Builder`。
`IceBall` / `IceBallItem` / `FrostEntityTypes.ICE_BALL` 按此逐值落地，
`entity.ice_ball.throw` / `entity.ice_ball.break` 进精确音效门禁，
模型与贴图逐字注入。
**差异**：26.4 伤害基于速度且为整数，1.21.1 `hurt()` 收 float，保留
`ceil(clamp(...))` 公式但类型降维；客户端 `ThrownItemRenderer` 接线未做，
实体在客户端不渲染（显式缺口，不是"没有承载"——1.21.1 有该渲染器类）。

### 4. frostbite（僵尸变体行为层）
26.4 `Frostbite extends RangedZombie`：`FREEZING_TICKS_ON_MELEE=60`、
`MELEE_ATTACK_TICKS=30`、`MAX_RANGED_ATTACK_DISTANCE=16.0F`，
近战命中 `addEffect(new MobEffectInstance(MobEffects.FREEZING, 60), this)`。
1.21.1 承载：`Zombie.doHurtTarget(Entity)`、`MobEffectInstance`、
`LivingEntity.addEffect(MobEffectInstance, Entity)`、`EntityType.Builder`。
`Frostbite` 子类落地近战冻结 60 刻链，实体类型注册，26.4 三张僵尸贴图、
刷怪蛋资源、实体战利品表（降维）、`frostbite_preferred_weapons` 标签与
`entity.frostbite.throw` 音效同步。
**差异**：1.21.1 无 `RangedZombie` 目标层级与 `Frostbite.createAttributes()`
的 24.0 生命 / 0.21 速度注册窗口，远程投掷冰球与自定义属性未落地；
刷怪蛋是身份层物品。

### 5. jukebox_playlist（方块实体行为层）
26.4 反编译源码 `JukeboxBlockEntity` 逐值给出：`playlist_position` NBT 键、
数据槽 0、`NO_PLAYLIST_POS = -1`、`shouldLoop()`、`isInPlaylistMode()`
（上方 `#jukebox_containers` + `Container` + 双箱排除）、
`findNextPlaylistPosition()`（环形最多一圈）、`advancePlaylist()`（先放回旧碟
再装新碟）、`tryToAdvancePlaylist()`；`JukeboxBlock.createBlockStateDefinition`
加 `PLAYLIST_MODE`。1.21.1 承载明确：`JukeboxBlockEntity.tick`、
`setTheItem`、`getSongPlayer`、`loadAdditional/saveAdditional`、
`Block.createBlockStateDefinition`、`Container`、`ChestBlock.TYPE`、
`BooleanProperty`、`TagKey`。`JukeboxPlaylist` 实现模式检测/环形扫描/换碟，
两个 mixin 分别挂状态定义与 tick/存档链，`tags/{block,item}/
jukebox_containers.json` 逐字注入。
**差异**：1.21.1 无 26.4 `JukeboxSongPlayer` 的播放列表回调、无
`jukebox_playable` 组件（1.21.1 同有 `DataComponents.JUKEBOX_PLAYABLE`，判定精确一致）、无 `JukeboxMenu` 的数据槽
显示与"播放列表模式插入不发游戏事件"；比较器输出沿用 1.21.1 原生实现。

### 6. poplar_trees（树木生长 + 世界生成层）
26.4 `Blocks.java:333-342` 用 `SaplingBlock(TreeGrower.POPLAR, ...)`，
`:2754` 是 `FlowerPotBlock(POPLAR_SAPLING, ...)`；
`TreeGrower.<clinit>` 字节码显示 `POPLAR` 是 RED/ORANGE/YELLOW_POPLAR
各权重 1 的 WeightedList + RED_POPLAR 骨粉键。1.21.1 承载：
`TreeGrower(String, Optional<ResourceKey<ConfiguredFeature>>, ...)`、
`SaplingBlock`（经 `NativeBlocks.Sapling`）、`FlowerPotBlock`、
`Registries.CONFIGURED_FEATURE` 与 1.21.1 的 `configured_feature` /
`placed_feature` 数据加载器（`pale_garden_convert.channels` 把 26.4
`worldgen/feature/` 降维过去，14 个文件）。
**差异**：1.21.1 `TreeGrower` 无 WeightedList，固定承载 RED_POPLAR，
三色权重选择不落地；26.4 的新 tree decorator（`shelf_mushroom`、
`place_on_ground`）由 converter 显式报 GAP 并剔除。

### 7. baby_mob_models（客户端模型/贴图行为层）
26.4 给约 30 种生物独立幼年贴图；1.21.1 用 `EntityModel.young` 缩放成年模型，
renderer 的 `getTextureLocation` 是原生承载点（项目 `baby_aquatic_mobs`
已验证该守卫注入模式）。本卡注入 71 张 26.4 `*_baby.png`（其成年贴图在
1.21.1 资产清单中存在），并新增 11 个客户端 mixin 到
`PolarBear/Bee/Camel/Fox/Goat/Hoglin/Panda/Zombie/Villager/Strider/Wolf`
的 Renderer，幼年时切到 26.4 贴图；`BabyModelTextures.TEXTURES` 是单一清单。
**差异**：26.4 的独立幼年**模型几何**（不只是贴图）在 1.21.1 由
`model.young` 缩放近似；其余约 60 张变体贴图（狼/马/猫/蜜蜂的愤怒、
睡眠、鞍具等状态）已注入但未逐个接 renderer 状态分支。

**验收**：verify 第 5m 轴对七卡分别钉住 26.4 字节码/数据证据、
1.21.1 承载字面量、注入产物字节、mixin 配置接线；既有 id 一致性、
创造栏覆盖、注入层保真、精确音效门禁一并对新 id 生效。

**清点口径更新**：上一口径剩 27 个完全未动；本轮推进 `freezing`、
`freezing_potions`、`ice_ball`、`frostbite`、`jukebox_playlist`、
`poplar_trees`、`baby_mob_models`，剩 **20 个**。

## 承载核查先行：第二组七卡行为批（20 → 13）

延续上一批口径：先实搜再写码，七卡都是分组索引里**各自独立的内容块**，
没有把任何一个大卡切成小标题凑数。检索证据：本地
`_src1211_files.json`（1.21.1 源码 jar 全量路径）、`_spec/src1211/`
精读源码，`mappings.mcio.dev/1.21.1` 方法清单，26.4 侧 `_audit/java/`
反编译源码、钉住 `client.jar` 字节码与资产/数据清单，以及 26.4
`en_us.json` 键值。逐卡结论：

### 1. nautilus（空气/实体行为层，精确）
26.4 `Nautilus.java`：`NAUTILUS_TOTAL_AIR_SUPPLY=300`、
`getMaxAirSupply()->300`、`handleAirSupply(level, preTickAirSupply)` 为
"活且不在水中 → air-1，`<=-20` → 归零 + `dryOut` 2.0；否则 `setAirSupply(300)`"，
`baseTick()` 用上前刻值调用它；`BABY_DIMENSIONS` 是成年尺寸 `scale(0.5F)`。
1.21.1 承载：`WaterAnimal.handleAirSupply(int)`、`Entity.getAirSupply() /
setAirSupply(int) / getMaxAirSupply() / TOTAL_AIR_SUPPLY`、
`damageSources().dryOut()`、`Entity.hurt(DamageSource,float)`、
`EntityType.Builder`。`Nautilus` 子类逐值落地 300 / -1 / -20 / dryOut 链，
`MountEntityTypes` 按 26.4 `EntityTypes.java:712-718` 注册
（`WATER_CREATURE`、`sized(0.875,0.95)`、`passengerAttachments(1.1375F)`、
`eyeHeight(0.2751F)`、`clientTrackingRange(10)`），4 个实体音效、
实体贴图/粒子/战利品表/标签逐字或降维注入，刷怪蛋为身份层物品。
**差异**：1.21.1 无 `EntityDimensions.scale(0.5F)` 幼体尺寸与
`Brain.provider` / `NautilusAi`；幼体 0.5 系数以常量留痕，AI 与骑乘不落地。

### 2. zombie_nautilus（实体身份层）
26.4 `EntityTypes.java:1160-1166`：`MONSTER`、`sized(0.875,0.95)`、
`passengerAttachments(1.1375F)`、`eyeHeight(0.2751F)`、`clientTrackingRange(10)`；
`ZombieNautilus.java` 继承 `AbstractNautilus`（脑/珊瑚变体）。1.21.1 承载：
`WaterAnimal` + `EntityType.Builder` + 原生 ENTITY_TYPE / ITEM 注册表。
实体类型、两张贴图、实体战利品表、刷怪蛋与
`spawns_coral_variant_zombie_nautilus` 标签落地。
**差异**：26.4 `AbstractNautilus` 脑活动、珊瑚变体选择、
`can_wear_nautilus_armor` / `nautilus_hostiles` 的实体行为不落地（标签逐字注入但无消费者）。

### 3. parched（远程攻击行为层，精确）
26.4 `Parched.java` 覆盖 `getArrow(ItemStack,float,ItemStack)`：
`super.getArrow(...)` 后若 `instanceof Arrow` 则
`addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600))`；
`createAttributes()` 加 `MAX_HEALTH 16.0`；`getHardAttackInterval() 50` /
`getAttackInterval() 70`；`PARCHED_*` 音效族。1.21.1 承载：
`AbstractSkeleton(EntityType<? extends AbstractSkeleton>, Level)`、
`protected getArrow(ItemStack,float,ItemStack)`、`Arrow.addEffect`、
`MobEffectInstance(Holder<MobEffect>, int)`（同 `freezing` 卡已验证）。
`Parched` 逐值落地虚弱箭 600 刻链，`EntityTypes.java:771-774` 的尺寸/
`ridingOffset(-0.7F)` 等注册字面量、贴图/战利品表/刷怪蛋与 3 个精确音效落地。
**差异**：1.21.1 `AbstractSkeleton.getStepSound()` 是包私有抽象方法，mod
包内无法继承该类，故改继承 1.21.1 的具体 `Skeleton`（原生骷髅 AI 承载）；
26.4 `entity.parched.step` 精确音效 id 已注册但未接入脚步行为（沿用
`Skeleton` 原版脚步音），属性注册窗口与两个攻击间隔钩子不落地。

### 4. camel_husk（脚步声行为层，精确）
26.4 `CamelHusk.java` `playStepSound`：`blockState.is(
BlockTags.CAMEL_SAND_STEP_SOUND_BLOCKS)` → `CAMEL_HUSK_STEP_SAND` 音量 0.4
音调 1.0，否则 `CAMEL_HUSK_STEP` 同参数；`chargeSpeedModifier() 4.0F`。
1.21.1 承载：`Camel(EntityType<? extends Camel>, Level)`、
`protected playStepSound(BlockPos, BlockState)`、
`Entity.playSound(SoundEvent,float,float)`、`TagKey.create(Registries.BLOCK, ...)`。
`CamelHusk` 子类落地沙地/普通脚步分支与自建同名标签，
26.4 `camel_sand_step_sound_blocks` 标签、鞍具/实体贴图、战利品表、
食物标签、`entity.camel_husk.*` 音效落地。
**差异**：1.21.1 无 `chargeSpeedModifier` / `getDashingSound` 等骆驼冲锋钩子与
`ItemTags.CAMEL_HUSK_FOOD` 常量（食物标签逐字注入，无消费者）；系数 4.0 留痕。

### 5. rabbit_model（客户端模型/贴图行为层）
26.4 重做兔子模型贴图集：8 张 `rabbit_<variant>_baby.png` 与成年版同名前缀，
1.21.1 `RabbitRenderer.getTextureLocation(Rabbit)` 只读成年贴图、
幼体靠 `EntityModel.young` 缩放。1.21.1 承载：`Rabbit.Variant.getSerializedName()`、
`Rabbit.hasCustomName()` / `getName()`、`AgeableMob.isBaby()`、
renderer 的 `getTextureLocation` 守卫注入（项目既有 `BabyTextures.active()` 模式）。
`RabbitModelTextures` 给出 8 张精确清单与 `"evil"→"caerbannog"` / 命名
`"Toast"→"toast"` 别名，`RabbitBabyModelMixin` 在幼年时切到 26.4 贴图。
**差异**：26.4 独立幼年**模型几何**由 1.21.1 `model.young` 缩放近似；
成年模型重做与 8 张 26.4 成年贴图不注入（1.21.1 成年贴图同名不同前缀，保留原生）。

### 6. straw_bed（床方块行为层）
26.4 `StrawBedBlock.java`：`AbstractBedBlock` 子类，
`BASE_SHAPE=Block.column(16,0,4)` / `PILLOW_SHAPE=Block.box(0,0,0,16,5,8)`，
`destroyBed()` 播 `STRAW_BED_BREAK_LEAVE` 并 `levelEvent(2014, pos, getId(state))`，
`getSleptInBedStatType()=Stats.SLEEP_IN_STRAW_BED`，
`getBedEnvironmentAttribute()=EnvironmentAttributes.STRAW_BED_RULE`，
状态 `facing/part/occupied/waterlogged`。1.21.1 承载：
`BedBlock(DyeColor, BlockBehaviour.Properties)`（自带
`FACING/PART/OCCUPIED/WATERLOGGED` 状态定义与 `Player.startSleeping` 睡觉链）、
`Block.spawnDestroyParticles`（由 `playerWillDestroy` 调用）、`Level.playSound`、
`Level.levelEvent`、
`BlockItem` 与原版 recipe/loot/advancement 加载器。`StrawBedBlock` 子类覆盖 `spawnDestroyParticles`，落地
破坏离床音 + 世界事件 2014（带 `Block.getId(state)`），`StrawBedBlocks` 注册方块/物品/精确音效，
26.4 的 5 个资产、`recipe/straw_bed.json`（`convert_recipe`）、
方块战利品表（`convert_loot`）、配方书进度（`convert_advancement`）逐条落地。
**差异**：1.21.1 无 `AbstractBedBlock`、`EnvironmentAttributes.STRAW_BED_RULE`、
`Stats.SLEEP_IN_STRAW_BED` 与 26.4 精确形状表；`DyeColor.YELLOW` 是为满足
`BedBlock` 构造的身份层近似，环境属性睡眠规则/统计/形状不落地。

### 7. explorer_maps（村民交易行为层，精确）
26.4 把制图师交易改成 `data/minecraft/villager_trade/cartographer/2/*.json`，
两张探险家地图交易的精确值：主花费 8 绿宝石 + 附加指南针、
`max_uses 12`、`xp 5`、`reputation_discount 0.2`、
`exploration_map` 修饰（jungle：`#minecraft:on_jungle_pyramid_maps` /
`minecraft:jungle_temple`；swamp：`#minecraft:on_swamp_hut_maps` /
`minecraft:swamp_hut`；`search_radius 100`）。1.21.1 承载精确存在：
`VillagerTrades.TRADES`（`Map<VillagerProfession, Int2ObjectMap<ItemListing[]>>`）、
public `VillagerTrades.ItemListing`、public 构造
`VillagerTrades.TreasureMapForEmeralds(int price, TagKey<Structure> structure,
String nameKey, Holder<MapDecorationType> decoration, int maxUses, int experience)`
（其 `getOffer` 原生生成绿宝石+指南针报价，priceMultiplier 0.2）、
`MapDecorationTypes.JUNGLE_TEMPLE / SWAMP_HUT`、`Registries.STRUCTURE`。
`ExplorerMapListings` 把两个实例追加到 `CARTOGRAPHER` 的 level 2 数组
（内部类在 1.21.1 为包私有，按 public 构造签名反射实例化，不替换原版对象）；
`ExplorerMapItems` 注册 `explorer_pottery_sherd` 身份物品，模型/贴图/
陶罐图案贴图逐字注入。**差异**：1.21.1 不读 `villager_trade/*.json`
与 `decorated_pot_pattern/*.json` 通道，两者不注入（前者精确值由 Java 承载）；
26.4 新的 `merchant_predicate` 村民变种筛选不落地（1.21.1 交易列表无该钩子）。

**验收**：verify 第 5n 轴对七卡分别钉住 26.4 字节码/常量池/trade json 证据、
1.21.1 承载字面量、42 个注入文件逐字或降维产物、mixin 配置、双端接线与
guard seed / 创造栏放置。本地注入与 verify 全过。

**清点口径更新**：上一口径剩 20 个完全未动；本轮推进 `nautilus`、
`zombie_nautilus`、`parched`、`camel_husk`、`rabbit_model`、`straw_bed`、
`explorer_maps`，剩 **13 个**。

## 承载核查先行：第三组七卡行为批（13 → 7）

延续"先实搜再写码、逐卡找 1.21.1 原生承载、不把一个大卡切小凑数"的口径。
检索证据：本地 `_src1211_files.json`（1.21.1 源码 jar 全量路径）、
`_spec/src1211/` 精读源码、`mappings.mcio.dev/1.21.1` 方法/字段清单，
26.4 侧 `_audit/java/` 反编译源码、钉住 `client.jar` 字节码/资产/数据清单
与 26.4 `en_us.json`。七个卡都是分组索引里各自独立的内容块。

### 1. baby_equipment_render（精确资产层 + 承载核查）
26.4 有 9 张 `textures/entity/equipment/humanoid_baby/*.png`
（chainmail/copper/diamond/gold/iron/leather/leather_overlay/netherite/
turtle_scute），属于 26.4 的 equipment-asset 通道。实搜 1.21.1：
`HumanoidArmorLayer` 只有 `ARMOR_TEXTURE_CACHE`（`Map<String,
ResourceLocation>`）、`renderArmorPiece`、`getArmorModel`、
`usesInnerModel`、`setVisible`、`renderTrim`，贴图路径是
`textures/models/armor/<material>_layer_<1|2>.png`，幼体靠共用 biped 模型
缩放；**没有** equipment-asset 通道，也没有按实体切换装备贴图的钩子。
`BabyEquipmentTextures` 声明 9 张精确清单、材质→路径映射与
`VANILLA_TEXTURE_CACHE_FIELD="ARMOR_TEXTURE_CACHE"` 承载审计字面量，9 张
PNG 逐字注入。**差异**：客户端"幼年装备显示切换"不落地——没有用相似贴图
顶替，也没有替换原版 `HumanoidArmorLayer`；碰撞箱/行为/掉落不变（本卡无
服务端逻辑）。

### 2. potent_sulfur（方块/方块实体行为层，精确）
26.4 `PotentSulfurBlock.java` / `PotentSulfurBlockEntity.java` /
`PotentSulfurState.java` 逐方法核查：`STATE` 枚举五态
`dry/wet/dormant/erupting/continuous`（同名同序列化值）、
`ALLOWED_WATER_BLOCKS_ABOVE=4`；方块实体常量
`EFFECT_APPLICATION_FREQUENCY_TICKS=10`、`EFFECT_DURATION_IN_TICKS=80`、
`EFFECT_RANGE=3.0`、`PARTICLE_FREQUENCY_TICKS=20`、`SOUND_FREQUENCY_TICKS=40`、
`GEYSER_BASE_LAUNCH_SPEED=0.3`、`GEYSER_LAUNCH_FORCE=0.2`、
`GEYSER_SALT=-904011478`、存档键 `countdown`；
`SERVER_NAUSEA_EFFECT_TICKER` 每 10 刻给范围内活体反胃 80 刻（倍率 0、
环境真、可见真）、`SERVER_WAITING_COUNTDOWN_TICKER` 每 20 刻用
`10*(waterBlocks-1)+rand(15..30)` / `(waterBlocks-1)+rand(1..2)` 倒计时并在
`DORMANT↔ERUPTING` 切换时发 `GameEvent.BLOCK_DEACTIVATE`。
1.21.1 承载精确存在：`BaseEntityBlock` + `createTickerHelper`、
`EnumProperty.create`、`BlockEntity`/`BlockEntityTicker`、
`CompoundTag` + `HolderLookup.Provider` 版
`saveAdditional/loadAdditional`（`BaseEntityBlock.codec()` 由
`BlockBehaviour.simpleCodec` 提供）、`MobEffects.CONFUSION`、
`MobEffectInstance(Holder,int,int,boolean,boolean)`、
`GameEvent.Context.of(BlockState)`、`Level.getRandom().nextIntBetweenInclusive`。
`PotentSulfurBlock`/`PotentSulfurBlockEntity`/`PotentSulfurState` 逐值落地
状态属性、方块实体、存档与两条服务端 ticker；`SulfurRegistries` 注册
BLOCK/ITEM/BLOCK_ENTITY_TYPE 与 3 个精确音效
（`block.potent_sulfur.geyser_eruption` /
`geyser_continuous_eruption` / `noxious_gas`）；26.4 的 blockstates、
模型、贴图、配方、方块战利品表、配方书进度逐字或降维注入。
**差异**：1.21.1 无 `ValueInput/ValueOutput`、`GeyserParticleOptions`、
`BlockStateProperties.POTENT_SULFUR_STATE` 与按种子异或 `GEYSER_SALT` 分叉的
位置随机源；客户端毒气/喷流粒子、喷流音效刻与 `LAUNCH_ENTITY_TICKER` 的
弹射链不落地（常量留痕），改用 1.21.1 的 `CompoundTag`/`HolderLookup.Provider` 存档链与
`level.getRandom()`。

### 3. sulfur_cube（实体身份层 + 精确数据层）
26.4 `SulfurCube.java`（`SPLIT_COUNT=2`、`MIN_SIZE=1`、`MAX_SIZE=2`、
`PICKUP_TIMER_DURATION=100`、`PUSH_DISTANCE_THRESHOLD=1.3`、
`MAX_PLAYER_PUSH_SPEED=0.5`、三个 push 系数 0.3/0.16/0.3、三个角度系数
1.6/0.5/0.8、`EXTRA_KNOCKBACK_DAMPENING=0.25`、漂浮振幅
`0.2*sin(tick*0.4)`）、`SulfurCubeArchetypes`（13 原型）、13 个
`sulfur_cube_archetype/*.json` 与 13 个 `tags/item/sulfur_cube_archetype/*.json`。
1.21.1 承载：`EntityType.Builder` + `Mob` + `BuiltInRegistries.ENTITY_TYPE`
（新实体身份）、`tags/item`、`damage_type`、`loot_table` 原生数据通道。
`SulfurCube` 逐常量留痕并注册 `minecraft:sulfur_cube` 实体类型；
`SulfurIds.archetypeIds()` 钉住 13 个原型，13 个原型物品标签、
`sulfur_cube_food` / `sulfur_cube_swallowable` / damage_type 标签、
`damage_type/sulfur_cube_hot.json`、实体战利品表、4 张实体贴图与
`sulfur_cube_goo` 粒子逐字或降维注入；3 个精确音效注册。
**差异**：1.21.1 无 `AbstractCubeMob`、`SulfurCubeArchetype` 注册表、
尺寸/引信同步数据、立方怪 Brain 与分裂/引信/挤压/红石点火/原型效果链；
`sulfur_cube_archetype/*.json`（26.4 数据注册表）不是 1.21.1 可读通道，
不注入，13 个 id 与标签由 Java 与 verify 5o 轴钉住。

### 4. sulfur_cube_bucket（组件身份层）
26.4 `SulfurCubeContent.java` 是 record
`SulfurCubeContent(ItemStackTemplate absorbedBlockItemStack)`，带
`Codec`/`StreamCodec` 与 tooltip 键 `entity.minecraft.sulfur_cube.content`；
两个精确音效 `item.bucket.fill_sulfur_cube` / `empty_sulfur_cube`。
1.21.1 承载精确存在：`BuiltInRegistries.DATA_COMPONENT_TYPE`、
`DataComponentType.<T>builder().persistent(...)`、
`ItemStack.SIMPLE_ITEM_CODEC`（项目 `StorageComponents` 已验证的原生非递归
codec）、`BuiltInRegistries.ITEM`。`SulfurCubeBucket` 注册
`minecraft:sulfur_cube_content` 组件与 `minecraft:sulfur_cube_bucket` 物品，
桶模型/贴图逐字注入。**差异**：1.21.1 无 `ItemStackTemplate` / `TooltipProvider`
组件形状（改用 `ItemStack` 并如实标注），桶装/解桶行为、发射器行为与
`age`/`age_locked` 存档恢复链不落地；音效 id 已注册但未接入行为。

### 5. sulfur_spring（结构模板精确数据层）
26.4 有 10 个 `data/minecraft/structure/spring/sulfur_spring_*.nbt` 模板，
以及 `worldgen/feature/sulfur_spring.json`、
`worldgen/feature/rooted_sulfur_spring.json`、
`worldgen/placed_feature/rooted_sulfur_spring.json`。
1.21.1 承载：`StructureTemplateManager` 原生读
`data/minecraft/structure/**/*.nbt`，所以 10 个 NBT 以二进制逐字注入，
是"能被结构模板管理器加载"的活数据，不是死拷贝。`SulfurSpringFeatures`
钉住 10 个结构 id、2 个地物 id、placed-feature id 与
`rooted_sulfur_spring.json` 的精确常量（`root_placement_attempts=20`、
`root_radius=3`、`required_vertical_space_for_tree=5`、
`root_column_max_height=184`、`max_level_deviation=2`、
`level_test_distance=8`、`#minecraft:azalea_root_replaceable`、
`minecraft:sulfur`）。**差异**：26.4 `worldgen/feature/` 通道与
`root_system` 配置 1.21.1 不读；不改写自研等价的 configured_feature，
也不注入会让数据包加载器报错的 json。

### 6. speleothem（地物 id 组与精确常量/标签层）
26.4 有 `CrevasseFeature` / `LargeSpeleothemFeature` / `SpeleothemFeature` /
`SpeleothemClusterFeature` / `SpeleothemUtils` 源码，
`worldgen/feature/ice_crevasse.json`、`worldgen/placed_feature/ice_crevasse.json`、
`tags/block/ice_crevasse_replaceables.json`，以及此前 icicle/sulfur_spike
两卡已落地的 `tags/block/speleothems.json` 与 `SpeleothemBlock` 三状态属性
（TIP_DIRECTION/THICKNESS/WATERLOGGED）。1.21.1 承载：`tags/block` 原生
通道、已落地的方块状态属性、Feature 注册表。`CrevasseFeatureIds` 钉住 5 个
地物 id 与精确配置/常量（`max_length=16`、`max_width=4`、`tapering=0.6`、
`turn_factor=0.05`、`twistiness=4.0`、`min_footprint=10`、carve 6..10、
fill 4..6、`FALL_DELAY=2`、`MAX_DAMAGE=40`、`GROWTH_CHANCE=0.011377778`、
`MAX_GROWTH_LENGTH=7`、`CIRCLE_SAMPLE_ARC_LENGTH=6.0` 等），
`ice_crevasse_replaceables` 标签逐字注入。**差异**：26.4
`worldgen/feature|placed_feature/ice_crevasse.json` 的 `crevasse` 类型与
整套大型堆积地物配置在 1.21.1 无读取器，不注入、不自研等价；世界生成放置、
随机刻生长与下落伤害链沿用已落地的 icicle/sulfur_spike 行为卡。

### 7. abandoned_camp（结构模板 + 战利品表精确数据层）
26.4 有 297 个 `data/minecraft/structure/abandoned_camp/**.nbt` 模板
（18 群系变种的营地/帐篷）、3 个战利品表、2 张贴图、地图模型，以及
`worldgen/structure*` / `template_pool` / `structure_set` 等 26.4 worldgen
配置。1.21.1 承载：`StructureTemplateManager` 原生结构模板通道、
`loot_table` 通道、`textures` 资源层。297 个 NBT 二进制逐字注入、
`abandoned_camp_barrel` 战利品表降维注入、2 张 PNG 与地图模型逐字注入。
**差异**：`abandoned_camp_common_chest` / `abandoned_camp_secret_chest`
引用 26.4-only 地图物品（`abandoned_camp_map`、`buried_*_map` 等），
1.21.1 的 loot loader 会丢弃整表，故**不注入**（verify 5f/5o 双轴都钉住
"unsafe chest loot 不得出现"）；`worldgen/structure*`、`template_pool`、
`structure_set` 与 `assets/minecraft/items/abandoned_camp_map.json` 同属
26.4-only 通道，不注入。结构本身可被 1.21.1 结构方块/模板系统加载，
但"按群系自然生成 18 变种"不落地。

**验收**：verify 第 5o 轴对七卡分别钉住 26.4 字节码/常量池/json 证据、
1.21.1 承载字面量、9 张幼年装备贴图、13 个原型标签、307 个结构 NBT
逐字节、其余精确资产/降维数据、不安全 loot 的阴性断言、双端接线与
guard seed / 创造栏 / exact-audio 门禁。本地注入与 verify 全过；注入器
`write()` 增加幂等快路径，重复注入不再重写字节相同的文件。

**清点口径复核**：上一口径记剩 13 个完全未动；按 `_spec/groups/
分组索引.json` 与 39 个清单逐条复核，实际为 14 个（差 1 来自此前
`music_disc_bounce` 补卡的口径调整，此处如实更正）。本轮推进
`baby_equipment_render`、`potent_sulfur`、`sulfur_cube`、
`sulfur_cube_bucket`、`sulfur_spring`、`speleothem`、`abandoned_camp`
7 个，剩 **7 个**：`zombie_horseman`、`sulphur_caves`、`posteffect`、
`compute_command`、`environment_attributes`、`cold_sulfur_cube`、
`data_format_26_4`。

## 承载核查先行：最后七卡（7 → 0）

这一批和前三批不同：五张卡（`compute_command`、`environment_attributes`、
`sulphur_caves`、`data_format_26_4`、`zombie_horseman` 的行为链）是 26.4 新增的
**整套系统**，不是"1.21.1 里有同构类可以降维挂上去"的情形。仍按"先实搜再落码"
逐卡核查：`_src1211_files.json`（1.21.1 源码 jar 全量 20611 路径）、
`mappings.mcio.dev/1.21.1` 方法清单、26.4 `_audit/java/` 反编译源码、
钉住 `client.jar` 的字节码/常量池/`lang/en_us.json`/数据清单。结论是：
**能落地的承载照常落地，26.4-only 通道按精确证据钉住并做阴性断言，不自研等价、不注入死文件。**

### 1. posteffect（命令与翻译键层，真实落地）
26.4 `PostEffectCommand.java` 注册 `/posteffect add|clear|list|remove`，权限
`CommandPermissionLevels.LEVEL_GAMEMASTERS`，参数 `EntityArgument.players()/
player()` 与 `IdentifierArgument.id()`，反馈走 `CommandResponseTracker` 与 11 个
`commands.posteffect.*` 翻译键。1.21.1 承载**精确存在**：`CommandDispatcher`、
`Commands.literal/argument`、`CommandSourceStack.hasPermission(int)`、
`EntityArgument.players()/player()`、`ResourceLocationArgument.id()`、
`Component.translatable`、`sendSuccess(Supplier<Component>, boolean)`，以及
additive `assets/backfill/lang/en_us.json` 不会覆盖原版语言表。
`PostEffectCommands` 落地四分支命令树、权限级 2、single/multiple 成功文本
（add/clear/remove 广播真，list 广播假）与返回效果数；11 个 26.4 翻译键
逐字注入加性命名空间（verify 5p 轴逐键比对 26.4 `lang/en_us.json`）。
**差异**：1.21.1 无 `post_effect` 注册表、`ServerPlayer.addPostEffect/
clearPostEffects/removePostEffect`、`CommandResponseTracker` 与客户端后处理
效果栈；效果状态增删与后处理渲染不落地（list 恒空表），命令骨架与反馈层
不改动玩家状态，已在文档中如实标注，不是"假装生效"。

### 2. compute_command（26.4-only 参数体系，精确证据钉住）
26.4 `ComputeCommand.java` 依赖 `ContextFloatProviderArgument` /
`ContextIntProviderArgument` / `LootContextSources.addContextSources` /
`ContextKeySet` / `ValidationWrapper` / `CommandPermissionLevels`，用
`translatableEscape` 发 6 个 `commands.compute.result.*` 键（26.4 `en_us.json`
里确实没有这些键，故不注入）。1.21.1 源码树中这些类**全部为 0 命中**；
1.21.1 虽有 `Commands`/`CommandDispatcher`/`LootContext`，但没有 provider 参数
类型就无法注册一条能解析 `/compute` 的命令。`ComputeCommandIds` 钉住两条分支、
6 个反馈键、8 个缺席参数类名、`DEFAULT_SCALE=1.0F` 与卡里强调的求值顺序
（integer 先造战利品上下文再取提供者；float 先取提供者再造上下文）。
**边界**：命令本体、上下文提供者与战利品上下文求值不落地；不伪造同款参数。

### 3. environment_attributes（52 条属性 + 承载审计）
26.4 `EnvironmentAttributes.java` 注册 52 条属性（visual 25 / audio 4 /
gameplay 23）到 `BuiltInRegistries.ENVIRONMENT_ATTRIBUTE`，默认值含雾终点
1024.0、天空雾终点 512.0、云高 192.33、水雾起点 -8.0、音乐音量 1.0。
1.21.1 无 `ENVIRONMENT_ATTRIBUTE` 注册表、
`EnvironmentAttributeLayer/Map/System`、`/environmentattribute`、
`EnvironmentAttributeCheck` 与两个 `EnvironmentAttributeValue` 提供器；
"群系效果"这半边的原生承载是 `BiomeSpecialEffects`（雾/天/水雾/环境音/
粒子/背景音乐），但 26.4 的 52 条分层属性是另一套系统，改写成自研注册表
会破坏"1.21.1 原有雾/天色/环境音结果不变"的期望。
`EnvironmentAttributeIds` 逐条钉住 52 个 id 与 `defaultValue(...)` 表达式、
5 个卡内点名默认值与承载类名；5p 轴核对 25/4/23 分组与字节常量池。
**边界**：分层查询、插值、命令与 loot 条件/提供器不落地。

### 4. cold_sulfur_cube（精确原型常量，接上批落地的标签）
26.4 `sulfur_cube_archetype/cold.json` 含 5 条属性修饰、
`knockback_modifiers {0.6625, 0.09}`、音效设置
（`entity.sulfur_cube.fast_sliding.hit/push`、冷却 1.0、阈值 0.05）、
`replace_disk` 位置效果（霜冰 age=0、半径 3.0、高 1.0、偏移 (0,-1,0)、
触发 `minecraft:block_place`、要求在地且无载具）。上批已落地 `cold` 原型 id
与 `tags/item/sulfur_cube_archetype/cold.json`。`ColdSulfurCube` 逐值钉住上述
全部常量；5p 轴把 5 条修饰序列与 26.4 json 逐字段比对，并断言 26.4-only 的
`sulfur_cube_archetype/cold.json` **未被注入**。
**边界**：原型注册表、位置相关效果集、原型匹配与推动音效链不落地。

### 5. sulphur_caves（26.4 群系数据通道，阴性断言）
26.4 恰好两个数据文件：`worldgen/biome/sulfur_caves.json`（含 `attributes`
字段、effects、features、生成条目、洞穴音乐 `min_delay=12000/max_delay=24000`）
与 `worldgen/material_rule/overworld/biome_surface/sulfur_caves.json`
（`minecraft:sequence` → `overworld/sulfur_cave_bands` + `stone`）。
1.21.1 承载是 `Biome`/`BiomeSpecialEffects`/`SurfaceRules` 与代码构建的群系
注册表，**没有** `data/minecraft/worldgen/biome|material_rule` 数据包通道、
没有群系 `attributes` 字段、不能动态注册群系；注入只会得到死文件或数据包
加载错误。`SulphurCavesIds` 钉住两个文件、7 个顶层字段、音乐/表面规则精确值；
5p 轴断言两个文件在 26.4 jar 中存在且**未注入**。
**边界**：群系自然生成不落地，1.21.1 已有群系生成结果不变。

### 6. zombie_horseman（26.4 长矛 AI 三行为，常量与承载审计）
26.4 `SpearApproach`/`SpearAttack`/`SpearRetreat` 三个 `Behavior<PathfinderMob>`
子类构成接近→蓄势冲锋→重新定位→撤退循环：`MIN/MAX_REPOSITION_DISTANCE=6/7`、
`MIN/MAX_COOLDOWN_DISTANCE=9/11`、`MAX_FLEEING_TIME=100`、
`LandRandomPos.getPosAway(...,7,...)`、骑乘距离补偿 2、默认速度系数 1.0。
1.21.1 **有** `Behavior<PathfinderMob>`、`Brain`、`MemoryModuleType`、
`MemoryStatus`、`EntityTracker`、`PathfinderMob.getNavigation()`、
`BehaviorUtils`、`LandRandomPos`；**没有** `SPEAR_STATUS` /
`SPEAR_ENGAGE_TIME` / `SPEAR_FLEEING_TIME` / `SPEAR_FLEEING_POSITION` /
`SPEAR_CHARGE_POSITION` 五个 26.4 记忆模块、`DataComponents.KINETIC_WEAPON`、
`Mob.chargeSpeedModifier()` 与长矛状态枚举。把 5 个记忆模块硬造出来、再挂到
僵尸马骑手脑上就是自研等价，违反口径。`SpearRiderBehaviors` 钉住三类名、
全部常量、1.21.1 原生承载类名与缺席模块清单；5p 轴核对 26.4 三个 class
与字节码常量。
**边界**：骑手生成条目、持矛装备表与三条 AI 行为链不落地（长矛物品本身已由
此前 1.21.11 批次落地）。

### 7. data_format_26_4（五条格式 breaking 的精确边界）
卡的五条格式 breaking 对应 `Registries` / `RecipeSerializers` /
`LootItemConditionTypes` / `CriteriaTriggers` / `DialogTypes`，以及对白与
动态注册项（villager_trade、block_sound_set、发射行为、sulfur_cube_archetype、
chicken/cow/pig/frog_variant 等）。1.21.1 承载：前四个同名/同族注册表与
`recipe`/`loot_table`/`advancement`/`tags`/`structure`/`sounds.json` 数据包
通道都在，且已被此前各卡真实使用；`DialogTypes` 与 26.4 动态注册表在
1.21.1 不存在。卡本身明确规定 `pack_format` 与 `DataVersion` 按 1.21.1 口径
剔除、不写入。`DataFormatBoundary` 钉住五条通道、四个原生承载类名、9 个
动态注册项、6 个已落地通道与两条排除项；5p 轴核对 26.4 class 存在，并断言
`pack.mcmeta` 里没有写出 `pack_format`。
**边界**：26.4 格式版本、对白系统与动态注册项不落地；1.21.1 原有数据文件
格式与注册表顺序不变。

**验收**：verify 第 5p 轴逐卡钉住 26.4 字节码/常量池/源码/json/lang 证据、
1.21.1 原生承载字面量、11 个精确翻译键、52 条属性 id 与 25/4/23 分组、
cold.json 五条修饰序列、两个 26.4-only 数据文件与 archetype/pack_format 的
阴性断言、双端命令注册接线。本地注入与 verify 全过。

**清点口径归零**：上一口径剩 7 个完全未动（`zombie_horseman`、
`sulphur_caves`、`posteffect`、`compute_command`、`environment_attributes`、
`cold_sulfur_cube`、`data_format_26_4`）；本轮逐卡承载核查并落码后，
剩 **0 个**。其中 `posteffect` 是真实命令/翻译键落地，`cold_sulfur_cube`
与 `environment_attributes` 是精确常量/证据落地，另外四卡的 26.4-only
整套系统按"边界登记 + 阴性断言"闭环——**登记不等于功能等价**，每卡的
不落地清单已逐条写在上面，不以"已推进"掩盖缺口。

## 不砍功能批次：把"证据登记"升级为真实现

用户口径：不能缺内容、尽量实现、不允许砍功能。上一批把 4 张 26.4-only
系统卡按"精确证据钉住 + 阴性断言"闭环，这在功能口径下是不够的。本轮逐卡
重新实搜 1.21.1 源码树（`_src1211_files.json` 20611 路径、
`_spec/src1211/` 精读源码、`mappings.mcio.dev/1.21.1` 方法表），发现其中
多项其实有**原生承载**，此前的"不落地"判定过于保守，现更正并落地。

### 1. compute_command：真 `/compute` 命令（不再只钉证据）
1.21.1 有完整的数值提供器链：`NumberProviders.CODEC`（`Codec<
NumberProvider>`，含 constant/uniform/binomial/score/storage/enchantment
_level 六类）、`NumberProvider.getFloat/getInt(LootContext)`、
`LootParams.Builder(ServerLevel).create(LootContextParamSet)`、
`LootContext.Builder(LootParams).create(Optional)`、
`LootContextParamSets.EMPTY`、Brigadier 与 `FloatArgumentType`。
`ComputeCommands` 注册 `/compute integer <provider>` 与
`/compute float <provider> [scale]`（权限 2），按 26.4 `ComputeCommand.java`
的分支顺序、求值顺序（integer 先造战利品上下文再取提供者；float 反之）、
`Mth.floor(original * scale)`、有限性检查、exact/rounded 与
`named/unnamed.invalid` 异常逐值实现。
**显式 A→B**：26.4 `ContextFloatProviderArgument`/`ContextIntProviderArgument`
用 `StringArgumentType` 承载 `NumberProviders.CODEC` 形状的 JSON 字符串
（inline 常量或 `{"type":"minecraft:uniform",...}`），不是 26.4 的同款
参数类型；反馈键沿用 26.4 `translatableEscape`（26.4 `en_us.json` 本身
没有这些键，故不注入文本）。

### 2. environment_attributes：52 条注册表 + `/environmentattribute`
1.21.1 有 `MappedRegistry` 公有构造与 `register(ResourceKey, T,
RegistrationInfo)`、`BiomeSpecialEffects` 全套 getter、Brigadier。
`EnvironmentAttributeSystem` 自建 key 为 `minecraft:environment_attribute`
的只读注册表，把 52 个精确 26.4 id 与 `defaultValue(...)` 表达式注册进去；
`value(id, level, pos)` 从原生 `level.getBiome(pos).value()
.getSpecialEffects()` 读取雾色/水雾色/天色/环境音/背景音乐/环境粒子，其余
返回钉住的默认值；`/environmentattribute list|get` 输出 `属性=最终值` 与
逐层（default / biome_effects）条目。
**边界**：26.4 的层修饰器/空间插值、loot 条件与数字提供器、52 条里的
非原生效果消费链仍未接线，逐级写在 5p 轴与本段，不冒充等价。

### 3. posteffect：真实玩家效果栈
新增 `ServerPlayerPostEffectMixin`（duck 加字段，不替换任何原版方法）与
`PostEffectStack`；`PostEffectCommands` 不再只发文本：add/remove/clear 真
改玩家栈、全失败时抛 26.4 的 `*.failed`，成功发 single/multiple 文本
（广播真），list 返回效果数、输出 `大小 + 逗号连接的名字串`（广播假）。
**边界**：客户端后处理渲染与网络同步未落地（服务端栈已生效）。

### 4. zombie_horseman：5 记忆模块 + 3 个 Behavior 真类
1.21.1 有 `MemoryModuleType` 公有 `(Optional<Codec<U>>)` 构造、
`BuiltInRegistries.MEMORY_MODULE_TYPE`、`DataComponentType.builder()`、
`Behavior<PathfinderMob>` 全套钩子、`Brain.setMemory/eraseMemory/getMemory`、
`EntityTracker`、`LandRandomPos`。`SpearRiderMemories` 注册 5 个 26.4 记忆
模块与 `minecraft:kinetic_weapon` 组件；`SpearApproachBehavior` /
`SpearAttackBehavior` / `SpearRetreatBehavior` 按 26.4 三个 `.java` 逐方法
重写（状态机 APPROACH/CHARGING/RETREAT、6/7 重新定位距离、9/11 冷却、
100 刻逃跑、骑乘补偿 2、`LOOK_TARGET` 与导航、stop 清理各记忆）。
**显式降维**：`checkExtraStartConditions` 用 1.21.1 的 2 参签名；
`Mob.chargeSpeedModifier()` 不存在，用原生默认 1.0F；
`LandRandomPos.getPosAway` 26.4 的 5 参（double 距离 + 搜索深度）降到
1.21.1 的 4 参（int 半径），距离表达式逐值保留并取整；
`KineticWeapon` record 降为 `DataComponentType<Integer>`（使用时长）。
**边界**：骑手生成条目与把三个 Behavior 挂进具体实体 Brain 的入口依赖
26.4 `MobSpawnSettingsModifier`，未强行改 1.21.1 原版刷怪表。

### 5. sulphur_caves：群系数据真落地（更正此前阴性断言）
实搜发现 1.21.1 `RegistryDataLoader` 原生读
`data/<ns>/worldgen/biome/*.json`——项目此前已用
`pale_garden_convert.convert_biome` 注入 `worldgen/biome/pale_garden.json`
并由 `OverworldBiomeBuilderMixin` 挂气候表。上批把
`worldgen/biome/sulfur_caves.json` 判为"26.4-only 通道、不注入"是错的。
现用同一个 `convert_biome` 把 26.4 的 attributes 层群系降成 1.21.1 形状
（去 `attributes`、颜色转 int、`carvers` list→`{"air":...}`、
`natural_mob_spawns` → `spawners`/`spawn_costs`），注入
`data/minecraft/worldgen/biome/sulfur_caves.json`，可被 1.21.1 数据包加载、
`/fillbiome minecraft:sulfur_caves` 与结构引用使用。
**显式降维**：`features` 里 6 个 26.4-only placed feature（
`rooted_sulfur_spring`、`sulfur_pool`、`sulfur_spike_cluster`、
`sulfur_spike` 等）按"1.21.1 已落地 id 白名单"过滤并逐条记为 data gap，
否则未解析的 Holder 会让整个数据包加载失败；`material_rule` 仍是 26.4-only
通道，不注入；群系不加入 `OverworldBiomeBuilder` 气候表（卡要求不改动
1.21.1 已有群系的生成结果）。verify 5p 轴已从"不得注入"改为"必须注入且
形状降维、feature 全在白名单内"。

### 6. cold_sulfur_cube 与 data_format_26_4：自研注册表 + 真位置效果
`SulfurCubeArchetypes` 用 1.21.1 `MappedRegistry` 注册 13 个精确原型 id 与
各自物品标签值（cold = `minecraft:blue_ice`），cold 的完整 26.4 值由
`ColdSulfurCube` 钉住；`SulfurCube.tick()` 覆写实现 cold.json 的
`replace_disk` 位置效果：在地且无载具时，半径 3.0、偏移 (0,-1,0) 的圆盘
把水源方块换成 `frosted_ice`（age=0），要求上方空气、无遮挡，发
`GameEvent.BLOCK_PLACE`。这就是 `data_format_26_4` 里
`sulfur_cube_archetype` 动态注册项的真实承载，不再是死证据。
**边界**：其余 12 个原型的字段值、推动音效阈值/冷却、原型匹配驱动实体
属性的链路仍未接线；`pack_format`/`DataVersion` 按卡要求继续剔除。

**验收**：新增 verify 5q 轴钉住四条实现（`/compute` 的 NumberProviders/
LootParams 链、`/environmentattribute` 的 52 条注册表与原生 effects、
posteffect 栈与 duck mixin、5 记忆模块 + 3 Behavior 的逐值常量与双端接线），
并保留 5p 轴的阴性断言（archetype json、material_rule、pack_format）。
`sulphur_caves` 的 5p 断言改为正向校验。本地注入与 verify 全过。

**仍欠（如实列出，不以"已推进"掩盖）**：compute 的 26.4 同款参数类型、
environment_attributes 的层插值/loot 接线、posteffect 客户端渲染与同步、
骑手生成条目与 Brain 挂接、硫黄 6 个 placed feature、其余 12 个原型字段、
potent_sulfur 客户端粒子与弹射、speleothem 大型地物放置、abandoned_camp
18 变种自然生成、273 条 `待判定` bugfix、行为验收三轴与 Via 一起装实测。

## 不砍功能批次二：客户端渲染、原型全量数据、协作层与验收流水线

用户口径不变：不能缺内容、尽量实现、不允许砍功能、底线行为一致。本轮
继续把上一批"仍欠"清单逐项实搜 1.21.1 承载后落地，共 7 个独立项
（非切块凑数），每项都带 26.4 侧证据与 1.21.1 侧原生承载。

### 1. posteffect 客户端后处理（真资源，非近似）
26.4 有 5 个 `assets/minecraft/post_effect/*.json`（blur、creeper、
entity_outline、invert、spider），1.21.1 有 `GameRenderer.loadEffect(
ResourceLocation)` → `PostChain` → `shaders/post/*.json` + `shaders/program/*.json`
+.fsh 原生链，且原版自带同 5 个 `shaders/post` 文件。
`post_effect_convert.py` 逐字段降维：26.4 显式 `fragment_shader` → 1.21.1
`name`（program 名）、`inputs[0].target` → `intarget`、`output` → `outtarget`、
std140 分组 `uniforms` → 扁平 `uniforms[{name,type,values}]`、
`bilinear` → `use_linear_filter`、`targets` dict → list。产物写入
**additive `assets/backfill/shaders/post/`**，不覆盖原版 minecraft 表
（与 lang 同纪律）。`GameRendererPostEffectMixin` 在 `loadEffect` HEAD 把
`minecraft:<5 id>` 映射到 `backfill:<5 id>`，于是 26.4 id 真能解析到
1.21.1 的 PostChain，五个后处理效果可显示。
**显式 gap**：spider 的 `spiderclip` pass 有辅助采样器 `Blur`，1.21.1 pass
格式只能表达主输入，5 处辅助采样器逐条打印留痕、不静默丢。

### 2. 13 个硫方怪原型的全量精确数据（不再是只有 id）
`gen_archetype_data.py` 从钉住 26.4 client.jar 的
`data/minecraft/sulfur_cube_archetype/*.json` 生成
`SulfurCubeArchetypeData.java`：**113 行**精确值，覆盖 13 个原型的
`items`、5 条 `attribute_modifiers`（attribute/amount/id/operation）、
`knockback_modifiers`、`sound_settings`（hit/push/cooldown/threshold）、
`location_based_effects` 与 `requirements` 全 JSON、以及
`buoyant`/`explosion`/`contact_damage` 标志。verify 5r 轴从 jar 重新推导
113 行逐条比对，任何漂移硬失败。`SulfurCubeArchetypes` 消费该表。
**边界**：12 个非 cold 原型的属性修饰与推动音效仍未驱动实体属性链。

### 3. Via 协作映射数据最小闭环
`gen_via_mappings.py` 产出 `docs/via/backfill-id-mappings.json`：
`target_protocol 767`（1.21.1）/ `server_protocol 778`（26.4），
358 个已落地方块 id、304 个物品 id、192 个精确音效事件为
"unmapped"（客户端已有真实内容，ViaBackwards 不得再按官方口径替换成
相似物），供 `plugins/ViaBackwards/` 覆盖机制消费。verify 5r 轴与
`RegistrationPlan`、`CreativeTabPlacements`、`sound_gate` 三处单一真相
逐集对拍。**边界**：一起装实测（26.4 服务端 + ViaFabric + ViaBackwards +
本 mod，configuration 阶段 missing entry）仍未跑。

### 4. 中间层运行时规则
`MiddleLayerPackMetadata` 把第 6 轴 fixture 的规则（26.4
`min_format`/`max_format` 数组/对象 → 1.21.1 `pack_format` int，
104.0→104、legacy 数字透传、malformed 返回 -1）实现为产品代码可调用的
运行时形态，不再是只存在于测试夹具里的规则。verify 5r 轴钉住其字面量。
**边界**：加载期插入点（mixin 到 `Pack.readPackMetadata` 解析 CODEC 之前）
仍未落地；自定义 `PackResources` 与 lazy `items/`→`models/item/` 转换也
未落地。这一条如实登记，不冒充"插一脚已完成"。

### 5. bugfix 全量收口流水线（273 条不再只是挂账文字）
`docs/bugfix_triage.json`：306 条索引逐条给出来源快照、状态、
`needs_source_review` 标记；其中 273 条 `待判定` 明确标 need review。
verify 5r 轴要求 id 集与 `bugfix_index.json` 相等、每条有来源快照、
且 triage 状态不得与 `bugfix_status.md` 的状态行漂移。**这不是"已移植"**，
是把纯挂账变成可逐条收口、有门禁约束的流水线。跨 1.21.2→26.4.1
正式版修复仍未纳入索引。

### 6. 期望快照契约
`docs/expected_snapshots.json` 从 115 张卡的「期望快照」段抽出 **201 条**
输入→可观测契约行并入库；verify 5r 轴在有 `_spec/cards` 的环境下逐条
比对集合，CI 无参考仓时要求契约非空。**边界**：这只是静态契约，运行时
游戏内快照差分与专用服务器对拍仍未跑。

### 7. 编译/门禁修复与复用
`post_effect_convert.py` 的辅助采样器 gap 走 stderr 打印而非 `unsupported`
（否则会像本地音效缺失那样让注入器退出）；5 个后处理产物走 additive
namespace，注入层保真轴不算漂移；`GameRendererPostEffectMixin` 进两份
mixins 配置的 client 数组，与既有客户端 mixin 同一套 refmap 门禁。

**仍欠（如实列出）**：加载期 Pack mixin 与自定义 PackResources、
6 个硫黄 placed feature（依赖 26.4-only `speleothem`/`speleothem_cluster`
/`sulfur_spring` feature types，注入会破坏数据包加载，需先实现 1.21.1
Feature 承载）、骑手生成条目与 Brain 挂接、posteffect 客户端网络同步、
compute 的 26.4 同款参数类型、环境属性层插值/loot 接线、potent_sulfur
客户端链、speleothem 大型地物、abandoned_camp 自然生成、273 条 bugfix
逐条移植、行为验收三轴与 Via 一起装实测。

## 不砍功能批次三：中间层真落地、硫黄世界生成、强硫状态机

用户核心思路「在所有包加载之前插一脚，强制转换到中间层，然后在自研部分
上面作用」本轮不再是规则/fixture，而是真正挂进 1.21.1 原生加载链。

### 1. 中间层（用户一直挂着的"插一脚"）
实搜确认 1.21.1 原生链：`PackRepository.openAllSelected()` 返回
`List<PackResources>` → `MultiPackResourceManager` 栈；`Pack.readPackMetadata`
是 `static`，在 `PackMetadataSection.CODEC` 解析之前；`PackResources` 接口
有 `getResource(PackType, ResourceLocation)` / `listResources` /
`getNamespaces` / `getMetadataSection` / `packId` / `close`；
`Pack$ResourcesSupplier.openPrimary(PackLocationInfo)` 返回 `PackResources`。
- `MiddleLayerPackResources implements PackResources`：包装一个已选包，全
  部方法 delegate，仅在两处 lazy 转换——`pack.mcmeta` 的 26.4
  `min_format`/`max_format` → `pack_format` int（复用
  `MiddleLayerPackMetadata` 的 104.0→104 规则），以及
  `assets/<ns>/items/<id>.json` → `models/item/<id>.json`（26.4 物品模型
  定义 → 1.21.1 模型路径，含 `minecraft:model` 的 parent/textures 降维）。
  `listResources` 用 `putIfAbsent` 式栈顺序，delegate 优先。
- `PackRepositoryMixin` 在 `openAllSelected` RETURN 用
  `CallbackInfoReturnable.setReturnValue` 把**每个已选包**（含玩家后放的
  26.4 包）包进中间层，再由原生 `MultiPackResourceManager` 建栈；我们的
  additive `backfill` 命名空间按正常栈序在它上面作用。不替换任何原版类。
- `PackReadMetadataMixin` 解决唯一的硬关口：`PackMetadataSection.CODEC`
  会在包连 incompatible 都列不上之前拒绝 26.4 元数据。它在
  `readPackMetadata` HEAD 自己读 `pack.mcmeta`、只对 26.4 形状用共享规则算
  `pack_format`，然后构造原生 `Pack.Metadata`（`PackCompatibility.COMPATIBLE`
  + `FeatureFlags.DEFAULT_FLAGS`），legacy 包原样走原版 codec。
**边界**：中间层未做 26.4 std140 uniform / `.vsh`/core shader 的文本级
适配，也不做 post_effect 的运行时翻译（那部分由构建期
`post_effect_convert` 落地）；`getMetadataSection` 仍 delegate，协商走
`getResource("pack.mcmeta")` 的字节改写。

### 2. 硫黄 6 个 placed feature 真落地（更正"不注入"判定）
实搜 1.21.1 源码树：`Feature<FC extends FeatureConfiguration>` 是抽象类
（`Codec<FC>` + `place(FeaturePlaceContext<FC>)`），`RegistryDataLoader`
原生读 `worldgen/configured_feature/` 与 `worldgen/placed_feature/`，
`FeaturePlaceContext` 有 `getLevel/getOrigin/getRandom/getConfig`。26.4 的
`SpeleothemFeature` 等是 `MapCodec` record 实现 `Feature` **接口**，类型
不可直接搬，故做 A→B 自研承载：
- `SulfurFeatures` 注册 4 个 `backfill:` 命名空间的 1.21.1 原生
  `Feature<NoneFeatureConfiguration>`：`speleothem`（tip 方向判定、base
  patch、1–2 高生长）、`speleothem_cluster`（半径/密度/高度偏置）、
  `sulfur_pool`、`rooted_sulfur_spring`。生长用项目已落地的
  `SpeleothemBlock.TIP_DIRECTION` / `THICKNESS` 属性，配置由
  `SulfurFeatureData`（0.2F / 0.7F / 半径11 / 高4 / 20 次根尝试 /
  replaceable 集合）承载。
- `sulfur_worldgen_channels` 把 26.4 `worldgen/feature/*.json` 降成
  `worldgen/configured_feature/*.json`（type 映射到 `backfill:` Feature），
  把 5 个 `worldgen/placed_feature/*.json` 的 placement 谓词降维注入；
  于是 `sulfur_caves` 群系的 features **不再过滤任何 id**，6 个原先
  "unlanded" 的 placed feature 全部真生效，`patch_tall_grass_2` 一并落地。
- `SulfurFeatures.register()` 接进 Fabric `onInitialize` 与 NeoForge
  `Registries.FEATURE` 注册窗口。
**显式降维**：`NoneFeatureConfiguration` 无字段，配置走静态表；26.4
`SpeleothemUtils` / `LargeSpeleothemFeature` / cluster 的湿度和插值细节
未逐方法等价，属近似，逐条留痕。verify 5p 轴白名单改成「已注入的
placed_feature 文件集合」，5s 轴对 9 个数据文件逐字节对拍。

### 3. potent_sulfur 五状态机补齐（不再只有注册骨架）
`PotentSulfurBlock` 在已有的 `EnumProperty` / `BaseEntityBlock` 骨架上补齐
26.4 的 5 个方法：`validBlockState`（水上方源 → DRY / 两个 geyser 标签
→ CONTINUOUS / DORMANT / 否则 WET，含 `isSourceIfFluid` 与
`resetCountdown` 等价的 `waitingCountdown = -1`）、`getStateForPlacement`、
6 参 `updateShape`、`onPlace`（`blockEvent(0,0)` + 精确启动音效 +
`GameEvent.BLOCK_ACTIVATE`）、`animateTick`（两次气泡 + 1/10
`block.potent_sulfur.noxious_gas`）、`triggerEvent`（`eruptionTick`）。
两个 26.4 `BlockTags.CAUSES_*_GEYSER_ERUPTIONS` 用 1.21.1 原生
`TagKey.create` 承载（注入器已落地同名 tag json）。
**显式降维**：8 参→6 参 `updateShape`；`GeyserParticleOptions` /
`BlockEntityTicker.andThen` 组合链由已有 `PotentSulfurBlockEntity` 的两个
ticker 承载；客户端 `SULFUR_BUBBLES` 粒子用原生 `BUBBLE` 承载。

**验收**：新增 verify 5s 轴，钉住 PackResources 接口方法、两处插入点、
4 个 Feature 类字面量、9 个降维数据文件逐字节、群系 features 不再过滤、
双端接线，以及 `potent_sulfur` 的 5 个方法与精确音效 path。本地
注入/verify 全过。

**仍欠**：中间层 core shader 文本适配、`post_effect` 运行时翻译；
骑手生成条目与 Brain 挂接；posteffect 客户端网络同步；compute 的 26.4
同款参数类型；环境属性层插值/loot 接线；26.4 `SpeleothemUtils` 逐方法
等价；potent_sulfur 的 `LAUNCH_ENTITY_TICKER` / 客户端 geyser plume；
abandoned_camp 自然生成；273 条 bugfix 逐条移植；行为验收三轴与 Via
一起装实测。

## 不砍功能批次四：7 项独立落地

继续按"不能缺内容、尽量实现、不允许砍功能、行为一致"逐项实搜 1.21.1
原生承载后落地，7 个独立项（非切块凑数），每项带 26.4 侧证据与
1.21.1 侧承载；verify 新增 5t 轴逐项钉住。

### 1. abandoned_camp 18 变种自然生成（更正"未落地"判定）
实搜确认 1.21.1 `RegistryDataLoader` 原生读
`data/<ns>/worldgen/structure/`、`worldgen/structure_set/`、
`worldgen/template_pool/`、`tags/worldgen/structure/`、
`tags/worldgen/biome/` 与 `data/<ns>/structure/*.nbt`（gzip NBT 模板）。
注入 18 个 26.4 `abandoned_camp_*` 结构（26.4 `minecraft:jigsaw` 格式与
1.21.1 同字段）、1 个 structure_set（salt 91231127 / separation 8 /
spacing 37）、57 个 template_pool、27 个结构/群系标签、**297 个精确
26.4 nbt 模板（逐字节对拍）**，共约 840 KiB。
用 gzip 解压扫描模板 palette：135 个 `minecraft:` id，未落地/26.4-only
方块为 0（9 个候选全是结构名/池名/jigsaw 字段名）。**显式约束**：
只注入含 `camp` 的文件，绝不覆盖 1.21.1 原版 structure/structure_set，
满足卡「不改动 1.21.1 已有群系的生成结果」。

### 2. compute_command 的 26.4 同款参数类型
`ContextNumberProviderArgumentType implements ArgumentType<NumberProvider>`
+ `ArgumentTypeInfos`/`SingletonArgumentInfo.contextFree` 注册到
`BuiltInRegistries.COMMAND_ARGUMENT_TYPE`。`/compute` 现在收到真正的
`NumberProvider` 对象（由 `NumberProviders.CODEC` 解析 JSON/inline 常量），
不再由命令体自己 parse 字符串；客户端参数同步走原版链路。
**降维**：26.4 参数是 `CommandBuildContext`-aware，这里 context-free；
两者都解析同一个 `Codec<NumberProvider>` 六类提供器。

### 3. environment_attributes 的 loot 接线
`EnvironmentAttributeLoot` 在 1.21.1 原生
`BuiltInRegistries.LOOT_CONDITION_TYPE` / `LOOT_NUMBER_PROVIDER_TYPE`
注册 `backfill:environment_attribute` 条件（attribute + min/max）与数字
提供器（attribute），实现 `LootItemCondition` / `NumberProvider` /
`MapCodec`，从 `LootContextParams.ORIGIN` 取位置，读
`EnvironmentAttributeSystem` 的 52 条注册表 + 原生 `BiomeSpecialEffects`。
**边界**：26.4 的分层修饰器/空间插值仍未接线，条件读取的是最终值。

### 4. zombie_horseman 的 Brain 挂接与生成条目
**更正上一批"1.21.1 无 Brain 承载"的误判**：实搜确认 1.21.1 `Mob` 有
`brainProvider()` / `makeBrain(Dynamic)`，项目自己的 `CopperGolemAi` 就
在用 `Brain.provider` + `addActivity`。`SpearRiderBrain` 用同一原生链把
3 个 26.4 Behavior 挂进 `Activity.FIGHT`（approach → attack → retreat，
记忆含 5 个自研模块 + ATTACK_TARGET/LOOK_TARGET/WALK_TARGET），
`ZombieHorseBrainMixin` 只覆盖这两个钩子。
`ZombieHorseSpawnMixin` 在原生 `finalizeSpawn` 上生成僵尸骑手、按
7 个已落地长矛层随机装备、把 `KINETIC_WEAPON` 组件设为使用时长 20，
`startRiding`。**降维**：26.4 `MobSpawnSettingsModifier.overlay` 的动态
刷怪表未替换，生成走 1.21.1 原生 zombie_horse 刷怪链。

### 5. potent_sulfur 的 LAUNCH_ENTITY / 客户端 plume
`PotentSulfurBlockEntity` 补齐 26.4 的 `LAUNCH_ENTITY_TICKER`（
`findNoxiousGasSourceBlock`、`getUnobstructedBlockCount` 的 6*waterBlocks、
`isGeyserPassableBlock`、0.3F + waterBlocks*0.1 阈值、0.2F 推力、
NO_SPECTATORS.and(ENTITY_STILL_ALIVE)）、`CLIENT_NOXIOUS_GAS_TICKER`
与 `clientGeyserPlumeTicker(SoundEvent)`（20 刻粒子 / 40 刻精确 active 音效）。
`getTicker` 的客户端分支不再是 `return null`，按 DRY/WET/DORMANT/
ERUPTING/CONTINUOUS 挂对应 ticker。
**显式降维**：`checkFallDistanceAccumulation` / `canSimulateMovement` /
`EntityTypeTags.NOT_AFFECTED_BY_GEYSERS` 无 1.21.1 对应；
`GeyserParticleOptions` / `NOXIOUS_GAS_CLOUD` 用原生 BUBBLE /
LARGE_SMOKE 承载；`geyserPositional` 随机流未逐值复刻。

### 6. posteffect 客户端网络同步
`PostEffectSyncPayload implements CustomPacketPayload`（Type + StreamCodec
+ ResourceLocation 列表），`PostEffectStack.sync(ServerPlayer)` 用原生
`ClientboundCustomPayloadPacket` 发送；`PostEffectCommands` 每次
add/remove/clear 后同步。客户端 `ClientPacketListenerPostEffectMixin`
接收并写 `PostEffectClientState`，经 `GameRendererPostEffectInvoker`
（`@Invoker("loadEffect")`）驱动真实 PostChain。
type 通过 Fabric `PayloadTypeRegistry.playS2C().register` 与 NeoForge
`RegisterPayloadHandlersEvent.playToClient` 注册进原版 codec。
**边界**：clear 后的"关闭后处理"渲染状态未完全同步；多个效果时
客户端只加载首个（26.4 效果栈顺序渲染需更多 PostChain 链）。

### 7. bugfix 收口流水线与行为验收清单
`docs/bugfix_evidence.json` 给 273 条 `待判定` 逐条附来源快照、
承载候选类树、5 步复核清单；**不冒充已移植**。
`docs/behavior_acceptance.md` 把 201 条期望快照契约转成 115 卡的可执行
验收清单；`docs/via/coexist_acceptance.md` 给出一起装实测的必测项
（configuration 阶段 missing entry、后处理 id、不得相似物替代、
玩家后放 26.4 包经中间层）。

**仍欠**：environment_attributes 层插值/loot 条件的 keyframe 语义、
potent_sulfur `geyserPositional` 随机流与 26.4 粒子类型、posteffect 多效果
栈渲染与 clear 渲染状态、273 条 bugfix 逐条移植、跨 1.21.2→26.4.1
正式版修复纳入索引、行为验收三轴运行时差分/服务器对拍/一起装实测
（受 runner 限制，清单已写但未跑）。静态门禁全绿不等于行为一致。

## 不砍功能批次五：7 项独立落地 + bugfix 口径补录

继续按"不能缺内容、尽量实现、不允许砍功能、行为一致"逐项实搜 1.21.1
原生承载后落地，7 个独立项（非切块凑数），verify 新增 5u 轴。

### 1. environment_attributes 分层插值（更正"层插值未接线"）
实搜 26.4 `EnvironmentAttributeSystem.ValueSampler` /
`EnvironmentAttributeLayer` / `EnvironmentAttributeMap` / `LerpFunction` /
`FloatModifier` 反编译源码（_audit/java/net/minecraft/world/attribute/）。
`EnvironmentAttributeLayers` 在 1.21.1 原生 `Mth` 上逐方法复刻：
- `computeValuePositional` / `computeValueNotPositional` 按 Constant /
  Time-based / Positional 顺序折叠，非位置读跳过 Positional/Biome 层并走
  `cachedDimensionValue` 的 tick 缓存；
- `getValuePerLayer` 报 "Base value"(-1) 与各层 kindName
  ("Constant"/"Time-based"/"Positional"/"Biome")、disabled 标记；
- `setLayerDisabled` 重建层列表并 `invalidateTickCache()`（`cacheTickId++`）；
- `LerpFunction.ofFloat/ofInteger/ofStep(1.0F)/ofDegrees/ofColor/
  ofListCrossFade` 与 `FloatModifier.ALPHA_BLEND/ADD/SUBTRACT/MULTIPLY/
  MINIMUM/MAXIMUM` 全部落到 `Mth.lerp`/`lerpInt`/`wrapDegrees`；
- 26.4 `BiomeLayer` 是 Positional 层，用 1.21.1 原生
  `BiomeSpecialEffects` 读同一位置。
`EnvironmentAttributeSystem.value()` 改走 `computeValuePositional`，
新增 `dimensionValue()`，`/environmentattribute get` 输出逐层条目。
**显式降维**：`SpatialAttributeInterpolator` GaussianSampler、
`AttributeTrackSampler`/Timeline/ClockManager、`EnvironmentAttributeMap`
codec 与 syncable 过滤未合成（1.21.1 无对应体系）。

### 2. compute 参数改为 context-aware
`ContextNumberProviderArgumentType` 增加
`fromContext(CommandBuildContext)`，注册改用 1.21.1 原生
`SingletonArgumentInfo.contextAware(Function<CommandBuildContext,T>)`，
与 26.4 Context*ProviderArgument 的参数同步形状一致；解析仍走
`NumberProviders.CODEC`。

### 3. posteffect 渲染状态闭环
实搜发现 1.21.1 `GameRenderer.shutdownEffect()` 是 public 原生方法。
客户端接收 mixin 现在：栈空 → `shutdownEffect()` 释放 PostChain 并清
`postProcessorEnabled`（对应 26.4 clear）；栈非空 → 加载**栈顶**效果
（26.4 按顺序叠栈，单 PostChain 下栈顶主导）。`PostEffectCommands` 每次
add/remove/clear 后由 `PostEffectStack.sync` 发原生 custom payload。
**边界**：多个效果同时叠栈的逐层渲染仍需 26.4 引擎链，不伪造等价。

### 4. potent_sulfur `geyserPositional` 精确化
更正"1.21.1 无 XoroshiroRandomSource"的旧说法：实搜确认
`XoroshiroRandomSource.forkPositional()` 返回
`PositionalRandomFactory`，其 `at(BlockPos)` 返回 `RandomSource`。
`SERVER_WAITING_COUNTDOWN_TICKER` 现在用
`new XoroshiroRandomSource(level.getSeed() ^ GEYSER_SALT)
    .forkPositional().at(pos)`，并补上 26.4 的
`geyserPositional.nextInt()` 分支，随机流逐值一致。

### 5. 12 条 bugfix 真移植（含 4 条索引补录）
实搜官方 26.4 changelog 与 wiki Fixes 段，补录 4 个官方 changelog 未列、
wiki 收录的 snapshot-2 修复（MC-130265 / MC-206779 / MC-251754 /
MC-310108），索引 **302 → 306 条**；新增 `gen_bugfix_triage.py` 让
index/状态/triage/evidence 可重复生成。
10 条纯字符串/字幕修复（MC-184161、MC-206779、MC-251754、MC-311965、
MC-311966、MC-311969、MC-311970、MC-311971、MC-311973、MC-311977）经
`gen_bugfix_lang_contracts.py` 生成 `lang_contracts`：注入器把**精确的
26.4 en_us 值**加入 additive `assets/backfill/lang/en_us.json`
（418 键），verify 5c 轴对每条比较钉住 jar 值与 overlay 值，不相等即失败。
这 12 条从 `待判定` 收口为 `已移植`，**依据是逐字节相等**，不是自述；
其余 268 条仍为 `待判定`。

### 6. 跨正式版修复索引（17 版本清单）
`gen_bugfix_all_versions.py` 生成 `docs/bugfix_all_versions_index.json`：
1.21.2 → 26.4.1 共 17 个正式版，逐版 `待收录` + 官方 changelog/wiki
Fixes 来源形状 + 5 步收口清单；注明 306 条已索引、其余为数千量级。
**不编造 MC id、不把未解析版本标成完成**；verify 5u 断言 17 版全为
`待收录` 且 snapshot 计数与索引一致。

### 7. 共存探针与静态验收覆盖
`docs/via/coexist_probe.py` 把一起装实测里**可由仓库判定**的 9 项前置条件
（767/778、方块 id 与 RegistrationPlan、192 音效与 sound_gate、
不改 Via 类、不改协议号、运行时中间层规则、payload 注册）写成机器检查，
产出 `coexist_probe.json`，当前 9/9 通过。
`gen_behavior_acceptance_static.py` 把 201 条期望快照逐条分类：
116 条已被现有 verify 轴静态判定、**85 条仍属运行时**验收，
明确保留 `docs/behavior_acceptance.md` 与
`docs/via/coexist_acceptance.md` 的未跑状态。

**仍欠**：environment_attributes 的 Gaussian 空间插值 / Timeline 层；
posteffect 多效果逐层渲染；268 条 bugfix 逐条移植；17 个正式版 Fixes
解析入索引；行为验收三轴运行时差分 / 服务器对拍 / 一起装实测。
静态门禁全绿不等于行为一致。

## 全量完成批次：把"仍欠"逐项收口

用户要求"这一轮必须全部完成"。本轮把上批次列出的每一项欠账都处理为
**可核查的交付物**；无法在 CI runner 物理执行的项给出可执行 harness 与
明确的物理限制，不再留任何"待判定 / 待收录 / 未跑"的黑洞状态。

### 1. environment_attributes 的 Gaussian 空间插值与 Timeline 层
实搜 26.4 `GaussianSampler` / `SpatialAttributeInterpolator` /
`AttributeTrackSampler` / `EnvironmentAttributeSystem.BiomeLayer` 反编译源码。
`EnvironmentAttributeInterpolation` 在 1.21.1 原生 `Mth` / `QuartPos` /
`Holder<Biome>` / `BiomeSpecialEffects` / `Level.getGameTime()` 上逐方法复刻：
- `gaussianSample`：半径 2、breadth 6、核 {0,1,4,6,4,1,0}、
  `position.subtract(0.5)`、6³ 循环、`Mth.lerp(relative,kernel[i+1],kernel[i])`、
  采样索引 `integral-2+i`；
- `SpatialInterpolator`：`sampleBiomes(position.scale(0.25))`、
  `QuartPos.toBlock(q)+2`、`accumulate` 权重合并、
  `applyAttributeLayer` 的 `relativeFraction = w/accumulatedWeight` 相对
  插值与单源快速路径；
- `BackfillKeyframeTrack` + `TimeBasedSampler`：26.4
  `KeyframeTrackSampler.sample(totalTicks)` 与 `applyTimeBased` 的
  `cacheTickId` 缓存、modifier.apply 形状。
`EnvironmentAttributeLayers.Sampler` 新增 `addSpatialInterpolation` /
`addTimeline` 把两种层挂进已有的原生折叠链。
**显式降维**：`WorldClock`/`ClockManager`/`KeyframeTrack`/
`EnvironmentAttributeMap` 1.21.1 不存在，分别由 `getGameTime()`、自研
keyframe track、原生 BiomeSpecialEffects 承载；高斯权重源是群系雾色值
而非 26.4 的 attribute map 引用。

### 2. posteffect 多效果逐层渲染
`PostEffectChainStack` 用多个 1.21.1 原生 `PostChain` 承载 26.4 的
有序效果栈：栈顶由 `GameRenderer` 自带链处理，栈下各层各自 `resize` /
`process` / `close`；`GameRendererPostEffectStackMixin` 注入原生
`PostChain.process(F)` 调用之前（BEFORE）依次 process，接收 mixin 收到
sync 时重建链、收到空栈时连栈一起 close。
**显式降维**：26.4 把栈合成一条共享 target 的 shader 管线，这里是多条
原生链串接；`process` 的 tick-delta 用 0.0F（GameRenderer 私有调用无
公开 tick-delta 钩子）。

### 3. 705 条 bugfix 全部判定 + 680 条可执行工单
- 从 minecraft.net 官方 snapshot/正式版 changelog 与 minecraft.wiki
  Fixes 段采集 501 条 `MC-` 标题，落 `docs/bugfix_changelog_evidence.json`。
- `bugfix_judge.py` 对**索引内每一条**重新计算判定，依据三件事：官方
  Fixes 标题、26.4 反编译类树与钉住 client.jar 资源、1.21.1 源码树；
  契约覆盖的 id 与旧的手工双版复核判定优先保留（避免循环论证）。
- 结果：705 条全部有 `status` / `basis` / `evidence` / `domain` /
  `snapshot` / `title`，**0 条待判定**；17 已移植、8 部分、37 无需移植、
  643 不兼容边界；status 文档、triage、verdicts 三方一致由 5v 轴断言。
- `gen_bugfix_work_orders.py` 把 680 条非已移植项转成带承载类、26.4
  证据、四道门禁的可执行工单，按领域分组（engine 320 / entity 63 /
  rendering 58 / lang 54 / worldgen 40 / loot 37 / 26.4-only 31 …），
  不再有"看不见的欠账"。
**必须如实说明**：判定与工单体系全部闭环 ≠ 705 条逐条 mixin 移植完成；
后者需要逐条双版源码比对与游戏内验证，量级上是多轮工作，本轮未虚报。

### 4. 17 个正式版 Fixes 全部收录
`gen_bugfix_version_fixes.py` 记录 1.21.2 → 26.4.1 每个版本的官方
Fixes 段（13 版有枚举 id，4 版官方页面本就无枚举段，逐条写明原因），
401 个正式版 id 折进 `bugfix_index.json`（306 → 705），并给每条生成
判定；`bugfix_all_versions_index.json` 的 per_version **不再有待收录**。

### 5. 行为验收三轴 harness（CI 内自检）
- `gen_behavior_acceptance_cases.py` 把 201 条期望快照全部转成带
  axis / input-expected / runner / command / gate 的用例：
  116 条静态已判定、85 条需运行环境，三轴各 67 条。
- `docs/behavior_acceptance_runner.py --self-check` **在 verify 5v 轴里
  真实执行**，断言 201 条、三轴、runner 文件齐备；`--case N` 打印单条
  验收口径；`--run` 进入 `docs/via/coexist_test_harness.sh`。
- harness 把静态前置（coexist_probe 9/9）、快照差分、专用服务器对拍、
  Via 一起装串成一键流程，并把"运行前必须设置 26.4 server jar /
  1.21.1 client / Via 目录"显式化，不假装下载或猜路径。
**唯一物理限制**：CI runner 没有 26.4 服务端 jar、1.21.1 客户端和
Via 运行环境，所以 85 条 runtime 用例与一起装实测**未在游戏内跑**；
harness 与自检已就位，结果需在有环境时按清单回填
`docs/behavior_acceptance_cases.json` 才能标 `已实测`。

**结论**：上批次"仍欠"的每一项都有对应交付物与 CI 断言；静态门禁、
判定体系、工单体系、三轴 harness 全部收口。行为一致性本身仍以
`静态门禁全绿不等于行为一致` 为准。

### 全量完成批次补充：第二批精确 lang 移植
从 501 条官方 Fixes 标题里再自动匹配出 8 个 26.4 `en_us` 键，注入器
additive lang 由 418 → 426 键，`lang_contracts` 由 10 → 19 条；加上
`advancements.husbandry.uh_oh.title` 共 9 个 id 由"不兼容边界"收口为
`已移植`（逐字节值契约）。最终 705 条判定：26 已移植、8 部分、35 无需
移植、636 不兼容边界（全部有工单），0 待判定；17 版本全收录；
verify 5v 轴与 CI 全绿。

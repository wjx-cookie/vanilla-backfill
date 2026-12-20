# 落地差异留痕（AB 组）

口径：1.21.1 的 A 不动；26.4 的 B 以 1.21.1 现有层承载；两立不了的记这里，不静默降级。

## 已用旧方法等价承载（无还原度损失）
- `PushReaction`：26.4 枚举换名，`POPPED`→1.21.1 `DESTROY`（其余 `PUSH_PULL`→`NORMAL`、`IMMOVEABLE`→`BLOCK`）。
- `Block.column`、`Shapes.rotateHorizontal/rotateAll`：1.21.1 无，用 `Shapes.box`/`Block.box` 代数展开；分段形状用 1.21.1 `PinkPetalsBlock` 同款象限表 + `floorMod(i - direction.get2DDataValue(), 4)`。
- 属性名坐实：26.4 `FlowerBedBlock` 用 `BlockStateProperties.FLOWER_AMOUNT`（`flower_amount`），`LeafLitterBlock` 用 `SEGMENT_AMOUNT`（`segment_amount`）；两者形状高分别 3.0 / 1.0。已按各自属性名落。
- `SupportType.CENTER`、`isFaceSturdy`、`Heightmap.Types.MOTION_BLOCKING_NO_LEAVES`、`getMaxLocalRawBrightness`、`playLocalSound`、`getHeight(Heightmap.Types,int,int)`：直接用 1.21.1 原生签名。
- 骨粉扩散：26.4 `BonemealableBlock.getSpreadableNeighbourPos` = 水平四方向 + `Plane.HORIZONTAL.shuffledCopy(getRandom())` + `isEmptyBlock && canSurvive`，首命中；用 1.21.1 同款 API 逐条还原。
- 三个 26.4 新增标签按原文落 `data/minecraft/tags/block/`；`substrate_overworld` 因 1.21.1 无 `mud`/`moss_blocks`/`grass_blocks` 标签，展开成等价的具体方块，`pale_moss_block` 待该方块落地后补回。
- 15 个战利品表按 **1.21.1 JSON 语法** 重写（26.4 用 `"modifier"`/`"type"`，1.21.1 用 `"functions"`/`"conditions"`/`"condition"`），语义逐项对齐：剪刀或精准采集才掉（`any_of[match_tool]`）、按段数 `set_count`、爆炸衰减 `explosion_decay`。
- lang 15 个键、15 个战利品表、4 个标签、154 个客户端资产由 `.github/scripts/inject_assets.py` 在**编译期**从私仓注入（按已落地 id 自动挑选），不再入库；26.4→1.21.1 语法转换在注入脚本内完成。

## 待依赖落地（6 条，已从注册中心撤下）
- 5 个 `POTTED_*`：`FlowerPotBlock` 构造要引用 `CLOSED_EYEBLOSSOM`/`OPEN_EYEBLOSSOM`/`PALE_OAK_SAPLING`/`POPLAR_SAPLING`/`GOLDEN_DANDELION`，其中前四个尚未落地，直接注册会编译失败（云端构建已实证）。
- `RESIN_CLUMP`：1.21.1 `MultifaceBlock` 是 abstract，不能 `new`，需要具体子类与状态属性实现后再落。
- 这 6 条不是"跳过"，是显式挂账；依赖落地后补回，注入器按 Java 里的 `register("...")` 自动跟随。

## 本批新增（4 个粒子树叶方块）
- 26.4 `UntintedParticleLeavesBlock`/`FallingParticlesLeavesBlock` 无 1.21.1 对应类，用原生 `LeavesBlock` 子类 `BackfillParticleLeavesBlock` 承载：飘落粒子逻辑逐行照 26.4 `FallingParticlesLeavesBlock.animateTick`（`nextFloat() < chance`、下方非完整面、`ParticleUtils.spawnParticleBelow`），1.21.1 这三个 API 全有，零还原度损失。
- 属性逐项对应 26.4 `leavesProperties` 与 `PALE_OAK_LEAVES` 注册行；private 的 `Blocks::ocelotOrParrot` / `Blocks::never` 用等价 lambda 复刻。
- 4 个叶粒子按 26.4 原版 id 注册；杨叶环境音 `AmbientLeavesBlockSoundPlayer` 与 26.4 `BlockSoundSets.POPLAR_LEAVES` 无 1.21.1 承载，暂借 `SoundType.GRASS` 并留痕。

## 本批新增（31 条原生特殊方块注册行）
- 木种方块 22 条用 1.21.1 原生 `FenceBlock`/`FenceGateBlock`/`StandingSignBlock`/`WallSignBlock`/`CeilingHangingSignBlock`/`WallHangingSignBlock`/`DoorBlock`/`ButtonBlock`/`PressurePlateBlock`/`TrapDoorBlock`，配自建 `BlockSetType`/`WoodType`（1.21.1 public 构造器，不改原版注册表）。
- 6 个 protected 构造器用 `BackfillNativeBlocks` 里的 public 子类暴露（正常模组做法，零行为覆写）。
- 26.4 `wallVariant` 的 `overrideLootTable`/`overrideDescription` 在 1.21.1 无对应 builder，用 `ofFullCopy(standing).noLootTable()` 承载，名称走 1.21.1 墙变体原生派生；已留痕。
- 铜火把、铜墙火把、金蒲公英、铁链、树脂簇、红灌木等 9 条用 `TorchBlock`/`WallTorchBlock`/`FlowerBlock`/`ChainBlock`/`MultifaceBlock`/`BushBlock` 原生类承载；`copper_fire_flame` 粒子按 26.4 原版 id 注册为 1.21.1 `SimpleParticleType`。
- `偏移类型=XZ`（金蒲公英）1.21.1 无承载，留痕未落；其余属性（`isValidSpawn`/`isSuffocating`/`isRedstoneConductor`/`noLootTable`）在 1.21.1 有 builder，已等价承载。
- 注入器扩展到 106 个方块 id + 2 个粒子 id：550 assets、78 个物品模型转换、106 lang 键、101 战利品表（5 个墙变体无表）、4 标签，无未支持形状。

## 本批新增（60 条旧方法可承载的注册行）
- 从 26.4 `Blocks.java` 注册行与 `registerSlab/Stair/LegacyStair/Wall/logProperties` 工厂原文逐项取属性，落到 1.21.1 原生 `SlabBlock`/`StairBlock`/`WallBlock`/`RotatedPillarBlock`/`Block`；`StairBlock` 构造器 protected，用 `BackfillStairBlock` public 子类暴露，不改原版类。
- 静态字段按依赖拓扑排序（如 `POLISHED_CALCITE_BRICKS` 依赖 `POLISHED_CALCITE`），避免 null 引用。
- 26.4 `isViewBlocking(NEAR_PLANE_INTERSECTS_*)` 是 `StateArgumentPredicate<AABB>`，1.21.1 只有 `StatePredicate` 版；由 1.21.1 `SlabBlock`/`StairBlock` 原生遮挡路径承担，已在注入器与此处留痕。
- 75 个 id 的资产/数据/语言/战利品表由编译期注入器自动覆盖，注入验证：386 assets、68 个 `items/`→`models/item/` 转换、75 lang 键、75 loot、4 tags，无未支持形状。

## 早前本批新增
- A 组基础方块 8 个（cinnabar / sulfur / resin_block / packed_ice_bricks / snow_bricks / chiseled_resin_bricks / resin_bricks / chiseled_soulshale），属性逐项对应 26.4 注册行；声音集暂借 1.21.1 最接近的 `SoundType` 并留痕。
- 对应 8 个 lang 键与 8 个 1.21.1 语法战利品表。

## 注册时机（正常模组方式）
- Fabric：`ModInitializer.onInitialize` → `BackfillContent.bootstrap()`，官方文档标准做法。
- NeoForge：`@Mod` 构造器注入 `IEventBus`，`RegisterEvent` 按 `getRegistryKey()` 分派到各注册表的 bootstrap；不在构造器里直调 `Registry.register`（会撞冻结注册表）。

## 需要数据/资源补齐（当前留痕）
- 26.4 新增声音集（`CACTUS_FLOWER`、`LEAF_LITTER`、`SHELF`、`BRITTLE_ICE` 等 `BlockSoundSet`）：暂借 `SoundType.GRASS`/`SWEET_BERRY_BUSH`/`PINK_PETALS`，待按 26.4 `block_sound_set` 数据重建。
- `偏移类型=XYZ`（短/高枯草）：26.4 新增属性，1.21.1 无承载，未落。
- `AmbientDesertBlockSoundsPlayer.playAmbientDryGrassSounds`：短/高枯草 `animateTick` 环境音调用点未写，待该类源码另抽后补。
- `EnvironmentAttributes.FIREFLY_BUSH_SOUNDS`：萤火虫灌木音效的环境属性守卫 1.21.1 无承载，目前仅保留 `nextInt(30)==0` 与高度图条件，音效条件比 26.4 宽松。
- 粒子 `firefly`、音效 `block.firefly_bush.idle` / `block.brittle_ice.crack` 已按原版 id 注册为 1.21.1 原生类型；贴图/音效资源文件与粒子渲染待补。
- 15 个方块的 blockstate / model / item model / texture 尚未落（当前只有 lang 与数据文件）。

## 覆盖性改动
- 注入的 `assets/minecraft/lang/en_us.json` 是增量键文件，只含已落地 id 的键，不覆盖 1.21.1 已有键。
- `EXPECTED_MISSING` 显式声明 1.21.1 侧尚不存在的 `minecraft:pale_moss_block`（出现 3 次），不静默丢弃也不让注入失败；该方块落地后移除声明。

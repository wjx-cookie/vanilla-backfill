# 落地差异留痕（AB 组）

口径：1.21.1 的 A 不动；26.4 的 B 以 1.21.1 现有层承载；两立不了的记这里，不静默降级。

## 已用旧方法等价承载（无还原度损失）
- `PushReaction` 26.4 枚举换名：`POPPED`→1.21.1 `DESTROY`、`PUSH_PULL`→`NORMAL`、`PUSH`→`BLOCK`、`IGNORE_ENTITY`→`IGNORE`/`PUSH_ONLY`。语义对应，直接映射。
- `Block.column(横向, 纵起, 纵终)` 与 `Shapes.rotateHorizontal`：1.21.1 无，用 `Shapes.box`/`Block.box` 代数展开，形状逐点等价。
- 分段方块：26.4 `segment_amount` 属性用 1.21.1 `IntegerProperty.create` 自建（不用 `flower_amount`），形状算法用 1.21.1 `PinkPetalsBlock` 同款象限表 + `floorMod(i - direction.get2DDataValue(), 4)`，形状高 FlowerBed 3.0 / LeafLitter 1.0。
- `SupportType.CENTER`、`isFaceSturdy(BlockGetter, BlockPos, Direction, SupportType)`、`Heightmap.Types.MOTION_BLOCKING_NO_LEAVES`、`getMaxLocalRawBrightness`、`playLocalSound`、`getHeight(Heightmap.Types, int, int)`：`FireflyBush`/`CactusFlower` 直接用 1.21.1 原生签名。
- 骨粉扩散：26.4 `BonemealableBlock.getSpreadableNeighbourPos` 水平四方向 + `Plane.HORIZONTAL.shuffledCopy(getRandom())` + `isEmptyBlock && canSurvive`，用 1.21.1 同款 API 逐条还原。

## 需要数据/资源补齐（当前留痕）
- 26.4 新增声音集（`CACTUS_FLOWER`、`LEAF_LITTER`、`SHELF`、`BRITTLE_ICE` 等 `BlockSoundSet`）：1.21.1 只有 `SoundType` 常量，暂借 `SoundType.GRASS` 等；待按 26.4 `block_sound_set` 数据重建。
- 26.4 标签 `support_override_cactus_flower`（已建 `TagKey`）、`supports_vegetation`、`supports_dry_vegetation`：1.21.1 无，需补 `data/minecraft/tags/block/*.json`。
- `偏移类型=XYZ`（短/高枯草）：26.4 新增属性，1.21.1 无承载，未落。
- `AmbientDesertBlockSoundsPlayer.playAmbientDryGrassSounds`：短/高枯草 `animateTick` 环境音调用点未写，待该类源码另抽后补。
- `EnvironmentAttributes.FIREFLY_BUSH_SOUNDS`：萤火虫灌木音效的环境属性守卫 1.21.1 无承载，目前仅保留 `nextInt(30)==0` 与高度图条件，音效条件比 26.4 宽松。
- 26.4 粒子 `firefly`、音效 `block.firefly_bush.idle` / `block.brittle_ice.crack` 已按原版 id 注册为 1.21.1 原生类型；对应贴图/音效资源文件与粒子渲染待补。

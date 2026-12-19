# Known differences and pending assets

Recorded while landing the first native content blocks. Every item here is a
deliberate 1.21.1 expression of a 26.4 behaviour, not a silent downgrade.

## Block: minecraft:leaf_litter

- 26.4 `SegmentableBlock.SEGMENT_AMOUNT` is `IntegerProperty.create("segment_amount", 1, 4)`.
  1.21.1 only ships `flower_amount`; the mod declares `segment_amount` itself so
  block-state serialisation matches 26.4.
- 26.4 `Shapes.rotateHorizontal` and `Block.column` do not exist in 1.21.1.
  Quadrant shapes are written with native `Block.box` / `Shapes.or` /
  `singleEncompassing`, keeping the 1.0-pixel height and the
  `getCounterClockWise` accumulation order.
- 26.4 `VegetationBlock.mayPlaceOn` uses `BlockTags.SUPPORTS_VEGETATION`;
  the mod overrides `canSurvive` with the 26.4 leaf-litter rule
  (`isFaceSturdy` on the block below, `Direction.UP`).
- 26.4 `PushReaction.POPPED` has no 1.21.1 counterpart; nearest native value
  `PushReaction.DESTROY` is used.
- 26.4 `BlockSoundSets.LEAF_LITTER` has no 1.21.1 counterpart;
  `SoundType.PINK_PETALS` is used.
- No bonemeal methods: the 26.4 class does not implement them.

## Block: minecraft:bush

- 26.4 `Block.column(16.0, 0.0, 13)` becomes `Block.box(0,0,0,16,13,16)`.
- 26.4 `BonemealableBlock` carries a `BonemealSource` parameter and static
  `hasSpreadableNeighbourPos` / `findSpreadableNeighbourPos`. 1.21.1 uses the
  three-argument interface; the same horizontal-neighbour, empty-block,
  `canSurvive` algorithm is written against that signature, with a
  `RandomSource`-driven shuffle in place of `Plane.shuffledCopy`.
- `PushReaction.POPPED` -> `DESTROY`; `BlockSoundSets.GRASS` -> `SoundType.GRASS`.
- `instabreak`, `replaceable`, `ignitedByLava`, `noCollission`, `mapColor`
  are native 1.21.1 properties and are carried over unchanged.

## Block: minecraft:firefly_bush

- 26.4 `VegetationBlock` uses `BlockTags.SUPPORTS_VEGETATION`. 1.21.1 has no
  such tag; the mod declares the same `minecraft:supports_vegetation` TagKey and
  reads it in `canSurvive`. Tag contents arrive with the data stage; until then
  the survival check is empty (no placement on vanilla blocks).
- 26.4 `level.environmentAttributes().getValue(FIREFLY_BUSH_SOUNDS, pos)` has
  no 1.21.1 carrier. The transcribed default `audio/firefly_bush_sounds`
  (`false`) is read as a global switch; positional / layer variation is not
  expressible on 1.21.1 and is recorded here rather than invented.
- `ParticleTypes.FIREFLY` and `SoundEvents.FIREFLY_BUSH_IDLE` are registered as
  the same `minecraft` ids with native `SimpleParticleType` / `SoundEvent`.
  Client particle factory, particle texture and the `.ogg` sound asset are not
  in the decompiled source tree, so the ids exist but render / audio assets are
  pending.
- `PushReaction.POPPED` -> `DESTROY`; `BlockSoundSets.SWEET_BERRY_BUSH` ->
  `SoundType.SWEET_BERRY_BUSH`.
- `animateTick` constants (30, 13, 0.7, 10.0, 5.0, 1.0F) and the
  `MOTION_BLOCKING_NO_LEAVES` height check are kept verbatim, expressed with
  `Level.getHeight(Heightmap.Types, int, int)` and `getMaxLocalRawBrightness`.

## Pending, not guessed

- Client resources (blockstates, block models, item models, textures) and loot
  tables are not part of the decompiled 26.4 source tree or the extracted
  pseudocode. No model names, texture paths, drop counts or random sequences
  are invented here; these belong to the client/data stage.
- Language keys above come from `logic/text/en_us_added_keys.txt` verbatim.

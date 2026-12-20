package vanillabackfill.content.palegarden;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Card creaking_heart, block-entity side. Verified line-by-line against 26.4
 * CreakingHeartBlockEntity.java (361 lines):
 *   - serverTick order: ticksExisted++, signal update, emitter branch,
 *     ticker-- < 0 branch (20 + nextInt(5)), state update and early return on
 *     uprooted, spawn/removal of the protector;
 *   - updateCreakingState; distanceToCreaking; getCreakingProtector with the
 *     30-tick grace period; spawnProtector (5/16/8, no leaves); creakingHurt;
 *     spreadResin (BFS depth 2 / 64 nodes); emitParticles; removeProtector;
 *     isProtector; computeAnalogOutputSignal; load/save "creaking" UUID.
 * Differences carried with 1.21.1 APIs are listed in docs/known_diffs.md.
 */
public class CreakingHeartEntity extends BlockEntity {
    private static final int PLAYER_DETECTION_RANGE = 32;
    public static final int CREAKING_ROAMING_RADIUS = 32;
    private static final int DISTANCE_CREAKING_TOO_FAR = 34;
    private static final int SPAWN_RANGE_XZ = 16;
    private static final int SPAWN_RANGE_Y = 8;
    private static final int ATTEMPTS_PER_SPAWN = 5;
    private static final int UPDATE_TICKS = 20;
    private static final int UPDATE_TICKS_VARIANCE = 5;
    private static final int HURT_CALL_TOTAL_TICKS = 100;
    private static final int NUMBER_OF_HURT_CALLS = 10;
    private static final int HURT_CALL_INTERVAL = 10;
    private static final int HURT_CALL_PARTICLE_TICKS = 50;
    private static final int MAX_DEPTH = 2;
    private static final int MAX_COUNT = 64;
    private static final int TICKS_GRACE_PERIOD = 30;
    private static final Optional<CreakingMob> NO_CREAKING = Optional.empty();

    private @Nullable Either<CreakingMob, UUID> creakingInfo;
    private long ticksExisted;
    private int ticker;
    private int emitter;
    private @Nullable Vec3 emitterTarget;
    private int outputSignal;

    public CreakingHeartEntity(BlockPos pos, BlockState state) {
        super(PaleGardenBlockEntityTypes.CREAKING_HEART, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CreakingHeartEntity entity) {
        entity.ticksExisted++;
        if (level instanceof ServerLevel server) {
            int computed = entity.computeAnalogOutputSignal();
            if (entity.outputSignal != computed) {
                entity.outputSignal = computed;
                level.updateNeighbourForOutputSignal(pos, PaleGardenBlocks.get("creaking_heart"));
            }

            if (entity.emitter > 0) {
                if (entity.emitter > HURT_CALL_PARTICLE_TICKS) {
                    entity.emitParticles(server, 1, true);
                    entity.emitParticles(server, 1, false);
                }
                if (entity.emitter % HURT_CALL_INTERVAL == 0 && entity.emitterTarget != null) {
                    entity.getCreakingProtector().ifPresent(c -> entity.emitterTarget = c.getBoundingBox().getCenter());
                    Vec3 heart = Vec3.atCenterOf(pos);
                    float progress = 0.2F + 0.8F * (HURT_CALL_TOTAL_TICKS - entity.emitter) / 100.0F;
                    Vec3 soundLocation = heart.subtract(entity.emitterTarget).scale(progress).add(entity.emitterTarget);
                    BlockPos soundPos = BlockPos.containing(soundLocation);
                    float volume = entity.emitter / 2.0F / 100.0F + 0.5F;
                    server.playSound(null, soundPos, Sounds.get("block.creaking_heart.hurt"),
                            SoundSource.BLOCKS, volume, 1.0F);
                }
                entity.emitter--;
            }

            if (entity.ticker-- < 0) {
                entity.ticker = entity.level == null ? UPDATE_TICKS
                        : entity.level.getRandom().nextInt(UPDATE_TICKS_VARIANCE) + UPDATE_TICKS;
                BlockState updated = updateCreakingState(level, state, pos, entity);
                if (updated != state) {
                    level.setBlockAndUpdate(pos, updated);
                    if (updated.getValue(CreakingHeart.STATE) == CreakingHeartState.UPROOTED) return;
                }

                if (entity.creakingInfo == null) {
                    if (updated.getValue(CreakingHeart.STATE) == CreakingHeartState.AWAKE
                            && isSpawningMonsters(server)
                            && level.getDifficulty() != Difficulty.PEACEFUL) {
                        net.minecraft.world.entity.player.Player player = nearestPlayer(server, pos);
                        if (player != null) {
                            CreakingMob creaking = spawnProtector(server, entity);
                            if (creaking != null) {
                                entity.setCreakingInfo(creaking);
                                creaking.playSound(Sounds.get("entity.creaking.spawn"), 1.0F, 1.0F);
                                level.playSound(null, entity.getBlockPos(),
                                        Sounds.get("block.creaking_heart.spawn"), SoundSource.BLOCKS);
                            }
                        }
                    }
                } else {
                    Optional<CreakingMob> protector = entity.getCreakingProtector();
                    if (protector.isPresent()) {
                        CreakingMob creaking = protector.get();
                        if ((!Eyeblossom.isActiveAt(level, pos) && !creaking.isPersistenceRequired())
                                || entity.distanceToCreaking() > DISTANCE_CREAKING_TOO_FAR
                                || creaking.playerStuckInBody()) {
                            entity.removeProtector(null);
                        }
                    }
                }
            }
        }
    }

    /** 26.4 ServerLevel.isSpawningMonsters() = SPAWN_MOBS && SPAWN_MONSTERS;
     *  1.21.1 has a single RULE_DOMOBSPAWNING (known_diffs). */
    private static boolean isSpawningMonsters(ServerLevel level) {
        return level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
    }

    /** 26.4 level.getNearestPlayer(x,y,z,32.0,false) carried on players(). */
    private static @Nullable net.minecraft.world.entity.player.Player nearestPlayer(ServerLevel level, BlockPos pos) {
        net.minecraft.world.entity.player.Player best = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            double d = p.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
            if (d <= PLAYER_DETECTION_RANGE * (double) PLAYER_DETECTION_RANGE && d < bestDist) {
                best = p; bestDist = d;
            }
        }
        return best;
    }

    private static BlockState updateCreakingState(Level level, BlockState state, BlockPos pos,
            CreakingHeartEntity entity) {
        if (!CreakingHeart.hasRequiredLogs(state, level, pos) && entity.creakingInfo == null) {
            return state.setValue(CreakingHeart.STATE, CreakingHeartState.UPROOTED);
        }
        return state.setValue(CreakingHeart.STATE, Eyeblossom.isActiveAt(level, pos)
                ? CreakingHeartState.AWAKE : CreakingHeartState.DORMANT);
    }

    private double distanceToCreaking() {
        return this.getCreakingProtector()
                .map(c -> Math.sqrt(c.distanceToSqr(Vec3.atBottomCenterOf(this.getBlockPos()))))
                .orElse(0.0);
    }

    private void clearCreakingInfo() { this.creakingInfo = null; this.setChanged(); }
    public void setCreakingInfo(CreakingMob c) { this.creakingInfo = Either.left(c); this.setChanged(); }
    public void setCreakingInfo(UUID uuid) { this.creakingInfo = Either.right(uuid); this.ticksExisted = 0L; this.setChanged(); }

    private Optional<CreakingMob> getCreakingProtector() {
        if (this.creakingInfo == null) return NO_CREAKING;
        if (this.creakingInfo.left().isPresent()) {
            CreakingMob c = this.creakingInfo.left().get();
            if (!c.isRemoved()) return Optional.of(c);
            this.setCreakingInfo(c.getUUID());
        }
        if (this.level instanceof ServerLevel server && this.creakingInfo.right().isPresent()) {
            UUID uuid = this.creakingInfo.right().get();
            if (server.getEntity(uuid) instanceof CreakingMob resolved) {
                this.setCreakingInfo(resolved);
                return Optional.of(resolved);
            }
            if (this.ticksExisted >= TICKS_GRACE_PERIOD) this.clearCreakingInfo();
            return NO_CREAKING;
        }
        return NO_CREAKING;
    }

    /** 26.4 SpawnUtil.trySpawnMob(..., 5, 16, 8,
     *  ON_TOP_OF_COLLIDER_NO_LEAVES, true), reproduced with 1.21.1 APIs. */
    private static @Nullable CreakingMob spawnProtector(ServerLevel level, CreakingHeartEntity entity) {
        BlockPos origin = entity.getBlockPos();
        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos search = origin.mutable();
        for (int i = 0; i < ATTEMPTS_PER_SPAWN; i++) {
            int dx = Mth.randomBetweenInclusive(random, -SPAWN_RANGE_XZ, SPAWN_RANGE_XZ);
            int dz = Mth.randomBetweenInclusive(random, -SPAWN_RANGE_XZ, SPAWN_RANGE_XZ);
            search.setWithOffset(origin, dx, SPAWN_RANGE_Y, dz);
            if (!level.getWorldBorder().isWithinBounds(search)) continue;
            if (!moveToPossibleSpawnPosition(level, search)) continue;
            EntityType<CreakingMob> type = PaleGardenEntityTypes.CREAKING;
            if (!level.noCollision(type.getSpawnAABB(search.getX() + 0.5, search.getY(), search.getZ() + 0.5))) continue;
            CreakingMob mob = type.create(level, null, search, MobSpawnType.SPAWNER, false, false);
            if (mob == null) continue;
            if (mob.checkSpawnRules(level, MobSpawnType.SPAWNER) && mob.checkSpawnObstruction(level)) {
                level.addFreshEntityWithPassengers(mob);
                mob.playAmbientSound();
                level.gameEvent(mob, GameEvent.ENTITY_PLACE, mob.position());
                level.broadcastEntityEvent(mob, (byte) 60);
                mob.setTemporaryHome(origin);
                return mob;
            }
            mob.discard();
        }
        return null;
    }

    private static boolean moveToPossibleSpawnPosition(ServerLevel level, BlockPos.MutableBlockPos search) {
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos().set(search);
        BlockState aboveState = level.getBlockState(above);
        for (int y = SPAWN_RANGE_Y; y >= -SPAWN_RANGE_Y; y--) {
            search.move(Direction.DOWN);
            above.setWithOffset(search, Direction.UP);
            BlockState current = level.getBlockState(search);
            // 26.4 Strategy.ON_TOP_OF_COLLIDER_NO_LEAVES
            if (level.getBlockState(above).getCollisionShape(level, above).isEmpty()
                    && !current.is(net.minecraft.tags.BlockTags.LEAVES)
                    && Block.isFaceFull(current.getCollisionShape(level, search), Direction.UP)) {
                search.move(Direction.UP);
                return true;
            }
            aboveState = current;
        }
        return false;
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    public void creakingHurt() {
        Optional<CreakingMob> protector = this.getCreakingProtector();
        if (protector.isEmpty() || !(this.level instanceof ServerLevel server)) return;
        if (this.emitter <= 0) {
            this.emitParticles(server, 20, false);
            if (this.getBlockState().getValue(CreakingHeart.STATE) == CreakingHeartState.AWAKE) {
                int clumps = Mth.nextInt(this.level.getRandom(), 2, 3);
                for (int i = 0; i < clumps; i++) {
                    this.spreadResin(server).ifPresent(pos -> {
                        // 26.4 SoundEvents.RESIN.placeSound() from BlockSoundSets;
                        // 1.21.1 has no block sound set: STONE place sound is
                        // the native equivalent (known_diffs).
                        this.level.playSound(null, pos, net.minecraft.sounds.SoundEvents.STONE_PLACE,
                                SoundSource.BLOCKS, 1.0F, 1.0F);
                        this.level.gameEvent(GameEvent.BLOCK_PLACE, pos,
                                GameEvent.Context.of(this.getBlockState()));
                    });
                }
            }
            this.emitter = HURT_CALL_TOTAL_TICKS;
            this.emitterTarget = protector.get().getBoundingBox().getCenter();
        }
    }

    /** 26.4 BlockPos.breadthFirstTraversal with TraversalNodeStatus; 1.21.1
     *  uses a Predicate and cannot STOP, so a flag skips remaining nodes. */
    private Optional<BlockPos> spreadResin(ServerLevel level) {
        RandomSource random = level.getRandom();
        final BlockPos[] placed = {null};
        BlockPos.breadthFirstTraversal(this.worldPosition, MAX_DEPTH, MAX_COUNT, (pos, acceptor) -> {
            for (Direction dir : Util.shuffledCopy(Direction.values(), random)) {
                BlockPos neighbour = pos.relative(dir);
                if (level.getBlockState(neighbour).is(PaleGardenTags.PALE_OAK_LOGS)) acceptor.accept(neighbour);
            }
        }, pos -> {
            if (placed[0] != null) return false;
            if (!level.getBlockState(pos).is(PaleGardenTags.PALE_OAK_LOGS)) return true;
            for (Direction dir : Util.shuffledCopy(Direction.values(), random)) {
                BlockPos neighbour = pos.relative(dir);
                BlockState neighbourState = level.getBlockState(neighbour);
                Direction opposite = dir.getOpposite();
                if (neighbourState.isAir()) {
                    neighbourState = PaleGardenBlocks.get("resin_clump").defaultBlockState();
                } else if (neighbourState.is(Blocks.WATER) && neighbourState.getFluidState().isSource()) {
                    neighbourState = PaleGardenBlocks.get("resin_clump").defaultBlockState()
                            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true);
                }
                if (neighbourState.is(PaleGardenBlocks.get("resin_clump"))
                        && !MultifaceBlock.hasFace(neighbourState, opposite)) {
                    level.setBlockAndUpdate(neighbour,
                            neighbourState.setValue(MultifaceBlock.getFaceProperty(opposite), true));
                    placed[0] = neighbour;
                    return false;
                }
            }
            return true;
        });
        return Optional.ofNullable(placed[0]);
    }

    private void emitParticles(ServerLevel server, int count, boolean towardsCreaking) {
        Optional<CreakingMob> protector = this.getCreakingProtector();
        if (protector.isEmpty()) return;
        int color = towardsCreaking ? 16545810 : 6250335;
        RandomSource random = server.getRandom();
        Trail.register();
        for (int i = 0; i < count; i++) {
            AABB box = protector.get().getBoundingBox();
            Vec3 source = new Vec3(box.minX, box.minY, box.minZ).add(
                    random.nextDouble() * box.getXsize(),
                    random.nextDouble() * box.getYsize(),
                    random.nextDouble() * box.getZsize());
            Vec3 destination = Vec3.atLowerCornerOf(this.getBlockPos())
                    .add(random.nextDouble(), random.nextDouble(), random.nextDouble());
            if (towardsCreaking) { Vec3 tmp = source; source = destination; destination = tmp; }
            ParticleOptions option = new Trail.Options(destination, color, random.nextInt(40) + 10);
            // 26.4 sendParticles(option, true, true, ...): overrideLimiter +
            // force. 1.21.1 has no force boolean; the overrideLimiter=true
            // packet is built explicitly (known_diffs).
            ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(
                    option, true, source.x, source.y, source.z, 0.0F, 0.0F, 0.0F, 0.0F, 1);
            for (ServerPlayer player : server.players()) player.connection.send(packet);
        }
    }

    @Override public void setRemoved() {
        // 26.4 preRemoveSideEffects(pos, state) -> removeProtector(null)
        this.removeProtector(null);
        super.setRemoved();
    }

    public void removeProtector(@Nullable DamageSource source) {
        Optional<CreakingMob> protector = this.getCreakingProtector();
        if (protector.isPresent()) {
            CreakingMob c = protector.get();
            if (source == null) {
                c.dismantle();
            } else {
                c.deathEffect(source);
                c.setTearingDown();
                c.setHealth(0.0F);
            }
            this.clearCreakingInfo();
        }
    }

    public boolean isGuardian(CreakingMob c) {
        return this.getCreakingProtector().map(x -> x == c).orElse(false);
    }

    public int getAnalogOutputSignal() { return this.outputSignal; }

    public int computeAnalogOutputSignal() {
        if (this.creakingInfo != null && !this.getCreakingProtector().isEmpty()) {
            double scaled = Mth.clamp(this.distanceToCreaking(), 0.0, 32.0) / 32.0;
            return 15 - (int) Math.floor(scaled * 15.0);
        }
        return 0;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("creaking")) this.setCreakingInfo(tag.getUUID("creaking"));
        else this.clearCreakingInfo();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.creakingInfo != null) {
            tag.putUUID("creaking", this.creakingInfo.map(
                    net.minecraft.world.entity.Entity::getUUID, uuid -> uuid));
        }
    }
}

package vanillabackfill.content.frost;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;

/** Card brittle_ice. 26.4 BrittleIceBlock extends CrackingIceBlock, whose
 *  four methods (propagateMelting / slightlyMelt / createBlockStateDefinition
 *  / abstract hooks) are here implemented natively on 1.21.1's IceBlock.
 *
 *  Verified against 26.4 CrackingIceBlock.java and BrittleIceBlock.java:
 *  AGE_3 (0..3), 24-tick delay, levelEvent 2014 on age 0, exact
 *  BRITTLE_ICE_CRACK sound, BLOCK_CHANGE game event, destroyBlock(pos,false)
 *  on melt, spawn-protection / MOB_GRIEFING / DOES_NOT_BREAK_BRITTLE_ICE
 *  entity gate. 1.21.1 has no CrackingIceBlock base and no GameRules
 *  MOB_GRIEFING enum key (it is RULE_MOBGRIEFING BooleanValue); both are
 *  equivalent native carriers, not approximations of the values. */
public final class BrittleIceBlock extends IceBlock {
    public static final MapCodec<BrittleIceBlock> CODEC = simpleCodec(BrittleIceBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int MAX_AGE = 3;
    private static final int TICK_DELAY = 24;

    /** 26.4 EntityTypeTags.DOES_NOT_BREAK_BRITTLE_ICE. The injected tag is
     *  lowered to 1.21.1-safe ids (frostbite is not landed yet). */
    public static final TagKey<EntityType<?>> DOES_NOT_BREAK_BRITTLE_ICE =
            TagKey.create(Registries.ENTITY_TYPE,
                    vanillabackfill.content.Frost.vanilla("does_not_break_brittle_ice"));

    public BrittleIceBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    public MapCodec<BrittleIceBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE);
    }

    /** 26.4 BrittleIceBlock.stepOn. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
        if (level instanceof ServerLevel serverLevel
                && shouldEntityIncreaseCracking(entity, pos, serverLevel)
                && !serverLevel.getBlockTicks().hasScheduledTick(pos, this)) {
            if (slightlyMelt(onState, serverLevel, pos)) {
                propagateMelting(serverLevel, pos, serverLevel.getRandom());
            }
            serverLevel.scheduleTick(pos, this, getTickDelay(serverLevel.getRandom()));
        }
    }

    /** 26.4 CrackingIceBlock has no tick() body of its own; 1.21.1's
     *  BlockBehaviour.tick is the native scheduled-tick carrier. Advancing
     *  one AGE step and propagating to neighbours is the observable chain
     *  its slightlyMelt/propagateMelting methods define. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!slightlyMelt(state, level, pos)) {
            propagateMelting(level, pos, random);
        }
    }

    protected boolean shouldEntityIncreaseCracking(Entity entity, BlockPos pos, ServerLevel level) {
        if (!(entity instanceof LivingEntity) || entity.getType().is(DOES_NOT_BREAK_BRITTLE_ICE)) {
            return false;
        }
        return entity instanceof Player player
                ? !level.getServer().isUnderSpawnProtection(level, pos, player)
                : level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    protected int getTickDelay(RandomSource random) {
        return TICK_DELAY;
    }

    /** 26.4 CrackingIceBlock.propagateMelting, verbatim control flow. */
    protected void propagateMelting(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
            neighborPos.setWithOffset(pos, direction);
            BlockState neighbour = level.getBlockState(neighborPos);
            if (neighbour.is(this) && !slightlyMelt(neighbour, level, neighborPos)) {
                level.scheduleTick(neighborPos, this, getTickDelay(random));
            }
        }
    }

    /** 26.4 CrackingIceBlock.slightlyMelt. */
    protected boolean slightlyMelt(BlockState state, Level level, BlockPos pos) {
        int age = state.getValue(AGE);
        if (age < MAX_AGE) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
            SoundEvent crackingSound = getCrackingIceSound();
            if (crackingSound != null) {
                level.playSound(null, pos, crackingSound, SoundSource.BLOCKS);
            }
            playCrackingIceParticle(state, level, pos);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
            return false;
        }
        melt(state, level, pos);
        return true;
    }

    /** 26.4 BrittleIceBlock.melt == destroyBlock(pos, false). Overrides
     *  1.21.1 IceBlock.melt (which would turn the block into water). */
    @Override
    protected void melt(BlockState state, Level level, BlockPos pos) {
        level.destroyBlock(pos, false);
    }

    protected void playCrackingIceParticle(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(AGE) == 0) {
            level.levelEvent(2014, pos, Block.getId(state));
        }
    }

    protected SoundEvent getCrackingIceSound() {
        return FrostSounds.get("block.brittle_ice.crack");
    }
}

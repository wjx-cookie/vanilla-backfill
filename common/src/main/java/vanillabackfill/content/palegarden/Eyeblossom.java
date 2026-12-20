package vanillabackfill.content.palegarden;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/**
 * Card eyeblossom. Every constant and action order follows EyeblossomBlock.txt:
 * ranges 3/2, bee poison 25 ticks, 1/700 idle sound, 16545810 / 6250335
 * particle colours, 11.0 / 7.0 effect durations, 5..10 x distance tick delays.
 */
public final class Eyeblossom {
    private Eyeblossom() {}

    private static final int XZ_RANGE = 3;
    private static final int Y_RANGE = 2;
    private static final int BEE_POISON_TICKS = 25;

    public enum Type {
        // 26.4 uses MobEffects.NAUSEA; that is the same minecraft:nausea
        // effect as 1.21.1's MobEffects.CONFUSION (known_diffs.md).
        OPEN(true, MobEffects.BLINDNESS, 11.0F, 16545810,
                "block.eyeblossom.open_long", "block.eyeblossom.open"),
        CLOSED(false, MobEffects.CONFUSION, 7.0F, 6250335,
                "block.eyeblossom.close_long", "block.eyeblossom.close");

        final boolean open;
        final Holder<MobEffect> effect;
        final float duration;
        final int color;
        final String longSwitchSound;
        final String shortSwitchSound;

        Type(boolean open, Holder<MobEffect> effect, float duration, int color,
             String longSwitchSound, String shortSwitchSound) {
            this.open = open;
            this.effect = effect;
            this.duration = duration;
            this.color = color;
            this.longSwitchSound = longSwitchSound;
            this.shortSwitchSound = shortSwitchSound;
        }

        boolean emitSounds() { return open; }
        Type transform() { return fromBoolean(!open); }
        static Type fromBoolean(boolean open) { return open ? OPEN : CLOSED; }
        Block block() { return PaleGardenBlocks.get(open ? "open_eyeblossom" : "closed_eyeblossom"); }
        BlockState state() { return block().defaultBlockState(); }
    }

    /** 26.4 EYEBLOSSOM_OPEN / CREAKING_ACTIVE: 1.21.1 has no environment
     *  attribute layer, so night is read from the world's day time. */
    public static boolean isActiveAt(Level level, BlockPos pos) {
        long time = level.getDayTime() % 24000L;
        return time >= 13000L && time < 23000L;
    }

    private static BlockBehaviour.Properties properties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak()
                .sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)
                .pushReaction(PushReaction.DESTROY).randomTicks();
    }

    private static BlockBehaviour.Properties potted() {
        return BlockBehaviour.Properties.of().instabreak().noOcclusion().noCollission()
                .pushReaction(PushReaction.DESTROY).randomTicks();
    }

    public static void create(Map<String, Block> out) {
        Block open = new EyeblossomBlock(Type.OPEN, properties(MapColor.COLOR_ORANGE));
        Block closed = new EyeblossomBlock(Type.CLOSED, properties(MapColor.METAL));
        out.put("open_eyeblossom", open);
        out.put("closed_eyeblossom", closed);
        out.put("potted_open_eyeblossom", new FlowerPotBlock(open, potted()));
        out.put("potted_closed_eyeblossom", new FlowerPotBlock(closed, potted()));
    }

    public static final class EyeblossomBlock extends FlowerBlock {
        private static final MapCodec<EyeblossomBlock> CODEC_OPEN =
                simpleCodec(p -> new EyeblossomBlock(Type.OPEN, p));
        private static final MapCodec<EyeblossomBlock> CODEC_CLOSED =
                simpleCodec(p -> new EyeblossomBlock(Type.CLOSED, p));
        private final Type type;

        public EyeblossomBlock(Type type, BlockBehaviour.Properties properties) {
            super(type.effect, type.duration, properties);
            this.type = type;
        }

        @Override public MapCodec<? extends FlowerBlock> codec() {
            return this.type == Type.OPEN ? CODEC_OPEN : CODEC_CLOSED;
        }
        public Type type() { return type; }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (this.type.emitSounds() && random.nextInt(700) == 0
                    && level.getBlockState(pos.below()).is(PaleGardenBlocks.get("pale_moss_block"))) {
                level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                        Sounds.get("block.eyeblossom.idle"), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (tryChangingState(state, level, pos, random)) {
                level.playSound(null, pos, Sounds.get(this.type.transform().longSwitchSound), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            super.randomTick(state, level, pos, random);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (tryChangingState(state, level, pos, random)) {
                level.playSound(null, pos, Sounds.get(this.type.transform().shortSwitchSound), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            super.tick(state, level, pos, random);
        }

        private boolean tryChangingState(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            boolean shouldOpen = isActiveAt(level, pos);
            if (shouldOpen == this.type.open) return false;
            Type newType = this.type.transform();
            level.setBlockAndUpdate(pos, newType.state());
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
            emitTransformParticles(level, pos, random, newType.color);
            BlockPos min = pos.offset(-XZ_RANGE, -Y_RANGE, -XZ_RANGE);
            BlockPos max = pos.offset(XZ_RANGE, Y_RANGE, XZ_RANGE);
            for (BlockPos neighbour : BlockPos.betweenClosed(min, max)) {
                if (!level.getBlockState(neighbour).equals(state)) continue;
                double distance = Math.sqrt(pos.distSqr(neighbour));
                int delay = Mth.nextInt(random, (int) (distance * 5.0), (int) (distance * 10.0));
                level.scheduleTick(neighbour, state.getBlock(), delay);
            }
            return true;
        }

        /** 26.4 Type.spawnTransformParticle, verified line-by-line:
         *  lifetime = 0.5 + nextDouble, velocity (d-0.5, d+1.0, d-0.5),
         *  target = start + velocity*lifetime, trail(target, color,
         *  (int)(20*lifetime)), 1 particle from start with zero speed. */
        private static void emitTransformParticles(ServerLevel level, BlockPos pos, RandomSource random, int color) {
            Trail.register();
            Vec3 start = Vec3.atCenterOf(pos);
            double lifetime = 0.5 + random.nextDouble();
            Vec3 velocity = new Vec3(random.nextDouble() - 0.5, random.nextDouble() + 1.0,
                    random.nextDouble() - 0.5);
            Vec3 target = start.add(velocity.scale(lifetime));
            Trail.Options particle = new Trail.Options(target, color, (int) (20.0 * lifetime));
            level.sendParticles(particle, start.x, start.y, start.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        /** 26.4 entityInside(..., InsideBlockEffectApplier): 1.21.1 uses
         *  stepOn; the 25-tick poison and its guards are preserved. */
        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide && level.getDifficulty() != Difficulty.PEACEFUL
                    && entity instanceof Bee bee && state.is(BlockTags.FLOWERS)
                    && bee.getEffect(MobEffects.POISON) == null) {
                bee.addEffect(new MobEffectInstance(MobEffects.POISON, BEE_POISON_TICKS));
            }
        }
    }
}

package vanillabackfill.content.palegarden;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** 26.4 PaleMossDecorator, line-for-line, carried by 1.21.1 native types.
 *  The ground patch is the configured feature minecraft:pale_moss_patch from
 *  the injected data, looked up through the level's registry access. */
public class PaleMossDecorator extends TreeDecorator {
    public static final MapCodec<PaleMossDecorator> CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("leaves_probability").forGetter(p -> p.leavesProbability),
            Codec.floatRange(0.0F, 1.0F).fieldOf("trunk_probability").forGetter(p -> p.trunkProbability),
            Codec.floatRange(0.0F, 1.0F).fieldOf("ground_probability").forGetter(p -> p.groundProbability)
        ).apply(i, PaleMossDecorator::new));
    private final float leavesProbability;
    private final float trunkProbability;
    private final float groundProbability;

    public PaleMossDecorator(float leavesProbability, float trunkProbability, float groundProbability) {
        this.leavesProbability = leavesProbability;
        this.trunkProbability = trunkProbability;
        this.groundProbability = groundProbability;
    }

    @Override
    protected TreeDecoratorType<?> type() {
        return PaleGardenTreeDecorators.PALE_MOSS;
    }

    @Override
    public void place(TreeDecorator.Context context) {
        RandomSource random = context.random();
        List<BlockPos> logs = Util.shuffledCopy(context.logs(), random);
        if (!logs.isEmpty()) {
            BlockPos origin = Collections.min(logs, Comparator.comparingInt(Vec3i::getY));
            if (random.nextFloat() < this.groundProbability && context.level() instanceof WorldGenLevel wgl) {
                RegistryAccess access = wgl.getLevel().registryAccess();
                access.registryOrThrow(Registries.CONFIGURED_FEATURE)
                    .getHolder(ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        vanillabackfill.content.PaleGarden.vanilla("pale_moss_patch")))
                    .ifPresent(holder -> holder.value().place(
                        wgl, wgl.getLevel().getChunkSource().getGenerator(), random, origin.above()));
            }

            context.logs().forEach(pos -> {
                if (random.nextFloat() < this.trunkProbability) {
                    BlockPos down = pos.below();
                    if (context.isAir(down)) addMossHanger(down, context);
                }
            });
            context.leaves().forEach(pos -> {
                if (random.nextFloat() < this.leavesProbability) {
                    BlockPos down = pos.below();
                    if (context.isAir(down)) addMossHanger(down, context);
                }
            });
        }
    }

    private static void addMossHanger(BlockPos pos, TreeDecorator.Context context) {
        while (context.isAir(pos.below()) && !(context.random().nextFloat() < 0.5)) {
            context.setBlock(pos, PaleGardenBlocks.get("pale_hanging_moss").defaultBlockState()
                .setValue(PaleMossBlocks.HangingMoss.TIP, false));
            pos = pos.below();
        }
        context.setBlock(pos, PaleGardenBlocks.get("pale_hanging_moss").defaultBlockState()
            .setValue(PaleMossBlocks.HangingMoss.TIP, true));
    }
}

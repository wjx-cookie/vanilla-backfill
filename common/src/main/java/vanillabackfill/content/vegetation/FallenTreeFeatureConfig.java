package vanillabackfill.content.vegetation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/**
 * 26.4 FallenTreeFeature's four record components lowered into 1.21.1's
 * FeatureConfiguration + Codec<FC> contract. Field names are 26.4's exact
 * names, matching the injected data files (trunk_provider, log_length,
 * stump_decorators, log_decorators). IntProvider.codec(0,16) is 1.21.1's
 * native counterpart of 26.4 IntProviders.codec(0,16).
 */
public record FallenTreeFeatureConfig(BlockStateProvider trunkProvider, IntProvider logLength,
                                      List<TreeDecorator> stumpDecorators,
                                      List<TreeDecorator> logDecorators)
        implements FeatureConfiguration {

    public static final Codec<FallenTreeFeatureConfig> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                    BlockStateProvider.CODEC.fieldOf("trunk_provider").forGetter(FallenTreeFeatureConfig::trunkProvider),
                    IntProvider.codec(0, 16).fieldOf("log_length").forGetter(FallenTreeFeatureConfig::logLength),
                    TreeDecorator.CODEC.listOf().fieldOf("stump_decorators").forGetter(FallenTreeFeatureConfig::stumpDecorators),
                    TreeDecorator.CODEC.listOf().fieldOf("log_decorators").forGetter(FallenTreeFeatureConfig::logDecorators)
            ).apply(i, FallenTreeFeatureConfig::new));
}

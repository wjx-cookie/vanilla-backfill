package vanillabackfill.content.palegarden;

import com.mojang.datafixers.types.Type;
import net.minecraft.Util;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.entity.BackfillBlockEntityBuilders;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Card creaking_heart: block entity type registered the normal 1.21.1 way. */
public final class PaleGardenBlockEntityTypes {
    public static final BlockEntityType<CreakingHeartEntity> CREAKING_HEART = create();
    private PaleGardenBlockEntityTypes() {}

    private static BlockEntityType<CreakingHeartEntity> create() {
        Type<?> type = Util.fetchChoiceType(References.BLOCK_ENTITY, "creaking_heart");
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.PaleGarden.vanilla("creaking_heart"),
                BackfillBlockEntityBuilders.create(CreakingHeartEntity::new,
                        java.util.Set.of(PaleGardenBlocks.get("creaking_heart")), type));
    }

    public static void register() { /* class initialisation performs registration */ }
}

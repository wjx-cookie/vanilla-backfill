package vanillabackfill.content;

/** Single bootstrap entry point called from both loader adapters. */
public final class BackfillContent {

    private BackfillContent() {}

    public static void bootstrap() {
        BackfillParticleTypes.bootstrap();
        BackfillSounds.bootstrap();
        BackfillBlocks.bootstrap();
        BackfillBlockItems.bootstrap();
    }
}

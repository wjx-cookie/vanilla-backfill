package vanillabackfill.content.system;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

/** Card posteffect: 26.4's ordered effect stack, carried by several 1.21.1
 *  native PostChain instances driven in stack order. GameRenderer owns one
 *  PostChain (the top of the stack); this manager owns the layers below it.
 *
 *  Explicit reduction: 26.4's PostChain composes into one shader pipeline
 *  with shared targets; here each layer is a separate native PostChain
 *  chained through the framebuffer, and the tick-delta passed to process is
 *  0.0F (GameRenderer's private postEffect.process call has no public
 *  tick-delta hook). Documented in known_diffs.md. */
public final class PostEffectChainStack {
    private static final List<PostChain> CHAINS = new ArrayList<>();
    private static List<ResourceLocation> lastIds = List.of();
    private PostEffectChainStack() {}

    /** Rebuild the native chains whenever the received stack changes. */
    public static synchronized void apply(List<ResourceLocation> ids) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getTextureManager() == null
                || mc.getMainRenderTarget() == null) return;
        if (ids.equals(lastIds)) return;
        close();
        lastIds = List.copyOf(ids);
        // Top of the stack is handled by GameRenderer's own PostChain, so
        // build chains for the layers below it, in order.
        for (int i = 0; i < ids.size() - 1; i++) {
            ResourceLocation id = ids.get(i);
            try {
                PostChain chain = new PostChain(mc.getTextureManager(),
                        mc.getResourceManager(), mc.getMainRenderTarget(), id);
                chain.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
                CHAINS.add(chain);
            } catch (Exception ignored) {
                // A malformed/unknown effect is not a substitute: it is
                // skipped here and recorded by the static contract.
            }
        }
    }

    /** Process every layer below the top, in 26.4 stack order. */
    public static synchronized void processAll(float tickDelta) {
        for (PostChain chain : CHAINS) chain.process(tickDelta);
    }

    public static synchronized void close() {
        for (PostChain chain : CHAINS) chain.close();
        CHAINS.clear();
    }

    public static synchronized int size() { return CHAINS.size(); }
}

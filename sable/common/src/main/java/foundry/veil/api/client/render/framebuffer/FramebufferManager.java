package foundry.veil.api.client.render.framebuffer;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Minimal backport shim for Veil's data-driven framebuffer manager.
 *
 * <p>Real Veil loads framebuffer definitions from {@code assets/<ns>/pinwheel/framebuffers} JSONs.
 * The shim has no such loader, so every lookup misses; call sites null-check and skip their
 * Veil-dependent passes (e.g. the end-sea shadow map).</p>
 *
 * <p>TODO 1.20.1 Veil-render deferred: data-driven framebuffers (end-sea shadows need
 * {@code simulated:end_sea_shadows}).</p>
 */
public class FramebufferManager {

    public @Nullable AdvancedFbo getFramebuffer(final ResourceLocation name) {
        return null;
    }
}

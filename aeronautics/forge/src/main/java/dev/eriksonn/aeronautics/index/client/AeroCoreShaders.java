package dev.eriksonn.aeronautics.index.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.eriksonn.aeronautics.Aeronautics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20.1: vanilla core-shader ports of Aeronautics' Veil (pinwheel) programs. The shimmed Veil
 * backend has no shader pipeline, so each program is ported to
 * {@code assets/aeronautics/shaders/core/...} and registered here through Forge's
 * {@link RegisterShadersEvent} (fires on startup and on every resource reload) — the same scheme
 * as the diagram blueprint port ({@code DiagramOutlineShader}) and sable's dynamic-shade chunk
 * shaders.
 *
 * <p>Each shader is registered independently and failures are logged instead of crashing the
 * client; callers must treat a {@code null} accessor result as "effect unavailable" and keep
 * their vanilla fallback path.</p>
 */
public final class AeroCoreShaders {

    @Nullable
    private static ShaderInstance burnerFlame;
    @Nullable
    private static ShaderInstance levitite;

    private AeroCoreShaders() {
    }

    /** Invoked on the mod bus from {@code AeroNeoForgeClientEvents.ModBusEvents}. */
    public static void register(final RegisterShadersEvent event) {
        // Upstream pinwheel/shaders/program/burner_flame.* — the animated burner flame billboard.
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "aeronautics:burner_flame", DefaultVertexFormat.POSITION_TEX),
                    loaded -> burnerFlame = loaded);
        } catch (final Exception e) {
            burnerFlame = null;
            Aeronautics.LOGGER.error("[VEIL-PORT] Failed to load the burner_flame core shader — hot air burners will render without a flame", e);
        }

        // Upstream pinwheel/shaders/program/levitite/levitite.* — the levitite noise-shimmer chunk
        // shader. The tessellation stages (ghost-layer subdivision) have no vanilla core-shader
        // equivalent; their per-vertex math is folded into the vertex stage instead (see the .vsh).
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "aeronautics:levitite", DefaultVertexFormat.BLOCK),
                    loaded -> levitite = loaded);
        } catch (final Exception e) {
            levitite = null;
            Aeronautics.LOGGER.error("[VEIL-PORT] Failed to load the levitite core shader — levitite render types fall back to their disabled state", e);
        }
    }

    /** The burner flame billboard shader, or {@code null} when it failed to compile. */
    @Nullable
    public static ShaderInstance burnerFlame() {
        return burnerFlame;
    }

    /** The levitite shimmer shader (BLOCK format), or {@code null} when it failed to compile. */
    @Nullable
    public static ShaderInstance levitite() {
        return levitite;
    }
}

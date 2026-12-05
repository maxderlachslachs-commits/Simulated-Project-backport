package dev.ryanhcode.sable.render.dynamic_shade;

/**
 * Global toggle for Sable's dynamic directional shading of sub-levels.
 *
 * <p>When enabled, the {@code dynamic_directional_shading} mixins bake sub-level chunk meshes with the
 * vanilla per-face directional shade forced off ({@code getShade -> 1.0}) and flat-face normals emitted
 * straight up, and the {@code VanillaSubLevelRenderDispatcher} draws them through the custom
 * {@code sable_chunk_*} core shaders, which re-derive the face brightness from the transformed normal each
 * frame so shading follows the sub-level's live rotation.</p>
 *
 * <p>1.20.1 backport note: enabled by {@code SableForgeClientEvents.onRegisterShaders} once the custom core
 * shaders have loaded. If shader registration never runs (e.g. a dedicated server) or fails, this stays
 * {@code false} and sub-levels bake with ordinary vanilla directional shading — no regression.</p>
 */
public final class SableDynamicDirectionalShading {

    private static boolean isEnabled = false;

    private SableDynamicDirectionalShading() {
    }

    public static boolean isEnabled() {
        return isEnabled;
    }

    public static void setIsEnabled(final boolean isEnabled) {
        SableDynamicDirectionalShading.isEnabled = isEnabled;
    }
}

package dev.ryanhcode.offroad.index.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ryanhcode.offroad.Offroad;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * 1.20.1: dedicated render type for the Wheel Mount block-entity's mechanical parts (telescope + suspension
 * spring + steering diodes).
 *
 * <p>Upstream renders these SuperByteBuffer partials into the SHARED {@link RenderType#cutoutMipped()} buffer.
 * On a Sable sub-level that shared fixed buffer is also fed by the ship's chunk render and every other cutout
 * block, and it gets flushed/interrupted mid-accumulation between block entities — so only ONE wheel-mount's
 * spring survives per flush and which one "wins" depends on camera distance / BE iteration order (the observed
 * "fly close and the spring appears here but vanishes on the others", plus view-dependent degenerate quads from
 * the stale buffer region). Giving the wheel-mount parts their OWN fixed buffer (registered in
 * {@code OffroadClient}) isolates them: geometry accumulates uninterrupted and is drawn atomically, exactly like
 * the simulated spring / laser / lens / levitite fixed buffers already do.</p>
 *
 * <p>This type is a byte-for-byte clone of {@code RenderType.cutoutMipped()} (same BLOCK format, cutout-mipped
 * shader, mipmapped block atlas, lightmap, {@code affectsCrumbling=true}) with only a distinct NAME, so it is a
 * separate buffer instance while rendering identically.</p>
 */
public final class OffroadRenderTypes extends RenderType {

    // Unreachable — RenderType is only extended to reach its protected static shards (RENDERTYPE_CUTOUT_MIPPED_SHADER,
    // BLOCK_SHEET_MIPPED, LIGHTMAP) and the create(...) factory, mirroring how SimRenderTypes is built.
    private OffroadRenderTypes(final String name, final com.mojang.blaze3d.vertex.VertexFormat format,
                               final VertexFormat.Mode mode, final int bufferSize, final boolean affectsCrumbling,
                               final boolean sortOnUpload, final Runnable setupState, final Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    private static final RenderType WHEEL_MOUNT = create(
            Offroad.MOD_ID + ":wheel_mount",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            131072,
            true,   // affectsCrumbling — same as cutoutMipped
            false,  // sortOnUpload — same as cutoutMipped
            RenderType.CompositeState.builder()
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .setShaderState(RENDERTYPE_CUTOUT_MIPPED_SHADER)
                    .setTextureState(RenderStateShard.BLOCK_SHEET_MIPPED)
                    .createCompositeState(true));

    public static RenderType wheelMount() {
        return WHEEL_MOUNT;
    }
}

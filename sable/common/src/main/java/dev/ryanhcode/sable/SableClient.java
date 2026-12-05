package dev.ryanhcode.sable;

import dev.ryanhcode.sable.network.client.SableClientNetworkEventLoop;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import net.minecraft.client.Minecraft;

/**
 * Minimal client holder for Sable (Forge 1.20.1 backport).
 *
 * <p>This is a deliberately stripped-down version of the original 1.21 {@code SableClient}: the
 * original's Veil-4 render/editor/shader-preprocessor initialization (gizmo handler, shadow
 * shaders, sub-level container inspector, etc.) is intentionally omitted (cut / deferred to S4).
 * What remains:</p>
 *
 * <ul>
 *   <li>{@link #NETWORK_EVENT_LOOP} — the queue snapshot packets are marshalled onto by the client
 *       UDP channel handler ({@code SableUDPChannelHandlerClient}); drained each client tick from
 *       {@code mixin/plot/MinecraftMixin}, exactly as upstream does.</li>
 *   <li>{@link #useNativeTransport()} — used by {@code ConnectionMixin} to decide between the
 *       Epoll and Nio datagram channel for the remote UDP path.</li>
 *   <li>{@link #WATER_OCCLUSION_RENDERER} — the (Veil-free, vanilla-{@code TextureTarget}-based)
 *       water occlusion renderer driven by the {@code water_occlusion} mixin group; its visual
 *       translucent-discard stays disabled until a {@code rendertype_translucent} core-shader
 *       override exists (see {@code WaterOcclusionRenderer}), but the region bookkeeping that
 *       {@code ClientWaterOcclusionContainer} depends on is live.</li>
 * </ul>
 *
 * <p>No {@code foundry.veil.api.client.*} types are referenced here on purpose.</p>
 */
public class SableClient {

    public static SableClientNetworkEventLoop NETWORK_EVENT_LOOP = new SableClientNetworkEventLoop();
    public static WaterOcclusionRenderer WATER_OCCLUSION_RENDERER = new WaterOcclusionRenderer();

    public static boolean useNativeTransport() {
        return Minecraft.getInstance().options.useNativeTransport();
    }
}

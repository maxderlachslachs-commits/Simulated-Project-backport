package dev.simulated_team.simulated.content.end_sea;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

// todo good rendering for negative physics depthGradient?
/**
 * Renders the end-sea effect
 */
public class EndSeaRenderer {

    public static void tick() {

    }

    public static void render(final Camera camera, final GameRenderer gameRenderer) {
        final Minecraft minecraft = Minecraft.getInstance();
        final EndSeaPhysics physics = EndSeaPhysicsData.of(minecraft.level);
        if (physics == null) {
            return;
        }

        if (EndSeaShadowRenderer.renderingShadowMap()) {
            return;
        }

        // TODO 1.20.1 Veil-render deferred: the layered end-sea visual is drawn with the custom
        // "simulated:end_sea" Veil shader (plus the shadow-map depth/strength samplers from the
        // Veil framebuffer manager), none of which exists behind the 1.20.1 shim yet. The physics
        // and shadow-map plumbing above stays live so the visual can be restored in place.
    }
}

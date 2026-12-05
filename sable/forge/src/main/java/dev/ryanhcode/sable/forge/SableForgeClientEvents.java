package dev.ryanhcode.sable.forge;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.render.dynamic_shade.SableChunkShaders;
import dev.ryanhcode.sable.render.dynamic_shade.SableDynamicDirectionalShading;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.joml.Quaterniond;
import org.joml.Vector3f;

import java.io.IOException;

/**
 * Client-only Forge game-event hooks for Sable (Forge 1.20.1).
 *
 * <p>The sub-level tick driver is NOT here: it lives in {@code mixin/plot/MinecraftMixin}, the
 * backport of the upstream mixin of the same name, which drains
 * {@code SableClient.NETWORK_EVENT_LOOP} and ticks the level's sub-level container from inside
 * {@code Minecraft#tick} at the same instruction upstream uses — before the game-mode, renderer and
 * level ticks, not after them as a {@code TickEvent.ClientTickEvent} END listener would.</p>
 *
 * <p>This class touches {@code net.minecraft.client.*} types and must only be referenced on
 * {@link Dist#CLIENT}; {@link SableForge} registers it behind a dist guard so it is never linked on
 * a dedicated server.</p>
 */
public final class SableForgeClientEvents {

    private SableForgeClientEvents() {
    }

    /**
     * Registers the client game-event listeners on the Forge game-event bus.
     *
     * <p>Invoked from {@link SableForge} only when running on {@link Dist#CLIENT}, so the JVM does
     * not link this client-only class on a dedicated server.</p>
     */
    static void register(final IEventBus forgeBus) {
        forgeBus.addListener(SableForgeClientEvents::onComputeCameraAngles);
        forgeBus.addListener(SableForgeClientEvents::onRenderLevelStage);

        // Parity with upstream SableNeoForgeClient (BATCH4 Create/Flywheel compat).
        if (dev.ryanhcode.sable.forge.compatibility.flywheel.FlywheelCompatForge.FLYWHEEL_LOADED) {
            Sable.LOGGER.warn("NOTE: Sable is loaded with Flywheel. Sable contains extensive shader overrides and a full light-storage replacement. Expect this to cause compatibility issues. If issues arise, please report them to the Sable issue tracker ({}) instead of the Flywheel issue tracker.", Sable.ISSUE_TRACKER_URL);
        }
    }

    /**
     * Bridges Forge's {@link net.minecraftforge.client.event.RenderLevelStageEvent} into the Veil
     * shim's {@link foundry.veil.api.event.VeilRenderLevelStageEvent} so shim subscribers (e.g. the
     * Aeronautics physics-staff selection overlay) actually fire on 1.20.1. Stages map 1:1 by frame
     * position; Forge 1.20.1 has no AFTER_CLOUDS stage, so that shim stage simply never fires.
     */
    private static void onRenderLevelStage(final net.minecraftforge.client.event.RenderLevelStageEvent event) {
        final foundry.veil.api.event.VeilRenderLevelStageEvent.Stage stage = sable$mapStage(event.getStage());
        if (stage == null) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        foundry.veil.platform.VeilEventPlatform.fireRenderLevelStage(
                stage,
                event.getLevelRenderer(),
                minecraft.renderBuffers().bufferSource(),
                event.getPoseStack(),
                event.getPoseStack().last().pose(),
                event.getProjectionMatrix(),
                event.getRenderTick(),
                event.getPartialTick(),
                event.getCamera(),
                event.getFrustum());
    }

    private static foundry.veil.api.event.VeilRenderLevelStageEvent.Stage sable$mapStage(final net.minecraftforge.client.event.RenderLevelStageEvent.Stage stage) {
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_SKY;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_ENTITIES;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_PARTICLES) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_PARTICLES;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_WEATHER) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_WEATHER;
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL) return foundry.veil.api.event.VeilRenderLevelStageEvent.Stage.AFTER_LEVEL;
        return null;
    }

    /**
     * Camera-roll bridge for {@code mixin/camera/camera_rotation/CameraMixin} (Forge 1.20.1
     * adaptation).
     *
     * <p>The common camera_rotation {@code CameraMixin} premultiplies the inherited sub-level
     * orientation onto the camera quaternion inside {@code Camera.setRotation}. On 1.21 (which the
     * upstream fabric/neoforge mixins target) vanilla builds the level view matrix from that
     * quaternion, so the full orientation — including roll — reaches rendering for free. Vanilla
     * 1.20.1 instead rebuilds the view matrix from the Euler {@code xRot}/{@code yRot} fields only,
     * which cannot encode roll. Forge 1.20.1's {@code GameRenderer.renderLevel} patch applies
     * {@code mulPose(ZP(event roll))} then {@code mulPose(XP(xRot))} then
     * {@code mulPose(YP(yRot + 180))}, so this listener supplies the missing roll (plus consistent
     * yaw/pitch) from the premultiplied camera quaternion whenever a sub-level orientation applies.</p>
     *
     * <p>Angle mapping (derived from 1.20.1's
     * {@code rotation = rotationYXZ(-yRot*rad, xRot*rad, 0)} convention, javap-verified): for the
     * YXZ Euler decomposition {@code (x', y', z')} of the camera quaternion the view transform
     * {@code Ry(180)*conj(rotation)} equals {@code Rz(z')*Rx(x')*Ry(-y' + 180)}, i.e.
     * {@code yaw = -deg(y')}, {@code pitch = deg(x')}, {@code roll = deg(z')} — the identity
     * mapping when no sub-level orientation is premultiplied.</p>
     */
    private static void onComputeCameraAngles(final ViewportEvent.ComputeCameraAngles event) {
        final Camera camera = event.getCamera();
        final Entity entity = camera.getEntity();
        if (entity == null) {
            return;
        }

        final float pt = (float) event.getPartialTick();
        final Quaterniond ridingOrientation = EntitySubLevelRotationHelper.getEntityOrientation(entity, (x) -> ((ClientSubLevel) x).renderPose(), pt, EntitySubLevelRotationHelper.Type.CAMERA);
        if (ridingOrientation == null) {
            return;
        }

        final Vector3f euler = camera.rotation().getEulerAnglesYXZ(new Vector3f());
        event.setYaw((float) -Math.toDegrees(euler.y));
        event.setPitch((float) Math.toDegrees(euler.x));
        event.setRoll((float) Math.toDegrees(euler.z));
    }

    /**
     * Registers the mod-event-bus listeners on {@link Dist#CLIENT}. {@link RegisterShadersEvent} fires on the
     * mod bus (not the forge/game bus), so it is wired here separately from {@link #register(IEventBus)}.
     *
     * <p>Invoked from {@link SableForge} only when running on {@link Dist#CLIENT}.</p>
     */
    static void registerModBus(final IEventBus modBus) {
        modBus.addListener(SableForgeClientEvents::onRegisterShaders);
    }

    /**
     * Loads Sable's custom chunk core shaders ({@code assets/sable/shaders/core/sable_chunk_*}) used to draw
     * sub-levels with dynamic directional shading, and enables the feature once they compile. Re-runs on every
     * resource reload. If any shader fails to load/compile the feature is disabled (sub-levels fall back to
     * vanilla baked shading) and the error is logged rather than crashing the client.
     */
    private static void onRegisterShaders(final RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "sable:sable_chunk_solid", DefaultVertexFormat.BLOCK),
                    shader -> SableChunkShaders.SOLID = shader);
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "sable:sable_chunk_cutout", DefaultVertexFormat.BLOCK),
                    shader -> SableChunkShaders.CUTOUT = shader);
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "sable:sable_chunk_cutout_mipped", DefaultVertexFormat.BLOCK),
                    shader -> SableChunkShaders.CUTOUT_MIPPED = shader);
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "sable:sable_chunk_translucent", DefaultVertexFormat.BLOCK),
                    shader -> SableChunkShaders.TRANSLUCENT = shader);
            // DEFERRED: dynamic directional shading is DISABLED. The custom core shaders load fine now (namespace
            // fixed), but the custom shader draws sub-levels UNTEXTURED on Forge 1.20.1 — Sampler0 (block atlas)
            // is not sampled while Sampler2 (lightmap) is, a custom-core-shader sampler-binding quirk not yet
            // root-caused (explicit RenderSystem.setShaderTexture(0, atlas) did not fix it). Cosmetic feature;
            // sub-levels render correctly with the vanilla fallback shader (baked directional shade). Flip back
            // to `true` once the Sampler0 binding is fixed (needs a runtime GL-state probe, not static reading).
            SableDynamicDirectionalShading.setIsEnabled(false);
        } catch (final IOException e) {
            SableDynamicDirectionalShading.setIsEnabled(false);
            Sable.LOGGER.error("Failed to register Sable chunk shaders; dynamic directional shading disabled", e);
        }
    }
}

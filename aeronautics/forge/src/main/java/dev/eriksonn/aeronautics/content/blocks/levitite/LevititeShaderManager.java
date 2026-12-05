package dev.eriksonn.aeronautics.content.blocks.levitite;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.eriksonn.aeronautics.index.client.AeroCoreShaders;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockMaterial;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.util.SableMathUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class LevititeShaderManager {
    private static final double SMOOTHING_SPEED = 0.5;

    // 1.20.1: the noise texture the Veil pipeline json bound to the "Noise" sampler
    // (pinwheel/shaders/program/levitite/levitite.json); the core-shader port binds it by hand.
    private static final ResourceLocation NOISE_TEXTURE = Aeronautics.path("textures/special/noise_composed.png");

    private static final Vector3d linearVelocity = new Vector3d();
    private static final Vector3d angularVelocity = new Vector3d();
    private static final Vector3d temp = new Vector3d();
    private static final Vector3d currentPos = new Vector3d();
    private static final Quaterniond currentOrientation = new Quaterniond();
    private static final Vector3d offset = new Vector3d();
    private static final Matrix3f matrix = new Matrix3f();
    private static final Vector3d gravityVector1 = new Vector3d();
    private static final Vector3f gravityVector2 = new Vector3f();
    private static boolean enabled = false;

    public static HashMap<ClientSubLevel, LevititeShaderManager> managers = new HashMap<>();

    private final Vector3d smoothedLinearVelocity = new Vector3d();
    private final Vector3d lastSmoothedLinearVelocity = new Vector3d();
    private final Vector3d smoothedAngularVelocity = new Vector3d();
    private final Vector3d lastSmoothedAngularVelocity = new Vector3d();
    private final Vector3d accumulatedPosition = new Vector3d();

    public static void tick() {
        if (managers.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<ClientSubLevel, LevititeShaderManager>> iterator = managers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ClientSubLevel, LevititeShaderManager> entry = iterator.next();

            ClientSubLevel subLevel = entry.getKey();
            if (subLevel.isRemoved()) {
                iterator.remove();
                continue;
            }

            entry.getValue().internalTick(subLevel);
        }
    }

    public static LevititeShaderManager getInstance(ClientSubLevel subLevel) {
        managers.putIfAbsent(subLevel, new LevititeShaderManager());
        return managers.get(subLevel);
    }

    public static void disableShader() {
        enabled = false;
    }

    public static void prepareShaderForWorld(ShaderInstance shader, double camX, double camY, double camZ) {
        camX = camX % 10000;
        camY = camY % 10000;
        camZ = camZ % 10000;
        setMaterialProperties(shader);
        shader.safeGetUniform("offset").set(-(float) camX, -(float) camY, -(float) camZ);
        shader.safeGetUniform("currentOrientation").set(matrix.identity());
        shader.safeGetUniform("sublevelPosition").set(0f, 0f, 0f);
        shader.safeGetUniform("linearVelocity").set(0f, 0f, 0f);
        shader.safeGetUniform("angularVelocity").set(0f, 0f, 0f);
        shader.safeGetUniform("onSublevel").set(0);
        shader.safeGetUniform("gravityStrength").set(0.0f);
        enabled = true;
    }

    public static void setMaterialProperties(ShaderInstance shader) {
        FloatingBlockMaterial material = PhysicsBlockPropertyHelper.getFloatingMaterial(AeroBlocks.LEVITITE.getDefaultState());
        if (material == null)
            return;
        shader.safeGetUniform("materialTransitionSpeed").set((float) material.transitionSpeed());
        shader.safeGetUniform("materialMatrixSlow").set(getGravityMatrix(gravityVector2, (float) material.slowVerticalFriction(), (float) material.slowHorizontalFriction(), matrix));
        shader.safeGetUniform("materialMatrixFast").set(getGravityMatrix(gravityVector2, (float) material.fastVerticalFriction(), (float) material.fastHorizontalFriction(), matrix));
    }

    private static Matrix3f getGravityMatrix(final Vector3f g, final float verticalDrag, final float horizontalDrag, Matrix3f target) {
        if (g.lengthSquared() > 0.00001) {
            float scale = (horizontalDrag - verticalDrag) / g.dot(g);
            target.m00 = g.x() * g.x() * scale;
            target.m01 = g.y() * g.x() * scale;
            target.m02 = g.z() * g.x() * scale;
            target.m10 = g.x() * g.y() * scale;
            target.m11 = g.y() * g.y() * scale;
            target.m12 = g.z() * g.y() * scale;
            target.m20 = g.x() * g.z() * scale;
            target.m21 = g.y() * g.z() * scale;
            target.m22 = g.z() * g.z() * scale;
        } else
            target.identity();
        target.m00 -= horizontalDrag;
        target.m11 -= horizontalDrag;
        target.m22 -= horizontalDrag;
        return target;
    }

    void internalTick(ClientSubLevel subLevel) {
        lastSmoothedLinearVelocity.set(smoothedLinearVelocity);
        lastSmoothedAngularVelocity.set(smoothedAngularVelocity);

        subLevel.logicalPose().position().sub(subLevel.lastPose().position(), linearVelocity);
        subLevel.logicalPose().rotationPoint().sub(subLevel.lastPose().rotationPoint(), temp);
        DimensionPhysicsData.getGravity(subLevel.getLevel(), subLevel.logicalPose().position(), gravityVector1);
        subLevel.logicalPose().orientation().transform(temp);
        linearVelocity.sub(temp);
        SableMathUtils.getAngularVelocity(subLevel.lastPose().orientation(), subLevel.logicalPose().orientation(), angularVelocity);

        smoothedLinearVelocity.lerp(linearVelocity, SMOOTHING_SPEED);
        smoothedAngularVelocity.lerp(angularVelocity, SMOOTHING_SPEED);
        accumulatedPosition.add(smoothedLinearVelocity);
        accumulatedPosition.set(
                (accumulatedPosition.x % 10000),
                (accumulatedPosition.y % 10000),
                (accumulatedPosition.z % 10000));

    }

    public boolean needsLayers() {
        return (smoothedAngularVelocity.lengthSquared() > 1E-6 || smoothedLinearVelocity.lengthSquared() > 1E-6) && gravityVector1.lengthSquared() > 0.001;
    }

    public void prepareShaderForSublevel(ClientSubLevel subLevel, ShaderInstance shader, double camX, double camY, double camZ) {
        // 1.20.1: DeltaTracker/getTimer are 1.21+; getFrameTime is the equivalent partial tick.
        final float pt = Minecraft.getInstance().getFrameTime();

        Pose3dc currentPose = subLevel.renderPose(pt);
        currentPos.set(currentPose.position());
        currentOrientation.set(currentPose.orientation());
        currentPos.sub(camX, camY, camZ, offset);

        lastSmoothedLinearVelocity.lerp(smoothedLinearVelocity, pt, linearVelocity);
        lastSmoothedAngularVelocity.lerp(smoothedAngularVelocity, pt, angularVelocity);

        currentOrientation.transformInverse(offset);
        currentOrientation.transformInverse(linearVelocity);
        currentOrientation.transformInverse(angularVelocity);
        currentOrientation.transformInverse(gravityVector1);
        gravityVector2.set(gravityVector1);

        shader.safeGetUniform("offset").set((float) offset.x, (float) offset.y, (float) offset.z);
        shader.safeGetUniform("linearVelocity").set((float) linearVelocity.x * 20, (float) linearVelocity.y * 20, (float) linearVelocity.z * 20);
        shader.safeGetUniform("angularVelocity").set((float) angularVelocity.x * 20, (float) angularVelocity.y * 20, (float) angularVelocity.z * 20);
        shader.safeGetUniform("sublevelPosition").set((float) currentPos.x % 10000, (float) currentPos.y % 10000, (float) currentPos.z % 10000);
        shader.safeGetUniform("currentOrientation").set(matrix.set(currentOrientation));
        shader.safeGetUniform("onSublevel").set(1);
        shader.safeGetUniform("gravityStrength").set((float) gravityVector1.length());
    }

    /**
     * 1.20.1: per-frame uniform feed for the core-shader port ({@link AeroCoreShaders#levitite()}).
     *
     * <p>Upstream fed the world-mode uniforms from {@code LevelRendererMixin} every time the main
     * world rendered the levitite chunk layer ({@code renderSectionLayer} is 1.21-only and the shim
     * has no custom chunk layers yet), so on 1.20.1 this runs once per frame from the
     * {@code VeilRenderLevelStageEvent} listener in {@code AeronauticsClient} instead. It uploads
     * the same things upstream did — {@code time} (game time mod 100000 plus partial tick) and
     * {@link #prepareShaderForWorld} (camera offset, identity pose, material matrices; also flips
     * {@code enabled} back on after Ponder's {@link #disableShader()}) — plus the {@code Noise}
     * sampler, which the Veil pipeline json used to bind declaratively. The sampler is re-set each
     * frame (a map put) so resource reloads that replace the texture instance are picked up;
     * {@code ShaderInstance.apply()} rebinds it at every draw. Uniforms persist on the instance, so
     * whatever later draws with the shader (fixed-buffer batches now, sub-level/chunk layers once
     * the Veil chunk-layer backend lands) sees world mode unless
     * {@link #prepareShaderForSublevel} overrode it for that draw.</p>
     *
     * <p>Null-guarded: if the core shader failed to compile this does nothing and every levitite
     * render type keeps its disabled fallback path, exactly as before this port.</p>
     */
    public static void feedCoreShader(final Camera camera, final float partialTicks) {
        final ShaderInstance shader = AeroCoreShaders.levitite();
        final ClientLevel level = Minecraft.getInstance().level;
        if (shader == null || level == null || camera == null) {
            return;
        }

        // Upstream LevelRendererMixin's time feed, verbatim.
        final long ticks = level.getGameTime() % 100000L;
        shader.safeGetUniform("time").set(ticks + partialTicks);

        // Lazily (re)bind the noise texture — the texture manager is not usable at
        // RegisterShadersEvent time, so this cannot happen at registration.
        shader.setSampler("Noise", Minecraft.getInstance().getTextureManager().getTexture(NOISE_TEXTURE));

        final Vec3 cameraPos = camera.getPosition();
        prepareShaderForWorld(shader, cameraPos.x, cameraPos.y, cameraPos.z);
    }

    public static boolean isEnabled() {
        // 1.20.1: upstream gated on VeilRenderSystem.tessellationSupported() because the Veil
        // program had tess stages; the core-shader port folds them into the vertex stage, so the
        // gate becomes "the core shader compiled" (null when RegisterShadersEvent failed) plus the
        // upstream enabled flag (set by the per-frame world feed, cleared by Ponder).
        return enabled && AeroCoreShaders.levitite() != null;
    }
}

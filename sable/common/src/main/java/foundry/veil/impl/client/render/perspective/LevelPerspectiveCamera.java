package foundry.veil.impl.client.render.perspective;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3dc;

/**
 * Minimal backport shim for Veil's free-floating perspective camera.
 *
 * <p>A {@link Camera} whose position and orientation are set directly instead of being derived
 * from an entity. Aeronautics only calls {@code setup(...)} and {@code rotation()} (diagram
 * sub-level rendering), so that is all the shim implements; the vanilla position accessors work
 * through the protected {@code setPosition} bridge.</p>
 */
public class LevelPerspectiveCamera extends Camera {

    private final Quaternionf orientation = new Quaternionf();

    public void setup(final Vector3dc cameraPosition, @Nullable final Entity focusedEntity, @Nullable final ClientLevel level, final Quaternionfc orientation, final float partialTicks) {
        this.setPosition(cameraPosition.x(), cameraPosition.y(), cameraPosition.z());
        this.orientation.set(orientation);
    }

    @Override
    public Quaternionf rotation() {
        return this.orientation;
    }
}

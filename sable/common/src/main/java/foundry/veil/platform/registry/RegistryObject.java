package foundry.veil.platform.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * Backport shim for {@code foundry.veil.platform.registry.RegistryObject}.
 *
 * <p>Mirrors the upstream Veil 1.21 contract: a lazy reference to a registered
 * object that also behaves like a {@link Supplier}. Backed on Forge 1.20.1 by
 * {@link net.minecraftforge.registries.RegistryObject} via {@link RegistrationProvider}.</p>
 *
 * <p>Observed call-site surface (Sable + Aeronautics):</p>
 * <ul>
 *     <li>{@code .get()} — most common, e.g. {@code SimSoundEntry#event()}.</li>
 *     <li>Used directly as a {@link Supplier} (passed into other registrations).</li>
 *     <li>{@code .getId()} / {@code .getResourceKey()} — defensive, kept for parity.</li>
 * </ul>
 *
 * @param <T> the registered value type
 */
public interface RegistryObject<T> extends Supplier<T> {

    /**
     * @return the resource key of the registered object
     */
    ResourceKey<T> getResourceKey();

    /**
     * @return the id of the registered object (the location of {@link #getResourceKey()})
     */
    default ResourceLocation getId() {
        return this.getResourceKey().location();
    }

    /**
     * @return whether the underlying object has actually been registered/bound yet
     */
    boolean isPresent();

    /**
     * @return the registered object
     * @throws NullPointerException if the object is not present
     */
    @Override
    T get();

    /**
     * Wraps this object in a vanilla {@link Holder}. Only valid for values that
     * live in a vanilla {@link Registry}.
     *
     * @return a holder for the registered object
     */
    Holder<T> asHolder();
}

package dev.simulated_team.simulated.mixin.hold_interaction;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 1.3.1 (f29a1c8): a held block interaction has to be able to clear a key that Minecraft still thinks
 * is down, otherwise the attack key stays stuck after the interaction swallowed its release event.
 *
 * <p>1.20.1: KeyMapping#release is a vanilla method, so the target is refmapped for production
 * (mojmap release -> SRG m_90859_); remap stays on.</p>
 */
@Mixin(KeyMapping.class)
public interface KeyMappingInvoker {

    @Invoker("release")
    void invokeRelease();
}

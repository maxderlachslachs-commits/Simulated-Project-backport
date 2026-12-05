package foundry.veil.api.event;

import foundry.veil.api.client.render.shader.processor.ShaderPreProcessor;
import net.minecraft.server.packs.resources.ResourceProvider;

/**
 * Minimal backport shim for Veil's shader pre-processor registration event.
 *
 * <p>TODO 1.20.1 Veil-render deferred: never fired by the shim (no Veil shader compiler); exists so
 * registration lambdas compile.</p>
 */
@FunctionalInterface
public interface VeilAddShaderPreProcessorsEvent {

    void onRegisterShaderPreProcessors(ResourceProvider resourceProvider, Registry registry);

    interface Registry {

        void addPreprocessor(ShaderPreProcessor processor, boolean modifyImports);
    }
}

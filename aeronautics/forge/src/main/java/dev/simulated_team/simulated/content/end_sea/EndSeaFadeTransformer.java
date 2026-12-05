package dev.simulated_team.simulated.content.end_sea;

import foundry.veil.api.client.render.shader.processor.ShaderPreProcessor;

/**
 * Injects the end-sea depth fade into the chunk-layer vertex shaders.
 *
 * <p>TODO 1.20.1 Veil-render deferred: the original implementation parses the vanilla
 * {@code rendertype_*} vertex shaders with the glsl-processor library (not on the 1.20.1
 * classpath) and injects an {@code EndSeaCameraY} darkening term via Veil's shader compiler. The
 * shim's pre-processors are registered but never run, so this stays a structural no-op until the
 * Veil shader pipeline is ported.</p>
 */
public class EndSeaFadeTransformer implements ShaderPreProcessor {

    @Override
    public void modify(final Context ctx) {
        // TODO 1.20.1 Veil-render deferred: GLSL injection (EndSeaCameraY fade) needs glsl-processor
        // + the Veil shader compiler.
    }
}

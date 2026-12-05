package foundry.veil.api.client.render.shader.processor;

/**
 * Minimal backport shim for Veil's shader pre-processor hook.
 *
 * <p>The real 1.21 API hands implementations a parsed GLSL AST ({@code GlslTree} from the
 * glsl-processor library, which is not on the 1.20.1 classpath) and runs them while compiling Veil
 * shaders. The shim has no Veil shader compiler, so processors are registered but never invoked;
 * {@code modify} keeps only the context parameter so implementations compile without the AST
 * types.</p>
 *
 * <p>TODO 1.20.1 Veil-render deferred: real GLSL injection requires the Veil shader pipeline.</p>
 */
public interface ShaderPreProcessor {

    void modify(Context ctx);

    interface Context {

        /**
         * @return whether the shader being compiled is a vertex shader
         */
        boolean isVertex();
    }

    interface MinecraftContext extends Context {

        /**
         * @return the name of the vanilla shader instance being compiled (e.g. {@code rendertype_solid})
         */
        String shaderInstance();
    }
}

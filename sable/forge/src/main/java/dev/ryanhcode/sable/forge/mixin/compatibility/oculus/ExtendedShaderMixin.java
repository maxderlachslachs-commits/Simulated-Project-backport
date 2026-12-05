package dev.ryanhcode.sable.forge.mixin.compatibility.oculus;

import com.mojang.blaze3d.shaders.Uniform;
import dev.ryanhcode.sable.mixinterface.compatibility.iris.ExtendedShaderExtension;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Backport of upstream {@code common/src/main/java/dev/ryanhcode/sable/mixin/compatibility/iris/ExtendedShaderMixin.java}.
 *
 * <p>Three translations from 1.21.1:</p>
 * <ul>
 *     <li>Package segment {@code iris} -> {@code oculus}. On Forge 1.20.1 the Iris fork ships as
 *     Oculus ({@code modId="oculus"}), and {@code SableForgeMixinPlugin} gates every
 *     {@code dev.ryanhcode.sable.forge.mixin.compatibility.<modid>} package on that id being in the
 *     loading mod list — the same role upstream's {@code AbstractSableMixinPlugin} plays. The target
 *     class name is unchanged: Oculus 1.8.0 still ships
 *     {@code net.irisshaders.iris.pipeline.programs.ExtendedShader}.</li>
 *     <li>{@code tempMatrix4f}/{@code tempMatrix3f}/{@code tempFloats}/{@code tempFloats2} are
 *     {@code @Shadow @Final private} upstream; in Oculus 1.8.0 they are non-final package fields, so
 *     {@code @Final} is dropped on those four. {@code modelViewInverse}/{@code normalMatrix} are
 *     final there and keep it.</li>
 *     <li>{@code remap = false}. Upstream omits it because NeoForge 1.21.1 runs in Mojmap, where remap
 *     is a no-op. Forge 1.20.1 runs in SRG, and every member declared here ({@code ExtendedShader} and
 *     its six fields) is mod-owned and has no SRG spelling — the same reason the sibling
 *     {@code compatibility/create/*}, {@code compatibility/flywheel/*} and
 *     {@code compatibility/embeddium/*} mixins all carry it. The {@code MODEL_VIEW_MATRIX} read in the
 *     method body is remapped by the normal class remapper regardless of this flag.</li>
 * </ul>
 *
 * <p>The mixin lives in the forge module rather than common because common compiles without any mod
 * jars on the classpath, and the Mixin annotation processor has to resolve {@code ExtendedShader}.</p>
 */
@Mixin(value = ExtendedShader.class, remap = false)
public class ExtendedShaderMixin implements ExtendedShaderExtension {

    @Shadow
    @Final
    private Uniform modelViewInverse;

    @Shadow
    @Final
    private Uniform normalMatrix;

    @Shadow
    private Matrix4f tempMatrix4f;

    @Shadow
    private Matrix3f tempMatrix3f;

    @Shadow
    private float[] tempFloats;

    @Shadow
    private float[] tempFloats2;

    @Unique
    @Override
    public void sable$refreshModelMatrices() {
        final Uniform modelView = ((ShaderInstance) (Object) this).MODEL_VIEW_MATRIX;

        if (modelView != null) {
            if (this.modelViewInverse != null) {
                this.modelViewInverse.set(this.tempMatrix4f.set(modelView.getFloatBuffer()).invert().get(this.tempFloats));
                this.modelViewInverse.upload();
            }

            if (this.normalMatrix != null) {
                this.normalMatrix.set(this.tempMatrix3f.set(this.tempMatrix4f.set(modelView.getFloatBuffer())).invert().transpose().get(this.tempFloats2));
                this.normalMatrix.upload();
            }
        }
    }
}

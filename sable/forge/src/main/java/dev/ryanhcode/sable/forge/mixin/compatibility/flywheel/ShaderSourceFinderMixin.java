package dev.ryanhcode.sable.forge.mixin.compatibility.flywheel;

import dev.ryanhcode.sable.Sable;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Forces Flywheel to read Sable's GLSL overrides instead of Flywheel's own bundled copies.
 *
 * <p><b>The bug.</b> Sable ships ten forks of Flywheel's shader sources under
 * {@code assets/flywheel/flywheel/**} that extend the shading API for sub-level lighting scenes:
 * {@code _flw_unpackMatrices} grows from 3 to 6 parameters (the {@code Matrices} struct gains
 * {@code sceneID} / {@code skyLightScale} / {@code lightingSceneMatrix}) and {@code flw_light} grows from
 * {@code (vec3, vec3, out FlwLightAo)} to {@code (uint, vec3, vec3, ivec3, out FlwLightAo)}. Those forks
 * rely on plainly out-prioritising Flywheel's pack, which holds on NeoForge upstream but NOT here: at
 * runtime the resolution came out MIXED — the call sites loaded from Sable while the declarations loaded
 * from stock Flywheel. Proven from the compile log: {@code flywheel:internal/indirect/main.vert} reported
 * the 6-argument call at line 43 (stock has 3 there) and {@code flywheel:light/smooth_when_embedded.glsl}
 * reported its call at lines 9-11 (stock has it at 3-5) — both Sable's — yet the compiler resolved
 * {@code _flw_unpackMatrices} and {@code flw_light} to the 3-parameter stock declarations:</p>
 *
 * <pre>
 * error: C1104: too many parameters in function call    --&gt; flywheel:internal/indirect/main.vert
 * error: C1113: actual parameter #3 must be same type as formal out parameter ("light")
 * </pre>
 *
 * <p>Both pipelines therefore failed to build and Flywheel shut itself off
 * ({@code Flywheel backend fell back from 'flywheel:indirect' to 'flywheel:off'}), costing every instanced
 * Create visual its fast path and disabling sub-level visual embedding wholesale.</p>
 *
 * <p><b>The fix.</b> Rather than fight pack ordering — whose per-file outcome could not be pinned down
 * statically — Sable's copies are shipped a second time under its OWN namespace,
 * {@code assets/sable/flywheel_overrides/**}, where nothing can shadow them, and are substituted here.
 * {@code ShaderSources$SourceFinder#readResource} is the single choke point through which every source
 * passes: {@code rootLoad} calls it for the files swept up by {@code listResources}, and
 * {@code load}/{@code recursiveLoad} call it for every {@code #include}. Swapping the {@link Resource}
 * argument leaves Flywheel's own parsing, caching and error reporting untouched, so both paths now
 * agree by construction and the file set can no longer be mixed.</p>
 *
 * <p>The first substitution of each location logs the pack that would otherwise have won, which records
 * the ordering that caused this for good.</p>
 *
 * <p>Gated on mod id {@code flywheel} by {@code SableForgeMixinPlugin} through its package.
 * {@code targets} is a string because the target is a private nested class; {@code remap = false} because
 * it is mod-owned. {@code require = 1} is deliberate (this config's default): if a future Flywheel renames
 * {@code readResource} we want a loud boot failure rather than a silent slide back into a dead backend —
 * see the project's "require=0 masks dead injectors" rule.</p>
 */
@Mixin(targets = "dev.engine_room.flywheel.backend.glsl.ShaderSources$SourceFinder", remap = false)
public class ShaderSourceFinderMixin {

    @Unique
    private static final String SABLE_FLYWHEEL_PREFIX = "flywheel/";

    @Unique
    private static final String SABLE_OVERRIDE_PREFIX = "flywheel_overrides/";

    /**
     * Locations already reported, so the diagnostic prints once per file rather than once per reload.
     */
    @Unique
    private static final Set<String> sable$reported = ConcurrentHashMap.newKeySet();

    @Shadow
    @Final
    private ResourceManager manager;

    /**
     * Substitutes Sable's own copy of a Flywheel shader source, when one exists, for whatever the resource
     * stack resolved to. Any location Sable does not override is passed through untouched.
     */
    @ModifyVariable(method = "readResource", at = @At("HEAD"), argsOnly = true, require = 1)
    private Resource sable$useSableShaderOverride(final Resource resolved, final ResourceLocation loc, final Resource resource) {
        if (!"flywheel".equals(loc.getNamespace())) {
            return resolved;
        }

        // readResource is reached with BOTH spellings: rootLoad hands it the listResources location, which
        // still carries the SHADER_DIR prefix (flywheel:flywheel/internal/...), while load() hands it the
        // canonical name the #include directive used, already stripped (flywheel:internal/...) - that
        // stripped form is what Flywheel prints in its compile errors. Normalise before mapping.
        final String path = loc.getPath().startsWith(SABLE_FLYWHEEL_PREFIX)
                ? loc.getPath().substring(SABLE_FLYWHEEL_PREFIX.length())
                : loc.getPath();

        final ResourceLocation override = new ResourceLocation(Sable.MOD_ID, SABLE_OVERRIDE_PREFIX + path);

        final Optional<Resource> sableCopy = this.manager.getResource(override);
        if (sableCopy.isEmpty()) {
            // Not one of the ten files Sable forks - Flywheel's own source is correct here.
            return resolved;
        }

        if (sable$reported.add(loc.toString())) {
            Sable.LOGGER.info("Flywheel shader override: {} resolved to pack '{}'; substituting Sable's copy from {}",
                    loc, resolved.sourcePackId(), override);
        }

        return sableCopy.get();
    }
}

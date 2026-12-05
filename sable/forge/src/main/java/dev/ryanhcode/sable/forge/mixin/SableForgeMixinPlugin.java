package dev.ryanhcode.sable.forge.mixin;

import dev.ryanhcode.sable.annotation.MixinModVersionConstraint;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;
import org.spongepowered.asm.util.Annotations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.20.1 backport of upstream's AbstractSableMixinPlugin gating (Forge edition).
 *
 * <p>Mixins under {@code dev.ryanhcode.sable.forge.mixin.compatibility.<modid>...} are only applied
 * when {@code <modid>} is present in the loading mod list. {@code LoadingModList} is populated
 * before mixin application starts, and jarjar-nested mods (e.g. flywheel inside Create) are
 * discovered as regular mod files, so both {@code create} and {@code flywheel} resolve here.</p>
 *
 * <p>Presence alone is not the whole gate: a compatibility mixin may additionally carry
 * {@link MixinModVersionConstraint}, restricting it to a Maven version range of that same mod.
 * Both checks must pass, exactly as in upstream's {@code AbstractSableMixinPlugin}.</p>
 */
public class SableForgeMixinPlugin implements IMixinConfigPlugin {

    private static final String COMPAT_PREFIX = "dev.ryanhcode.sable.forge.mixin.compatibility.";

    private final Map<String, Boolean> modLoadedCache = new HashMap<>();

    @Override
    public void onLoad(final String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        if (!mixinClassName.startsWith(COMPAT_PREFIX)) {
            return true;
        }

        final String rest = mixinClassName.substring(COMPAT_PREFIX.length());
        final int dot = rest.indexOf('.');
        if (dot < 0) {
            return true;
        }

        final String modId = rest.substring(0, dot);
        final boolean loaded = this.modLoadedCache.computeIfAbsent(modId,
                id -> LoadingModList.get() != null && LoadingModList.get().getModFileById(id) != null);

        return loaded && MixinConstraints.handleClassAnnotation(mixinClassName, modId);
    }

    @Override
    public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
    }

    /**
     * Port of upstream's {@code AbstractSableMixinPlugin.MixinConstraints}. The structure is
     * deliberately unchanged — read the mixin's own class node through {@link MixinService}, look for
     * {@link MixinModVersionConstraint} among its {@code visibleAnnotations}, and test the installed
     * version against a Maven {@link VersionRange}. Only the version lookup differs.
     */
    private static final class MixinConstraints {

        private static final Logger LOGGER = LoggerFactory.getLogger("Sable Mixin Constraints");

        private static final Map<String, ArtifactVersion> MOD_VERSION_CACHE = new HashMap<>();

        private MixinConstraints() {
        }

        static boolean handleClassAnnotation(final String mixinClassName, final String modId) {
            try {
                final List<AnnotationNode> annotations =
                        MixinService.getService().getBytecodeProvider().getClassNode(mixinClassName).visibleAnnotations;

                if (annotations == null) {
                    return true;
                }

                return shouldApply(annotations, modId);
            } catch (final Throwable t) {
                throw new RuntimeException(t);
            }
        }

        static boolean shouldApply(final List<AnnotationNode> annotations, final String modId)
                throws InvalidVersionSpecificationException {
            for (final AnnotationNode annotation : annotations) {
                if (!annotation.desc.equals(Type.getDescriptor(MixinModVersionConstraint.class))) {
                    continue;
                }

                final String spec = Annotations.getValue(annotation, "value");
                final VersionRange range = VersionRange.createFromVersionSpec(spec);
                final ArtifactVersion version = MOD_VERSION_CACHE.computeIfAbsent(modId, MixinConstraints::lookUpVersion);

                if (version == null) {
                    // Not reachable through shouldApplyMixin (the mod is known to be present by then),
                    // so this only guards a direct call. Keep the pre-constraint behaviour rather than
                    // silently dropping a mixin on an unexplained lookup failure.
                    LOGGER.warn("Could not resolve a version for mod '{}'; applying the mixin as if unconstrained ({}).", modId, spec);
                    return true;
                }

                return range.containsVersion(version);
            }

            return true;
        }

        /**
         * 1.20.1: upstream resolves this through {@code SableLoaderPlatform#getModVersion}, whose Forge
         * implementation goes through {@code ModList} — and {@code ModList} does not exist yet while a
         * mixin config plugin runs. {@link LoadingModList} is the only mod registry populated this
         * early, which is also what the presence check above already relies on.
         *
         * <p>The per-file {@code ModFileInfo#versionString()} is not used: one jar can declare several
         * mods (Create ships flywheel and ponder inside it), and the constraint is written against a
         * specific mod id, so the id is matched inside the file. Forge hands back an
         * {@link ArtifactVersion} directly, so unlike upstream there is no string round-trip.</p>
         */
        @Nullable
        private static ArtifactVersion lookUpVersion(final String modId) {
            if (LoadingModList.get() == null) {
                return null;
            }

            final ModFileInfo file = LoadingModList.get().getModFileById(modId);
            if (file == null) {
                return null;
            }

            for (final IModInfo mod : file.getMods()) {
                if (mod.getModId().equals(modId)) {
                    return mod.getVersion();
                }
            }

            return null;
        }
    }
}

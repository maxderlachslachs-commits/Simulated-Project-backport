package dev.eriksonn.aeronautics.plugin;

// 1.20.1: the aeronautics render.iris mixins are unregistered (see aeronautics.mixins.json), so this
// plugin has no Iris branch. The Veil shim's IrisCompat (added for Sable's ExtendedShaderMixin) is
// deliberately not consulted here.
import foundry.veil.api.compat.SodiumCompat;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class AeroMixinPlugin implements IMixinConfigPlugin {
    private boolean sodiumPresent;

    @Override
    public void onLoad(final String mixinPackage) {
        // 1.20.1: the Veil shim's SodiumCompat always reports false (vanilla renderer path only).
        this.sodiumPresent = SodiumCompat.isLoaded();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        if (mixinClassName.startsWith("dev.eriksonn.aeronautics.mixin.render.vanilla")) {
            return !this.sodiumPresent;
        }

        if (mixinClassName.startsWith("dev.eriksonn.aeronautics.mixin.render.sodium")) {
            return this.sodiumPresent;
        }

        // 1.20.1: render.iris mixins are unregistered (TODO 1.20.1 Veil-render deferred).

        return true;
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
}

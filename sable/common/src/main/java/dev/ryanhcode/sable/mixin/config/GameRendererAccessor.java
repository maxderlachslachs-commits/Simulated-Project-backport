package dev.ryanhcode.sable.mixin.config;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * 1.20.1 backport note: 1:1 port — the {@code shaders} field exists with the same name and type
 * on 1.20.1 (javap-verified: {@code private final Map<String, ShaderInstance> shaders}).
 */
@Mixin(GameRenderer.class)
public interface GameRendererAccessor {

    @Accessor
    Map<String, ShaderInstance> getShaders();
}

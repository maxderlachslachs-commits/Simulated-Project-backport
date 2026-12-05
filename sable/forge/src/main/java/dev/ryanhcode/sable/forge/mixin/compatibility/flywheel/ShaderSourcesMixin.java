package dev.ryanhcode.sable.forge.mixin.compatibility.flywheel;

import dev.engine_room.flywheel.backend.glsl.ShaderSources;
import org.spongepowered.asm.mixin.Mixin;

// Intentionally empty (mirrors upstream): sable's flywheel shader patches are shipped as
// assets/flywheel resource-pack overrides; this stub is kept for parity with upstream's config.
@Mixin(value = ShaderSources.class, remap = false)
public class ShaderSourcesMixin {
}

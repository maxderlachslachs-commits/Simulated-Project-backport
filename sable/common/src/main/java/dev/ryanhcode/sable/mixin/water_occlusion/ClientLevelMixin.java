package dev.ryanhcode.sable.mixin.water_occlusion;

import dev.ryanhcode.sable.mixinterface.water_occlusion.WaterOcclusionContainerHolder;
import dev.ryanhcode.sable.platform.SablePlatform;
import dev.ryanhcode.sable.sublevel.water_occlusion.ClientWaterOcclusionContainer;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a {@link WaterOcclusionContainer} to the server levels
 *
 * <p>1.20.1 backport: verbatim from upstream. The {@code @Unique} field initializer is an OBJECT
 * initializer (method-call result), which this toolchain's Mixin (0.8.5/architectury) does transplant —
 * same proven pattern as {@code plot.LevelsMixin}'s {@code sable$plotContainer}; only primitive
 * initializers are dropped (see project audit rule).</p>
 */
@Mixin(ClientLevel.class)
public class ClientLevelMixin implements WaterOcclusionContainerHolder {

    @Unique
    private final WaterOcclusionContainer<?> sable$waterOcclusionContainer = this.sable$createWaterOcclusionContainer();

    @Unique
    private WaterOcclusionContainer<?> sable$createWaterOcclusionContainer() {
        final Level self = (Level) (Object) this;
        if (SablePlatform.INSTANCE.isWrappedLevel(self)) {
            return null;
        }
        return ClientWaterOcclusionContainer.create(self);
    }

    @Override
    public WaterOcclusionContainer<?> sable$getWaterOcclusionContainer() {
        return this.sable$waterOcclusionContainer;
    }
}

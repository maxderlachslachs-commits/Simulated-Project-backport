package dev.simulated_team.simulated.mixin.ponder;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.simulated_team.simulated.mixin_interface.ponder.TextWindowElementExtension;
import net.createmod.ponder.foundation.element.TextWindowElement;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TextWindowElement.class)
public class TextWindowElementMixin implements TextWindowElementExtension {
    @Unique
    boolean simulated$shouldHidePointer = false;

    @Override
    public void simulated$hidePointer() {
        this.simulated$shouldHidePointer = true;
    }

    // 1.20.1: remap=false for the mod method; @At keeps remap=true so the MC target is refmapped for prod
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fillGradient(IIIIIII)V", ordinal = 0, remap = true), remap = false)
    public void simulated$removePointer(final GuiGraphics instance, final int x1, final int y1, final int x2, final int y2, final int z, final int colorFrom, final int colorTo, final Operation<Void> original) {
        if (this.simulated$shouldHidePointer) return;
        original.call(instance, x1, y1, x2, y2, z, colorFrom, colorTo);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fillGradient(IIIIIII)V", ordinal = 1, remap = true), remap = false)
    public void simulated$removePointerTwoTheSqueakuel(final GuiGraphics instance, final int x1, final int y1, final int x2, final int y2, final int z, final int colorFrom, final int colorTo, final Operation<Void> original) {
        if (this.simulated$shouldHidePointer) return;
        original.call(instance, x1, y1, x2, y2, z, colorFrom, colorTo);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(FF)F"), remap = false)
    public float simulated$shiftItALittleToTheLeftIfThereIsntALine(final float a, final float b, final Operation<Float> original) {
        if (this.simulated$shouldHidePointer) {
            return original.call(a, b - 50);
        }
        return original.call(a, b);
    }
}

package dev.simulated_team.simulated.mixin.hold_interaction;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.util.SimDistUtil;
import dev.simulated_team.simulated.util.click_interactions.InteractCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    // 1.20.1: DO NOT capture turnPlayer locals by LVT ordinal. Forge's binpatch recompiles MouseHandler
    // from decompiled source, which REALLOCATES local slots: in the vanilla/loom jar the turn deltas sit
    // at slots 5/7 (= double ordinals 2/3 at the turn() callsite), but in the production Forge client jar
    // (forge-1.20.1-47.4.10-client.jar, javap-verified: d0,d1 then d4,d5,d6 = sensitivity chain at slots
    // 5/7/9 and the deltas d2,d3 at slots 11/13) ordinals 2/3 are the SENSITIVITY CONSTANTS. The old
    // capture therefore fed onMouseMove a constant (~0.5, ~0.125) every frame regardless of mouse motion
    // - hold-interaction GUIs (Throttle Lever / Physics Assembler) opened but never reacted to the mouse.
    // Wrapping the LocalPlayer.turn(DD)V call is layout-independent and 1:1 with upstream semantics:
    // upstream captured exactly turn()'s two arguments (x delta, y delta * invert) and cancelled before
    // the call (nothing else follows it in turnPlayer on either version).
    @WrapOperation(method = "turnPlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void simulated$turnPlayer(final LocalPlayer instance, final double yawDelta, final double pitchDelta,
                                      final Operation<Void> original) {
        if (SimDistUtil.getClientPlayer() != null && !SimDistUtil.getClientPlayer().isSpectator()) {
            final InteractCallback.Result status = SimulatedCommonClientEvents.onMouseMove(yawDelta, pitchDelta);
            if (status.cancelled()) {
                return; // skip the vanilla camera turn, like upstream's ci.cancel() before the call
            }
        }
        original.call(instance, yawDelta, pitchDelta);
    }

    @Inject(method = "onPress",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0),
            cancellable = true)
    private void simulated$preOnPress(final long windowPointer, final int button, final int action, final int modifiers, final CallbackInfo ci, @Local(ordinal = 1, argsOnly = true) final int i, @Local(argsOnly = true, ordinal = 0) final long l) {
        if (SimDistUtil.getClientPlayer() != null && !SimDistUtil.getClientPlayer().isSpectator()) {
            final InteractCallback.Result status = SimulatedCommonClientEvents.onBeforeMouseInput(InteractCallback.Input.mouse(button), modifiers, action);
            if (status.cancelled()) {
                ci.cancel();
            }
        }
    }

    // 1.20.1: no horizontal scroll (added 1.20.2+), and NO local capture by ordinal here either: Forge's
    // binpatched onScroll inserts an extra `offset` double (macOS shift-scroll fallback, slot 7) BEFORE
    // the sensitivity-scaled delta, so at the getOverlay anchor the scaled delta is double ordinal 2 in
    // the vanilla/loom jar but ordinal 3 in the Forge runtime jar (javap-verified). Capture nothing but
    // the (layout-stable) parameters and recompute the scaled delta exactly like the Forge runtime does.
    @Inject(method = "onScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0),
            cancellable = true)
    private void simulated$preOnScroll(final long windowPointer, final double xOffset, final double yOffset, final CallbackInfo ci) {
        if (SimDistUtil.getClientPlayer() != null && !SimDistUtil.getClientPlayer().isSpectator()) {
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.options == null) {
                return;
            }

            // Forge 1.20.1 parity: on macOS a shift-scroll reports the delta on the x axis.
            double offset = yOffset;
            if (Minecraft.ON_OSX && yOffset == 0.0) {
                offset = xOffset;
            }

            final double scrollDelta = (minecraft.options.discreteMouseScroll().get() ? Math.signum(offset) : offset)
                    * minecraft.options.mouseWheelSensitivity().get();

            final InteractCallback.Result status = SimulatedCommonClientEvents.onMouseScroll(0.0, scrollDelta);
            if (status.cancelled()) {
                ci.cancel();
            }
        }
    }
}

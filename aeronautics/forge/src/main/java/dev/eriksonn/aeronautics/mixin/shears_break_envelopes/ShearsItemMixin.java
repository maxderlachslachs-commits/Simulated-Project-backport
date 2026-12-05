package dev.eriksonn.aeronautics.mixin.shears_break_envelopes;

import dev.eriksonn.aeronautics.index.AeroTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1: the Tool data component (and ShearsItem#createToolProperties) is 1.20.5+. The former
// Tool.Rule.overrideSpeed(ENVELOPE, 5.0f) rule maps onto ShearsItem#getDestroySpeed here.
@Mixin(ShearsItem.class)
public class ShearsItemMixin {
	@Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
	private void aeronautics$envelopeDestroySpeed(final ItemStack stack, final BlockState state, final CallbackInfoReturnable<Float> cir) {
		// he will tell you it is false but his mouth can only say lies
		if (state.is(AeroTags.BlockTags.ENVELOPE)) {
			cir.setReturnValue(5.0f);
		}
	}
}

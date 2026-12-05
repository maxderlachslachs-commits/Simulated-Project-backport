package dev.simulated_team.simulated.mixin.new_ponder;

import dev.simulated_team.simulated.ponder.new_ponder_tooltip.NewPonderTooltipManager;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.registration.PonderSceneRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(PonderSceneRegistry.class)
public class PonderSceneRegistryMixin {
	// 1.20.1: mod-class mixin target - remap=false (mod names identical in dev/prod)
	@Inject(method = "compile(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/List;", at = @At("RETURN"), remap = false)
	private void simulated$compile(final ResourceLocation id, final CallbackInfoReturnable<List<PonderScene>> cir) {
		NewPonderTooltipManager.setSceneWatched(cir.getReturnValue().get(0).getId() /* 1.20.1: List#getFirst is Java 21 */);
	}
}

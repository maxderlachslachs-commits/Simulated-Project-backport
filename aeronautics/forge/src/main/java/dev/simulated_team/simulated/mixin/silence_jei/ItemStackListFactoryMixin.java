package dev.simulated_team.simulated.mixin.silence_jei;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.simulated_team.simulated.service.SimTabService;
import mezz.jei.library.plugins.vanilla.ingredients.ItemStackListFactory;
import net.minecraft.world.item.CreativeModeTab;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1: remap = false — the target is a JEI class calling log4j, nothing SRG-mapped is involved,
// and the Forge/loom mixin AP otherwise errors trying to find obfuscation mappings for the targets.
//
// 1.20.1: JEI 15 moved these log calls between builds, so each message is wrapped once per layout:
//   - 15.20 (compiled against): create() logs inline; addFromTab() uses error(String, Object, Object).
//   - 15.56: create()'s per-tab body is a lambda; addFromTab() uses error(String, Object, Object, Object).
// Only one layout exists in any given JEI, so every injector is require = 0 - with the config's
// defaultRequire = 1 the absent layout would otherwise crash the client the moment JEI loads this class.
@Pseudo
@Mixin(value = ItemStackListFactory.class, remap = false)
public class ItemStackListFactoryMixin {

	@WrapOperation(method = "create", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", ordinal = 0), require = 0)
	private static void simulated$error(final Logger instance, final String string, final Object o, final Object o1, final Operation<Void> original, @Local final CreativeModeTab tab) {
		if(tab != SimTabService.INSTANCE.getCreativeTab()) {
			original.call(instance, string, o, o1);
		}
	}

	// 1.20.1: JEI 15.56 layout of the injector above - the same "Item Group crashed while building
	// contents" error, now the first error(String, Object, Object) in create()'s per-tab lambda. Matched
	// by pattern because javac numbers lambdas; the other create lambdas have no such call.
	@WrapOperation(method = "/^lambda\\$create\\$\\d+$/", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", ordinal = 0), require = 0)
	private static void simulated$errorInCreateLambda(final Logger instance, final String string, final Object o, final Object o1, final Operation<Void> original, @Local final CreativeModeTab tab) {
		if(tab != SimTabService.INSTANCE.getCreativeTab()) {
			original.call(instance, string, o, o1);
		}
	}

	// 1.20.1: JEI 15's addFromTab logs through the two-arg Logger#error(String, Object, Object)
	// overload (JEI 19 used the three-arg one), so the wrapped target and handler lose a parameter.
	@WrapOperation(method = "addFromTab", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", ordinal = 0), require = 0)
	private static void simulated$errorFromTab(final Logger instance, final String string, final Object o, final Object o1, final Operation<Void> original, @Local(argsOnly = true) final CreativeModeTab tab) {
		if(tab != SimTabService.INSTANCE.getCreativeTab()) {
			original.call(instance, string, o, o1);
		}
	}

	// 1.20.1: JEI 15.56 layout of the injector above - the "Found an empty itemStack" error gained the
	// stack's error info and went back to the three-arg overload.
	@WrapOperation(method = "addFromTab", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V", ordinal = 0), require = 0)
	private static void simulated$errorFromTabWithInfo(final Logger instance, final String string, final Object o, final Object o1, final Object o2, final Operation<Void> original, @Local(argsOnly = true) final CreativeModeTab tab) {
		if(tab != SimTabService.INSTANCE.getCreativeTab()) {
			original.call(instance, string, o, o1, o2);
		}
	}
}

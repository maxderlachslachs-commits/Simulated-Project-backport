package dev.simulated_team.simulated.mixin.world_presets;

import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import dev.simulated_team.simulated.mixin_interface.PrimaryLevelDataExtension;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelVersion;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PrimaryLevelData.class)
public class PrimaryLevelDataMixin implements PrimaryLevelDataExtension {

	@Unique
	private static final String simulated$WORLD_PRESET_KEY = "simulated:world_preset";

	@Shadow private EndDragonFight.Data endDragonFightData;
	@Unique
	private ResourceLocation simulated$worldPresetKey = null; // Mixin drops instance field initializers - defaulted lazily in getPreset()

	// 1.20.1: parse takes (Dynamic, DataFixer, int, CompoundTag, LevelSettings, LevelVersion,
	// SpecialWorldProperty, WorldOptions, Lifecycle) - 1.21 slimmed it to 5 params; capture ALL
	// nine (NONE-or-ALL) and drop remap=false so the AP validates + refmap covers production.
	@Inject(method = "parse", at = @At("RETURN"))
	private static <T> void simulated$parse(final Dynamic<T> dynamic, final DataFixer dataFixer, final int version, final CompoundTag playerTag, final LevelSettings levelSettings, final LevelVersion levelVersion, final PrimaryLevelData.SpecialWorldProperty specialWorldProperty, final WorldOptions worldOptions, final Lifecycle lifecycle, final CallbackInfoReturnable<PrimaryLevelData> cir) {
		final DataResult<String> string = dynamic.get(simulated$WORLD_PRESET_KEY).asString();
		if(string.result().isPresent()) { // 1.20.1: DFU has no DataResult#isSuccess
			((PrimaryLevelDataExtension) cir.getReturnValue()).setPreset(new ResourceLocation(string.getOrThrow(false, e -> {})) /* 1.20.1 */);
		}
	}

	// 1.20.1: signature matches (RegistryAccess, CompoundTag, CompoundTag) - remap=false removed so
	// the refmap entry is generated (required once the mod is remapped out of named mappings).
	@Inject(method = "setTagData", at = @At("TAIL"))
	private void simulated$setTagData(final RegistryAccess registryAccess, final CompoundTag compoundTag, final CompoundTag compoundTag2, final CallbackInfo ci) {
		compoundTag.putString(simulated$WORLD_PRESET_KEY, this.getPreset().toString());
	}

	@Override
	public ResourceLocation getPreset() {
		// Mixin never runs the field initializer, so default lazily instead of NPEing on save
		return this.simulated$worldPresetKey != null ? this.simulated$worldPresetKey : WorldPresets.NORMAL.location();
	}

	@Override
	public void setPreset(final ResourceLocation resourceLocation) {
		this.simulated$worldPresetKey = resourceLocation;
	}

	@Override
	public void setEndDragonFight(final EndDragonFight.Data endDragonFight) {
		this.endDragonFightData = endDragonFight;
	}
}

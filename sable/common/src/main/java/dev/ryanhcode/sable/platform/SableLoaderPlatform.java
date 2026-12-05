package dev.ryanhcode.sable.platform;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import java.nio.file.Path;

@ApiStatus.Internal
public interface SableLoaderPlatform {
	SableLoaderPlatform INSTANCE = SablePlatformUtil.load(SableLoaderPlatform.class);

	String getModVersion(String modId);

	/**
	 * Upstream reaches mod presence through {@code Veil.platform().isModLoaded(modId)}
	 * (AbstractSableMixinPlugin#shouldApplyMixin). The Veil shim has no platform accessor, so the
	 * probe lives here; {@code foundry.veil.api.compat.IrisCompat} is the caller.
	 */
	boolean isModLoaded(String modId);

	/**
	 * @return the absolute game directory for the current loader, or <code>null</code> if it could not be found
	 */
	@Nullable
	Path getGameDirectory();
}

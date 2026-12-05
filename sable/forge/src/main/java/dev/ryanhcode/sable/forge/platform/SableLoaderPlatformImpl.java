package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SableLoaderPlatform;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;

@ApiStatus.Internal
public class SableLoaderPlatformImpl implements SableLoaderPlatform {

    @Override
    public String getModVersion(final String modId) {
        // NeoForge: LoadingModList.get().getModFileById(modId).versionString()
        // Forge 1.20.1: resolve through ModList for a runtime-safe lookup.
        return ModList.get()
                .getModContainerById(modId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse(null);
    }

    @Override
    public boolean isModLoaded(final String modId) {
        // NeoForge: Veil.platform().isModLoaded(modId)
        // Forge 1.20.1: ModList, same null-guard as FlywheelCompatForge#FLYWHEEL_LOADED.
        return ModList.get() != null && ModList.get().isLoaded(modId);
    }

    /**
     * Added upstream in 2.0.5 for the reworked Rapier native directory locator.
     * Forge 1.20.1 equivalent of NeoForge's {@code FMLPaths.GAMEDIR}.
     */
    @Override
    public Path getGameDirectory() {
        return FMLPaths.GAMEDIR.get();
    }
}

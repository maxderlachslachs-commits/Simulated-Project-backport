package foundry.veil.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.Map;

/**
 * Minimal backport shim for Veil's {@code CodecReloadListener}.
 *
 * <p>Fully functional (Aeronautics loads real gameplay data through this — e.g. creative-tab
 * sections and sound files): scans all JSONs matched by the {@link FileToIdConverter}, parses each
 * through the codec, and hands the id-to-value map to {@link #apply}. Failed entries are logged and
 * skipped, matching upstream behaviour.</p>
 */
public abstract class CodecReloadListener<T> extends SimplePreparableReloadListener<Map<ResourceLocation, T>> {

    private static final Logger LOGGER = LogUtils.getLogger();

    protected final Codec<T> codec;
    protected final FileToIdConverter converter;

    protected CodecReloadListener(final Codec<T> codec, final FileToIdConverter converter) {
        this.codec = codec;
        this.converter = converter;
    }

    @Override
    protected Map<ResourceLocation, T> prepare(final ResourceManager resourceManager, final ProfilerFiller profiler) {
        final Map<ResourceLocation, T> data = new Object2ObjectOpenHashMap<>();

        for (final Map.Entry<ResourceLocation, Resource> entry : this.converter.listMatchingResources(resourceManager).entrySet()) {
            final ResourceLocation location = entry.getKey();
            final ResourceLocation id = this.converter.fileToId(location);

            try (final Reader reader = entry.getValue().openAsReader()) {
                final JsonElement json = JsonParser.parseReader(reader);
                this.codec.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> LOGGER.error("Couldn't parse data file {} from {}: {}", id, location, error))
                        .ifPresent(value -> data.put(id, value));
            } catch (final Exception e) {
                LOGGER.error("Couldn't read data file {} from {}", id, location, e);
            }
        }

        return data;
    }
}

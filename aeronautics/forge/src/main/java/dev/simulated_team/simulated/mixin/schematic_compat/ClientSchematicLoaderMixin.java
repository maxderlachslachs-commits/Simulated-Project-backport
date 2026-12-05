package dev.simulated_team.simulated.mixin.schematic_compat;

import com.simibubi.create.content.schematics.client.ClientSchematicLoader;
import com.simibubi.create.foundation.utility.CreatePaths;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.SimSchematicCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

// 1.20.1: when the schematic list refreshes, tell the player in chat which files were saved on 1.21
// (they get converted on load, see SchematicItemMixin) and which of their blocks this pack lacks.
// Scanned off-thread; each file is reported once per name/size/mtime.
@Mixin(ClientSchematicLoader.class)
public class ClientSchematicLoaderMixin {

    @Unique
    private static final Set<String> SIMULATED$SEEN = ConcurrentHashMap.newKeySet();

    @Inject(method = "refresh", at = @At("RETURN"), remap = false)
    private void simulated$reportLegacySchematics(final CallbackInfo ci) {
        Util.backgroundExecutor().execute(ClientSchematicLoaderMixin::simulated$scan);
    }

    @Unique
    private static void simulated$scan() {
        try (final Stream<Path> paths = Files.list(CreatePaths.SCHEMATICS_DIR)) {
            paths.filter(path -> !Files.isDirectory(path) && path.getFileName().toString().endsWith(".nbt"))
                    .forEach(ClientSchematicLoaderMixin::simulated$examine);
        } catch (final IOException ignored) {
        }
    }

    @Unique
    private static void simulated$examine(final Path path) {
        final String key;
        try {
            key = path.getFileName() + "|" + Files.size(path) + "|" + Files.getLastModifiedTime(path).toMillis();
        } catch (final IOException e) {
            return;
        }
        if (!SIMULATED$SEEN.add(key)) {
            return;
        }

        final CompoundTag nbt;
        try (final DataInputStream stream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(path, StandardOpenOption.READ))))) {
            nbt = NbtIo.read(stream, new NbtAccounter(0x20000000L));
        } catch (final IOException e) {
            Simulated.LOGGER.warn("[SCHEMATIC-COMPAT] Could not read {} while checking its version", path.getFileName(), e);
            return;
        }

        if (!SimSchematicCompat.needsConversion(nbt)) {
            return;
        }

        final SimSchematicCompat.Result result = SimSchematicCompat.convert(nbt);
        final String name = path.getFileName().toString();
        simulated$tell(Component.literal(name + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("built on 1.21, converting on the fly").withStyle(ChatFormatting.YELLOW)));
        if (!result.missingBlocks.isEmpty()) {
            simulated$tell(Component.literal("  " + result.missingBlocks.size() + " block type(s) missing here, they will place as air: "
                    + SimSchematicCompat.describeMissing(result.missingBlocks, 6)).withStyle(ChatFormatting.RED));
        }
    }

    @Unique
    private static void simulated$tell(final Component message) {
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            final LocalPlayer player = minecraft.player;
            if (player != null) {
                player.displayClientMessage(message, false);
            }
        });
    }
}

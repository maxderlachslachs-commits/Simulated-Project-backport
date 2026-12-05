package dev.simulated_team.simulated.neoforge.service.compat;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import dan200.computercraft.api.network.wired.WiredElement;
import dan200.computercraft.api.peripheral.IPeripheral;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.service.compat.SimPeripheralService;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 1.20.1: CC: Tweaked on Forge has no {@code PeripheralCapability}/{@code WiredElementCapability}
 * (those are the NeoForge 1.20.5+ entry points the upstream service registered through
 * {@code RegisterCapabilitiesEvent}). On Forge 1.20.1 peripherals go through the public
 * {@link ForgeComputerCraftAPI#registerPeripheralProvider} hook, and wired elements are exposed
 * through CC's Forge capability — re-created here via {@link CapabilityToken} (Forge capabilities
 * are keyed by type name, so this is the exact instance CC's modems query) and attached with
 * {@link AttachCapabilitiesEvent}. Only touched behind the isLoaded("computercraft") gate in
 * {@code SimulatedNeoForge}.
 */
public class NeoForgeSimPeripheralService implements SimPeripheralService {

    private static final List<Entry<BlockEntity, IPeripheral>> PERIPHERALS = new ArrayList<>();
    private static final List<Entry<BlockEntity, WiredElement>> WIRED_ELEMENTS = new ArrayList<>();

    // Same token type CC's dan200.computercraft.shared.Capabilities uses — resolves to CC's instance.
    private static final Capability<WiredElement> CAPABILITY_WIRED_ELEMENT = CapabilityManager.get(new CapabilityToken<>() {
    });

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> void addPeripheral(final Supplier<BlockEntityType<T>> typeSupplier, final CapabilityGetter<T, IPeripheral> getter) {
        PERIPHERALS.add((Entry<BlockEntity, IPeripheral>) new Entry<>(typeSupplier, getter));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> void addWired(Supplier<BlockEntityType<T>> typeSupplier, CapabilityGetter<T, WiredElement> getter) {
        WIRED_ELEMENTS.add((Entry<BlockEntity, WiredElement>) new Entry<>(typeSupplier, getter));
    }

    public static void init() {
        ForgeComputerCraftAPI.registerPeripheralProvider((level, pos, direction) -> {
            final BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) {
                return LazyOptional.empty();
            }

            for (final Entry<BlockEntity, IPeripheral> entry : PERIPHERALS) {
                if (blockEntity.getType() == entry.typeSupplier().get()) {
                    final IPeripheral peripheral = entry.peripheralFunction().get(blockEntity, direction);
                    return peripheral == null ? LazyOptional.empty() : LazyOptional.of(() -> peripheral);
                }
            }

            return LazyOptional.empty();
        });

        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeSimPeripheralService::attachWiredElements);
    }

    private static void attachWiredElements(final AttachCapabilitiesEvent<BlockEntity> event) {
        final BlockEntity blockEntity = event.getObject();
        for (final Entry<BlockEntity, WiredElement> entry : WIRED_ELEMENTS) {
            if (blockEntity.getType() == entry.typeSupplier().get()) {
                event.addCapability(Simulated.path("cc_wired_element"), new ICapabilityProvider() {
                    @Override
                    public <C> @NotNull LazyOptional<C> getCapability(final @NotNull Capability<C> capability, final @Nullable Direction side) {
                        if (capability != CAPABILITY_WIRED_ELEMENT) {
                            return LazyOptional.empty();
                        }

                        final WiredElement element = entry.peripheralFunction().get(blockEntity, side);
                        return element == null ? LazyOptional.empty() : LazyOptional.of(() -> element).cast();
                    }
                });
            }
        }
    }

    private record Entry<T extends BlockEntity, V>(Supplier<BlockEntityType<T>> typeSupplier,
                                                   CapabilityGetter<T, V> peripheralFunction) {
    }
}

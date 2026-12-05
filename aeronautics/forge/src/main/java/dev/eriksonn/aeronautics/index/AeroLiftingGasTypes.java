package dev.eriksonn.aeronautics.index;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas.DefaultLiftingGas;
import dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas.SteamLiftingGas;
import dev.eriksonn.aeronautics.registry.AeroRegistrate;

import java.util.function.Supplier;

public class AeroLiftingGasTypes {

    public static final AeroRegistrate REGISTRATE = Aeronautics.getRegistrate();

    // 1.20.1: direct-registered into the Veil-shim registry (see AeroRegistrate#liftingGasType);
    // callers only use Supplier#get semantics.
    public static Supplier<DefaultLiftingGas> DEFAULT_GAS = REGISTRATE.liftingGasType("default", DefaultLiftingGas::new);
    public static Supplier<SteamLiftingGas> STEAM = REGISTRATE.liftingGasType("steam", SteamLiftingGas::new);

    public static void init() {
        // no-op
    }
}
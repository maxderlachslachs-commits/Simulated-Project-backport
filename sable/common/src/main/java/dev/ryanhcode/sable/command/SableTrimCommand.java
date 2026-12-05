package dev.ryanhcode.sable.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.sublevel.KinematicContraption;
import dev.ryanhcode.sable.api.command.SableCommandHelper;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.physics.chunk.VoxelNeighborhoodState;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockMaterial;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import org.joml.Matrix3dc;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /sable debug trim <sub_level>} — why a hull sits the way it sits.
 *
 * <p>A floating body settles with its centre of buoyancy directly above its centre of mass. Sable
 * derives buoyancy from each block's {@code sable:volume} and weight from {@code sable:mass}, so a
 * permanent list or trim is not the solver misbehaving — it is those two centroids not lining up.
 * Nothing in the pipeline reports them (the integration itself lives in the native library), which is
 * why a tilted ship has so far only been arguable from screenshots.</p>
 *
 * <p>This walks the sub-level's blocks once and prints both centroids, their offset, and the current
 * attitude in degrees. Offsets are given relative to the centre of the block bounds, because that is
 * the number you can act on: "mass sits 3.4 blocks aft of buoyancy" points straight at the blocks
 * responsible, whereas a plot-space coordinate near 2.0e7 says nothing.</p>
 */
public final class SableTrimCommand {

    private SableTrimCommand() {
    }

    public static void register(final LiteralArgumentBuilder<CommandSourceStack> parent, final CommandBuildContext buildContext) {
        parent.then(Commands.literal("trim")
                .then(Commands.argument("sub_level", SubLevelArgumentType.subLevels())
                        .executes(SableTrimCommand::execute)));
    }

    private static int execute(final CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final CommandSourceStack source = ctx.getSource();
        SableCommandHelper.requireSubLevelContainer(source);
        final Collection<ServerSubLevel> subLevels = SubLevelArgumentType.getSubLevels(ctx, "sub_level");

        if (subLevels.isEmpty()) {
            throw SableCommandHelper.ERROR_NO_SUB_LEVELS_FOUND.create();
        }

        for (final ServerSubLevel subLevel : subLevels) {
            report(source, subLevel);
        }

        return subLevels.size();
    }

    private static final Vector3d expectedSpread = new Vector3d();
    private static boolean haveExpectedSpread;

    private static void report(final CommandSourceStack source, final ServerSubLevel subLevel) {
        haveExpectedSpread = false;
        final BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        final BlockGetter blocks = new LevelAccelerator(subLevel.getLevel());

        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final double refX = (bounds.minX() + bounds.maxX() + 1) * 0.5;
        final double refY = (bounds.minY() + bounds.maxY() + 1) * 0.5;
        final double refZ = (bounds.minZ() + bounds.maxZ() + 1) * 0.5;
        final Map<Block, Contribution> byBlock = new HashMap<>();
        final Map<Block, Kinetic> byKinetic = new HashMap<>();
        final Map<String, double[]> networks = new HashMap<>();
        final List<String> links = new ArrayList<>();
        final Vector3d massCentre = new Vector3d();
        final Vector3d volumeCentre = new Vector3d();
        final Vector3d liftCentre = new Vector3d();
        final Vector3d trueFirst = new Vector3d();
        final Vector3d trueSecond = new Vector3d();
        double trueScale = 0.0;
        double totalLift = 0.0;
        int liftBlocks = 0;
        double mass = 0.0;
        double volume = 0.0;
        int solidBlocks = 0;

        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    final BlockState state = blocks.getBlockState(cursor.set(x, y, z));

                    // the same solidity filter MassTracker.build uses, so the two agree block for block
                    if (!VoxelNeighborhoodState.isSolid(blocks, cursor, state)) {
                        continue;
                    }

                    final double blockMass = PhysicsBlockPropertyHelper.getMass(blocks, cursor, state);
                    final double blockVolume = PhysicsBlockPropertyHelper.getVolume(state);

                    massCentre.add((x + 0.5) * blockMass, (y + 0.5) * blockMass, (z + 0.5) * blockMass);
                    volumeCentre.add((x + 0.5) * blockVolume, (y + 0.5) * blockVolume, (z + 0.5) * blockVolume);

                    final Contribution c = byBlock.computeIfAbsent(state.getBlock(), b -> new Contribution());
                    c.count++;
                    c.mass += blockMass;
                    c.weightedY += (y + 0.5) * blockMass;

                    mass += blockMass;
                    volume += blockVolume;
                    solidBlocks++;

                    // Levitite and friends lift per cluster, and FloatingBlockController turns each
                    // cluster's offset *from the centre of mass* into a torque. Lift sitting below the
                    // mass it carries is an inverted pendulum: the roll it starts, it keeps going.
                    final FloatingBlockMaterial floating = PhysicsBlockPropertyHelper.getFloatingMaterial(state);
                    if (floating != null && floating.liftStrength() > 0.0) {
                        final double lift = floating.liftStrength();
                        liftCentre.add((x + 0.5) * lift, (y + 0.5) * lift, (z + 0.5) * lift);
                        totalLift += lift;
                        liftBlocks++;

                        // Second moment of the floating blocks, straight from the world. The cluster keeps
                        // its own running copy, and nothing re-bases that copy when the centre of mass
                        // moves - so the two drifting apart is the bug, visible without any A/B test.
                        // Accumulate about the bounds centre, not the origin: plot coordinates run to ~2e7,
                        // and E[p^2]-E[p]^2 on those loses every digit that matters - it produced ~0.06 of
                        // pure cancellation noise, the same size as the quantity being measured.
                        final double sc = PhysicsBlockPropertyHelper.getFloatingScale(state);
                        final double rx = x + 0.5 - refX;
                        final double ry = y + 0.5 - refY;
                        final double rz = z + 0.5 - refZ;
                        trueScale += sc;
                        trueFirst.add(rx * sc, ry * sc, rz * sc);
                        trueSecond.add(rx * rx * sc, ry * ry * sc, rz * rz * sc);
                    }

                    // Whether a propeller pushes at all comes down to whether it is turning, and nothing
                    // visible in game distinguishes "no rotation reaches this assembly" from "it turns and
                    // the thrust is simply small". Read the speed straight off the block entity.
                    final BlockEntity be = blocks.getBlockEntity(cursor);
                    if (be != null) {
                        final Float speed = call(be, "getSpeed", float.class);
                        if (speed != null) {
                            final Kinetic k = byKinetic.computeIfAbsent(state.getBlock(), b -> new Kinetic());
                            k.count++;
                            if (Math.abs(speed) > 0.01f) {
                                k.spinning++;
                            }
                            if (Math.abs(speed) > Math.abs(k.peak)) {
                                k.peak = speed;
                            }
                            // An over-stressed Create network stops every machine on it at once, which from
                            // the cockpit looks exactly like the engine switching itself off.
                            if (Boolean.TRUE.equals(call(be, "isOverStressed", boolean.class))) {
                                k.overStressed++;
                            }
                            // A propeller only pushes while its own rotation has spun up; network speed
                            // alone does not mean it is producing thrust.
                            if (Boolean.TRUE.equals(call(be, "isActive", boolean.class))) {
                                k.active++;
                            }
                            if (Boolean.TRUE.equals(call(be, "hasSource", boolean.class))) {
                                k.sourced++;
                            }

                            final Float provided = floatField(be, "lastCapacityProvided");
                            final Float applied = floatField(be, "lastStressApplied");
                            if (provided != null) {
                                k.provided += provided;
                            }
                            if (applied != null) {
                                k.applied += applied * Math.abs(speed);
                            }

                            // Create mirrors the network totals onto every member, so any one block has them.
                            final Object id = field(be, "network", Object.class);
                            final Float capacity = floatField(be, "capacity");
                            final Float stress = floatField(be, "stress");

                            if (id != null && capacity != null && stress != null) {
                                final double[] n = networks.computeIfAbsent(id.toString(), key -> new double[3]);
                                n[0] = capacity;
                                n[1] = stress;
                                n[2]++;
                            }
                            // A propeller keeps its own spun-up speed, saved to NBT and lerped towards the
                            // network speed every tick. Printing it raw turns "does this block entity tick
                            // at all" into something two runs of this command can answer: a value that does
                            // not budge while the network reads zero is a block entity that never ticked.
                            final Float own = floatField(be, "rotationSpeed");
                            if (own != null && (k.own == null || Math.abs(own) > Math.abs(k.own))) {
                                k.own = own;
                            }
                        }

                        // Both ends of a swivel-bearing link have to remember each other for rotation to
                        // cross into the assembly. Either end coming back null is the whole answer.
                        if (links.size() < 12) {
                            final BlockPos parent = field(be, "parent", BlockPos.class);
                            final BlockPos plate = field(be, "swivelPlatePos", BlockPos.class);

                            if (parent != null || plate != null) {
                                links.add(String.format(Locale.ROOT, "%s at %d %d %d -> %s, %.1f rpm",
                                        BuiltInRegistries.BLOCK.getKey(state.getBlock()), x, y, z,
                                        parent != null ? "bearing " + parent.toShortString() : "plate " + plate.toShortString(),
                                        speed == null ? 0.0f : speed));
                            }
                        }
                    }
                }
            }
        }

        final String name = subLevel.getName() != null ? subLevel.getName() : subLevel.getUniqueId().toString();
        send(source, ChatFormatting.GOLD, "%s - %d solid blocks, mass %.2f, volume %.2f", name, solidBlocks, mass, volume);
        if (volume > 0.0) {
            // buoyancy is volume * fluid density, weight is mass, so this fraction is how deep it floats.
            // Near 1.0 means no reserve buoyancy: the deck goes under at the smallest list.
            final double submerged = mass / volume;
            send(source, submerged > 0.75 ? ChatFormatting.RED : ChatFormatting.GREEN,
                    "  submerged fraction %.3f  (mass / volume; 1.0 = neutrally buoyant, sinks above that)", submerged);
        }

        if (solidBlocks == 0 || mass <= 0.0 || volume <= 0.0) {
            send(source, ChatFormatting.RED, "  nothing to weigh — no solid blocks, or every block is massless/volumeless");
            return;
        }

        massCentre.div(mass);
        volumeCentre.div(volume);

        // centre of the block bounds, so the offsets below read as "fore/aft, port/starboard, up/down"
        final Vector3d boundsCentre = new Vector3d(
                (bounds.minX() + bounds.maxX() + 1) * 0.5,
                (bounds.minY() + bounds.maxY() + 1) * 0.5,
                (bounds.minZ() + bounds.maxZ() + 1) * 0.5);

        final Vector3d massOffset = new Vector3d(massCentre).sub(boundsCentre);
        final Vector3d volumeOffset = new Vector3d(volumeCentre).sub(boundsCentre);
        final Vector3d lever = new Vector3d(massCentre).sub(volumeCentre);

        send(source, ChatFormatting.GRAY, "  extent  %d x %d x %d blocks",
                bounds.maxX() - bounds.minX() + 1,
                bounds.maxY() - bounds.minY() + 1,
                bounds.maxZ() - bounds.minZ() + 1);
        send(source, ChatFormatting.WHITE, "  mass centre    %+.3f %+.3f %+.3f  (from bounds centre)",
                massOffset.x, massOffset.y, massOffset.z);
        send(source, ChatFormatting.WHITE, "  volume centre  %+.3f %+.3f %+.3f",
                volumeOffset.x, volumeOffset.y, volumeOffset.z);

        final double horizontalLever = Math.hypot(lever.x, lever.z);
        send(source, horizontalLever > 0.5 ? ChatFormatting.RED : ChatFormatting.GREEN,
                "  mass - volume  %+.3f %+.3f %+.3f   horizontal lever %.3f",
                lever.x, lever.y, lever.z, horizontalLever);

        if (totalLift > 0.0) {
            liftCentre.div(totalLift);
            final Vector3d liftOffset = new Vector3d(liftCentre).sub(boundsCentre);
            final double margin = liftCentre.y - massCentre.y;

            send(source, ChatFormatting.WHITE, "  lift centre    %+.3f %+.3f %+.3f  (%d floating blocks, total lift %.2f)",
                    liftOffset.x, liftOffset.y, liftOffset.z, liftBlocks, totalLift);
            send(source, margin > 0.25 ? ChatFormatting.GREEN : ChatFormatting.RED,
                    "  righting margin %+.3f  (lift centre minus mass centre, vertical; below zero it rolls over on its own)",
                    margin);

            final double liftLever = Math.hypot(liftCentre.x - massCentre.x, liftCentre.z - massCentre.z);
            send(source, liftLever > 0.5 ? ChatFormatting.RED : ChatFormatting.GREEN,
                    "  lift is %.3f off the mass centre horizontally (constant pitch/roll bias)", liftLever);
        }

        if (trueScale > 0.0) {
            // variance about the blocks' own centroid, plus the 1/6 each block contributes about itself -
            // the same quantity FloatingBlockData accumulates, so the two are directly comparable
            final Vector3d centroid = new Vector3d(trueFirst).div(trueScale);
            expectedSpread.set(trueSecond.x / trueScale - centroid.x * centroid.x + 1.0 / 6.0,
                    trueSecond.y / trueScale - centroid.y * centroid.y + 1.0 / 6.0,
                    trueSecond.z / trueScale - centroid.z * centroid.z + 1.0 / 6.0);
            haveExpectedSpread = true;
        }

        reportFloating(source, subLevel);

        // what the tracker itself believes, as a cross-check against the walk above
        final Vector3dc trackerCentre = subLevel.getMassTracker().getCenterOfMass();
        if (trackerCentre != null) {
            final Vector3d trackerOffset = new Vector3d(trackerCentre).sub(boundsCentre);
            send(source, ChatFormatting.DARK_GRAY, "  tracker mass centre %+.3f %+.3f %+.3f, mass %.2f",
                    trackerOffset.x, trackerOffset.y, trackerOffset.z, subLevel.getMassTracker().getMass());
        }

        final Pose3dc pose = subLevel.logicalPose();
        final Quaterniondc orientation = pose.orientation();
        final Vector3d euler = new Vector3d();
        orientation.getEulerAnglesXYZ(euler);
        send(source, ChatFormatting.AQUA, "  attitude  pitch %+.1f deg  yaw %+.1f deg  roll %+.1f deg",
                Math.toDegrees(euler.x), Math.toDegrees(euler.y), Math.toDegrees(euler.z));

        reportHeaviest(source, byBlock, byKinetic, networks, links, mass, boundsCentre.y);
        reportForces(source, subLevel);
    }

    /**
     * Which block types carry the weight, and how high they sit. A hull that keeps rolling over is top-heavy,
     * and this says exactly which blocks to move down or replace — the centroid alone only says "too high".
     */
    private static void reportHeaviest(final CommandSourceStack source, final Map<Block, Contribution> byBlock,
                                       final Map<Block, Kinetic> byKinetic, final Map<String, double[]> networks,
                                       final List<String> links,
                                       final double totalMass, final double boundsCentreY) {
        final List<Map.Entry<Block, Contribution>> top = new ArrayList<>(byBlock.entrySet());
        top.sort((a, b) -> Double.compare(b.getValue().mass, a.getValue().mass));

        send(source, ChatFormatting.GOLD, "  heaviest block types (%d distinct):", byBlock.size());
        for (int i = 0; i < Math.min(8, top.size()); i++) {
            final Block block = top.get(i).getKey();
            final Contribution c = top.get(i).getValue();
            final double meanY = c.mass > 0.0 ? c.weightedY / c.mass - boundsCentreY : 0.0;
            send(source, ChatFormatting.WHITE, "    %-42s x%-5d mass %7.2f (%4.1f%%)  mean height %+.2f",
                    BuiltInRegistries.BLOCK.getKey(block), c.count, c.mass,
                    100.0 * c.mass / totalMass, meanY);
        }

        // Only blocks implementing BlockSubLevelLiftProvider produce lift or steering drag — sails, in
        // practice. A rudder built from anything else turns on screen and is aerodynamically inert, which
        // is impossible to see in game and is the first thing to check when a craft ignores its controls.
        int aeroBlocks = 0;
        final List<String> aeroTypes = new ArrayList<>();
        for (final Map.Entry<Block, Contribution> entry : byBlock.entrySet()) {
            if (entry.getKey() instanceof BlockSubLevelLiftProvider) {
                aeroBlocks += entry.getValue().count;
                aeroTypes.add(BuiltInRegistries.BLOCK.getKey(entry.getKey()) + " x" + entry.getValue().count);
            }
        }
        send(source, aeroBlocks > 0 ? ChatFormatting.WHITE : ChatFormatting.RED,
                "  aerodynamic blocks (lift/steering): %d in %d types%s",
                aeroBlocks, aeroTypes.size(), aeroTypes.isEmpty() ? " — nothing here can steer" : "");
        for (final String t : aeroTypes) {
            send(source, ChatFormatting.GRAY, "    %s", t);
        }

        int kineticTotal = 0;
        int kineticSpinning = 0;
        int kineticStressed = 0;
        for (final Kinetic k : byKinetic.values()) {
            kineticTotal += k.count;
            kineticSpinning += k.spinning;
            kineticStressed += k.overStressed;
        }
        if (kineticTotal > 0) {
            send(source, kineticSpinning > 0 ? ChatFormatting.WHITE : ChatFormatting.RED,
                    "  kinetic blocks: %d, of them turning: %d, over-stressed: %d%s",
                    kineticTotal, kineticSpinning, kineticStressed,
                    kineticStressed > 0 ? " — the network is stalled, every machine on it is stopped"
                            : kineticSpinning == 0 ? " — no rotation reaches this assembly at all" : "");
            byKinetic.entrySet().stream()
                    .sorted((a, b) -> Double.compare(Math.abs(b.getValue().peak), Math.abs(a.getValue().peak)))
                    .limit(30)
                    .forEach(e -> send(source, Math.abs(e.getValue().peak) > 0.01f ? ChatFormatting.GRAY : ChatFormatting.DARK_RED,
                            "    %-42s x%-4d turning %d, fastest %+.1f rpm, over-stressed %d, with a source %d, actively pushing %d%s",
                            BuiltInRegistries.BLOCK.getKey(e.getKey()), e.getValue().count,
                            e.getValue().spinning, e.getValue().peak,
                            e.getValue().overStressed, e.getValue().sourced, e.getValue().active,
                            e.getValue().own == null ? ""
                                    : String.format(Locale.ROOT, ", own spin %.5f", e.getValue().own)));
        }

        networks.forEach((id, n) -> send(source, n[1] > n[0] ? ChatFormatting.RED : ChatFormatting.WHITE,
                "  network %s: %d blocks, capacity %.1f, load %.1f - %s", id, (int) n[2], n[0], n[1],
                n[1] > n[0] ? String.format(Locale.ROOT, "OVERLOADED, short by %.1f", n[1] - n[0]) : "within capacity"));

        for (final String link : links) {
            send(source, ChatFormatting.AQUA, "    link %s", link);
        }
    }

    /**
     * Create's rotation speed, read reflectively: this module cannot see Create's classes, and the same
     * command has to work on a sub-level that contains none of them.
     */
    private static final Map<String, Map<Class<?>, Method>> ACCESSORS = new HashMap<>();

    @SuppressWarnings("unchecked")
    private static <T> @org.jetbrains.annotations.Nullable T call(final BlockEntity be, final String name, final Class<?> returns) {
        final Map<Class<?>, Method> cache = ACCESSORS.computeIfAbsent(name, n -> new HashMap<>());
        final Class<?> type = be.getClass();

        if (!cache.containsKey(type)) {
            Method found;
            try {
                final Method candidate = type.getMethod(name);
                found = candidate.getReturnType() == returns ? candidate : null;
            } catch (final NoSuchMethodException ignored) {
                found = null;
            }
            cache.put(type, found);
        }

        final Method method = cache.get(type);
        if (method == null) {
            return null;
        }

        try {
            return (T) method.invoke(be);
        } catch (final ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static final Map<String, Map<Class<?>, java.lang.reflect.Field>> FIELDS = new HashMap<>();

    private static @org.jetbrains.annotations.Nullable java.lang.reflect.Field rawField(final Object be, final String name) {
        final Map<Class<?>, java.lang.reflect.Field> cache = FIELDS.computeIfAbsent(name, n -> new HashMap<>());
        final Class<?> type = be.getClass();

        if (!cache.containsKey(type)) {
            java.lang.reflect.Field found = null;

            for (Class<?> c = type; c != null && found == null; c = c.getSuperclass()) {
                try {
                    final java.lang.reflect.Field candidate = c.getDeclaredField(name);
                    candidate.setAccessible(true);
                    found = candidate;
                } catch (final NoSuchFieldException | RuntimeException ignored) {
                    // keep walking up
                }
            }

            cache.put(type, found);
        }

        return cache.get(type);
    }

    @SuppressWarnings("unchecked")
    private static <T> @org.jetbrains.annotations.Nullable T field(final Object be, final String name, final Class<T> returns) {
        final java.lang.reflect.Field field = rawField(be, name);

        if (field == null || !returns.isAssignableFrom(field.getType())) {
            return null;
        }

        try {
            return (T) field.get(be);
        } catch (final ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static @org.jetbrains.annotations.Nullable Float floatField(final Object be, final String name) {
        final java.lang.reflect.Field f = rawField(be, name);

        if (f == null || f.getType() != float.class) {
            return null;
        }

        try {
            return f.getFloat(be);
        } catch (final ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static final class Kinetic {
        private @org.jetbrains.annotations.Nullable Float own;
        private int count;
        private int spinning;
        private int overStressed;
        private int active;
        private int sourced;
        private float peak;
        private double provided;
        private double applied;
    }

    /**
     * Per-force-group totals from the last physics tick. Forces are reset every tick, so a zero here for a
     * group that should be pushing (PROPULSION on a craft with spinning propellers, say) is the answer to
     * "it will not take off" — it separates "no force is being produced" from "force is produced but loses
     * to weight", which no amount of looking at the craft can distinguish.
     */
    private static void reportForces(final CommandSourceStack source, final ServerSubLevel subLevel) {
        // Peaks since the previous run of this command, sampled inside the physics tick. Reading the live
        // values here would always show zero: they are reset the instant they are applied.
        // A rudder is a contraption: it steers by rotating, and only its orientation tells the aerodynamics
        // that it is deflected. Printing that orientation separates "the deflection never reaches physics"
        // from "it reaches physics and the resulting force is simply too small".
        int ci = 0;
        for (final KinematicContraption contraption : subLevel.getPlot().getContraptions()) {
            final Vector3d euler = new Vector3d();
            contraption.sable$getOrientation(1.0).getEulerAnglesXYZ(euler);
            final Vector3dc pos = contraption.sable$getPosition(1.0);
            send(source, ChatFormatting.AQUA,
                    "  contraption #%d: %d aerodynamic blocks, angle %+.1f %+.1f %+.1f deg, at %.1f %.1f %.1f",
                    ci++, contraption.sable$liftProviders().size(),
                    Math.toDegrees(euler.x), Math.toDegrees(euler.y), Math.toDegrees(euler.z),
                    pos.x(), pos.y(), pos.z());
        }

        final ServerSubLevel.ForceGate gate = subLevel.sableForceGate();
        send(source, gate.open() ? ChatFormatting.WHITE : ChatFormatting.RED,
                "  force gate %s — lift providers %d, floating blocks %s, reaction wheels %s, contraptions %d",
                gate.open() ? "OPEN" : "SHUT (no lift, no drag, no reaction wheels this tick)",
                gate.liftProviders(), gate.floatingBlocks(), gate.reactionWheels(), gate.contraptions());

        final ServerSubLevel.ForcePeaks peaks = subLevel.sableTakeForcePeaks();

        if (peaks.samples() == 0 && peaks.groupSamples() == 0) {
            send(source, ChatFormatting.DARK_GRAY,
                    "  forces: no physics samples since the last run — run this once, wait a few seconds, run it again");
        } else {
            send(source, ChatFormatting.GOLD, "  force peaks over %d gated / %d group ticks since last run:",
                    peaks.samples(), peaks.groupSamples());
            if (peaks.samples() > 0) {
                send(source, peaks.linearImpulse() > 1.0e-6 ? ChatFormatting.WHITE : ChatFormatting.RED,
                        "    lift/drag/reaction-wheel impulse   linear peak %.5f mean %.5f   angular peak %.5f mean %.5f",
                        peaks.linearImpulse(), peaks.meanLinearImpulse(),
                        peaks.angularImpulse(), peaks.meanAngularImpulse());
            }

            final Object2ObjectMap<ForceGroup, QueuedForceGroup> groups = subLevel.getQueuedForceGroups();
            if (groups == null || groups.isEmpty()) {
                send(source, ChatFormatting.DARK_GRAY, "    no force groups have ever been created");
            } else {
                for (final Map.Entry<ForceGroup, QueuedForceGroup> entry : groups.entrySet()) {
                    final double force = peaks.force().getDouble(entry.getKey());
                    final double torque = peaks.torque().getDouble(entry.getKey());
                    send(source, force > 1.0e-6 ? ChatFormatting.WHITE : ChatFormatting.RED,
                            "    %-22s peak force %.5f   peak torque %.5f", entry.getKey().name().getString(), force, torque);
                }
            }
        }

        // The lift/drag groups are only filled while the contraption diagram is watching, so turn that on:
        // the next run then reports them per point instead of only as a lumped impulse.
        subLevel.enableIndividualQueuedForcesTracking(true);
    }

    private static final class Contribution {
        private int count;
        private double mass;
        private double weightedY;
    }

    /**
     * Chat is where the player reads this; the log is where it can be handed to someone else. Printing to
     * both means a report is a log file rather than a retyped screenshot.
     */
    /**
     * Dumps the kinetic state of one sub-level straight to the log, with no command and no player.
     *
     * <p>Some faults only exist while a key is held - "every propeller cuts out the instant I press A" -
     * and asking someone to type a command inside that window is not a test anyone can run. The physics
     * side calls this the moment a force group collapses, so the log holds the answer without the player
     * doing anything but fly.</p>
     */
    public static void dumpKinetics(final ServerSubLevel subLevel, final String reason) {
        final BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        final BlockGetter blocks = new LevelAccelerator(subLevel.getLevel());
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final Map<Block, Kinetic> byKinetic = new HashMap<>();
        final Map<String, double[]> networks = new HashMap<>();

        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    final BlockEntity be = blocks.getBlockEntity(cursor.set(x, y, z));

                    if (be == null) {
                        continue;
                    }

                    final Float speed = call(be, "getSpeed", float.class);

                    if (speed == null) {
                        continue;
                    }

                    final Kinetic k = byKinetic.computeIfAbsent(blocks.getBlockState(cursor).getBlock(), b -> new Kinetic());
                    k.count++;
                    if (Math.abs(speed) > 0.01f) {
                        k.spinning++;
                    }
                    if (Math.abs(speed) > Math.abs(k.peak)) {
                        k.peak = speed;
                    }
                    if (Boolean.TRUE.equals(call(be, "isOverStressed", boolean.class))) {
                        k.overStressed++;
                    }
                    if (Boolean.TRUE.equals(call(be, "isActive", boolean.class))) {
                        k.active++;
                    }
                    // Separates "the network stalled" from "the network lost its generator entirely".
                    if (Boolean.TRUE.equals(call(be, "hasSource", boolean.class))) {
                        k.sourced++;
                    }
                    final Float own = floatField(be, "rotationSpeed");
                    if (own != null && (k.own == null || Math.abs(own) > Math.abs(k.own))) {
                        k.own = own;
                    }

                    // What this one block hands to, or takes from, its network.
                    final Float provided = floatField(be, "lastCapacityProvided");
                    final Float applied = floatField(be, "lastStressApplied");
                    if (provided != null) {
                        k.provided += provided;
                    }
                    if (applied != null) {
                        k.applied += applied * Math.abs(speed);
                    }

                    // Create keeps the network totals on every member, so one block is enough to read them.
                    final Object id = field(be, "network", Object.class);
                    final Float capacity = floatField(be, "capacity");
                    final Float stress = floatField(be, "stress");

                    if (id != null && capacity != null && stress != null) {
                        networks.computeIfAbsent(id.toString(), n -> new double[4]);
                        final double[] n = networks.get(id.toString());
                        n[0] = capacity;
                        n[1] = stress;
                        n[2]++;
                    }
                }
            }
        }

        final String name = subLevel.getName() != null ? subLevel.getName() : subLevel.getUniqueId().toString();
        Sable.LOGGER.info("[trim] === {} on {} ===", reason, name);

        networks.forEach((id, n) -> Sable.LOGGER.info("[trim]   network {}: {} blocks, capacity {}, load {} -> {}",
                id, (int) n[2], String.format(Locale.ROOT, "%.1f", n[0]), String.format(Locale.ROOT, "%.1f", n[1]),
                n[1] > n[0] ? String.format(Locale.ROOT, "OVERLOADED, short by %.1f", n[1] - n[0]) : "within capacity"));

        byKinetic.entrySet().stream()
                .sorted((a, b) -> Double.compare(Math.abs(b.getValue().peak), Math.abs(a.getValue().peak)))
                .forEach(e -> Sable.LOGGER.info("[trim]   {} x{} turning {}, fastest {} rpm, over-stressed {}, with a source {}, actively pushing {}, gives {} takes {}{}",
                        BuiltInRegistries.BLOCK.getKey(e.getKey()), e.getValue().count, e.getValue().spinning,
                        String.format(Locale.ROOT, "%+.1f", e.getValue().peak), e.getValue().overStressed, e.getValue().sourced, e.getValue().active,
                        String.format(Locale.ROOT, "%.1f", e.getValue().provided), String.format(Locale.ROOT, "%.1f", e.getValue().applied),
                        e.getValue().own == null ? "" : String.format(Locale.ROOT, ", own spin %.5f", e.getValue().own)));
    }

    /**
     * What the floating-block system actually holds for this sub-level.
     *
     * <p>Levitite lift is the one force whose absence looks exactly like weak buoyancy: the hull still
     * floats on displacement alone, sits far too deep, and has none of the material's friction damping,
     * so a list keeps growing. The data files and the controller both compare clean against upstream, so
     * the remaining question is whether the clusters get built at all - which only the live state answers.</p>
     */
    private static void reportFloating(final CommandSourceStack source, final ServerSubLevel subLevel) {
        final Object controller = field(subLevel, "floatingBlockController", Object.class);

        if (controller == null) {
            send(source, ChatFormatting.RED, "  floating: no controller");
            return;
        }

        final List<Object> containers = new ArrayList<>();
        final Object own = field(controller, "sublevelContainer", Object.class);
        if (own != null) {
            containers.add(own);
        }
        final Object more = field(controller, "containers", Object.class);
        if (more instanceof final Collection<?> collection) {
            for (final Object c : collection) {
                if (c != null && c != own) {
                    containers.add(c);
                }
            }
        }

        int clusterCount = 0;
        final double[] selfLiftForce = {0.0};
        final Vector3d selfLiftCentre = new Vector3d();

        for (final Object container : containers) {
            final Object clusters = field(container, "clusters", Object.class);

            if (!(clusters instanceof final Collection<?> list)) {
                continue;
            }

            for (final Object cluster : list) {
                clusterCount++;
                final Object material = invoke(cluster, "getMaterial");
                final Object data = invoke(cluster, "getBlockData");

                final Double scale = doubleField(data, "totalScale");
                final Double blocks = doubleField(data, "blockCount");
                final Object weighted = field(data, "weightedPosition", Object.class);
                final Double lift = material == null ? null : doubleInvoke(material, "liftStrength");

                String centre = "?";
                if (weighted instanceof final Vector3dc w && scale != null && Math.abs(scale) > 1.0e-9) {
                    centre = String.format(Locale.ROOT, "%+.3f %+.3f %+.3f",
                            w.x() / scale, w.y() / scale, w.z() / scale);
                }

                send(source, ChatFormatting.WHITE,
                        "  floating cluster: %s blocks, scale %.2f, lift strength %s, centre %s (from mass centre)",
                        blocks == null ? "?" : String.valueOf((int) (double) blocks), scale == null ? Double.NaN : scale,
                        lift == null ? "MATERIAL MISSING" : String.format(Locale.ROOT, "%.2f", lift), centre);

                if (material != null && Boolean.TRUE.equals(invoke(material, "preventSelfLift"))
                        && weighted instanceof final Vector3dc w && lift != null && scale != null) {
                    selfLiftForce[0] += lift * scale;
                    selfLiftCentre.fma(lift, w);
                }

                // The cluster's second moment. It feeds the friction - the only damping levitite has - and
                // translateOrigin does NOT re-base it when the centre of mass moves, so it can be left
                // describing a spread about an origin that no longer exists. Compare it against the
                // geometry: for a single block it must be tiny and centred, whatever the hull did since.
                final Object outer = field(data, "outerProduct", Object.class);
                if (outer != null && scale != null && Math.abs(scale) > 1.0e-9) {
                    final Double m00 = doubleInvoke(outer, "m00");
                    final Double m11 = doubleInvoke(outer, "m11");
                    final Double m22 = doubleInvoke(outer, "m22");
                    if (m00 != null && m11 != null && m22 != null) {
                        send(source, ChatFormatting.AQUA,
                                "    spread (second moment / scale) %.4f %.4f %.4f",
                                m00 / scale, m11 / scale, m22 / scale);

                        if (haveExpectedSpread) {
                            final double dx = Math.abs(m00 / scale - expectedSpread.x);
                            final double dy = Math.abs(m11 / scale - expectedSpread.y);
                            final double dz = Math.abs(m22 / scale - expectedSpread.z);
                            final boolean stale = Math.max(dx, Math.max(dy, dz)) > 0.05;

                            send(source, stale ? ChatFormatting.RED : ChatFormatting.GREEN,
                                    "    spread from the blocks themselves %.4f %.4f %.4f%s",
                                    expectedSpread.x, expectedSpread.y, expectedSpread.z,
                                    stale ? "  <- STALE: the cluster's copy no longer matches the ship" : "  (matches)");
                        }
                    }
                }

                if (material != null) {
                    send(source, ChatFormatting.GRAY,
                            "    friction vertical %.3f / %.3f, horizontal %.3f / %.3f, transition %.2f",
                            nz(doubleInvoke(material, "slowVerticalFriction")), nz(doubleInvoke(material, "fastVerticalFriction")),
                            nz(doubleInvoke(material, "slowHorizontalFriction")), nz(doubleInvoke(material, "fastHorizontalFriction")),
                            nz(doubleInvoke(material, "transitionSpeed")));
                }
            }
        }

        if (clusterCount == 0) {
            send(source, ChatFormatting.RED,
                    "  floating: %d container(s) but NO clusters - levitite is contributing no lift and no damping",
                    containers.size());
            return;
        }

        // Levitite declares prevent_self_lift, so its lift runs through applyLift's self-limiting branch.
        // That branch is the whole ball game: it works out how much the craft would accelerate - including
        // the *rotation* an off-centre lift causes, via the inverse inertia tensor - and scales the lift
        // down so the craft hovers instead of throwing itself over. A degenerate tensor kills the rotational
        // term, the factor saturates at 1, and the full overturning torque lands on the hull.
        if (selfLiftForce[0] <= 0.0) {
            return;
        }

        final MassData tracker = subLevel.getMassTracker();
        final Matrix3dc inverseInertia = tracker.getInverseInertiaTensor();
        final Vector3d gravity = new Vector3d(DimensionPhysicsData.getGravity(subLevel.getLevel()));
        final Vector3d averageForcePos = new Vector3d(selfLiftCentre).div(selfLiftForce[0]);

        final Vector3d liftingForce = new Vector3d(gravity).mul(-selfLiftForce[0]);
        final Vector3d liftingTorque = new Vector3d();
        averageForcePos.cross(liftingForce, liftingTorque);

        final Vector3d rotational = new Vector3d();
        inverseInertia.transform(liftingTorque, rotational);
        final Vector3d totalAcceleration = new Vector3d();
        rotational.cross(averageForcePos, totalAcceleration);
        totalAcceleration.fma(1.0 / tracker.getMass(), liftingForce);

        final double raw = -gravity.lengthSquared() / gravity.dot(totalAcceleration);
        final double capped = Math.min(raw, 1.0);

        send(source, ChatFormatting.GOLD, "  self-lift: total %.2f, centre %+.3f %+.3f %+.3f, gravity %.3f",
                selfLiftForce[0], averageForcePos.x, averageForcePos.y, averageForcePos.z, gravity.length());
        send(source, ChatFormatting.WHITE, "    inertia diagonal      %.1f %.1f %.1f",
                tracker.getInertiaTensor().m00(), tracker.getInertiaTensor().m11(), tracker.getInertiaTensor().m22());
        send(source, inverseInertia.m00() == 0.0 && inverseInertia.m11() == 0.0 && inverseInertia.m22() == 0.0
                        ? ChatFormatting.RED : ChatFormatting.WHITE,
                "    inverse inertia diag  %.6f %.6f %.6f%s",
                inverseInertia.m00(), inverseInertia.m11(), inverseInertia.m22(),
                inverseInertia.m00() == 0.0 && inverseInertia.m11() == 0.0 && inverseInertia.m22() == 0.0
                        ? "  <- DEGENERATE, the rotational term is dead" : "");
        send(source, capped >= 1.0 ? ChatFormatting.RED : ChatFormatting.GREEN,
                "    scale factor %.4f (raw %.4f)%s", capped, raw,
                capped >= 1.0 ? "  <- saturated: lift is applied in full, including its overturning torque" : "");
        send(source, ChatFormatting.GRAY, "    resulting torque %.2f about %s",
                new Vector3d(liftingTorque).mul(capped).length(),
                Math.abs(averageForcePos.z) > Math.abs(averageForcePos.x) ? "pitch" : "roll");
    }

    private static double nz(final @org.jetbrains.annotations.Nullable Double d) {
        return d == null ? Double.NaN : d;
    }

    private static @org.jetbrains.annotations.Nullable Object invoke(final @org.jetbrains.annotations.Nullable Object target, final String name) {
        if (target == null) {
            return null;
        }
        try {
            final Method m = target.getClass().getMethod(name);
            m.setAccessible(true);
            return m.invoke(target);
        } catch (final ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static @org.jetbrains.annotations.Nullable Double doubleInvoke(final Object target, final String name) {
        final Object v = invoke(target, name);
        return v instanceof final Number n ? n.doubleValue() : null;
    }

    private static @org.jetbrains.annotations.Nullable Double doubleField(final @org.jetbrains.annotations.Nullable Object target, final String name) {
        if (target == null) {
            return null;
        }
        final java.lang.reflect.Field f = rawField(target, name);
        if (f == null) {
            return null;
        }
        try {
            final Object v = f.get(target);
            return v instanceof final Number n ? n.doubleValue() : null;
        } catch (final ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static void send(final CommandSourceStack source, final ChatFormatting colour, final String format, final Object... args) {
        final String line = String.format(Locale.ROOT, format, args);
        source.sendSuccess(() -> Component.literal(line).withStyle(colour), false);
        Sable.LOGGER.info("[trim] {}", line);
    }
}

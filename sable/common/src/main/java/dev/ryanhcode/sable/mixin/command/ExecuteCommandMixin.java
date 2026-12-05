package dev.ryanhcode.sable.mixin.command;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import dev.ryanhcode.sable.api.command.SableCommandHelper;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.ExecuteCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ExecuteCommand.class)
public class ExecuteCommandMixin {

    /**
     * Appends the Sable sub-level execute sub-commands to the root {@code /execute} node.
     *
     * <p>Upstream (MC 1.21.x) did this with a positional {@code @WrapOperation} on
     * {@code LiteralArgumentBuilder.then(ArgumentBuilder)} at {@code ordinal = 31}. On 1.20.1 the
     * vanilla {@code register} method contains a different number of {@code .then(...)} invocations
     * (33 total, ordinals 0-32), so ordinal 31 binds to a {@code .then} deep inside the
     * {@code execute store ...} subtree rather than the root {@code execute} builder, and the
     * sub-level verbs never register at the command root.</p>
     *
     * <p>Instead of a fragile positional ordinal, we inject at the TAIL of {@code register} and add
     * the three literals directly as children of the already-built root {@code execute} command
     * node ({@code dispatcher.getRoot().getChild("execute")}). That node is exactly the
     * {@code LiteralCommandNode} the upstream code forked against, so the fork/redirect behavior is
     * preserved verbatim. {@code require = 1} makes a target mismatch fail loudly despite the
     * config's {@code defaultRequire = 0}.</p>
     */
    @Inject(method = "register", at = @At("TAIL"), require = 1)
    private static void sable$addSubLevelExecute(final CommandDispatcher<CommandSourceStack> dispatcher, final CommandBuildContext context, final CallbackInfo ci) {
        final CommandNode<CommandSourceStack> executeNode = dispatcher.getRoot().getChild("execute");
        if (executeNode == null) {
            // Should never happen: register() has just registered the "execute" root node.
            return;
        }

        executeNode.addChild(
                Commands.literal("in_sub_level")
                        .then(
                                Commands.argument("sub_levels", SubLevelArgumentType.subLevels()).fork(executeNode, commandContext -> {
                                    final List<CommandSourceStack> list = Lists.newArrayList();

                                    final ServerSubLevelContainer container = SubLevelContainer.getContainer(commandContext.getSource().getLevel());
                                    for (final SubLevel subLevel : SubLevelArgumentType.getSubLevels(commandContext, "sub_levels")) {
                                        final Pose3d pose = subLevel.logicalPose();
                                        final Vec3 localPos = pose.transformPositionInverse(commandContext.getSource().getPosition());

                                        if (container.getPlot(new ChunkPos(BlockPos.containing(localPos))) != subLevel.getPlot()) {
                                            throw SableCommandHelper.ERROR_NOT_INSIDE_SUB_LEVEL.create();
                                        }

                                        list.add(commandContext.getSource().withLevel((ServerLevel) subLevel.getLevel()).withPosition(localPos).withRotation(new Vec2(0, 0)));
                                    }

                                    return list;
                                }))
                        .build());

        executeNode.addChild(
                Commands.literal("out_sub_level")
                        .then(
                                Commands.argument("sub_levels", SubLevelArgumentType.subLevels()).fork(executeNode, commandContext -> {
                                    final List<CommandSourceStack> list = Lists.newArrayList();

                                    final ServerSubLevelContainer container = SubLevelContainer.getContainer(commandContext.getSource().getLevel());
                                    for (final SubLevel subLevel : SubLevelArgumentType.getSubLevels(commandContext, "sub_levels")) {
                                        final Pose3d pose = subLevel.logicalPose();
                                        final Vec3 sourcePosition = commandContext.getSource().getPosition();
                                        final Vec3 globalPos = pose.transformPosition(sourcePosition);

                                        if (container.getPlot(new ChunkPos(BlockPos.containing(sourcePosition))) != subLevel.getPlot()) {
                                            throw SableCommandHelper.ERROR_NOT_INSIDE_SUB_LEVEL.create();
                                        }

                                        list.add(commandContext.getSource().withLevel((ServerLevel) subLevel.getLevel()).withPosition(globalPos).withRotation(new Vec2(0, 0)));
                                    }

                                    return list;
                                }))
                        .build());

        executeNode.addChild(
                Commands.literal("centered_in_sub_level")
                        .then(
                                Commands.argument("sub_levels", SubLevelArgumentType.subLevels()).fork(executeNode, commandContext -> {
                                    final List<CommandSourceStack> list = Lists.newArrayList();

                                    for (final SubLevel subLevel : SubLevelArgumentType.getSubLevels(commandContext, "sub_levels")) {
                                        final LevelPlot plot = subLevel.getPlot();
                                        final Vec3 center = plot.getCenterBlock().getCenter();
                                        list.add(commandContext.getSource().withLevel((ServerLevel) subLevel.getLevel()).withPosition(center).withRotation(new Vec2(0, 0)));
                                    }

                                    return list;
                                }))
                        .build());
    }
}

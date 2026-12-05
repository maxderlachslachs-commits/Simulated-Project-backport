package dev.simulated_team.simulated.content.entities.honey_glue;

import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.foundation.utility.RaycastHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.data.SimLang;
import dev.simulated_team.simulated.index.SimEntityTypes;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.index.SimSpecialTextures;
import dev.simulated_team.simulated.mixin.aabb.AABBMixin;
import dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueChangeBoundsPacket;
import dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueSpawnPacket;
import dev.simulated_team.simulated.service.SimConfigService;
import dev.simulated_team.simulated.util.SimColors;
import dev.simulated_team.simulated.util.SimDistUtil;
import dev.simulated_team.simulated.util.SimLevelUtil;
import dev.simulated_team.simulated.util.click_interactions.InteractCallback;
import foundry.veil.api.network.VeilPacketManager;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;

public class HoneyGlueClientHandler implements InteractCallback {
    private State currentState = State.UNBOUND;
    private BlockPos selectedPos;

    private HoneyGlueEntity hoveredGlue;
    private Direction hoveredFace;

    /**
     * Called to select a position, either beginning or finishing a honey glue placement
     * @return true if successful
     */
    public boolean selectPos(final BlockPos pos, final Player player, final ItemStack honeyGlueStack) {
        if (this.currentState == State.UNBOUND) {
            this.selectedPos = pos;
            this.currentState = State.BINDING;
            SimSoundEvents.HONEY_ADDED.playAt(player.level(), this.selectedPos, 0.5F, 0.95F, false);
            player.level().playSound(player, this.selectedPos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.75f, 1);
        } else {
            if (!this.checkBBValidity(player, honeyGlueStack, pos, false)) {
                return false;
            }
            VeilPacketManager.server().sendPacket(new HoneyGlueSpawnPacket(this.selectedPos, pos));
            SimSoundEvents.HONEY_ADDED.playAt(player.level(), pos, 0.5F, 0.95F, false);
            player.level().playSound(player, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.75f, 1);
            this.selectedPos = null;
            this.currentState = State.UNBOUND;
        }

        return true;
    }

    @Override
    public Result onUse(final int modifiers, final int action, final KeyMapping rightKey) {
        if (action == GLFW.GLFW_PRESS) {
            final Player player = SimDistUtil.getClientPlayer();
            final InteractionHand hand = this.getHoneyGlueHand(player);
            if (hand == null) {
                return Result.empty();
            }

            if (player.isShiftKeyDown()) {
                this.clearAndSwing(player);
                return new Result(true);
            }

            final BlockHitResult bhr = this.getHitResult();
            if (AllKeys.altDown() && bhr.getType() == HitResult.Type.MISS) {
                final boolean success = this.selectPos(bhr.getBlockPos(), player, player.getItemInHand(hand));
                if (success) {
                    player.swing(InteractionHand.MAIN_HAND);
                    return new Result(true);
                } else {
                    return Result.empty();
                }
            }
        }

        return InteractCallback.super.onUse(modifiers, action, rightKey);
    }

    @Override
    public Result onAttack(final int modifiers, final int action, final KeyMapping leftKey) {
        if (action == GLFW.GLFW_PRESS) {
            final Player player = SimDistUtil.getClientPlayer();
            if (this.getHoneyGlueHand(player) == null) {
                return Result.empty();
            }

            if (this.hoveredGlue != null) {
                VeilPacketManager.server().sendPacket(new HoneyGlueChangeBoundsPacket(new AABB(0, 0, 0, 0, 0, 0), this.hoveredGlue.getUUID()));
                this.clearAndSwing(player);
                return new Result(true);
            }
        }

        return InteractCallback.super.onAttack(modifiers, action, leftKey);
    }

    @Override
    public Result onScroll(final double deltaX, double deltaY) {
        final Player player = SimDistUtil.getClientPlayer();

        if (player == null)
            return Result.empty();

        final InteractionHand hand = this.getHoneyGlueHand(player);

        if (hand == null || !AllKeys.ctrlDown()) {
            return Result.empty();
        } else if (this.currentState == State.UNBOUND && this.hoveredGlue != null) {
            this.hoveredGlue.updateClientBounds();
            final AABB bb = this.hoveredGlue.getBoundingBox();

	        final ClientSubLevel clientSublevel = Sable.HELPER.getContainingClient(bb.getCenter());
	        Vec3 eyePos = player.getEyePosition();
	        if (clientSublevel != null) {
		        eyePos = clientSublevel.renderPose().transformPositionInverse(eyePos);
			}

	        if (bb.contains(eyePos)) {
                deltaY *= -1;
            }

            final AABB newBounds = this.extendHoneyBB(bb, (int) deltaY);
            final Pair<Boolean, String> pair = HoneyGlueMaxSizing.checkBounds(newBounds);

            if (pair.getFirst()) {
                this.hoveredGlue.setBounds(newBounds);
                VeilPacketManager.server().sendPacket(new HoneyGlueChangeBoundsPacket(newBounds, this.hoveredGlue.getUUID()));
            } else {
                SimLang.text(pair.getSecond() + getDimensionalText(bb))
                        .color(SimColors.NUH_UH_RED)
                        .sendStatus(player);
            }
        }

        return new Result(true);
    }

    @Override
    public void clientTick(final Level level, final LocalPlayer player) {
        final InteractionHand hand = this.getHoneyGlueHand(player);
        if (hand == null) {
            this.hoveredGlue = null;
            this.selectedPos = null;
            this.currentState = State.UNBOUND;
            return;
        }

        final BlockHitResult bhr = this.getHitResult();

        // 1.20.1: renderSelection needs the level to project its preview boxes out of the sub-level.
        this.renderSelection(level, bhr, player.isShiftKeyDown() ? SimColors.DISCARDABLE_ORANGE : SimColors.ACTIVE_YELLOW);
        this.updateHovered();
        this.renderHoneyGlue();
        this.checkBBValidity(player, player.getItemInHand(hand), bhr.getBlockPos(), AllKeys.altDown() || bhr.getType() != HitResult.Type.MISS);
    }

    private void renderSelection(final Level level, final BlockHitResult bhr, final int color) {
        // 1.20.1: bhr comes from getHitResult() -> Level#clip, which Sable's clip overwrite resolves
        // against sub-levels too, so getBlockPos()/selectedPos are PLOT-space positions (~2e7 blocks from
        // the origin) whenever the player is aiming at an assembled contraption - the getContainingClient
        // comparison below only makes sense because of that. catnip's Outliner renders in camera-relative
        // WORLD space, so the raw box projected almost purely from camera rotation and the highlight
        // ended up glued to the screen. Project the RENDER copy only; selectedPos and bhr stay plot-space
        // for the sub-level-local checks here and in checkBBValidity/selectPos (the packet sent to the
        // server also has to carry plot coordinates). See SimLevelUtil#projectOutlineOutOfSubLevel.
        if (AllKeys.altDown() && !AllKeys.shiftDown() && this.currentState == State.UNBOUND) {
            final dev.ryanhcode.sable.sublevel.ClientSubLevel glueHoverSubLevel = dev.ryanhcode.sable.Sable.HELPER.getContainingClient((new AABB(bhr.getBlockPos())).getCenter());
            if (glueHoverSubLevel != null) {
                // On a sub-level: catnip Outliner is axis-aligned-only - draw a rotated box instead.
                dev.simulated_team.simulated.client.RotatedSubLevelOutliner.show("HoneyGlue", glueHoverSubLevel, new AABB(bhr.getBlockPos()), color);
            } else {
                Outliner.getInstance().showAABB("HoneyGlue", new AABB(bhr.getBlockPos()))
                        .colored(color)
                        .withFaceTexture(SimSpecialTextures.HONEY_GLUE)
                        .disableLineNormals()
                        .lineWidth(1 / 16f);
            }
        } else if ((AllKeys.altDown() || bhr.getType() != HitResult.Type.MISS) && this.currentState == State.BINDING) {
            if (Sable.HELPER.getContainingClient(bhr.getBlockPos()) != Sable.HELPER.getContainingClient(this.selectedPos)) {
                return;
            }

            // 1.20.1: AABB.encapsulatingFullBlocks is 1.20.5+; the union of the two full-block boxes is identical.
            // Both ends are guaranteed to share one sub-level by the check above, so the union is a valid
            // plot-space box and a single projection puts it in the right place.
            final dev.ryanhcode.sable.sublevel.ClientSubLevel glueSpanSubLevel = dev.ryanhcode.sable.Sable.HELPER.getContainingClient((new AABB(bhr.getBlockPos()).minmax(new AABB(this.selectedPos))).getCenter());
            if (glueSpanSubLevel != null) {
                // On a sub-level: catnip Outliner is axis-aligned-only - draw a rotated box instead.
                dev.simulated_team.simulated.client.RotatedSubLevelOutliner.show("HoneyGlue", glueSpanSubLevel, new AABB(bhr.getBlockPos()).minmax(new AABB(this.selectedPos)), color);
            } else {
                Outliner.getInstance().showAABB("HoneyGlue", new AABB(bhr.getBlockPos()).minmax(new AABB(this.selectedPos)))
                        .colored(color)
                        .withFaceTexture(SimSpecialTextures.HONEY_GLUE)
                        .disableLineNormals()
                        .lineWidth(1 / 16f);
            }
        }
    }

    public void updateHovered() {
        final Player player = SimDistUtil.getClientPlayer();
        final Vec3 baseOrigin = player.getEyePosition();
        final Vec3 baseTarget = RaycastHelper.getTraceTarget(player, player.getAttributeValue(ForgeMod.BLOCK_REACH.get()) * 5, baseOrigin); // 1.20.1: BLOCK_INTERACTION_RANGE is 1.20.5+

        HoneyGlueEntity closestGlue = null;
        double distance = Double.MAX_VALUE;
        Direction closestDir = null;

        for (final HoneyGlueEntity entity : getHoneyGlue(player)) {
            final AABB toClip = entity.getBoundingBox();

            final SubLevel subLevel = Sable.HELPER.getContainingClient(toClip.getCenter());
            Vec3 subLevelOrigin = baseOrigin;
            Vec3 subLevelTarget = baseTarget;
            if (subLevel != null) {
                subLevelOrigin = subLevel.logicalPose().transformPositionInverse(baseOrigin);
                subLevelTarget = subLevel.logicalPose().transformPositionInverse(baseTarget);
            }

            final Optional<Vec3> clip;
            final boolean contains = toClip.contains(subLevelOrigin);
            if (contains) {
                clip = toClip.clip(subLevelTarget, subLevelOrigin);
            } else {
                clip = toClip.clip(subLevelOrigin, subLevelTarget);
            }

            if (clip.isPresent()) {
                final double hitDist = clip.get().distanceToSqr(subLevelOrigin);
                if (hitDist < distance) {
                    distance = hitDist;
                    closestGlue = entity;
                    closestDir = this.getDirectionFromAABBClip(toClip, subLevelOrigin, subLevelTarget, contains);
                }
            }
        }

        this.hoveredFace = closestDir;
        this.hoveredGlue = closestGlue;
    }

    private void renderHoneyGlue() {
        if (this.currentState == State.UNBOUND) {
            // 1.20.1: honey glue entities that sit on an assembled contraption live INSIDE the sub-level,
            // so getBoundingBox() is plot-space - updateHovered() above proves it by inverse-transforming
            // the player's eye into sub-level space before clipping against exactly these boxes. Handing
            // them to the world-space Outliner unprojected drew them ~2e7 blocks out (screen-glued).
            // updateHovered/extendHoneyBB and the HoneyGlueChangeBoundsPacket keep using the raw
            // plot-space bounding box; only the outline copy is projected.
            for (final HoneyGlueEntity entity : getHoneyGlue(SimDistUtil.getClientPlayer())) {
                if (entity == this.hoveredGlue) {
                    continue;
                }

                final dev.ryanhcode.sable.sublevel.ClientSubLevel gluePassiveSubLevel = dev.ryanhcode.sable.Sable.HELPER.getContainingClient((entity.getBoundingBox()).getCenter());
                if (gluePassiveSubLevel != null) {
                    // On a sub-level: catnip Outliner is axis-aligned-only - draw a rotated box instead.
                    dev.simulated_team.simulated.client.RotatedSubLevelOutliner.show("HoneyGluePassive" + entity, gluePassiveSubLevel, entity.getBoundingBox(), SimColors.PERCHANCE_ORANGE);
                } else {
                    Outliner.getInstance().showAABB("HoneyGluePassive" + entity, entity.getBoundingBox())
                            .colored(SimColors.PERCHANCE_ORANGE)
                            .disableLineNormals()
                            .lineWidth(1 / 64f);
                }
            }

            if (this.hoveredGlue != null) {
                final dev.ryanhcode.sable.sublevel.ClientSubLevel glueActiveSubLevel = dev.ryanhcode.sable.Sable.HELPER.getContainingClient((this.hoveredGlue.getBoundingBox()).getCenter());
                if (glueActiveSubLevel != null) {
                    // On a sub-level: catnip Outliner is axis-aligned-only - draw a rotated box instead.
                    dev.simulated_team.simulated.client.RotatedSubLevelOutliner.show("HoneyGlueActive" + this.hoveredGlue.getId(), glueActiveSubLevel, this.hoveredGlue.getBoundingBox(), SimColors.ACTIVE_YELLOW);
                } else {
                    Outliner.getInstance().chaseAABB("HoneyGlueActive" + this.hoveredGlue.getId(), this.hoveredGlue.getBoundingBox())
                            .colored(SimColors.ACTIVE_YELLOW)
                            .withFaceTexture(SimSpecialTextures.HONEY_GLUE)
                            .highlightFace(this.hoveredFace)
                            .disableLineNormals()
                            .lineWidth(1 / 16f);
                }
            }
        }
    }

    private boolean checkBBValidity(final Player player, final ItemStack honeyGlueStack, final BlockPos hoveredPos, final boolean showText) {
        int color = SimColors.ACTIVE_YELLOW;
        if (this.currentState == State.BINDING) {
            String key = "super_glue.click_to_confirm";

            // 1.20.1: AABB.encapsulatingFullBlocks is 1.20.5+; the union of the two full-block boxes is identical.
            final AABB bb = new AABB(this.selectedPos).minmax(new AABB(hoveredPos));
            boolean showDimensions = true;

            if (HoneyGlueMaxSizing.checkBBMax(bb)) {
                key = "super_glue.too_far";
                color = SimColors.DISCARDABLE_ORANGE;
            } else {
                if (!honeyGlueStack.isDamageableItem()) { // 1.20.1: no DataComponents.MAX_DAMAGE; same "has max damage" check
                    key = "super_glue.not_enough";
                    showDimensions = false;
                    color = SimColors.DISCARDABLE_ORANGE;
                } else if (player.isShiftKeyDown()) {
                    key = "super_glue.click_to_discard";
                    showDimensions = false;
                    color = SimColors.DISCARDABLE_ORANGE;
                }
            }

            if (showText) {
                final String dimensions = getDimensionalText(bb);
                CreateLang.translate(key)
                        .text(showDimensions ? dimensions : ".")
                        .color(color)
                        .sendStatus(player);
            }
        }

        return color == SimColors.ACTIVE_YELLOW;
    }

    public BlockHitResult getHitResult() {
        final Player player = SimDistUtil.getClientPlayer();
        final Level level = player.level();

        final ClipContext clipContext = new ClipContext(
                player.getEyePosition(),
                player.getEyePosition().add(player.getViewVector(SimDistUtil.getPartialTick()).scale(player.getAttributeValue(ForgeMod.BLOCK_REACH.get()))), // 1.20.1: BLOCK_INTERACTION_RANGE is 1.20.5+
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player // 1.20.1: ClipContext ctor takes the entity, not a CollisionContext
        );

        return level.clip(clipContext);
    }

    public Direction getDirectionFromAABBClip(final AABB aabb, Vec3 origin, Vec3 end, final boolean inside) {
        if (inside) {
            final Vec3 temp = origin;
            origin = end;
            end = temp;
        }

        final double d = end.x - origin.x;
        final double e = end.y - origin.y;
        final double f = end.z - origin.z;

        return AABBMixin.invokeGetDirection(aabb, origin, new double[]{1f}, null, d, e, f);
    }

    public AABB extendHoneyBB(AABB bb, final int delta) {
        if (this.hoveredFace == null) {
            return bb;
        }

        final int x = this.hoveredFace.getStepX() * delta;
        final int y = this.hoveredFace.getStepY() * delta;
        final int z = this.hoveredFace.getStepZ() * delta;

        final Direction.AxisDirection axisDirection = this.hoveredFace.getAxisDirection();
        if (axisDirection == Direction.AxisDirection.NEGATIVE)
            bb = bb.move(-x, -y, -z);

        final double maxX = Math.max(bb.maxX - x * axisDirection.getStep(), bb.minX);
        final double maxY = Math.max(bb.maxY - y * axisDirection.getStep(), bb.minY);
        final double maxZ = Math.max(bb.maxZ - z * axisDirection.getStep(), bb.minZ);
        return new AABB(bb.minX, bb.minY, bb.minZ, maxX, maxY, maxZ);
    }

    private static @NotNull String getDimensionalText(final AABB bb) {
        return "" /*". (X: " + (int) bounds.getXsize() + ", Y: " + (int) bounds.getYsize() + ", Z: " + (int) bounds.getZsize() + ")"*/;
    }

    private static @NotNull List<HoneyGlueEntity> getHoneyGlue(final Player player) {
        return player.level().getEntities(SimEntityTypes.HONEY_GLUE.get(), player.getBoundingBox().inflate(SimConfigService.INSTANCE.server().assembly.honeyGlueRange.get()), e -> true);
    }

    @Nullable
    public InteractionHand getHoneyGlueHand(final Player player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(SimItems.HONEY_GLUE.get()) ? InteractionHand.MAIN_HAND : // 1.20.1: registrate entry needs .get()
                player.getItemInHand(InteractionHand.OFF_HAND).is(SimItems.HONEY_GLUE.get()) ? InteractionHand.OFF_HAND :
                        null;
    }

    private void clearAndSwing(final Player player) {
        this.selectedPos = null;
        this.currentState = State.UNBOUND;
        player.swing(InteractionHand.MAIN_HAND);
    }

    public enum State {
        /**
         * No initial block has been selected
         */
        UNBOUND,

        /**
         * An initial block has been selected
         */
        BINDING
    }
}

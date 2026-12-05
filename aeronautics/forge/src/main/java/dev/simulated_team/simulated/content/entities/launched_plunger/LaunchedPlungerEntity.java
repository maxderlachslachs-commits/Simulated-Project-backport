package dev.simulated_team.simulated.content.entities.launched_plunger;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.physics.constraint.FreeConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.simulated_team.simulated.index.SimEntityDataSerializers;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.mixin_interface.PlayerLaunchedPlungerExtension;
import dev.simulated_team.simulated.service.SimConfigService;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Optional;
import java.util.UUID;

public class LaunchedPlungerEntity extends ThrowableProjectile {

    public static final EntityDataAccessor<Optional<UUID>> OTHER_PLUNGER = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    public static final EntityDataAccessor<Integer> OTHER_PLUNGER_ID = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.INT);

    public static final EntityDataAccessor<Direction> PLUNGED_DIRECTION = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.DIRECTION);
    public static final EntityDataAccessor<BlockPos> PLUNGED_BLOCK_POS = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.BLOCK_POS);
    public static final EntityDataAccessor<Boolean> IS_PLUNGED = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.BOOLEAN);

    public static final EntityDataAccessor<Boolean> IS_FIRST = SynchedEntityData.defineId(LaunchedPlungerEntity.class, EntityDataSerializers.BOOLEAN);

    public static final EntityDataAccessor<Vec3> TARGET_POS = SynchedEntityData.defineId(LaunchedPlungerEntity.class, SimEntityDataSerializers.VEC3);
    private static final double CLIENT_VELOCITY_SMOOTHING_ALPHA = 0.7;
    private final float animationOffset = (float) (Math.random() * 50);
    private final ForceTotal forceTotal = new ForceTotal();
    private final ForceTotal otherForceTotal = new ForceTotal();
    private Vec3 previousClientPosition = Vec3.ZERO;
    private Vec3 previousClientSmoothedVelocity = Vec3.ZERO;
    private Vec3 clientSmoothedVelocity = Vec3.ZERO;
    private Vec3 prevTargetPos = Vec3.ZERO;
    private LaunchedPlungerEntity cachedOtherPlunger;
    private int plungedTime = 0;
    private boolean addedToPlungerHandler = false;
    private PhysicsConstraintHandle constraint;

    // 1.20.1: ProjectileDeflection and Projectile#deflection do not exist; the deflection hook was removed in this backport.

    public LaunchedPlungerEntity(final EntityType<? extends LaunchedPlungerEntity> entityType, final Level level) {
        super(entityType, level);
    }

    public static LaunchedPlungerEntity create(final EntityType<? extends LaunchedPlungerEntity> entityType, final Level world) {
        return new LaunchedPlungerEntity(entityType, world);
    }

    @Override
    protected void defineSynchedData() { // 1.20.1: no SynchedEntityData.Builder; define on entityData directly
        //client stuff
        this.entityData.define(OTHER_PLUNGER_ID, -1);

        this.entityData.define(TARGET_POS, Vec3.ZERO);
        this.entityData.define(OTHER_PLUNGER, Optional.empty());
        this.entityData.define(PLUNGED_BLOCK_POS, BlockPos.ZERO);

        this.entityData.define(IS_FIRST, Boolean.FALSE);

        this.entityData.define(PLUNGED_DIRECTION, Direction.UP);
        this.entityData.define(IS_PLUNGED, false);
    }

    @Override
    public void tick() {
        final Level level = this.level();

        if (!level.isClientSide && !this.addedToPlungerHandler) {
            LaunchedPlungerServerHandler.addLaunchedPlunger(level, this);
            this.addedToPlungerHandler = true;
        }

        super.tick();

        final Entity owner = this.getOwner();

        // 1.20.1: FIX (pair not persisting across relog): only UNPAIRED plungers are owner-bound (they exist
        // as the launcher's mid-aim tether). A linked pair never dereferences its owner below, and must
        // survive both a reload (load() strips the owner of unpaired plungers only now) and its firer being
        // offline. Upstream discarded ANY ownerless plunger here, which deleted saved pairs on rejoin.
        if (owner == null && this.getData(OTHER_PLUNGER).isEmpty()) {
            this.discard();
            return;
        }

        final LaunchedPlungerEntity other = this.getOther();
        if (!level.isClientSide && other != null) {
            this.setData(TARGET_POS, other.position());
            final double distance = Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, this.position(), other.position()));
            if (distance > SimConfigService.INSTANCE.server().equipment.maxPlungerLauncherRange.get()) {
                this.discard();
            }
        } else {
            // 1.20.1: this clear is SERVER-ONLY now. TARGET_POS is server-authoritative synched data - the
            // server writes the partner's position into it every tick while the pair is linked. The clear
            // used to run on BOTH sides, and since the client takes this branch whenever getOther() fails to
            // resolve the partner locally, the client overwrote the value the server had just sent it with
            // Vec3.ZERO, every single tick. Any renderer path that trusts TARGET_POS (the isRemoved() branch,
            // and the "linked but not resolvable on this client" fallback) therefore always saw ZERO and gave
            // up, which is why shooting the FIRST plunger into a contraption dropped the whole cable: the
            // IS_FIRST end owns the rope, could not resolve its partner, and had no target to draw toward.
            if (!level.isClientSide) {
                this.setData(TARGET_POS, Vec3.ZERO);

                if (this.getEntityData().get(OTHER_PLUNGER).isPresent()) {
                    // 1.20.1: FIX (pair not persisting across relog): the link is saved but the partner
                    // entity is not resolvable THIS tick (its chunk / sub-level is still loading in after a
                    // rejoin - entities land in ServerLevel asynchronously). Upstream discarded here, which
                    // killed the pair on the first tick after reload (remove() then discards the partner as
                    // it appears). WAIT instead: getOther() retries every tick, and once both ends are live
                    // the cable renders again and physicsTick() lazily re-adds the physics constraint.
                } else if (owner instanceof final Player player && !player.isHolding(SimItems.PLUNGER_LAUNCHER.get())) {
                    this.discard();
                } else if (owner instanceof final Player player && player.isHolding(SimItems.PLUNGER_LAUNCHER.get())) {
                    final double distance = Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(this.level(), this.position(), player.position()));
                    if (distance > SimConfigService.INSTANCE.server().equipment.maxPlungerLauncherRange.get()) {
                        this.discard();
                    }
                }
            } else if (owner instanceof final Player player) {
                final PlayerLaunchedPlungerExtension duck = (PlayerLaunchedPlungerExtension) player;
                duck.simulated$setLaunchedPlunger(this);
            }
        }

        if (this.getData(IS_PLUNGED)) {
            this.setDeltaMovement(Vec3.ZERO);
            this.lookAt(EntityAnchorArgument.Anchor.FEET, this.position().add(Vec3.atLowerCornerOf(this.getData(PLUNGED_DIRECTION).getNormal()).scale(0.05f)));

            if (this.firstTick) {
                this.plungedTime = 20;
            } else if (this.plungedTime < 20) {
                this.plungedTime++;
            }

            final BlockPos plungedPos = this.getData(PLUNGED_BLOCK_POS);
            if ((level.isLoaded(plungedPos) && level.getBlockState(plungedPos).isAir())) {
                final SubLevel containing = Sable.HELPER.getContaining(this);
                if (containing != null) {
                    EntitySubLevelUtil.kickEntity(containing, this);
                }

                this.resetPlunged();
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SimSoundEvents.PLUNGER_RELEASE.event(), SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }

        if (level.isClientSide) {
            this.tickSmoothing();
        }
    }

    private void tickSmoothing() {
        final Vec3 movement = this.position().subtract(this.previousClientPosition);
        this.previousClientPosition = this.position();

        this.previousClientSmoothedVelocity = this.clientSmoothedVelocity;
        this.clientSmoothedVelocity = this.clientSmoothedVelocity.add(movement.subtract(this.clientSmoothedVelocity).scale(CLIENT_VELOCITY_SMOOTHING_ALPHA));
    }

    /**
     * @return local attachment point vector for this plunger
     */
    public Vec3 getAttachmentPos(final float partialTick) {
        Vec3 pos = this.getPosition(partialTick);

        if (this.isPlunged()) {
            pos = pos.add(Vec3.atLowerCornerOf(this.getData(PLUNGED_DIRECTION).getNormal()).scale(0.6));
        }

        return pos;
    }

    /**
     * @return local attachment point vector for this plunger
     */
    public Vec3 getAttachmentPos() {
        Vec3 pos = this.position();

        if (this.isPlunged()) {
            pos = pos.add(Vec3.atLowerCornerOf(this.getData(PLUNGED_DIRECTION).getNormal()).scale(0.6));
        }

        return pos;
    }

    public void physicsTick(final ServerSubLevel subLevel, final RigidBodyHandle handle, final double timeStep) {
        final LaunchedPlungerEntity otherPlunger = this.getOther();
        if (otherPlunger != null) {
            if (this.isPlunged() && otherPlunger.isPlunged()) {
                final ServerSubLevel otherSubLevel = (ServerSubLevel) Sable.HELPER.getContaining(otherPlunger);
                if (subLevel == otherSubLevel) return;

                final RigidBodyHandle otherHandle = otherSubLevel != null ? RigidBodyHandle.of(otherSubLevel) : null;

                if (otherSubLevel == null || this.getId() > otherPlunger.getId()) {
                    final Vec3 attachmentPos = subLevel.logicalPose().transformPosition(this.getAttachmentPos());
                    Vec3 otherAttachmentPos = otherPlunger.getAttachmentPos();

                    if (otherSubLevel != null)
                        otherAttachmentPos = otherSubLevel.logicalPose().transformPosition(otherAttachmentPos);

                    final Vector3d force = JOMLConversion.toJOML(otherAttachmentPos.subtract(attachmentPos));

                    final double maxLength = 12.0;
                    if (force.lengthSquared() > maxLength * maxLength) {
                        force.normalize(maxLength);
                    }

                    force.mul(40.0);

                    if (force.lengthSquared() < 0.001 * 0.001) {
                        return;
                    }

                    final Vector3dc localAttachmentPos1 = JOMLConversion.toJOML(this.getAttachmentPos());
                    final Vector3d velocity = Sable.HELPER.getVelocity(this.level(), subLevel, localAttachmentPos1, new Vector3d());
                    if (otherHandle != null) {
                        final Vector3d localAttachmentPos2 = JOMLConversion.toJOML(otherPlunger.getAttachmentPos());
                        velocity.add(Sable.HELPER.getVelocity(this.level(), otherSubLevel, localAttachmentPos2));
                    }

                    final Vector3d localForce1 = subLevel.logicalPose().transformNormalInverse(force, new Vector3d());
                    double inverseNormalMass = subLevel.getMassTracker().getInverseNormalMass(localAttachmentPos1, localForce1);

                    if (otherHandle != null) {
                        final Vector3d localAttachmentPos2 = JOMLConversion.toJOML(otherPlunger.getAttachmentPos());
                        final Vector3d localForce2 = otherSubLevel.logicalPose().transformNormalInverse(force, new Vector3d());
                        inverseNormalMass = Math.max(inverseNormalMass, otherSubLevel.getMassTracker().getInverseNormalMass(localAttachmentPos2, localForce2));
                    }

                    final double scaleFactor = 1.0 / inverseNormalMass * 0.07 * timeStep;
                    this.forceTotal.applyImpulseAtPoint(subLevel, localAttachmentPos1, localForce1.mul(scaleFactor));
                    handle.applyForcesAndReset(this.forceTotal);

                    if (otherHandle != null) {
                        final Vector3d localForce2 = otherSubLevel.logicalPose().transformNormalInverse(force, new Vector3d())
                                .mul(-scaleFactor);
                        this.otherForceTotal.applyImpulseAtPoint(otherSubLevel, JOMLConversion.toJOML(otherPlunger.getAttachmentPos()), localForce2);
                        otherHandle.applyForcesAndReset(this.otherForceTotal);
                    }
                }

                if (this.constraint == null && otherPlunger.constraint == null) {
                    final FreeConstraintConfiguration constraintConfig = new FreeConstraintConfiguration(
                            JOMLConversion.toJOML(this.getAttachmentPos()),
                            JOMLConversion.toJOML(otherPlunger.getAttachmentPos()),
                            new Quaterniond()
                    );

                    final SubLevelPhysicsSystem physicsSystem = SubLevelPhysicsSystem.get(subLevel.getLevel());
                    this.constraint = physicsSystem.getPipeline().addConstraint(subLevel, (ServerSubLevel) Sable.HELPER.getContaining(otherPlunger), constraintConfig);


                    for (final ConstraintJointAxis axis : ConstraintJointAxis.LINEAR) {
                        this.constraint.setMotor(axis, 0.0, 0.0, 1.0, false, 50.0);
                    }

                    // angular axes
                    for (final ConstraintJointAxis axis : ConstraintJointAxis.ANGULAR) {
                        this.constraint.setMotor(axis, 0.0, 0.0, 0.25, false, 50.0);
                    }
                }
            }
        }
    }


    @Override
    public Vec3 getLightProbePosition(final float partialTicks) {
        return this.getAttachmentPos(partialTicks);
    }

    @Override
    protected AABB makeBoundingBox() {
        final AABB bb = this.getDimensions(this.getPose()).makeBoundingBox(this.position());
        return bb.move(0.0, -bb.getYsize() / 2.0, 0.0);
    }

    private void removeConstraint() {
        if (this.constraint != null) {
            this.constraint.remove();
        }
    }

    public int getPlungedTime() {
        return this.plungedTime;
    }

    public float getAnimationOffset() {
        return this.animationOffset;
    }

    @Override
    protected boolean canHitEntity(final Entity entity) {
        return false;
    }

    @Override
    protected void onHitBlock(final @NotNull BlockHitResult blockHitResult) {
        super.onHitBlock(blockHitResult);
        this.removeConstraint();
        this.noPhysics = true;

        final SubLevel subLevel = Sable.HELPER.getContaining(this.level(), blockHitResult.getLocation());

        Vec3 selfPos = this.position();
        Vec3 diff = blockHitResult.getLocation().subtract(this.position());
        if (subLevel != null) { // add us to the sublevel
            selfPos = subLevel.logicalPose().transformPositionInverse(selfPos);
            diff = blockHitResult.getLocation().subtract(selfPos);
        }

        this.setDeltaMovement(diff);
        final Vec3 nudge = diff.normalize().scale(0.05F);
        this.setPosRaw(selfPos.x() - nudge.x(), selfPos.y() - nudge.y(), selfPos.z() - nudge.z());

        this.setData(IS_PLUNGED, true);
        this.setData(PLUNGED_DIRECTION, blockHitResult.getDirection());
        this.setData(PLUNGED_BLOCK_POS, blockHitResult.getBlockPos());

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SimSoundEvents.PLUNGER_PLACE.event(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void remove(final RemovalReason removalReason) {
        this.removeConstraint();

        if (!this.level().isClientSide) {
            this.playSound(SimSoundEvents.PLUNGER_RELEASE.event(), 1.0f, 0.9f + 0.2f * this.level().random.nextFloat());
            LaunchedPlungerServerHandler.removeLaunchedPlunger(this.level(), this);
        }

        super.remove(removalReason);
        final LaunchedPlungerEntity other = this.getOther();
        if (other != null && !other.isRemoved()) {
            other.discard();
            this.setOther(null);
        }
    }

    @Override
    protected void addAdditionalSaveData(final CompoundTag compoundTag) {
        final Optional<UUID> other = this.getData(OTHER_PLUNGER);
        other.ifPresent(value -> compoundTag.putUUID("OtherPlunger", value));

        compoundTag.put("PlungedBlockPos", NbtUtils.writeBlockPos(this.getData(PLUNGED_BLOCK_POS)));
        compoundTag.put("TargetPos", VecHelper.writeNBT(this.getData(TARGET_POS)));
        NBTHelper.writeEnum(compoundTag, "PlungedDir", this.getData(PLUNGED_DIRECTION));
        compoundTag.putBoolean("IsPlunged", this.getData(IS_PLUNGED));

        compoundTag.putBoolean("IsFirst", this.getData(IS_FIRST));

        super.addAdditionalSaveData(compoundTag);
    }

    @Override
    protected void readAdditionalSaveData(final CompoundTag compoundTag) {
        this.setData(IS_PLUNGED, compoundTag.getBoolean("IsPlunged"));

        this.setData(PLUNGED_DIRECTION, NBTHelper.readEnum(compoundTag, "PlungedDir", Direction.class));
        this.setData(PLUNGED_BLOCK_POS, NbtUtils.readBlockPos(compoundTag.getCompound("PlungedBlockPos"))); // 1.20.1: readBlockPos takes the compound directly
        this.setData(TARGET_POS, VecHelper.readNBT((ListTag) compoundTag.get("TargetPos")));

        this.setData(IS_FIRST, compoundTag.getBoolean("IsFirst"));

        if (compoundTag.contains("OtherPlunger")) {
            this.setData(OTHER_PLUNGER, Optional.of(compoundTag.getUUID("OtherPlunger")));
        }

        super.readAdditionalSaveData(compoundTag);
    }

    public void resetPlunged() {
        this.setData(IS_PLUNGED, false);
        this.setData(PLUNGED_DIRECTION, Direction.UP);
        this.setData(PLUNGED_BLOCK_POS, BlockPos.ZERO);

        this.noPhysics = false;
    }

    // 1.20.1: Projectile#deflection hook does not exist; removed (discard-on-attack still handled by skipAttackInteraction)

    @Override
    public boolean skipAttackInteraction(final Entity entity) {
        if (entity instanceof Player) {
            this.discard();
        }

        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0;
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return null;
    }

    @Override
    public boolean isShiftKeyDown() {
        return true;
    }

    public LaunchedPlungerEntity getOther() {
        if (this.cachedOtherPlunger != null && this.cachedOtherPlunger.isAlive()) {
            return this.cachedOtherPlunger;
        }

        if (!this.level().isClientSide) {
            final Optional<UUID> otherID = this.getData(OTHER_PLUNGER);
            if (otherID.isPresent()) {
                final Entity entity = ((ServerLevel) this.level()).getEntity(otherID.get());
                if (entity instanceof LaunchedPlungerEntity) {
                    this.setData(OTHER_PLUNGER_ID, entity.getId());
                    this.cachedOtherPlunger = (LaunchedPlungerEntity) entity;
                } else {
                    this.setData(OTHER_PLUNGER_ID, -1);
                }
            }
        } else {
            final int otherID = this.getData(OTHER_PLUNGER_ID);
            if (otherID != -1) {
                final Entity entity = this.level().getEntity(otherID);
                // 1.20.1: also CLEAR the cache when the lookup fails, instead of leaving the previous value
                // in place. Otherwise getOther() silently means two different things - "the live partner" and
                // "the partner as it was some frames ago" - which masks the not-yet-tracked case the renderer
                // now handles explicitly through the synced TARGET_POS.
                this.cachedOtherPlunger = entity instanceof final LaunchedPlungerEntity plunger ? plunger : null;
            }
        }

        return this.cachedOtherPlunger;
    }

    public void setOther(final LaunchedPlungerEntity other) {
        this.cachedOtherPlunger = other;

        this.setData(OTHER_PLUNGER, Optional.ofNullable(other == null ? null : other.getUUID()));
        this.setData(OTHER_PLUNGER_ID, other == null ? -1 : other.getId());
    }

    public @NotNull Vec3 getTarget() {
        return this.getClientTarget(1);
    }

    public @NotNull Vec3 getClientTarget(final float pt) {
        if (this.level().isClientSide()) {
            if (this.firstTick) {
                this.prevTargetPos = this.getData(TARGET_POS);
            }

            return this.prevTargetPos = VecHelper.lerp(pt, this.prevTargetPos, this.getData(TARGET_POS));
        }

        return this.getData(TARGET_POS);
    }

    @Override
    public void load(final CompoundTag compound) {
        super.load(compound);
        // 1.20.1: FIX (pair not persisting across relog): upstream unconditionally stripped the owner here
        // ("so that plungers without a pair will be removed when loaded") - but tick()'s ownerless cull then
        // ran for LINKED pairs too, so a saved pair deleted itself on the first tick after rejoin. Strip the
        // owner ONLY from unpaired plungers (the mid-aim launcher tether, meaningless after a reload); a
        // linked pair keeps its saved owner and survives. Paired with the tick() gate change below.
        if (this.getData(OTHER_PLUNGER).isEmpty()) {
            this.setOwner(null); // vanilla ignores null (kept for parity with the upstream line)
            this.ownerUUID = null;
        }
    }

    public boolean isPlunged() {
        return this.getData(LaunchedPlungerEntity.IS_PLUNGED);
    }

    public <T> T getData(final EntityDataAccessor<T> accessor) {
        return this.entityData.get(accessor);
    }

    public <T> void setData(final EntityDataAccessor<T> accessor, final T value) {
        this.entityData.set(accessor, value);
    }

    public Vec3 getClientSmoothedVelocity(final float partialTicks) {
        return this.previousClientSmoothedVelocity.lerp(this.clientSmoothedVelocity, partialTicks);
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.create.blueprint;

import com.simibubi.create.content.equipment.blueprint.BlueprintEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.annotation.MixinModVersionConstraint;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

// 1.20.1: upstream swaps Create's own AABB check for Player#canInteractWithEntity, which only exists
// from 1.20.5 (sable patches reach through ServerGamePacketListenerImpl on this version instead).
// The equivalent here keeps Create's AABB math but measures the player in the blueprint's own space,
// so a blueprint riding a rotated ship stays usable.
@MixinModVersionConstraint("(,6.0.11)")
@Mixin(value = BlueprintEntity.class, remap = false)
public abstract class BlueprintEntityMixin extends Entity {
    public BlueprintEntityMixin(final EntityType<?> entityType, final Level level) {
        super(entityType, level);
    }

    /**
     * @author IThundxr
     * @reason Measure blueprint reach through sable's sub-level aware projection.
     */
    @Overwrite
    public boolean canPlayerUse(final Player player) {
        final AABB box = this.getBoundingBox();

        Vec3 playerPos = player.position();
        final SubLevel subLevel = Sable.HELPER.getContaining(this);
        if (subLevel != null) {
            // The blueprint's AABB is only axis-aligned in plot space, so measure there.
            playerPos = subLevel.logicalPose().transformPositionInverse(
                    Sable.HELPER.projectOutOfSubLevel(player.level(), playerPos));
        }

        double dx = 0;
        if (box.minX > playerPos.x) {
            dx = box.minX - playerPos.x;
        } else if (playerPos.x > box.maxX) {
            dx = playerPos.x - box.maxX;
        }

        double dy = 0;
        if (box.minY > playerPos.y) {
            dy = box.minY - playerPos.y;
        } else if (playerPos.y > box.maxY) {
            dy = playerPos.y - box.maxY;
        }

        double dz = 0;
        if (box.minZ > playerPos.z) {
            dz = box.minZ - playerPos.z;
        } else if (playerPos.z > box.maxZ) {
            dz = playerPos.z - box.maxZ;
        }

        return (dx * dx + dy * dy + dz * dz) <= 64.0D;
    }
}

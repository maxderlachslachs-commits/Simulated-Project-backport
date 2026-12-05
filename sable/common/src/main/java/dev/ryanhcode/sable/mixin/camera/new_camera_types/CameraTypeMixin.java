package dev.ryanhcode.sable.mixin.camera.new_camera_types;

import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Arrays;

/**
 * thank you thunder i love enum mixins
 *
 * <p>Adds the {@code SUB_LEVEL_VIEW} and {@code SUB_LEVEL_VIEW_UNLOCKED} constants to the
 * {@link CameraType} enum (the mixin static block is appended to the target's {@code <clinit>}) and
 * overwrites {@code cycle()} to include them.</p>
 *
 * <p>1.20.1 ADAPTATIONS (javap-verified): the synthetic values field is named {@code $VALUES} and
 * the cached copy {@code VALUES} exists, both as on 1.21; the enum constructor is
 * {@code (String,int,boolean,boolean)} via the synthetic prefix. The upstream shaded
 * {@code mixinextras.lib.apache.commons.ArrayUtils} is replaced with plain
 * {@link Arrays#copyOf} (not guaranteed present in the backport's MixinExtras), and the Java 21
 * qualified-enum {@code switch} in {@code cycle()} is replaced with an {@code ==} chain
 * (JAVA_17 compatibility level; also avoids a synthetic switch-map class inside a mixin).</p>
 */
@Mixin(CameraType.class)
public class CameraTypeMixin {
    @Shadow
    @Final
    @Mutable
    private static CameraType[] $VALUES;

    @Final
    @Shadow
    @Mutable
    private static CameraType[] VALUES;

    static {
        final CameraType subLevelView = create("SUB_LEVEL_VIEW", $VALUES.length, false, false);

        $VALUES = sable$append($VALUES, subLevelView);

        VALUES = sable$append(VALUES, subLevelView);

        final CameraType subLevelViewUnlocked = create("SUB_LEVEL_VIEW_UNLOCKED", $VALUES.length, false, false);

        $VALUES = sable$append($VALUES, subLevelViewUnlocked);

        VALUES = sable$append(VALUES, subLevelViewUnlocked);
    }

    @Unique
    private static CameraType[] sable$append(final CameraType[] array, final CameraType element) {
        final CameraType[] grown = Arrays.copyOf(array, array.length + 1);
        grown[array.length] = element;
        return grown;
    }

    @Invoker(value = "<init>")
    private static CameraType create(final String name, final int ordinal, final boolean firstPerson, final boolean mirrored) {
        throw new AssertionError("Unreachable");
    }

    /**
     * @author RyanH
     * @reason Sable camera type. TODO: Make this not as incompatible
     */
    @Overwrite
    public CameraType cycle() {
        if ((Object) this == SableCameraTypes.SUB_LEVEL_VIEW) {
            return SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED;
        }

        if ((Object) this == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            return CameraType.THIRD_PERSON_FRONT;
        }

        if ((Object) this == CameraType.FIRST_PERSON) {
            return CameraType.THIRD_PERSON_BACK;
        }

        if ((Object) this == CameraType.THIRD_PERSON_BACK) {
            return SableCameraTypes.SUB_LEVEL_VIEW;
        }

        if ((Object) this == CameraType.THIRD_PERSON_FRONT) {
            return CameraType.FIRST_PERSON;
        }

        return null;
    }
}

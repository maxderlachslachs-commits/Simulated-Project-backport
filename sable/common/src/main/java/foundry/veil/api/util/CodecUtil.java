package foundry.veil.api.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.List;

/**
 * Minimal backport shim for Veil's codec helpers.
 *
 * <p>Only {@link #VECTOR3D_CODEC} is mirrored (rope strand persistence). The serialized form is the
 * same {@code [x, y, z]} double list Veil writes, so saved data stays compatible.</p>
 */
public final class CodecUtil {

    public static final Codec<Vector3dc> VECTOR3D_CODEC = Codec.DOUBLE.listOf().comapFlatMap(
            list -> list.size() == 3
                    ? DataResult.success(new Vector3d(list.get(0), list.get(1), list.get(2)))
                    : DataResult.error(() -> "Vector3d must have 3 elements, had " + list.size()),
            vector -> List.of(vector.x(), vector.y(), vector.z()));

    private CodecUtil() {
    }
}

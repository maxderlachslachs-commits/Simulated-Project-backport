package dev.ryanhcode.sable.index;

import net.minecraft.client.gui.components.toasts.SystemToast;

/**
 * 1.20.1 backport note: upstream (1.21.1) instantiates dedicated {@code SystemToast.SystemToastId}
 * tokens, but on 1.20.1 the toast id type is the fixed {@code SystemToast.SystemToastIds} enum,
 * which cannot be extended. The ids are only used as dedup tokens by
 * {@link SystemToast#addOrUpdate}, so each Sable toast is mapped to a distinct vanilla id that
 * cannot realistically collide on an integrated server. UNSECURE_SERVER_WARNING is used for the
 * physics failure toast because it has the longest display time.
 */
public class SableToasts {
    public static final SystemToast.SystemToastIds SUB_LEVEL_LOAD_FAILURE = SystemToast.SystemToastIds.WORLD_ACCESS_FAILURE;
    public static final SystemToast.SystemToastIds SUB_LEVEL_SAVE_FAILURE = SystemToast.SystemToastIds.PACK_COPY_FAILURE;
    public static final SystemToast.SystemToastIds SUB_LEVEL_PHYSICS_FAILURE = SystemToast.SystemToastIds.UNSECURE_SERVER_WARNING;
}

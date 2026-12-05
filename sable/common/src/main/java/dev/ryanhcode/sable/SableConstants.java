package dev.ryanhcode.sable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Phase 0 stub. Реальный common-код Sable переносим в Фазе 1+.
 */
public final class SableConstants {
    public static final String MOD_ID = "sable";
    public static final Logger LOG = LoggerFactory.getLogger("Sable");

    private SableConstants() {}

    public static void init() {
        LOG.info("[Sable backport] common init — Forge 1.20.1 skeleton OK");
    }
}

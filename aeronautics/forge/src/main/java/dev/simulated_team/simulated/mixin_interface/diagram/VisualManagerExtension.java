package dev.simulated_team.simulated.mixin_interface.diagram;

// 1.20.1: from Aeronautics/simulated/common/src/main/java/dev/simulated_team/simulated/mixin_interface/diagram/VisualManagerExtension.java
// (sable's loader package is "forge" instead of "neoforge" on this backport).
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.flywheel.SubLevelEmbedding;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;

public interface VisualManagerExtension {

    SubLevelEmbedding sable$getBEEmbeddingInfo(ClientSubLevel subLevel);
}

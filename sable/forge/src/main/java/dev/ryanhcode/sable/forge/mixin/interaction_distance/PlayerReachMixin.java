package dev.ryanhcode.sable.forge.mixin.interaction_distance;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.extensions.IForgePlayer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Makes Forge's own block reach test sub-level aware, so mods that call it directly work on ships.
 *
 * <p><b>Why.</b> Upstream patches the test itself ({@code Player#canInteractWithBlock}, 1.20.5+ API), so
 * every mod's reach check works on a ship for free. With no such method on 1.20.1 the backport patched
 * the two vanilla call sites instead, and anything calling the test directly went around them. Reported
 * 2026-09-28 against Create Repair 1.3.0, which backports Create's 1.21 fixes and rewrites eight
 * interaction paths onto {@code canReach} — value panels on a ship open and never apply, because its
 * {@code @ModifyExpressionValue} discards the sub-level-aware answer our Create compat mixin produces
 * and substitutes {@code canReach}.</p>
 *
 * <p><b>Read this before touching the reach code.</b> Forge 47.4 computes the answer three times:</p>
 *
 * <pre>
 * a = testPlayerCanReach(pos)     // private helper; calls canReach at a site Sable does NOT redirect
 * b = player.canReach(pos, 1.5)   // Sable redirects this one
 * ok = (a == b) ? player.canReachRaw(pos, 1.5) : b
 * </pre>
 *
 * <p>Before this mixin the two halves disagreed on a ship — {@code a} false, {@code b} true — and the
 * handler accepted {@code b}. Making {@code canReach} itself aware makes them agree, which hands the
 * decision to {@code canReachRaw}; that is why this class must land together with the
 * {@code canReachRaw} redirects in {@link ServerPlayerGameModeReachMixin} and
 * {@link ServerGamePacketListenerImplReachMixin}. Adding this one alone makes ships unbreakable and
 * unbuildable, which is exactly what happened on the first attempt.</p>
 *
 * <p><b>Why a declared method rather than an injector.</b> {@code canReach} is an interface default
 * method, and Mixin 0.8.5 refuses injectors inside an interface mixin outright ("Injector in interface
 * is unsupported"). Declaring it on {@link Player} merges it into the class, and a class method
 * overrides an inherited default for every caller, whether the call site emits {@code invokeinterface}
 * or {@code invokevirtual}. The body therefore reproduces Forge's, read out of
 * {@code IForgePlayer} in forge-1.20.1-47.4.20-universal.jar with javap — including {@code <=} rather
 * than {@code <}, and {@code getBlockReach()}, which is the attribute plus 0.5 in creative.</p>
 *
 * <p><b>What actually changes.</b> Only which frame the eye is measured in. The pose is rigid, so
 * measuring inside the sub-level gives the true world distance — which is what the comparison wanted all
 * along, and what comparing a world-space eye against plot coordinates (~2.05e7) could never give. Range
 * is still enforced on a ship, and a block outside a sub-level takes a path identical to stock Forge.</p>
 */
@Mixin(Player.class)
public abstract class PlayerReachMixin implements IForgePlayer {

	@Override
	public boolean canReach(final BlockPos pos, final double padding) {
		final Player self = (Player) (Object) this;
		final double reach = this.getBlockReach() + padding;
		final SubLevel subLevel = Sable.HELPER.getContaining(self.level(), pos);

		final Vec3 eye = subLevel == null
				? self.getEyePosition()
				: subLevel.logicalPose().transformPositionInverse(self.getEyePosition());

		return eye.distanceToSqr(Vec3.atCenterOf(pos)) <= reach * reach;
	}
}

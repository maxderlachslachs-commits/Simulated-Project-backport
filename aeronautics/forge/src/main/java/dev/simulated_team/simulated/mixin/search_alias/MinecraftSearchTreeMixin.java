package dev.simulated_team.simulated.mixin.search_alias;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.simulated_team.simulated.client.SearchAlias;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Feeds the datapack-driven search aliases ({@code assets/<ns>/simulated/search_aliases/*.json}) into
 * the creative name search, so an item can be found by an extra word it does not carry in its name.
 *
 * <p>1.20.1: upstream mixes into {@code SessionSearchTrees}, which does not exist on this version —
 * its role is split between {@link Minecraft} and {@code SearchRegistry}. The one call site that
 * matters is the string function backing {@code FullTextSearchTree}: Forge's patched
 * {@code Minecraft#createSearchTrees} registers, for every creative tab key from
 * {@code CreativeModeTabSearchRegistry#getNameSearchKeys}, a builder whose filler is
 * {@code Minecraft#method_1525} — and that method is the only place the name tree turns an
 * {@link ItemStack} into indexable strings. Wrapping its {@code getTooltipLines} call is therefore
 * narrower than upstream's {@code method = "*"} while covering every tab, vanilla and modded alike.</p>
 *
 * <p>The tag search tree is a separate {@code IdSearchTree} fed from {@code ItemStack#getTags()} and
 * never reaches this method, so {@code #tag} queries are unaffected. Because the hook sits in the
 * filler rather than at registration time, aliases are re-read on every tree rebuild (resource
 * reload, creative tab refresh) instead of being captured once.</p>
 */
@Mixin(Minecraft.class)
public class MinecraftSearchTreeMixin {

    // 1.20.1: targeted by SRG name. The method is unnamed in Mojang's mappings, so Loom falls back to
    // the intermediary "method_1525" — a name this project's Parchment/official AP cannot resolve: it
    // warns "Unable to determine descriptor for @WrapOperation target method" and emits no refmap entry,
    // which would leave the injector looking for a method that does not exist in production. Production
    // classes carry SRG names (every refmap entry in this jar maps *to* m_*), so the SRG literal is what
    // the refmap would have produced. Same belt-and-braces form the backport already uses elsewhere,
    // e.g. EntityTypeMixin's {"m_185991_", "method_17843", "lambda$loadEntityRecursive$7"}.
    @WrapOperation(
            method = {"m_231429_", "method_1525"},
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/world/item/ItemStack;getTooltipLines"
                            + "(Lnet/minecraft/world/entity/player/Player;"
                            + "Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;"))
    private static List<Component> simulated$appendSearchAliases(final ItemStack stack, final Player player,
                                                                 final TooltipFlag flag,
                                                                 final Operation<List<Component>> original) {
        final List<Component> lines = original.call(stack, player, flag);
        final List<String> aliases = SearchAlias.getAliases(stack);

        // Do not mutate the tooltip list returned by ItemStack; create an augmented copy only when
        // aliases exist. (getAliases always allocates a list of its own, so the early return saves the
        // second list, not every allocation.)
        if (aliases.isEmpty()) {
            return lines;
        }

        final List<Component> withAliases = new ArrayList<>(lines);
        for (final String alias : aliases) {
            withAliases.add(Component.literal(alias));
        }
        return withAliases;
    }
}

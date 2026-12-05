package dev.ryanhcode.sable.mixin.options;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ryanhcode.sable.config.SubLevelSettingsScreen;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Adds a button to access the sable menu on integrated servers to the {@link OptionsScreen}
 *
 * <p>1.20.1 backport notes: {@code OptionsScreen} lives in
 * {@code net.minecraft.client.gui.screens} (no {@code .options} subpackage) and still has
 * {@code createOnlineButton()} returning a {@link LayoutElement} (javap-verified). On 1.20.1
 * {@code LinearLayout} is the fixed-size space-distributing variant without
 * {@code vertical()}/{@code spacing()}, so a content-sized {@link GridLayout} with
 * {@code rowSpacing(5)} replicates upstream's {@code LinearLayout.vertical().spacing(5)}.
 * In singleplayer, 1.20.1's createOnlineButton returns the difficulty button row instead of the
 * online-options button; the Sable button is stacked underneath it all the same. The grid cell
 * grows ~25px taller, which the options grid absorbs — worth an eyeball in-game.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

    @Shadow @Final private Options options;

    protected OptionsScreenMixin(final Component component) {
        super(component);
    }

    @ModifyReturnValue(method = "createOnlineButton", at = @At("RETURN"))
    public LayoutElement sable$createSableButton(LayoutElement original) {
        if (this.minecraft.level == null || !this.minecraft.hasSingleplayerServer()) {
            return original;
        }

        final Button sableButton = Button.builder(SubLevelSettingsScreen.TITLE, (event) -> {
            this.minecraft.setScreen(new SubLevelSettingsScreen(this, this.options, SubLevelSettingsScreen.TITLE));
        }).pos(0, 30).size(150, 20).build();

        final GridLayout layout = new GridLayout();
        layout.rowSpacing(5);
        layout.addChild(original, 0, 0);
        layout.addChild(sableButton, 1, 0);
        return layout;
    }


}

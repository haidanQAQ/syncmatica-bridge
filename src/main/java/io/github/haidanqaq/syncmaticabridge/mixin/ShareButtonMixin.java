package io.github.haidanqaq.syncmaticabridge.mixin;

import ch.endte.syncmatica.litematica.gui.ButtonListenerShare;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicPlacement;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetContainer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WidgetContainer.class, remap = false)
abstract class ShareButtonMixin {
    @Inject(method = "addButton", at = @At("HEAD"))
    private void bridgeEnableLocalShare(ButtonBase button, IButtonActionListener listener,
                                        CallbackInfoReturnable<ButtonBase> callback) {
        if ((Object) this instanceof WidgetSchematicPlacement widget
                && listener instanceof ButtonListenerShare
                && Minecraft.getInstance().hasSingleplayerServer()
                && !ch.endte.syncmatica.litematica.LitematicManager.getInstance().isSyncmatic(widget.placement)) {
            button.setEnabled(true);
        }
    }
}

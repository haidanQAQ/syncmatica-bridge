package io.github.haidanqaq.syncmaticabridge.mixin;

import ch.endte.syncmatica.litematica.gui.ButtonListenerChangeMenu;
import fi.dy.masa.litematica.gui.GuiMainMenu;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GuiBase.class, remap = false)
abstract class SharedSchematicsMenuMixin {
    @Inject(method = "addButton", at = @At("HEAD"), cancellable = true)
    private void bridgeHideSharedSchematics(ButtonBase button, IButtonActionListener listener,
                                           CallbackInfoReturnable<ButtonBase> callback) {
        if ((Object) this instanceof GuiMainMenu && listener instanceof ButtonListenerChangeMenu
                && Minecraft.getInstance().hasSingleplayerServer()) {
            callback.setReturnValue(button);
        }
    }
}

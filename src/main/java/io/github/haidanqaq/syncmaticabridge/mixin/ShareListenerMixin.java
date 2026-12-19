package io.github.haidanqaq.syncmaticabridge.mixin;

import ch.endte.syncmatica.litematica.LitematicManager;
import ch.endte.syncmatica.litematica.gui.ButtonListenerShare;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import io.github.haidanqaq.syncmaticabridge.Bridge;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ButtonListenerShare.class, remap = false)
abstract class ShareListenerMixin {
    @Shadow @Final private SchematicPlacement schematicPlacement;

    @Inject(method = "actionPerformedWithButton", at = @At("HEAD"), cancellable = true)
    private void bridgeChooseServer(ButtonBase button, int mouseButton, CallbackInfo callback) {
        if (Minecraft.getInstance().hasSingleplayerServer() && GuiBase.isShiftDown()) {
            callback.cancel();
            if (!LitematicManager.getInstance().isSyncmatic(schematicPlacement)) {
                Bridge.selectServer(schematicPlacement);
            }
        }
    }
}

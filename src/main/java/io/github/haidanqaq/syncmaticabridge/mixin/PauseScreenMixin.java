package io.github.haidanqaq.syncmaticabridge.mixin;

import io.github.haidanqaq.syncmaticabridge.Bridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
    @Shadow @Final private boolean showPauseMenu;

    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void bridgeAddQueue(CallbackInfo callback) {
        if (showPauseMenu) {
            addRenderableWidget(Button.builder(Component.translatable("syncmatica_bridge.queue"),
                    button -> Bridge.openQueue(minecraft)).bounds(6, 6, 112, 20).build());
        }
    }
}

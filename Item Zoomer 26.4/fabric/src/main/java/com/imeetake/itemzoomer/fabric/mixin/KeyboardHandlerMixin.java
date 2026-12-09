package com.imeetake.itemzoomer.fabric.mixin;

import com.imeetake.itemzoomer.fabric.client.ItemZoomerFabricClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"))
    private void itemzoomer$onKeyRelease(long window, int action, KeyEvent keyEvent, CallbackInfo ci) {
        if (action == 0 && window != 0L && window == this.minecraft.getWindow().handle()) {
            ItemZoomerFabricClient.onKeyRelease(keyEvent);
        }
    }

    @Inject(
            method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/InputConstants;getKey(Lnet/minecraft/client/input/KeyEvent;)Lcom/mojang/blaze3d/platform/InputConstants$Key;",
                    ordinal = 2
            )
    )
    private void itemzoomer$onUnhandledKeyPress(long window, int action, KeyEvent keyEvent, CallbackInfo ci) {
        if (action == 1 || action == -1) {
            ItemZoomerFabricClient.onUnhandledScreenKeyPress(this.minecraft.gui.screen(), keyEvent);
        }
    }
}

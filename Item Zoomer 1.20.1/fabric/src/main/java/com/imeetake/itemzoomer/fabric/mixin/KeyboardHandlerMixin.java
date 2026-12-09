package com.imeetake.itemzoomer.fabric.mixin;

import com.imeetake.itemzoomer.fabric.client.ItemZoomerFabricClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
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

    @Inject(method = "keyPress(JIIII)V", at = @At("HEAD"))
    private void itemzoomer$onKeyRelease(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (action == GLFW.GLFW_RELEASE && window == this.minecraft.getWindow().getWindow()) {
            ItemZoomerFabricClient.onKeyRelease(key, scancode);
        }
    }

    @Inject(method = "method_1454(ILnet/minecraft/client/gui/screens/Screen;[ZIII)V", at = @At("TAIL"))
    private static void itemzoomer$onUnhandledScreenKeyPress(int action, Screen screen, boolean[] handled, int key, int scancode, int modifiers, CallbackInfo ci) {
        if ((action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT) && !handled[0]) {
            if (ItemZoomerFabricClient.onUnhandledKeyPress(screen, key, scancode, modifiers)) {
                handled[0] = true;
            }
        }
    }
}

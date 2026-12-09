package com.imeetake.itemzoomer.fabric.mixin;

import com.imeetake.itemzoomer.fabric.client.ItemZoomerFabricClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = KeyboardHandler.class, priority = 1500)
public class KeyboardHandlerMixin {

    @WrapOperation(
            method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"
            )
    )
    private boolean itemzoomer$onScreenKeyPressed(Screen screen, KeyEvent keyEvent, Operation<Boolean> original) {
        boolean handled = original.call(screen, keyEvent);
        if (!handled) {
            ItemZoomerFabricClient.onUnhandledScreenKeyPress(screen, keyEvent);
        }
        return handled;
    }

    @WrapOperation(
            method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;keyReleased(Lnet/minecraft/client/input/KeyEvent;)Z"
            )
    )
    private boolean itemzoomer$onScreenKeyReleased(Screen screen, KeyEvent keyEvent, Operation<Boolean> original) {
        ItemZoomerFabricClient.onScreenKeyRelease(keyEvent);
        return original.call(screen, keyEvent);
    }
}

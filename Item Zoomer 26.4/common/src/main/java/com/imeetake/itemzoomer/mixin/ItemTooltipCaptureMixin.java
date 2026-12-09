package com.imeetake.itemzoomer.mixin;

import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

@Mixin(GuiGraphicsExtractor.class)
public class ItemTooltipCaptureMixin {

    @Shadow
    private Runnable deferredTooltip;

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void itemzoomer$captureTooltipStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        if (this.deferredTooltip == null) {
            TooltipStackCapture.record(stack);
        }
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V", at = @At("HEAD"))
    private void itemzoomer$capturePositionedTooltipStack(Font font, ItemStack stack, ClientTooltipPositioner positioner, int x, int y, CallbackInfo ci) {
        if (this.deferredTooltip == null) {
            TooltipStackCapture.record(stack);
        }
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V", at = @At("HEAD"))
    private void itemzoomer$confirmTooltipLines(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y, Identifier background, CallbackInfo ci) {
        if (this.deferredTooltip == null) {
            TooltipStackCapture.confirmTooltip(lines);
        }
    }

    @Inject(method = "setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V", at = @At("HEAD"))
    private void itemzoomer$confirmComponentTooltipLines(Font font, List<Component> lines, int x, int y, Identifier background, CallbackInfo ci) {
        if (this.deferredTooltip == null) {
            TooltipStackCapture.confirmTooltip(lines);
        }
    }
}

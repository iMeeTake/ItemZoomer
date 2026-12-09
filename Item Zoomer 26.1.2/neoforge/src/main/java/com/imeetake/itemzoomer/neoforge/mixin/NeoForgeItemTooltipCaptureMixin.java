package com.imeetake.itemzoomer.neoforge.mixin;

import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public class NeoForgeItemTooltipCaptureMixin {

    @Shadow
    private ItemStack tooltipStack;

    @Shadow
    private Runnable deferredTooltip;

    @Inject(
            method = "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Z)V",
            at = @At("HEAD")
    )
    private void itemzoomer$captureNeoForgeDeferredTooltipStack(
            Font font,
            List<ClientTooltipComponent> components,
            int x,
            int y,
            ClientTooltipPositioner positioner,
            Identifier background,
            boolean replaceExisting,
            CallbackInfo ci
    ) {
        if (components != null && !components.isEmpty()
                && (this.deferredTooltip == null || replaceExisting)
                && this.tooltipStack != null && !this.tooltipStack.isEmpty()) {
            TooltipStackCapture.record(this.tooltipStack);
        }
    }

    @Inject(
            method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD")
    )
    private void itemzoomer$captureNeoForgeImmediateTooltipStack(
            Font font,
            List<ClientTooltipComponent> components,
            int x,
            int y,
            ClientTooltipPositioner positioner,
            Identifier background,
            ItemStack stack,
            CallbackInfo ci
    ) {
        if (components != null && !components.isEmpty() && stack != null && !stack.isEmpty()) {
            TooltipStackCapture.record(stack);
        }
    }
}

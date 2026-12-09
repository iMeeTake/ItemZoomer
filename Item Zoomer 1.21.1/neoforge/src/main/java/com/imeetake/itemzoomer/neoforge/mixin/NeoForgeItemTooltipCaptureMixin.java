package com.imeetake.itemzoomer.neoforge.mixin;

import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphics.class)
public class NeoForgeItemTooltipCaptureMixin {

    @Shadow(remap = false)
    private ItemStack tooltipStack;

    @Inject(
            method = "renderTooltipInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;)V",
            at = @At("HEAD")
    )
    private void itemzoomer$captureNeoForgeTooltipStack(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, CallbackInfo ci) {
        if (components != null && !components.isEmpty() && this.tooltipStack != null && !this.tooltipStack.isEmpty()) {
            TooltipStackCapture.record(this.tooltipStack);
        }
    }
}

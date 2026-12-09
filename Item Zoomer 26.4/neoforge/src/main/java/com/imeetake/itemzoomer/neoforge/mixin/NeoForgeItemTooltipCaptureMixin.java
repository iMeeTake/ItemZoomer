package com.imeetake.itemzoomer.neoforge.mixin;

import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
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
public class NeoForgeItemTooltipCaptureMixin {

    @Shadow
    private ItemStack tooltipStack;

    @Shadow
    private Runnable deferredTooltip;

    @Inject(
            method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/resources/Identifier;I)V",
            at = @At("HEAD")
    )
    private void itemzoomer$confirmNeoForgeTooltipLines(Font font, List<Component> lines, Optional<TooltipComponent> image, ItemStack stack, int x, int y, Identifier background, int linesBeforeExtraSpace, CallbackInfo ci) {
        if (this.deferredTooltip == null && (stack == null || stack.isEmpty())) {
            TooltipStackCapture.confirmTooltip(lines);
        }
    }

    @Inject(
            method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("RETURN")
    )
    private void itemzoomer$clearLeakedTooltipStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        this.tooltipStack = ItemStack.EMPTY;
    }

    @Inject(
            method = "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZI)V",
            at = @At("HEAD")
    )
    private void itemzoomer$captureNeoForgeTooltipStack(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, Identifier background, boolean force, int linesBeforeExtraSpace, CallbackInfo ci) {
        if (components != null && !components.isEmpty() && (this.deferredTooltip == null || force)) {
            if (this.tooltipStack != null && !this.tooltipStack.isEmpty()) {
                TooltipStackCapture.record(this.tooltipStack);
            } else if (force) {
                TooltipStackCapture.clearCurrentFrame();
            }
        }
    }

    @Inject(
            method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ILnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD")
    )
    private void itemzoomer$captureDirectTooltipStack(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, Identifier background, int linesBeforeExtraSpace, ItemStack stack, CallbackInfo ci) {
        if (components != null && !components.isEmpty()) {
            TooltipStackCapture.record(stack);
        }
    }
}

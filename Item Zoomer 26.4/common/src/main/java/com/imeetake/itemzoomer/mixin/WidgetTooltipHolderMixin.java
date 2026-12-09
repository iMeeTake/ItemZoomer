package com.imeetake.itemzoomer.mixin;

import com.imeetake.itemzoomer.accessor.ItemTooltipAccessor;
import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WidgetTooltipHolder.class)
public abstract class WidgetTooltipHolderMixin {

    @Shadow
    @Nullable
    private Tooltip tooltip;

    @Inject(
            method = "refreshTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/Tooltip;linesBeforeExtraSpace(Lnet/minecraft/client/Minecraft;)I"
            )
    )
    private void itemzoomer$captureWidgetItemTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, boolean focused, ScreenRectangle rectangle, CallbackInfo ci) {
        ItemStack stack = this.tooltip instanceof ItemTooltipAccessor accessor ? accessor.itemzoomer$getItemStack() : null;
        if (stack != null && !stack.isEmpty()) {
            if (focused || ((GuiGraphicsAccessor) graphics).itemzoomer$getDeferredTooltip() == null) {
                TooltipStackCapture.record(stack);
            }
        } else if (focused) {
            TooltipStackCapture.clearCurrentFrame();
        }
    }
}

package com.imeetake.itemzoomer.mixin;

import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

@Mixin(GuiGraphics.class)
public class ItemTooltipCaptureMixin {

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void itemzoomer$captureTooltipStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        TooltipStackCapture.record(stack);
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"))
    private void itemzoomer$confirmTooltipLines(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y, CallbackInfo ci) {
        TooltipStackCapture.confirmTooltip(lines);
    }

    @Inject(method = "renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V", at = @At("HEAD"))
    private void itemzoomer$confirmComponentTooltipLines(Font font, List<Component> lines, int x, int y, CallbackInfo ci) {
        TooltipStackCapture.confirmTooltip(lines);
    }
}

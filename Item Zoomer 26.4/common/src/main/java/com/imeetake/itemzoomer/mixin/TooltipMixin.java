package com.imeetake.itemzoomer.mixin;

import com.imeetake.itemzoomer.accessor.ItemTooltipAccessor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Tooltip.class)
public abstract class TooltipMixin implements ItemTooltipAccessor {

    @Unique
    @Nullable
    private ItemStack itemzoomer$itemStack;

    @Override
    @Nullable
    public ItemStack itemzoomer$getItemStack() {
        return this.itemzoomer$itemStack;
    }

    @Override
    public void itemzoomer$setItemStack(@Nullable ItemStack stack) {
        this.itemzoomer$itemStack = stack;
    }

    @Inject(
            method = "createForItem(Ljava/util/List;Lnet/minecraft/network/chat/Component;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/client/gui/components/Tooltip;",
            at = @At("RETURN")
    )
    private static void itemzoomer$attachItemStack(List<Component> lines, @Nullable Component narration, ItemStack stack, CallbackInfoReturnable<Tooltip> cir) {
        Tooltip tooltip = cir.getReturnValue();
        if (tooltip != null && stack != null && !stack.isEmpty()) {
            ((ItemTooltipAccessor) tooltip).itemzoomer$setItemStack(stack.copy());
        }
    }
}

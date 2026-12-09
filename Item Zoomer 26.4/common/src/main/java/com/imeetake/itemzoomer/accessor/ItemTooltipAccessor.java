package com.imeetake.itemzoomer.accessor;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public interface ItemTooltipAccessor {
    @Nullable
    ItemStack itemzoomer$getItemStack();

    void itemzoomer$setItemStack(@Nullable ItemStack stack);
}

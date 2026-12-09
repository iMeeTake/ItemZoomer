package com.imeetake.itemzoomer.accessor;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.jetbrains.annotations.Nullable;

public interface RecipeBookScreenAccessor {

    boolean itemzoomer$isRecipeBookVisible();

    @Nullable
    RecipeBookComponent<?> itemzoomer$getRecipeBookComponent();
}

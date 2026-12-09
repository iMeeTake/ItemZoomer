package com.imeetake.itemzoomer;

import com.imeetake.itemzoomer.accessor.RecipeBookScreenAccessor;
import com.imeetake.itemzoomer.compat.HoveredStackProviderRegistry;
import com.imeetake.itemzoomer.config.ItemZoomerConfig;
import com.imeetake.itemzoomer.mixin.CreativeModeInventoryScreenAccessor;
import com.imeetake.itemzoomer.mixin.RecipeBookComponentAccessor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class ItemZoomer {
    public static final String MOD_ID = "itemzoomer";

    public static boolean isEnabled() {
        return ItemZoomerConfig.get().enabled;
    }

    public static void toggle() {
        ItemZoomerConfig.get().toggleEnabled();
    }

    public static boolean matchesToggleModifier(boolean controlDown, boolean altDown, boolean shiftDown) {
        ItemZoomerConfig.ToggleKeyModifier modifier = ItemZoomerConfig.get().toggleKeyModifier;
        return (modifier != null ? modifier : ItemZoomerConfig.ToggleKeyModifier.CTRL)
                .matches(controlDown, altDown, shiftDown);
    }

    public static boolean isTypingInTextField(Screen screen) {
        if (screen == null) {
            return false;
        }

        Set<GuiEventListener> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        GuiEventListener focused = screen.getFocused();
        while (focused != null && visited.add(focused)) {
            if (focused instanceof EditBox editBox && editBox.canConsumeInput()) {
                return true;
            }
            if (focused instanceof ContainerEventHandler container) {
                focused = container.getFocused();
            } else {
                break;
            }
        }

        visited.clear();
        if (hasActiveEditBox(screen, visited)) {
            return true;
        }

        if (screen instanceof CreativeModeInventoryScreenAccessor creativeAccessor) {
            EditBox searchBox = creativeAccessor.itemzoomer$getSearchBox();
            if (searchBox != null && searchBox.canConsumeInput()) {
                return true;
            }
        }

        if (screen instanceof RecipeBookScreenAccessor recipeBookScreenAccessor
                && recipeBookScreenAccessor.itemzoomer$isRecipeBookVisible()) {
            RecipeBookComponent<?> recipeBook = recipeBookScreenAccessor.itemzoomer$getRecipeBookComponent();
            if (recipeBook instanceof RecipeBookComponentAccessor recipeBookAccessor) {
                EditBox searchBox = recipeBookAccessor.itemzoomer$getSearchBox();
                if (searchBox != null && searchBox.canConsumeInput()) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasActiveEditBox(ContainerEventHandler container, Set<GuiEventListener> visited) {
        if (!visited.add(container)) {
            return false;
        }
        List<? extends GuiEventListener> children = container.children();
        if (children == null) {
            return false;
        }
        for (GuiEventListener child : children) {
            if (child == null) {
                continue;
            }
            if (child instanceof EditBox editBox && editBox.canConsumeInput()) {
                return true;
            }
            if (child instanceof ContainerEventHandler nested && hasActiveEditBox(nested, visited)) {
                return true;
            }
        }
        return false;
    }

    public static void init() {
        ItemZoomerConfig.init();
        HoveredStackProviderRegistry.init();
    }
}

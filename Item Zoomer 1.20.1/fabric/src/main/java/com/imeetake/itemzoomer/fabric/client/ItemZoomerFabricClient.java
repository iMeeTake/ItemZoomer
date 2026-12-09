package com.imeetake.itemzoomer.fabric.client;

import com.imeetake.itemzoomer.ItemZoomer;
import com.imeetake.itemzoomer.config.EnumCycleProvider;
import com.imeetake.itemzoomer.config.SliderValueTextTransformer;
import com.imeetake.itemzoomer.config.ItemZoomerConfig;
import com.imeetake.itemzoomer.render.ZoomedItemRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.gui.registry.GuiRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.lwjgl.glfw.GLFW;

public class ItemZoomerFabricClient implements ClientModInitializer {

    private static KeyMapping toggleKey;
    private static boolean toggleKeyDown;

    @Override
    public void onInitializeClient() {
        registerConfigGui();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.itemzoomer.toggle_zoom",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,
                "key.itemzoomer.category"
        ));

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            toggleKeyDown = false;
            ZoomedItemRenderer.cleanup();
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenEvents.beforeRender(screen).register((screen1, graphics, mouseX, mouseY, delta) -> {
                ZoomedItemRenderer.beginFrame();
            });

            ScreenEvents.afterRender(screen).register((screen1, graphics, mouseX, mouseY, delta) -> {
                ZoomedItemRenderer.render(graphics, screen, mouseX, mouseY);
            });

            ScreenEvents.remove(screen).register(screen1 -> {
                toggleKeyDown = false;
                ZoomedItemRenderer.onScreenClose();
            });
        });
    }

    public static boolean onUnhandledKeyPress(Screen screen, int key, int scancode, int modifiers) {
        if (toggleKey != null
                && screen instanceof AbstractContainerScreen<?> containerScreen
                && toggleKey.matches(key, scancode)
                && matchesToggleModifier(modifiers)) {
            if (!toggleKeyDown && shouldHandleToggle(containerScreen)) {
                toggleKeyDown = true;
                ItemZoomer.toggle();
                return true;
            }
        }
        return false;
    }

    public static void onKeyRelease(int key, int scancode) {
        if (toggleKey != null && toggleKey.matches(key, scancode)) {
            toggleKeyDown = false;
        }
    }

    private static boolean shouldHandleToggle(AbstractContainerScreen<?> screen) {
        return !ItemZoomer.isTypingInTextField(screen);
    }

    private static boolean matchesToggleModifier(int modifiers) {
        boolean controlDown = Screen.hasControlDown() || (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean altDown = Screen.hasAltDown() || (modifiers & GLFW.GLFW_MOD_ALT) != 0;
        boolean shiftDown = Screen.hasShiftDown() || (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        return ItemZoomer.matchesToggleModifier(controlDown, altDown, shiftDown);
    }

    private static void registerConfigGui() {
        GuiRegistry registry = AutoConfig.getGuiRegistry(ItemZoomerConfig.class);
        registry.registerPredicateProvider(new EnumCycleProvider(), field -> field.getType().isEnum());
        registry.registerAnnotationTransformer(new SliderValueTextTransformer(), ConfigEntry.BoundedDiscrete.class);
    }
}

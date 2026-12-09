package com.imeetake.itemzoomer.fabric.client;

import com.imeetake.itemzoomer.ItemZoomer;
import com.imeetake.itemzoomer.config.EnumCycleProvider;
import com.imeetake.itemzoomer.config.ItemZoomerConfig;
import com.imeetake.itemzoomer.config.SliderValueTextTransformer;
import com.imeetake.itemzoomer.render.ZoomedItemPIPRenderer;
import com.imeetake.itemzoomer.render.ZoomedItemRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.gui.registry.GuiRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;

public class ItemZoomerFabricClient implements ClientModInitializer {

    private static final KeyMapping.Category ITEMZOOMER_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("itemzoomer", "category")
    );

    private static KeyMapping toggleKey;
    private static boolean toggleKeyDown;

    @Override
    public void onInitializeClient() {
        registerConfigGui();

        PictureInPictureRendererRegistry.register(context -> new ZoomedItemPIPRenderer());

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemzoomer.toggle_zoom",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_Z,
                ITEMZOOMER_CATEGORY
        ));

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            toggleKeyDown = false;
            ZoomedItemRenderer.cleanup();
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenEvents.beforeExtract(screen).register((screen1, graphics, mouseX, mouseY, delta) -> {
                ZoomedItemRenderer.beginFrame();
            });

            ScreenEvents.afterExtract(screen).register((screen1, graphics, mouseX, mouseY, delta) -> {
                ZoomedItemRenderer.render(graphics, screen, mouseX, mouseY);
            });

            ScreenEvents.remove(screen).register(screen1 -> {
                toggleKeyDown = false;
                ZoomedItemRenderer.onScreenClose();
            });
        });
    }

    public static void onUnhandledScreenKeyPress(Screen screen, KeyEvent keyEvent) {
        if (toggleKey == null || !(screen instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }
        if (toggleKey.matches(keyEvent) && matchesToggleModifier(keyEvent)) {
            if (!toggleKeyDown && shouldHandleToggle(containerScreen)) {
                toggleKeyDown = true;
                ItemZoomer.toggle();
            }
        }
    }

    public static void onKeyRelease(KeyEvent keyEvent) {
        if (toggleKey != null && toggleKey.matches(keyEvent)) {
            toggleKeyDown = false;
        }
    }

    private static boolean shouldHandleToggle(AbstractContainerScreen<?> screen) {
        return !ItemZoomer.isTypingInTextField(screen);
    }

    private static boolean matchesToggleModifier(KeyEvent keyEvent) {
        boolean controlDown = keyEvent.hasControlDown() || keyEvent.hasControlDownWithQuirk();
        return ItemZoomer.matchesToggleModifier(controlDown, keyEvent.hasAltDown(), keyEvent.hasShiftDown());
    }

    private static void registerConfigGui() {
        GuiRegistry registry = AutoConfigClient.getGuiRegistry(ItemZoomerConfig.class);
        registry.registerPredicateProvider(new EnumCycleProvider(), field -> field.getType().isEnum());
        registry.registerAnnotationTransformer(new SliderValueTextTransformer(), ConfigEntry.BoundedDiscrete.class);
    }
}

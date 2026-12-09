package com.imeetake.itemzoomer.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

public class ItemZoomerMixinPlugin implements IMixinConfigPlugin {

    private static final String JEI_BOOKMARK_DESC = "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";
    private static final String REI_OVERLAY_DESC = "(Lme/shedaniel/rei/api/client/gui/compat/GuiGraphics;IIF)V";
    private static volatile boolean jeiBookmarkOverlayHookActive = false;

    public static boolean isJeiBookmarkOverlayHookActive() {
        return jeiBookmarkOverlayHookActive;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".JeiBookmarkOverlayMixin")) {
            boolean compatible = hasMethod(targetClassName, JEI_BOOKMARK_DESC, "drawScreen", "drawForeground");
            jeiBookmarkOverlayHookActive = compatible;
            return compatible;
        }
        if (mixinClassName.endsWith(".ReiScreenOverlayMixin")) {
            return hasMethod(targetClassName, REI_OVERLAY_DESC, "renderWidgets");
        }
        return true;
    }

    private static boolean hasMethod(String targetClassName, String expectedDesc, String... methodNames) {
        try {
            ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(targetClassName, false);
            if (node == null || node.methods == null) {
                return false;
            }
            for (MethodNode method : node.methods) {
                if (!expectedDesc.equals(method.desc)) {
                    continue;
                }
                for (String name : methodNames) {
                    if (name.equals(method.name)) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

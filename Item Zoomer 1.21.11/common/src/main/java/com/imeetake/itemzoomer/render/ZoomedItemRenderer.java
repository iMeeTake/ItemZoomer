package com.imeetake.itemzoomer.render;

import com.imeetake.itemzoomer.ItemZoomer;
import com.imeetake.itemzoomer.accessor.ContainerScreenAccessor;
import com.imeetake.itemzoomer.accessor.RecipeBookScreenAccessor;
import com.imeetake.itemzoomer.compat.HoveredStackProviderRegistry;
import com.imeetake.itemzoomer.compat.TooltipStackCapture;
import com.imeetake.itemzoomer.config.ItemZoomerConfig;
import com.imeetake.itemzoomer.mixin.GuiGraphicsAccessor;
import com.imeetake.itemzoomer.mixin.GuiRenderStateAccessor;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ZoomedItemRenderer {

    private static final int PADDING = 5;
    private static final int BASE_SIZE = 115;
    private static final int TEXT_GAP = 12;
    private static final float BACKING_SCREEN_SIZE_SCALE = 0.95f;
    private static final float MAX_IDLE_SCALE = 1.02f;
    private static final ModelFootprint NORMAL_MODEL_FOOTPRINT = new ModelFootprint(-0.5f, -0.5f, 0.5f, 0.5f);
    private static final AnimationState animationState = new AnimationState();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> LOGGED_RENDER_FAILURES = ConcurrentHashMap.newKeySet();
    private static boolean renderedThisFrame = false;
    private static Item currentZoomItem = null;
    private static CachedInfoLayout cachedInfoLayout = null;

    public static void beginFrame() {
        animationState.beginFrame();
        TooltipStackCapture.beginFrame();
        renderedThisFrame = false;
    }

    public static void render(GuiGraphics graphics, Screen screen, int mouseX, int mouseY) {
        if (shouldDeferToViewer()) {
            return;
        }
        doRender(graphics, screen, mouseX, mouseY);
    }

    public static void renderFromViewer(GuiGraphics graphics, Screen screen, int mouseX, int mouseY) {
        doRender(graphics, screen, mouseX, mouseY);
    }

    private static boolean shouldDeferToViewer() {
        if (ItemZoomerConfig.get().favoritesOverlap != ItemZoomerConfig.FavoritesOverlap.ABOVE) {
            return false;
        }
        return HoveredStackProviderRegistry.shouldDeferAbove();
    }

    private static boolean overlapsExclusion(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return false;
        }
        for (Rect2i b : HoveredStackProviderRegistry.getExclusionBounds()) {
            if (b == null || b.getWidth() <= 0 || b.getHeight() <= 0) continue;
            if (x < b.getX() + b.getWidth() && x + width > b.getX()
                    && y < b.getY() + b.getHeight() && y + height > b.getY()) {
                return true;
            }
        }
        return false;
    }

    private static void doRender(GuiGraphics graphics, Screen screen, int mouseX, int mouseY) {
        try {
            doRender0(graphics, screen, mouseX, mouseY);
        } catch (Throwable t) {
            logCurrentRenderFailure(t);
        }
    }

    private static void doRender0(GuiGraphics graphics, Screen screen, int mouseX, int mouseY) {
        if (!ItemZoomer.isEnabled()) {
            animationState.reset();
            clearInfoLayoutCache();
            return;
        }

        if (renderedThisFrame) {
            return;
        }
        renderedThisFrame = true;
        currentZoomItem = null;

        ItemZoomerConfig config = ItemZoomerConfig.get();
        ContainerScreenAccessor accessor = screen instanceof ContainerScreenAccessor currentAccessor ? currentAccessor : null;
        AbstractContainerScreen<?> containerScreen = screen instanceof AbstractContainerScreen<?> currentScreen ? currentScreen : null;

        ItemStack liveStack = null;
        boolean suppressedByCarriedItem = config.hideWhileHoldingItem && isHoldingCursorItem(containerScreen);

        if (suppressedByCarriedItem) {
            animationState.dismiss();
        } else {
            if (accessor != null) {
                Slot hoveredSlot = accessor.itemzoomer$getHoveredSlot();
                if (hoveredSlot != null && hoveredSlot.hasItem()) {
                    ItemStack slotStack = hoveredSlot.getItem();
                    if (!slotStack.isEmpty()) {
                        liveStack = slotStack;
                        TooltipStackCapture.markDirectHover();
                    }
                }
            }

            if (liveStack == null || liveStack.isEmpty()) {
                ItemStack compatStack = HoveredStackProviderRegistry.getHoveredStack(mouseX, mouseY);
                if (compatStack != null && !compatStack.isEmpty()) {
                    liveStack = compatStack;
                    TooltipStackCapture.markDirectHover();
                }
            }

            if ((liveStack == null || liveStack.isEmpty()) && accessor != null
                    && !TooltipStackCapture.previousFrameHadDirectHover()) {
                ItemStack tooltipStack = TooltipStackCapture.previousFrameStack();
                if (tooltipStack != null && !tooltipStack.isEmpty()) {
                    liveStack = tooltipStack;
                }
            }

            if (liveStack != null && !liveStack.isEmpty()
                    && containerScreen != null && accessor != null
                    && isLeftSideBlocked(containerScreen, accessor)) {
                liveStack = null;
            }
        }

        Minecraft mc = Minecraft.getInstance();
        boolean hasAppearAnimation = config.appearAnimation != ItemZoomerConfig.AppearAnimation.NONE;

        TrackingItemStackRenderState itemRenderState = null;
        Object renderIdentity = null;
        if (liveStack != null && !liveStack.isEmpty()) {
            itemRenderState = new TrackingItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(itemRenderState, liveStack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
            renderIdentity = itemRenderState.getModelIdentity();
        }

        animationState.update(liveStack, renderIdentity, hasAppearAnimation, config.appearDelayMs, config.infoDelaySeconds);

        ItemStack stack = animationState.getRenderStack();
        if (stack == null || stack.isEmpty()) {
            clearInfoLayoutCache();
            return;
        }
        currentZoomItem = stack.getItem();

        if (itemRenderState == null) {
            itemRenderState = new TrackingItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(itemRenderState, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
        }

        Rect2i windowBounds = null;
        boolean fromBackingScreen = false;
        if (accessor == null) {
            windowBounds = HoveredStackProviderRegistry.getWindowBounds();
            if (windowBounds == null) {
                AbstractContainerScreen<?> backingScreen = HoveredStackProviderRegistry.getBackingScreen();
                if (backingScreen instanceof ContainerScreenAccessor backingAccessor) {
                    accessor = backingAccessor;
                    fromBackingScreen = true;
                }
            }
        }

        if (accessor != null) {
            float sizeScale = fromBackingScreen ? BACKING_SCREEN_SIZE_SCALE : 1.0f;
            renderZoomedItem(graphics, accessor, stack, config, itemRenderState, sizeScale);
        } else if (windowBounds != null) {
            renderZoomedItem(graphics, windowBounds.getX(), windowBounds.getY(), windowBounds.getHeight(), stack, config, itemRenderState, 1.0f);
        } else {
            int fallbackLeft = Math.min(screen.width / 2, 2 * PADDING + BASE_SIZE);
            renderZoomedItem(graphics, fallbackLeft, 0, screen.height, stack, config, itemRenderState, 1.0f);
        }
    }

    private static void renderZoomedItem(GuiGraphics graphics, ContainerScreenAccessor accessor, ItemStack stack, ItemZoomerConfig config, ItemStackRenderState itemRenderState, float sizeScale) {
        renderZoomedItem(graphics, accessor.itemzoomer$getLeftPos(), accessor.itemzoomer$getTopPos(), accessor.itemzoomer$getImageHeight(), stack, config, itemRenderState, sizeScale);
    }

    private static void renderZoomedItem(GuiGraphics graphics, int guiLeft, int guiTop, int guiHeight, ItemStack stack, ItemZoomerConfig config, ItemStackRenderState itemRenderState, float sizeScale) {
        Minecraft mc = Minecraft.getInstance();

        float progress = animationState.getAppearProgress();
        if (progress <= 0) return;

        int availableWidth = Math.max(0, guiLeft - PADDING * 2);
        ModelFootprint modelFootprint = getModelFootprint(itemRenderState);
        ModelFootprint layoutFootprint = modelFootprint.expandedForRotation(config.idleAnimation == ItemZoomerConfig.IdleAnimation.SWING ? 2.0f : 0.0f);
        float horizontalFootprint = layoutFootprint.horizontalFootprint();
        float verticalFootprint = layoutFootprint.verticalFootprint();
        float maxItemSize = availableWidth / horizontalFootprint;
        float minItemSize = 32.0f / horizontalFootprint;
        if (maxItemSize < minItemSize || maxItemSize < 1.0f) return;

        float sizeMultiplier = clamp(config.itemSizePercent, 50, 150) / 100.0f;
        float desiredItemSize = Math.min(BASE_SIZE, maxItemSize) * sizeMultiplier * sizeScale;
        int itemSize = Math.max(1, Math.round(Math.max(minItemSize, Math.min(desiredItemSize, maxItemSize))));

        float centerX = guiLeft / 2.0f;
        float centerY = guiTop + (guiHeight / 2.0f);

        float visualWidth = itemSize * horizontalFootprint;
        float visualHeight = itemSize * verticalFootprint;
        int infoWidth = (int) Math.ceil(visualWidth);
        int maxWidth = Math.max(1, Math.min(Math.max(infoWidth, 100), Math.max(32, availableWidth)));
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        InfoLayout infoLayout;
        if (config.showItemInfo) {
            infoLayout = getOrBuildInfoLayout(mc, stack, maxWidth, visualHeight, centerY, screenHeight, config);
        } else {
            clearInfoLayoutCache();
            infoLayout = null;
        }

        if (infoLayout != null && infoLayout.groupCentered()) {
            float groupHeight = visualHeight + TEXT_GAP + infoLayout.height();
            float groupTop = centerY - groupHeight / 2.0f;
            float maxGroupTop = Math.max(PADDING, screenHeight - PADDING - groupHeight);
            groupTop = Math.max(PADDING, Math.min(groupTop, maxGroupTop));
            centerY = groupTop + visualHeight / 2.0f;
        }

        float itemX = centerX - (visualWidth / 2.0f);
        float itemY = centerY - (visualHeight / 2.0f);
        float textX = itemX;
        float textY = itemY + visualHeight + TEXT_GAP;

        float eased = easeOutCubic(progress);
        float alpha = 1.0f;
        float offsetX = 0, offsetY = 0;
        float scale = 1.0f;
        ScreenRectangle scissor = null;

        switch (config.appearAnimation) {
            case FADE -> alpha = eased;
            case SCALE -> scale = eased;
            case SLIDE_LEFT -> offsetX = (1 - eased) * -visualWidth;
            case SLIDE_RIGHT -> {
                float distanceToGui = guiLeft - itemX + PADDING;
                offsetX = (1 - eased) * distanceToGui;
                scissor = new ScreenRectangle(0, 0, guiLeft, screenHeight);
            }
            case SLIDE_TOP -> offsetY = (1 - eased) * -visualHeight;
            case SLIDE_BOTTOM -> offsetY = (1 - eased) * visualHeight;
            default -> {
            }
        }

        float idleTime = animationState.getIdleAnimationTime();
        float idleAngle = 0;
        float idleScale = 1.0f;

        switch (config.idleAnimation) {
            case SWING -> idleAngle = (float) Math.sin(idleTime * 0.8) * 2.0f;
            case PULSE -> idleScale = 1.0f + (float) Math.sin(idleTime * 1.2) * 0.015f;
            default -> {
            }
        }

        float finalScale = scale * idleScale;
        float textureScale = MAX_IDLE_SCALE;
        float modelScale = itemSize * textureScale;
        float contentScale = finalScale / textureScale;
        float slotCenterX = centerX + offsetX;
        float slotCenterY = centerY + offsetY;
        ModelFootprint renderFootprint = modelFootprint.rotated(idleAngle);
        float finalTextX = textX + offsetX;
        float finalTextY = textY + offsetY;

        boolean showInfo = config.showItemInfo && animationState.shouldShowInfo();
        float textAlpha = showInfo ? easeOutCubic(animationState.getTextProgress()) : 0;

        if (config.favoritesOverlap == ItemZoomerConfig.FavoritesOverlap.HIDE) {
            boolean itemOverlaps = overlapsExclusion((int) (itemX + offsetX), (int) (itemY + offsetY),
                    (int) Math.ceil(visualWidth), (int) Math.ceil(visualHeight));
            boolean textOverlaps = showInfo && infoLayout != null
                    && overlapsExclusion((int) (centerX - infoLayout.maxWidth() / 2.0f + offsetX), (int) finalTextY,
                            infoLayout.maxWidth(), infoLayout.height());
            if (itemOverlaps || textOverlaps) {
                return;
            }
        }

        GuiRenderState guiRenderState = ((GuiGraphicsAccessor) graphics).itemzoomer$getGuiRenderState();

        float x0 = slotCenterX + renderFootprint.minX() * modelScale;
        float y0 = slotCenterY - renderFootprint.maxY() * modelScale;
        float x1 = slotCenterX + renderFootprint.maxX() * modelScale;
        float y1 = slotCenterY - renderFootprint.minY() * modelScale;

        ZoomedItemRenderState state = new ZoomedItemRenderState(
                itemRenderState,
                x0, y0, x1, y1,
                modelScale,
                -renderFootprint.centerX(),
                -renderFootprint.centerY(),
                contentScale,
                idleAngle,
                alpha,
                scissor
        );

        ((GuiRenderStateAccessor) guiRenderState).itemzoomer$submitPictureInPicture(state);

        if (scissor != null) {
            graphics.enableScissor(0, 0, guiLeft, screenHeight);
        }
        try {
            renderItemCount(graphics, mc, stack, itemX + offsetX, itemY + offsetY, visualWidth, visualHeight, alpha);

            if (showInfo && textAlpha > 0 && infoLayout != null) {
                renderItemInfo(graphics, mc, infoLayout, finalTextX, finalTextY, infoWidth, textAlpha * alpha);
            }
        } finally {
            if (scissor != null) {
                graphics.disableScissor();
            }
        }
    }

    private static boolean isHoldingCursorItem(AbstractContainerScreen<?> screen) {
        if (screen == null || screen.getMenu() == null) {
            return false;
        }
        return !screen.getMenu().getCarried().isEmpty();
    }

    private static boolean isLeftSideBlocked(AbstractContainerScreen<?> screen, ContainerScreenAccessor accessor) {
        if (screen instanceof RecipeBookScreenAccessor recipeAccessor) {
            if (recipeAccessor.itemzoomer$isRecipeBookVisible()) {
                return true;
            }
        }

        int guiLeft = accessor.itemzoomer$getLeftPos();
        int minSpace = 50;
        return guiLeft < minSpace;
    }

    private static ModelFootprint getModelFootprint(ItemStackRenderState itemRenderState) {
        if (!itemRenderState.isOversizedInGui()) {
            return NORMAL_MODEL_FOOTPRINT;
        }

        AABB bounds = itemRenderState.getModelBoundingBox();
        if (bounds == null) {
            return NORMAL_MODEL_FOOTPRINT;
        }

        float minX = (float) bounds.minX;
        float minY = (float) bounds.minY;
        float maxX = (float) bounds.maxX;
        float maxY = (float) bounds.maxY;

        if (!Float.isFinite(minX) || !Float.isFinite(minY) || !Float.isFinite(maxX) || !Float.isFinite(maxY)) {
            return NORMAL_MODEL_FOOTPRINT;
        }

        if (maxX <= minX || maxY <= minY) {
            return NORMAL_MODEL_FOOTPRINT;
        }

        if (maxX - minX <= 1.0f && maxY - minY <= 1.0f) {
            return NORMAL_MODEL_FOOTPRINT;
        }

        return new ModelFootprint(minX, minY, maxX, maxY);
    }

    private static void renderItemCount(GuiGraphics graphics, Minecraft mc, ItemStack stack, float x, float y, float width, float height, float alpha) {
        int count = stack.getCount();
        if (count <= 1 || alpha <= 0) return;

        String text = "x" + count;
        Font font = mc.font;

        float textX = x + width - font.width(text);
        float textY = y + height - font.lineHeight;
        int textAlpha = Math.min(255, Math.max(0, (int) (alpha * 255)));
        int color = ARGB.color(textAlpha, 255, 255, 255);

        graphics.drawString(font, text, (int) textX, (int) textY, color, true);
    }

    private static InfoLayout getOrBuildInfoLayout(Minecraft mc, ItemStack stack, int maxWidth, float itemVisualHeight,
                                                   float anchorCenterY, int screenHeight, ItemZoomerConfig config) {
        int modifierMask = getTooltipModifierMask(mc);
        CachedInfoLayout cached = cachedInfoLayout;
        if (cached != null && cached.matches(stack, maxWidth, itemVisualHeight, anchorCenterY, screenHeight,
                config.fitItemInfoToScreen, config.minItemInfoScalePercent, modifierMask, mc.player, mc.level, mc.font)) {
            return cached.layout();
        }

        InfoLayout layout = buildInfoLayout(mc, stack, maxWidth, itemVisualHeight, anchorCenterY, screenHeight, config);
        cachedInfoLayout = new CachedInfoLayout(
                stack.copy(),
                stack.getCount(),
                maxWidth,
                itemVisualHeight,
                anchorCenterY,
                screenHeight,
                config.fitItemInfoToScreen,
                config.minItemInfoScalePercent,
                modifierMask,
                mc.player,
                mc.level,
                mc.font,
                layout
        );
        return layout;
    }

    private static int getTooltipModifierMask(Minecraft mc) {
        return (mc.hasShiftDown() ? 1 : 0)
                | (mc.hasControlDown() ? 2 : 0)
                | (mc.hasAltDown() ? 4 : 0);
    }

    private static void clearInfoLayoutCache() {
        cachedInfoLayout = null;
    }

    private static boolean[] buildEssentialMask(ItemStack stack, List<Component> tooltip) {
        boolean[] mask = new boolean[tooltip.size()];
        if (tooltip.isEmpty()) {
            return mask;
        }
        mask[0] = true;

        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (enchantments.isEmpty()) {
            return mask;
        }

        Set<String> enchantmentNames = new HashSet<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            enchantmentNames.add(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
        }

        for (int i = 1; i < tooltip.size(); i++) {
            Component line = tooltip.get(i);
            if (line != null && enchantmentNames.contains(line.getString())) {
                mask[i] = true;
            }
        }

        return mask;
    }

    private static InfoLayout buildInfoLayout(Minecraft mc, ItemStack stack, int maxWidth, float itemVisualHeight,
                                              float anchorCenterY, int screenHeight, ItemZoomerConfig config) {
        Font font = mc.font;
        Item.TooltipContext tooltipContext = Item.TooltipContext.of(mc.level);
        List<Component> tooltip = stack.getTooltipLines(tooltipContext, mc.player, TooltipFlag.Default.NORMAL);
        if (tooltip.isEmpty()) {
            return null;
        }

        boolean[] essentialMask = buildEssentialMask(stack, tooltip);

        int anchorTextY = (int) (anchorCenterY + itemVisualHeight / 2.0f + TEXT_GAP);
        int anchorAvailableHeight = Math.max(0, screenHeight - PADDING * 2 - anchorTextY);

        int fullHeight = calculateTextHeight(font, tooltip, maxWidth, essentialMask, false, 1.0f);
        if (fullHeight <= anchorAvailableHeight) {
            return new InfoLayout(tooltip, essentialMask, false, 1.0f, fullHeight, maxWidth, false);
        }

        if (config.fitItemInfoToScreen) {
            int groupAvailableHeight = Math.max(0, (int) (screenHeight - PADDING * 2 - itemVisualHeight - TEXT_GAP));
            if (fullHeight <= groupAvailableHeight) {
                return new InfoLayout(tooltip, essentialMask, false, 1.0f, fullHeight, maxWidth, true);
            }

            int minPercent = clamp(config.minItemInfoScalePercent, 25, 100);
            if (minPercent < 100) {
                int bestPercent = -1;
                int bestHeight = 0;
                int count = 95 >= minPercent ? ((95 - minPercent) / 5 + 1) : 0;
                boolean extraMin = count == 0 || (95 - (count - 1) * 5) > minPercent;
                int totalCandidates = count + (extraMin ? 1 : 0);
                int lo = 0;
                int hi = totalCandidates - 1;
                while (lo <= hi) {
                    int mid = (lo + hi) >>> 1;
                    int pct = mid < count ? (95 - mid * 5) : minPercent;
                    float candidate = pct / 100.0f;
                    int height = calculateTextHeight(font, tooltip, maxWidth, essentialMask, false, candidate);
                    if (height <= groupAvailableHeight) {
                        bestPercent = pct;
                        bestHeight = height;
                        hi = mid - 1;
                    } else {
                        lo = mid + 1;
                    }
                }
                if (bestPercent > 0) {
                    return new InfoLayout(tooltip, essentialMask, false, bestPercent / 100.0f, bestHeight, maxWidth, true);
                }
            }

            int compactHeight = calculateTextHeight(font, tooltip, maxWidth, essentialMask, true, 1.0f);
            return new InfoLayout(tooltip, essentialMask, true, 1.0f, compactHeight, maxWidth, compactHeight > anchorAvailableHeight);
        }

        int compactHeight = calculateTextHeight(font, tooltip, maxWidth, essentialMask, true, 1.0f);
        return new InfoLayout(tooltip, essentialMask, true, 1.0f, compactHeight, maxWidth, false);
    }

    private static void renderItemInfo(GuiGraphics graphics, Minecraft mc, InfoLayout layout,
                                       float x, float y, int itemInfoWidth, float alpha) {
        if (alpha <= 0 || layout == null || layout.lines().isEmpty()) {
            return;
        }

        int textAlphaInt = (int) (alpha * 255);
        if (textAlphaInt <= 3) {
            return;
        }

        Font font = mc.font;
        List<Component> tooltip = layout.lines();
        boolean[] essentialMask = layout.essentialMask();
        boolean compactOnly = layout.compactOnly();
        float fitScale = layout.scale();
        int maxWidth = layout.maxWidth();

        float currentY = y;

        for (int i = 0; i < tooltip.size(); i++) {
            boolean essential = i < essentialMask.length && essentialMask[i];
            if (compactOnly && !essential) {
                continue;
            }

            Component line = tooltip.get(i);
            if (line == null) {
                continue;
            }
            String plainText = line.getString();

            if (plainText.trim().isEmpty()) {
                if (!compactOnly) {
                    currentY += 6.0f * fitScale;
                }
                continue;
            }

            int baseColor;
            float lineScale;

            if (i == 0) {
                baseColor = 0xFFFFFF;
                lineScale = 1.0f;
            } else if (essential) {
                baseColor = 0xAAAAAA;
                lineScale = 1.0f;
            } else {
                baseColor = 0x888888;
                lineScale = 0.75f;
            }

            float drawScale = lineScale * fitScale;
            int color = ARGB.color(textAlphaInt, ARGB.red(baseColor), ARGB.green(baseColor), ARGB.blue(baseColor));
            int scaledMaxWidth = Math.max(1, (int) (maxWidth / drawScale));

            List<FormattedCharSequence> wrappedLines = font.split(line, scaledMaxWidth);

            for (FormattedCharSequence wrappedLine : wrappedLines) {
                int lineWidth = font.width(wrappedLine);
                float drawX = x + (itemInfoWidth - lineWidth * drawScale) / 2;

                if (drawScale != 1.0f) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(drawX, currentY);
                    graphics.pose().scale(drawScale, drawScale);
                    graphics.drawString(font, wrappedLine, 0, 0, color, false);
                    graphics.pose().popMatrix();
                    currentY += 10.0f * drawScale;
                } else {
                    graphics.drawString(font, wrappedLine, (int) drawX, (int) currentY, color, false);
                    currentY += 10.0f;
                }
            }
        }
    }

    private static int calculateTextHeight(Font font, List<Component> tooltip, int maxWidth, boolean[] essentialMask,
                                           boolean compactOnly, float globalScale) {
        float height = 0.0f;

        for (int i = 0; i < tooltip.size(); i++) {
            boolean essential = i < essentialMask.length && essentialMask[i];
            if (compactOnly && !essential) {
                continue;
            }

            Component line = tooltip.get(i);
            if (line == null) {
                continue;
            }
            String plainText = line.getString();

            if (plainText.trim().isEmpty()) {
                if (!compactOnly) {
                    height += 6.0f * globalScale;
                }
                continue;
            }

            float lineScale = essential ? 1.0f : 0.75f;
            float drawScale = lineScale * globalScale;
            int scaledMaxWidth = Math.max(1, (int) (maxWidth / drawScale));

            List<FormattedCharSequence> wrappedLines = font.split(line, scaledMaxWidth);
            height += 10.0f * drawScale * wrappedLines.size();
        }

        return (int) Math.ceil(height);
    }

    private record InfoLayout(List<Component> lines, boolean[] essentialMask, boolean compactOnly, float scale,
                              int height, int maxWidth, boolean groupCentered) {
    }

    private record CachedInfoLayout(ItemStack stack, int count, int maxWidth, float itemVisualHeight,
                                    float anchorCenterY, int screenHeight, boolean fitItemInfoToScreen,
                                    int minItemInfoScalePercent, int modifierMask, Object player, Object level,
                                    Font font, InfoLayout layout) {
        private boolean matches(ItemStack otherStack, int maxWidth, float itemVisualHeight, float anchorCenterY,
                                int screenHeight, boolean fitItemInfoToScreen, int minItemInfoScalePercent,
                                int modifierMask, Object player, Object level, Font font) {
            return this.count == otherStack.getCount()
                    && this.maxWidth == maxWidth
                    && Float.compare(this.itemVisualHeight, itemVisualHeight) == 0
                    && Float.compare(this.anchorCenterY, anchorCenterY) == 0
                    && this.screenHeight == screenHeight
                    && this.fitItemInfoToScreen == fitItemInfoToScreen
                    && this.minItemInfoScalePercent == minItemInfoScalePercent
                    && this.modifierMask == modifierMask
                    && this.player == player
                    && this.level == level
                    && this.font == font
                    && ItemStack.isSameItemSameComponents(this.stack, otherStack);
        }
    }

    private static float easeOutCubic(float t) {
        return 1 - (float) Math.pow(1 - t, 3);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record ModelFootprint(float minX, float minY, float maxX, float maxY) {
        private float horizontalFootprint() {
            return Math.max(1.0f, Math.max(Math.abs(minX), Math.abs(maxX)) * 2.0f);
        }

        private float verticalFootprint() {
            return Math.max(1.0f, Math.max(Math.abs(minY), Math.abs(maxY)) * 2.0f);
        }

        private float centerX() {
            return (minX + maxX) / 2.0f;
        }

        private float centerY() {
            return (minY + maxY) / 2.0f;
        }

        private ModelFootprint rotated(float degrees) {
            if (degrees == 0.0f) {
                return this;
            }

            float radians = (float) Math.toRadians(degrees);
            float cos = (float) Math.cos(radians);
            float sin = (float) Math.sin(radians);

            float x1 = minX * cos - minY * sin;
            float y1 = minX * sin + minY * cos;
            float x2 = minX * cos - maxY * sin;
            float y2 = minX * sin + maxY * cos;
            float x3 = maxX * cos - minY * sin;
            float y3 = maxX * sin + minY * cos;
            float x4 = maxX * cos - maxY * sin;
            float y4 = maxX * sin + maxY * cos;

            float rotatedMinX = Math.min(Math.min(x1, x2), Math.min(x3, x4));
            float rotatedMinY = Math.min(Math.min(y1, y2), Math.min(y3, y4));
            float rotatedMaxX = Math.max(Math.max(x1, x2), Math.max(x3, x4));
            float rotatedMaxY = Math.max(Math.max(y1, y2), Math.max(y3, y4));

            return new ModelFootprint(rotatedMinX, rotatedMinY, rotatedMaxX, rotatedMaxY);
        }

        private ModelFootprint expandedForRotation(float degrees) {
            if (degrees == 0.0f) {
                return this;
            }

            return rotated(degrees).union(rotated(-degrees));
        }

        private ModelFootprint union(ModelFootprint other) {
            return new ModelFootprint(
                    Math.min(minX, other.minX),
                    Math.min(minY, other.minY),
                    Math.max(maxX, other.maxX),
                    Math.max(maxY, other.maxY)
            );
        }
    }

    static void logCurrentRenderFailure(Throwable t) {
        logRenderFailure(currentZoomItem, t);
    }

    static void logRenderFailure(Item item, Throwable t) {
        String id = item != null ? BuiltInRegistries.ITEM.getKey(item).toString() : "unknown item";
        if (LOGGED_RENDER_FAILURES.add(id)) {
            LOGGER.warn("Item Zoomer: skipping the zoom overlay for {} because it threw while rendering (most likely a bug in that item's own mod, not Item Zoomer). Further failures for this item are silenced.", id, t);
        }
    }

    public static void cleanup() {
        animationState.reset();
        TooltipStackCapture.clear();
        clearInfoLayoutCache();
    }

    public static void onScreenClose() {
        animationState.reset();
        TooltipStackCapture.clear();
        clearInfoLayoutCache();
    }
}

package com.imeetake.itemzoomer.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public final class TooltipStackCapture {

    private static ItemStack currentFrameStack;
    private static ItemStack previousFrameStack;
    private static boolean currentFrameDirectHover;
    private static boolean previousFrameDirectHover;
    private static ItemStack candidateStack;
    private static List<Component> candidateLinesRef;
    private static Component candidateFirstLine;

    private TooltipStackCapture() {
    }

    public static void record(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            currentFrameStack = stack.copy();
            clearCandidate();
        }
    }

    public static void clearCurrentFrame() {
        currentFrameStack = null;
        clearCandidate();
    }

    public static void recordCandidate(Minecraft minecraft, ItemStack stack, List<Component> lines) {
        if (minecraft == null || !minecraft.isSameThread()
                || stack == null || stack.isEmpty() || lines == null || lines.isEmpty()) {
            return;
        }
        Component firstLine = lines.get(0);
        if (firstLine == null) {
            return;
        }
        candidateStack = stack.copy();
        candidateLinesRef = lines;
        candidateFirstLine = firstLine;
    }

    public static void confirmTooltip(List<Component> lines) {
        if (candidateStack == null || lines == null || lines.isEmpty()) {
            return;
        }
        if (lines == candidateLinesRef || Objects.equals(lines.get(0), candidateFirstLine)) {
            ItemStack confirmed = candidateStack;
            clearCandidate();
            record(confirmed);
        }
    }

    public static void markDirectHover() {
        currentFrameDirectHover = true;
    }

    public static boolean previousFrameHadDirectHover() {
        return previousFrameDirectHover;
    }

    public static void beginFrame() {
        previousFrameStack = currentFrameStack;
        currentFrameStack = null;
        previousFrameDirectHover = currentFrameDirectHover;
        currentFrameDirectHover = false;
        clearCandidate();
    }

    @Nullable
    public static ItemStack previousFrameStack() {
        return previousFrameStack;
    }

    public static void clear() {
        currentFrameStack = null;
        previousFrameStack = null;
        currentFrameDirectHover = false;
        previousFrameDirectHover = false;
        clearCandidate();
    }

    private static void clearCandidate() {
        candidateStack = null;
        candidateLinesRef = null;
        candidateFirstLine = null;
    }
}

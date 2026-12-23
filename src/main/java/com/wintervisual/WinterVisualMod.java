package com.wintervisual;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class WinterVisualMod implements ClientModInitializer {

    private static KeyMapping openGuiKey;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.wintervisual.gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            State.updateCps(client);
            while (openGuiKey.consumeClick()) {
                client.setScreen(new WinterGuiScreen());
            }
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("wintervisual", "hud"),
                HudRenderer::render
        );
    }

    // =========================================================================
    // THEME CONSTANTS
    // =========================================================================
    public static final class Theme {
        public static final int SCREEN_DIM     = 0x55050810;
        public static final int WINDOW_BG      = 0xD80D111A;
        public static final int SIDEBAR_BG     = 0xE6090C13;
        public static final int CARD_BG        = 0xB8151B28;
        public static final int GLASS_TOP      = 0x16FFFFFF;
        public static final int GLASS_BORDER   = 0x2E7DD3FC;
        public static final int SUBTLE_BORDER  = 0x22FFFFFF;

        public static final int ACCENT_BLUE    = 0xFF3B82F6;
        public static final int ACCENT_ICE     = 0xFF7DD3FC;
        public static final int HP_DANGER_RED  = 0xFFEF4444;

        public static final int TEXT_PRIMARY   = 0xFFF3F7FF;
        public static final int TEXT_SECONDARY = 0xFF94A3B8;
        public static final int TEXT_MUTED     = 0xFF64748B;
    }

    // =========================================================================
    // SHARED VISUALS & MODULE STATE
    // =========================================================================
    public static final class State {
        public static String selectedCategory = "Render";

        public static boolean pearlTracer = true;
        public static boolean ptTrajectory = true;
        public static boolean ptDirection = true;
        public static boolean ptLanding = true;
        public static boolean ptHighlightChests = true;
        public static boolean ptShowLine = true;
        public static boolean ptFlyingOnly = false;
        public static int ptColorIndex = 3;
        public static float ptDistance = 64f;

        public static boolean shadowOutline = true;
        public static boolean glowModule = true;
        public static boolean trajectories = true;

        public static boolean renderEsp = true;
        public static boolean playerEsp = true;
        public static float espOpacity = 0.85f;
        public static float espDistance = 64f;
        public static int espModeIndex = 0;
        public static final String[] ESP_MODES = { "Glow", "Box", "Outline", "Shader" };
        public static int espColorIndex = 3;

        public static boolean targetHud = true;
        public static boolean thShowHealth = true;
        public static boolean thShowArmor = true;
        public static boolean thShowEffects = true;
        public static float hudScale = 1.0f;

        public static boolean armorEsp = true;
        public static boolean tracers = true;

        public static final int[] PALETTE = {
                0xFFEF4444, 0xFFF97316, 0xFF22C55E, 0xFF38BDF8, 0xFF8B5CF6, 0xFFFFFFFF
        };

        private static final Deque<Long> lmbClicks = new ArrayDeque<>();
        private static final Deque<Long> rmbClicks = new ArrayDeque<>();
        private static boolean prevLmb = false;
        private static boolean prevRmb = false;

        public static void updateCps(Minecraft mc) {
            if (mc.options == null) return;
            long now = System.currentTimeMillis();
            boolean curLmb = mc.options.keyAttack.isDown();
            boolean curRmb = mc.options.keyUse.isDown();

            if (curLmb && !prevLmb) lmbClicks.addLast(now);
            if (curRmb && !prevRmb) rmbClicks.addLast(now);
            prevLmb = curLmb;
            prevRmb = curRmb;

            while (!lmbClicks.isEmpty() && now - lmbClicks.peekFirst() > 1000L) lmbClicks.pollFirst();
            while (!rmbClicks.isEmpty() && now - rmbClicks.peekFirst() > 1000L) rmbClicks.pollFirst();
        }

        public static int getLmbCps() { return lmbClicks.size(); }
        public static int getRmbCps() { return rmbClicks.size(); }
    }

    // =========================================================================
    // SAFE GLASS UI RENDER HELPERS
    // =========================================================================
    public static final class UiDraw {
        public static void drawGlassPanel(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
            g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x3A000000);
            g.fill(x, y, x + w, y + h, bg);
            g.fill(x + 1, y + 1, x + w - 1, y + Math.min(h / 3, 18), Theme.GLASS_TOP);
            drawBorder(g, x, y, w, h, border);
        }

        public static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
            g.fill(x, y, x + w, y + 1, color);
            g.fill(x, y + h - 1, x + w, y + h, color);
            g.fill(x, y + 1, x + 1, y + h - 1, color);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
        }

        public static void drawToggle(GuiGraphics g, int x, int y, boolean enabled) {
            int trackColor = enabled ? Theme.ACCENT_BLUE : 0xFF334155;
            g.fill(x, y, x + 22, y + 10, trackColor);
            drawBorder(g, x, y, 22, 10, 0x33FFFFFF);
            int knobX = enabled ? (x + 13) : (x + 2);
            g.fill(knobX, y + 2, knobX + 7, y + 8, 0xFFFFFFFF);
        }

        public static void drawSlider(GuiGraphics g, Font font, int x, int y, int w, String label, String valueText, float ratio) {
            float clamped = Math.max(0f, Math.min(1f, ratio));
            g.drawString(font, label, x, y, Theme.TEXT_SECONDARY, false);
            int valW = font.width(valueText);
            g.drawString(font, valueText, x + w - valW, y, Theme.ACCENT_ICE, false);

            int barY = y + 11;
            g.fill(x, barY, x + w, barY + 4, 0xFF1E293B);
            int fillW = Math.round(w * clamped);
            g.fill(x, barY, x + fillW, barY + 4, Theme.ACCENT_ICE);
            int knobX = Math.max(x, Math.min(x + w - 4, x + fillW - 2));
            g.fill(knobX, barY - 2, knobX + 4, barY + 6, 0xFFFFFFFF);
        }

        public static void drawPalette(GuiGraphics g, int x, int y, int selectedIndex) {
            for (int i = 0; i < State.PALETTE.length; i++) {
                int sx = x + i * 16;
                g.fill(sx, y, sx + 12, y + 12, State.PALETTE[i]);
                int border = (i == selectedIndex) ? 0xFFFFFFFF : 0x44000000;
                drawBorder(g, sx, y, 12, 12, border);
            }
        }
    }

    // =========================================================================
    // CLICKGUI SCREEN
    // =========================================================================
    public static class WinterGuiScreen extends Screen {
        private static final int WIN_W = 500;
        private static final int WIN_H = 310;
        private static final int SIDEBAR_W = 114;

        private final List<String> mainCategories = List.of(
                "All", "Combat", "Movement", "Player", "Render", "Visual", "World"
        );
        private final List<String> myCategories = List.of(
                "Configs", "Friends", "Waypoints", "Events"
        );

        private int draggingSlider = 0; // 1=ptDist, 2=espOpacity, 3=espDist, 4=hudScale

        public WinterGuiScreen() {
            super(Component.literal("Winter Visual"));
        }

        private int winX() { return (this.width - WIN_W) / 2; }
        private int winY() { return (this.height - WIN_H) / 2; }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(0, 0, this.width, this.height, Theme.SCREEN_DIM);

            int wx = winX();
            int wy = winY();

            UiDraw.drawGlassPanel(g, wx, wy, WIN_W, WIN_H, Theme.WINDOW_BG, Theme.GLASS_BORDER);
            g.fill(wx + 1, wy + 1, wx + SIDEBAR_W, wy + WIN_H - 1, Theme.SIDEBAR_BG);
            g.fill(wx + SIDEBAR_W, wy + 1, wx + SIDEBAR_W + 1, wy + WIN_H - 1, Theme.SUBTLE_BORDER);

            // Brand header
            g.fill(wx + 12, wy + 14, wx + 18, wy + 20, Theme.ACCENT_ICE);
            g.drawString(this.font, "Winter Visual", wx + 23, wy + 13, Theme.TEXT_PRIMARY, false);
            g.drawString(this.font, "v1.0", wx + 23, wy + 24, Theme.TEXT_MUTED, false);

            // Main categories
            int cy = wy + 44;
            for (String cat : mainCategories) {
                boolean active = cat.equals(State.selectedCategory);
                if (active) {
                    g.fill(wx + 8, cy - 2, wx + SIDEBAR_W - 8, cy + 13, 0x337DD3FC);
                    g.fill(wx + 8, cy - 2, wx + 10, cy + 13, Theme.ACCENT_ICE);
                }
                g.drawString(this.font, cat, wx + 16, cy + 2, active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY, false);
                cy += 18;
            }

            // Secondary categories
            cy += 8;
            g.drawString(this.font, "WORKSPACE", wx + 14, cy, Theme.TEXT_MUTED, false);
            cy += 14;
            for (String cat : myCategories) {
                boolean active = cat.equals(State.selectedCategory);
                if (active) {
                    g.fill(wx + 8, cy - 2, wx + SIDEBAR_W - 8, cy + 13, 0x337DD3FC);
                    g.fill(wx + 8, cy - 2, wx + 10, cy + 13, Theme.ACCENT_ICE);
                }
                g.drawString(this.font, cat, wx + 16, cy + 2, active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY, false);
                cy += 18;
            }

            // Content header
            int cx = wx + SIDEBAR_W + 12;
            g.drawString(this.font, State.selectedCategory + " Modules", cx, wy + 14, Theme.TEXT_PRIMARY, false);
            g.drawString(this.font, "Right Shift to toggle", wx + WIN_W - 115, wy + 14, Theme.TEXT_MUTED, false);

            // Cards layout (2 columns)
            int colW = 176;
            int col1X = cx;
            int col2X = cx + colW + 10;
            int topY = wy + 34;

            // Card 1: Pearl Tracer (left top)
            UiDraw.drawGlassPanel(g, col1X, topY, colW, 186, Theme.CARD_BG, Theme.SUBTLE_BORDER);
            drawCardHeader(g, col1X, topY, colW, "Pearl Tracer", State.pearlTracer);
            drawToggleRow(g, col1X, topY + 26, colW, "Trajectory", State.ptTrajectory);
            drawToggleRow(g, col1X, topY + 42, colW, "Direction", State.ptDirection);
            drawToggleRow(g, col1X, topY + 58, colW, "Landing Spot", State.ptLanding);
            drawToggleRow(g, col1X, topY + 74, colW, "Highlight Chests", State.ptHighlightChests);
            drawToggleRow(g, col1X, topY + 90, colW, "Show Line", State.ptShowLine);
            drawToggleRow(g, col1X, topY + 106, colW, "Flying Only", State.ptFlyingOnly);
            g.drawString(this.font, "Color", col1X + 10, topY + 124, Theme.TEXT_SECONDARY, false);
            UiDraw.drawPalette(g, col1X + 10, topY + 136, State.ptColorIndex);
            UiDraw.drawSlider(g, this.font, col1X + 10, topY + 156, colW - 20,
                    "Distance", Math.round(State.ptDistance) + "m", (State.ptDistance - 16f) / 112f);

            // Card 2: Extra Visuals (left bottom)
            int leftBotY = topY + 196;
            UiDraw.drawGlassPanel(g, col1X, leftBotY, colW, 70, Theme.CARD_BG, Theme.SUBTLE_BORDER);
            g.drawString(this.font, "Extra Visuals", col1X + 10, leftBotY + 8, Theme.TEXT_PRIMARY, false);
            drawToggleRow(g, col1X, leftBotY + 22, colW, "Shadow Outline", State.shadowOutline);
            drawToggleRow(g, col1X, leftBotY + 38, colW, "Glow Module", State.glowModule);
            drawToggleRow(g, col1X, leftBotY + 54, colW, "Trajectories", State.trajectories);

            // Card 3: Render & ESP (right top)
            UiDraw.drawGlassPanel(g, col2X, topY, colW, 166, Theme.CARD_BG, Theme.SUBTLE_BORDER);
            drawCardHeader(g, col2X, topY, colW, "Render ESP", State.renderEsp);
            drawToggleRow(g, col2X, topY + 26, colW, "Player ESP", State.playerEsp);
            drawToggleRow(g, col2X, topY + 42, colW, "Armor ESP", State.armorEsp);
            drawToggleRow(g, col2X, topY + 58, colW, "Tracers", State.tracers);
            g.drawString(this.font, "Mode", col2X + 10, topY + 75, Theme.TEXT_SECONDARY, false);
            String modeName = State.ESP_MODES[State.espModeIndex];
            g.fill(col2X + colW - 62, topY + 72, col2X + colW - 10, topY + 86, 0x337DD3FC);
            UiDraw.drawBorder(g, col2X + colW - 62, topY + 72, 52, 14, Theme.GLASS_BORDER);
            g.drawString(this.font, modeName, col2X + colW - 56, topY + 75, Theme.ACCENT_ICE, false);
            UiDraw.drawPalette(g, col2X + 10, topY + 94, State.espColorIndex);
            UiDraw.drawSlider(g, this.font, col2X + 10, topY + 114, colW - 20,
                    "Opacity", Math.round(State.espOpacity * 100) + "%", (State.espOpacity - 0.2f) / 0.8f);
            UiDraw.drawSlider(g, this.font, col2X + 10, topY + 138, colW - 20,
                    "Distance", Math.round(State.espDistance) + "m", (State.espDistance - 16f) / 112f);

            // Card 4: Target HUD (right bottom)
            int rightBotY = topY + 176;
            UiDraw.drawGlassPanel(g, col2X, rightBotY, colW, 90, Theme.CARD_BG, Theme.SUBTLE_BORDER);
            drawCardHeader(g, col2X, rightBotY, colW, "Target HUD", State.targetHud);
            drawToggleRow(g, col2X, rightBotY + 24, colW, "Show Health", State.thShowHealth);
            drawToggleRow(g, col2X, rightBotY + 38, colW, "Show Armor", State.thShowArmor);
            drawToggleRow(g, col2X, rightBotY + 52, colW, "Show Effects", State.thShowEffects);
            UiDraw.drawSlider(g, this.font, col2X + 10, rightBotY + 66, colW - 20,
                    "HUD Scale", String.format("%.2fx", State.hudScale), (State.hudScale - 0.75f) / 0.75f);

            super.render(g, mouseX, mouseY, partialTick);
        }

        private void drawCardHeader(GuiGraphics g, int x, int y, int w, String title, boolean enabled) {
            g.drawString(this.font, title, x + 10, y + 8, Theme.TEXT_PRIMARY, false);
            UiDraw.drawToggle(g, x + w - 32, y + 7, enabled);
            g.fill(x + 8, y + 21, x + w - 8, y + 22, Theme.SUBTLE_BORDER);
        }

        private void drawToggleRow(GuiGraphics g, int x, int y, int w, String label, boolean enabled) {
            g.drawString(this.font, label, x + 10, y + 1, Theme.TEXT_SECONDARY, false);
            UiDraw.drawToggle(g, x + w - 32, y, enabled);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
            if (event.button() == 0 && handleClick(event.x(), event.y())) {
                return true;
            }
            return super.mouseClicked(event, isDoubleClick);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
            if (draggingSlider != 0) {
                updateSlider(event.x());
                return true;
            }
            return super.mouseDragged(event, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            draggingSlider = 0;
            return super.mouseReleased(event);
        }

        private boolean handleClick(double mx, double my) {
            int wx = winX();
            int wy = winY();

            // Sidebar clicks
            int cy = wy + 44;
            for (String cat : mainCategories) {
                if (inBox(mx, my, wx + 8, cy - 2, SIDEBAR_W - 16, 15)) {
                    State.selectedCategory = cat;
                    return true;
                }
                cy += 18;
            }
            cy += 22;
            for (String cat : myCategories) {
                if (inBox(mx, my, wx + 8, cy - 2, SIDEBAR_W - 16, 15)) {
                    State.selectedCategory = cat;
                    return true;
                }
                cy += 18;
            }

            int cx = wx + SIDEBAR_W + 12;
            int colW = 176;
            int col1X = cx;
            int col2X = cx + colW + 10;
            int topY = wy + 34;

            // Card 1: Pearl Tracer
            if (inBox(mx, my, col1X + colW - 36, topY + 5, 28, 14)) { State.pearlTracer = !State.pearlTracer; return true; }
            if (inBox(mx, my, col1X + 8, topY + 24, colW - 16, 14)) { State.ptTrajectory = !State.ptTrajectory; return true; }
            if (inBox(mx, my, col1X + 8, topY + 40, colW - 16, 14)) { State.ptDirection = !State.ptDirection; return true; }
            if (inBox(mx, my, col1X + 8, topY + 56, colW - 16, 14)) { State.ptLanding = !State.ptLanding; return true; }
            if (inBox(mx, my, col1X + 8, topY + 72, colW - 16, 14)) { State.ptHighlightChests = !State.ptHighlightChests; return true; }
            if (inBox(mx, my, col1X + 8, topY + 88, colW - 16, 14)) { State.ptShowLine = !State.ptShowLine; return true; }
            if (inBox(mx, my, col1X + 8, topY + 104, colW - 16, 14)) { State.ptFlyingOnly = !State.ptFlyingOnly; return true; }
            for (int i = 0; i < State.PALETTE.length; i++) {
                if (inBox(mx, my, col1X + 10 + i * 16, topY + 136, 12, 12)) {
                    State.ptColorIndex = i;
                    return true;
                }
            }
            if (inBox(mx, my, col1X + 10, topY + 162, colW - 20, 14)) {
                draggingSlider = 1;
                updateSlider(mx);
                return true;
            }

            // Card 2: Extra Visuals
            int leftBotY = topY + 196;
            if (inBox(mx, my, col1X + 8, leftBotY + 20, colW - 16, 14)) { State.shadowOutline = !State.shadowOutline; return true; }
            if (inBox(mx, my, col1X + 8, leftBotY + 36, colW - 16, 14)) { State.glowModule = !State.glowModule; return true; }
            if (inBox(mx, my, col1X + 8, leftBotY + 52, colW - 16, 14)) { State.trajectories = !State.trajectories; return true; }

            // Card 3: Render ESP
            if (inBox(mx, my, col2X + colW - 36, topY + 5, 28, 14)) { State.renderEsp = !State.shadowOutline; return true; }
            if (inBox(mx, my, col1X + 8, leftBotY + 36, colW - 16, 14)) { State.glowModule = !State.glowModule; return true; }
            if (inBox(mx, my, col1X + 8, leftBotY + 52, colW - 16, 14)) { State.trajectories = !State.trajectories; return true; }

            // Card 3: Render ESP
            if (inBox(mx, my, col2X + colW - 36, topY + 5, 28, 14)) { State.renderEsp = !State.renderEsp; return true; }
            if (inBox(mx, my, col2X + 8, topY + 24, colW - 16, 14)) { State.playerEsp = !State.playerEsp; return true; }
            if (inBox(mx, my, col2X + 8, topY + 40, colW - 16, 14)) { State.armorEsp = !State.armorEsp; return true; }
            if (inBox(mx, my, col2X + 8, topY + 56, colW - 16, 14)) { State.tracers = !State.tracers; return true; }
            if (inBox(mx, my, col2X + colW - 62, topY + 72, 52, 14)) {
                State.espModeIndex = (State.espModeIndex + 1) % State.ESP_MODES.length;
                return true;
            }
            for (int i = 0; i < State.PALETTE.length; i++) {
                if (inBox(mx, my, col2X + 10 + i * 16, topY + 94, 12, 12)) {
                    State.espColorIndex = i;
                    return true;
                }
            }
            if (inBox(mx, my, col2X + 10, topY + 120, colW - 20, 14)) {
                draggingSlider = 2;
                updateSlider(mx);
                return true;
            }
            if (inBox(mx, my, col2X + 10, topY + 144, colW - 20, 14)) {
                draggingSlider = 3;
                updateSlider(mx);
                return true;
            }

            // Card 4: Target HUD
            int rightBotY = topY + 176;
            if (inBox(mx, my, col2X + colW - 36, rightBotY + 5, 28, 14)) { State.targetHud = !State.targetHud; return true; }
            if (inBox(mx, my, col2X + 8, rightBotY + 22, colW - 16, 14)) { State.thShowHealth = !State.thShowHealth; return true; }
            if (inBox(mx, my, col2X + 8, rightBotY + 36, colW - 16, 14)) { State.thShowArmor = !State.thShowArmor; return true; }
            if (inBox(mx, my, col2X + 8, rightBotY + 50, colW - 16, 14)) { State.thShowEffects = !State.thShowEffects; return true; }
            if (inBox(mx, my, col2X + 10, rightBotY + 72, colW - 20, 14)) {
                draggingSlider = 4;
                updateSlider(mx);
                return true;
            }

            return false;
        }

        private void updateSlider(double mx) {
            int cx = winX() + SIDEBAR_W + 12;
            int colW = 176;
            int barX = (draggingSlider == 1) ? (cx + 10) : (cx + colW + 20);
            int barW = colW - 20;
            float ratio = (float) Math.max(0.0, Math.min(1.0, (mx - barX) / barW));

            if (draggingSlider == 1) {
                State.ptDistance = 16f + ratio * 112f;
            } else if (draggingSlider == 2) {
                State.espOpacity = 0.2f + ratio * 0.8f;
            } else if (draggingSlider == 3) {
                State.espDistance = 16f + ratio * 112f;
            } else if (draggingSlider == 4) {
                State.hudScale = 0.75f + ratio * 0.75f;
            }
        }

        private boolean inBox(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    // =========================================================================
    // IN-GAME HUD RENDERER
    // =========================================================================
    public static final class HudRenderer {
        private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
        private static final EquipmentSlot[] ARMOR_SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };

        public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            Font font = mc.font;

            // Watermark pill
            String time = LocalTime.now().format(TIME_FMT);
            String info = "Winter Visual  |  " + State.getLmbCps() + ":" + State.getRmbCps() + " CPS  |  " + time;
            int pillW = font.width(info) + 16;
            UiDraw.drawGlassPanel(g, 8, 8, pillW, 18, Theme.WINDOW_BG, Theme.GLASS_BORDER);
            g.drawString(font, info, 16, 13, Theme.TEXT_PRIMARY, false);

            // Target HUD
            if (!State.targetHud) return;
            Player target = (mc.crosshairPickEntity instanceof Player p) ? p : null;
            if (target == null && mc.screen instanceof WinterGuiScreen) {
                target = mc.player;
            }
            if (target == null) return;

            int screenW = mc.getWindow().getGuiScaledWidth();
            int screenH = mc.getWindow().getGuiScaledHeight();
            int boxW = 148;
            int boxH = State.thShowArmor ? 48 : 30;
            int x = screenW / 2 + 16;
            int y = screenH / 2 + 16;

            UiDraw.drawGlassPanel(g, x, y, boxW, boxH, Theme.WINDOW_BG, Theme.GLASS_BORDER);
            g.drawString(font, target.getName().getString(), x + 8, y + 6, Theme.TEXT_PRIMARY, false);

            if (State.thShowHealth) {
                float hp = target.getHealth();
                float maxHp = Math.max(1f, target.getMaxHealth());
                float ratio = Math.max(0f, Math.min(1f, hp / maxHp));
                String hpText = String.format("%.1f HP", hp);
                g.drawString(font, hpText, x + boxW - font.width(hpText) - 8, y + 6,
                        ratio < 0.3f ? Theme.HP_DANGER_RED : Theme.ACCENT_ICE, false);

                int barX = x + 8;
                int barY = y + 18;
                int barW = boxW - 16;
                g.fill(barX, barY, barX + barW, barY + 5, 0xFF1E293B);
                g.fill(barX, barY, barX + Math.round(barW * ratio), barY + 5,
                        ratio < 0.3f ? Theme.HP_DANGER_RED : Theme.ACCENT_BLUE);
            }

            if (State.thShowArmor) {
                int ax = x + 8;
                int ay = y + 27;
                for (EquipmentSlot slot : ARMOR_SLOTS) {
                    ItemStack stack = target.getItemBySlot(slot);
                    if (!stack.isEmpty()) {
                        g.renderItem(stack, ax, ay);
                        ax += 18;
                    }
                }
            }
        }
    }
}

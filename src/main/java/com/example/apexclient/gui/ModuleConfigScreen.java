package com.example.apexclient.gui;

import com.example.apexclient.ApexConfig;
import com.example.apexclient.config.ConfigManager;
import com.example.apexclient.input.KeyBindManager;
import com.example.apexclient.module.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ModuleConfigScreen extends Screen {
    private static final int PANEL_WIDTH = 320;
    private static final int PANEL_HEIGHT = 280;

    // ===== GLASSY COLOR PALETTE =====
    private static final int COLOR_OVERLAY = 0x90000000;
    private static final int COLOR_GLASS_BG = 0xB015151A;
    private static final int COLOR_GLASS_DARK = 0x900A0A0E;
    private static final int COLOR_GLASS_HOVER = 0xB01E1A22;
    private static final int COLOR_ACCENT = 0x80FF334D;
    private static final int COLOR_ACCENT_GLOW = 0x40FF334D;
    // Text
    private static final int COLOR_TEXT = 0xFFF0F0F5;
    private static final int COLOR_TEXT_DIM = 0xFFB0B0C0;
    private static final int COLOR_TEXT_MUTED = 0xFF707080;
    // Toggle
    private static final int COLOR_TOGGLE_ON = 0x804DFF88;
    private static final int COLOR_TOGGLE_OFF = 0x80FF334D;
    // Slider
    private static final int COLOR_SLIDER_TRACK = 0x602A2A32;
    private static final int COLOR_SLIDER_FILL = 0x80FF334D;
    private static final int COLOR_SLIDER_KNOB = 0xB0F0F0F5;

    private static final int SLIDER_NONE = -1;
    private static final int SLIDER_AIM_SPEED = 0;
    private static final int SLIDER_AIM_RANGE = 1;
    private static final int SLIDER_SHIELD_DOUBLE_CLICK_DELAY = 2;
    private static final int SLIDER_AUTO_DRAIN_RANGE = 3;
    private static final int SLIDER_AUTO_DRAIN_ROTATION_SPEED = 4;
    private static final int SLIDER_TRIGGER_RANDOM_DELAY = 5;
    private static final int SLIDER_PRESSURE_WEB_DELAY = 6;
    private static final int SLIDER_PRESSURE_WEB_SWAP_SPEED = 7;
    private static final int SLIDER_STUN_SLAM_SWAP_DELAY = 8;
    private static final int SLIDER_AUTO_JUMP_RESET_MISS_CHANCE = 9;
    private static final int SLIDER_AUTO_LUNGE_DELAY = 10;
    private static final int SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY = 11;

    private final Module module;

    private boolean waitingForBind = false;
    private int draggingSlider = SLIDER_NONE;

    public ModuleConfigScreen(Module module) {
        super(Text.of(module == null ? "Module Config" : module.getName() + " Config"));
        this.module = module;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        // Dark overlay
        context.fill(0, 0, this.width, this.height, COLOR_OVERLAY);

        // === GLASSY PANEL ===
        drawGlassyPanel(context, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);

        // === HEADER ===
        drawHeader(context, panelX, panelY, mouseX, mouseY);

        // === MODULE SETTINGS ===
        if (isAimAssist()) {
            drawSlider(context, mouseX, mouseY, 0, "Speed", ApexConfig.aimAssistSpeed,
                    ApexConfig.AIM_ASSIST_MIN_SPEED, ApexConfig.AIM_ASSIST_MAX_SPEED);
            drawSlider(context, mouseX, mouseY, 1, "Range", ApexConfig.aimAssistRange,
                    ApexConfig.AIM_ASSIST_MIN_RANGE, ApexConfig.AIM_ASSIST_MAX_RANGE);
            drawToggle(context, mouseX, mouseY, 2, "Through Walls", ApexConfig.aimAssistThroughWalls);
            drawToggle(context, mouseX, mouseY, 3, "Vertical", ApexConfig.aimAssistVertical);
            drawBindRow(context, mouseX, mouseY, 4);
        } else if (isShieldStun()) {
            drawSlider(context, mouseX, mouseY, 0, "Double Click Delay", ApexConfig.shieldStunDoubleClickDelayMs,
                    ApexConfig.SHIELD_STUN_MIN_DELAY_MS, ApexConfig.SHIELD_STUN_MAX_DELAY_MS);
            drawBindRow(context, mouseX, mouseY, 1);
        } else if (isAutoDrain()) {
            drawToggle(context, mouseX, mouseY, 0, "Web", ApexConfig.autoDrainWeb);
            drawToggle(context, mouseX, mouseY, 1, "Block", ApexConfig.autoDrainBlock);
            drawToggle(context, mouseX, mouseY, 2, "Bucket", ApexConfig.autoDrainBucket);
            drawSlider(context, mouseX, mouseY, 3, "Range", ApexConfig.autoDrainRange,
                    ApexConfig.AUTO_DRAIN_MIN_RANGE, ApexConfig.AUTO_DRAIN_MAX_RANGE);
            drawSlider(context, mouseX, mouseY, 4, "Rotation Speed", ApexConfig.autoDrainRotationSpeed,
                    1.0, 10.0);
            drawBindRow(context, mouseX, mouseY, 5);
        } else if (isTriggerbot()) {
            drawSlider(context, mouseX, mouseY, 0, "Delay", ApexConfig.triggerBotRandomDelayMs,
                    ApexConfig.TRIGGER_BOT_MIN_RANDOM_DELAY_MS, ApexConfig.TRIGGER_BOT_MAX_RANDOM_DELAY_MS);
            drawToggle(context, mouseX, mouseY, 1, "Players", ApexConfig.triggerBotPlayersOnly);
            drawToggle(context, mouseX, mouseY, 2, "Weapon", ApexConfig.triggerBotWeaponOnly);
            drawToggle(context, mouseX, mouseY, 3, "Visible", ApexConfig.triggerBotRequireVisible);
            drawToggle(context, mouseX, mouseY, 4, "Crosshair", ApexConfig.triggerBotRequireCrosshair);
            drawToggle(context, mouseX, mouseY, 5, "Crit Priority", ApexConfig.triggerBotCritPriority);
            drawBindRow(context, mouseX, mouseY, 6);
        } else if (isPressureWeb()) {
            drawToggle(context, mouseX, mouseY, 0, "Enabled", ApexConfig.pressureWebEnabled);
            drawSlider(context, mouseX, mouseY, 1, "Delay", ApexConfig.pressureWebDelayTicks,
                    ApexConfig.PRESSURE_WEB_MIN_DELAY_TICKS, ApexConfig.PRESSURE_WEB_MAX_DELAY_TICKS);
            drawSlider(context, mouseX, mouseY, 2, "Speed", ApexConfig.pressureWebSwapSpeedTicks,
                    ApexConfig.PRESSURE_WEB_MIN_SWAP_SPEED_TICKS, ApexConfig.PRESSURE_WEB_MAX_SWAP_SPEED_TICKS);
            drawBindRow(context, mouseX, mouseY, 3);
        } else if (isStunSlam()) {
            drawSlider(context, mouseX, mouseY, 0, "Swap Delay", ApexConfig.stunSlamSwapDelayMs,
                    ApexConfig.STUN_SLAM_MIN_SWAP_DELAY_MS, ApexConfig.STUN_SLAM_MAX_SWAP_DELAY_MS);
            drawBindRow(context, mouseX, mouseY, 1);
        } else if (isAutoJumpReset()) {
            drawSlider(context, mouseX, mouseY, 0, "Miss Chance", ApexConfig.autoJumpResetMissChance,
                    0.0, 100.0);
            drawBindRow(context, mouseX, mouseY, 1);
        } else if (isAutoLunge()) {
            drawSlider(context, mouseX, mouseY, 0, "Swap Delay (ms)", ApexConfig.autoLungeDelayMs,
                    ApexConfig.AUTO_LUNGE_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_MAX_DELAY_MS);
            drawSlider(context, mouseX, mouseY, 1, "Swap Back Delay (ms)", ApexConfig.autoLungeSwapBackDelayMs,
                    ApexConfig.AUTO_LUNGE_SWAP_BACK_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_SWAP_BACK_MAX_DELAY_MS);
            drawBindRow(context, mouseX, mouseY, 2);
        } else {
            drawInfoRow(context, mouseX, mouseY, 0, "No settings");
        }
    }

    // ===== GLASSY EFFECTS =====

    private void drawGlassyPanel(DrawContext context, int x, int y, int w, int h) {
        // Subtle outer glow
        for (int i = 3; i >= 1; i--) {
            int alpha = 6 - i * 2;
            int glowColor = (alpha << 24) | 0xFF334D;
            drawRoundedRect(context, x - i, y - i, w + i * 2, h + i * 2, 14 + i, glowColor);
        }

        // Main glassy background
        drawRoundedRect(context, x, y, w, h, 14, COLOR_GLASS_BG);

        // Accent border (top edge highlight)
        drawRoundedRect(context, x, y, w, 2, 14, COLOR_ACCENT);

        // Subtle inner highlight
        drawRoundedRect(context, x + 1, y + 1, w - 2, h - 2, 13, COLOR_GLASS_DARK);
    }

    private void drawHeader(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        int headerY = panelY + 8;
        context.drawText(this.textRenderer, this.title, panelX + 16, headerY, COLOR_TEXT, false);

        // Back button (glassy pill)
        int backX = panelX + PANEL_WIDTH - 40;
        int backY = panelY + 6;
        boolean backHover = isInside(mouseX, mouseY, backX, backY, 32, 20);

        int backBg = backHover ? COLOR_GLASS_HOVER : COLOR_GLASS_DARK;
        drawRoundedRect(context, backX, backY, 32, 20, 10, backBg);
        context.drawText(this.textRenderer, "\u2715", backX + 12, backY + 5, COLOR_TEXT, false);
    }

    // ===== SLIDER =====

    private void drawSlider(DrawContext context, int mouseX, int mouseY, int index, String label, double value, double min, double max) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        int x = panelX + 16;
        int y = panelY + 40 + index * 28;
        int w = PANEL_WIDTH - 32;
        int h = 24;

        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);

        // Row background (glassy)
        if (hovered) {
            drawRoundedRect(context, x, y, w, h, 12, COLOR_GLASS_HOVER);
        }

        // Label and value
        String valueText = String.format(java.util.Locale.US, "%.1f", value);
        context.drawText(this.textRenderer, label, x + 8, y + 4, COLOR_TEXT, false);

        int valueWidth = this.textRenderer.getWidth(valueText);
        context.drawText(this.textRenderer, valueText, x + w - 8 - valueWidth, y + 4, COLOR_TEXT_DIM, false);

        // Slider track
        int trackX = x + 8;
        int trackY = y + h - 6;
        int trackW = w - 16;
        int trackH = 3;

        double normalized = (value - min) / (max - min);
        if (normalized < 0.0) normalized = 0.0;
        if (normalized > 1.0) normalized = 1.0;

        // Track background
        drawRoundedRect(context, trackX, trackY, trackW, trackH, 1, COLOR_SLIDER_TRACK);

        // Filled portion
        int filledW = (int) Math.round(trackW * normalized);
        if (filledW > 0) {
            drawRoundedRect(context, trackX, trackY, filledW, trackH, 1, COLOR_SLIDER_FILL);
        }

        // Knob
        int knobSize = 8;
        int knobX = trackX + filledW - knobSize / 2;
        int knobY = trackY - 2;
        drawRoundedRect(context, knobX, knobY, knobSize, knobSize, 4, COLOR_SLIDER_KNOB);
    }

    // ===== TOGGLE =====

    private void drawToggle(DrawContext context, int mouseX, int mouseY, int index, String label, boolean enabled) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        int x = panelX + 16;
        int y = panelY + 40 + index * 28;
        int w = PANEL_WIDTH - 32;
        int h = 24;

        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);

        // Row background (glassy)
        if (hovered) {
            drawRoundedRect(context, x, y, w, h, 12, COLOR_GLASS_HOVER);
        }

        // Label
        context.drawText(this.textRenderer, label, x + 8, y + 7, COLOR_TEXT, false);

        // Toggle indicator (smooth bean/pill shape)
        int toggleX = x + w - 36;
        int toggleColor = enabled ? COLOR_TOGGLE_ON : COLOR_TOGGLE_OFF;
        drawRoundedRect(context, toggleX, y + 6, 28, 12, 6, toggleColor);
    }

    // ===== BIND ROW =====

    private void drawBindRow(DrawContext context, int mouseX, int mouseY, int index) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        int x = panelX + 16;
        int y = panelY + 40 + index * 28;
        int w = PANEL_WIDTH - 32;
        int h = 24;

        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        int accentColor = waitingForBind ? COLOR_TOGGLE_ON : COLOR_ACCENT;

        // Row background (glassy)
        if (hovered) {
            drawRoundedRect(context, x, y, w, h, 12, COLOR_GLASS_HOVER);
        }

        // Accent indicator
        context.fill(x + 2, y + 8, x + 4, y + 16, accentColor);

        // Label
        context.drawText(this.textRenderer, "Bind", x + 8, y + 7, COLOR_TEXT, false);

        // Bind text
        String bindText;
        if (waitingForBind) {
            bindText = "Press key...";
        } else {
            bindText = KeyBindManager.getBindName(module);
        }

        int bindWidth = this.textRenderer.getWidth(bindText);
        context.drawText(this.textRenderer, bindText, x + w - 8 - bindWidth, y + 7, COLOR_TEXT_DIM, false);
    }

    // ===== INFO ROW =====

    private void drawInfoRow(DrawContext context, int mouseX, int mouseY, int index, String label) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        int x = panelX + 16;
        int y = panelY + 40 + index * 28;
        int w = PANEL_WIDTH - 32;
        int h = 24;

        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);

        // Row background (glassy)
        if (hovered) {
            drawRoundedRect(context, x, y, w, h, 12, COLOR_GLASS_HOVER);
        }

        context.drawText(this.textRenderer, label, x + 8, y + 7, COLOR_TEXT_MUTED, false);
    }

    // ===== INPUT HANDLING =====

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        if (button != 0) {
            return super.mouseClicked(click, doubled);
        }

        int panelX = getPanelX();
        int panelY = getPanelY();

        // Back button
        if (isInside(mouseX, mouseY, panelX + PANEL_WIDTH - 40, panelY + 6, 32, 20)) {
            if (this.client != null) {
                this.client.setScreen(new com.example.apexclient.ApexScreen());
            }
            return true;
        }

        if (isAimAssist()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_AIM_SPEED)) return true;
            if (startSliderDrag(mouseX, mouseY, 1, SLIDER_AIM_RANGE)) return true;
            if (handleAimToggleClick(mouseX, mouseY, 2, true)) return true;
            if (handleAimToggleClick(mouseX, mouseY, 3, false)) return true;
            if (handleBindRowClick(mouseX, mouseY, 4)) return true;
        } else if (isShieldStun()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_SHIELD_DOUBLE_CLICK_DELAY)) return true;
            if (handleBindRowClick(mouseX, mouseY, 1)) return true;
        } else if (isAutoDrain()) {
            if (handleAutoDrainToggleClick(mouseX, mouseY, 0, 0)) return true;
            if (handleAutoDrainToggleClick(mouseX, mouseY, 1, 1)) return true;
            if (handleAutoDrainToggleClick(mouseX, mouseY, 2, 2)) return true;
            if (startSliderDrag(mouseX, mouseY, 3, SLIDER_AUTO_DRAIN_RANGE)) return true;
            if (startSliderDrag(mouseX, mouseY, 4, SLIDER_AUTO_DRAIN_ROTATION_SPEED)) return true;
            if (handleBindRowClick(mouseX, mouseY, 5)) return true;
        } else if (isTriggerbot()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_TRIGGER_RANDOM_DELAY)) return true;
            if (handleTriggerToggleClick(mouseX, mouseY, 1, 0)) return true;
            if (handleTriggerToggleClick(mouseX, mouseY, 2, 1)) return true;
            if (handleTriggerToggleClick(mouseX, mouseY, 3, 2)) return true;
            if (handleTriggerToggleClick(mouseX, mouseY, 4, 3)) return true;
            if (handleTriggerToggleClick(mouseX, mouseY, 5, 4)) return true;
            if (handleBindRowClick(mouseX, mouseY, 6)) return true;
        } else if (isPressureWeb()) {
            if (handlePressureWebToggleClick(mouseX, mouseY, 0)) return true;
            if (startSliderDrag(mouseX, mouseY, 1, SLIDER_PRESSURE_WEB_DELAY)) return true;
            if (startSliderDrag(mouseX, mouseY, 2, SLIDER_PRESSURE_WEB_SWAP_SPEED)) return true;
            if (handleBindRowClick(mouseX, mouseY, 3)) return true;
        } else if (isStunSlam()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_STUN_SLAM_SWAP_DELAY)) return true;
            if (handleBindRowClick(mouseX, mouseY, 1)) return true;
        } else if (isAutoJumpReset()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_AUTO_JUMP_RESET_MISS_CHANCE)) return true;
            if (handleBindRowClick(mouseX, mouseY, 1)) return true;
        } else if (isAutoLunge()) {
            if (startSliderDrag(mouseX, mouseY, 0, SLIDER_AUTO_LUNGE_DELAY)) return true;
            if (startSliderDrag(mouseX, mouseY, 1, SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY)) return true;
            if (handleBindRowClick(mouseX, mouseY, 2)) return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingSlider == SLIDER_AIM_SPEED) {
            updateSliderFromMouse(click.x(), ApexConfig.AIM_ASSIST_MIN_SPEED, ApexConfig.AIM_ASSIST_MAX_SPEED, SLIDER_AIM_SPEED);
            return true;
        }
        if (draggingSlider == SLIDER_AIM_RANGE) {
            updateSliderFromMouse(click.x(), ApexConfig.AIM_ASSIST_MIN_RANGE, ApexConfig.AIM_ASSIST_MAX_RANGE, SLIDER_AIM_RANGE);
            return true;
        }
        if (draggingSlider == SLIDER_SHIELD_DOUBLE_CLICK_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.SHIELD_STUN_MIN_DELAY_MS, ApexConfig.SHIELD_STUN_MAX_DELAY_MS, SLIDER_SHIELD_DOUBLE_CLICK_DELAY);
            return true;
        }
        if (draggingSlider == SLIDER_AUTO_DRAIN_RANGE) {
            updateSliderFromMouse(click.x(), ApexConfig.AUTO_DRAIN_MIN_RANGE, ApexConfig.AUTO_DRAIN_MAX_RANGE, SLIDER_AUTO_DRAIN_RANGE);
            return true;
        }
        if (draggingSlider == SLIDER_AUTO_DRAIN_ROTATION_SPEED) {
            updateSliderFromMouse(click.x(), 1.0, 10.0, SLIDER_AUTO_DRAIN_ROTATION_SPEED);
            return true;
        }
        if (draggingSlider == SLIDER_TRIGGER_RANDOM_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.TRIGGER_BOT_MIN_RANDOM_DELAY_MS, ApexConfig.TRIGGER_BOT_MAX_RANDOM_DELAY_MS, SLIDER_TRIGGER_RANDOM_DELAY);
            return true;
        }
        if (draggingSlider == SLIDER_PRESSURE_WEB_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.PRESSURE_WEB_MIN_DELAY_TICKS, ApexConfig.PRESSURE_WEB_MAX_DELAY_TICKS, SLIDER_PRESSURE_WEB_DELAY);
            return true;
        }
        if (draggingSlider == SLIDER_PRESSURE_WEB_SWAP_SPEED) {
            updateSliderFromMouse(click.x(), ApexConfig.PRESSURE_WEB_MIN_SWAP_SPEED_TICKS, ApexConfig.PRESSURE_WEB_MAX_SWAP_SPEED_TICKS, SLIDER_PRESSURE_WEB_SWAP_SPEED);
            return true;
        }
        if (draggingSlider == SLIDER_STUN_SLAM_SWAP_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.STUN_SLAM_MIN_SWAP_DELAY_MS, ApexConfig.STUN_SLAM_MAX_SWAP_DELAY_MS, SLIDER_STUN_SLAM_SWAP_DELAY);
            return true;
        }
        if (draggingSlider == SLIDER_AUTO_JUMP_RESET_MISS_CHANCE) {
            updateSliderFromMouse(click.x(), 0.0, 100.0, SLIDER_AUTO_JUMP_RESET_MISS_CHANCE);
            return true;
        }
        if (draggingSlider == SLIDER_AUTO_LUNGE_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.AUTO_LUNGE_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_MAX_DELAY_MS, SLIDER_AUTO_LUNGE_DELAY);
            return true;
        }
        if (draggingSlider == SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY) {
            updateSliderFromMouse(click.x(), ApexConfig.AUTO_LUNGE_SWAP_BACK_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_SWAP_BACK_MAX_DELAY_MS, SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForBind && module != null) {
            int key = input.key();

            if (key == GLFW.GLFW_KEY_ESCAPE) {
                waitingForBind = false;
                return true;
            }

            if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                module.setBindKey(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                module.setBindKey(key);
            }

            KeyBindManager.updateBind(module);
            ConfigManager.save();
            waitingForBind = false;
            return true;
        }

        return super.keyPressed(input);
    }

    // ===== CLICK HANDLERS =====

    private boolean startSliderDrag(double mouseX, double mouseY, int rowIndex, int sliderType) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        int x = panelX + 16;
        int y = panelY + 40 + rowIndex * 28;
        int w = PANEL_WIDTH - 32;
        int h = 24;

        if (!isInside(mouseX, mouseY, x, y, w, h)) {
            return false;
        }

        draggingSlider = sliderType;

        if (sliderType == SLIDER_AIM_SPEED) {
            updateSliderFromMouse(mouseX, ApexConfig.AIM_ASSIST_MIN_SPEED, ApexConfig.AIM_ASSIST_MAX_SPEED, sliderType);
        } else if (sliderType == SLIDER_AIM_RANGE) {
            updateSliderFromMouse(mouseX, ApexConfig.AIM_ASSIST_MIN_RANGE, ApexConfig.AIM_ASSIST_MAX_RANGE, sliderType);
        } else if (sliderType == SLIDER_SHIELD_DOUBLE_CLICK_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.SHIELD_STUN_MIN_DELAY_MS, ApexConfig.SHIELD_STUN_MAX_DELAY_MS, sliderType);
        } else if (sliderType == SLIDER_AUTO_DRAIN_RANGE) {
            updateSliderFromMouse(mouseX, ApexConfig.AUTO_DRAIN_MIN_RANGE, ApexConfig.AUTO_DRAIN_MAX_RANGE, sliderType);
        } else if (sliderType == SLIDER_AUTO_DRAIN_ROTATION_SPEED) {
            updateSliderFromMouse(mouseX, 1.0, 10.0, sliderType);
        } else if (sliderType == SLIDER_TRIGGER_RANDOM_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.TRIGGER_BOT_MIN_RANDOM_DELAY_MS, ApexConfig.TRIGGER_BOT_MAX_RANDOM_DELAY_MS, sliderType);
        } else if (sliderType == SLIDER_PRESSURE_WEB_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.PRESSURE_WEB_MIN_DELAY_TICKS, ApexConfig.PRESSURE_WEB_MAX_DELAY_TICKS, sliderType);
        } else if (sliderType == SLIDER_PRESSURE_WEB_SWAP_SPEED) {
            updateSliderFromMouse(mouseX, ApexConfig.PRESSURE_WEB_MIN_SWAP_SPEED_TICKS, ApexConfig.PRESSURE_WEB_MAX_SWAP_SPEED_TICKS, sliderType);
        } else if (sliderType == SLIDER_STUN_SLAM_SWAP_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.STUN_SLAM_MIN_SWAP_DELAY_MS, ApexConfig.STUN_SLAM_MAX_SWAP_DELAY_MS, sliderType);
        } else if (sliderType == SLIDER_AUTO_JUMP_RESET_MISS_CHANCE) {
            updateSliderFromMouse(mouseX, 0.0, 100.0, sliderType);
        } else if (sliderType == SLIDER_AUTO_LUNGE_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.AUTO_LUNGE_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_MAX_DELAY_MS, sliderType);
        } else if (sliderType == SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY) {
            updateSliderFromMouse(mouseX, ApexConfig.AUTO_LUNGE_SWAP_BACK_MIN_DELAY_MS, ApexConfig.AUTO_LUNGE_SWAP_BACK_MAX_DELAY_MS, sliderType);
        }

        return true;
    }

    private void updateSliderFromMouse(double mouseX, double min, double max, int sliderType) {
        int panelX = getPanelX();

        int x = panelX + 16;
        int w = PANEL_WIDTH - 32;
        int trackX = x + 8;
        int trackW = w - 16;

        double normalized = (mouseX - trackX) / (double) trackW;
        if (normalized < 0.0) normalized = 0.0;
        if (normalized > 1.0) normalized = 1.0;

        double newValue = min + (max - min) * normalized;
        newValue = Math.round(newValue * 10.0) / 10.0;

        if (sliderType == SLIDER_AIM_SPEED) {
            ApexConfig.aimAssistSpeed = ApexConfig.clampAimAssistSpeed(newValue);
        } else if (sliderType == SLIDER_AIM_RANGE) {
            ApexConfig.aimAssistRange = ApexConfig.clampAimAssistRange(newValue);
        } else if (sliderType == SLIDER_SHIELD_DOUBLE_CLICK_DELAY) {
            ApexConfig.shieldStunDoubleClickDelayMs = ApexConfig.clampShieldStunDelayMs(newValue);
        } else if (sliderType == SLIDER_AUTO_DRAIN_RANGE) {
            ApexConfig.autoDrainRange = ApexConfig.clampAutoDrainRange(newValue);
        } else if (sliderType == SLIDER_AUTO_DRAIN_ROTATION_SPEED) {
            ApexConfig.autoDrainRotationSpeed = Math.max(1.0, Math.min(10.0, newValue));
        } else if (sliderType == SLIDER_TRIGGER_RANDOM_DELAY) {
            ApexConfig.triggerBotRandomDelayMs = ApexConfig.clampTriggerBotRandomDelayMs(newValue);
        } else if (sliderType == SLIDER_PRESSURE_WEB_DELAY) {
            ApexConfig.pressureWebDelayTicks = ApexConfig.clampPressureWebDelayTicks(newValue);
        } else if (sliderType == SLIDER_PRESSURE_WEB_SWAP_SPEED) {
            ApexConfig.pressureWebSwapSpeedTicks = ApexConfig.clampPressureWebSwapSpeedTicks(newValue);
        } else if (sliderType == SLIDER_STUN_SLAM_SWAP_DELAY) {
            ApexConfig.stunSlamSwapDelayMs = ApexConfig.clampStunSlamSwapDelayMs(newValue);
        } else if (sliderType == SLIDER_AUTO_JUMP_RESET_MISS_CHANCE) {
            ApexConfig.autoJumpResetMissChance = Math.max(0.0, Math.min(100.0, newValue));
        } else if (sliderType == SLIDER_AUTO_LUNGE_DELAY) {
            ApexConfig.autoLungeDelayMs = ApexConfig.clampAutoLungeDelayMs(newValue);
        } else if (sliderType == SLIDER_AUTO_LUNGE_SWAP_BACK_DELAY) {
            ApexConfig.autoLungeSwapBackDelayMs = ApexConfig.clampAutoLungeSwapBackDelayMs(newValue);
        }

        ConfigManager.save();
    }

    private boolean handleAimToggleClick(double mouseX, double mouseY, int index, boolean throughWallsToggle) {
        if (!isInside(mouseX, mouseY, getPanelX() + 16, getPanelY() + 40 + index * 28, PANEL_WIDTH - 32, 24)) {
            return false;
        }
        draggingSlider = SLIDER_NONE;
        if (throughWallsToggle) {
            ApexConfig.aimAssistThroughWalls = !ApexConfig.aimAssistThroughWalls;
        } else {
            ApexConfig.aimAssistVertical = !ApexConfig.aimAssistVertical;
        }
        ConfigManager.save();
        return true;
    }

    private boolean handleAutoDrainToggleClick(double mouseX, double mouseY, int index, int mode) {
        if (!isInside(mouseX, mouseY, getPanelX() + 16, getPanelY() + 40 + index * 28, PANEL_WIDTH - 32, 24)) {
            return false;
        }
        draggingSlider = SLIDER_NONE;
        if (mode == 0) ApexConfig.autoDrainWeb = !ApexConfig.autoDrainWeb;
        else if (mode == 1) ApexConfig.autoDrainBlock = !ApexConfig.autoDrainBlock;
        else if (mode == 2) ApexConfig.autoDrainBucket = !ApexConfig.autoDrainBucket;
        ConfigManager.save();
        return true;
    }

    private boolean handleTriggerToggleClick(double mouseX, double mouseY, int index, int mode) {
        if (!isInside(mouseX, mouseY, getPanelX() + 16, getPanelY() + 40 + index * 28, PANEL_WIDTH - 32, 24)) {
            return false;
        }
        draggingSlider = SLIDER_NONE;
        if (mode == 0) ApexConfig.triggerBotPlayersOnly = !ApexConfig.triggerBotPlayersOnly;
        else if (mode == 1) ApexConfig.triggerBotWeaponOnly = !ApexConfig.triggerBotWeaponOnly;
        else if (mode == 2) ApexConfig.triggerBotRequireVisible = !ApexConfig.triggerBotRequireVisible;
        else if (mode == 3) ApexConfig.triggerBotRequireCrosshair = !ApexConfig.triggerBotRequireCrosshair;
        else if (mode == 4) ApexConfig.triggerBotCritPriority = !ApexConfig.triggerBotCritPriority;
        ConfigManager.save();
        return true;
    }

    private boolean handlePressureWebToggleClick(double mouseX, double mouseY, int index) {
        if (!isInside(mouseX, mouseY, getPanelX() + 16, getPanelY() + 40 + index * 28, PANEL_WIDTH - 32, 24)) {
            return false;
        }
        draggingSlider = SLIDER_NONE;
        ApexConfig.pressureWebEnabled = !ApexConfig.pressureWebEnabled;
        ConfigManager.save();
        return true;
    }

    private boolean handleBindRowClick(double mouseX, double mouseY, int index) {
        if (!isInside(mouseX, mouseY, getPanelX() + 16, getPanelY() + 40 + index * 28, PANEL_WIDTH - 32, 24)) {
            return false;
        }
        draggingSlider = SLIDER_NONE;
        waitingForBind = true;
        return true;
    }

    // ===== MODULE TYPE CHECKS =====

    private boolean isAimAssist() {
        return module != null && module.getName().equalsIgnoreCase("Aim Assist");
    }

    private boolean isShieldStun() {
        return module != null && module.getName().equalsIgnoreCase("Shield Stun");
    }

    private boolean isAutoDrain() {
        return module != null && module.getName().equalsIgnoreCase("Auto Drain");
    }

    private boolean isTriggerbot() {
        return module != null && module.getName().equalsIgnoreCase("Triggerbot");
    }

    private boolean isPressureWeb() {
        return module != null && module.getName().equalsIgnoreCase("Pressure Web");
    }

    private boolean isStunSlam() {
        return module != null && module.getName().equalsIgnoreCase("Stun Slam");
    }

    private boolean isAutoJumpReset() {
        return module != null && module.getName().equalsIgnoreCase("Auto Jump Reset");
    }

    private boolean isAutoLunge() {
        return module != null && module.getName().equalsIgnoreCase("Auto Lunge");
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // ===== HELPERS =====

    private int getPanelX() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int getPanelY() {
        return (this.height - PANEL_HEIGHT) / 2;
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // ===== ROUNDED RECTANGLE DRAWING =====

    private void drawRoundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        int r = Math.min(radius, Math.min(width, height) / 2);

        // Main fill
        context.fill(x + r, y, x + width - r, y + height, color);
        context.fill(x, y + r, x + width, y + height - r, color);

        // Corner fills - draw arc
        for (int i = 0; i < r; i++) {
            int d = (int) Math.sqrt(r * r - i * i);
            // Top-left corner
            context.fill(x + r - d, y + i, x + r, y + i + 1, color);
            // Top-right corner
            context.fill(x + width - r, y + i, x + width - r + d, y + i + 1, color);
            // Bottom-left corner
            context.fill(x + r - d, y + height - 1 - i, x + r, y + height - i, color);
            // Bottom-right corner
            context.fill(x + width - r, y + height - 1 - i, x + width - r + d, y + height - i, color);
        }
    }
}

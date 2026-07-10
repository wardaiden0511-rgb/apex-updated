package com.example.apexclient;

import com.example.apexclient.config.ConfigManager;
import com.example.apexclient.input.KeyBindManager;
import com.example.apexclient.module.Module;
import com.example.apexclient.module.ModuleManager;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ApexScreen extends Screen {
    private static final int PANEL_WIDTH = 500;
    private static final int PANEL_HEIGHT = 320;
    private static final int SIDEBAR_WIDTH = 100;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int CORNER_RADIUS = 16;
    private static final int MODULE_ROW_HEIGHT = 24;
    private static final int MODULE_ROW_SPACING = 4;

    // ===== GLASSY COLOR PALETTE =====
    private static final int COLOR_GLASS_BG = 0xB015151A;
    private static final int COLOR_GLASS_DARK = 0x900A0A0E;
    private static final int COLOR_GLASS_HOVER = 0xB01E1A22;
    private static final int COLOR_GLASS_SELECTED = 0x90201A2A;
    private static final int COLOR_ACCENT = 0x80FF334D;
    private static final int COLOR_ACCENT_GLOW = 0x40FF334D;
    
    private static final int COLOR_TEXT = 0xFFF0F0F5;
    private static final int COLOR_TEXT_DIM = 0xFFB0B0C0;
    private static final int COLOR_TEXT_MUTED = 0xFF707080;
    
    private static final int COLOR_TOGGLE_ON = 0x804DFF88;
    private static final int COLOR_TOGGLE_OFF = 0x80FF334D;
    private static final int COLOR_SCROLLBAR = 0x60333333;
    private static final int COLOR_SCROLLBAR_HOVER = 0x80555555;

    private static final String[] CATEGORIES = {"Combat", "Utility", "Visual", "All"};
    private int selectedCategory = 0;
    private String searchQuery = "";
    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;

    public ApexScreen() {
        super(Text.of("Apex Client"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelX = getPanelX();
        int panelY = getPanelY();

        // Dark overlay background
        context.fill(0, 0, this.width, this.height, 0x90000000);

        // === GLASSY PANEL ===
        drawGlassyPanel(context, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);

        // === HEADER ===
        drawHeader(context, panelX, panelY, mouseX, mouseY);

        // === SIDEBAR ===
        drawSidebar(context, panelX, panelY, mouseX, mouseY);

        // === SEARCH BAR (only in All section) ===
        if (selectedCategory == 3) {
            drawSearchBar(context, panelX, panelY, mouseX, mouseY);
        }

        // === MODULE LIST ===
        drawModuleList(context, panelX, panelY, mouseX, mouseY);

        // === SCROLLBAR ===
        drawScrollbar(context, panelX, panelY, mouseX, mouseY);
    }

    private void drawGlassyPanel(DrawContext context, int x, int y, int w, int h) {
        // Subtle outer glow (accent color)
        for (int i = 3; i >= 1; i--) {
            int alpha = 6 - i * 2;
            int glowColor = (alpha << 24) | 0xFF334D;
            drawRoundedRect(context, x - i, y - i, w + i * 2, h + i * 2, CORNER_RADIUS + i, glowColor);
        }

        // Main glassy background
        drawRoundedRect(context, x, y, w, h, CORNER_RADIUS, COLOR_GLASS_BG);

        // Accent border (top edge highlight)
        drawRoundedRect(context, x, y, w, 2, CORNER_RADIUS, COLOR_ACCENT);

        // Subtle inner highlight
        drawRoundedRect(context, x + 1, y + 1, w - 2, h - 2, CORNER_RADIUS - 1, COLOR_GLASS_DARK);
    }

    private void drawRoundedRect(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        int r = Math.min(radius, Math.min(w, h) / 2);

        // Main fill
        context.fill(x + r, y, x + w - r, y + h, color);
        context.fill(x, y + r, x + w, y + h - r, color);

        // Corner fills - draw arc
        for (int i = 0; i < r; i++) {
            int d = (int) Math.sqrt(r * r - i * i);
            // Top-left corner
            context.fill(x + r - d, y + i, x + r, y + i + 1, color);
            // Top-right corner
            context.fill(x + w - r, y + i, x + w - r + d, y + i + 1, color);
            // Bottom-left corner
            context.fill(x + r - d, y + h - 1 - i, x + r, y + h - i, color);
            // Bottom-right corner
            context.fill(x + w - r, y + h - 1 - i, x + w - r + d, y + h - i, color);
        }
    }

    private void drawRoundedBorder(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        int r = Math.min(radius, Math.min(w, h) / 2);

        // Draw border by drawing the outline with 1px thickness
        for (int i = 0; i < r; i++) {
            int d = (int) Math.sqrt(r * r - i * i);
            // Top border
            context.fill(x + r - d, y + i, x + w - r + d, y + i + 1, color);
            // Bottom border
            context.fill(x + r - d, y + h - 1 - i, x + w - r + d, y + h - i, color);
            // Left border
            context.fill(x + i, y + r - d, x + i + 1, y + h - r + d, color);
            // Right border
            context.fill(x + w - 1 - i, y + r - d, x + w - i, y + h - r + d, color);
        }

        // Draw corner arcs
        for (int i = 0; i < r; i++) {
            int d = (int) Math.sqrt(r * r - i * i);
            // Top-left corner
            context.fill(x + r - d, y + i, x + r, y + i + 1, color);
            // Top-right corner
            context.fill(x + w - r, y + i, x + w - r + d, y + i + 1, color);
            // Bottom-left corner
            context.fill(x + r - d, y + h - 1 - i, x + r, y + h - i, color);
            // Bottom-right corner
            context.fill(x + w - r, y + h - 1 - i, x + w - r + d, y + h - i, color);
        }
    }

    private void drawHeader(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        int headerY = panelY + 8;
        context.drawText(this.textRenderer, "APEX", panelX + 16, headerY, COLOR_TEXT, false);

        // Done button (glassy pill)
        int doneX = panelX + PANEL_WIDTH - 50;
        int doneY = panelY + 6;
        boolean doneHovered = isInside(mouseX, mouseY, doneX, doneY, 40, 20);

        int doneBg = doneHovered ? COLOR_GLASS_HOVER : COLOR_GLASS_DARK;
        drawRoundedRect(context, doneX, doneY, 40, 20, 10, doneBg);
        context.drawText(this.textRenderer, "✕", doneX + 15, doneY + 5, COLOR_TEXT, false);
    }

    private void drawSidebar(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        int sidebarX = panelX + 8;
        int sidebarY = panelY + 36;

        // Category buttons
        int catY = sidebarY + 8;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * 26;
            boolean isSelected = i == selectedCategory;
            boolean isHovered = isInside(mouseX, mouseY, sidebarX, y, SIDEBAR_WIDTH - 16, 22);

            // Background
            if (isSelected) {
                drawRoundedRect(context, sidebarX, y, SIDEBAR_WIDTH - 16, 22, 8, COLOR_GLASS_SELECTED);
            } else if (isHovered) {
                drawRoundedRect(context, sidebarX, y, SIDEBAR_WIDTH - 16, 22, 8, COLOR_GLASS_HOVER);
            }

            // Accent indicator
            if (isSelected) {
                context.fill(sidebarX + 2, y + 6, sidebarX + 4, y + 16, COLOR_ACCENT);
            }

            // Text
            int textColor = isSelected ? COLOR_TEXT : (isHovered ? COLOR_TEXT_DIM : COLOR_TEXT_MUTED);
            context.drawText(this.textRenderer, CATEGORIES[i], sidebarX + 8, y + 7, textColor, false);
        }
    }

    private void drawSearchBar(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        int searchX = panelX + SIDEBAR_WIDTH + 12;
        int searchY = panelY + 36;
        int searchW = PANEL_WIDTH - SIDEBAR_WIDTH - 24 - SCROLLBAR_WIDTH;

        boolean isHovered = isInside(mouseX, mouseY, searchX, searchY, searchW, 22);

        int searchBg = isHovered ? COLOR_GLASS_HOVER : COLOR_GLASS_DARK;
        drawRoundedRect(context, searchX, searchY, searchW, 22, 6, searchBg);

        String displayText = searchQuery.isEmpty() ? "Search..." : searchQuery;
        int textColor = searchQuery.isEmpty() ? COLOR_TEXT_MUTED : COLOR_TEXT;
        context.drawText(this.textRenderer, displayText, searchX + 8, searchY + 7, textColor, false);
    }


    private void drawModuleList(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        List<Module> modules = getFilteredModules();

        int contentX = panelX + SIDEBAR_WIDTH + 12;
        int startY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
        int contentWidth = PANEL_WIDTH - SIDEBAR_WIDTH - 24 - SCROLLBAR_WIDTH;
        int rowH = MODULE_ROW_HEIGHT;
        int rowSpacing = MODULE_ROW_SPACING;

        int availableHeight = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);
        int totalHeight = modules.size() * (rowH + rowSpacing);
        int maxScroll = Math.max(0, totalHeight - availableHeight);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        context.enableScissor(contentX, startY, contentX + contentWidth, startY + availableHeight);

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int y = startY + i * (rowH + rowSpacing) - scrollOffset;

            if (y + rowH < startY || y > startY + availableHeight) {
                continue;
            }

            boolean enabled = module.isEnabled();
            int rowW = contentWidth;
            boolean rowHover = isInside(mouseX, mouseY, contentX, y, rowW, rowH);

            int bgColor = rowHover ? COLOR_GLASS_HOVER : COLOR_GLASS_DARK;
            drawRoundedRect(context, contentX, y, rowW, rowH, 12, bgColor);

            if (enabled) {
                drawRoundedRect(context, contentX + 1, y + 5, 2, rowH - 10, 1, COLOR_TOGGLE_ON);
            }

            context.drawText(this.textRenderer, module.getName(), contentX + 8, y + 7, COLOR_TEXT, false);

            int toggleX = contentX + rowW - 32;
            int toggleColor = enabled ? COLOR_TOGGLE_ON : COLOR_TOGGLE_OFF;
            drawRoundedRect(context, toggleX, y + 6, 24, 12, 6, toggleColor);
        }

        context.disableScissor();
    }

    private void drawScrollbar(DrawContext context, int panelX, int panelY, int mouseX, int mouseY) {
        List<Module> modules = getFilteredModules();

        int scrollbarX = panelX + PANEL_WIDTH - SCROLLBAR_WIDTH - 6;
        int scrollbarY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
        int scrollbarH = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);

        int totalHeight = modules.size() * (MODULE_ROW_HEIGHT + MODULE_ROW_SPACING);
        int availableHeight = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);
        int maxScroll = Math.max(0, totalHeight - availableHeight);

        if (maxScroll <= 0) {
            return;
        }

        float scrollPercent = (float) scrollOffset / maxScroll;
        int thumbH = Math.max(16, (int) (scrollbarH * ((float) availableHeight / totalHeight)));
        int thumbY = scrollbarY + (int) (scrollPercent * (scrollbarH - thumbH));

        boolean thumbHovered = isInside(mouseX, mouseY, scrollbarX, thumbY, SCROLLBAR_WIDTH, thumbH);

        // Scrollbar background (subtle)
        drawRoundedRect(context, scrollbarX, scrollbarY, SCROLLBAR_WIDTH, scrollbarH, 3, COLOR_SCROLLBAR);

        // Scrollbar thumb (rounded)
        int thumbColor = isDraggingScrollbar || thumbHovered ? COLOR_SCROLLBAR_HOVER : COLOR_SCROLLBAR;
        drawRoundedRect(context, scrollbarX, thumbY, SCROLLBAR_WIDTH, thumbH, 3, thumbColor);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        int panelX = getPanelX();
        int panelY = getPanelY();

        // Done button
        if (isInside(mouseX, mouseY, panelX + PANEL_WIDTH - 50, panelY + 6, 40, 20)) {
            if (this.client != null) {
                this.client.setScreen(null);
            }
            return true;
        }

        // Category clicks
        int sidebarX = panelX + 8;
        int sidebarY = panelY + 36;
        int catY = sidebarY + 8;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * 26;
            if (isInside(mouseX, mouseY, sidebarX, y, SIDEBAR_WIDTH - 16, 22)) {
                selectedCategory = i;
                searchQuery = "";
                scrollOffset = 0;
                return true;
            }
        }

        // Search bar click (only in All section)
        if (selectedCategory == 3) {
            int searchX = panelX + SIDEBAR_WIDTH + 12;
            int searchY = panelY + 36;
            int searchW = PANEL_WIDTH - SIDEBAR_WIDTH - 24 - SCROLLBAR_WIDTH;
            if (isInside(mouseX, mouseY, searchX, searchY, searchW, 22)) {
                return true;
            }
        }

        // Scrollbar drag
        List<Module> modules = getFilteredModules();
        int scrollbarX = panelX + PANEL_WIDTH - SCROLLBAR_WIDTH - 6;
        int scrollbarY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
        int scrollbarH = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);

        int totalHeight = modules.size() * (MODULE_ROW_HEIGHT + MODULE_ROW_SPACING);
        int availableHeight = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);
        int maxScroll = Math.max(0, totalHeight - availableHeight);

        if (maxScroll > 0 && isInside(mouseX, mouseY, scrollbarX, scrollbarY, SCROLLBAR_WIDTH, scrollbarH)) {
            float scrollPercent = (float) scrollOffset / maxScroll;
            int thumbH = Math.max(16, (int) (scrollbarH * ((float) availableHeight / totalHeight)));
            int thumbY = scrollbarY + (int) (scrollPercent * (scrollbarH - thumbH));

            if (isInside(mouseX, mouseY, scrollbarX, thumbY, SCROLLBAR_WIDTH, thumbH)) {
                isDraggingScrollbar = true;
                return true;
            }
        }

        // Module clicks
        int contentX = panelX + SIDEBAR_WIDTH + 12;
        int startY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
        int contentWidth = PANEL_WIDTH - SIDEBAR_WIDTH - 24 - SCROLLBAR_WIDTH;
        int rowH = MODULE_ROW_HEIGHT;
        int rowSpacing = MODULE_ROW_SPACING;

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int y = startY + i * (rowH + rowSpacing) - scrollOffset;

            if (y + rowH < startY || y > startY + PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0)) {
                continue;
            }

            // Toggle module (left click on module row)
            if (button == 0 && isInside(mouseX, mouseY, contentX, y, contentWidth, rowH)) {
                module.setEnabled(!module.isEnabled());
                ConfigManager.save();
                return true;
            }

            // Config (right click on module)
            if (button == 1 && isInside(mouseX, mouseY, contentX, y, contentWidth, rowH)) {
                if (this.client != null) {
                    this.client.setScreen(new com.example.apexclient.gui.ModuleConfigScreen(module));
                }
                return true;
            }
        }

        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int panelX = getPanelX();
        int panelY = getPanelY();
        int contentX = panelX + SIDEBAR_WIDTH + 12;
        int startY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
        int contentWidth = PANEL_WIDTH - SIDEBAR_WIDTH - 24 - SCROLLBAR_WIDTH;
        int availableHeight = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);

        // Only scroll if mouse is over the module list
        if (isInside(mouseX, mouseY, contentX, startY, contentWidth, availableHeight)) {
            scrollOffset -= (int) (vertical * 8);

            List<Module> modules = getFilteredModules();
            int totalHeight = modules.size() * (MODULE_ROW_HEIGHT + MODULE_ROW_SPACING);
            int maxScroll = Math.max(0, totalHeight - availableHeight);
            scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingScrollbar && button == 0) {
            List<Module> modules = getFilteredModules();
            int panelY = getPanelY();
            int scrollbarY = panelY + 36 + (selectedCategory == 3 ? 28 : 0);
            int scrollbarH = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);

            int totalHeight = modules.size() * (MODULE_ROW_HEIGHT + MODULE_ROW_SPACING);
            int availableHeight = PANEL_HEIGHT - 48 - (selectedCategory == 3 ? 28 : 0);
            int maxScroll = Math.max(0, totalHeight - availableHeight);

            if (maxScroll > 0) {
                int thumbH = Math.max(16, (int) (scrollbarH * ((float) availableHeight / totalHeight)));
                float dragPercent = (float) (mouseY - scrollbarY) / (scrollbarH - thumbH);
                scrollOffset = (int) (dragPercent * maxScroll);
                scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
            }
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isDraggingScrollbar = false;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (this.client != null) {
                this.client.setScreen(null);
            }
            return true;
        }
        // Handle search input when in All section
        if (selectedCategory == 3) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) {
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                    scrollOffset = 0;
                }
                return true;
            }
        }
        return super.keyPressed(input);
    }

    // Keep charTyped as a non-override fallback for older API compat
    public boolean charTyped(char chr, int modifiers) {
        if (selectedCategory == 3) {
            if (chr >= 32 && chr <= 126) {
                if (searchQuery.length() < 32) {
                    searchQuery += chr;
                    scrollOffset = 0;
                }
                return true;
            }
        }
        return false;
    }

    private List<Module> getFilteredModules() {
        List<Module> filtered = new ArrayList<>();

        for (Module module : ModuleManager.getModules()) {
            // Filter by category
            String category = CATEGORIES[selectedCategory];
            if (!category.equals("All")) {
                if (!module.getCategory().equalsIgnoreCase(category)) {
                    continue;
                }
            }

            // Filter by search query (only in All section)
            if (selectedCategory == 3 && !searchQuery.isEmpty()) {
                if (!module.getName().toLowerCase().contains(searchQuery.toLowerCase())) {
                    continue;
                }
            }

            filtered.add(module);
        }

        return filtered;
    }

    private boolean isInside(double x, double y, double bx, double by, double bw, double bh) {
        return x >= bx && x < bx + bw && y >= by && y < by + bh;
    }

    private int getPanelX() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int getPanelY() {
        return (this.height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

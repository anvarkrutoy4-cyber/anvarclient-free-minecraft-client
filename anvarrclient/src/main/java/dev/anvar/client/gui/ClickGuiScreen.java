package dev.anvar.client.gui;

import dev.anvar.client.AnvarClient;
import dev.anvar.client.config.ConfigManager;
import dev.anvar.client.module.Category;
import dev.anvar.client.module.Module;
import dev.anvar.client.module.ModuleManager;
import dev.anvar.client.module.impl.misc.ClickGuiModule;
import dev.anvar.client.setting.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

public class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 126;
    private static final int HEADER_HEIGHT = 24;
    private static final int MODULE_HEIGHT = 20;
    private static final int SETTING_HEIGHT = 18;

    private Category draggingCategory = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    private NumberSetting draggingSlider = null;
    private int sliderX = 0;
    private int sliderWidth = 100;

    private Module bindingModule = null;
    private String searchQuery = "";
    private boolean searchFocused = false;

    public ClickGuiScreen() {
        super(Text.literal("Anvar ClickGUI"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        ClickGuiModule guiMod = AnvarClient.getInstance().getModuleManager().getModule(ClickGuiModule.class);
        if (guiMod == null || guiMod.darkBackdrop.isEnabled()) {
            context.fill(0, 0, this.width, this.height, 0x88080A12);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);

        ModuleManager mm = AnvarClient.getInstance().getModuleManager();
        ConfigManager cm = AnvarClient.getInstance().getConfigManager();
        ClickGuiModule guiMod = mm.getModule(ClickGuiModule.class);
        int c1 = guiMod != null ? guiMod.getAccentStart() : 0xFF8B5CF6;
        int c2 = guiMod != null ? guiMod.getAccentEnd() : 0xFF38BDF8;

        int searchW = 210, searchH = 22;
        int searchX = (this.width - searchW) / 2;
        int searchY = 12;
        RenderUtils.drawSoftShadow(ctx, searchX, searchY, searchW, searchH, 6, 3);
        RenderUtils.drawRoundedRect(ctx, searchX, searchY, searchW, searchH, 6, 0xE612141E);
        if (searchFocused) {
            RenderUtils.drawHorizontalGradient(ctx, searchX + 6, searchY + searchH - 2, searchW - 12, 2, c1, c2);
        }
        String searchDisplay = searchQuery.isEmpty() && !searchFocused ? "Search Anvar Client..." : searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        int searchTextColor = searchQuery.isEmpty() && !searchFocused ? 0xFF6B7280 : 0xFFF3F4F6;
        ctx.drawText(this.textRenderer, searchDisplay, searchX + 10, searchY + 7, searchTextColor, true);

        if (draggingSlider != null) {
            double pct = Math.max(0.0, Math.min(1.0, (double) (mouseX - sliderX) / sliderWidth));
            double val = draggingSlider.getMin() + pct * (draggingSlider.getMax() - draggingSlider.getMin());
            draggingSlider.setValue(val);
        }

        String query = searchQuery.toLowerCase(Locale.ROOT).trim();
        for (Category cat : Category.values()) {
            int[] pos = cm.getPanelPos(cat);
            int px = pos[0];
            int py = pos[1];

            List<Module> modules = mm.getByCategory(cat).stream()
                .filter(m -> query.isEmpty() || m.getName().toLowerCase(Locale.ROOT).contains(query))
                .toList();

            int bodyHeight = 6;
            for (Module m : modules) {
                bodyHeight += MODULE_HEIGHT + 3;
                if (m.isExpanded()) {
                    for (Setting<?> s : m.getSettings()) {
                        if (s.isVisible()) bodyHeight += SETTING_HEIGHT + 2;
                    }
                    bodyHeight += SETTING_HEIGHT + 4;
                }
            }
            if (modules.isEmpty()) bodyHeight = 26;
            int totalH = HEADER_HEIGHT + bodyHeight;

            RenderUtils.drawSoftShadow(ctx, px, py, PANEL_WIDTH, totalH, 7, 4);
            RenderUtils.drawRoundedRect(ctx, px, py, PANEL_WIDTH, totalH, 7, 0xE811131C);
            RenderUtils.drawRoundedRect(ctx, px, py, PANEL_WIDTH, HEADER_HEIGHT, 7, 0xFF171A26);
            RenderUtils.drawHorizontalGradient(ctx, px + 6, py, PANEL_WIDTH - 12, 2, c1, c2);
            ctx.drawText(this.textRenderer, cat.getIcon() + " " + cat.getLabel(), px + 9, py + 8, 0xFFF9FAFB, true);

            String countStr = String.valueOf(modules.size());
            ctx.drawText(this.textRenderer, countStr, px + PANEL_WIDTH - this.textRenderer.getWidth(countStr) - 9, py + 8, 0xFF9CA3AF, true);

            if (modules.isEmpty()) {
                ctx.drawText(this.textRenderer, "No modules", px + 10, py + HEADER_HEIGHT + 8, 0xFF6B7280, true);
                continue;
            }

            int curY = py + HEADER_HEIGHT + 4;
            for (Module m : modules) {
                m.updateAnimation(delta);
                boolean hovered = isInside(mouseX, mouseY, px + 4, curY, PANEL_WIDTH - 8, MODULE_HEIGHT);
                int cardColor = m.isEnabled()
                    ? RenderUtils.lerpColor(0xFF1B1F2E, RenderUtils.withAlpha(c1, 210), Math.max(0.35f, m.getToggleAnimation()))
                    : (hovered ? 0xFF202536 : 0xFF171A26);

                RenderUtils.drawRoundedRect(ctx, px + 4, curY, PANEL_WIDTH - 8, MODULE_HEIGHT, 5, cardColor);
                ctx.drawText(this.textRenderer, m.getName(), px + 10, curY + 6, m.isEnabled() ? 0xFFFFFFFF : 0xFFD1D5DB, true);
                ctx.drawText(this.textRenderer, m.isExpanded() ? "▾" : "▸", px + PANEL_WIDTH - 16, curY + 6, 0xFF9CA3AF, true);

                curY += MODULE_HEIGHT + 3;

                if (m.isExpanded()) {
                    for (Setting<?> s : m.getSettings()) {
                        if (!s.isVisible()) continue;
                        renderSetting(ctx, s, px + 6, curY, PANEL_WIDTH - 12, c1, c2);
                        curY += SETTING_HEIGHT + 2;
                    }
                    RenderUtils.drawRoundedRect(ctx, px + 6, curY, PANEL_WIDTH - 12, SETTING_HEIGHT, 4, 0xFF141722);
                    String keyName = (bindingModule == m) ? "Press key..." : getKeyName(m.getKeyCode());
                    ctx.drawText(this.textRenderer, "Bind: " + keyName, px + 11, curY + 5, bindingModule == m ? c2 : 0xFF9CA3AF, true);
                    curY += SETTING_HEIGHT + 4;
                }
            }
        }

        int barW = 240, barH = 22;
        int barX = (this.width - barW) / 2;
        int barY = this.height - 32;
        RenderUtils.drawSoftShadow(ctx, barX, barY, barW, barH, 6, 3);
        RenderUtils.drawRoundedRect(ctx, barX, barY, barW, barH, 6, 0xE612141E);

        drawFooterButton(ctx, barX + 6, barY + 3, 72, 16, "Save Config", mouseX, mouseY, c1);
        drawFooterButton(ctx, barX + 84, barY + 3, 72, 16, "Load Config", mouseX, mouseY, c1);
        drawFooterButton(ctx, barX + 162, barY + 3, 72, 16, "Reset GUI", mouseX, mouseY, c1);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawFooterButton(DrawContext ctx, int x, int y, int w, int h, String text, int mouseX, int mouseY, int accent) {
        boolean hover = isInside(mouseX, mouseY, x, y, w, h);
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 4, hover ? RenderUtils.withAlpha(accent, 180) : 0xFF1C2030);
        ctx.drawText(this.textRenderer, text, x + (w - this.textRenderer.getWidth(text)) / 2, y + 4, 0xFFF3F4F6, true);
    }

    private void renderSetting(DrawContext ctx, Setting<?> s, int x, int y, int w, int c1, int c2) {
        RenderUtils.drawRoundedRect(ctx, x, y, w, SETTING_HEIGHT, 4, 0xFF141722);

        if (s instanceof BooleanSetting bs) {
            ctx.drawText(this.textRenderer, bs.getName(), x + 5, y + 5, 0xFFD1D5DB, true);
            int pillW = 20, pillH = 10;
            int pillX = x + w - pillW - 5;
            int pillY = y + 4;
            RenderUtils.drawRoundedRect(ctx, pillX, pillY, pillW, pillH, 5, bs.isEnabled() ? c1 : 0xFF2B3042);
            int knobX = bs.isEnabled() ? pillX + pillW - 9 : pillX + 1;
            RenderUtils.drawRoundedRect(ctx, knobX, pillY + 1, 8, 8, 4, 0xFFFFFFFF);
        } else if (s instanceof NumberSetting ns) {
            String valStr = ns.getStep() >= 1.0 ? String.valueOf(ns.getInt()) : String.format(Locale.ROOT, "%.1f", ns.getValue());
            ctx.drawText(this.textRenderer, ns.getName(), x + 5, y + 2, 0xFFD1D5DB, true);
            ctx.drawText(this.textRenderer, valStr, x + w - this.textRenderer.getWidth(valStr) - 5, y + 2, c2, true);

            int barX = x + 5, barY = y + 13, barW = w - 10;
            RenderUtils.drawRoundedRect(ctx, barX, barY, barW, 3, 1, 0xFF282D3E);
            double pct = (ns.getValue() - ns.getMin()) / Math.max(0.0001, ns.getMax() - ns.getMin());
            int fillW = Math.max(2, (int) Math.round(barW * pct));
            RenderUtils.drawHorizontalGradient(ctx, barX, barY, fillW, 3, c1, c2);
        } else if (s instanceof ModeSetting ms) {
            ctx.drawText(this.textRenderer, ms.getName(), x + 5, y + 5, 0xFFD1D5DB, true);
            String val = ms.getValue();
            ctx.drawText(this.textRenderer, val, x + w - this.textRenderer.getWidth(val) - 5, y + 5, c2, true);
        } else if (s instanceof ColorSetting cs) {
            ctx.drawText(this.textRenderer, cs.getName(), x + 5, y + 5, 0xFFD1D5DB, true);
            RenderUtils.drawRoundedRect(ctx, x + w - 19, y + 4, 14, 10, 3, cs.getValue());
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        int searchW = 210, searchH = 22;
        int searchX = (this.width - searchW) / 2;
        int searchY = 12;
        searchFocused = isInside(mouseX, mouseY, searchX, searchY, searchW, searchH);

        int barW = 240, barH = 22;
        int barX = (this.width - barW) / 2;
        int barY = this.height - 32;
        ConfigManager cm = AnvarClient.getInstance().getConfigManager();
        ModuleManager mm = AnvarClient.getInstance().getModuleManager();
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (isInside(mouseX, mouseY, barX + 6, barY + 3, 72, 16)) { cm.save(mm); return true; }
            if (isInside(mouseX, mouseY, barX + 84, barY + 3, 72, 16)) { cm.load(mm); return true; }
            if (isInside(mouseX, mouseY, barX + 162, barY + 3, 72, 16)) { cm.initDefaultPanels(); return true; }
        }

        String query = searchQuery.toLowerCase(Locale.ROOT).trim();
        for (Category cat : Category.values()) {
            int[] pos = cm.getPanelPos(cat);
            int px = pos[0], py = pos[1];

            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && isInside(mouseX, mouseY, px, py, PANEL_WIDTH, HEADER_HEIGHT)) {
                draggingCategory = cat;
                dragOffsetX = (int) mouseX - px;
                dragOffsetY = (int) mouseY - py;
                return true;
            }

            List<Module> modules = mm.getByCategory(cat).stream()
                .filter(m -> query.isEmpty() || m.getName().toLowerCase(Locale.ROOT).contains(query))
                .toList();

            int curY = py + HEADER_HEIGHT + 4;
            for (Module m : modules) {
                if (isInside(mouseX, mouseY, px + 4, curY, PANEL_WIDTH - 8, MODULE_HEIGHT)) {
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) m.toggle();
                    else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) m.setExpanded(!m.isExpanded());
                    else if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) bindingModule = m;
                    return true;
                }
                curY += MODULE_HEIGHT + 3;

                if (m.isExpanded()) {
                    for (Setting<?> s : m.getSettings()) {
                        if (!s.isVisible()) continue;
                        if (isInside(mouseX, mouseY, px + 6, curY, PANEL_WIDTH - 12, SETTING_HEIGHT)) {
                            if (s instanceof BooleanSetting bs && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) bs.toggle();
                            else if (s instanceof NumberSetting ns && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                                draggingSlider = ns;
                                sliderX = px + 11;
                                sliderWidth = PANEL_WIDTH - 22;
                            } else if (s instanceof ModeSetting ms) {
                                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) ms.cycleForward();
                                else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) ms.cycleBackward();
                            } else if (s instanceof ColorSetting cs && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                                cs.cyclePreset();
                            }
                            return true;
                        }
                        curY += SETTING_HEIGHT + 2;
                    }
                    if (isInside(mouseX, mouseY, px + 6, curY, PANEL_WIDTH - 12, SETTING_HEIGHT)) {
                        bindingModule = (bindingModule == m) ? null : m;
                        return true;
                    }
                    curY += SETTING_HEIGHT + 4;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingCategory != null) {
            AnvarClient.getInstance().getConfigManager().setPanelPos(
                draggingCategory, (int) click.x() - dragOffsetX, (int) click.y() - dragOffsetY
            );
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingCategory = null;
        draggingSlider = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (bindingModule != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                bindingModule.setKeyCode(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                bindingModule.setKeyCode(keyCode);
            }
            bindingModule = null;
            return true;
        }

        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchFocused = false;
                searchQuery = "";
                return true;
            }
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searchFocused && input.isValidChar()) {
            searchQuery += input.asString();
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public void close() {
        AnvarClient.getInstance().getConfigManager().save(AnvarClient.getInstance().getModuleManager());
        super.close();
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String getKeyName(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN) return "None";
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        if (name != null) return name.toUpperCase(Locale.ROOT);
        return switch (keyCode) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            default -> "KEY_" + keyCode;
        };
    }
}

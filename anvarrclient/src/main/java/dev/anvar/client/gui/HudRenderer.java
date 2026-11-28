package dev.anvar.client.gui;

import dev.anvar.client.AnvarClient;
import dev.anvar.client.module.Category;
import dev.anvar.client.module.Module;
import dev.anvar.client.module.ModuleManager;
import dev.anvar.client.module.impl.combat.*;
import dev.anvar.client.module.impl.hud.*;
import dev.anvar.client.module.impl.misc.ClickGuiModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class HudRenderer {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private final List<Long> leftClicks = new ArrayList<>();
    private final List<Long> rightClicks = new ArrayList<>();
    private boolean wasLeftDown = false;
    private boolean wasRightDown = false;

    public void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (mc.player == null || mc.options.hudHidden) return;
        if (mc.getDebugHud().shouldShowDebugHud()) return;

        ModuleManager mm = AnvarClient.getInstance().getModuleManager();
        ClickGuiModule guiMod = mm.getModule(ClickGuiModule.class);
        int accentStart = guiMod != null ? guiMod.getAccentStart() : 0xFF8B5CF6;
        int accentEnd = guiMod != null ? guiMod.getAccentEnd() : 0xFF38BDF8;

        TextRenderer tr = mc.textRenderer;
        int screenW = ctx.getScaledWindowWidth();
        int screenH = ctx.getScaledWindowHeight();

        LowHealthAlertModule lowHp = mm.getModule(LowHealthAlertModule.class);
        if (lowHp != null && lowHp.isEnabled()) {
            renderLowHealth(ctx, lowHp, screenW, screenH);
        }

        WatermarkModule watermark = mm.getModule(WatermarkModule.class);
        if (watermark != null && watermark.isEnabled()) {
            renderWatermark(ctx, tr, watermark, accentStart, accentEnd);
        }

        ArrayListModule arrayList = mm.getModule(ArrayListModule.class);
        if (arrayList != null && arrayList.isEnabled()) {
            renderArrayList(ctx, tr, mm, arrayList, screenW, accentStart, accentEnd);
        }

        CoordsHUDModule coords = mm.getModule(CoordsHUDModule.class);
        if (coords != null && coords.isEnabled()) {
            renderCoords(ctx, tr, coords, accentStart, accentEnd);
        }

        KeystrokesModule keystrokes = mm.getModule(KeystrokesModule.class);
        if (keystrokes != null && keystrokes.isEnabled()) {
            renderKeystrokes(ctx, tr, keystrokes, accentStart, accentEnd);
        }

        ArmorHUDModule armor = mm.getModule(ArmorHUDModule.class);
        if (armor != null && armor.isEnabled()) {
            renderArmor(ctx, tr, armor, screenW, screenH);
        }

        PotionHUDModule potionHud = mm.getModule(PotionHUDModule.class);
        if (potionHud != null && potionHud.isEnabled()) {
            renderPotions(ctx, tr, potionHud, accentStart, accentEnd);
        }

        TargetHUDModule targetHud = mm.getModule(TargetHUDModule.class);
        if (targetHud != null && targetHud.isEnabled()) {
            renderTargetHud(ctx, tr, targetHud, accentStart, accentEnd);
        }

        ReachDisplayModule reach = mm.getModule(ReachDisplayModule.class);
        if (reach != null && reach.isEnabled()) {
            renderPill(ctx, tr, reach.posX.getInt(), reach.posY.getInt(),
                String.format(Locale.ROOT, "Reach: %.2f blocks", reach.getLastReach()), accentStart, accentEnd);
        }

        ComboCounterModule combo = mm.getModule(ComboCounterModule.class);
        if (combo != null && combo.isEnabled()) {
            renderPill(ctx, tr, combo.posX.getInt(), combo.posY.getInt(),
                "Combo: " + combo.getCombo() + "x", accentStart, accentEnd);
        }

        TotemCounterModule totem = mm.getModule(TotemCounterModule.class);
        if (totem != null && totem.isEnabled()) {
            renderPill(ctx, tr, totem.posX.getInt(), totem.posY.getInt(),
                "Totems: " + totem.getTotemCount(), accentStart, accentEnd);
        }

        AttackCooldownModule attackBar = mm.getModule(AttackCooldownModule.class);
        if (attackBar != null && attackBar.isEnabled()) {
            renderAttackBar(ctx, attackBar, screenW, screenH, accentStart, accentEnd);
        }
    }

    private void renderLowHealth(DrawContext ctx, LowHealthAlertModule mod, int screenW, int screenH) {
        if (mc.player == null) return;
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (hp >= mod.threshold.getFloat()) return;
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0);
        int alpha = (int) (35 + pulse * 55);
        int edge = RenderUtils.withAlpha(0xEF4444, alpha);
        int thickness = 6;
        ctx.fill(0, 0, screenW, thickness, edge);
        ctx.fill(0, screenH - thickness, screenW, screenH, edge);
        ctx.fill(0, thickness, thickness, screenH - thickness, edge);
        ctx.fill(screenW - thickness, thickness, screenW, screenH - thickness, edge);
    }

    private void renderWatermark(DrawContext ctx, TextRenderer tr, WatermarkModule mod, int c1, int c2) {
        StringBuilder sb = new StringBuilder("ANVAR CLIENT");
        if (mod.showFps.isEnabled()) {
            sb.append("  |  ").append(mc.getCurrentFps()).append(" FPS");
        }
        if (mod.showPing.isEnabled() && mc.getNetworkHandler() != null && mc.player != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            int ping = entry != null ? entry.getLatency() : 0;
            sb.append("  |  ").append(ping).append(" ms");
        }
        if (mod.showServer.isEnabled()) {
            String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Singleplayer";
            sb.append("  |  ").append(server);
        }

        String text = sb.toString();
        int padX = 8;
        int w = tr.getWidth(text) + padX * 2;
        int h = 18;
        int x = 10;
        int y = 10;

        RenderUtils.drawSoftShadow(ctx, x, y, w, h, 5, 3);
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 5, 0xCC11131A);
        if (!mod.style.is("Minimal")) {
            RenderUtils.drawHorizontalGradient(ctx, x + 4, y, w - 8, 2, c1, c2);
        }
        ctx.drawText(tr, text, x + padX, y + 5, 0xFFF3F4F6, true);
    }

    private void renderArrayList(DrawContext ctx, TextRenderer tr, ModuleManager mm, ArrayListModule mod, int screenW, int c1, int c2) {
        List<Module> active = new ArrayList<>();
        for (Module m : mm.getModules()) {
            if (!m.isEnabled()) continue;
            if (mod.hideHudModules.isEnabled() && m.getCategory() == Category.HUD) continue;
            active.add(m);
        }

        Comparator<Module> comparator = mod.sortMode.is("Length")
            ? Comparator.comparingInt((Module m) -> tr.getWidth(formatModuleName(m, mod))).reversed()
            : Comparator.comparing(Module::getName);
        active.sort(comparator);

        int y = 10;
        int idx = 0;
        for (Module m : active) {
            String label = formatModuleName(m, mod);
            int textW = tr.getWidth(label);
            int boxW = textW + 12;
            int boxH = 14;
            int x = screenW - boxW - 10;

            int accent = RenderUtils.animatedGradient(c1, c2, idx);
            RenderUtils.drawRoundedRect(ctx, x, y, boxW, boxH, 3, 0xB8101219);
            if (mod.accentBar.isEnabled()) {
                ctx.fill(x + boxW - 2, y + 1, x + boxW, y + boxH - 1, accent);
            }
            ctx.drawText(tr, m.getName(), x + 5, y + 3, accent, true);
            String suffix = m.getDisplaySuffix();
            if (mod.showSuffix.isEnabled() && suffix != null && !suffix.isEmpty()) {
                int nameW = tr.getWidth(m.getName());
                ctx.drawText(tr, " " + suffix, x + 5 + nameW, y + 3, 0xFF9CA3AF, true);
            }
            y += boxH + 2;
            idx++;
        }
    }

    private String formatModuleName(Module m, ArrayListModule mod) {
        String suffix = m.getDisplaySuffix();
        if (mod.showSuffix.isEnabled() && suffix != null && !suffix.isEmpty()) {
            return m.getName() + " " + suffix;
        }
        return m.getName();
    }

    private void renderCoords(DrawContext ctx, TextRenderer tr, CoordsHUDModule mod, int c1, int c2) {
        if (mc.player == null || mc.world == null) return;
        int x = mod.posX.getInt();
        int y = mod.posY.getInt();

        int px = (int) Math.floor(mc.player.getX());
        int py = (int) Math.floor(mc.player.getY());
        int pz = (int) Math.floor(mc.player.getZ());

        String main = String.format("XYZ: %d, %d, %d", px, py, pz);
        if (mod.showDirection.isEnabled()) {
            Direction dir = mc.player.getHorizontalFacing();
            main += " [" + dir.getName().toUpperCase(Locale.ROOT) + "]";
        }

        String sub = null;
        if (mod.showNether.isEnabled()) {
            boolean isNether = mc.world.getRegistryKey() == World.NETHER;
            int nx = isNether ? px * 8 : px / 8;
            int nz = isNether ? pz * 8 : pz / 8;
            sub = (isNether ? "Overworld: " : "Nether: ") + nx + ", " + nz;
        }

        int w = Math.max(tr.getWidth(main), sub != null ? tr.getWidth(sub) : 0) + 14;
        int h = sub != null ? 28 : 18;

        RenderUtils.drawSoftShadow(ctx, x, y, w, h, 5, 2);
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 5, 0xC411131A);
        ctx.fill(x + 2, y + 4, x + 4, y + h - 4, RenderUtils.animatedGradient(c1, c2, 0));
        ctx.drawText(tr, main, x + 8, y + 5, 0xFFF3F4F6, true);
        if (sub != null) {
            ctx.drawText(tr, sub, x + 8, y + 16, 0xFF9CA3AF, true);
        }
    }

    private void renderKeystrokes(DrawContext ctx, TextRenderer tr, KeystrokesModule mod, int c1, int c2) {
        if (mc.options == null) return;
        long now = System.currentTimeMillis();
        boolean leftDown = mc.options.attackKey.isPressed();
        boolean rightDown = mc.options.useKey.isPressed();
        if (leftDown && !wasLeftDown) leftClicks.add(now);
        if (rightDown && !wasRightDown) rightClicks.add(now);
        wasLeftDown = leftDown;
        wasRightDown = rightDown;
        leftClicks.removeIf(t -> now - t > 1000L);
        rightClicks.removeIf(t -> now - t > 1000L);

        int x = mod.posX.getInt();
        int y = mod.posY.getInt();
        int size = 22;
        int gap = 3;
        int accent = RenderUtils.animatedGradient(c1, c2, 0);

        drawKeyBox(ctx, tr, x + size + gap, y, size, size, "W", mc.options.forwardKey.isPressed(), accent);
        drawKeyBox(ctx, tr, x, y + size + gap, size, size, "A", mc.options.leftKey.isPressed(), accent);
        drawKeyBox(ctx, tr, x + size + gap, y + size + gap, size, size, "S", mc.options.backKey.isPressed(), accent);
        drawKeyBox(ctx, tr, x + (size + gap) * 2, y + size + gap, size, size, "D", mc.options.rightKey.isPressed(), accent);

        int curY = y + (size + gap) * 2;
        int totalW = size * 3 + gap * 2;
        if (mod.showMouse.isEnabled()) {
            int halfW = (totalW - gap) / 2;
            drawKeyBox(ctx, tr, x, curY, halfW, 18, "LMB " + leftClicks.size(), leftDown, accent);
            drawKeyBox(ctx, tr, x + halfW + gap, curY, halfW, 18, "RMB " + rightClicks.size(), rightDown, accent);
            curY += 18 + gap;
        }
        if (mod.showSpace.isEnabled()) {
            drawKeyBox(ctx, tr, x, curY, totalW, 14, "SPACE", mc.options.jumpKey.isPressed(), accent);
        }
    }

    private void drawKeyBox(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed, int accent) {
        int bg = pressed ? RenderUtils.withAlpha(accent, 190) : 0xB811131A;
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 4, bg);
        int textX = x + (w - tr.getWidth(label)) / 2;
        int textY = y + (h - 8) / 2;
        ctx.drawText(tr, label, textX, textY, pressed ? 0xFFFFFFFF : 0xFFD1D5DB, true);
    }

    private void renderArmor(DrawContext ctx, TextRenderer tr, ArmorHUDModule mod, int screenW, int screenH) {
        if (mc.player == null) return;
        EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
        int startX = screenW / 2 + 12;
        int y = screenH - 56;

        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            int itemX = startX + i * 20;
            ctx.drawItem(stack, itemX, y);
            ctx.drawStackOverlay(tr, stack, itemX, y);
            if (mod.showPercentage.isEnabled() && stack.isDamageable()) {
                int max = stack.getMaxDamage();
                int pct = Math.max(0, Math.round(((float) (max - stack.getDamage()) / max) * 100.0f));
                String txt = pct + "%";
                int color = pct > 50 ? 0xFF34D399 : (pct > 20 ? 0xFFFBBF24 : 0xFFF87171);
                ctx.drawText(tr, txt, itemX + (16 - tr.getWidth(txt)) / 2, y - 9, color, true);
            }
        }
    }

    private void renderPotions(DrawContext ctx, TextRenderer tr, PotionHUDModule mod, int c1, int c2) {
        if (mc.player == null) return;
        Collection<StatusEffectInstance> effects = mc.player.getStatusEffects();
        if (effects.isEmpty()) return;

        int x = mod.posX.getInt();
        int y = mod.posY.getInt();
        int maxW = 90;
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance inst : effects) {
            int secs = Math.max(0, inst.getDuration() / 20);
            String time = String.format("%d:%02d", secs / 60, secs % 60);
            String name = inst.getEffectType().value().getName().getString();
            String line = name + " " + time;
            lines.add(line);
            maxW = Math.max(maxW, tr.getWidth(line) + 16);
        }

        int h = 6 + lines.size() * 12;
        RenderUtils.drawSoftShadow(ctx, x, y, maxW, h, 5, 2);
        RenderUtils.drawRoundedRect(ctx, x, y, maxW, h, 5, 0xC411131A);
        ctx.fill(x + 2, y + 4, x + 4, y + h - 4, RenderUtils.animatedGradient(c1, c2, 0));

        int curY = y + 4;
        for (String line : lines) {
            ctx.drawText(tr, line, x + 8, curY, 0xFFE5E7EB, true);
            curY += 12;
        }
    }

    private void renderTargetHud(DrawContext ctx, TextRenderer tr, TargetHUDModule mod, int c1, int c2) {
        LivingEntity target = mod.getCurrentTarget();
        if (target == null || mc.player == null) return;

        int x = mod.posX.getInt();
        int y = mod.posY.getInt();
        int w = 148;
        int h = 42;

        float hp = target.getHealth() + target.getAbsorptionAmount();
        float maxHp = Math.max(1.0f, target.getMaxHealth() + target.getAbsorptionAmount());
        float smoothHp = mod.updateAnimatedHealth(hp);
        float pct = Math.max(0.0f, Math.min(1.0f, smoothHp / maxHp));

        RenderUtils.drawSoftShadow(ctx, x, y, w, h, 6, 3);
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 6, 0xD811131A);
        RenderUtils.drawHorizontalGradient(ctx, x + 5, y, w - 10, 2, c1, c2);

        String name = target.getName().getString();
        if (tr.getWidth(name) > w - 16) {
            name = tr.trimToWidth(name, w - 22) + "...";
        }
        ctx.drawText(tr, name, x + 8, y + 7, 0xFFFFFFFF, true);

        String info = String.format(Locale.ROOT, "%.1f HP", hp);
        if (mod.showDistance.isEnabled()) {
            info += String.format(Locale.ROOT, "  •  %.1fm", mc.player.distanceTo(target));
        }
        ctx.drawText(tr, info, x + 8, y + 18, 0xFF9CA3AF, true);

        int barX = x + 8;
        int barY = y + 30;
        int barW = w - 16;
        RenderUtils.drawRoundedRect(ctx, barX, barY, barW, 5, 2, 0xFF232738);
        int fillW = Math.max(4, Math.round(barW * pct));
        RenderUtils.drawHorizontalGradient(ctx, barX, barY, fillW, 5, c1, c2);
    }

    private void renderAttackBar(DrawContext ctx, AttackCooldownModule mod, int screenW, int screenH, int c1, int c2) {
        if (mc.player == null) return;
        float progress = mc.player.getAttackCooldownProgress(0.0f);
        if (mod.onlyWhenCharging.isEnabled() && progress >= 1.0f) return;

        int barW = 48;
        int barH = 3;
        int x = (screenW - barW) / 2;
        int y = screenH / 2 + 14;
        RenderUtils.drawRoundedRect(ctx, x, y, barW, barH, 1, 0xAA11131A);
        int fillW = Math.max(1, Math.round(barW * progress));
        RenderUtils.drawHorizontalGradient(ctx, x, y, fillW, barH, c1, c2);
    }

    private void renderPill(DrawContext ctx, TextRenderer tr, int x, int y, String text, int c1, int c2) {
        int w = tr.getWidth(text) + 14;
        int h = 16;
        RenderUtils.drawSoftShadow(ctx, x, y, w, h, 4, 2);
        RenderUtils.drawRoundedRect(ctx, x, y, w, h, 4, 0xC411131A);
        ctx.fill(x + 2, y + 3, x + 4, y + h - 3, RenderUtils.animatedGradient(c1, c2, 0));
        ctx.drawText(tr, text, x + 8, y + 4, 0xFFF3F4F6, true);
    }
}

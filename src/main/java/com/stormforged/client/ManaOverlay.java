package com.stormforged.client;

import com.stormforged.item.StaffItem;
import com.stormforged.mana.ClientMana;
import com.stormforged.mana.ManaHelper;
import com.stormforged.perk.ClientPerks;
import com.stormforged.perk.Perk;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static com.stormforged.client.GfxUtil.*;

/**
 * Animated mana bar (top-left). Slides in when you hold a staff or are recharging, with a smooth fill, a lagging
 * "damage" trail, a shimmer sweep, a cost preview for the staff in your hand, sparks at the fill tip, a glow when you
 * cast, and a red shake when you can't afford a spell.
 */
public class ManaOverlay {
    // Change these to move or resize the bar
    private static final int ICON_X = 8;
    private static final int BAR_X = 24;
    private static final int BAR_Y = 10;
    private static final int WIDTH = 124;
    private static final int HEIGHT = 12;

    private static final class Part {
        float x, y, vx, vy, life, max;
        int color;
    }

    private static final List<Part> PARTS = new ArrayList<>();
    private static final Random RNG = new Random();

    private static long lastMs;
    private static float time;
    private static float shownMana = -1.0F;
    private static float ghost;
    private static float lastMana;
    private static float ghostDelay;
    private static float appear;
    private static float visibleTimer;
    private static float shakeT;
    private static float pulseT;
    private static float redFlash;
    private static float emitTimer;
    private static float hintAge;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> render(graphics);

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) {
            lastMs = 0L;
            return;
        }

        long now = Util.getMillis();
        float dt = lastMs == 0L ? 0.016F : Mth.clamp((now - lastMs) / 1000.0F, 0.0F, 0.1F);
        lastMs = now;
        time += dt;
        hintAge += dt;

        float max = Math.max(1.0F, ClientMana.getMax());
        float mana = Mth.clamp(ClientMana.getMana(), 0.0F, max);
        if (shownMana < 0.0F) {
            shownMana = mana;
            ghost = mana;
            lastMana = mana;
        }

        // spending mana: burst of sparks from where the bar used to end, lagging trail, pulse
        if (mana < lastMana - 0.4F) {
            spawnBurst(BAR_X + WIDTH * (lastMana / max), BAR_Y + HEIGHT / 2.0F, 14);
            ghostDelay = 0.5F;
            pulseT = Math.max(pulseT, 0.35F);
        }
        lastMana = mana;
        shownMana += (mana - shownMana) * Math.min(1.0F, dt * 10.0F);
        if (ghost < shownMana) {
            ghost = shownMana;
        }
        if (ghostDelay > 0.0F) {
            ghostDelay -= dt;
        } else {
            ghost = Math.max(shownMana, ghost - max * 0.3F * dt);
        }

        if (ClientMana.consumeFail()) {
            shakeT = 0.45F;
            redFlash = 0.6F;
        }
        if (ClientMana.consumeCast()) {
            pulseT = Math.max(pulseT, 0.4F);
        }
        shakeT = Math.max(0.0F, shakeT - dt);
        pulseT = Math.max(0.0F, pulseT - dt);
        redFlash = Math.max(0.0F, redFlash - dt);

        StaffItem staff = null;
        if (mc.player.getMainHandItem().getItem() instanceof StaffItem main) {
            staff = main;
        } else if (mc.player.getOffhandItem().getItem() instanceof StaffItem off) {
            staff = off;
        }
        int cost = staff == null ? 0
                : ManaHelper.effectiveCost(ClientPerks.has(Perk.FRUGAL_CASTING), staff.getManaCost());
        boolean creative = mc.player.getAbilities().instabuild;

        boolean wants = staff != null || mana < max - 0.01F || pulseT > 0.0F || hintAge < 6.0F;
        visibleTimer = wants ? 1.2F : Math.max(0.0F, visibleTimer - dt);
        appear += ((visibleTimer > 0.0F ? 1.0F : 0.0F) - appear) * Math.min(1.0F, dt * 7.0F);

        updateParts(dt);
        if (appear < 0.01F) {
            return;
        }

        // ---------------------------------------------------------------- layout
        int shakeOff = shakeT > 0.0F ? Math.round((float) Math.sin(shakeT * 60.0F) * 4.0F * (shakeT / 0.45F)) : 0;
        int ox = Math.round(-(1.0F - appear) * (WIDTH + 40)) + shakeOff;
        int x0 = BAR_X + ox;
        int y0 = BAR_Y;
        float pct = mana / max;
        int fw = Math.round(WIDTH * shownMana / max);
        float rf = clamp01(redFlash / 0.6F);
        float low = clamp01((0.25F - pct) / 0.25F) * (0.5F + 0.5F * (float) Math.sin(time * 6.0F));
        int accent = mix(0x4FA8FF, 0xFF4040, Math.max(rf, low * 0.7F));
        float fade = clamp01(appear * 1.4F);

        // glow
        float glow = Math.max(pulseT > 0.0F ? pulseT / 0.4F : 0.0F,
                (staff != null && mana >= max - 0.01F) ? 0.35F + 0.15F * (float) Math.sin(time * 3.0F) : 0.0F);
        if (glow > 0.01F) {
            for (int k = 4; k >= 1; k--) {
                g.fill(x0 - k * 2, y0 - k * 2, x0 + WIDTH + k * 2, y0 + HEIGHT + k * 2, argb(accent, glow * 0.07F * fade));
            }
        }

        // frame + background
        g.fill(x0 - 2, y0 - 2, x0 + WIDTH + 2, y0 + HEIGHT + 2, argb(0x05080F, 0.9F * fade));
        g.fill(x0 - 1, y0 - 1, x0 + WIDTH + 1, y0 + HEIGHT + 1, argb(accent, 0.8F * fade));
        g.fillGradient(x0, y0, x0 + WIDTH, y0 + HEIGHT, 0xFF101A38, 0xFF070C1C);

        // lagging trail
        int gw = Math.round(WIDTH * ghost / max);
        if (gw > fw) {
            g.fill(x0 + fw, y0, x0 + gw, y0 + HEIGHT, argb(0xFFC27A, 0.85F));
        }

        // fill
        if (fw > 0) {
            int top = mix(0x7CD4FF, 0xFF8A8A, low);
            int bottom = mix(0x1F6FE0, 0xB02020, low);
            g.fillGradient(x0, y0, x0 + fw, y0 + HEIGHT, 0xFF000000 | top, 0xFF000000 | bottom);
            g.fill(x0, y0, x0 + fw, y0 + 2, argb(0xFFFFFF, 0.35F));
            // shimmer stripes sweeping to the right
            float sweep = (time * 45.0F) % 30.0F;
            for (float sx = x0 - 30.0F + sweep; sx < x0 + fw; sx += 30.0F) {
                int left = Math.max(x0, Math.round(sx));
                int right = Math.min(x0 + fw, Math.round(sx) + 5);
                if (right > left) {
                    g.fill(left, y0, right, y0 + HEIGHT, argb(0xFFFFFF, 0.18F));
                }
            }
        }

        // tick marks every 25 mana
        for (float v = 25.0F; v < max; v += 25.0F) {
            int tx = x0 + Math.round(WIDTH * v / max);
            g.fill(tx, y0, tx + 1, y0 + HEIGHT, argb(0x000000, 0.4F));
        }

        // cost preview for the staff in hand
        if (staff != null && cost > 0) {
            float pls = 0.5F + 0.5F * (float) Math.sin(time * 6.0F);
            if (creative || cost <= mana) {
                int sx0 = x0 + Math.round(WIDTH * Math.max(0.0F, shownMana - cost) / max);
                g.fill(sx0, y0, x0 + fw, y0 + HEIGHT, argb(0xFFFFFF, 0.18F + 0.22F * pls));
                g.fill(sx0, y0, sx0 + 1, y0 + HEIGHT, argb(0xFFE08A, 0.9F));
            } else {
                g.fill(x0, y0 + HEIGHT - 2, x0 + fw, y0 + HEIGHT, argb(0xFF4040, 0.5F + 0.5F * pls));
                int mx = x0 + Math.round(WIDTH * Math.min(cost, max) / max);
                g.fill(mx, y0 - 2, mx + 1, y0 + HEIGHT + 2, argb(0xFF4040, 0.9F));
            }
        }

        // twinkles while full and holding a staff
        if (staff != null && mana >= max - 0.01F) {
            for (int k = 0; k < 3; k++) {
                float p = (time * 0.4F + k * 0.33F) % 1.0F;
                int tx = x0 + Math.round(WIDTH * p);
                float al = (float) Math.sin(p * Math.PI);
                g.fill(tx, y0 + 3 + k * 2, tx + 2, y0 + 5 + k * 2, argb(0xFFFFFF, al * 0.9F));
            }
        }

        // corner brackets
        int bc = argb(mix(accent, 0xFFFFFF, 0.4F), 0.95F * fade);
        g.fill(x0 - 3, y0 - 3, x0 + 2, y0 - 2, bc);
        g.fill(x0 - 3, y0 - 3, x0 - 2, y0 + 2, bc);
        g.fill(x0 + WIDTH - 2, y0 - 3, x0 + WIDTH + 3, y0 - 2, bc);
        g.fill(x0 + WIDTH + 2, y0 - 3, x0 + WIDTH + 3, y0 + 2, bc);
        g.fill(x0 - 3, y0 + HEIGHT + 2, x0 + 2, y0 + HEIGHT + 3, bc);
        g.fill(x0 - 3, y0 + HEIGHT - 2, x0 - 2, y0 + HEIGHT + 3, bc);
        g.fill(x0 + WIDTH - 2, y0 + HEIGHT + 2, x0 + WIDTH + 3, y0 + HEIGHT + 3, bc);
        g.fill(x0 + WIDTH + 2, y0 + HEIGHT - 2, x0 + WIDTH + 3, y0 + HEIGHT + 3, bc);

        // droplet icon
        int ix = ICON_X + ox;
        int iy = y0 + 1;
        int dropColor = argb(mix(0x4FC3FF, 0xFF5050, Math.max(rf, low)), fade);
        int[][] rows = {{3, 1}, {2, 3}, {1, 5}, {0, 7}, {0, 7}, {0, 7}, {1, 5}, {2, 3}};
        for (int r = 0; r < rows.length; r++) {
            g.fill(ix + rows[r][0], iy + r, ix + rows[r][0] + rows[r][1], iy + r + 1, dropColor);
        }
        g.fill(ix + 2, iy + 4, ix + 3, iy + 6, argb(0xFFFFFF, 0.8F * fade));

        // text
        String text = I18n.get("hud.stormforged.mana") + " " + (int) Math.ceil(shownMana) + "/" + (int) max;
        int textColor = mix(0xFFFFFF, 0xFF6060, Math.max(rf, low));
        g.drawString(mc.font, text, x0 + 4, y0 + 2, argb(textColor, fade), true);

        // regen sparks at the tip
        if (mana < max - 0.2F && appear > 0.5F) {
            emitTimer -= dt;
            if (emitTimer <= 0.0F) {
                emitTimer = 0.07F;
                Part p = new Part();
                p.x = x0 + fw;
                p.y = y0 + RNG.nextFloat() * HEIGHT;
                p.vx = (RNG.nextFloat() - 0.5F) * 16.0F;
                p.vy = -(20.0F + RNG.nextFloat() * 25.0F);
                p.max = p.life = 0.5F;
                p.color = mix(0x7CD4FF, 0xFFFFFF, RNG.nextFloat());
                PARTS.add(p);
            }
        }
        for (Part p : PARTS) {
            float a = clamp01(p.life / p.max);
            g.fill(Math.round(p.x), Math.round(p.y), Math.round(p.x) + 2, Math.round(p.y) + 2, argb(p.color, a));
        }

        // first-time hint
        if (hintAge < 14.0F && appear > 0.5F) {
            float ha = clamp01(Math.min(hintAge / 0.6F, (14.0F - hintAge) / 1.0F));
            String hint = "[" + Keybinds.OPEN_PERKS.getTranslatedKeyMessage().getString() + "] "
                    + I18n.get("hud.stormforged.hint");
            g.drawString(mc.font, hint, x0, y0 + HEIGHT + 6, argb(0xFFD98C, ha), true);
        }
    }

    private static void spawnBurst(float x, float y, int count) {
        for (int i = 0; i < count; i++) {
            Part p = new Part();
            p.x = x;
            p.y = y + (RNG.nextFloat() - 0.5F) * HEIGHT;
            p.vx = (RNG.nextFloat() - 0.5F) * 120.0F;
            p.vy = -70.0F + RNG.nextFloat() * 90.0F;
            p.max = p.life = 0.5F + RNG.nextFloat() * 0.4F;
            p.color = RNG.nextInt(3) == 0 ? 0xFFFFFF : (RNG.nextBoolean() ? 0xFFC27A : 0x7CD4FF);
            PARTS.add(p);
        }
    }

    private static void updateParts(float dt) {
        for (Iterator<Part> it = PARTS.iterator(); it.hasNext(); ) {
            Part p = it.next();
            p.life -= dt;
            if (p.life <= 0.0F) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += 80.0F * dt;
        }
    }
}

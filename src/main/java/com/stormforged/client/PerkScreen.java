package com.stormforged.client;

import com.stormforged.registry.ModSounds;
import com.stormforged.network.ModNetwork;
import com.stormforged.network.PerkResetPacket;
import com.stormforged.network.PerkUnlockPacket;
import com.stormforged.perk.ClientPerks;
import com.stormforged.perk.Perk;
import com.stormforged.perk.PerkEvents;
import com.stormforged.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static com.stormforged.client.GfxUtil.*;

/**
 * The Stormheart perk tree. Everything on screen is procedurally animated: nodes pop in, links charge with
 * energy, unlocking sends a comet from the parent node that detonates in a shockwave, and so on.
 */
public class PerkScreen extends Screen {
    private static final int N = Perk.values().length;
    private static final float STEP = 50.0F;
    private static final float NODE_R = 13.0F;
    private static final float ROOT_R = 17.0F;
    private static final int GOLD = 0xFFD98C;

    // ------------------------------------------------------------ effect holders

    private static final class Spark {
        float x, y, vx, vy, life, max, size;
        int color;
    }

    private static final class Wave {
        float x, y, age, dur, maxR, thick;
        int color;
    }

    private static final class Surge {
        Perk perk;
        float age, dur;
    }

    private static final class Mote {
        float x, y, speed, phase;
        int size, color;
    }

    // ------------------------------------------------------------ state

    private final Random rng = new Random();

    private final float[] shown = new float[N];      // 0..1 how "lit" each unlocked node is
    private final float[] surgeP = new float[N];     // 0..1 progress of the unlock comet
    private final float[] hoverAnim = new float[N + 1];
    private final float[] shake = new float[N];
    private final float[] pop = new float[N];        // seconds since impact, or -1
    private final boolean[] pending = new boolean[N]; // unlocked on the server, comet still travelling
    private final float[] px = new float[N];
    private final float[] py = new float[N];
    private float rootX;
    private float rootY;

    private final List<Spark> sparks = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Surge> surges = new ArrayList<>();
    private final List<Mote> motes = new ArrayList<>();

    private float openTime;
    private long lastMs;
    private float panX;
    private float panY;
    private float zoom = 1.0F;
    private float targetZoom = 1.0F;
    private boolean dragging;
    private boolean dragMoved;
    private float dragDist;

    private int hovered = -1; // perk ordinal, N for the Stormheart, -1 for nothing
    private int lastHovered = -1;

    private float screenShake;
    private float flash;
    private int flashColor = 0xFFFFFF;

    private Component bannerTop;
    private Component bannerMain;
    private int bannerColor = GOLD;
    private float bannerAge = 99.0F;

    private boolean closing;
    private float closeAge;
    private float parX;
    private float parY;
    private int lastMouseX = -1;
    private int lastMouseY = -1;
    private final boolean[] mastered = new boolean[Perk.Branch.values().length];
    private final float[] masteredAnim = new float[Perk.Branch.values().length];

    private Component denyMsg;
    private float denyAge = 99.0F;

    private float shownCount;
    private float shownIngots = -1.0F;
    private int lastIngots = -1;
    private float ingotBump;

    private float respecArmed;
    private float respecHover;
    private float respecShake;

    public PerkScreen() {
        super(Component.translatable("screen.stormforged.perks"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        openTime = 0.0F;
        lastMs = Util.getMillis();
        zoom = targetZoom = Mth.clamp(this.height / 380.0F, 0.7F, 1.2F);
        panX = 0.0F;
        panY = 50.0F * zoom; // centre the tree vertically (it extends further up than down)
        Arrays.fill(shown, 0.0F);
        Arrays.fill(surgeP, 0.0F);
        Arrays.fill(hoverAnim, 0.0F);
        Arrays.fill(shake, 0.0F);
        Arrays.fill(pop, -1.0F);
        Arrays.fill(pending, false);
        sparks.clear();
        waves.clear();
        surges.clear();
        screenShake = 0.0F;
        flash = 0.0F;
        bannerTop = null;
        bannerMain = null;
        bannerAge = 99.0F;
        closing = false;
        closeAge = 0.0F;
        lastMouseX = -1;
        Arrays.fill(mastered, false);
        Arrays.fill(masteredAnim, 0.0F);
        lastIngots = -1;
        shownIngots = -1.0F;
        shownCount = 0.0F;
        ClientPerks.clearEvents();

        motes.clear();
        int[] colors = {0x8FA3C7, 0xFFB347, 0x7CC4FF, 0xFFFFFF};
        for (int i = 0; i < 70; i++) {
            Mote m = new Mote();
            m.x = rng.nextFloat() * width;
            m.y = rng.nextFloat() * height;
            m.speed = 6.0F + rng.nextFloat() * 18.0F;
            m.phase = rng.nextFloat() * Mth.TWO_PI;
            m.size = rng.nextInt(10) < 2 ? 2 : 1;
            m.color = colors[rng.nextInt(colors.length)];
            motes.add(m);
        }
    }

    // ------------------------------------------------------------ helpers

    private int ingots() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : mc.player.getInventory().countItem(ModItems.STORMSTEEL_INGOT.get());
    }

    private boolean creative() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getAbilities().instabuild;
    }

    private int unlockedCount() {
        int c = 0;
        for (Perk p : Perk.values()) {
            if (ClientPerks.has(p)) {
                c++;
            }
        }
        return c;
    }

    private static boolean parentUnlocked(Perk p) {
        return p.parent() == null || ClientPerks.has(p.parent());
    }

    private static float delayOf(Perk p) {
        return 0.25F + p.tier * 0.14F + p.branch.ordinal() * 0.06F;
    }

    private float appear(Perk p) {
        return easeOutBack((openTime - delayOf(p)) / 0.45F);
    }

    private float linkAppear(Perk p) {
        return clamp01((openTime - delayOf(p) + 0.3F) / 0.35F);
    }

    private static void playUi(SoundEvent event, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }

    private void layout() {
        rootX = width / 2.0F + panX;
        rootY = height / 2.0F + panY;
        for (Perk p : Perk.values()) {
            int i = p.ordinal();
            px[i] = rootX + p.branch.dx * STEP * p.tier * zoom;
            py[i] = rootY + p.branch.dy * STEP * p.tier * zoom;
        }
    }

    /** Geometry of the link leading into a perk: {startX, startY, dirX, dirY, length}, or null if too short. */
    private float[] linkGeom(Perk p) {
        Perk par = p.parent();
        float x1 = par == null ? rootX : px[par.ordinal()];
        float y1 = par == null ? rootY : py[par.ordinal()];
        float r1 = par == null ? ROOT_R : NODE_R;
        float x2 = px[p.ordinal()];
        float y2 = py[p.ordinal()];
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float len = dist - r1 - NODE_R;
        if (len < 2.0F) {
            return null;
        }
        float ux = dx / dist;
        float uy = dy / dist;
        return new float[]{x1 + ux * r1, y1 + uy * r1, ux, uy, len};
    }

    // ------------------------------------------------------------ effects

    private void burst(float x, float y, int rgb, int count, float vmin, float vmax) {
        for (int k = 0; k < count && sparks.size() < 700; k++) {
            Spark s = new Spark();
            float a = rng.nextFloat() * Mth.TWO_PI;
            float v = vmin + rng.nextFloat() * (vmax - vmin);
            s.x = x;
            s.y = y;
            s.vx = Mth.cos(a) * v;
            s.vy = Mth.sin(a) * v;
            s.max = s.life = 0.5F + rng.nextFloat() * 0.8F;
            s.size = rng.nextInt(4) == 0 ? 3.0F : 2.0F;
            s.color = rng.nextInt(3) == 0 ? mix(rgb, 0xFFFFFF, 0.6F) : rgb;
            sparks.add(s);
        }
    }

    private void wave(float x, float y, float dur, float maxR, int rgb, float thick) {
        Wave w = new Wave();
        w.x = x;
        w.y = y;
        w.dur = dur;
        w.maxR = maxR;
        w.color = rgb;
        w.thick = thick;
        waves.add(w);
    }

    private void shiftEffects(float dx, float dy) {
        for (Spark s : sparks) {
            s.x += dx;
            s.y += dy;
        }
        for (Wave w : waves) {
            w.x += dx;
            w.y += dy;
        }
    }

    private void startUnlock(Perk p) {
        pending[p.ordinal()] = true;
        Surge s = new Surge();
        s.perk = p;
        s.dur = 0.55F;
        surges.add(s);
        playUi(ModSounds.PERK_CHARGE.get(), 1.0F, 0.9F);
    }

    /** The comet has arrived: shockwave, sparks, shake, banner and sound. */
    private void impact(Perk p) {
        int i = p.ordinal();
        pending[i] = false;
        surgeP[i] = 0.0F;
        pop[i] = 0.0F;
        int col = p.branch.color;
        wave(px[i], py[i], 0.8F, 78.0F, col, 3.0F);
        wave(px[i], py[i], 0.55F, 42.0F, 0xFFFFFF, 2.0F);
        burst(px[i], py[i], col, 46, 40.0F, 180.0F);
        burst(px[i], py[i], 0xFFFFFF, 14, 20.0F, 90.0F);
        screenShake = 5.0F;
        flash = 0.28F;
        flashColor = col;
        bannerTop = Component.translatable("screen.stormforged.unlocked");
        bannerMain = Component.translatable(p.nameKey());
        bannerColor = col;
        bannerAge = 0.0F;
        playUi(ModSounds.PERK_UNLOCK.get(), 1.0F, 0.9F);
        switch (p.branch) {
            case ARCANE -> playUi(SoundEvents.ENCHANTMENT_TABLE_USE, 1.3F, 0.7F);
            case EMBER -> playUi(SoundEvents.FIRECHARGE_USE, 0.9F, 0.7F);
            case STORM -> playUi(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6F, 0.2F);
        }
    }

    private void celebrateMastery(Perk.Branch b) {
        Perk tip = null;
        for (Perk p : Perk.values()) {
            if (p.branch == b && p.tier == 4) {
                tip = p;
            }
        }
        if (tip == null) {
            return;
        }
        float x = px[tip.ordinal()];
        float y = py[tip.ordinal()];
        wave(x, y, 1.1F, 130.0F, b.color, 4.0F);
        wave(x, y, 0.8F, 80.0F, 0xFFFFFF, 2.0F);
        wave(rootX, rootY, 1.0F, 120.0F, b.color, 2.0F);
        burst(x, y, b.color, 90, 60.0F, 240.0F);
        burst(x, y, 0xFFFFFF, 30, 30.0F, 140.0F);
        screenShake = 8.0F;
        flash = 0.4F;
        flashColor = b.color;
        bannerTop = Component.translatable("screen.stormforged.mastery");
        bannerMain = Component.translatable("screen.stormforged.mastered", Component.translatable(b.nameKey()));
        bannerColor = b.color;
        bannerAge = 0.0F;
        playUi(ModSounds.PERK_MASTERY.get(), 1.0F, 1.0F);
    }

    private void onReset() {
        for (Perk p : Perk.values()) {
            int i = p.ordinal();
            if (shown[i] > 0.2F || pending[i]) {
                burst(px[i], py[i], mix(p.branch.color, 0xFFFFFF, 0.4F), 26, 30.0F, 130.0F);
                wave(px[i], py[i], 0.5F, 36.0F, p.branch.color, 2.0F);
            }
            pending[i] = false;
            surgeP[i] = 0.0F;
        }
        surges.clear();
        wave(rootX, rootY, 0.9F, 190.0F, 0xFFFFFF, 3.0F);
        screenShake = 7.0F;
        flash = 0.5F;
        flashColor = 0xFFFFFF;
        playUi(ModSounds.PERK_RESET.get(), 1.0F, 0.9F);
    }

    private void deny(Perk p, Component message) {
        shake[p.ordinal()] = 0.45F;
        flash = Math.max(flash, 0.12F);
        flashColor = 0xFF3030;
        if (message != null) {
            denyMsg = message;
            denyAge = 0.0F;
        }
        playUi(ModSounds.PERK_DENY.get(), 1.0F, 0.7F);
    }

    private void handleEvent(ClientPerks.Event ev) {
        Perk p = Perk.byId(ev.perkId());
        switch (ev.type()) {
            case PerkEvents.UNLOCKED -> {
                if (p != null) {
                    startUnlock(p);
                }
            }
            case PerkEvents.DENIED_COST, PerkEvents.DENIED_LOCKED -> {
                if (p != null) {
                    deny(p, null);
                }
            }
            case PerkEvents.RESET -> onReset();
            default -> { }
        }
    }

    // ------------------------------------------------------------ update

    private void updateHover(int mx, int my) {
        hovered = -1;
        if (dragging && dragMoved) {
            return;
        }
        float best = Float.MAX_VALUE;
        for (Perk p : Perk.values()) {
            int i = p.ordinal();
            if (appear(p) < 0.7F) {
                continue;
            }
            float d = (float) Math.hypot(mx - px[i], my - py[i]);
            if (d <= NODE_R + 4.0F && d < best) {
                best = d;
                hovered = i;
            }
        }
        if (hovered == -1 && Math.hypot(mx - rootX, my - rootY) <= ROOT_R + 4.0F) {
            hovered = N;
        }
        if (hovered != lastHovered) {
            if (hovered >= 0) {
                playUi(ModSounds.PERK_HOVER.get(), 0.9F + rng.nextFloat() * 0.3F, 0.5F);
            }
            lastHovered = hovered;
        }
    }

    private void update(float dt) {
        zoom += (targetZoom - zoom) * Math.min(1.0F, dt * 10.0F);

        ClientPerks.Event ev;
        while ((ev = ClientPerks.poll()) != null) {
            handleEvent(ev);
        }

        for (Perk p : Perk.values()) {
            int i = p.ordinal();
            float target = (ClientPerks.has(p) && !pending[i] && appear(p) >= 0.95F) ? 1.0F : 0.0F;
            float step = dt * 2.2F;
            shown[i] += Mth.clamp(target - shown[i], -step, step);
            hoverAnim[i] += ((hovered == i ? 1.0F : 0.0F) - hoverAnim[i]) * Math.min(1.0F, dt * 14.0F);
            if (shake[i] > 0.0F) {
                shake[i] = Math.max(0.0F, shake[i] - dt);
            }
            if (pop[i] >= 0.0F) {
                pop[i] += dt;
                if (pop[i] > 1.2F) {
                    pop[i] = -1.0F;
                }
            }
        }
        hoverAnim[N] += ((hovered == N ? 1.0F : 0.0F) - hoverAnim[N]) * Math.min(1.0F, dt * 14.0F);

        for (Perk.Branch b : Perk.Branch.values()) {
            boolean complete = true;
            for (Perk p : Perk.values()) {
                if (p.branch == b && shown[p.ordinal()] < 0.98F) {
                    complete = false;
                }
            }
            int bi = b.ordinal();
            if (complete && !mastered[bi]) {
                mastered[bi] = true;
                if (openTime > 2.2F) {
                    celebrateMastery(b);
                }
            } else if (!complete) {
                mastered[bi] = false;
            }
            masteredAnim[bi] += ((mastered[bi] ? 1.0F : 0.0F) - masteredAnim[bi]) * Math.min(1.0F, dt * 4.0F);
        }

        for (Iterator<Surge> it = surges.iterator(); it.hasNext(); ) {
            Surge s = it.next();
            s.age += dt;
            surgeP[s.perk.ordinal()] = clamp01(s.age / s.dur);
            if (s.age >= s.dur) {
                it.remove();
                impact(s.perk);
            }
        }

        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            s.life -= dt;
            if (s.life <= 0.0F) {
                it.remove();
                continue;
            }
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy += 90.0F * dt;
            s.vx *= 1.0F - dt * 1.2F;
        }
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            Wave w = it.next();
            w.age += dt;
            if (w.age >= w.dur) {
                it.remove();
            }
        }
        for (Mote m : motes) {
            m.y -= m.speed * dt;
            m.x += (float) Math.sin(openTime + m.phase) * 4.0F * dt;
            if (m.y < -4.0F) {
                m.y = height + 4.0F;
                m.x = rng.nextFloat() * width;
            }
        }

        screenShake = Math.max(0.0F, screenShake - dt * 14.0F);
        flash = Math.max(0.0F, flash - dt * 1.4F);
        bannerAge += dt;
        denyAge += dt;
        if (respecArmed > 0.0F) {
            respecArmed = Math.max(0.0F, respecArmed - dt);
        }
        respecShake = Math.max(0.0F, respecShake - dt);

        int ing = ingots();
        if (lastIngots != ing) {
            if (lastIngots >= 0) {
                ingotBump = 0.5F;
            }
            lastIngots = ing;
        }
        if (shownIngots < 0.0F) {
            shownIngots = ing;
        }
        shownIngots += (ing - shownIngots) * Math.min(1.0F, dt * 8.0F);
        ingotBump = Math.max(0.0F, ingotBump - dt);
        shownCount += (unlockedCount() - shownCount) * Math.min(1.0F, dt * 6.0F);
    }

    // ------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        long now = Util.getMillis();
        float dt = Mth.clamp((now - lastMs) / 1000.0F, 0.0F, 0.08F);
        lastMs = now;
        openTime += dt;
        float t = openTime;

        layout();
        updateHover(mx, my);
        update(dt);
        layout();

        parX = (mx - width / 2.0F) * -0.02F;
        parY = (my - height / 2.0F) * -0.02F;
        if (lastMouseX >= 0 && !closing && Math.abs(mx - lastMouseX) + Math.abs(my - lastMouseY) > 2) {
            int trail = hovered >= 0 && hovered < N ? Perk.byId(hovered).branch.color : GOLD;
            burst(mx, my, rng.nextInt(3) == 0 ? 0xFFFFFF : trail, 1, 4.0F, 20.0F);
        }
        lastMouseX = mx;
        lastMouseY = my;

        drawBackground(g, t);

        float shx = 0.0F;
        float shy = 0.0F;
        if (screenShake > 0.05F) {
            shx = (rng.nextFloat() - 0.5F) * 2.0F * screenShake;
            shy = (rng.nextFloat() - 0.5F) * 2.0F * screenShake;
        }
        g.pose().pushPose();
        g.pose().translate(shx, shy, 0.0F);
        drawDecor(g, t);
        drawLinks(g, t);
        drawSurges(g);
        drawRoot(g, t);
        for (Perk p : Perk.values()) {
            drawNode(g, p, t);
        }
        drawWaves(g);
        drawSparks(g);
        g.pose().popPose();

        drawHeader(g, t);
        drawFooter(g, mx, my, t);
        drawBanner(g);
        drawTooltip(g, mx, my, t);

        float intro = 1.0F - clamp01(openTime / 0.4F);
        if (intro > 0.01F) {
            zPush(g, 950.0F);
            g.fill(0, 0, width, height, argb(0x000000, intro));
            zPop(g);
        }
        if (closing) {
            closeAge += dt;
            float c = clamp01(closeAge / 0.22F);
            zPush(g, 950.0F);
            g.fill(0, 0, width, height, argb(0x000000, c));
            zPop(g);
            if (closeAge >= 0.22F) {
                super.onClose();
                return;
            }
        }

        if (flash > 0.01F) {
            zPush(g, 900.0F);
            g.fill(0, 0, width, height, argb(flashColor, flash));
            zPop(g);
        }
    }

    private void drawBackground(GuiGraphics g, float t) {
        g.fillGradient(0, 0, width, height, 0xFF05070F, 0xFF170B26);

        // soft coloured glows behind each branch and the Stormheart
        for (int k = 5; k >= 1; k--) {
            fillCircle(g, rootX, rootY, 34.0F * k * zoom, argb(0x7A4BC8, 0.022F));
        }
        for (Perk.Branch b : Perk.Branch.values()) {
            float bx = rootX + b.dx * STEP * 2.5F * zoom;
            float by = rootY + b.dy * STEP * 2.5F * zoom;
            float breathe = 0.8F + 0.2F * (float) Math.sin(t * 1.2F + b.ordinal() * 2.0F);
            for (int k = 4; k >= 1; k--) {
                fillCircle(g, bx, by, 26.0F * k * zoom, argb(b.color, 0.018F * breathe));
            }
        }

        float fade = clamp01(openTime / 0.6F);
        for (Mote m : motes) {
            float a = (0.15F + 0.35F * (0.5F + 0.5F * (float) Math.sin(t * 1.5F + m.phase))) * fade;
            int mxp = Math.round(m.x + parX * m.size * 1.5F);
            int myp = Math.round(m.y + parY * m.size * 1.5F);
            g.fill(mxp, myp, mxp + m.size, myp + m.size, argb(m.color, a));
        }

        g.fillGradient(0, 0, width, 70, 0xAA000000, 0x00000000);
        g.fillGradient(0, height - 60, width, height, 0x00000000, 0xAA000000);
    }

    private void drawDecor(GuiGraphics g, float t) {
        float fade = clamp01((openTime - 0.2F) / 0.8F);
        zPush(g, 5.0F);
        for (int k = 1; k <= 3; k++) {
            float r = (60.0F * k + 10.0F) * zoom;
            float a = (0.05F + 0.03F * (float) Math.sin(t + k)) * fade;
            ring(g, rootX, rootY, r, r - 1.0F, argb(0x9AA8FF, a));
            int dashes = 24 * k;
            float dir = k % 2 == 0 ? -1.0F : 1.0F;
            for (int d = 0; d < dashes; d++) {
                float ang = t * 0.15F * dir + d * Mth.TWO_PI / dashes;
                float x = rootX + Mth.cos(ang) * r;
                float y = rootY + Mth.sin(ang) * r;
                g.fill(Math.round(x), Math.round(y), Math.round(x) + 2, Math.round(y) + 2, argb(0xC8D2FF, 0.2F * fade));
            }
        }
        // branch labels
        for (Perk.Branch b : Perk.Branch.values()) {
            float lx = rootX + b.dx * STEP * 4.9F * zoom;
            float ly = rootY + b.dy * STEP * 4.9F * zoom;
            float a = clamp01((openTime - 1.1F) / 0.6F) * 0.85F;
            if (a > 0.04F) {
                if (masteredAnim[b.ordinal()] > 0.02F) {
                    String label = Component.translatable(b.nameKey()).getString() + " \u2605";
                    drawWave(g, label, lx, ly - 4.0F, t, a, mix(b.color, 0xFFFFFF, 0.2F), mix(b.color, 0xFFFFFF, 0.85F));
                } else {
                    g.drawCenteredString(font, Component.translatable(b.nameKey()), Math.round(lx), Math.round(ly) - 4,
                            argb(b.color, a));
                }
            }
        }
        zPop(g);
    }

    private void drawLinks(GuiGraphics g, float t) {
        zPush(g, 10.0F);
        for (Perk p : Perk.values()) {
            int i = p.ordinal();
            float[] geo = linkGeom(p);
            if (geo == null) {
                continue;
            }
            float sx = geo[0];
            float sy = geo[1];
            float ux = geo[2];
            float uy = geo[3];
            float drawLen = geo[4] * linkAppear(p);
            if (drawLen < 1.0F) {
                continue;
            }
            int col = p.branch.color;

            line(g, sx, sy, sx + ux * drawLen, sy + uy * drawLen, 3, 0xFF171C2B);
            line(g, sx, sy, sx + ux * drawLen, sy + uy * drawLen, 1, 0xFF2D3550);

            float e = pending[i] ? surgeP[i] : shown[i];
            float energyLen = drawLen * e;
            if (energyLen > 1.0F) {
                float ex = sx + ux * energyLen;
                float ey = sy + uy * energyLen;
                line(g, sx, sy, ex, ey, 5, argb(col, 0.2F * e));
                line(g, sx, sy, ex, ey, 3, argb(mix(col, 0xFFFFFF, 0.15F), 0.95F));
                line(g, sx, sy, ex, ey, 1, argb(0xFFFFFF, 0.7F));
                for (int k = 0; k < 3; k++) {
                    float f = ((t * 0.45F + k / 3.0F + i * 0.13F) % 1.0F) * energyLen;
                    float fx = sx + ux * f;
                    float fy = sy + uy * f;
                    g.fill(Math.round(fx) - 1, Math.round(fy) - 1, Math.round(fx) + 2, Math.round(fy) + 2,
                            argb(0xFFFFFF, 0.9F * e));
                }
            }

            Perk par = p.parent();
            boolean parentLit = par == null || shown[par.ordinal()] > 0.5F;
            if (parentLit && !ClientPerks.has(p) && !pending[i]) {
                float pulse = 0.5F + 0.5F * (float) Math.sin(t * 3.0F + i);
                float off = (t * 14.0F) % 12.0F;
                for (float d = -off; d < drawLen; d += 12.0F) {
                    float a = Math.max(0.0F, d);
                    float b = Math.min(drawLen, d + 6.0F);
                    if (b <= a) {
                        continue;
                    }
                    line(g, sx + ux * a, sy + uy * a, sx + ux * b, sy + uy * b, 2, argb(col, 0.35F + 0.35F * pulse));
                }
            }
        }
        zPop(g);
    }

    private void drawSurges(GuiGraphics g) {
        zPush(g, 280.0F);
        for (Surge s : surges) {
            float[] geo = linkGeom(s.perk);
            if (geo == null) {
                continue;
            }
            float prog = clamp01(s.age / s.dur);
            prog = prog * prog;
            int col = s.perk.branch.color;
            for (int k = 0; k < 10; k++) {
                float along = geo[4] * prog - k * 4.0F;
                if (along < 0.0F) {
                    continue;
                }
                float tx = geo[0] + geo[2] * along;
                float ty = geo[1] + geo[3] * along;
                float a = (1.0F - k / 10.0F) * 0.9F;
                float rad = 4.0F - k * 0.3F;
                fillCircle(g, tx, ty, rad + 2.0F, argb(col, a * 0.25F));
                fillCircle(g, tx, ty, rad, argb(mix(col, 0xFFFFFF, 0.6F), a));
            }
        }
        zPop(g);
    }

    private void drawRoot(GuiGraphics g, float t) {
        float ap = easeOutBack(t / 0.5F);
        if (ap <= 0.01F) {
            return;
        }
        float h = hoverAnim[N];
        float pulse = 0.5F + 0.5F * (float) Math.sin(t * 2.0F);
        float r = ROOT_R * ap * (1.0F + 0.04F * (float) Math.sin(t * 2.2F) + 0.1F * h);

        zPush(g, 20.0F);
        for (int k = 5; k >= 1; k--) {
            fillCircle(g, rootX, rootY, r + k * 5.0F, argb(GOLD, (0.09F + 0.05F * pulse + 0.05F * h) * clamp01(ap)));
        }
        fillCircle(g, rootX, rootY, r, 0xFF0E1220);
        fillCircle(g, rootX, rootY, r - 1.5F, 0xFF2A1F14);
        ring(g, rootX, rootY, r, r - 2.0F, 0xFF000000 | mix(0xB07A3A, GOLD, pulse));
        ring(g, rootX, rootY, r - 3.0F, r - 4.0F, argb(0xFFFFFF, 0.2F));
        zPop(g);

        g.pose().pushPose();
        g.pose().translate(rootX, rootY, 20.0F);
        float is = ap * 1.2F * (1.0F + 0.1F * h);
        g.pose().scale(is, is, 1.0F);
        g.pose().translate(-8.0F, -8.0F, 0.0F);
        g.renderItem(PerkIcons.root(), 0, 0);
        g.pose().popPose();

        zPush(g, 250.0F);
        for (int k = 0; k < 10; k++) {
            float a = t * 0.7F + k * Mth.TWO_PI / 10.0F;
            float x = rootX + Mth.cos(a) * (r + 8.0F);
            float y = rootY + Mth.sin(a) * (r + 8.0F);
            float al = 0.35F + 0.5F * (0.5F + 0.5F * (float) Math.sin(t * 2.0F + k));
            g.fill(Math.round(x) - 1, Math.round(y) - 1, Math.round(x) + 1, Math.round(y) + 1, argb(GOLD, al));
        }
        zPop(g);
    }

    private void drawNode(GuiGraphics g, Perk perk, float t) {
        int i = perk.ordinal();
        float ap = appear(perk);
        if (ap <= 0.01F) {
            return;
        }
        int col = perk.branch.color;
        boolean has = ClientPerks.has(perk);
        boolean avail = !has && parentUnlocked(perk);
        float u = shown[i];
        float h = hoverAnim[i];
        float bounce = pop[i] >= 0.0F ? (float) (Math.exp(-pop[i] * 5.0D) * Math.sin(pop[i] * 20.0D) * 0.28D) : 0.0F;
        float s = Math.max(0.01F, ap * (1.0F + 0.14F * h + bounce));
        float x = px[i] + (shake[i] > 0.0F ? (float) Math.sin(shake[i] * 70.0F) * 8.0F * shake[i] : 0.0F);
        float y = py[i];
        float r = NODE_R * s;
        float pulse = 0.5F + 0.5F * (float) Math.sin(t * 3.0F + i);

        zPush(g, 20.0F);
        float glow = has ? (0.28F + 0.08F * pulse) * u : (avail ? 0.12F + 0.22F * pulse : 0.0F);
        glow += 0.2F * h;
        if (glow > 0.01F) {
            for (int k = 4; k >= 1; k--) {
                fillCircle(g, x, y, r + k * 3.5F, argb(col, glow * 0.22F));
            }
        }
        if (avail && ap > 0.9F && (creative() || ingots() >= perk.cost)) {
            float ping = (t * 0.45F + i * 0.37F) % 1.0F;
            ring(g, x, y, r + 2.0F + ping * 16.0F, r + 1.0F + ping * 16.0F, argb(col, (1.0F - ping) * 0.45F));
        }
        fillCircle(g, x, y, r, 0xFF0E1220);
        fillCircle(g, x, y, r - 1.0F, 0xFF000000 | mix(0x121828, scale(col, 0.28F), u));
        float edge = Math.max(u, avail ? 0.85F * (0.6F + 0.4F * pulse) : 0.0F);
        ring(g, x, y, r, r - 2.0F, 0xFF000000 | mix(0x3A4258, col, edge));
        if (u > 0.01F) {
            ring(g, x, y, r - 3.0F, r - 4.0F, argb(0xFFFFFF, 0.25F * u));
        }
        zPop(g);

        g.pose().pushPose();
        g.pose().translate(x, y, 20.0F);
        g.pose().scale(s * 0.9F, s * 0.9F, 1.0F);
        g.pose().translate(-8.0F, -8.0F, 0.0F);
        g.renderItem(PerkIcons.get(perk), 0, 0);
        g.pose().popPose();

        zPush(g, 250.0F);
        float dim = has ? (1.0F - u) * 0.55F : (avail ? 0.25F : 0.7F);
        dim = clamp01(dim - 0.3F * h);
        if (dim > 0.01F) {
            fillCircle(g, x, y, r - 2.0F, argb(0x0A0E18, dim));
        }
        if (!has && !avail) {
            drawLock(g, Math.round(x + r * 0.55F), Math.round(y + r * 0.5F));
        }
        if (h > 0.05F) {
            float sweep = ((t * 1.4F + i) % 1.6F) / 1.6F * 2.0F - 1.0F;
            float d = sweep * (r - 2.0F);
            float half = (float) Math.sqrt(Math.max(0.0F, (r - 3.0F) * (r - 3.0F) - d * d));
            float cxs = x + d * 0.7071F;
            float cys = y + d * 0.7071F;
            line(g, cxs - half * 0.7071F, cys + half * 0.7071F, cxs + half * 0.7071F, cys - half * 0.7071F, 2,
                    argb(0xFFFFFF, 0.35F * h));
        }
        if (u > 0.05F) {
            for (int k = 0; k < 3; k++) {
                float a = t * 1.6F + k * 2.094F + i;
                float ox = x + Mth.cos(a) * (r + 5.0F);
                float oy = y + Mth.sin(a) * (r + 5.0F);
                g.fill(Math.round(ox), Math.round(oy), Math.round(ox) + 2, Math.round(oy) + 2, argb(0xFFFFFF, 0.8F * u));
                float a2 = a - 0.25F;
                g.fill(Math.round(x + Mth.cos(a2) * (r + 5.0F)), Math.round(y + Mth.sin(a2) * (r + 5.0F)),
                        Math.round(x + Mth.cos(a2) * (r + 5.0F)) + 1, Math.round(y + Mth.sin(a2) * (r + 5.0F)) + 1,
                        argb(col, 0.5F * u));
            }
        }
        zPop(g);

        if (!has && ap > 0.9F) {
            drawCost(g, x, y + r + 9.0F, perk, avail);
        }
    }

    private void drawLock(GuiGraphics g, int x, int y) {
        g.fill(x - 3, y - 4, x - 1, y - 3, 0xFFB0B8C8);
        g.fill(x + 1, y - 4, x + 3, y - 3, 0xFFB0B8C8);
        g.fill(x - 3, y - 3, x - 2, y, 0xFFB0B8C8);
        g.fill(x + 2, y - 3, x + 3, y, 0xFFB0B8C8);
        g.fill(x - 4, y, x + 4, y + 5, 0xFF1A2030);
        g.fill(x - 3, y + 1, x + 3, y + 4, 0xFFB0B8C8);
    }

    private void drawCost(GuiGraphics g, float x, float y, Perk perk, boolean avail) {
        String num = String.valueOf(perk.cost);
        int w = font.width(num) + 12;
        boolean afford = creative() || ingots() >= perk.cost;
        int color = !avail ? 0x7C8499 : (afford ? 0x7DFF9A : 0xFF7B7B);
        zPush(g, 100.0F);
        int x0 = Math.round(x - w / 2.0F);
        int y0 = Math.round(y - 4.0F);
        g.fill(x0, y0, x0 + w, y0 + 11, argb(0x05070F, 0.7F));
        g.pose().pushPose();
        g.pose().translate(x0 + 1, y0 + 1, 0.0F);
        g.pose().scale(0.5F, 0.5F, 1.0F);
        g.renderItem(PerkIcons.root(), 0, 0);
        g.pose().popPose();
        g.drawString(font, num, x0 + 11, y0 + 2, 0xFF000000 | color, false);
        zPop(g);
    }

    private void drawWaves(GuiGraphics g) {
        zPush(g, 300.0F);
        for (Wave w : waves) {
            float p = clamp01(w.age / w.dur);
            float r = w.maxR * easeOutCubic(p);
            float a = (1.0F - p) * 0.9F;
            float thick = Math.max(1.0F, w.thick * (1.0F - p));
            ring(g, w.x, w.y, r, r - thick, argb(w.color, a));
            ring(g, w.x, w.y, r - thick, r - thick - 3.0F, argb(w.color, a * 0.15F));
        }
        zPop(g);
    }

    private void drawSparks(GuiGraphics g) {
        zPush(g, 310.0F);
        for (Spark s : sparks) {
            float a = clamp01(s.life / s.max);
            int sz = Math.max(1, Math.round(s.size * (0.5F + 0.5F * a)));
            g.fill(Math.round(s.x), Math.round(s.y), Math.round(s.x) + sz, Math.round(s.y) + sz, argb(s.color, a));
        }
        zPop(g);
    }

    // ------------------------------------------------------------ HUD layers

    private void drawWave(GuiGraphics g, String text, float centerX, float y, float t, float alpha, int c1, int c2) {
        int total = font.width(text);
        float x = centerX - total / 2.0F;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            float wave = 0.5F + 0.5F * (float) Math.sin(t * 2.0F + i * 0.55F);
            int color = mix(c1, c2, wave);
            float yo = (float) Math.sin(t * 3.0F + i * 0.6F) * 1.2F;
            g.drawString(font, ch, Math.round(x), Math.round(y + yo), argb(color, alpha), true);
            x += font.width(ch);
        }
    }

    private void drawHeader(GuiGraphics g, float t) {
        float a = clamp01(openTime / 0.5F);
        if (a < 0.04F) {
            return;
        }
        zPush(g, 350.0F);
        g.pose().pushPose();
        g.pose().translate(width / 2.0F, 12.0F, 0.0F);
        g.pose().scale(1.6F, 1.6F, 1.0F);
        drawWave(g, title.getString().toUpperCase(Locale.ROOT), 0.0F, 0.0F, t, a, 0xFF9A3C, 0x7CC4FF);
        g.pose().popPose();
        g.drawCenteredString(font, Component.translatable("screen.stormforged.subtitle"), width / 2, 33,
                argb(0x9AA3B5, a * 0.9F));
        int lineY = 45;
        g.fill(width / 2 - 70, lineY, width / 2 + 70, lineY + 1, argb(0x7C8AB0, 0.35F * a));
        float sweep = ((t * 0.6F) % 1.0F);
        int sx = Math.round(width / 2.0F - 70.0F + 140.0F * sweep);
        g.fill(sx - 8, lineY, sx + 8, lineY + 1, argb(0xFFFFFF, 0.7F * a));
        zPop(g);
    }

    private boolean inRespec(double mx, double my) {
        int bw = 82;
        int bh = 16;
        int bx = width - 14 - bw;
        int by = height - 24;
        return mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
    }

    private void drawFooter(GuiGraphics g, int mx, int my, float t) {
        float a = clamp01((openTime - 0.2F) / 0.5F);
        if (a < 0.04F) {
            return;
        }
        zPush(g, 350.0F);
        int fy = height - 24;

        // ingots
        float bump = ingotBump > 0.0F ? (float) Math.sin((1.0F - ingotBump / 0.5F) * Math.PI) * 0.4F : 0.0F;
        g.pose().pushPose();
        g.pose().translate(22.0F, fy + 8.0F, 0.0F);
        float sc = 1.0F + bump;
        g.pose().scale(sc, sc, 1.0F);
        g.pose().translate(-8.0F, -8.0F, 0.0F);
        g.renderItem(PerkIcons.root(), 0, 0);
        g.pose().popPose();
        int numColor = bump > 0.01F ? mix(0xFFFFFF, 0xFFD54A, bump / 0.4F) : 0xFFFFFF;
        g.drawString(font, String.valueOf(Math.round(shownIngots)), 36, fy + 4, argb(numColor, a), true);
        g.drawString(font, Component.translatable("screen.stormforged.ingots"), 36, fy + 14, argb(0x7C8499, a), false);

        // perk counter
        String count = Component.translatable("screen.stormforged.perks_count",
                Math.round(shownCount), N).getString();
        g.drawCenteredString(font, count, width / 2, fy + 6, argb(0xC8D2FF, a));

        // respec button
        boolean over = inRespec(mx, my);
        respecHover += ((over ? 1.0F : 0.0F) - respecHover) * 0.25F;
        boolean armed = respecArmed > 0.0F;
        int bw = 82;
        int bh = 16;
        int bx = width - 14 - bw + (respecShake > 0.0F ? Math.round((float) Math.sin(respecShake * 60.0F) * 3.0F) : 0);
        float armPulse = 0.5F + 0.5F * (float) Math.sin(t * 8.0F);
        int border = armed ? mix(0xFF4D4D, 0xFFB3B3, armPulse) : mix(0x5A6483, 0xC8D2FF, respecHover);
        g.fill(bx - 1, fy - 1, bx + bw + 1, fy + bh + 1, argb(border, 0.5F + 0.5F * respecHover));
        g.fill(bx, fy, bx + bw, fy + bh, 0xF0101522);
        if (armed) {
            g.fill(bx, fy, bx + bw, fy + bh, argb(0xFF3030, 0.15F + 0.15F * armPulse));
        } else if (respecHover > 0.02F) {
            g.fill(bx, fy, bx + bw, fy + bh, argb(0xFFFFFF, 0.06F * respecHover));
        }
        Component label = Component.translatable(armed ? "screen.stormforged.respec_confirm" : "screen.stormforged.respec");
        g.drawCenteredString(font, label, bx + bw / 2, fy + 4, armed ? 0xFFFF9A9A : 0xFFE0E6F5);

        if (over && unlockedCount() > 0) {
            int refund = 0;
            for (Perk p : Perk.values()) {
                if (ClientPerks.has(p)) {
                    refund += p.cost;
                }
            }
            g.drawCenteredString(font, Component.translatable("screen.stormforged.respec_refund", refund),
                    bx + bw / 2, fy - 12, argb(0xC8D2FF, 0.9F));
        }

        // deny message
        if (denyMsg != null && denyAge < 2.0F) {
            float da = clamp01(1.0F - Math.max(0.0F, denyAge - 1.4F) / 0.6F) * clamp01(denyAge / 0.1F);
            g.drawCenteredString(font, denyMsg, width / 2, fy - 12, argb(0xFF6B6B, da));
        }
        zPop(g);
    }

    private void drawBanner(GuiGraphics g) {
        if (bannerMain == null || bannerAge > 2.7F) {
            return;
        }
        float in = easeOutCubic(bannerAge / 0.35F);
        float out = clamp01((bannerAge - 2.0F) / 0.6F);
        float a = in * (1.0F - out);
        if (a < 0.04F) {
            return;
        }
        float y = 54.0F - (1.0F - in) * 16.0F;
        zPush(g, 400.0F);
        g.drawCenteredString(font, bannerTop, width / 2, Math.round(y), argb(GOLD, a));
        g.pose().pushPose();
        g.pose().translate(width / 2.0F, y + 12.0F, 0.0F);
        float pop = 1.5F + (1.0F - in) * 0.6F;
        g.pose().scale(pop, pop, 1.0F);
        g.drawCenteredString(font, bannerMain, 0, 0, argb(bannerColor, a));
        g.pose().popPose();
        int half = Math.round(70.0F * in);
        g.fill(width / 2 - half, Math.round(y) + 28, width / 2 + half, Math.round(y) + 29, argb(bannerColor, a * 0.8F));
        float sweep = (bannerAge * 1.5F) % 1.0F;
        int sx = Math.round(width / 2.0F - half + half * 2.0F * sweep);
        g.fill(sx - 6, Math.round(y) + 28, sx + 6, Math.round(y) + 29, argb(0xFFFFFF, a));
        zPop(g);
    }

    private void drawTooltip(GuiGraphics g, int mx, int my, float t) {
        if (hovered < 0 || (dragging && dragMoved)) {
            return;
        }
        float a = hoverAnim[hovered];
        if (a < 0.05F) {
            return;
        }

        Component title;
        Component descText;
        Component status = null;
        int col;
        int statusColor = 0xFFFFFF;
        Perk perk = null;
        if (hovered == N) {
            title = Component.translatable("screen.stormforged.root");
            descText = Component.translatable("screen.stormforged.root.desc");
            col = GOLD;
        } else {
            perk = Perk.byId(hovered);
            title = Component.translatable(perk.nameKey());
            descText = Component.translatable(perk.descKey());
            col = perk.branch.color;
            if (ClientPerks.has(perk)) {
                status = Component.translatable("screen.stormforged.status.unlocked");
                statusColor = 0x7DFF9A;
            } else if (!parentUnlocked(perk)) {
                status = Component.translatable("screen.stormforged.status.requires",
                        Component.translatable(perk.parent().nameKey()));
                statusColor = 0xFF6B6B;
            } else {
                status = Component.translatable("screen.stormforged.status.available");
                statusColor = mix(0xFFD54A, 0xFFFFFF, 0.5F + 0.5F * (float) Math.sin(t * 5.0F));
            }
        }

        int w = 172;
        List<FormattedCharSequence> lines = font.split(descText, w - 14);
        boolean showCost = perk != null && !ClientPerks.has(perk);
        int h = 8 + 12 + 3 + lines.size() * 10 + 6 + (status != null ? 11 : 0) + (showCost ? 13 : 0) + 4;

        int x = mx + 14;
        if (x + w > width - 4) {
            x = mx - w - 14;
        }
        int y = my - 10 + Math.round((1.0F - a) * 6.0F);
        y = Mth.clamp(y, 4, Math.max(4, height - 4 - h));

        zPush(g, 800.0F);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, argb(col, 0.55F * a));
        g.fill(x, y, x + w, y + h, argb(0x0B0F1C, 0.96F * a));
        g.fill(x, y, x + w, y + 2, argb(col, a));
        g.drawString(font, title, x + 7, y + 7, argb(col, a), true);
        int ty = y + 22;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x + 7, ty, argb(0xD0D6E6, a), false);
            ty += 10;
        }
        ty += 6;
        if (status != null) {
            g.drawString(font, status, x + 7, ty, argb(statusColor, a), false);
            ty += 11;
        }
        if (showCost) {
            boolean afford = creative() || ingots() >= perk.cost;
            g.pose().pushPose();
            g.pose().translate(x + 7, ty - 1, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.renderItem(PerkIcons.root(), 0, 0);
            g.pose().popPose();
            Component cost = Component.translatable("screen.stormforged.cost", perk.cost, ingots());
            g.drawString(font, cost, x + 22, ty + 1, argb(afford ? 0x7DFF9A : 0xFF7B7B, a), false);
        }
        zPop(g);
    }

    // ------------------------------------------------------------ input

    private void attemptUnlock(Perk perk) {
        int i = perk.ordinal();
        if (ClientPerks.has(perk)) {
            pop[i] = 0.0F;
            playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.5F);
            return;
        }
        if (pending[i]) {
            return;
        }
        if (!parentUnlocked(perk)) {
            deny(perk, Component.translatable("screen.stormforged.status.requires",
                    Component.translatable(perk.parent().nameKey())));
            return;
        }
        if (!creative() && ingots() < perk.cost) {
            deny(perk, Component.translatable("screen.stormforged.need_ingots", perk.cost - ingots()));
            return;
        }
        ModNetwork.CHANNEL.sendToServer(new PerkUnlockPacket(perk.ordinal()));
        playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 0.7F);
    }

    private void respecClicked() {
        if (unlockedCount() == 0) {
            respecShake = 0.4F;
            playUi(ModSounds.PERK_DENY.get(), 1.0F, 0.6F);
            return;
        }
        if (respecArmed <= 0.0F) {
            respecArmed = 3.0F;
            playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 0.7F);
        } else {
            respecArmed = 0.0F;
            ModNetwork.CHANNEL.sendToServer(new PerkResetPacket());
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (inRespec(mx, my)) {
                respecClicked();
                return true;
            }
            if (hovered >= 0 && hovered < N) {
                attemptUnlock(Perk.byId(hovered));
                return true;
            }
        }
        dragging = true;
        dragMoved = false;
        dragDist = 0.0F;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            dragDist += (float) (Math.abs(dx) + Math.abs(dy));
            if (dragDist > 3.0F) {
                dragMoved = true;
            }
            if (dragMoved) {
                panX = Mth.clamp(panX + (float) dx, -300.0F, 300.0F);
                panY = Mth.clamp(panY + (float) dy, -260.0F, 340.0F);
                shiftEffects((float) dx, (float) dy);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        dragMoved = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        targetZoom = Mth.clamp(targetZoom + (float) delta * 0.08F, 0.7F, 1.5F);
        return true;
    }

    @Override
    public void onClose() {
        if (!closing) {
            closing = true;
            closeAge = 0.0F;
            playUi(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 0.5F);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keybinds.OPEN_PERKS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}

package wynos.customizer;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class Renderer {
    private static final Layer FALLBACK_CROSS = Layer.crosshairDefault();
    private static final Layer FALLBACK_ATTACK = Layer.indicatorDefault();
    static {
        FALLBACK_CROSS.adaptive = true;
        FALLBACK_CROSS.useTarget = false;
        FALLBACK_ATTACK.useTarget = false;
    }

    /** Returns false when vanilla should draw its own crosshair. */
    public static boolean renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        if (!c.crosshair.enabled && !c.indicator.enabled) return false;
        if (mc.player == null || mc.level == null || mc.player.isSpectator()
                || !mc.options.getCameraType().isFirstPerson() || mc.getDebugOverlay().showDebugScreen()) return false;

        boolean target = mc.crosshairPickEntity instanceof LivingEntity;
        double bg = backgroundLuminance(mc);
        double scale = mc.getWindow().getGuiScale();
        int cx = mc.getWindow().getWidth() / 2, cy = mc.getWindow().getHeight() / 2;

        Compat.push(g, (float) (1.0 / scale));
        Layer cross = c.crosshair.enabled ? c.crosshair : FALLBACK_CROSS;
        draw(g, cross, cx, cy, color(cross, target, bg), 1f);
        float progress = mc.player.getAttackStrengthScale(0f);
        Layer atk = c.indicator.enabled ? c.indicator : FALLBACK_ATTACK;
        if (progress < 1f || !atk.hideWhenFull) draw(g, atk, cx, cy, color(atk, target, bg), progress);
        Compat.pop(g);
        return true;
    }

    /** Draws in real screen pixels; the caller has already applied the 1/guiScale transform. */
    public static void draw(GuiGraphics g, Layer l, int cx, int cy, int argb, float progress) {
        int x = cx - l.size / 2 + l.offX, y = cy - l.size / 2 + l.offY;
        if (!l.indicator || progress >= 1f) {
            fill(g, l.rects(l.size), x, y, argb);
            return;
        }
        fill(g, l.rects(l.size), x, y, argb & 0x00FFFFFF | 0x50000000);
        fill(g, l.progressRects(l.size, (int) (progress * 64)), x, y, argb);
    }

    private static void fill(GuiGraphics g, List<int[]> rects, int x, int y, int argb) {
        for (int[] r : rects) g.fill(x + r[0], y + r[1], x + r[0] + r[2], y + r[1] + r[3], argb);
    }

    public static int color(Layer l, boolean target, double background) {
        int rgb = parse(target && l.useTarget ? l.targetColor : l.color);
        if (l.adaptive) rgb = adapt(rgb, background);
        return 0xFF000000 | rgb;
    }

    public static int parse(String hex) {
        try {
            return Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }

    /** Darker shade on bright backgrounds, lighter shade for dark colors on dark backgrounds. */
    private static int adapt(int rgb, double background) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        double own = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255;
        if (background > 0.5) {
            r = r * 35 / 100; g = g * 35 / 100; b = b * 35 / 100;
        } else if (own < 0.35) {
            r += (255 - r) * 55 / 100; g += (255 - g) * 55 / 100; b += (255 - b) * 55 / 100;
        }
        return r << 16 | g << 8 | b;
    }

    /** Estimated brightness (0..1) of what is behind the crosshair: block map color and light, or the sky. */
    private static double backgroundLuminance(Minecraft mc) {
        HitResult hit = mc.player.pick(96, 0f, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            int rgb = state.getMapColor(mc.level, pos).col;
            if (rgb == 0) return 0.6; // glass and other blocks without a map color
            double lum = (0.2126 * (rgb >> 16 & 255) + 0.7152 * (rgb >> 8 & 255) + 0.0722 * (rgb & 255)) / 255;
            int light = mc.level.getMaxLocalRawBrightness(pos.relative(block.getDirection()));
            return lum * (0.3 + 0.7 * light / 15.0);
        }
        boolean day = mc.level.dimension() == Level.OVERWORLD && mc.level.getDayTime() % 24000 < 12500;
        return day ? 0.75 : 0.1;
    }
}

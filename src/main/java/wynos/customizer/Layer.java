package wynos.customizer;

import java.util.ArrayList;
import java.util.Base64;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One drawable element: the crosshair or the attack indicator. */
public class Layer {
    public static final String[] CROSS_SHAPES = {"CROSS", "CROSS_DOT", "DOT", "CIRCLE", "CIRCLE_DOT", "SQUARE", "X", "T", "ARROW", "CHEVRON", "CUSTOM"};
    public static final String[] ATTACK_SHAPES = {"BAR", "CIRCLE", "ARC", "SQUARE", "CHEVRON", "CUSTOM"};
    public static final String[] FILLS = {"RADIAL", "LEFT_RIGHT", "BOTTOM_UP"};

    public boolean indicator = false;
    public boolean enabled = true;
    public String shape = "CROSS";
    public int res = 32, size = 32, thickness = 2, length = 7, gap = 3, offX = 0, offY = 0;
    public String color = "#FFFFFF", targetColor = "#FF2A2A";
    public boolean useTarget = true, adaptive = false, hideWhenFull = true;
    public String fill = "RADIAL";
    public String data = "", customData = "";
    public int customRes = 32;

    private transient BitSet bits = new BitSet();
    private transient int builtSize = -1;
    private transient List<int[]> full;
    private transient final Map<Integer, List<int[]>> partial = new HashMap<>();

    public static Layer crosshairDefault() {
        Layer l = new Layer();
        l.generate();
        return l;
    }

    public static Layer indicatorDefault() {
        Layer l = new Layer();
        l.indicator = true;
        l.shape = "BAR";
        l.length = 9;
        l.thickness = 3;
        l.gap = 0;
        l.offY = 28;
        l.generate();
        return l;
    }

    public void pack() { data = Base64.getEncoder().encodeToString(bits.toByteArray()); }

    public void unpack() {
        bits = BitSet.valueOf(Base64.getDecoder().decode(data));
        dirty();
    }

    /** Switches the preset without losing the hand-drawn picture. */
    public void setShape(String next) {
        if (shape.equals("CUSTOM")) {
            customData = Base64.getEncoder().encodeToString(bits.toByteArray());
            customRes = res;
        }
        shape = next;
        if (next.equals("CUSTOM") && !customData.isEmpty()) {
            bits = scale(BitSet.valueOf(Base64.getDecoder().decode(customData)), customRes, res);
            dirty();
        } else {
            generate();
        }
    }

    public void dirty() {
        builtSize = -1;
        full = null;
        partial.clear();
    }

    public void clear() {
        shape = "CUSTOM";
        bits.clear();
        dirty();
    }

    public void set(int x, int y, boolean on) {
        if (x < 0 || y < 0 || x >= res || y >= res) return;
        shape = "CUSTOM";
        bits.set(y * res + x, on);
        dirty();
    }

    public void setResolution(int n) {
        if (!shape.equals("CUSTOM")) {
            res = n;
            generate();
            return;
        }
        BitSet out = scale(bits, res, n);
        res = n;
        bits = out;
        dirty();
    }

    private static BitSet scale(BitSet src, int from, int to) {
        BitSet out = new BitSet(to * to);
        if (to < from) {
            // any set source pixel keeps the target pixel, so thin lines survive
            for (int i = src.nextSetBit(0); i >= 0; i = src.nextSetBit(i + 1))
                out.set((i / from) * to / from * to + (i % from) * to / from);
        } else {
            for (int y = 0; y < to; y++)
                for (int x = 0; x < to; x++)
                    if (src.get(y * from / to * from + x * from / to)) out.set(y * to + x);
        }
        return out;
    }

    /** Rebuilds the bitmap from the preset. Units are 1/32 of the canvas. */
    public void generate() {
        if (shape.equals("CUSTOM")) return;
        bits = new BitSet(res * res);
        double unit = res / 32.0;
        int tp = (int) Math.max(1, Math.round(thickness * unit));
        double c = res / 2.0 + (tp % 2 == 1 ? 0.5 : 0);
        double h = tp / unit / 2.0 + 0.001;
        for (int y = 0; y < res; y++)
            for (int x = 0; x < res; x++)
                if (inside((x + 0.5 - c) / unit, (y + 0.5 - c) / unit, h)) bits.set(y * res + x);
        dirty();
    }

    private boolean inside(double u, double v, double h) {
        double au = Math.abs(u), av = Math.abs(v), d = Math.hypot(u, v), L = length, g = gap;
        boolean dot = au <= h && av <= h;
        boolean cut = g > 0 && (au < g / 2 || av < g / 2);
        boolean ring = Math.abs(d - L) <= h && !cut;
        boolean cross = (au <= h && av >= g && av <= g + L) || (av <= h && au >= g && au <= g + L);
        return switch (shape) {
            case "CROSS" -> cross;
            case "CROSS_DOT" -> cross || dot;
            case "DOT" -> d <= Math.max(h, thickness / 1.5);
            case "CIRCLE" -> ring;
            case "CIRCLE_DOT" -> ring || d <= h + 0.3;
            case "SQUARE" -> Math.abs(Math.max(au, av) - L) <= h && !cut;
            case "X" -> {
                double a = Math.abs(u + v) / Math.sqrt(2), b = Math.abs(u - v) / Math.sqrt(2);
                yield (a <= h && b >= g && b <= g + L) || (b <= h && a >= g && a <= g + L);
            }
            case "T" -> cross && !(v < 0 && au <= h && av > h);
            case "ARROW" -> (au <= h && av <= L) || segment(au, v, 0, -L, L * 0.6, -L * 0.35) <= h;
            case "CHEVRON" -> segment(au, v, 0, g, L * 0.75, g + L * 0.6) <= h;
            case "BAR" -> au <= L && av <= h && au >= g / 2;
            case "ARC" -> Math.abs(d - L) <= h && v >= 0 && au >= g / 2;
            default -> false;
        };
    }

    private static double segment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy + 1e-9)));
        return Math.hypot(px - ax - t * dx, py - ay - t * dy);
    }

    /** Rectangles {x, y, w, h} covering the bitmap drawn at s by s pixels. */
    public List<int[]> rects(int s) {
        if (builtSize != s || full == null) {
            partial.clear();
            builtSize = s;
            full = merge(s == res ? bits : scale(bits, res, s), s);
        }
        return full;
    }

    /** Only the part filled at the given progress (0..64). */
    public List<int[]> progressRects(int s, int step) {
        rects(s);
        return partial.computeIfAbsent(step, k -> {
            BitSet b = s == res ? (BitSet) bits.clone() : scale(bits, res, s);
            double p = k / 64.0;
            int minX = s, maxX = 0, minY = s, maxY = 0;
            for (int i = b.nextSetBit(0); i >= 0; i = b.nextSetBit(i + 1)) {
                minX = Math.min(minX, i % s); maxX = Math.max(maxX, i % s);
                minY = Math.min(minY, i / s); maxY = Math.max(maxY, i / s);
            }
            for (int i = b.nextSetBit(0); i >= 0; i = b.nextSetBit(i + 1)) {
                int x = i % s, y = i / s;
                double at = switch (fill) {
                    case "LEFT_RIGHT" -> (x - minX + 0.5) / (maxX - minX + 1);
                    case "BOTTOM_UP" -> (maxY - y + 0.5) / (maxY - minY + 1);
                    default -> (Math.atan2(x + 0.5 - s / 2.0, s / 2.0 - y - 0.5) / (2 * Math.PI) + 1) % 1;
                };
                if (at > p) b.clear(i);
            }
            return merge(b, s);
        });
    }

    private static List<int[]> merge(BitSet b, int n) {
        List<int[]> out = new ArrayList<>();
        Map<Long, int[]> above = new HashMap<>();
        for (int y = 0; y < n; y++) {
            Map<Long, int[]> row = new HashMap<>();
            int end = (y + 1) * n;
            for (int i = b.nextSetBit(y * n); i >= 0 && i < end; ) {
                int stop = Math.min(b.nextClearBit(i), end);
                int x = i - y * n, w = stop - i;
                long key = (long) x << 32 | w;
                int[] r = above.get(key);
                if (r != null) r[3]++;
                else out.add(r = new int[] {x, y, w, 1});
                row.put(key, r);
                i = b.nextSetBit(stop);
            }
            above = row;
        }
        return out;
    }
}

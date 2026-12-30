package wynos.customizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class EditorScreen extends Screen {
    private static final int[] RESOLUTIONS = {16, 32, 64, 128, 256, 512};
    private record Label(int x, int y, int w, Supplier<String> text) {}

    private final List<Label> labels = new ArrayList<>();
    private boolean attack, lightPreview;
    private int brush = 1;
    private double zoom = 1, camX, camY;
    private int canX, canY, side;
    private boolean wasDown = true;
    private boolean painting, erasing, panning;
    private double lastX, lastY;

    public EditorScreen() {
        super(Component.literal("Customizer (Cross & Attack)"));
    }

    private Layer layer() {
        return attack ? Config.INSTANCE.indicator : Config.INSTANCE.crosshair;
    }

    @Override
    protected void init() {
        labels.clear();
        Layer l = layer();
        side = Math.max(80, Math.min(width - 244, height - 46));
        canX = (width - side) / 2;
        canY = 26;
        resetView();

        button(width / 2 - 154, 4, 100, "Crosshair", () -> { attack = false; rebuildWidgets(); });
        button(width / 2 - 50, 4, 100, "Attack Indicator", () -> { attack = true; rebuildWidgets(); });
        button(width / 2 + 54, 4, 100, "Done", this::onClose);

        int x = 4, y = 26;
        toggle(x, y, "Enabled", l.enabled, () -> l.enabled = !l.enabled);
        String[] shapes = attack ? Layer.ATTACK_SHAPES : Layer.CROSS_SHAPES;
        stepper(x, y += 17, () -> l.shape.replace('_', ' '), d -> {
            int i = Math.floorMod(Arrays.asList(shapes).indexOf(l.shape) + d, shapes.length);
            l.setShape(shapes[i]);
        });
        stepper(x, y += 17, () -> "Canvas: " + l.res + "x", d -> {
            int i = Arrays.binarySearch(RESOLUTIONS, l.res);
            l.setResolution(RESOLUTIONS[clamp(i + d, 0, RESOLUTIONS.length - 1)]);
            resetView();
        });
        stepper(x, y += 17, () -> "Brush: " + brush, d -> brush = clamp(d > 0 ? brush * 2 : brush / 2, 1, 64));
        stepper(x, y += 17, () -> "Zoom: " + (int) zoom + "x", d -> zoom = Math.max(1, Math.min(64, d > 0 ? zoom * 2 : zoom / 2)));
        button(x, y += 17, 110, "Reset view", this::resetView);
        button(x, y += 17, 110, "Clear canvas", l::clear);
        button(x, y += 17, 110, "Preview BG", () -> lightPreview = !lightPreview);

        x = width - 114;
        y = 26;
        stepper(x, y, () -> "Size: " + l.size + "px", d -> l.size = clamp(l.size + d * 4, 8, 512));
        stepper(x, y += 17, () -> "Thickness: " + l.thickness, d -> { l.thickness = clamp(l.thickness + d, 1, 12); l.generate(); });
        stepper(x, y += 17, () -> "Length: " + l.length, d -> { l.length = clamp(l.length + d, 1, 15); l.generate(); });
        stepper(x, y += 17, () -> "Gap: " + l.gap, d -> { l.gap = clamp(l.gap + d, 0, 14); l.generate(); });
        stepper(x, y += 17, () -> "Pos X: " + l.offX, d -> l.offX = clamp(l.offX + d * 2, -600, 600));
        stepper(x, y += 17, () -> "Pos Y: " + l.offY, d -> l.offY = clamp(l.offY + d * 2, -400, 400));
        toggle(x, y += 17, "Adaptive color", l.adaptive, () -> l.adaptive = !l.adaptive);
        hexBox(x, y += 17, "Color", l.color, v -> l.color = v);
        toggle(x, y += 17, "Target color", l.useTarget, () -> l.useTarget = !l.useTarget);
        hexBox(x, y += 17, "Target", l.targetColor, v -> l.targetColor = v);
        if (attack) {
            stepper(x, y += 17, () -> l.fill.replace('_', ' '), d -> {
                l.fill = Layer.FILLS[Math.floorMod(Arrays.asList(Layer.FILLS).indexOf(l.fill) + d, Layer.FILLS.length)];
                l.dirty();
            });
            toggle(x, y += 17, "Hide when full", l.hideWhenFull, () -> l.hideWhenFull = !l.hideWhenFull);
        }
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 16).build());
    }

    private void toggle(int x, int y, String name, boolean on, Runnable flip) {
        button(x, y, 110, name + ": " + (on ? "ON" : "OFF"), () -> { flip.run(); rebuildWidgets(); });
    }

    private void stepper(int x, int y, Supplier<String> text, IntConsumer change) {
        button(x, y, 16, "<", () -> change.accept(-1));
        button(x + 94, y, 16, ">", () -> change.accept(1));
        labels.add(new Label(x + 16, y + 4, 78, text));
    }

    private void hexBox(int x, int y, String name, String value, java.util.function.Consumer<String> save) {
        labels.add(new Label(x, y + 4, 40, () -> name));
        EditBox box = new EditBox(font, x + 42, y, 68, 16, Component.literal(name + " HEX"));
        box.setMaxLength(7);
        box.setValue(value);
        box.setResponder(s -> {
            if (s.matches("#?[0-9a-fA-F]{6}")) save.accept(s.startsWith("#") ? s : "#" + s);
        });
        addRenderableWidget(box);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private void resetView() {
        zoom = 1;
        camX = camY = layer().res / 2.0;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xE0101016);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        input();
        for (Label t : labels)
            g.drawString(font, t.text.get(), t.x + (t.w - font.width(t.text.get())) / 2, t.y, 0xFFFFFFFF);
        drawCanvas(g);
        drawPreview(g);
        g.drawString(font, "LMB draw | RMB erase | MMB move | wheel zoom", canX, canY + side + 6, 0xFFAAAAAA);
    }

    private double mouseGuiX() {
        return minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
    }

    private double mouseGuiY() {
        return minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight();
    }

    private boolean overCanvas(double x, double y) {
        return x >= canX && y >= canY && x < canX + side && y < canY + side;
    }

    /** GUI units per canvas pixel. */
    private double cell() {
        return side * zoom / layer().res;
    }

    // Polled with GLFW so the same code works on every supported version.
    private void input() {
        long window = GLFW.glfwGetCurrentContext();
        boolean left = GLFW.glfwGetMouseButton(window, 0) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(window, 1) == GLFW.GLFW_PRESS;
        boolean middle = GLFW.glfwGetMouseButton(window, 2) == GLFW.GLFW_PRESS;
        boolean down = left || right || middle;
        double mx = mouseGuiX(), my = mouseGuiY();
        double px = camX + (mx - canX - side / 2.0) / cell();
        double py = camY + (my - canY - side / 2.0) / cell();
        if (down && !wasDown && overCanvas(mx, my)) {
            panning = middle;
            erasing = right;
            painting = !middle;
            lastX = panning ? mx : px;
            lastY = panning ? my : py;
        }
        if (!down) painting = panning = false;
        if (panning) {
            camX -= (mx - lastX) / cell();
            camY -= (my - lastY) / cell();
            lastX = mx;
            lastY = my;
        } else if (painting && overCanvas(mx, my)) {
            int steps = (int) Math.max(1, Math.ceil(Math.max(Math.abs(px - lastX), Math.abs(py - lastY))));
            for (int i = 0; i <= steps; i++) stamp(lastX + (px - lastX) * i / steps, lastY + (py - lastY) * i / steps);
            lastX = px;
            lastY = py;
        }
        wasDown = down;
    }

    private void stamp(double x, double y) {
        int sx = (int) Math.floor(x - (brush - 1) / 2.0), sy = (int) Math.floor(y - (brush - 1) / 2.0);
        for (int dy = 0; dy < brush; dy++)
            for (int dx = 0; dx < brush; dx++) layer().set(sx + dx, sy + dy, !erasing);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (!overCanvas(mx, my)) return super.mouseScrolled(mx, my, horizontal, vertical);
        double dx = mx - canX - side / 2.0, dy = my - canY - side / 2.0;
        double px = camX + dx / cell(), py = camY + dy / cell();
        zoom = Math.max(1, Math.min(64, vertical > 0 ? zoom * 1.5 : zoom / 1.5));
        camX = px - dx / cell();
        camY = py - dy / cell();
        return true;
    }

    private void drawCanvas(GuiGraphics g) {
        Layer l = layer();
        double s = minecraft.getWindow().getGuiScale();
        g.fill(canX - 1, canY - 1, canX + side + 1, canY + side + 1, 0xFF6A6A78);
        g.fill(canX, canY, canX + side, canY + side, 0xFF202028);
        g.enableScissor(canX, canY, canX + side, canY + side);
        Compat.push(g, (float) (1 / s));
        double c = cell() * s;
        double ox = (canX + side / 2.0) * s - camX * c, oy = (canY + side / 2.0) * s - camY * c;
        int color = 0xFF000000 | Renderer.parse(l.color);
        for (int[] r : l.rects(l.res)) {
            int x0 = (int) Math.round(ox + r[0] * c), y0 = (int) Math.round(oy + r[1] * c);
            int x1 = (int) Math.round(ox + (r[0] + r[2]) * c), y1 = (int) Math.round(oy + (r[1] + r[3]) * c);
            g.fill(x0, y0, Math.max(x0 + 1, x1), Math.max(y0 + 1, y1), color);
        }
        int top = (int) Math.round(oy), bottom = (int) Math.round(oy + l.res * c);
        int first = (int) Math.round(ox), last = (int) Math.round(ox + l.res * c);
        // pixel grid once pixels are big enough, plus the center guides
        for (int i = 0; i <= l.res; i++) {
            boolean middle = i == l.res / 2;
            if (c < 6 && !middle && i != 0 && i != l.res) continue;
            int x = (int) Math.round(ox + i * c), y = (int) Math.round(oy + i * c);
            int line = middle ? 0x8000FFFF : 0x30FFFFFF;
            g.fill(x, top, x + 1, bottom, line);
            g.fill(first, y, last, y + 1, line);
        }
        Compat.pop(g);
        g.disableScissor();
    }

    private void drawPreview(GuiGraphics g) {
        int x = 4, y = 164, w = 110, h = height - y - 4;
        if (h < 30) return;
        g.fill(x, y, x + w, y + h, lightPreview ? 0xFFF0F0F0 : 0xFF2B3A2B);
        g.enableScissor(x, y, x + w, y + h);
        double s = minecraft.getWindow().getGuiScale();
        Compat.push(g, (float) (1 / s));
        int cx = (int) ((x + w / 2.0) * s), cy = (int) ((y + h / 2.0) * s);
        double bg = lightPreview ? 0.95 : 0.2;
        // every other two seconds the preview shows the on-target color
        boolean target = System.currentTimeMillis() / 2000 % 2 == 1;
        Layer c = Config.INSTANCE.crosshair, a = Config.INSTANCE.indicator;
        if (c.enabled) Renderer.draw(g, c, cx, cy, Renderer.color(c, target, bg), 1f);
        if (a.enabled) Renderer.draw(g, a, cx, cy, Renderer.color(a, target, bg), (System.currentTimeMillis() % 1500) / 1500f);
        Compat.pop(g);
        g.disableScissor();
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

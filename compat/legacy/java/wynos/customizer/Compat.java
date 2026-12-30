package wynos.customizer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** Code that differs between Minecraft versions. */
public final class Compat {
    public static KeyMapping openKey() {
        String cat = "key.category.customizer.main";
        return new KeyMapping("key.customizer.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
    }
    public static void push(GuiGraphics g, float s) { g.pose().pushPose(); g.pose().scale(s, s, 1f); }
    public static void pop(GuiGraphics g) { g.pose().popPose(); }
}

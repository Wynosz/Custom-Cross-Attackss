package wynos.customizer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Code that differs between Minecraft versions. */
public final class Compat {
    public static KeyMapping openKey() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("customizer", "main"));
        return new KeyMapping("key.customizer.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
    }
    public static void push(GuiGraphics g, float s) { g.pose().pushMatrix(); g.pose().scale(s, s); }
    public static void pop(GuiGraphics g) { g.pose().popMatrix(); }
}

package wynos.customizer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

public class CustomizerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping open = KeyBindingHelper.registerKeyBinding(Compat.openKey());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new EditorScreen());
            }
        });
    }
}

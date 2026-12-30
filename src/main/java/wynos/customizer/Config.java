package wynos.customizer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public Layer crosshair = Layer.crosshairDefault();
    public Layer indicator = Layer.indicatorDefault();

    public static Config INSTANCE = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("customizer.json");
    }

    public static void load() {
        try {
            if (Files.exists(path())) {
                Config c = GSON.fromJson(Files.readString(path()), Config.class);
                c.crosshair.unpack();
                c.indicator.unpack();
                INSTANCE = c;
            }
        } catch (Exception e) {
            System.err.println("[Customizer] Could not read config, using defaults: " + e);
        }
    }

    public static void save() {
        try {
            INSTANCE.crosshair.pack();
            INSTANCE.indicator.pack();
            Files.writeString(path(), GSON.toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[Customizer] Could not save config: " + e);
        }
    }
}

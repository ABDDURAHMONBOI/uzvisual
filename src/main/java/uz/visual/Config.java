package uz.visual;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public static final Map<String, Boolean> ON = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("uzvisual.properties");
    static {
        for (String k : new String[]{"Watermark", "Koordinata", "Keystrokes", "Armor HUD", "Effektlar", "Target HUD", "Jump Circle", "Hit Particles"})
            ON.put(k, true);
    }
    public static boolean on(String k) { return ON.get(k); }
    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) { p.load(r); } catch (IOException ignored) { return; }
        ON.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, "true")));
    }
    public static void save() {
        Properties p = new Properties();
        ON.forEach((k, v) -> p.setProperty(k, v.toString()));
        try (Writer w = Files.newBufferedWriter(FILE)) { p.store(w, "UzVisual"); } catch (IOException ignored) {}
    }
}

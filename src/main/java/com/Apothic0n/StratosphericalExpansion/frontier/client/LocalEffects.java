package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.SettingsFiles;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;

/** Local display preferences. Never sent to a server or written into a world. */
public enum LocalEffects {
    FOG, SPLASH, SPRAY, SMOKE, SKY, SOUNDS, SPRINGS;

    public static boolean still() {
        return !SPRINGS.visible() || net.minecraft.client.Minecraft.getInstance().options.screenEffectScale().get()==0;
    }

    private static final class Preferences {
        static final Path FILE = SettingsFiles.configDirectory().resolve("effects.properties");
        static final EnumSet<LocalEffects> hidden = read(FILE);
    }

    String key() { return name().toLowerCase(Locale.ROOT); }

    public boolean visible() { return !Preferences.hidden.contains(this); }

    boolean setVisible(boolean value) {
        if (value) Preferences.hidden.remove(this);
        else Preferences.hidden.add(this);
        try {
            write(Preferences.FILE, Preferences.hidden);
            return true;
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save local effects", e);
            return false;
        }
    }

    static EnumSet<LocalEffects> read(Path file) {
        var hidden = EnumSet.noneOf(LocalEffects.class);
        if (!Files.isRegularFile(file)) return hidden;
        var props = new Properties();
        try (var input = Files.newInputStream(file)) {
            props.load(input);
            for (var effect : values())
                if ("false".equalsIgnoreCase(props.getProperty(effect.key()))) hidden.add(effect);
        } catch (IOException | IllegalArgumentException e) {
            LogUtils.getLogger().warn("Could not load local effects", e);
        }
        return hidden;
    }

    static void write(Path file, EnumSet<LocalEffects> hidden) throws IOException {
        var props = new Properties();
        for (var effect : values()) props.setProperty(effect.key(), String.valueOf(!hidden.contains(effect)));
        Files.createDirectories(file.getParent());
        try (var output = Files.newOutputStream(file)) {
            props.store(output,"Stratospherical Frontier - client only");
        }
    }
}

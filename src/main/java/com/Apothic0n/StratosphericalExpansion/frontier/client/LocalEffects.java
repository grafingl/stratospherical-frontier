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

    public enum Quality {
        LOW(8,24,12,1,8,64), MEDIUM(16,44,24,3,16,192), HIGH(48,64,40,5,32,384);
        public final int range;
        final int steps, sections, wet, particles, sites;
        Quality(int steps,int range,int sections,int wet,int particles,int sites) {
            this.steps=steps; this.range=range; this.sections=sections;
            this.wet=wet; this.particles=particles; this.sites=sites;
        }
        String key() { return "quality."+name().toLowerCase(Locale.ROOT); }
        int fogSteps(int world) { return Math.min(world,steps); }
        static Quality parse(String value) {
            try { return valueOf(value.trim().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { return HIGH; }
        }
    }

    static final java.util.List<Integer> RADII=java.util.List.of(0,6,12,20);
    static int viewRadius(boolean ownView,boolean firstPerson,boolean detached,int radius) {
        return ownView && firstPerson && !detached ? radius : 0;
    }
    static int radius() { return Preferences.radius; }
    static boolean setRadius(int value) {
        Preferences.radius=value;
        return save();
    }
    private static final class Preferences {
        static int radius=12;
        static Quality quality = Quality.HIGH;
        static final Path FILE = SettingsFiles.configDirectory().resolve("effects.properties");
        static final EnumSet<LocalEffects> hidden = read(FILE,q -> quality=q,r -> radius=r);
    }

    String key() { return name().toLowerCase(Locale.ROOT); }

    public boolean visible() { return !Preferences.hidden.contains(this); }

    boolean setVisible(boolean value) {
        if (value) Preferences.hidden.remove(this);
        else Preferences.hidden.add(this);
        return save();
    }
    public static Quality quality() { return Preferences.quality; }
    static boolean setQuality(Quality value) {
        Preferences.quality=value;
        return save();
    }
    private static boolean save() {
        try {
            write(Preferences.FILE, Preferences.hidden,quality(),radius());
            return true;
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save local effects", e);
            return false;
        }
    }

    static EnumSet<LocalEffects> read(Path file) {
        return read(file,q -> {});
    }
    static EnumSet<LocalEffects> read(Path file,java.util.function.Consumer<Quality> quality) {
        return read(file,quality,r -> {});
    }
    static EnumSet<LocalEffects> read(Path file,java.util.function.Consumer<Quality> quality,
                                      java.util.function.IntConsumer radius) {
        var hidden = EnumSet.noneOf(LocalEffects.class);
        if (!Files.isRegularFile(file)) return hidden;
        var props = new Properties();
        try (var input = Files.newInputStream(file)) {
            props.load(input);
            String saved=props.getProperty("clearRadius","12");
            radius.accept(RADII.stream().filter(r -> r.toString().equals(saved)).findFirst().orElse(12));
            quality.accept(Quality.parse(props.getProperty("quality","high")));
            for (var effect : values())
                if ("false".equalsIgnoreCase(props.getProperty(effect.key()))) hidden.add(effect);
        } catch (IOException | IllegalArgumentException e) {
            LogUtils.getLogger().warn("Could not load local effects", e);
        }
        return hidden;
    }

    static void write(Path file, EnumSet<LocalEffects> hidden) throws IOException {
        write(file,hidden,Quality.HIGH);
    }
    static void write(Path file, EnumSet<LocalEffects> hidden,Quality quality) throws IOException {
        write(file,hidden,quality,12);
    }
    static void write(Path file,EnumSet<LocalEffects> hidden,Quality quality,int radius) throws IOException {
        var props = new Properties();
        props.setProperty("clearRadius",Integer.toString(radius));
        props.setProperty("quality",quality.name());
        for (var effect : values()) props.setProperty(effect.key(), String.valueOf(!hidden.contains(effect)));
        Files.createDirectories(file.getParent());
        try (var output = Files.newOutputStream(file)) {
            props.store(output,"Stratospherical Frontier - client only");
        }
    }
}

package dev.blazenyx.replaycam;

import dev.blazenyx.replaycam.core.CameraPath;
import dev.blazenyx.replaycam.core.Clip;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The Enter Cinematics, Shaders and Export Settings menus. */
public final class Screens2 {
    private Screens2() {}

    private abstract static class Base extends Screen {
        protected final Screen parent;

        Base(String title, Screen parent) {
            super(Component.literal(title));
            this.parent = parent;
        }

        protected Button add(String label, int x, int y, int w, Button.OnPress action) {
            return addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, w, 20).build());
        }

        protected void cycle(int row, Supplier<String> label, Runnable next) {
            add(label.get(), width / 2 - 100, 32 + row * 22, 200, b -> {
                next.run();
                b.setMessage(Component.literal(label.get()));
            });
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            super.render(g, mouseX, mouseY, delta);
            g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }

    /** A paged list of names; subclasses decide what a click does. */
    private abstract static class Paged extends Base {
        private int page;

        Paged(String title, Screen parent) { super(title, parent); }

        abstract List<String> items();
        abstract void pick(String item);

        @Override
        protected void init() {
            List<String> all = items();
            int per = Math.max(1, (height - 90) / 22);
            int pages = Math.max(1, (all.size() + per - 1) / per);
            page = Math.min(page, pages - 1);
            for (int i = 0; i < per && page * per + i < all.size(); i++) {
                String item = all.get(page * per + i);
                add(item, width / 2 - 130, 32 + i * 22, 260, b -> pick(item));
            }
            int y = height - 28;
            add("<", width / 2 - 130, y, 30, b -> { if (page > 0) { page--; rebuildWidgets(); } });
            add(">", width / 2 - 96, y, 30, b -> { if (page < pages - 1) { page++; rebuildWidgets(); } });
            add("Back", width / 2 + 70, y, 60, b -> onClose());
            footer(y);
        }

        void footer(int y) {}
    }

    private static List<String> names(Path dir, String suffix) {
        List<String> out = new ArrayList<>();
        try {
            Files.createDirectories(dir);
            try (var files = Files.list(dir)) {
                files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(suffix)).forEach(out::add);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return out;
    }

    public static final class ExportChooser extends Base {
        public ExportChooser(Screen parent) { super("Export", parent); }

        @Override
        protected void init() {
            add("Cinematic Clips", width / 2 - 100, 40, 200, b -> minecraft.setScreen(new ExportList(this, true)));
            add("Recorded Clips", width / 2 - 100, 66, 200, b -> minecraft.setScreen(new ExportList(this, false)));
            add("Back", width / 2 - 100, 100, 200, b -> onClose());
        }
    }

    /** Cinematics export with the chosen shader; recorded clips export as they were seen. */
    private static final class ExportList extends Paged {
        private final boolean cinematic;

        ExportList(Screen parent, boolean cinematic) {
            super(cinematic ? "Export a Cinematic Clip" : "Export a Recorded Clip", parent);
            this.cinematic = cinematic;
        }

        @Override
        List<String> items() {
            return clipFiles(cinematic ? "cinematic-" : "clip-");
        }

        @Override
        void pick(String item) {
            try {
                Clip clip = Clip.load(Recorder.folder().resolve(item));
                minecraft.setScreen(null);
                Cinema.exit();
                Exporter.start(clip, clip.camera, CameraPath.Style.SMOOTH_GLIDE, cinematic);
            } catch (IOException | RuntimeException e) {
                e.printStackTrace();
                Cinema.say("Could not export " + item);
            }
        }
    }

    private static List<String> clipFiles(String prefix) {
        List<String> out = names(Recorder.folder(), ".replay");
        out.removeIf(n -> !n.startsWith(prefix));
        out.sort(Comparator.comparing((String n) -> n.substring(n.indexOf('-') + 1)).reversed());
        return out;
    }

    public static final class Cinematics extends Paged {
        public Cinematics(Screen parent) { super("Enter Cinematics", parent); }

        @Override
        List<String> items() {
            return clipFiles("");
        }

        @Override
        void pick(String item) {
            try {
                Clip clip = Clip.load(Recorder.folder().resolve(item));
                minecraft.setScreen(null);
                Cinema.enter(clip);
            } catch (IOException | RuntimeException e) {
                e.printStackTrace();
                Cinema.say("Could not read " + item);
            }
        }

        @Override
        void footer(int y) {
            add("Shaders", width / 2 - 60, y, 60, b -> minecraft.setScreen(new ShaderList(this)));
            add("Settings", width / 2 + 4, y, 62, b -> minecraft.setScreen(new Export(this)));
        }
    }

    public static final class ShaderList extends Paged {
        private static final String KEEP = "Keep current (no change)";

        public ShaderList(Screen parent) { super("Export Shader", parent); }

        private static Path folder() {
            return FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
        }

        @Override
        List<String> items() {
            List<String> out = names(folder(), "");
            out.removeIf(n -> n.endsWith(".txt"));
            Collections.sort(out);
            out.add(0, KEEP);
            return out;
        }

        @Override
        void pick(String item) {
            Settings.shader = item.equals(KEEP) ? null : item;
            onClose();
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            super.render(g, mouseX, mouseY, delta);
            g.drawCenteredString(font, "Put shader packs in: " + folder(), width / 2, height - 44, 0xFFAAAAAA);
            g.drawCenteredString(font, "Selected: " + (Settings.shader == null ? KEEP : Settings.shader), width / 2, 22, 0xFFAAAAAA);
        }
    }

    public static final class Export extends Base {
        public Export(Screen parent) { super("Export Settings", parent); }

        @Override
        protected void init() {
            cycle(0, () -> "Resolution: " + Settings.SIZE_NAMES[Settings.size], () -> Settings.size = (Settings.size + 1) % 3);
            cycle(1, () -> "FPS: " + Settings.FPS[Settings.fps], () -> Settings.fps = (Settings.fps + 1) % 3);
            cycle(2, () -> "Chunks: " + Settings.chunks, () -> Settings.chunks = Settings.chunks >= 32 ? 8 : Settings.chunks + 8);
            cycle(3, () -> "Speed: " + Settings.SPEEDS[Settings.speed] + "x", () -> Settings.speed = (Settings.speed + 1) % 3);
            cycle(4, () -> "FOV: " + Settings.FOVS[Settings.fov], () -> Settings.fov = (Settings.fov + 1) % Settings.FOVS.length);
            add("Shaders", width / 2 - 100, 32 + 5 * 22, 200, b -> minecraft.setScreen(new ShaderList(this)));
            add("Done", width / 2 - 100, 32 + 6 * 22, 200, b -> onClose());
        }
    }
}
